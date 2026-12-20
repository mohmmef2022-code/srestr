package com.agon.app.data

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.File
import java.util.Locale
import java.util.UUID
import kotlin.math.max

private val Context.catalog by preferencesDataStore("mawj")

class DeviceLibrary(private val context: Context) {
    private val key = stringPreferencesKey("media_library")
    private val json = Json { ignoreUnknownKeys = true }
    private val resolver get() = context.contentResolver

    suspend fun read(): UserLibrary = withContext(Dispatchers.IO) {
        context.catalog.data.first()[key]?.let { json.decodeFromString<UserLibrary>(it) } ?: UserLibrary()
    }

    suspend fun write(library: UserLibrary) {
        context.catalog.edit { it[key] = json.encodeToString(library) }
    }

    // Document access is scoped to the files picked by the user, not the entire device.
    fun inspect(input: Uri): Track {
        val id = UUID.nameUUIDFromBytes(input.toString().toByteArray()).toString()
        var name = ""
        var bytes = 0L
        resolver.query(input, arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE), null, null, null)?.use { c ->
            if (c.moveToFirst()) {
                val n = c.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                val s = c.getColumnIndex(OpenableColumns.SIZE)
                if (n >= 0) name = c.getString(n).orEmpty()
                if (s >= 0 && !c.isNull(s)) bytes = c.getLong(s)
            }
        }
        val permission = Intent.FLAG_GRANT_READ_URI_PERMISSION
        val persisted = runCatching { resolver.takePersistableUriPermission(input, permission) }.isSuccess
        var copied: File? = null
        val info = MediaMetadataRetriever()
        try {
            val uri = if (persisted) input else {
                val target = File(context.filesDir, "picked/$id").apply { parentFile?.mkdirs() }
                require(bytes <= 0 || target.parentFile!!.usableSpace > bytes + 8_000_000)
                copied = target
                requireNotNull(resolver.openInputStream(input)).use { stream -> target.outputStream().use { stream.copyTo(it) } }
                Uri.fromFile(target)
            }
            info.setDataSource(context, uri)
            fun meta(key: Int) = info.extractMetadata(key)?.trim().orEmpty()
            val length = meta(MediaMetadataRetriever.METADATA_KEY_DURATION).toLongOrNull() ?: 0
            require(length > 0)
            val mime = resolver.getType(input) ?: meta(MediaMetadataRetriever.METADATA_KEY_MIMETYPE)
            val hasPicture = meta(MediaMetadataRetriever.METADATA_KEY_HAS_VIDEO) == "yes"
            val audio = mime.startsWith("audio/") || !hasPicture
            require(hasPicture || meta(MediaMetadataRetriever.METADATA_KEY_HAS_AUDIO) == "yes")
            val w = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH).toIntOrNull() ?: 0
            val h = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT).toIntOrNull() ?: 0
            val rotated = meta(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION) in listOf("90", "270")
            val image = runCatching { extractCover(info, id, audio, length, w, h) }.getOrNull().orEmpty()
            return Track(
                id = id, title = meta(MediaMetadataRetriever.METADATA_KEY_TITLE).ifBlank {
                    name.substringBeforeLast('.').ifBlank { if (audio) "مقطع صوتي" else "فيديو" }
                }.take(180), duration = length, audio = audio,
                artist = meta(MediaMetadataRetriever.METADATA_KEY_ARTIST).ifBlank { "من جهازي" }.take(160),
                address = uri.toString(), source = input.toString(), artFile = image, size = bytes,
                width = if (rotated) h else w, height = if (rotated) w else h,
                fileType = name.substringAfterLast('.', mime.substringAfter('/')).uppercase(Locale.ROOT).take(12)
            )
        } catch (failure: Exception) {
            copied?.delete()
            if (persisted) runCatching { resolver.releasePersistableUriPermission(input, permission) }
            throw failure
        } finally { runCatching { info.release() } }
    }

    private fun extractCover(info: MediaMetadataRetriever, id: String, audio: Boolean, length: Long, w: Int, h: Int): String? {
        val time = minOf(2_000_000L, length * 150L)
        val bitmap = if (audio) {
            val data = info.embeddedPicture ?: return null
            val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeByteArray(data, 0, data.size, opts)
            opts.inSampleSize = (max(opts.outWidth, opts.outHeight) / 660).coerceAtLeast(1)
            opts.inJustDecodeBounds = false
            BitmapFactory.decodeByteArray(data, 0, data.size, opts)
        } else if (Build.VERSION.SDK_INT >= 27 && w > 0 && h > 0) {
            val scale = minOf(1f, 840f / max(w, h))
            info.getScaledFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                max(1, (w * scale).toInt()), max(1, (h * scale).toInt()))
        } else info.getFrameAtTime(time, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
        bitmap ?: return null
        val file = File(context.filesDir, "cover/$id.jpg").apply { parentFile?.mkdirs() }
        file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        bitmap.recycle()
        return file.absolutePath
    }

    fun forget(item: Track) {
        if (!item.personal) return
        if (item.artFile.isNotEmpty()) File(context.filesDir, "cover/${item.id}.jpg").delete()
        File(context.filesDir, "picked/${item.id}").delete()
        runCatching { resolver.releasePersistableUriPermission(Uri.parse(item.source), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
    }
}
