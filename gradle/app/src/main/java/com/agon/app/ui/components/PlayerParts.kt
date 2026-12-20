package com.agon.app.ui.components

import android.view.TextureView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.VolumeDown
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.agon.app.data.Track
import com.agon.app.playback.Deck
import com.agon.app.ui.theme.Ember
import kotlin.math.roundToInt
import kotlin.math.roundToLong

@Composable
fun KeepScreenOn(active: Boolean) {
    val view = LocalView.current
    DisposableEffect(active, view) {
        if (active) view.keepScreenOn = true
        onDispose { if (active) view.keepScreenOn = false }
    }
}

@Composable
fun VideoPicture(deck: Deck, item: Track, zoom: Boolean = false) {
    val player = deck.player
    val matches = deck.id == item.id
    BoxWithConstraints(Modifier.fillMaxSize().clipToBounds().background(Color.Black), contentAlignment = Alignment.Center) {
        if (player != null && matches) {
            val intrinsic = if (item.width > 0 && item.height > 0) item.width.toFloat() / item.height else 16f / 9f
            val ratio = (deck.aspect.takeIf { it > 0f } ?: intrinsic).coerceIn(.1f, 10f)
            val windowRatio = maxWidth.value / maxHeight.value.coerceAtLeast(1f)
            val crop = zoom && maxHeight > maxWidth && ratio / windowRatio in .65f..1.55f
            val fillWidth = (ratio > windowRatio) != crop
            val width = if (fillWidth) maxWidth else maxHeight * ratio
            val height = if (fillWidth) maxWidth / ratio else maxHeight
            key(item.id, player) {
                AndroidView(
                    factory = { context -> TextureView(context).apply { player.setVideoTextureView(this) } },
                    modifier = Modifier.requiredSize(width, height), onReset = null,
                    onRelease = { texture -> if (deck.player === player) player.clearVideoTextureView(texture) }, update = {}
                )
            }
        }
        if (!matches || !deck.hasFrame) Cover(item, Modifier.matchParentSize())
        if (matches && deck.buffering && !deck.failed) CircularProgressIndicator(Modifier.size(34.dp), color = Color.White, strokeWidth = 3.dp)
    }
}

@Composable
fun PlayError(onRetry: () -> Unit) {
    Box(Modifier.fillMaxSize().background(Color.Black.copy(.73f)), contentAlignment = Alignment.Center) {
        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(7.dp)) {
            Text("تعذّر تشغيل هذا الملف", color = Color.White, style = fonts.titleMedium)
            TextButton(onRetry) { Text("إعادة المحاولة", color = Ember) }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleekSlider(value: Float, label: String, modifier: Modifier = Modifier,
                tint: Color = colors.primary, rest: Color = colors.outlineVariant,
                onFinish: (() -> Unit)? = null, onChange: (Float) -> Unit) {
    val portion = value.coerceIn(0f, 1f)
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr,
        LocalMinimumInteractiveComponentSize provides androidx.compose.ui.unit.Dp.Unspecified) {
        Slider(value = portion, onValueChange = onChange, onValueChangeFinished = onFinish,
            modifier = modifier.height(30.dp).semantics { contentDescription = label },
            thumb = { Box(Modifier.size(12.dp).background(tint, CircleShape)) },
            track = {
                Box(Modifier.fillMaxWidth().height(4.dp).clip(CircleShape).background(rest)) {
                    Box(Modifier.fillMaxHeight().fillMaxWidth(portion).background(tint))
                }
            }
        )
    }
}

@Composable
fun Timeline(deck: Deck, item: Track, modifier: Modifier = Modifier, inline: Boolean = true,
             changing: (Boolean) -> Unit = {}) {
    var drag by remember(item.id) { mutableStateOf<Float?>(null) }
    val length = (deck.duration.takeIf { it > 0L } ?: item.duration).coerceAtLeast(1)
    val progress = drag ?: (deck.position.toFloat() / length).coerceIn(0f, 1f)
    val time = if (drag == null) deck.position else (progress * length).roundToLong()
    val onFinished = {
        drag?.let { deck.jump((it * length).roundToLong()) }
        drag = null
        changing(false)
    }
    val onChanging = { value: Float -> drag = value; changing(true) }
    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
        if (inline) {
            Row(modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Clock(time, color = Color.White)
                SleekSlider(progress, "موضع التشغيل", Modifier.weight(1f), Ember, Color.White.copy(.38f), onFinished, onChanging)
                Clock(length, color = Color.White)
            }
        } else Column(modifier.fillMaxWidth()) {
            SleekSlider(progress, "موضع التشغيل", Modifier.fillMaxWidth(), Ember, Color.White.copy(.25f), onFinished, onChanging)
            Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                Clock(time, color = Color.White)
                Clock(length, color = Color.White.copy(.78f))
            }
        }
    }
}

@Composable
fun VolumeButton(deck: Deck, onImage: Boolean = false, background: Color = Color.Transparent, clicked: () -> Unit = {}) {
    val icon = when {
        deck.volume <= .001f -> Icons.Rounded.VolumeOff
        deck.volume < .55f -> Icons.Rounded.VolumeDown
        else -> Icons.Rounded.VolumeUp
    }
    VButton(icon, if (deck.volume > .001f) "كتم الصوت" else "إعادة الصوت", { deck.mute(); clicked() },
        tint = if (onImage) Color.White else colors.onSurface, bg = background)
}

@Composable
fun VolumeControls(deck: Deck, modifier: Modifier = Modifier, dark: Boolean = false) {
    Row(modifier, verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
        VolumeButton(deck, dark)
        SleekSlider(deck.volume, "مستوى الصوت", Modifier.weight(1f), if (dark) Ember else colors.primary,
            if (dark) Color.White.copy(.27f) else colors.surfaceContainerHighest, onChange = deck::adjust)
        Text("${(deck.volume * 100).roundToInt()}%", modifier = Modifier.width(43.dp),
            textAlign = TextAlign.Center, style = fonts.labelMedium, color = if (dark) Color.White else colors.onSurfaceVariant)
    }
}
