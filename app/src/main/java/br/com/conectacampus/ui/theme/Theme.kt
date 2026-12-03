package br.com.conectacampus.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import br.com.conectacampus.R
import br.com.conectacampus.model.ItemKind

// ------------------------------------------------------------------ palette

object Palette {
    val Lime = Color(0xFFC8F031)
    val LimeDeep = Color(0xFF5E8C00)
    val Violet = Color(0xFF9B7BFF)
    val VioletDeep = Color(0xFF5B3DF5)
    val Coral = Color(0xFFFF7A59)
    val Cyan = Color(0xFF38BDF8)
    val Pink = Color(0xFFF472B6)
    val Amber = Color(0xFFFBBF24)
    val Teal = Color(0xFF2DD4BF)

    val Night = Color(0xFF0A0B10)
    val Night1 = Color(0xFF12141C)
    val Night2 = Color(0xFF181B26)
    val Night3 = Color(0xFF222636)
    val NightLine = Color(0xFF2B3042)
    val Snow = Color(0xFFF2F4FA)
    val Mist = Color(0xFF9AA1B5)

    val Paper = Color(0xFFF4F5FA)
    val Paper2 = Color(0xFFECEEF5)
    val Paper3 = Color(0xFFE2E5EF)
    val PaperLine = Color(0xFFD7DBE7)
    val Ink = Color(0xFF0E1018)
    val Slate = Color(0xFF596078)
}

@Immutable
data class CampusColors(
    val isDark: Boolean,
    val brand: Brush,
    val aurora: List<Color>,
    val glass: Color,
    val success: Color,
    val warning: Color,
    val danger: Color,
)

val LocalCampusColors = staticCompositionLocalOf {
    CampusColors(true, Brush.linearGradient(listOf(Palette.Lime, Palette.Teal)), emptyList(), Color.White.copy(.06f), Palette.Lime, Palette.Amber, Palette.Coral)
}

object CampusTheme {
    val colors: CampusColors
        @Composable @ReadOnlyComposable get() = LocalCampusColors.current
}

/** Cada módulo tem sua cor; no tema claro usamos tons profundos para manter contraste. */
@Composable
@ReadOnlyComposable
fun kindColor(kind: ItemKind): Color {
    val dark = LocalCampusColors.current.isDark
    return when (kind) {
        ItemKind.REQUEST -> if (dark) Palette.Coral else Color(0xFFE0442B)
        ItemKind.OFFER -> if (dark) Palette.Lime else Palette.LimeDeep
        ItemKind.RIDE -> if (dark) Palette.Cyan else Color(0xFF0377B8)
        ItemKind.SQUAD -> if (dark) Palette.Violet else Palette.VioletDeep
        ItemKind.MARKET -> if (dark) Palette.Amber else Color(0xFFB45F06)
        ItemKind.EVENT -> if (dark) Palette.Pink else Color(0xFFC0267A)
        ItemKind.LOST_FOUND -> if (dark) Palette.Teal else Color(0xFF0B8174)
    }
}

private val DarkScheme = darkColorScheme(
    primary = Palette.Lime,
    onPrimary = Palette.Night,
    primaryContainer = Color(0xFF2A3410),
    onPrimaryContainer = Palette.Lime,
    secondary = Palette.Violet,
    onSecondary = Palette.Night,
    secondaryContainer = Color(0xFF2A2350),
    onSecondaryContainer = Color(0xFFD9CEFF),
    tertiary = Palette.Coral,
    onTertiary = Palette.Night,
    background = Palette.Night,
    onBackground = Palette.Snow,
    surface = Palette.Night1,
    onSurface = Palette.Snow,
    surfaceVariant = Palette.Night2,
    onSurfaceVariant = Palette.Mist,
    surfaceContainerLowest = Palette.Night,
    surfaceContainerLow = Palette.Night1,
    surfaceContainer = Palette.Night2,
    surfaceContainerHigh = Palette.Night3,
    surfaceContainerHighest = Color(0xFF2A2F42),
    outline = Palette.NightLine,
    outlineVariant = Color(0xFF1F2333),
    error = Color(0xFFFF6B6B),
    inverseSurface = Palette.Snow,
    inverseOnSurface = Palette.Night,
)

private val LightScheme = lightColorScheme(
    primary = Palette.VioletDeep,
    onPrimary = Color.White,
    primaryContainer = Color(0xFFE7E1FF),
    onPrimaryContainer = Color(0xFF24126E),
    secondary = Palette.LimeDeep,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE6F7B4),
    onSecondaryContainer = Color(0xFF243800),
    tertiary = Color(0xFFE0442B),
    background = Palette.Paper,
    onBackground = Palette.Ink,
    surface = Color.White,
    onSurface = Palette.Ink,
    surfaceVariant = Palette.Paper2,
    onSurfaceVariant = Palette.Slate,
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFAFAFD),
    surfaceContainer = Palette.Paper2,
    surfaceContainerHigh = Palette.Paper3,
    surfaceContainerHighest = Color(0xFFD9DDEA),
    outline = Palette.PaperLine,
    outlineVariant = Color(0xFFE6E8F0),
    error = Color(0xFFD92D20),
    inverseSurface = Palette.Ink,
    inverseOnSurface = Palette.Snow,
)

// --------------------------------------------------------------- typography

val Display = FontFamily(
    Font(R.font.space_grotesk_500, FontWeight.Medium),
    Font(R.font.space_grotesk_700, FontWeight.Bold),
)

val Body = FontFamily(
    Font(R.font.jakarta_400, FontWeight.Normal),
    Font(R.font.jakarta_500, FontWeight.Medium),
    Font(R.font.jakarta_600, FontWeight.SemiBold),
    Font(R.font.jakarta_700, FontWeight.Bold),
    Font(R.font.jakarta_800, FontWeight.ExtraBold),
)

private val CampusTypography = Typography(
    displayLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 52.sp, lineHeight = 54.sp, letterSpacing = (-1.6).sp),
    displayMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 42.sp, lineHeight = 46.sp, letterSpacing = (-1.2).sp),
    displaySmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 38.sp, letterSpacing = (-0.8).sp),
    headlineLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.6).sp),
    headlineMedium = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 26.sp, lineHeight = 30.sp, letterSpacing = (-0.4).sp),
    headlineSmall = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 27.sp, letterSpacing = (-0.3).sp),
    titleLarge = TextStyle(fontFamily = Display, fontWeight = FontWeight.Bold, fontSize = 19.sp, lineHeight = 24.sp, letterSpacing = (-0.2).sp),
    titleMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 19.sp),
    bodyLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 20.sp),
    bodySmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 14.sp, lineHeight = 18.sp),
    labelMedium = TextStyle(fontFamily = Body, fontWeight = FontWeight.SemiBold, fontSize = 12.sp, lineHeight = 16.sp),
    labelSmall = TextStyle(fontFamily = Body, fontWeight = FontWeight.Bold, fontSize = 10.5.sp, lineHeight = 14.sp, letterSpacing = 0.6.sp),
)

private val CampusShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(34.dp),
)

@Composable
fun ConectaCampusTheme(dark: Boolean, content: @Composable () -> Unit) {
    val colors = if (dark) {
        CampusColors(
            isDark = true,
            brand = Brush.linearGradient(listOf(Palette.Lime, Color(0xFF6EE7B7))),
            aurora = listOf(Palette.Violet, Palette.Lime, Palette.Cyan, Palette.Pink),
            glass = Color.White.copy(alpha = .06f),
            success = Palette.Lime, warning = Palette.Amber, danger = Palette.Coral,
        )
    } else {
        CampusColors(
            isDark = false,
            brand = Brush.linearGradient(listOf(Palette.VioletDeep, Color(0xFF9B5CF6))),
            aurora = listOf(Palette.VioletDeep, Color(0xFFB4E31B), Palette.Cyan, Palette.Pink),
            glass = Color.Black.copy(alpha = .04f),
            success = Palette.LimeDeep, warning = Color(0xFFB45F06), danger = Color(0xFFE0442B),
        )
    }
    CompositionLocalProvider(LocalCampusColors provides colors) {
        val scheme = if (dark) DarkScheme else LightScheme
        MaterialTheme(colorScheme = scheme, typography = CampusTypography, shapes = CampusShapes) {
            // Texto fora de Surface herda a cor certa do tema (sem preto no modo escuro).
            CompositionLocalProvider(LocalContentColor provides scheme.onBackground, content = content)
        }
    }
}
