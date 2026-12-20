package com.agon.app.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.agon.app.LocalApp
import com.agon.app.R
import com.agon.app.Tab
import com.agon.app.ui.components.*
import com.agon.app.ui.theme.*

@Composable
fun AudioScreen() {
    val app = LocalApp.current
    val vm = app.model
    val list = rememberLazyListState()
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val songs = when (filter) {
        1 -> vm.songs.filter { it.personal }
        2 -> vm.songs.filter { vm.saved(it) }
        else -> vm.songs
    }
    ScrollOnReselect(list, Tab.MUSIC)
    Column(Modifier.fillMaxSize()) {
        PageBar("الصوتيات") { TopActions() }
        Choices(listOf("الكل", "من جهازي", "المحفوظات"), filter) { filter = it }
        if (songs.isEmpty()) {
            if (filter == 1) EmptyBlock(Icons.Rounded.AudioFile, "أضف صوتياتك", "شغّل الموسيقى والملفات الصوتية الموجودة على جهازك.", "اختيار ملفات", { app.adding = true })
            else EmptyBlock(Icons.Rounded.BookmarkBorder, "لا توجد صوتيات محفوظة", "استخدم زر الحفظ في مشغّل الموسيقى لإضافتها هنا.")
        } else LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 19.dp)) {
            item {
                val featured = songs.first()
                Box(Modifier.fillMaxWidth().padding(horizontal = gutter, vertical = 13.dp).height(160.dp).clip(RoundedCornerShape(20.dp))) {
                    Image(painterResource(R.drawable.sound_banner), null, Modifier.matchParentSize(),
                        alignment = Alignment.CenterEnd, contentScale = ContentScale.Crop)
                    Box(Modifier.matchParentSize().background(Brush.horizontalGradient(listOf(Color.Transparent, Color(0x72080910)))))
                    Column(Modifier.fillMaxSize().padding(17.dp), verticalArrangement = Arrangement.Center) {
                        Text("الموسيقى والصوتيات", style = fonts.titleLarge, color = Color.White)
                        Text("استمع حتى والشاشة مغلقة", style = fonts.bodySmall, color = Color.White.copy(.85f))
                        Spacer(Modifier.height(17.dp))
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(Modifier.clip(CircleShape).background(Brush.linearGradient(PlayColors))
                                .clickable { app.play(featured, songs) }.padding(horizontal = 16.dp, vertical = 9.dp),
                                verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                Icon(Icons.Rounded.PlayArrow, null, tint = Color.White)
                                Text("تشغيل الكل", color = Color.White, style = fonts.labelMedium)
                            }
                            VButton(Icons.Rounded.Shuffle, "تشغيل عشوائي", { app.play(songs.random(), songs, true) },
                                bg = Color.White.copy(.19f), tint = Color.White)
                        }
                    }
                }
            }
            items(songs, key = { it.id }) { SoundRow(it, songs) }
        }
    }
}

@Composable
fun MusicPlayer() {
    val app = LocalApp.current
    val vm = app.model
    val deck = vm.audio
    val item = vm.find(deck.id ?: vm.queuedId)
    var showQueue by remember { mutableStateOf(false) }
    if (item == null || vm.connectionError) {
        Box(Modifier.fillMaxSize().background(colors.background).systemBarsPadding()) {
            if (vm.connectionError) EmptyBlock(Icons.Rounded.ErrorOutline, "تعذّر فتح مشغّل الصوت", "أعد المحاولة للاتصال بخدمة الموسيقى.", "إعادة المحاولة", vm::connect)
            else EmptyBlock(Icons.Rounded.Headphones, "توقف التشغيل", "اختر مقطعًا من قسم الصوتيات.", "رجوع", app::back)
            GlyphButton(Mark.Back, "رجوع", app::back)
        }
        return
    }
    val top = when (item.id) {
        "dawn" -> Color(0xFF65251F)
        "electric" -> Color(0xFF392659)
        "rain", "surf" -> Color(0xFF134649)
        "strings" -> Color(0xFF624124)
        else -> Color(0xFF38292C)
    }
    BoxWithConstraints(Modifier.fillMaxSize().background(Brush.verticalGradient(0f to top, .88f to Night))
        .systemBarsPadding().displayCutoutPadding(), contentAlignment = Alignment.TopCenter) {
        val coverSize = minOf(maxWidth - 65.dp, maxHeight * .42f, 440.dp).coerceAtLeast(136.dp)
        Column(Modifier.widthIn(max = 520.dp).fillMaxWidth().heightIn(min = maxHeight)
            .verticalScroll(rememberScrollState()).padding(horizontal = 20.dp, vertical = 9.dp),
            horizontalAlignment = Alignment.CenterHorizontally) {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                VButton(Icons.Rounded.KeyboardArrowDown, "تصغير المشغّل", app::back, iconSize = 31.dp, tint = Color.White)
                Text("قيد التشغيل", style = fonts.titleSmall, color = Color.White, textAlign = TextAlign.Center, modifier = Modifier.weight(1f))
                VButton(Icons.Rounded.QueueMusic, "قائمة التشغيل", { showQueue = true }, tint = Color.White)
            }
            Spacer(Modifier.height(25.dp))
            AnimatedContent(item, label = "غلاف المقطع") { track ->
                Cover(track, Modifier.size(coverSize).clip(RoundedCornerShape(24.dp)))
            }
            Spacer(Modifier.height(28.dp))
            Row(Modifier.fillMaxWidth().padding(horizontal = 6.dp), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(item.title, style = fonts.headlineMedium, maxLines = 2, overflow = TextOverflow.Ellipsis, color = Color.White)
                    Text(item.artist, style = fonts.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, color = Smoke)
                }
                if (deck.playing) Bars()
                SaveButton(item, true)
            }
            Spacer(Modifier.height(14.dp))
            Timeline(deck, item, inline = false)
            if (deck.failed) TextButton(deck::resume) { Text("تعذّر التشغيل • إعادة المحاولة", color = Ember) }
            Spacer(Modifier.height(16.dp))
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically) {
                    VButton(Icons.Rounded.Shuffle, "التشغيل العشوائي", deck::shuffle, tint = if (deck.shuffled) Ember else Smoke)
                    VButton(Icons.Rounded.SkipPrevious, "المقطع السابق", { deck.skip(-1) }, iconSize = 37.dp, side = 49.dp, tint = Color.White)
                    if (deck.buffering || deck.id == null) Box(Modifier.size(68.dp), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator(Modifier.size(38.dp), color = Ember)
                    } else RoundPlay(deck.playing, deck::toggle, 68.dp, deck.ended)
                    VButton(Icons.Rounded.SkipNext, "المقطع التالي", { deck.skip(1) }, iconSize = 37.dp, side = 49.dp, tint = Color.White)
                    VButton(if (deck.repeat == Player.REPEAT_MODE_ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                        when (deck.repeat) { Player.REPEAT_MODE_ONE -> "تكرار المقطع"; Player.REPEAT_MODE_ALL -> "تكرار القائمة"; else -> "بدون تكرار" },
                        deck::cycleRepeat, tint = if (deck.repeat != Player.REPEAT_MODE_OFF) Ember else Smoke)
                }
            }
            Spacer(Modifier.height(17.dp))
            VolumeControls(deck, Modifier.fillMaxWidth(), true)
            Spacer(Modifier.height(12.dp))
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { showQueue = true }) {
                    Icon(Icons.Rounded.QueueMusic, null, tint = Smoke)
                    Spacer(Modifier.width(7.dp))
                    Text("قائمة التشغيل", color = Smoke, style = fonts.labelMedium)
                }
                TextButton(onClick = { app.back(); vm.stopAudio() }) {
                    Icon(Icons.Rounded.Stop, null, tint = Smoke)
                    Text("إيقاف", color = Smoke, style = fonts.labelMedium)
                }
            }
        }
    }
    if (showQueue) Panel({ showQueue = false }) {
        Text("قائمة التشغيل", style = fonts.titleLarge, modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp))
        val initial = vm.queue.indexOfFirst { it.id == deck.id }
        val list = rememberLazyListState(initialFirstVisibleItemIndex = (initial - 1).coerceAtLeast(0))
        LazyColumn(Modifier.fillMaxWidth().heightIn(max = 440.dp), state = list) {
            itemsIndexed(vm.queue, key = { _, track -> track.id }) { index, track ->
                val current = deck.id == track.id
                Row(Modifier.fillMaxWidth().clickable { deck.playIndex(index); showQueue = false }.padding(horizontal = 20.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Cover(track, Modifier.size(48.dp).clip(RoundedCornerShape(10.dp)))
                    Text(track.title, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis,
                        style = fonts.titleSmall, color = if (current) colors.primary else colors.onSurface)
                    if (current && deck.playing) Bars() else Clock(track.duration)
                }
            }
        }
    }
}
