package com.agon.app.playback

import androidx.compose.runtime.*
import androidx.media3.common.Player
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException

/** Observable transport shared by the foreground video decoder and the audio session controller. */
@Stable
class Deck(private val played: (String) -> Unit) : Player.Listener {
    var player by mutableStateOf<Player?>(null)
        private set
    var id by mutableStateOf<String?>(null)
        private set
    var position by mutableLongStateOf(0L)
        private set
    var duration by mutableLongStateOf(0L)
        private set
    var playing by mutableStateOf(false)
        private set
    var buffering by mutableStateOf(false)
        private set
    var ended by mutableStateOf(false)
        private set
    var failed by mutableStateOf(false)
        private set
    var hasFrame by mutableStateOf(false)
        private set
    var aspect by mutableFloatStateOf(0f)
        private set
    var volume by mutableFloatStateOf(1f)
        private set
    var speed by mutableFloatStateOf(1f)
        private set
    var shuffled by mutableStateOf(false)
        private set
    var repeat by mutableIntStateOf(Player.REPEAT_MODE_OFF)
        private set
    private var counted: String? = null
    private var audible = 1f

    fun bind(target: Player?) {
        player?.removeListener(this)
        player = target
        target?.addListener(this)
        counted = null
        hasFrame = false
        refresh()
    }

    fun changing() {
        hasFrame = false
        aspect = 0f
        counted = null
    }

    override fun onRenderedFirstFrame() { hasFrame = true }
    override fun onEvents(player: Player, events: Player.Events) { if (this.player === player) refresh() }
    override fun onPlayerError(error: PlaybackException) { failed = true }
    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT) counted = null
    }

    fun refresh() {
        val p = player
        id = p?.currentMediaItem?.mediaId
        duration = (p?.duration ?: 0).coerceAtLeast(0)
        position = (p?.currentPosition ?: 0).coerceAtLeast(0)
        failed = p?.playerError != null
        ended = p?.playbackState == Player.STATE_ENDED
        buffering = p?.playbackState == Player.STATE_BUFFERING
        playing = p?.playWhenReady == true && id != null && !ended && !failed && p.playbackState != Player.STATE_IDLE
        val v = p?.videoSize
        aspect = if (v != null && v.height != 0) v.width * v.pixelWidthHeightRatio / v.height else 0f
        volume = p?.volume ?: 1f
        speed = p?.playbackParameters?.speed ?: 1f
        shuffled = p?.shuffleModeEnabled ?: false
        repeat = p?.repeatMode ?: Player.REPEAT_MODE_OFF
        val key = id
        if (p?.isPlaying == true && key != null && counted != key) {
            counted = key
            played(key)
        }
    }

    fun tick() {
        val p = player ?: return
        if (p.isPlaying) position = p.currentPosition.coerceAtLeast(0L)
    }

    fun toggle() {
        val p = player ?: return
        if (playing) p.pause() else resume()
        refresh()
    }

    fun resume() {
        val p = player ?: return
        if (p.playbackState == Player.STATE_ENDED) p.seekTo(0)
        if (p.playbackState == Player.STATE_IDLE || p.playerError != null) p.prepare()
        p.play()
        refresh()
    }

    fun pause() { player?.pause(); refresh() }
    fun jump(time: Long) {
        val p = player ?: return
        val safe = time.coerceIn(0L, if (duration > 0) duration else Long.MAX_VALUE)
        p.seekTo(safe)
        position = safe
    }
    fun skip(delta: Int) {
        val p = player ?: return
        if (p.mediaItemCount == 0) return
        val next = if (delta > 0) p.nextMediaItemIndex else p.previousMediaItemIndex
        val index = if (next >= 0) next else if (delta > 0) 0 else p.mediaItemCount - 1
        playIndex(index)
    }
    fun playIndex(index: Int) {
        val p = player ?: return
        if (index !in 0 until p.mediaItemCount) return
        p.seekToDefaultPosition(index)
        resume()
    }
    fun adjust(value: Float) {
        val level = value.coerceIn(0f, 1f)
        if (level > 0.01f) audible = level
        player?.volume = level
        volume = level
    }
    fun mute() = adjust(if (volume > .001f) 0f else audible)
    fun changeSpeed(value: Float) { player?.setPlaybackSpeed(value); speed = value }
    fun shuffle() { player?.shuffleModeEnabled = !shuffled; refresh() }
    fun cycleRepeat() {
        player?.repeatMode = when (repeat) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
        refresh()
    }
}
