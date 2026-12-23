package tcuongdz.neko.record.ui

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tcuongdz.neko.record.R
import tcuongdz.neko.record.data.AppTheme

// Brand palette in Material 3 roles. Used when dynamic color is not available
// (Android 11 and older), so the app keeps a full, readable color system.
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF1A73E8),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF001D36),
    secondary = Color(0xFF00639B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC2E7FF),
    onSecondaryContainer = Color(0xFF001E2F),
    tertiary = Color(0xFF6750A4),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFE8DEF8),
    onTertiaryContainer = Color(0xFF21005D),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    background = Color(0xFFFDFBFF),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFFDFBFF),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE1E2EC),
    onSurfaceVariant = Color(0xFF444746),
    outline = Color(0xFF747775),
    outlineVariant = Color(0xFFC4C7C5)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF003063),
    primaryContainer = Color(0xFF004A77),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFF9CCAFF),
    onSecondary = Color(0xFF003354),
    secondaryContainer = Color(0xFF004A77),
    onSecondaryContainer = Color(0xFFC2E7FF),
    tertiary = Color(0xFFD0BCFF),
    onTertiary = Color(0xFF381E72),
    tertiaryContainer = Color(0xFF4F378B),
    onTertiaryContainer = Color(0xFFE8DEF8),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    background = Color(0xFF131314),
    onBackground = Color(0xFFE3E3E3),
    surface = Color(0xFF131314),
    onSurface = Color(0xFFE3E3E3),
    surfaceVariant = Color(0xFF444746),
    onSurfaceVariant = Color(0xFFC4C7C5),
    outline = Color(0xFF8E918F),
    outlineVariant = Color(0xFF444746)
)

// ---- cute theme: cream paper, pastel mint/pink/yellow, warm brown text ----

// Cream theme, sampled from the NekoAutolive web page.
private val CuteLightColorScheme = lightColorScheme(
    primary = Color(0xFF7A58C9),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFF3EFFE),
    onPrimaryContainer = Color(0xFF6B48B8),
    secondary = Color(0xFF1E825C),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFE6F7F0),
    onSecondaryContainer = Color(0xFF1E825C),
    tertiary = Color(0xFFC86D1F),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFFFF6DF),
    onTertiaryContainer = Color(0xFFC86D1F),
    error = Color(0xFFD94E67),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFFFEFF2),
    onErrorContainer = Color(0xFFD94E67),
    background = Color(0xFFFFFDF9),
    onBackground = Color(0xFF4B3B31),
    surface = Color(0xFFFFFDF9),
    onSurface = Color(0xFF4B3B31),
    surfaceVariant = Color(0xFFF2E9DB),
    onSurfaceVariant = Color(0xFF8D7B6D),
    outline = Color(0xFFE4D6BF),
    outlineVariant = Color(0xFFF0EAE1),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFFFFDF9),
    surfaceContainer = Color(0xFFFFFAF1),
    surfaceContainerHigh = Color(0xFFF7F3EB),
    surfaceContainerHighest = Color(0xFFF2E9DB)
)

// Cocoa theme, sampled from the dark palette of the web page.
private val CuteDarkColorScheme = darkColorScheme(
    primary = Color(0xFFCDB8FF),
    onPrimary = Color(0xFF2B1B54),
    primaryContainer = Color(0xFF40335E),
    onPrimaryContainer = Color(0xFFCDB8FF),
    secondary = Color(0xFF8FE3BE),
    onSecondary = Color(0xFF0E3B2E),
    secondaryContainer = Color(0xFF1F3A31),
    onSecondaryContainer = Color(0xFF8FE3BE),
    tertiary = Color(0xFFFFCB7A),
    onTertiary = Color(0xFF4A3210),
    tertiaryContainer = Color(0xFF4A3A1D),
    onTertiaryContainer = Color(0xFFFFCB7A),
    error = Color(0xFFFFB4C2),
    onError = Color(0xFF4A2A33),
    errorContainer = Color(0xFF4A2A33),
    onErrorContainer = Color(0xFFFFB4C2),
    background = Color(0xFF241C1A),
    onBackground = Color(0xFFF8EBDD),
    surface = Color(0xFF241C1A),
    onSurface = Color(0xFFF8EBDD),
    surfaceVariant = Color(0xFF352A27),
    onSurfaceVariant = Color(0xFFCDB9A8),
    outline = Color(0xFF6A5A4E),
    outlineVariant = Color(0xFF4A3B35),
    surfaceContainerLowest = Color(0xFF352A27),
    surfaceContainerLow = Color(0xFF2B2220),
    surfaceContainer = Color(0xFF30261F),
    surfaceContainerHigh = Color(0xFF3B2F27),
    surfaceContainerHighest = Color(0xFF46392F)
)

// The Material 3 shape scale, at the spec values: 4 / 8 / 12 / 16 / 28.
val NekoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(16.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// One spacing scale for the Material screens. Screens use these values instead
// of raw dp, so margins and gaps match on every screen.
object NekoSpacing {
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
}

// The cute scale: much rounder, like the web UI.
val CuteShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val CuteFont = FontFamily(
    Font(R.font.baloo_regular, FontWeight.Normal),
    Font(R.font.baloo_medium, FontWeight.Medium),
    Font(R.font.baloo_semibold, FontWeight.SemiBold),
    Font(R.font.baloo_bold, FontWeight.Bold),
    Font(R.font.baloo_extrabold, FontWeight.ExtraBold)
)

private val CuteTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        displayMedium = base.displayMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        displaySmall = base.displaySmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        headlineLarge = base.headlineLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        headlineMedium = base.headlineMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        headlineSmall = base.headlineSmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        titleMedium = base.titleMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.Medium),
        bodyMedium = base.bodyMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.Normal),
        bodySmall = base.bodySmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.Normal),
        labelLarge = base.labelLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold)
    )
}

/** True when the cute theme is on. Screens use it for cards, bars and dots. */
val LocalCuteTheme = staticCompositionLocalOf { false }

@Composable
fun NekoRecordTheme(
    appTheme: AppTheme = AppTheme.MATERIAL,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val cute = appTheme == AppTheme.CUTE
    val colorScheme = when {
        cute && darkTheme -> CuteDarkColorScheme
        cute -> CuteLightColorScheme
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    CompositionLocalProvider(LocalCuteTheme provides cute) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = if (cute) CuteTypography else Typography(),
            shapes = if (cute) CuteShapes else NekoShapes,
            content = content
        )
    }
}
