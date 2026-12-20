package com.agon.app.viewmodel

import android.app.Application
import android.content.ComponentName
import android.net.Uri
import androidx.compose.runtime.*
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.AudioAttributes
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.agon.app.data.Collection
import com.agon.app.data.DeviceLibrary
import com.agon.app.data.Kind
import com.agon.app.data.Track
import com.agon.app.data.UserLibrary
import com.agon.app.playback.AudioService
import com.agon.app.playback.Deck
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.*
import kotlinx.coroutines.channels.Channel

class MawjModel(private val app: Application) : AndroidViewModel(app) {
    private val store = DeviceLibrary(app)
    var user by mutableStateOf(UserLibrary())
        private set
    var loading by mutableStateOf(true)
        private set
    var loadFailed by mutableStateOf(false)
        private set
    var importing by mutableStateOf(false)
        private set
    val all by derivedStateOf<List<Track>>(structuralEqualityPolicy()) { user.files + Collection.all }
    private val byId by derivedStateOf { all.associateBy(Track::id) }
    val videos by derivedStateOf { all.filter { it.kind == Kind.Video } }
    val reels by derivedStateOf { all.filter { it.kind == Kind.Reel } }
    val songs by derivedStateOf { all.filter(Track::audio) }
    val messages = Channel<String>(Channel.BUFFERED)
    val additions = Channel<List<Track>>(Channel.BUFFERED)
    val video = Deck(::record)
    val audio = Deck(::record)
    var queuedId by mutableStateOf<String?>(null)
        private set
    var connectionError by mutableStateOf(false)
        private set
    var queue by mutableStateOf(emptyList<Track>())
        private set
    private var connection: ListenableFuture<MediaController>? = null
    private var shuffleOnStart = false
    private var visible = true
    private var resumeWhenVisible = false
    private var checkAt = 0L
    private var reelLevel = 1f
    private var filmLevel = 1f
    private val saves = Channel<UserLibrary>(Channel.CONFLATED)

    init {
        viewModelScope.launch {
            for (library in saves) {
                try { store.write(library) } catch (e: Exception) {
                    if (e is CancellationException) throw e
                    messages.trySend("تعذّر حفظ التغييرات على الجهاز")
                }
            }
        }
        load()
    }

    fun load() {
        loading = true
        loadFailed = false
        viewModelScope.launch {
            try {
                user = store.read()
                connect()
            } catch (e: Exception) {
                if (e is CancellationException) throw e
                loadFailed = true
            } finally { loading = false }
        }
    }

    private fun update(value: UserLibrary) {
        user = value
        saves.trySend(value)
    }
    fun find(id: String?) = if (id == null) null else byId[id]
    fun views(item: Track) = item.baseViews + (user.views[item.id] ?: 0)
    fun saved(item: Track) = item.id in user.saved
    fun bookmark(item: Track) {
        val list = if (saved(item)) user.saved - item.id else listOf(item.id) + user.saved
        update(user.copy(saved = list))
    }
    fun changeTheme(light: Boolean) = update(user.copy(lightMode = light))
    fun rememberVideo(remember: Boolean) = update(user.copy(rememberProgress = remember,
        positions = if (remember) user.positions else emptyMap()))
    fun clearHistory() {
        update(user.copy(history = emptyList(), positions = emptyMap()))
        messages.trySend("تم مسح سجل التشغيل")
    }

    private fun record(id: String) {
        if (find(id) == null) return
        val recent = (listOf(id) + (user.history - id)).take(150)
        update(user.copy(history = recent, views = user.views + (id to ((user.views[id] ?: 0) + 1))))
    }

    fun importFiles(uris: List<Uri>) {
        if (uris.isEmpty() || importing) return
        importing = true
        viewModelScope.launch {
            try {
                val known = user.files.associateBy { it.source }
                val list = uris.distinct()
                val items = withContext(Dispatchers.IO) {
                    list.mapNotNull { uri ->
                        ensureActive()
                        known[uri.toString()] ?: try { store.inspect(uri) } catch (_: Exception) { null }
                    }
                }
                val missing = list.size - items.size
                if (items.isNotEmpty()) {
                    update(user.copy(files = (items + user.files).distinctBy { it.id }))
                    additions.trySend(items)
                }
                when {
                    items.isEmpty() -> messages.trySend("تعذّر فتح الملفات. اختر فيديو أو ملفًا صوتيًا صالحًا.")
                    missing > 0 -> messages.trySend("أُضيف ${items.size}، وتعذّرت قراءة $missing من الملفات")
                    items.size > 1 -> messages.trySend("تمت إضافة ${items.size} من الملفات إلى مكتبتك")
                }
            } finally { importing = false }
        }
    }

    fun remove(item: Track) {
        if (!item.personal) return
        if (item.id == video.id) closeVideo()
        if (item.id == audio.id || queuedId == item.id) stopAudio() else {
            val index = queue.indexOfFirst { it.id == item.id }
            if (index >= 0) {
                audio.player?.removeMediaItem(index)
                queue = queue.filterNot { it.id == item.id }
            }
        }
        update(user.copy(files = user.files - item, saved = user.saved - item.id,
            history = user.history - item.id, positions = user.positions - item.id, views = user.views - item.id))
        viewModelScope.launch(Dispatchers.IO) { store.forget(item) }
        messages.trySend("أُزيل الملف من مكتبتك فقط")
    }

    fun connect() {
        if (audio.player != null || connection != null) return
        connectionError = false
        val future = try {
            val token = SessionToken(app, ComponentName(app, AudioService::class.java))
            MediaController.Builder(app, token).setListener(object : MediaController.Listener {
                override fun onDisconnected(controller: MediaController) {
                    if (audio.player === controller) {
                        queuedId = audio.id
                        audio.bind(null)
                        connection = null
                        connectionError = true
                    }
                }
            }).buildAsync()
        } catch (_: RuntimeException) {
            // A service binding failure must not block access to the local video library.
            connectionError = true
            return
        }
        connection = future
        future.addListener({
            if (connection === future) {
                try {
                    val p = future.get()
                    audio.bind(p)
                    if (video.id != null) stopAudio()
                    else if (queuedId != null) startQueue()
                    else queue = (0 until p.mediaItemCount).mapNotNull { find(p.getMediaItemAt(it).mediaId) }
                } catch (_: Exception) {
                    connectionError = true
                    connection = null
                    audio.bind(null)
                    MediaController.releaseFuture(future)
                }
            }
        }, ContextCompat.getMainExecutor(app))
    }

    fun playSong(item: Track, list: List<Track> = songs, shuffle: Boolean = false) {
        closeVideo()
        if (audio.id == item.id && !shuffle && !audio.failed && queue.map { it.id } == list.map { it.id }) {
            if (!audio.playing) audio.resume()
            return
        }
        queuedId = item.id
        shuffleOnStart = shuffle
        queue = list.filter { it.audio }.ifEmpty { listOf(item) }
        if (audio.player == null) connect() else startQueue()
    }

    private fun startQueue() {
        val p = audio.player ?: return
        if (queue.isEmpty()) return
        val index = queue.indexOfFirst { it.id == queuedId }.coerceAtLeast(0)
        p.pause()
        audio.changing()
        p.setMediaItems(queue.map { it.mediaItem(app) }, index, 0L)
        p.shuffleModeEnabled = shuffleOnStart
        p.prepare()
        p.play()
        audio.refresh()
        queuedId = null
    }

    fun stopAudio() {
        queuedId = null
        queue = emptyList()
        audio.player?.let { p ->
            if (p.mediaItemCount > 0) {
                p.pause()
                p.stop()
                p.clearMediaItems()
            }
        }
        audio.refresh()
    }

    // A single decoder owns every video surface. Reels never pre-play their neighbours.
    fun showVideo(item: Track) {
        if (item.id == video.id && video.player != null) return
        stopAudio()
        checkpoint()
        val p = video.player ?: ExoPlayer.Builder(app).setAudioAttributes(AudioAttributes.DEFAULT, true)
            .setHandleAudioBecomingNoisy(true).build().also { video.bind(it) }
        p.pause()
        p.stop()
        video.changing()
        val reel = item.kind == Kind.Reel
        val at = if (reel || !user.rememberProgress) 0L else user.positions[item.id] ?: 0L
        p.repeatMode = if (reel) Player.REPEAT_MODE_ONE else Player.REPEAT_MODE_OFF
        p.setPlaybackSpeed(1f)
        p.volume = if (reel) reelLevel else filmLevel
        p.setMediaItem(item.mediaItem(app), at)
        p.prepare()
        if (visible) p.play() else resumeWhenVisible = true
        video.refresh()
        checkAt = android.os.SystemClock.elapsedRealtime() + 6000
    }

    fun closeVideo(expected: String? = null) {
        if (expected != null && expected != video.id) return
        val p = video.player ?: return
        resumeWhenVisible = false
        p.pause()
        checkpoint()
        video.bind(null)
        p.clearVideoSurface()
        p.release()
    }

    private fun checkpoint() {
        val item = find(video.id) ?: return
        if (item.kind == Kind.Reel) {
            reelLevel = video.volume
            return
        }
        filmLevel = video.volume
        if (!user.rememberProgress || video.failed) return
        val time = video.player?.currentPosition ?: video.position
        val at = if (time > 2500 && time < item.duration - 3000 && !video.ended) time else 0L
        if (at != (user.positions[item.id] ?: 0L)) {
            val points = if (at > 0) user.positions + (item.id to at) else user.positions - item.id
            update(user.copy(positions = points))
        }
    }

    fun tick() {
        audio.tick()
        video.tick()
        if (video.player != null && android.os.SystemClock.elapsedRealtime() >= checkAt) {
            checkpoint()
            checkAt = android.os.SystemClock.elapsedRealtime() + 6000
        }
    }

    fun foreground(value: Boolean) {
        visible = value
        if (!visible) {
            resumeWhenVisible = video.playing
            video.pause()
            checkpoint()
        } else if (resumeWhenVisible) {
            video.resume()
            resumeWhenVisible = false
        }
    }

    override fun onCleared() {
        closeVideo()
        audio.bind(null)
        connection?.let { MediaController.releaseFuture(it) }
        connection = null
        super.onCleared()
    }
}
