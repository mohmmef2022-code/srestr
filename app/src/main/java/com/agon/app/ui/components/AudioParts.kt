package com.agon.app.ui.components

import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.agon.app.LISTEN
import com.agon.app.LocalApp
import com.agon.app.data.Track
import com.agon.app.ui.theme.Ember

@Composable
fun Bars(tint: Color = Ember) {
    val transition = rememberInfiniteTransition(label = "الصوت")
    Row(Modifier.height(18.dp), horizontalArrangement = Arrangement.spacedBy(2.5.dp), verticalAlignment = Alignment.CenterVertically) {
        repeat(4) { column ->
            val fraction by transition.animateFloat(.18f + column * .045f, 1f - (column % 2) * .16f,
                infiniteRepeatable(tween(240 + column * 71, easing = LinearEasing), RepeatMode.Reverse), label = "المستوى")
            Box(Modifier.width(2.4.dp).fillMaxHeight(fraction).background(tint, CircleShape))
        }
    }
}

@Composable
fun SoundRow(item: Track, queue: List<Track>? = null) {
    val app = LocalApp.current
    val vm = app.model
    val current = vm.audio.id == item.id
    val active = current && vm.audio.playing
    Row(Modifier.fillMaxWidth().clickable { app.play(item, queue ?: vm.songs) }
        .padding(start = gutter, end = gutter - 7.dp, top = 8.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(60.dp).clip(RoundedCornerShape(13.dp)), contentAlignment = Alignment.Center) {
            Cover(item, Modifier.matchParentSize())
            if (active) {
                Box(Modifier.matchParentSize().background(Color.Black.copy(.55f)))
                Bars(Color.White)
            }
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Text(item.title, style = fonts.titleMedium, color = if (current) colors.primary else colors.onSurface,
                maxLines = 1, overflow = TextOverflow.Ellipsis)
            Text(item.artist, style = fonts.bodySmall, color = colors.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Clock(item.duration)
        VButton(if (active) Icons.Rounded.Pause else Icons.Rounded.PlayArrow, if (active) "إيقاف مؤقت" else "تشغيل ${item.title}",
            { if (current) vm.audio.toggle() else vm.playSong(item, queue ?: vm.songs) }, iconSize = 26.dp,
            tint = if (current) colors.primary else colors.onSurface)
        VButton(Icons.Rounded.MoreVert, "خيارات ${item.title}", { app.options = item }, side = 30.dp, iconSize = 22.dp)
    }
}

@Composable
fun MiniPlayer() {
    val app = LocalApp.current
    val vm = app.model
    val deck = vm.audio
    val item = vm.find(deck.id) ?: return
    Column(Modifier.fillMaxWidth().background(colors.surfaceContainerHigh).clickable { app.to(LISTEN) }) {
        Row(Modifier.fillMaxWidth().padding(start = 13.dp, end = 5.dp, top = 8.dp, bottom = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            Cover(item, Modifier.size(43.dp).clip(RoundedCornerShape(10.dp)))
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(item.title, style = fonts.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(if (deck.failed) "تعذّر التشغيل" else item.artist, style = fonts.labelSmall, color = colors.onSurfaceVariant,
                    maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    VButton(Icons.Rounded.SkipPrevious, "السابق", { deck.skip(-1) }, side = 36.dp)
                    RoundPlay(deck.playing, deck::toggle, 37.dp, deck.ended)
                    VButton(Icons.Rounded.SkipNext, "التالي", { deck.skip(1) }, side = 36.dp)
                }
            }
            VButton(Icons.Rounded.Close, "إيقاف وإغلاق المشغّل", vm::stopAudio, side = 35.dp, iconSize = 19.dp, tint = colors.onSurfaceVariant)
        }
        CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
            val progress = (deck.position.toFloat() / item.duration.coerceAtLeast(1)).coerceIn(0f, 1f)
            Box(Modifier.fillMaxWidth().height(2.dp).background(colors.outlineVariant)) {
                Box(Modifier.fillMaxHeight().fillMaxWidth(progress).background(colors.primary))
            }
        }
    }
}
