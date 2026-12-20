package com.agon.app.ui.screens

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.agon.app.LocalApp
import com.agon.app.R
import com.agon.app.ui.components.*

@Composable
fun SettingsScreen() {
    val model = LocalApp.current.model
    var clearing by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
        PageBar("الإعدادات", back = true)
        Setting(Icons.Rounded.LightMode, "المظهر الفاتح", "استخدم ألوانًا فاتحة بدل المظهر الداكن.", model.user.lightMode, model::changeTheme)
        Setting(Icons.Rounded.History, "تذكّر موضع الفيديو", "تابع الفيديوهات الطويلة من حيث توقفت.", model.user.rememberProgress, model::rememberVideo)
        if (model.user.history.isNotEmpty() || model.user.positions.isNotEmpty()) {
            OptionRow(Icons.Rounded.DeleteSweep, "مسح سجل التشغيل", tint = colors.error) { clearing = true }
        }
        Column(Modifier.fillMaxWidth().padding(gutter).background(colors.surfaceContainer, RoundedCornerShape(19.dp)).padding(22.dp),
            horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Image(painterResource(R.drawable.mawj), "موج", Modifier.size(56.dp))
            Text("موج", style = fonts.headlineMedium)
            Text("تُحفظ مكتبتك على جهازك. تُصنّف الفيديوهات الأقصر من 3 دقائق كريلز، وتبقى المقاطع من 3 دقائق فأكثر في قسم الفيديوهات.",
                style = fonts.bodyMedium, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            HorizontalDivider(color = colors.outlineVariant)
            Text("تتضمن مكتبة موج وسائط للتجربة بأعداد مشاهدات أولية. تُحسب مشاهداتك الجديدة محليًا بدءًا من التشغيل الفعلي.",
                style = fonts.bodySmall, color = colors.onSurfaceVariant, textAlign = TextAlign.Center)
            Text("لقطات مرخّصة من Mixkit • خط الإسكندرية", style = fonts.labelSmall, color = colors.onSurfaceVariant)
        }
    }
    if (clearing) Confirm("مسح سجل التشغيل؟", "ستُمسح المقاطع الأخيرة ومواضع التوقف دون أن تتأثر ملفاتك أو محفوظاتك.", "مسح", { clearing = false }) {
        model.clearHistory()
        clearing = false
    }
}

@Composable
private fun Setting(icon: ImageVector, title: String, caption: String, checked: Boolean, change: (Boolean) -> Unit) {
    Row(Modifier.fillMaxWidth().toggleable(checked, role = Role.Switch, onValueChange = change)
        .padding(horizontal = gutter, vertical = 18.dp),
        verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(14.dp)) {
        Icon(icon, null, tint = colors.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = fonts.titleMedium)
            Text(caption, style = fonts.bodySmall, color = colors.onSurfaceVariant)
        }
        Switch(checked, onCheckedChange = null)
    }
}
