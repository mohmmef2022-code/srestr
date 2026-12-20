package com.agon.app.data

import android.content.Context
import android.net.Uri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.agon.app.R
import kotlinx.serialization.Serializable
import java.io.File
import java.util.Locale

const val THREE_MINUTES = 180_000L

enum class Kind(val label: String) { Video("فيديو"), Reel("ريلز"), Audio("صوتيات") }

@Serializable
data class Track(
    val id: String,
    val title: String,
    val duration: Long,
    val audio: Boolean = false,
    val artist: String = "",
    val description: String = "",
    val address: String = "",
    val source: String = "",
    val artFile: String = "",
    val size: Long = 0,
    val width: Int = 0,
    val height: Int = 0,
    val fileType: String = "",
    val sample: Int = 0,
    val art: Int = 0,
    val baseViews: Int = 0
) {
    val kind: Kind get() = when {
        audio -> Kind.Audio
        duration < THREE_MINUTES -> Kind.Reel
        else -> Kind.Video
    }
    val personal: Boolean get() = address.isNotEmpty()
    fun mediaItem(context: Context): MediaItem {
        fun resource(res: Int) = Uri.parse("android.resource://${context.packageName}/$res")
        val uri = if (personal) Uri.parse(address) else resource(sample)
        val image = when {
            art != 0 -> resource(art)
            artFile.isNotBlank() -> Uri.fromFile(File(artFile))
            else -> null
        }
        val metadata = MediaMetadata.Builder().setTitle(title)
            .setArtist(artist.ifBlank { "موج" }).setArtworkUri(image).build()
        return MediaItem.Builder().setMediaId(id).setUri(uri).setMediaMetadata(metadata).build()
    }
}

@Serializable
data class UserLibrary(
    val files: List<Track> = emptyList(),
    val saved: List<String> = emptyList(),
    val history: List<String> = emptyList(),
    val views: Map<String, Int> = emptyMap(),
    val positions: Map<String, Long> = emptyMap(),
    val lightMode: Boolean = false,
    val rememberProgress: Boolean = true
)

object Collection {
    private fun film(id: String, title: String, seconds: Int, movie: Int, picture: Int, views: Int, description: String) =
        Track(id, title, seconds * 1000L, description = description, sample = movie, art = picture,
            width = if (seconds < 180) 432 else 768, height = if (seconds < 180) 768 else 432,
            baseViews = views, fileType = "MP4")

    private fun song(id: String, title: String, seconds: Int, file: Int, art: Int, style: String) =
        Track(id, title, seconds * 1000L, audio = true, artist = style, sample = file, art = art, fileType = "M4A")

    val features = listOf(
        film("alps", "رحلة إلى جبال الألب", 222, R.raw.heights, R.drawable.alpine, 128024,
            "رحلة بصرية عبر جبال الألب، من الوديان الخضراء إلى قمم الثلج فوق السحاب، برفقة ألحان البيانو الهادئة."),
        film("tokyo", "طوكيو بعد الغروب", 242, R.raw.city, R.drawable.tokyo, 86016,
            "جولة في شوارع طوكيو بين أضواء النيون ومحطات القطار وتقاطعات المدينة التي لا تهدأ."),
        film("ocean", "عالم تحت الماء", 206, R.raw.aqua, R.drawable.ocean, 54602,
            "من الشاطئ إلى أعماق المحيط، نرافق الدلافين والسلاحف وأسراب الأسماك على إيقاع الأمواج."),
        film("desert", "سحر الصحراء", 208, R.raw.sands, R.drawable.desert, 47326,
            "مشاهد من الكثبان الرملية والهضاب الصخرية، تتبدّل فيها ألوان الصحراء مع حركة الضوء.")
    )
    val reels = listOf(
        film("ride", "على حافة الموج", 19, R.raw.ride, R.drawable.wave, 32514, "لحظات من ركوب الأمواج وسط المحيط."),
        film("drive", "إيقاع الطريق", 15, R.raw.drive, R.drawable.auto, 18711, "من أضواء المرآب إلى منعطفات الطريق الجبلي."),
        film("balloon", "فوق الغيوم", 18, R.raw.floatup, R.drawable.balloon, 24138, "مناطيد ملوّنة تنطلق من الحقول إلى السماء."),
        film("falls", "بين الشلالات", 14, R.raw.cascade, R.drawable.falls, 11429, "هدير المياه بين صخور الغابة."),
        film("coffee", "قهوة الصباح", 17, R.raw.cafe, R.drawable.latte, 41933, "من أول قطرة إلى آخر لمسة على الرغوة."),
        film("palm", "آخر ضوء", 20, R.raw.sky, R.drawable.palm, 9362, "نهاية يوم هادئ بين أشجار النخيل وأمواج البحر.")
    )
    val sounds = listOf(
        song("dawn", "نسيم المساء", 224, R.raw.dawn, R.drawable.sunset, "موج • بيانو هادئ"),
        song("strings", "أوتار الشرق", 212, R.raw.strings, R.drawable.lute, "موج • موسيقى شرقية"),
        song("electric", "أضواء بعيدة", 252, R.raw.electric, R.drawable.midnight, "موج • إيقاع إلكتروني"),
        song("rain", "همسات المطر", 145, R.raw.rain, R.drawable.rain, "أصوات الطبيعة"),
        song("surf", "هدير البحر", 208, R.raw.surf, R.drawable.tide, "أصوات الطبيعة")
    )
    val all = features + reels + sounds
}

fun clock(milliseconds: Long): String {
    val s = milliseconds.coerceAtLeast(0L) / 1000
    return if (s >= 3600) String.format(Locale.US, "%d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
    else String.format(Locale.US, "%02d:%02d", s / 60, s % 60)
}

fun number(n: Int) = String.format(Locale.US, "%,d", n)
fun briefNumber(n: Int): String {
    if (n < 1000) return n.toString()
    val million = n >= 1_000_000
    val tenths = n / if (million) 100_000 else 100
    val value = if (tenths % 10 == 0) (tenths / 10).toString() else "${tenths / 10}.${tenths % 10}"
    return value + if (million) " مليون" else " ألف"
}

fun String.searchKey(): String = lowercase(Locale.ROOT).replace(Regex("[ًٌٍَُِّْـ]"), "")
    .replace(Regex("[أإآ]"), "ا").replace('ى', 'ي').replace('ة', 'ه').trim()
