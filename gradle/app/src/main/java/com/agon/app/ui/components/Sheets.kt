package com.agon.app.ui.components

import android.content.ActivityNotFoundException
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.agon.app.*
import com.agon.app.data.Track
import com.agon.app.data.clock
import com.agon.app.data.number
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun Panel(onDismiss: () -> Unit, block: @Composable ColumnScope.() -> Unit) {
    ModalBottomSheet(onDismissRequest = onDismiss, sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        containerColor = colors.surfaceContainerLow, contentColor = colors.onSurface,
        shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp),
        dragHandle = { Box(Modifier.padding(vertical = 13.dp).size(39.dp, 4.dp).background(colors.outline, CircleShape)) }) {
        Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(bottom = 20.dp), content = block)
    }
}

@Composable
fun OptionRow(icon: ImageVector, label: String, caption: String? = null, tint: Color = colors.onSurface,
              onClick: () -> Unit) {
    Row(Modifier.fillMaxWidth().clickable(onClick = onClick).padding(horizontal = 21.dp, vertical = 13.dp),
        horizontalArrangement = Arrangement.spacedBy(15.dp), verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, null, tint = tint, modifier = Modifier.size(25.dp))
        Column(Modifier.weight(1f)) {
            Text(label, style = fonts.titleSmall, color = tint)
            if (caption != null) Text(caption, style = fonts.bodySmall, color = colors.onSurfaceVariant)
        }
        Glyph(Mark.Next, 17.dp, colors.onSurfaceVariant)
    }
}

@Composable
fun Details(item: Track) {
    val vm = LocalApp.current.model
    Row(Modifier.fillMaxWidth().padding(horizontal = 19.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(13.dp)) {
        Cover(item, Modifier.size(if (item.audio) 70.dp else 98.dp, 68.dp).clip(RoundedCornerShape(12.dp)))
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(item.title, style = fonts.titleMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
            Text("${item.kind.label}  •  ${clock(item.duration)}  •  ${if (item.personal) "من جهازي" else "مكتبة موج"}",
                style = fonts.bodySmall, color = colors.onSurfaceVariant)
        }
    }
    Column(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 9.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
        if (item.description.isNotBlank() || item.artist.isNotBlank()) {
            Text(item.description.ifBlank { item.artist }, style = fonts.bodyMedium, color = colors.onSurfaceVariant)
        }
        if (!item.audio) ViewCount(item, full = true, color = colors.onSurface, emphasis = true)
        else Text("مرات التشغيل: ${number(vm.views(item))}", style = fonts.labelMedium)
        val specs = buildList {
            if (item.fileType.isNotEmpty()) add(item.fileType)
            if (!item.audio && item.width > 0) add("${item.width} × ${item.height}")
            if (item.size > 0) add(String.format(Locale.US, "%.1f", item.size / 1048576.0) + " م.ب")
        }
        if (specs.isNotEmpty()) Text(specs.joinToString("   •   "), style = fonts.labelMedium, color = colors.onSurfaceVariant)
        if (!item.personal && !item.audio) {
            Text("على هذا الجهاز: ${number(vm.user.views[item.id] ?: 0)} مشاهدة", style = fonts.bodySmall, color = colors.onSurfaceVariant)
        }
    }
    HorizontalDivider(Modifier.padding(horizontal = 20.dp, vertical = 7.dp), color = colors.outlineVariant)
}

@Composable
fun AppSheets() {
    val app = LocalApp.current
    val vm = app.model
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments(), vm::importFiles)
    fun pick(type: String) {
        app.adding = false
        try { picker.launch(arrayOf(type)) } catch (_: ActivityNotFoundException) {
            vm.messages.trySend("لا يوجد تطبيق لاختيار الملفات على الجهاز")
        }
    }
    if (app.adding) Panel({ app.adding = false }) {
        Text("إضافة إلى المكتبة", style = fonts.headlineSmall, modifier = Modifier.padding(horizontal = 20.dp, vertical = 9.dp))
        OptionRow(Icons.Rounded.VideoFile, "اختيار فيديوهات", "تُصنّف المقاطع الأقل من 3 دقائق كريلز تلقائيًا.") { pick("video/*") }
        OptionRow(Icons.Rounded.AudioFile, "اختيار موسيقى وصوتيات", "أضف مقطعًا أو أكثر من ملفات جهازك.") { pick("audio/*") }
    }
    if (vm.importing) Dialog(onDismissRequest = {}, properties = DialogProperties(dismissOnClickOutside = false, dismissOnBackPress = false)) {
        Row(Modifier.clip(RoundedCornerShape(20.dp)).background(colors.surfaceContainerLow).padding(27.dp),
            verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            CircularProgressIndicator(Modifier.size(26.dp), strokeWidth = 3.dp)
            Text("جارٍ فحص الملفات وتصنيفها…", style = fonts.titleSmall)
        }
    }
    app.options?.let { item ->
        Panel({ app.options = null }) {
            Details(item)
            val saved = vm.saved(item)
            if (vm.video.id != item.id) {
                OptionRow(Icons.Rounded.PlayArrow, "تشغيل") { app.play(item) }
            }
            OptionRow(if (saved) Icons.Rounded.Bookmark else Icons.Rounded.BookmarkBorder,
                if (saved) "إزالة من المحفوظات" else "حفظ في مكتبتي") {
                vm.bookmark(item)
                app.options = null
            }
            if (item.personal && vm.video.id != item.id) {
                OptionRow(Icons.Rounded.DeleteOutline, "إزالة من المكتبة", tint = colors.error) {
                    app.options = null
                    app.removing = item
                }
            }
        }
    }
    app.removing?.let { item ->
        Confirm("إزالة من المكتبة؟", "سيُزال «${item.title}» من موج فقط ولن يُحذف الملف الأصلي من الجهاز.", "إزالة", { app.removing = null }) {
            vm.remove(item)
            app.removing = null
        }
    }
}

@Composable
fun Confirm(title: String, body: String, accept: String, cancel: () -> Unit, confirm: () -> Unit) {
    AlertDialog(onDismissRequest = cancel, title = { Text(title, style = fonts.titleLarge) },
        text = { Text(body, style = fonts.bodyMedium) },
        confirmButton = { TextButton(confirm) { Text(accept, color = colors.error) } },
        dismissButton = { TextButton(cancel) { Text("إلغاء", color = colors.onSurface) } },
        containerColor = colors.surfaceContainerLow)
}
