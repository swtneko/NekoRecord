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
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import tcuongdz.neko.record.R
import tcuongdz.neko.record.data.AppTheme
import tcuongdz.neko.record.data.CuteColorTheme
import tcuongdz.neko.record.data.CutePattern

// Brand palette in Material 3 Expressive roles (used on Android 11 and older;
// Android 12+ uses system dynamic color).
private val LightColorScheme = lightColorScheme(
    primary = Color(0xFF0B57D0),
    onPrimary = Color(0xFFFFFFFF),
    primaryContainer = Color(0xFFD3E3FD),
    onPrimaryContainer = Color(0xFF041E49),
    secondary = Color(0xFF00639B),
    onSecondary = Color(0xFFFFFFFF),
    secondaryContainer = Color(0xFFC2E7FF),
    onSecondaryContainer = Color(0xFF001D35),
    tertiary = Color(0xFF146C2E),
    onTertiary = Color(0xFFFFFFFF),
    tertiaryContainer = Color(0xFFC4EED0),
    onTertiaryContainer = Color(0xFF072711),
    error = Color(0xFFB3261E),
    onError = Color(0xFFFFFFFF),
    errorContainer = Color(0xFFF9DEDC),
    onErrorContainer = Color(0xFF410E0B),
    background = Color(0xFFF8F9FD),
    onBackground = Color(0xFF1A1C1E),
    surface = Color(0xFFF8F9FD),
    onSurface = Color(0xFF1A1C1E),
    surfaceVariant = Color(0xFFE0E3EB),
    onSurfaceVariant = Color(0xFF44474E),
    outline = Color(0xFF74777F),
    outlineVariant = Color(0xFFC4C6D0),
    surfaceContainerLowest = Color(0xFFFFFFFF),
    surfaceContainerLow = Color(0xFFF3F5FA),
    surfaceContainer = Color(0xFFEDEFF5),
    surfaceContainerHigh = Color(0xFFE7E9F0),
    surfaceContainerHighest = Color(0xFFE1E3EA)
)

private val DarkColorScheme = darkColorScheme(
    primary = Color(0xFFA8C7FA),
    onPrimary = Color(0xFF062E6F),
    primaryContainer = Color(0xFF0842A0),
    onPrimaryContainer = Color(0xFFD3E3FD),
    secondary = Color(0xFF7FCFFF),
    onSecondary = Color(0xFF003355),
    secondaryContainer = Color(0xFF004A77),
    onSecondaryContainer = Color(0xFFC2E7FF),
    tertiary = Color(0xFF6DD58C),
    onTertiary = Color(0xFF0A3818),
    tertiaryContainer = Color(0xFF0F5223),
    onTertiaryContainer = Color(0xFFC4EED0),
    error = Color(0xFFF2B8B5),
    onError = Color(0xFF601410),
    errorContainer = Color(0xFF8C1D18),
    onErrorContainer = Color(0xFFF9DEDC),
    background = Color(0xFF111318),
    onBackground = Color(0xFFE2E2E9),
    surface = Color(0xFF111318),
    onSurface = Color(0xFFE2E2E9),
    surfaceVariant = Color(0xFF44474E),
    onSurfaceVariant = Color(0xFFC4C6D0),
    outline = Color(0xFF8E9099),
    outlineVariant = Color(0xFF44474E),
    surfaceContainerLowest = Color(0xFF0C0E13),
    surfaceContainerLow = Color(0xFF191C22),
    surfaceContainer = Color(0xFF1D2026),
    surfaceContainerHigh = Color(0xFF282A30),
    surfaceContainerHighest = Color(0xFF33353B)
)

private val GlassLightScheme = lightColorScheme(
    primary = Color(0xFF315D9B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8E5FF),
    onPrimaryContainer = Color(0xFF001B3D),
    secondary = Color(0xFF526071),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD6E4F7),
    onSecondaryContainer = Color(0xFF0F1D2A),
    tertiary = Color(0xFF655A8E),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFE9DDFF),
    onTertiaryContainer = Color(0xFF21134A),
    background = Color(0xFFF4F7FC),
    onBackground = Color(0xFF191C20),
    surface = Color(0xFFF4F7FC),
    onSurface = Color(0xFF191C20),
    surfaceVariant = Color(0xFFE8EEF8),
    onSurfaceVariant = Color(0xFF42474E),
    outline = Color(0xFF73777E),
    outlineVariant = Color(0xFFC3C8D0)
)

private val GlassDarkScheme = darkColorScheme(
    primary = Color(0xFFA8C7FF),
    onPrimary = Color(0xFF002F67),
    primaryContainer = Color(0xFF17477F),
    onPrimaryContainer = Color(0xFFD8E5FF),
    secondary = Color(0xFFB9C8DC),
    onSecondary = Color(0xFF233140),
    secondaryContainer = Color(0xFF394958),
    onSecondaryContainer = Color(0xFFD6E4F7),
    tertiary = Color(0xFFD0BCFF),
    onTertiary = Color(0xFF35275E),
    tertiaryContainer = Color(0xFF4D416F),
    onTertiaryContainer = Color(0xFFE9DDFF),
    background = Color(0xFF0C1118),
    onBackground = Color(0xFFE2E6EE),
    surface = Color(0xFF0C1118),
    onSurface = Color(0xFFE2E6EE),
    surfaceVariant = Color(0xFF202A36),
    onSurfaceVariant = Color(0xFFC3C8D0),
    outline = Color(0xFF8D939D),
    outlineVariant = Color(0xFF414952)
)

private val BentoLightScheme = lightColorScheme(
    primary = Color(0xFFFF5A36),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9C7),
    onPrimaryContainer = Color(0xFF5A1D0A),
    secondary = Color(0xFF1F63B5),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFCFE6FF),
    onSecondaryContainer = Color(0xFF0B2F5A),
    tertiary = Color(0xFF1B7A4E),
    onTertiary = Color.White,
    background = Color(0xFFF5F2EB),
    onBackground = Color(0xFF1B1B1F),
    surface = Color.White,
    onSurface = Color(0xFF1B1B1F),
    surfaceVariant = Color(0xFFEDE8DE),
    onSurfaceVariant = Color(0xFF6B665B),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFBF9F4),
    surfaceContainer = Color(0xFFF1EDE4),
    surfaceContainerHigh = Color(0xFFEBE6DB),
    surfaceContainerHighest = Color(0xFFE2DCCE),
    outline = Color(0xFF8B8579),
    outlineVariant = Color(0xFFD9D3C7)
)

private val BentoDarkScheme = darkColorScheme(
    primary = Color(0xFFFF7A5C),
    onPrimary = Color(0xFF1B1B1B),
    primaryContainer = Color(0xFF5A1D0A),
    onPrimaryContainer = Color(0xFFFFD9C7),
    secondary = Color(0xFF8FC2FF),
    onSecondary = Color(0xFF0B2F5A),
    tertiary = Color(0xFF8FE0B8),
    onTertiary = Color(0xFF0B3A24),
    background = Color(0xFF141414),
    onBackground = Color(0xFFF2EFE8),
    surface = Color(0xFF1F1F1F),
    onSurface = Color(0xFFF2EFE8),
    surfaceVariant = Color(0xFF2A2A2A),
    onSurfaceVariant = Color(0xFFB3AEA3),
    surfaceContainerLowest = Color(0xFF101010),
    surfaceContainerLow = Color(0xFF1A1A1A),
    surfaceContainer = Color(0xFF242424),
    surfaceContainerHigh = Color(0xFF2E2E2E),
    surfaceContainerHighest = Color(0xFF383838),
    outline = Color(0xFF8A857B),
    outlineVariant = Color(0xFF3A3A3A)
)

private val BentoShapes = Shapes(
    extraSmall = RoundedCornerShape(10.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

private val AnimeScheme = darkColorScheme(
    primary = Color(0xFFFF7DBA),
    onPrimary = Color(0xFF5A0030),
    primaryContainer = Color(0xFF7C174D),
    onPrimaryContainer = Color(0xFFFFD9E7),
    secondary = Color(0xFFB9C8FF),
    onSecondary = Color(0xFF17265D),
    secondaryContainer = Color(0xFF303F78),
    onSecondaryContainer = Color(0xFFDEE2FF),
    tertiary = Color(0xFFFFB68A),
    onTertiary = Color(0xFF522000),
    tertiaryContainer = Color(0xFF753600),
    onTertiaryContainer = Color(0xFFFFDBC8),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    background = Color(0xFF100B18),
    onBackground = Color(0xFFF5DFF0),
    surface = Color(0xFF100B18),
    onSurface = Color(0xFFF5DFF0),
    surfaceVariant = Color(0xFF29203A),
    onSurfaceVariant = Color(0xFFD8C2D5),
    outline = Color(0xFFA38EA2),
    outlineVariant = Color(0xFF4A3B50)
)

private val GlassShapes = Shapes(
    extraSmall = RoundedCornerShape(12.dp),
    small = RoundedCornerShape(16.dp),
    medium = RoundedCornerShape(22.dp),
    large = RoundedCornerShape(28.dp),
    extraLarge = RoundedCornerShape(34.dp)
)

private val AnimeShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(8.dp),
    medium = RoundedCornerShape(12.dp),
    large = RoundedCornerShape(18.dp),
    extraLarge = RoundedCornerShape(24.dp)
)


/** Exact CSS variable equivalents from ngdep_webui-6dbyw2.py. */
data class CutePalette(
    val theme: CuteColorTheme,
    val isDark: Boolean,
    val bg: Color,
    val dot: Color,
    val card: Color,
    val line: Color,
    val jelly: Color,
    val field: Color,
    val off: Color,
    val on: Color,
    val tx: Color,
    val tx2: Color,
    val tx3: Color,
    val scrim: Color,
    val ac: Color,
    val acInk: Color,
    val acs: Color,
    val pk: Color = Color(0xFFFFEFF2),
    val pkInk: Color = Color(0xFFD94E67),
    val pkLine: Color = Color(0xFFFAD0D9),
    val pkJelly: Color = Color(0xFFF3B7C3),
    val mt: Color = Color(0xFFE6F7F0),
    val mtInk: Color = Color(0xFF1E825C),
    val mtLine: Color = Color(0xFFC6EAD9),
    val mtJelly: Color = Color(0xFFA9DBC3),
    val bt: Color = Color(0xFFFFF6DF),
    val btInk: Color = Color(0xFFC86D1F),
    val btLine: Color = Color(0xFFF7E2AF),
    val btJelly: Color = Color(0xFFEBCB85),
    val tr: Color = Color(0xFFF3EFFE),
    val trInk: Color = Color(0xFF6B48B8),
    val trLine: Color = Color(0xFFDDD3F7),
    val trJelly: Color = Color(0xFFC4B6EE),
    val er: Color = Color(0xFFFFE6DC),
    val erInk: Color = Color(0xFFC2410C),
    val erLine: Color = Color(0xFFF8C9B5),
    val erJelly: Color = Color(0xFFEDAA8E),
    val note: Color = Color(0xFFF7F3EB),
    val noteLine: Color = Color(0xFFE4D6BF),
    val ruled: Color = Color(0xFFEADFCB),
    val margin: Color = Color(0xFFF2B8C2)
) {
    /** color-mix(in srgb, var(--ac) 80%, #000) */
    val acBorder: Color get() = lerp(Color.Black, ac, 0.80f)
    /** color-mix(in srgb, var(--ac) 62%, #000) */
    val acJelly: Color get() = lerp(Color.Black, ac, 0.62f)
}

private val CuteCreamPalette = CutePalette(
    theme = CuteColorTheme.CREAM,
    isDark = false,
    bg = Color(0xFFFFFDF9),
    dot = Color(0xFFF2E9DB),
    card = Color(0xFFFFFFFF),
    line = Color(0xFFF0EAE1),
    jelly = Color(0xFFEFE8DC),
    field = Color(0xFFFFFAF1),
    off = Color(0xFFEDE6DA),
    on = Color(0xFF7ED6AC),
    tx = Color(0xFF4B3B31),
    tx2 = Color(0xFF8D7B6D),
    tx3 = Color(0xFFB9A999),
    scrim = Color(0x614B3B31),
    ac = Color(0xFF7A58C9),
    acInk = Color(0xFFFFFFFF),
    acs = Color(0xFFF3EFFE)
)

private val CutePeachPalette = CuteCreamPalette.copy(
    theme = CuteColorTheme.PEACH,
    bg = Color(0xFFFFF6F2),
    dot = Color(0xFFFBE1D6),
    line = Color(0xFFF6E0D8),
    jelly = Color(0xFFF2D5CB),
    field = Color(0xFFFFFAF7),
    off = Color(0xFFF1E1DA),
    ac = Color(0xFFDD5873),
    acs = Color(0xFFFFE9EE)
)

private val CuteMatchaPalette = CuteCreamPalette.copy(
    theme = CuteColorTheme.MATCHA,
    bg = Color(0xFFF8FBF2),
    dot = Color(0xFFE2EDD1),
    line = Color(0xFFE4ECD6),
    jelly = Color(0xFFD6E3C2),
    field = Color(0xFFFCFEF8),
    off = Color(0xFFE5EBDA),
    ac = Color(0xFF3F8750),
    acs = Color(0xFFE8F5E1)
)

private val CuteTaroPalette = CuteCreamPalette.copy(
    theme = CuteColorTheme.TARO,
    bg = Color(0xFFFAF7FF),
    dot = Color(0xFFE9E0FA),
    line = Color(0xFFE8E0F7),
    jelly = Color(0xFFDCD0F2),
    field = Color(0xFFFDFBFF),
    off = Color(0xFFE9E3F5),
    ac = Color(0xFF7A58C9),
    acs = Color(0xFFF0EAFE)
)

private val CuteButterPalette = CuteCreamPalette.copy(
    theme = CuteColorTheme.BUTTER,
    bg = Color(0xFFFFFBEE),
    dot = Color(0xFFF8EAC0),
    line = Color(0xFFF4E7BF),
    jelly = Color(0xFFEBD9A2),
    field = Color(0xFFFFFDF5),
    off = Color(0xFFF1E8CF),
    ac = Color(0xFFBE6E12),
    acs = Color(0xFFFFF1CF)
)

private val CuteSodaPalette = CuteCreamPalette.copy(
    theme = CuteColorTheme.SODA,
    bg = Color(0xFFF5FBFE),
    dot = Color(0xFFD9ECF6),
    line = Color(0xFFDDEBF3),
    jelly = Color(0xFFCBDFEB),
    field = Color(0xFFFAFDFF),
    off = Color(0xFFDEE9F0),
    ac = Color(0xFF2F82B3),
    acs = Color(0xFFE1F2FA)
)

private val CuteCocoaPalette = CutePalette(
    theme = CuteColorTheme.COCOA,
    isDark = true,
    bg = Color(0xFF241C1A),
    dot = Color(0xFF2F2522),
    card = Color(0xFF352A27),
    line = Color(0xFF4A3B35),
    jelly = Color(0xFF150F0E),
    field = Color(0xFF2B2220),
    off = Color(0xFF4A3C36),
    on = Color(0xFF47B58A),
    tx = Color(0xFFF8EBDD),
    tx2 = Color(0xFFCDB9A8),
    tx3 = Color(0xFF8F7C6E),
    scrim = Color(0x8C000000),
    ac = Color(0xFFB79CF2),
    acInk = Color(0xFF2B1B54),
    acs = Color(0xFF40335E),
    pk = Color(0xFF4A2A33),
    pkInk = Color(0xFFFFB4C2),
    pkLine = Color(0xFF6A3A47),
    pkJelly = Color(0xFF2F1A20),
    mt = Color(0xFF1F3A31),
    mtInk = Color(0xFF8FE3BE),
    mtLine = Color(0xFF2F5A4A),
    mtJelly = Color(0xFF14261F),
    bt = Color(0xFF4A3A1D),
    btInk = Color(0xFFFFCB7A),
    btLine = Color(0xFF6B5528),
    btJelly = Color(0xFF2E2410),
    tr = Color(0xFF35294F),
    trInk = Color(0xFFCDB8FF),
    trLine = Color(0xFF4D3C75),
    trJelly = Color(0xFF21183A),
    er = Color(0xFF4B2A1D),
    erInk = Color(0xFFFFB08A),
    erLine = Color(0xFF6F3F2C),
    erJelly = Color(0xFF2E180F),
    note = Color(0xFF2D2420),
    noteLine = Color(0xFF4A3B35),
    ruled = Color(0xFF3A2E29),
    margin = Color(0xFF7A4553)
)

fun cutePaletteFor(theme: CuteColorTheme): CutePalette = when (theme) {
    CuteColorTheme.CREAM -> CuteCreamPalette
    CuteColorTheme.PEACH -> CutePeachPalette
    CuteColorTheme.MATCHA -> CuteMatchaPalette
    CuteColorTheme.TARO -> CuteTaroPalette
    CuteColorTheme.BUTTER -> CuteButterPalette
    CuteColorTheme.SODA -> CuteSodaPalette
    CuteColorTheme.COCOA -> CuteCocoaPalette
}

private fun CutePalette.toColorScheme() = if (isDark) {
    darkColorScheme(
        primary = ac,
        onPrimary = acInk,
        primaryContainer = acs,
        onPrimaryContainer = trInk,
        secondary = mtInk,
        onSecondary = Color(0xFF0E3B2E),
        secondaryContainer = mt,
        onSecondaryContainer = mtInk,
        tertiary = btInk,
        onTertiary = Color(0xFF4A3210),
        tertiaryContainer = bt,
        onTertiaryContainer = btInk,
        error = pkInk,
        onError = pk,
        errorContainer = pk,
        onErrorContainer = pkInk,
        background = bg,
        onBackground = tx,
        surface = bg,
        onSurface = tx,
        surfaceVariant = card,
        onSurfaceVariant = tx2,
        outline = line,
        outlineVariant = line,
        surfaceContainerLowest = card,
        surfaceContainerLow = field,
        surfaceContainer = note,
        surfaceContainerHigh = note,
        surfaceContainerHighest = off
    )
} else {
    lightColorScheme(
        primary = ac,
        onPrimary = acInk,
        primaryContainer = acs,
        onPrimaryContainer = ac,
        secondary = mtInk,
        onSecondary = Color.White,
        secondaryContainer = mt,
        onSecondaryContainer = mtInk,
        tertiary = btInk,
        onTertiary = Color.White,
        tertiaryContainer = bt,
        onTertiaryContainer = btInk,
        error = pkInk,
        onError = Color.White,
        errorContainer = pk,
        onErrorContainer = pkInk,
        background = bg,
        onBackground = tx,
        surface = bg,
        onSurface = tx,
        surfaceVariant = off,
        onSurfaceVariant = tx2,
        outline = noteLine,
        outlineVariant = line,
        surfaceContainerLowest = card,
        surfaceContainerLow = bg,
        surfaceContainer = field,
        surfaceContainerHigh = note,
        surfaceContainerHighest = dot
    )
}

// Material 3 Expressive shape scale: crisp 6dp inner / 16dp medium / 24dp large / 28dp hero.
val NekoShapes = Shapes(
    extraSmall = RoundedCornerShape(4.dp),
    small = RoundedCornerShape(10.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

// Emphasized Material 3 Expressive typography scale (uses system sans-serif).
private val M3Typography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.SemiBold),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.SemiBold),
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.SemiBold),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.SemiBold),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.SemiBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.SemiBold),
        bodyLarge = base.bodyLarge.copy(fontWeight = FontWeight.Medium),
        bodyMedium = base.bodyMedium.copy(fontWeight = FontWeight.Normal),
        bodySmall = base.bodySmall.copy(fontWeight = FontWeight.Normal),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.SemiBold),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.SemiBold),
        labelSmall = base.labelSmall.copy(fontWeight = FontWeight.Medium)
    )
}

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
        displayLarge = base.displayLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        displayMedium = base.displayMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        displaySmall = base.displaySmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        headlineLarge = base.headlineLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        headlineMedium = base.headlineMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        headlineSmall = base.headlineSmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        titleMedium = base.titleMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        titleSmall = base.titleSmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        bodyMedium = base.bodyMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold),
        bodySmall = base.bodySmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.SemiBold),
        labelLarge = base.labelLarge.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold),
        labelMedium = base.labelMedium.copy(fontFamily = CuteFont, fontWeight = FontWeight.Bold),
        labelSmall = base.labelSmall.copy(fontFamily = CuteFont, fontWeight = FontWeight.ExtraBold)
    )
}

private val AnimeTypography: Typography = Typography().let { base ->
    base.copy(
        displayLarge = base.displayLarge.copy(fontWeight = FontWeight.Black),
        displayMedium = base.displayMedium.copy(fontWeight = FontWeight.Black),
        displaySmall = base.displaySmall.copy(fontWeight = FontWeight.Black),
        headlineLarge = base.headlineLarge.copy(fontWeight = FontWeight.Black),
        headlineMedium = base.headlineMedium.copy(fontWeight = FontWeight.Black),
        headlineSmall = base.headlineSmall.copy(fontWeight = FontWeight.ExtraBold),
        titleLarge = base.titleLarge.copy(fontWeight = FontWeight.ExtraBold),
        titleMedium = base.titleMedium.copy(fontWeight = FontWeight.Bold),
        titleSmall = base.titleSmall.copy(fontWeight = FontWeight.Bold),
        bodyLarge = base.bodyLarge.copy(fontWeight = FontWeight.Medium),
        bodyMedium = base.bodyMedium.copy(fontWeight = FontWeight.Medium),
        bodySmall = base.bodySmall.copy(fontWeight = FontWeight.Medium),
        labelLarge = base.labelLarge.copy(fontWeight = FontWeight.Black),
        labelMedium = base.labelMedium.copy(fontWeight = FontWeight.Bold),
        labelSmall = base.labelSmall.copy(fontWeight = FontWeight.Bold)
    )
}

val LocalAppTheme = staticCompositionLocalOf { AppTheme.MATERIAL }

/** True when the cute theme is on. Screens use it for cards, bars and dots. */
val LocalCuteTheme = staticCompositionLocalOf { false }

/** Active pastel color palette when [LocalCuteTheme] is true. */
val LocalCutePalette = staticCompositionLocalOf { CuteCreamPalette }

/** Active background pattern when [LocalCuteTheme] is true. */
val LocalCutePattern = staticCompositionLocalOf { CutePattern.DOTS }

@Composable
fun NekoRecordTheme(
    appTheme: AppTheme = AppTheme.MATERIAL,
    darkTheme: Boolean = isSystemInDarkTheme(),
    cuteColorTheme: CuteColorTheme = CuteColorTheme.CREAM,
    cutePattern: CutePattern = CutePattern.DOTS,
    content: @Composable () -> Unit
) {
    val cute = appTheme == AppTheme.CUTE
    val glass = appTheme == AppTheme.LIQUID_GLASS
    val anime = appTheme == AppTheme.ANIME
    val bento = appTheme == AppTheme.BENTO
    val palette = if (cute) {
        if (darkTheme) CuteCocoaPalette else cutePaletteFor(cuteColorTheme)
    } else {
        CuteCreamPalette
    }
    val colorScheme = when {
        cute -> palette.toColorScheme()
        glass -> if (darkTheme) GlassDarkScheme else GlassLightScheme
        anime -> AnimeScheme
        bento -> if (darkTheme) BentoDarkScheme else BentoLightScheme
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }
    CompositionLocalProvider(
        LocalAppTheme provides appTheme,
        LocalCuteTheme provides cute,
        LocalCutePalette provides palette,
        LocalCutePattern provides cutePattern
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = when {
                cute -> CuteTypography
                anime -> AnimeTypography
                else -> M3Typography
            },
            shapes = when {
                cute -> CuteShapes
                glass -> GlassShapes
                anime -> AnimeShapes
                bento -> BentoShapes
                else -> NekoShapes
            },
            content = content
        )
    }
}
