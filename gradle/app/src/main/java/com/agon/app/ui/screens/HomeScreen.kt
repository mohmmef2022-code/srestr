package com.agon.app.ui.screens

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.BiasAlignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.agon.app.GALLERY
import com.agon.app.LocalApp
import com.agon.app.Tab
import com.agon.app.data.Collection
import com.agon.app.data.Track
import com.agon.app.ui.components.*
import com.agon.app.ui.theme.Ember
import com.agon.app.ui.theme.PlayColors

@Composable
fun HomeScreen() {
    val app = LocalApp.current
    val vm = app.model
    val list = rememberLazyListState()
    ScrollOnReselect(list, Tab.HOME)
    val featured = Collection.features
    val pager = rememberPagerState { featured.size }
    val videos = vm.videos.filter { it.id != featured[pager.settledPage].id }
    LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(bottom = 24.dp)) {
        item("logo") { PageBar { TopActions() } }
        item("featured") {
            HorizontalPager(state = pager, modifier = Modifier.fillMaxWidth().padding(horizontal = gutter)
                .aspectRatio(1.74f), pageSpacing = 12.dp) { page ->
                FeatureCard(featured[page])
            }
            Row(Modifier.fillMaxWidth().height(32.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally)) {
                repeat(featured.size) { index ->
                    val active = pager.currentPage == index
                    val width by animateDpAsState(if (active) 18.dp else 5.5.dp, label = "الصفحة")
                    val shade by animateColorAsState(if (active) colors.primary else colors.outline.copy(.76f), label = "اللون")
                    Box(Modifier.height(5.5.dp).width(width).background(shade, CircleShape))
                }
            }
        }
        item("reelTitle") { SectionTitle("ريلز", Mark.Reel) { app.to(GALLERY) } }
        item("reels") {
            BoxWithConstraints(Modifier.fillMaxWidth().padding(top = 3.dp)) {
                val columns = if (maxWidth > 530.dp) 4 else 3
                val width = (maxWidth - gutter * 2 - 10.dp * (columns - 1)) / columns
                LazyRow(Modifier.fillMaxWidth().padding(horizontal = gutter),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(vm.reels, key = { it.id }) { item -> ReelCard(item, Modifier.width(width)) }
                }
            }
        }
        item("filmTitle") {
            Spacer(Modifier.height(13.dp))
            SectionTitle("الفيديوهات", Mark.Video) { app.tab(Tab.VIDEOS) }
        }
        items(videos.take(3), key = { it.id }) { VideoRow(it) }
        item("audioTitle") {
            Spacer(Modifier.height(9.dp))
            SectionTitle("الموسيقى والصوتيات", Mark.Music) { app.tab(Tab.MUSIC) }
        }
        items(vm.songs.take(4), key = { it.id }) { SoundRow(it) }
    }
}

@Composable
private fun FeatureCard(item: Track) {
    val app = LocalApp.current
    BoxWithConstraints(Modifier.fillMaxSize().clip(RoundedCornerShape(20.dp)).clickable(role = Role.Button) { app.play(item) }) {
        val small = maxWidth < 320.dp
        Cover(item, Modifier.matchParentSize(), if (item.id == "alps") BiasAlignment(0f, -.48f) else Alignment.Center)
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(
            0f to Color(0x16040A15), .32f to Color.Transparent, .53f to Color(0x18010509), 1f to Color(0xED020407))))
        Row(Modifier.align(Alignment.TopStart).padding(13.dp).clip(CircleShape)
            .background(Color(0xA10C0E14)).padding(horizontal = 11.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
            Glyph(Mark.Spark, 15.dp, Ember)
            Text("مميز", style = fonts.labelMedium, color = Color.White, fontWeight = FontWeight.SemiBold)
        }
        Row(Modifier.align(Alignment.BottomCenter).fillMaxWidth().padding(horizontal = if (small) 13.dp else 17.dp)
            .padding(bottom = if (small) 12.dp else 16.dp), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Text(item.title, style = fonts.headlineSmall, color = Color.White, fontSize = if (small) 18.sp else 21.sp,
                    lineHeight = 31.sp, maxLines = 2, overflow = TextOverflow.Ellipsis)
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ViewCount(item, color = Color.White.copy(.94f), emphasis = true)
                    Box(Modifier.size(3.dp).background(Color.White.copy(.82f), CircleShape))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                        Glyph(Mark.Clock, 14.dp, Color.White)
                        Clock(item.duration, color = Color.White)
                    }
                }
            }
            Box(Modifier.size(if (small) 43.dp else 48.dp).clip(CircleShape).background(Brush.linearGradient(PlayColors)),
                contentAlignment = Alignment.Center) {
                Icon(Icons.Rounded.PlayArrow, "تشغيل", Modifier.size(30.dp), Color.White)
            }
        }
        ResumeStrip(item, Modifier.align(Alignment.BottomCenter))
    }
}
