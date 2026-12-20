package com.agon.app.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.agon.app.LocalApp
import com.agon.app.R
import com.agon.app.Tab
import com.agon.app.data.*
import com.agon.app.ui.theme.*
import java.io.File

val gutter: Dp @Composable get() = if (LocalConfiguration.current.screenWidthDp < 370) 16.dp else 18.dp
val colors @Composable get() = MaterialTheme.colorScheme
val fonts @Composable get() = MaterialTheme.typography
val fadeUp = Brush.verticalGradient(0f to Color.Transparent, .55f to Color.Transparent, 1f to Color(0xEA020408))

@Composable
fun MainNavigation(selectedTab: Tab) {
    val app = LocalApp.current
    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        HorizontalDivider(thickness = .65.dp, color = colors.outlineVariant)
        Row(Modifier.widthIn(max = 660.dp).fillMaxWidth().height(70.dp)) {
            Tab.entries.forEach { tab ->
                val isSelected = selectedTab == tab
                val tint by animateColorAsState(if (isSelected) colors.primary else colors.onSurfaceVariant, tween(175), label = "لون القسم")
                val amount by animateFloatAsState(if (isSelected) 1f else 0f, tween(190), label = "مؤشر القسم")
                Box(
                    Modifier.weight(1f).fillMaxHeight().semantics { selected = isSelected }
                        .clickable(role = Role.Tab) { app.tab(tab) }, contentAlignment = Alignment.TopCenter
                ) {
                    if (amount > 0) Box(Modifier.width((27 * amount).dp).height(2.5.dp).clip(CircleShape).background(tint))
                    Column(Modifier.padding(top = 12.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                        Glyph(tab.symbol, 24.dp, tint, isSelected)
                        Spacer(Modifier.height(5.dp))
                        Text(tab.title, style = fonts.labelSmall, color = tint,
                            fontSize = if (LocalConfiguration.current.screenWidthDp < 355) 10.sp else 11.sp,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                            maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun ScrollOnReselect(list: LazyListState, tab: Tab) {
    val app = LocalApp.current
    val trigger = app.scrollRequest
    var initial by remember { mutableIntStateOf(trigger) }
    LaunchedEffect(trigger) {
        if (initial != trigger && app.nav.currentDestination?.route == tab.path) {
            initial = trigger
            list.animateScrollToItem(0)
        }
    }
}

@Composable
fun Touch(
    label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
    side: Dp = 40.dp, background: Color = Color.Transparent, body: @Composable () -> Unit
) {
    Box(modifier.size(side).clip(CircleShape).background(background)
        .semantics { contentDescription = label }.clickable(role = Role.Button, onClick = onClick),
        contentAlignment = Alignment.Center) { body() }
}

@Composable
fun GlyphButton(mark: Mark, label: String, onClick: () -> Unit, side: Dp = 40.dp,
                bg: Color = colors.surfaceContainer, color: Color = colors.onSurface, iconSize: Dp = 23.dp) {
    Touch(label, onClick, side = side, background = bg) { Glyph(mark, iconSize, color) }
}

@Composable
fun VButton(icon: ImageVector, label: String, onClick: () -> Unit, modifier: Modifier = Modifier,
            side: Dp = 42.dp, iconSize: Dp = 24.dp, tint: Color = colors.onSurface, bg: Color = Color.Transparent) {
    Touch(label, onClick, modifier, side, bg) { Icon(icon, null, Modifier.size(iconSize), tint) }
}

@Composable
fun RoundPlay(playing: Boolean, onClick: () -> Unit, side: Dp = 48.dp, ended: Boolean = false) {
    val icon = if (ended) Icons.Rounded.Replay else if (playing) Icons.Rounded.Pause else Icons.Rounded.PlayArrow
    val label = if (ended) "إعادة التشغيل" else if (playing) "إيقاف مؤقت" else "تشغيل"
    Box(Modifier.size(side).clip(CircleShape).background(Brush.linearGradient(PlayColors))
        .clickable(role = Role.Button, onClick = onClick), contentAlignment = Alignment.Center) {
        Icon(icon, label, Modifier.size(side * .63f), tint = Color.White)
    }
}

@Composable
fun SaveButton(item: Track, onImage: Boolean = false, bg: Color = Color.Transparent) {
    val vm = LocalApp.current.model
    val saved = vm.saved(item)
    VButton(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
        if (saved) "إزالة من المحفوظات" else "حفظ في مكتبتي", { vm.bookmark(item) },
        tint = if (saved) Ember else if (onImage) Color.White else colors.onSurface, bg = bg)
}

@Composable
fun PageBar(title: String = "", back: Boolean = false, actions: @Composable RowScope.() -> Unit = {}) {
    val app = LocalApp.current
    Row(Modifier.fillMaxWidth().height(76.dp).padding(horizontal = gutter), verticalAlignment = Alignment.CenterVertically) {
        if (back) {
            GlyphButton(Mark.Back, "رجوع", app::back, bg = Color.Transparent)
            Spacer(Modifier.width(4.dp))
        }
        if (title.isEmpty()) {
            Image(painterResource(R.drawable.mawj), null, Modifier.size(38.dp))
            Spacer(Modifier.width(6.dp))
            Text("موج", style = fonts.headlineLarge, fontSize = 25.sp, modifier = Modifier.offset(y = (-5).dp))
            Spacer(Modifier.weight(1f))
        } else {
            Text(title, Modifier.weight(1f).padding(end = 5.dp), style = fonts.headlineSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp), content = actions)
    }
}

@Composable
fun TopActions() {
    val app = LocalApp.current
    GlyphButton(Mark.Search, "بحث", { app.to("search") })
    GlyphButton(Mark.Plus, "إضافة ملفات", { app.adding = true }, iconSize = 25.dp)
}

@Composable
fun SectionTitle(text: String, icon: Mark, onAll: (() -> Unit)? = null) {
    Row(Modifier.fillMaxWidth().height(46.dp).padding(horizontal = gutter), verticalAlignment = Alignment.CenterVertically) {
        Glyph(icon, 22.dp, colors.primary, true)
        Spacer(Modifier.width(9.dp))
        Text(text, style = fonts.titleLarge, modifier = Modifier.weight(1f).offset(y = (-1).dp), maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (onAll != null) {
            Row(Modifier.fillMaxHeight().clip(RoundedCornerShape(12.dp)).clickable(role = Role.Button, onClick = onAll), verticalAlignment = Alignment.CenterVertically) {
                Text("عرض الكل", style = fonts.labelMedium, color = colors.onSurfaceVariant)
                Spacer(Modifier.width(5.dp))
                Glyph(Mark.Next, 14.dp, colors.onSurfaceVariant, true)
            }
        }
    }
}

@Composable
fun Cover(item: Track, modifier: Modifier = Modifier, alignment: Alignment = Alignment.Center) {
    // The bundled artwork is density-independent and fits in memory at its original size.
    if (item.art != 0) {
        Image(painterResource(item.art), null, modifier, alignment = alignment, contentScale = ContentScale.Crop)
        return
    }
    Box(modifier.background(Brush.linearGradient(listOf(Color(0xFF613A32), Color(0xFF191426)))),
        contentAlignment = Alignment.Center) {
        Glyph(if (item.audio) Mark.Music else Mark.Video, 28.dp, Color(0xFFFFAD7F))
        if (item.artFile.isNotBlank()) {
            val image = remember(item.artFile) { File(item.artFile) }
            AsyncImage(model = image, contentDescription = null, modifier = Modifier.matchParentSize(),
                contentScale = ContentScale.Crop, alignment = alignment)
        }
    }
}

@Composable
fun ViewCount(item: Track, compact: Boolean = false, color: Color = colors.onSurfaceVariant,
              full: Boolean = false, emphasis: Boolean = false) {
    val count = LocalApp.current.model.views(item)
    val unit = when {
        compact -> ""
        count in 3..10 -> " مشاهدات"
        else -> " مشاهدة"
    }
    val text = (if (full) number(count) else briefNumber(count)) + unit
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(5.dp)) {
        Glyph(Mark.Eye, if (compact) 15.dp else 16.dp, color)
        Text(text, style = fonts.labelMedium, fontSize = if (compact) 11.sp else 11.5.sp,
            fontWeight = if (compact) FontWeight.SemiBold else if (emphasis) FontWeight.Medium else FontWeight.Normal,
            color = color, maxLines = 1, overflow = TextOverflow.Ellipsis)
    }
}

@Composable
fun Clock(value: Long, modifier: Modifier = Modifier, color: Color = colors.onSurfaceVariant, small: Boolean = false) {
    Text(clock(value), modifier, style = fonts.labelMedium.copy(textDirection = TextDirection.Ltr),
        fontSize = if (small) 10.sp else 11.5.sp, color = color, maxLines = 1)
}

@Composable
fun DurationTag(item: Track, modifier: Modifier = Modifier) {
    Box(modifier.clip(RoundedCornerShape(5.dp)).background(Color.Black.copy(.75f)).padding(horizontal = 6.dp)) {
        Clock(item.duration, color = Color.White, small = true)
    }
}

@Composable
fun ReelTag(modifier: Modifier = Modifier, bright: Boolean = false) {
    Row(modifier.clip(RoundedCornerShape(7.dp)).background(if (bright) Ember else Color.Black.copy(.52f))
        .padding(horizontal = 7.dp, vertical = 3.dp), verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)) {
        Glyph(Mark.Reel, 13.dp, Color.White, true)
        Text("ريلز", style = fonts.labelSmall, fontSize = 9.5.sp, lineHeight = 14.sp, color = Color.White, fontWeight = FontWeight.SemiBold)
    }
}

@Composable
fun ResumeStrip(item: Track, modifier: Modifier = Modifier) {
    val pos = LocalApp.current.model.user.positions[item.id] ?: 0L
    if (pos > 0L) {
        Box(modifier.fillMaxWidth().height(3.dp).background(Color.White.copy(.27f))) {
            Box(Modifier.fillMaxWidth((pos.toFloat() / item.duration).coerceIn(0f, 1f)).fillMaxHeight().align(Alignment.CenterEnd).background(Ember))
        }
    }
}

@Composable
fun ReelCard(item: Track, modifier: Modifier = Modifier) {
    val app = LocalApp.current
    Box(modifier.aspectRatio(.665f).clip(RoundedCornerShape(14.dp))
        .semantics { contentDescription = item.title }.clickable(role = Role.Button) { app.play(item) }) {
        Cover(item, Modifier.matchParentSize())
        Box(Modifier.matchParentSize().background(fadeUp))
        ReelTag(Modifier.align(Alignment.TopStart).padding(8.dp))
        Box(Modifier.align(Alignment.BottomStart).padding(horizontal = 10.dp, vertical = 9.dp)) {
            ViewCount(item, compact = true, color = Color.White)
        }
    }
}

@Composable
fun VideoRow(item: Track, onPlay: (() -> Unit)? = null) {
    val app = LocalApp.current
    Row(Modifier.fillMaxWidth().clickable { onPlay?.invoke() ?: app.play(item) }
        .padding(start = gutter, end = gutter - 6.dp, top = 7.dp, bottom = 7.dp),
        verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.fillMaxWidth(.39f).aspectRatio(16f / 9f).clip(RoundedCornerShape(12.dp))) {
            Cover(item, Modifier.matchParentSize())
            if (item.kind == Kind.Reel) ReelTag(Modifier.padding(6.dp))
            DurationTag(item, Modifier.align(Alignment.BottomEnd).padding(6.dp))
            ResumeStrip(item, Modifier.align(Alignment.BottomCenter))
        }
        Spacer(Modifier.width(13.dp))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(5.dp)) {
            Text(item.title, style = fonts.titleMedium, maxLines = 2, overflow = TextOverflow.Ellipsis)
            ViewCount(item)
        }
        VButton(Icons.Rounded.MoreVert, "خيارات ${item.title}", { app.options = item }, side = 30.dp, iconSize = 22.dp)
    }
}

@Composable
fun MediaRow(item: Track) { if (item.audio) SoundRow(item) else VideoRow(item) }

@Composable
fun EmptyBlock(icon: ImageVector, title: String, description: String, button: String? = null, action: (() -> Unit)? = null) {
    Column(Modifier.fillMaxSize().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
        Box(Modifier.size(72.dp).background(colors.primary.copy(.10f), CircleShape), contentAlignment = Alignment.Center) {
            Icon(icon, null, tint = colors.primary, modifier = Modifier.size(34.dp))
        }
        Spacer(Modifier.height(18.dp))
        Text(title, style = fonts.titleLarge, textAlign = TextAlign.Center)
        Spacer(Modifier.height(7.dp))
        Text(description, style = fonts.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
        if (button != null && action != null) {
            Spacer(Modifier.height(17.dp))
            Button(action) { Text(button) }
        }
    }
}
