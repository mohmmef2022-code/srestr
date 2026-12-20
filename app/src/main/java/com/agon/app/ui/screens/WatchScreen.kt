package com.agon.app.ui.screens

import android.content.pm.ActivityInfo
import android.content.res.Configuration
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.agon.app.LocalApp
import com.agon.app.data.Track
import com.agon.app.ui.components.*
import com.agon.app.ui.theme.Ember
import com.agon.app.ui.theme.Overlay
import kotlinx.coroutines.delay

@Composable
fun WatchScreen(item: Track) {
    val app = LocalApp.current
    val vm = app.model
    val deck = vm.video
    val host = LocalActivity.current
    val landscape = LocalConfiguration.current.orientation == Configuration.ORIENTATION_LANDSCAPE
    var maximized by rememberSaveable { mutableStateOf(false) }
    var forcedSmall by rememberSaveable { mutableStateOf(false) }
    val full = maximized || (landscape && !forcedSmall)
    var chooseSpeed by remember { mutableStateOf(false) }
    fun toggleFull() {
        if (full) {
            maximized = false
            forcedSmall = true
            host?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
        } else {
            forcedSmall = false
            maximized = true
            host?.requestedOrientation = if (item.height > item.width) ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
                else ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }
    fun goBack() { if (full) toggleFull() else app.back() }
    BackHandler { goBack() }
    KeepScreenOn(deck.playing)
    DisposableEffect(item.id) {
        vm.showVideo(item)
        onDispose { vm.closeVideo(item.id) }
    }
    DisposableEffect(host) {
        onDispose { host?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED }
    }
    DisposableEffect(full, host) {
        val bars = host?.window?.let { WindowCompat.getInsetsController(it, it.decorView) }
        if (full) {
            bars?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            bars?.hide(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { if (full) bars?.show(WindowInsetsCompat.Type.systemBars()) }
    }
    Column(Modifier.fillMaxSize().background(Color.Black).then(if (full) Modifier else Modifier.statusBarsPadding())) {
        Box(if (full) Modifier.fillMaxSize() else Modifier.fillMaxWidth().aspectRatio(16f / 9f)) {
            VideoPicture(deck, item)
            VideoControls(item, full, ::goBack, ::toggleFull) { chooseSpeed = true }
        }
        if (!full) LazyColumn(Modifier.fillMaxSize().background(colors.background).navigationBarsPadding(),
            contentPadding = PaddingValues(bottom = 18.dp)) {
            item {
                Column(Modifier.fillMaxWidth().padding(horizontal = gutter).padding(top = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Text(item.title, Modifier.weight(1f), style = fonts.headlineSmall, maxLines = 3, overflow = TextOverflow.Ellipsis)
                        SaveButton(item)
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        ViewCount(item, full = true, emphasis = true)
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            Glyph(Mark.Clock, 14.dp, colors.onSurfaceVariant)
                            Clock(item.duration)
                        }
                        Spacer(Modifier.weight(1f))
                        Text("التفاصيل", color = colors.primary, style = fonts.labelMedium,
                            modifier = Modifier.clip(CircleShape).clickable { app.options = item }.padding(horizontal = 6.dp, vertical = 7.dp))
                    }
                    if (item.description.isNotEmpty()) Text(item.description, style = fonts.bodyMedium, color = colors.onSurfaceVariant)
                    VolumeControls(deck, Modifier.fillMaxWidth().background(colors.surfaceContainer, RoundedCornerShape(16.dp)).padding(6.dp))
                    Row(Modifier.fillMaxWidth().clip(RoundedCornerShape(14.dp)).clickable { chooseSpeed = true }.padding(vertical = 9.dp, horizontal = 9.dp),
                        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Icon(Icons.Rounded.Speed, null, tint = colors.onSurfaceVariant)
                        Text("سرعة التشغيل", Modifier.weight(1f), style = fonts.titleSmall)
                        Text(speedName(deck.speed), color = colors.primary, style = fonts.labelLarge.copy(textDirection = TextDirection.Ltr))
                        Glyph(Mark.Next, 16.dp, colors.onSurfaceVariant)
                    }
                    HorizontalDivider(color = colors.outlineVariant)
                }
                Spacer(Modifier.height(10.dp))
                SectionTitle("شاهد أيضًا", Mark.Video)
            }
            items(vm.videos.filterNot { it.id == item.id }, key = { it.id }) { next -> VideoRow(next) }
        }
    }
    if (chooseSpeed) Panel({ chooseSpeed = false }) {
        Text("سرعة التشغيل", style = fonts.titleLarge, modifier = Modifier.padding(horizontal = 22.dp, vertical = 12.dp))
        listOf(.5f, .75f, 1f, 1.25f, 1.5f, 1.75f, 2f).forEach { value ->
            Row(Modifier.fillMaxWidth().clickable { deck.changeSpeed(value); chooseSpeed = false }.padding(horizontal = 22.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Text(if (value == 1f) "عادية" else speedName(value), style = fonts.titleMedium,
                    color = if (value == deck.speed) colors.primary else colors.onSurface, modifier = Modifier.weight(1f))
                if (value == deck.speed) Icon(Icons.Rounded.Check, "محددة", tint = colors.primary)
            }
        }
    }
}

private fun speedName(speed: Float) = "${speed.toString().removeSuffix(".0")}×"

@Composable
private fun VideoControls(item: Track, full: Boolean, back: () -> Unit, toggleFull: () -> Unit, chooseSpeed: () -> Unit) {
    val deck = LocalApp.current.model.video
    var controls by remember(item.id) { mutableStateOf(true) }
    var interacting by remember { mutableStateOf(false) }
    var lastTouch by remember { mutableIntStateOf(0) }
    var effect by remember { mutableIntStateOf(0) }
    fun touched() { lastTouch++; controls = true }
    fun skip(seconds: Int) {
        deck.jump(deck.position + seconds * 1000L)
        effect = seconds
        touched()
    }
    LaunchedEffect(controls, interacting, deck.playing, lastTouch) {
        if (deck.playing && controls && !interacting) { delay(4100); controls = false }
    }
    LaunchedEffect(effect, lastTouch) { if (effect != 0) { delay(580); effect = 0 } }
    Box(Modifier.fillMaxSize().pointerInput(item.id) {
        detectTapGestures(onTap = { controls = !controls }, onDoubleTap = { skip(if (it.x < size.width / 2) -10 else 10) })
    }) {
        val show = controls || !deck.playing || deck.failed
        AnimatedVisibility(visible = show, enter = fadeIn(), exit = fadeOut()) {
            Box(Modifier.fillMaxSize().background(Brush.verticalGradient(listOf(Color.Black.copy(.62f), Color.Black.copy(.17f), Color.Black.copy(.71f))))
                .displayCutoutPadding().padding(horizontal = 9.dp, vertical = 3.dp)) {
                if (deck.failed) PlayError(deck::resume)
                Row(Modifier.fillMaxWidth().align(Alignment.TopCenter), verticalAlignment = Alignment.CenterVertically) {
                    GlyphButton(Mark.Back, "رجوع", back, bg = Color.Transparent, color = Color.White)
                    if (full) Text(item.title, modifier = Modifier.weight(1f), style = fonts.titleMedium, color = Color.White, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    else Spacer(Modifier.weight(1f))
                    Text(speedName(deck.speed), Modifier.clip(CircleShape).background(Overlay).clickable { touched(); chooseSpeed() }
                        .padding(horizontal = 12.dp, vertical = 5.dp), style = fonts.labelMedium.copy(textDirection = TextDirection.Ltr), color = Color.White)
                    VolumeButton(deck, true, clicked = ::touched)
                }
                if (!deck.failed) {
                    CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                        Row(Modifier.align(Alignment.Center), verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(if (full) 54.dp else 27.dp)) {
                            VButton(Icons.Rounded.Replay10, "إرجاع 10 ثوانٍ", { skip(-10) }, side = 46.dp, iconSize = 31.dp, tint = Color.White)
                            if (!deck.buffering) RoundPlay(deck.playing, { deck.toggle(); touched() }, if (full) 62.dp else 52.dp, deck.ended)
                            else Spacer(Modifier.size(52.dp))
                            VButton(Icons.Rounded.Forward10, "تقديم 10 ثوانٍ", { skip(10) }, side = 46.dp, iconSize = 31.dp, tint = Color.White)
                        }
                        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(start = 7.dp),
                            verticalAlignment = Alignment.CenterVertically) {
                            Timeline(deck, item, modifier = Modifier.weight(1f)) { interacting = it; touched() }
                            VButton(if (full) Icons.Rounded.FullscreenExit else Icons.Rounded.Fullscreen,
                                if (full) "تصغير" else "ملء الشاشة", { touched(); toggleFull() }, tint = Color.White, iconSize = 28.dp)
                        }
                    }
                }
                if (effect != 0) Text(if (effect > 0) "+10" else "−10", style = fonts.labelLarge.copy(textDirection = TextDirection.Ltr),
                    fontSize = 13.sp, color = Ember, modifier = Modifier.align(if (effect > 0) Alignment.CenterStart else Alignment.CenterEnd)
                        .background(Overlay, CircleShape).padding(horizontal = 8.dp, vertical = 6.dp))
            }
        }
    }
}
