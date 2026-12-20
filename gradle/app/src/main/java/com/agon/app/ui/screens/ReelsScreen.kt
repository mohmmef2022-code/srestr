package com.agon.app.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agon.app.GALLERY
import com.agon.app.LocalApp
import com.agon.app.data.Kind
import com.agon.app.data.Track
import com.agon.app.ui.components.*
import com.agon.app.ui.theme.Overlay
import kotlinx.coroutines.delay

@Composable
fun ReelsScreen(first: String?) {
    val app = LocalApp.current
    val vm = app.model
    val clips = vm.reels
    val initial = remember(clips, first) { clips.indexOfFirst { it.id == first }.coerceAtLeast(0) }
    val pager = rememberPagerState(initialPage = initial) { clips.size }
    val deck = vm.video
    var guide by rememberSaveable { mutableStateOf(true) }
    LaunchedEffect(Unit) { delay(3400); guide = false }
    KeepScreenOn(deck.playing)
    BackHandler(onBack = app::back)
    DisposableEffect(Unit) {
        onDispose { if (vm.find(deck.id)?.kind == Kind.Reel) vm.closeVideo() }
    }
    // Suspend at the beginning of *either* drag, not when a new page finishes animating.
    LaunchedEffect(pager, clips) {
        var resumeOnCancel = false
        snapshotFlow { pager.isScrollInProgress to pager.settledPage }.collect { (scrolling, settled) ->
            if (scrolling) {
                guide = false
                resumeOnCancel = resumeOnCancel || deck.playing
                deck.pause()
            } else {
                val target = clips.getOrNull(settled) ?: return@collect
                if (target.id != deck.id) vm.showVideo(target) else if (resumeOnCancel) deck.resume()
                resumeOnCancel = false
            }
        }
    }
    Box(Modifier.fillMaxSize().background(Color.Black)) {
        VerticalPager(state = pager, key = { clips[it].id }, modifier = Modifier.fillMaxSize()
            .semantics { contentDescription = "اسحب لأعلى للمقطع التالي أو لأسفل للمقطع السابق" }) { page ->
            val item = clips[page]
            ReelPage(item, item.id == deck.id && pager.settledPage == page, pager.isScrollInProgress, guide)
        }
        Row(Modifier.align(Alignment.TopCenter).fillMaxWidth().statusBarsPadding().displayCutoutPadding()
            .padding(horizontal = 12.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
            GlyphButton(Mark.Back, "رجوع", app::back, color = Color.White, bg = Color.Transparent)
            Text("ريلز", color = Color.White, style = fonts.headlineSmall)
            Spacer(Modifier.weight(1f))
            VButton(Icons.Rounded.GridView, "جميع الريلز", {
                if (app.nav.previousBackStackEntry?.destination?.route == GALLERY) app.back() else app.to(GALLERY)
            }, tint = Color.White, bg = Overlay)
        }
    }
}

@Composable
private fun ReelPage(item: Track, active: Boolean, moving: Boolean, guide: Boolean) {
    val app = LocalApp.current
    val deck = app.model.video
    Box(Modifier.fillMaxSize().background(Color.Black).clickable(enabled = active,
        onClickLabel = if (deck.playing) "إيقاف مؤقت" else "تشغيل") { deck.toggle() }) {
        if (active) VideoPicture(deck, item, zoom = item.height > item.width) else Cover(item, Modifier.fillMaxSize())
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0x9A000000), .24f to Color.Transparent, .52f to Color.Transparent, 1f to Color(0xEC000000))))
        if (active && !moving && !deck.playing && !deck.failed) {
            Box(Modifier.align(Alignment.Center).size(65.dp).background(Overlay, CircleShape), contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, "تشغيل", Modifier.size(43.dp), Color.White)
            }
        }
        if (active && deck.failed) PlayError(deck::resume)
        Column(Modifier.align(Alignment.BottomCenter).fillMaxWidth().displayCutoutPadding().padding(horizontal = gutter, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(9.dp)) {
                    AnimatedVisibility(guide && active && !moving, enter = fadeIn(), exit = fadeOut()) {
                        Row(Modifier.background(Overlay, CircleShape).padding(horizontal = 10.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                            Icon(Icons.Rounded.SwipeVertical, null, tint = Color.White, modifier = Modifier.size(17.dp))
                            Text("اسحب لأعلى للتالي ولأسفل للسابق", style = fonts.labelSmall, color = Color.White)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        ReelTag(bright = true)
                        ViewCount(item, full = true, color = Color.White, emphasis = true)
                    }
                    Text(item.title, style = fonts.headlineSmall, color = Color.White, maxLines = 2, overflow = TextOverflow.Ellipsis)
                }
                Column(verticalArrangement = Arrangement.spacedBy(11.dp)) {
                    VolumeButton(deck, true, Overlay)
                    SaveButton(item, true, Overlay)
                    VButton(Icons.Rounded.MoreHoriz, "تفاصيل الريلز", { app.options = item }, tint = Color.White, bg = Overlay)
                }
            }
            if (active) Timeline(deck, item) else Spacer(Modifier.height(30.dp))
        }
    }
}
