package com.agon.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.agon.app.*
import com.agon.app.data.*
import com.agon.app.ui.components.*
import com.agon.app.ui.theme.Overlay

@Composable
fun Choices(titles: List<String>, chosen: Int, modifier: Modifier = Modifier, onChange: (Int) -> Unit) {
    val inset = when {
        titles.size < 4 -> 16.dp
        LocalConfiguration.current.screenWidthDp < 380 -> 10.dp
        else -> 12.dp
    }
    Row(modifier.horizontalScroll(rememberScrollState()).padding(horizontal = gutter, vertical = 6.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
        titles.forEachIndexed { index, name ->
            val active = index == chosen
            Box(Modifier.height(38.dp).clip(CircleShape)
                .background(if (active) colors.primary else colors.surfaceContainer)
                .semantics { selected = active }.clickable(role = Role.Tab) { onChange(index) }
                .padding(horizontal = inset), contentAlignment = Alignment.Center) {
                Text(name, style = fonts.labelMedium, color = if (active) colors.onPrimary else colors.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun NothingHere(saved: Boolean = false) {
    val app = LocalApp.current
    if (saved) {
        EmptyBlock(Icons.Rounded.BookmarkBorder, "لا توجد محفوظات", "اضغط على علامة الحفظ بجوار أي مقطع لتجده هنا.")
    } else EmptyBlock(Icons.Rounded.FolderOpen, "أضف ملفاتك", "اختر الفيديوهات والصوتيات من جهازك، وسيتولى موج ترتيبها تلقائيًا.", "اختيار ملفات", { app.adding = true })
}

@Composable
fun VideosScreen() {
    val app = LocalApp.current
    val vm = app.model
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    val entries = when (filter) {
        1 -> vm.videos.filter { it.personal }
        2 -> vm.videos.filter { vm.saved(it) }
        3 -> vm.videos.sortedByDescending { vm.views(it) }
        else -> vm.videos
    }
    ScrollOnReselect(list, Tab.VIDEOS)
    Column(Modifier.fillMaxSize()) {
        PageBar("الفيديوهات") { TopActions() }
        Choices(listOf("الكل", "من جهازي", "المحفوظات", "الأكثر مشاهدة"), filter) { filter = it }
        if (entries.isEmpty()) NothingHere(filter == 2) else {
            LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(top = 11.dp, bottom = 18.dp),
                verticalArrangement = Arrangement.spacedBy(17.dp)) {
                items(entries, key = { it.id }) { item ->
                    Column(Modifier.fillMaxWidth().padding(horizontal = gutter)) {
                        Box(Modifier.fillMaxWidth().aspectRatio(1.84f).clip(RoundedCornerShape(17.dp))
                            .clickable(role = Role.Button) { app.play(item) }) {
                            Cover(item, Modifier.matchParentSize())
                            Box(Modifier.matchParentSize().background(fadeUp))
                            DurationTag(item, Modifier.align(Alignment.BottomEnd).padding(12.dp))
                            Box(Modifier.align(Alignment.TopEnd).padding(9.dp)) { SaveButton(item, true, Overlay) }
                            Box(Modifier.align(Alignment.Center).size(47.dp).background(Overlay, CircleShape), contentAlignment = Alignment.Center) {
                                Icon(Icons.Rounded.PlayArrow, "تشغيل", Modifier.size(32.dp), Color.White)
                            }
                            ResumeStrip(item, Modifier.align(Alignment.BottomCenter))
                        }
                        Row(Modifier.fillMaxWidth().padding(top = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { app.play(item) }) {
                                Text(item.title, style = fonts.titleLarge, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(9.dp)) {
                                    ViewCount(item)
                                    if (item.personal) Text("•  من جهازي", color = colors.onSurfaceVariant, style = fonts.bodySmall)
                                }
                            }
                            VButton(Icons.Rounded.MoreVert, "تفاصيل الفيديو", { app.options = item }, side = 32.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ReelsGallery() {
    val app = LocalApp.current
    val vm = app.model
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val entries = when (filter) {
        1 -> vm.reels.filter { it.personal }
        2 -> vm.reels.filter { vm.saved(it) }
        else -> vm.reels
    }
    Column(Modifier.fillMaxSize()) {
        PageBar("ريلز", back = true) { TopActions() }
        Choices(listOf("الكل", "من جهازي", "المحفوظات"), filter) { filter = it }
        if (entries.isEmpty()) NothingHere(filter == 2) else {
            LazyVerticalGrid(columns = GridCells.Adaptive(143.dp), contentPadding = PaddingValues(horizontal = gutter, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(15.dp), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                items(entries, key = { it.id }) { item ->
                    Column {
                        ReelCard(item, Modifier.fillMaxWidth())
                        Row(Modifier.fillMaxWidth().padding(top = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                            Column(Modifier.weight(1f).clickable { app.play(item) }) {
                                Text(item.title, style = fonts.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Clock(item.duration)
                            }
                            VButton(Icons.Rounded.MoreVert, "تفاصيل الريلز", { app.options = item }, side = 28.dp, iconSize = 20.dp)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun LibraryScreen() {
    val app = LocalApp.current
    val vm = app.model
    var filter by rememberSaveable(app.showImports) { mutableIntStateOf(0) }
    val list = rememberLazyListState()
    ScrollOnReselect(list, Tab.LIBRARY)
    val entries = when (filter) {
        1 -> vm.user.saved.mapNotNull(vm::find)
        2 -> vm.user.history.mapNotNull(vm::find)
        else -> vm.user.files
    }
    Column(Modifier.fillMaxSize()) {
        PageBar("مكتبتي") {
            VButton(Icons.Rounded.Settings, "الإعدادات", { app.to("settings") }, side = 40.dp, bg = colors.surfaceContainer, iconSize = 22.dp)
            GlyphButton(Mark.Plus, "إضافة ملفات", { app.adding = true })
        }
        Choices(listOf("ملفاتي", "المحفوظات", "السجل"), filter) { filter = it }
        if (entries.isEmpty()) {
            if (filter == 2) EmptyBlock(Icons.Rounded.History, "سجل التشغيل فارغ", "ستجد هنا آخر ما شاهدته أو استمعت إليه.")
            else NothingHere(filter == 1)
        } else {
            LazyColumn(Modifier.fillMaxSize(), state = list, contentPadding = PaddingValues(vertical = 12.dp)) {
                items(entries, key = { it.id }) { MediaRow(it) }
            }
        }
    }
}

@Composable
fun SearchScreen() {
    val app = LocalApp.current
    val vm = app.model
    var filter by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    val focus = remember { FocusRequester() }
    val manager = LocalFocusManager.current
    val entries = remember(query, filter, vm.user.files) {
        val term = query.searchKey()
        vm.all.filter {
            (filter == 0 || it.kind == Kind.entries[filter - 1]) &&
                (term.isBlank() || (it.title + " " + it.artist + " " + it.description).searchKey().contains(term))
        }
    }
    LaunchedEffect(Unit) { focus.requestFocus() }
    Column(Modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().height(78.dp).padding(horizontal = gutter),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            GlyphButton(Mark.Back, "رجوع", app::back, bg = Color.Transparent)
            BasicTextField(
                value = query, onValueChange = { query = it },
                modifier = Modifier.weight(1f).focusRequester(focus),
                textStyle = fonts.titleSmall.copy(color = colors.onSurface), cursorBrush = SolidColor(colors.primary),
                singleLine = true, keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { manager.clearFocus() }),
                decorationBox = { text ->
                    Row(Modifier.fillMaxWidth().height(49.dp).background(colors.surfaceContainer, CircleShape)
                        .padding(start = 14.dp, end = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Glyph(Mark.Search, 19.dp, colors.onSurfaceVariant)
                        Spacer(Modifier.width(9.dp))
                        Box(Modifier.weight(1f)) {
                            if (query.isEmpty()) Text("ابحث في موج", color = colors.onSurfaceVariant, style = fonts.bodyMedium)
                            text()
                        }
                        if (query.isNotEmpty()) VButton(Icons.Rounded.Close, "مسح البحث", { query = "" }, iconSize = 19.dp)
                    }
                }
            )
        }
        Choices(listOf("الكل", "فيديوهات", "ريلز", "صوتيات"), filter) { filter = it }
        if (entries.isEmpty()) EmptyBlock(Icons.Rounded.ManageSearch, "لا توجد نتائج", "جرّب كتابة كلمة أخرى أو تغيير القسم.")
        else LazyColumn(Modifier.fillMaxSize(), contentPadding = PaddingValues(vertical = 11.dp)) {
            items(entries, key = { it.id }) { MediaRow(it) }
        }
    }
}
