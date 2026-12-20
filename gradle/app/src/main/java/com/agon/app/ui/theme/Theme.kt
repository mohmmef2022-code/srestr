package com.agon.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextDirection
import androidx.compose.ui.unit.sp
import com.agon.app.R

private val Dark = darkColorScheme(
    primary = Ember, onPrimary = Color.White, primaryContainer = Color(0xFF472618), onPrimaryContainer = Color(0xFFFFAA7E),
    secondary = Color(0xFFFFAF7C), onSecondary = Night, secondaryContainer = Color(0xFF32231E), onSecondaryContainer = Ember,
    tertiary = Color(0xFF6ECFC0), background = Night, surface = Night, onSurface = WhiteInk, onBackground = WhiteInk,
    surfaceVariant = Color(0xFF202129), onSurfaceVariant = Smoke, surfaceContainerLowest = Color(0xFF090A0E),
    surfaceContainerLow = Color(0xFF14151B), surfaceContainer = Color(0xFF1B1C23), surfaceContainerHigh = Color(0xFF24262E),
    surfaceContainerHighest = Color(0xFF30313A), outline = Color(0xFF555863), outlineVariant = Color(0xFF282A33),
    error = Color(0xFFFF796D), inverseSurface = WhiteInk, inverseOnSurface = Night, inversePrimary = Color(0xFFB93F08)
)
private val Light = lightColorScheme(
    primary = Color(0xFFCC440A), onPrimary = Color.White, primaryContainer = Color(0xFFFFE5D7), onPrimaryContainer = Color(0xFF923304),
    secondary = Color(0xFF9C4515), secondaryContainer = Color(0xFFFFE8DC), onSecondaryContainer = Color(0xFFA73B08),
    tertiary = Color(0xFF167764), background = Color(0xFFF9F9FC), surface = Color(0xFFF9F9FC), onSurface = Night, onBackground = Night,
    surfaceVariant = Color(0xFFEDEEF3), onSurfaceVariant = Color(0xFF626573), surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color.White, surfaceContainer = Color(0xFFEEEFF3), surfaceContainerHigh = Color(0xFFE7E8EE),
    surfaceContainerHighest = Color(0xFFD8DBE5), outline = Color(0xFF858793), outlineVariant = Color(0xFFE0E2E9),
    inverseSurface = Color(0xFF191A20), inverseOnSurface = WhiteInk, inversePrimary = Ember
)

val Alexandria = FontFamily(
    Font(R.font.alexandria_regular, FontWeight.Normal), Font(R.font.alexandria_medium, FontWeight.Medium),
    Font(R.font.alexandria_semibold, FontWeight.SemiBold), Font(R.font.alexandria_bold, FontWeight.Bold),
    Font(R.font.alexandria_extrabold, FontWeight.ExtraBold)
)

private fun style(size: Int, height: Int, weight: FontWeight) = TextStyle(
    fontFamily = Alexandria, fontWeight = weight, fontSize = size.sp, lineHeight = height.sp,
    letterSpacing = 0.sp, textDirection = TextDirection.ContentOrRtl,
    platformStyle = PlatformTextStyle(includeFontPadding = false),
    lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.None)
)
private val Type = Typography(
    displayLarge = style(40, 56, FontWeight.ExtraBold), displayMedium = style(34, 48, FontWeight.Bold),
    displaySmall = style(30, 44, FontWeight.Bold), headlineLarge = style(27, 39, FontWeight.ExtraBold),
    headlineMedium = style(23, 35, FontWeight.Bold), headlineSmall = style(21, 33, FontWeight.Bold),
    titleLarge = style(18, 28, FontWeight.Bold), titleMedium = style(15, 24, FontWeight.SemiBold),
    titleSmall = style(14, 22, FontWeight.SemiBold), bodyLarge = style(15, 25, FontWeight.Normal),
    bodyMedium = style(13, 22, FontWeight.Normal), bodySmall = style(12, 20, FontWeight.Normal),
    labelLarge = style(14, 22, FontWeight.SemiBold), labelMedium = style(12, 19, FontWeight.Medium),
    labelSmall = style(11, 17, FontWeight.Medium)
)

@Composable
fun AgonAppTheme(darkTheme: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = if (darkTheme) Dark else Light, typography = Type, content = content)
}
