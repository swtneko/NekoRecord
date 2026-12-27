package tcuongdz.neko.record.ui.archive

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.unit.dp
import kotlinx.serialization.Serializable

/** Which picture the theme paints behind the screens. */
enum class ArchiveDecor {
    PAPER_RULED, GRID_SKETCH, BLOSSOM, HERBARIUM, NEWSPRINT, ZEN, DECO_ARCH, CANDLE,
    AERO_BUBBLES, Y2K_DESKTOP, BAUHAUS, TERMINAL_SCAN, CAD_GRID, OUTRUN, ARCADE,
    LOFI_NIGHT, YAHOO, WIN95, MANGA, TAROT, BRUTALIST, CORK, HANDHELD, LOOKBOOK
}

/** How the top bar is built for a theme. */
enum class ArchiveHeader {
    PLAIN, TAPE, MASTHEAD, SERIF_ARCH, WINDOW, HUD, PIXEL, IM, PANEL, BADGE
}

/** How the tab bar is built for a theme. */
enum class ArchiveNav {
    PILL, BAR, DOCK, TABS, HUD, PIXEL, IM, TASK
}

/** Type family of a theme. */
enum class ArchiveFont {
    SANS, SERIF, MONO, ROUND
}

/**
 * A whole look taken from one theme of the Neko Archive website: its colors,
 * its background art, its top bar, its tab bar, its corner radius, its border
 * width and its type family. No two entries use the same set.
 */
@Serializable
enum class ArchiveTheme(
    val label: String,
    val emoji: String,
    val isDark: Boolean,
    val bg: Long,
    val card: Long,
    val ink: Long,
    val ink2: Long,
    val accent: Long,
    val accent2: Long,
    val radius: Int,
    val border: Int,
    val decor: ArchiveDecor,
    val header: ArchiveHeader,
    val nav: ArchiveNav,
    val font: ArchiveFont,
    val hint: String
) {
    NOTEBOOK(
        "Sổ Tay Thủ Công", "📔", false, 0xFFDFC8AB, 0xFFFFFDF5, 0xFF4A3525, 0xFF7A5F49,
        0xFFC08A2E, 0xFFFDE68A, 18, 0, ArchiveDecor.PAPER_RULED, ArchiveHeader.TAPE,
        ArchiveNav.PILL, ArchiveFont.SERIF, "Bìa kraft, dòng kẻ ngang, băng dính washi."
    ),
    SKETCH(
        "Sổ Phác Thảo", "✏️", false, 0xFFFCFBF7, 0xFFFFFFFF, 0xFF1F2A24, 0xFF5C6B62,
        0xFF29664C, 0xFFF5D66B, 22, 1, ArchiveDecor.GRID_SKETCH, ArchiveHeader.PLAIN,
        ArchiveNav.PILL, ArchiveFont.SERIF, "Giấy vẽ lưới mờ, nét mực xanh, gáy lò xo."
    ),
    SAKURA(
        "Sakura Kawaii", "🌸", false, 0xFFFFE4EE, 0xFFFFFFFF, 0xFF4A1F33, 0xFF8C5A6E,
        0xFFF472B6, 0xFF9D174D, 24, 0, ArchiveDecor.BLOSSOM, ArchiveHeader.PLAIN,
        ArchiveNav.DOCK, ArchiveFont.ROUND, "Cánh hoa rơi, thẻ tròn, hồng ngọc trai."
    ),
    BOTANICAL(
        "Vườn Thảo Mộc", "🌿", false, 0xFFEEF3EB, 0xFFFFFFFF, 0xFF22301F, 0xFF5F7F67,
        0xFF5F7F67, 0xFFC2593F, 16, 1, ArchiveDecor.HERBARIUM, ArchiveHeader.PLAIN,
        ArchiveNav.TABS, ArchiveFont.SERIF, "Lá ép, nhãn mẫu vật, xanh xô thơm."
    ),
    NEWSPAPER(
        "Nhật Báo Cổ Điển", "📰", false, 0xFFF4F1EA, 0xFFFBF8F1, 0xFF141414, 0xFF4B4B4B,
        0xFF9F1239, 0xFF141414, 2, 1, ArchiveDecor.NEWSPRINT, ArchiveHeader.MASTHEAD,
        ArchiveNav.BAR, ArchiveFont.SERIF, "Măng-sét báo in, cột kẻ mực, giấy ngà."
    ),
    MATCHA(
        "Matcha Studio", "🍵", false, 0xFFEBEFE6, 0xFFF7FAF3, 0xFF22302A, 0xFF5B6B60,
        0xFF2D5A3C, 0xFFB85C38, 14, 0, ArchiveDecor.ZEN, ArchiveHeader.PLAIN,
        ArchiveNav.PILL, ArchiveFont.SANS, "Khoảng thở kiểu thiền, xanh trà, đất nung."
    ),
    ART_DECO(
        "Hoàng Gia Art Deco", "👑", true, 0xFF0C1C17, 0xFF12281F, 0xFFF3E5AB, 0xFFC9B98A,
        0xFFD4AF37, 0xFF1F4D3D, 6, 2, ArchiveDecor.DECO_ARCH, ArchiveHeader.SERIF_ARCH,
        ArchiveNav.BAR, ArchiveFont.SERIF, "Vòm đối xứng, viền vàng kép, nhung lục bảo."
    ),
    ACADEMIA(
        "Thư Viện Dark Academia", "🕯️", true, 0xFF1A120D, 0xFF241A13, 0xFFF5EBD6, 0xFFC7B79A,
        0xFFC28E50, 0xFF8C2F2F, 4, 1, ArchiveDecor.CANDLE, ArchiveHeader.SERIF_ARCH,
        ArchiveNav.BAR, ArchiveFont.SERIF, "Da gỗ gụ, số chương La Mã, ánh nến."
    ),
    FRUTIGER(
        "Thủy Tinh Frutiger Aero", "🫧", false, 0xFFDFF6FF, 0xFFFFFFFF, 0xFF0B3B52, 0xFF4A7C93,
        0xFF0EA5E9, 0xFF7ED957, 24, 0, ArchiveDecor.AERO_BUBBLES, ArchiveHeader.WINDOW,
        ArchiveNav.DOCK, ArchiveFont.SANS, "Bong bóng kính 2008, bầu trời xanh, cỏ xanh."
    ),
    Y2K(
        "Y2K Chrome Pop", "💿", false, 0xFFE8EEFF, 0xFFFFFFFF, 0xFF141A33, 0xFF5A6486,
        0xFFEC4899, 0xFF2563EB, 12, 2, ArchiveDecor.Y2K_DESKTOP, ArchiveHeader.WINDOW,
        ArchiveNav.TABS, ArchiveFont.SANS, "Desktop 2000s, thanh Start, cửa sổ chrome."
    ),
    BAUHAUS(
        "Nghệ Thuật Bauhaus", "🟥", false, 0xFFF6F4EF, 0xFFFFFFFF, 0xFF111111, 0xFF4A4A4A,
        0xFFE11D24, 0xFF1D4ED8, 0, 2, ArchiveDecor.BAUHAUS, ArchiveHeader.PLAIN,
        ArchiveNav.BAR, ArchiveFont.SANS, "Khối đỏ–vàng–xanh, góc vuông, viền đậm."
    ),
    CYBER(
        "Cyberpunk Neon", "⚡", true, 0xFF090D1A, 0xFF0F1526, 0xFFE7F9FF, 0xFF7E9BB0,
        0xFF00F0FF, 0xFFFCEE0A, 0, 1, ArchiveDecor.TERMINAL_SCAN, ArchiveHeader.HUD,
        ArchiveNav.HUD, ArchiveFont.MONO, "HUD vát góc, quét dòng, neon cyan."
    ),
    BLUEPRINT(
        "Bản Vẽ Blueprint", "📐", true, 0xFF0A2540, 0xFF0E3050, 0xFFCFE9FF, 0xFF8CB6D6,
        0xFF38BDF8, 0xFFFBBF24, 2, 1, ArchiveDecor.CAD_GRID, ArchiveHeader.BADGE,
        ArchiveNav.BAR, ArchiveFont.MONO, "Lưới coban, khung tên CAD, thước A–B–C."
    ),
    SYNTHWAVE(
        "Hoàng Hôn Synthwave", "🌆", true, 0xFF140726, 0xFF1E0C36, 0xFFFFE6F2, 0xFFC6A0DD,
        0xFFFF2A85, 0xFFFF9E00, 10, 1, ArchiveDecor.OUTRUN, ArchiveHeader.HUD,
        ArchiveNav.PILL, ArchiveFont.SANS, "Mặt trời sọc, lưới 80s, neon hồng cam."
    ),
    PIXEL(
        "Retro 8-Bit Arcade", "🕹️", false, 0xFFE0E7FF, 0xFFFFFFFF, 0xFF1E1B4B, 0xFF4C4A7A,
        0xFF7C3AED, 0xFFFACC15, 0, 2, ArchiveDecor.ARCADE, ArchiveHeader.PIXEL,
        ArchiveNav.PIXEL, ArchiveFont.MONO, "Khung pixel, thanh HP/XP, hộp thoại RPG."
    ),
    LOFI(
        "Midnight Lofi", "🌙", true, 0xFF181D2F, 0xFF212840, 0xFFEDE9FF, 0xFFA9B0CC,
        0xFFA78BFA, 0xFFF59E0B, 20, 0, ArchiveDecor.LOFI_NIGHT, ArchiveHeader.PLAIN,
        ArchiveNav.DOCK, ArchiveFont.SANS, "Đêm tím, đĩa than xoay, đèn ấm."
    ),
    YAHOO(
        "Yahoo! Messenger 2008", "💬", false, 0xFFF4F0FB, 0xFFFFFFFF, 0xFF3B0764, 0xFF7E5AA6,
        0xFF7B0099, 0xFFFFCC00, 6, 1, ArchiveDecor.YAHOO, ArchiveHeader.IM,
        ArchiveNav.IM, ArchiveFont.SANS, "Thanh tím Yahoo!, Buddy List, nút Buzz!"
    ),
    WIN95(
        "Windows 95", "🖥️", true, 0xFF008080, 0xFFC0C0C0, 0xFF000000, 0xFF404040,
        0xFF000080, 0xFF008080, 0, 2, ArchiveDecor.WIN95, ArchiveHeader.WINDOW,
        ArchiveNav.TASK, ArchiveFont.MONO, "Cửa sổ xám vát 3D, thanh Start, viền xanh navy."
    ),
    MANGA(
        "Trang Truyện Manga", "🗯️", false, 0xFFFAFAFA, 0xFFFFFFFF, 0xFF0A0A0A, 0xFF4B4B4B,
        0xFFEF4444, 0xFF111111, 0, 3, ArchiveDecor.MANGA, ArchiveHeader.PANEL,
        ArchiveNav.TABS, ArchiveFont.SANS, "Khung truyện viền mực, screentone, bong bóng thoại."
    ),
    TAROT(
        "Bói Bài Tarot", "🔮", true, 0xFF090A1A, 0xFF131634, 0xFFF5E9C8, 0xFFB9AFD6,
        0xFFF5D061, 0xFFA78BFA, 16, 2, ArchiveDecor.TAROT, ArchiveHeader.SERIF_ARCH,
        ArchiveNav.BAR, ArchiveFont.SERIF, "Lá bài vòm nhung, sao vàng, tuần trăng."
    ),
    BRUTALIST(
        "Poster Neo-Brutalist", "⚡", false, 0xFFC4F82A, 0xFFFFFFFF, 0xFF111111, 0xFF333333,
        0xFFFF4D8D, 0xFF111111, 0, 3, ArchiveDecor.BRUTALIST, ArchiveHeader.BADGE,
        ArchiveNav.BAR, ArchiveFont.SANS, "Zine xanh chanh, viền đen dày, băng chữ chạy."
    ),
    POLAROID(
        "Bảng Ghim Polaroid", "📸", false, 0xFFD6B38C, 0xFFFFFFFF, 0xFF3A2A1E, 0xFF6B5340,
        0xFFDC2626, 0xFF1B1B1B, 8, 0, ArchiveDecor.CORK, ArchiveHeader.TAPE,
        ArchiveNav.DOCK, ArchiveFont.SANS, "Bảng bần, ảnh lấy liền, đinh ghim đỏ."
    ),
    HANDHELD(
        "Máy Game Cầm Tay", "👾", false, 0xFFDDD6FE, 0xFFF3EFFF, 0xFF4C1D95, 0xFF6D5AA8,
        0xFFA7F3D0, 0xFF4C1D95, 12, 2, ArchiveDecor.HANDHELD, ArchiveHeader.PIXEL,
        ArchiveNav.PIXEL, ArchiveFont.MONO, "Vỏ máy tím trong, màn LCD, phím D-Pad A/B."
    ),
    LOOKBOOK(
        "Tạp Chí Thời Trang", "👠", false, 0xFFFAF9F6, 0xFFFFFFFF, 0xFF18181B, 0xFF5A5A60,
        0xFFB91C1C, 0xFF18181B, 0, 0, ArchiveDecor.LOOKBOOK, ArchiveHeader.SERIF_ARCH,
        ArchiveNav.BAR, ArchiveFont.SERIF, "Ảnh bìa 50/50, chữ serif mảnh, nhấn đỏ son."
    );

    val background: Color get() = Color(bg)
    val cardColor: Color get() = Color(card)
    val inkColor: Color get() = Color(ink)
    val inkMuted: Color get() = Color(ink2)
    val accentColor: Color get() = Color(accent)
    val accentSecond: Color get() = Color(accent2)
    val hairline: Color get() = lerp(background, inkColor, 0.16f)

    /** True when white text reads well on the accent color. */
    val onAccent: Color get() = if (accentColor.luminance() > 0.55f) Color(0xFF101010) else Color.White

    val scheme: ColorScheme
        get() {
            val bgc = background
            val accent = accentColor
            val ink = inkColor
            val second = accentSecond
            val onSecond = if (second.luminance() > 0.55f) Color(0xFF101010) else Color.White
            val surface = if (isDark) lerp(bgc, Color.White, 0.06f) else lerp(bgc, Color.White, 0.55f)
            val container = lerp(bgc, cardColor, 0.55f)
            return if (isDark) {
                darkColorScheme(
                    primary = accent,
                    onPrimary = onAccent,
                    primaryContainer = lerp(bgc, accent, 0.35f),
                    onPrimaryContainer = lerp(accent, Color.White, 0.70f),
                    secondary = second,
                    onSecondary = onSecond,
                    secondaryContainer = lerp(bgc, second, 0.30f),
                    onSecondaryContainer = lerp(second, Color.White, 0.70f),
                    tertiary = lerp(accent, Color.White, 0.40f),
                    onTertiary = bgc,
                    error = Color(0xFFFFB4AB),
                    onError = Color(0xFF690005),
                    background = bgc,
                    onBackground = ink,
                    surface = surface,
                    onSurface = ink,
                    surfaceVariant = lerp(bgc, Color.White, 0.12f),
                    onSurfaceVariant = lerp(ink, bgc, 0.25f),
                    surfaceContainerLowest = bgc,
                    surfaceContainerLow = surface,
                    surfaceContainer = cardColor,
                    surfaceContainerHigh = lerp(cardColor, Color.White, 0.06f),
                    surfaceContainerHighest = lerp(cardColor, Color.White, 0.12f),
                    outline = lerp(ink, bgc, 0.45f),
                    outlineVariant = lerp(bgc, Color.White, 0.18f)
                )
            } else {
                lightColorScheme(
                    primary = accent,
                    onPrimary = onAccent,
                    primaryContainer = lerp(bgc, accent, 0.20f),
                    onPrimaryContainer = lerp(accent, Color.Black, 0.45f),
                    secondary = second,
                    onSecondary = onSecond,
                    secondaryContainer = lerp(bgc, second, 0.14f),
                    onSecondaryContainer = second,
                    tertiary = lerp(accent, Color.Black, 0.30f),
                    onTertiary = Color.White,
                    error = Color(0xFFB3261E),
                    onError = Color.White,
                    background = bgc,
                    onBackground = ink,
                    surface = surface,
                    onSurface = ink,
                    surfaceVariant = lerp(bgc, ink, 0.08f),
                    onSurfaceVariant = lerp(ink, bgc, 0.30f),
                    surfaceContainerLowest = lerp(bgc, Color.White, 0.70f),
                    surfaceContainerLow = surface,
                    surfaceContainer = container,
                    surfaceContainerHigh = lerp(bgc, ink, 0.10f),
                    surfaceContainerHighest = lerp(bgc, ink, 0.14f),
                    outline = lerp(ink, bgc, 0.40f),
                    outlineVariant = lerp(bgc, ink, 0.18f)
                )
            }
        }

    val shapes: Shapes
        get() = Shapes(
            extraSmall = androidx.compose.foundation.shape.RoundedCornerShape((radius / 3).dp),
            small = androidx.compose.foundation.shape.RoundedCornerShape((radius / 2).dp),
            medium = androidx.compose.foundation.shape.RoundedCornerShape(radius.dp),
            large = androidx.compose.foundation.shape.RoundedCornerShape((radius + 6).dp),
            extraLarge = androidx.compose.foundation.shape.RoundedCornerShape((radius + 12).dp)
        )

    val family: FontFamily
        get() = when (font) {
            ArchiveFont.SANS -> FontFamily.SansSerif
            ArchiveFont.SERIF -> FontFamily.Serif
            ArchiveFont.MONO -> FontFamily.Monospace
            ArchiveFont.ROUND -> FontFamily.SansSerif
        }

    /** The base type scale with this theme's family. */
    val typography: Typography
        get() {
            val base = Typography()
            val f = family
            return Typography(
                displayLarge = base.displayLarge.copy(fontFamily = f),
                displayMedium = base.displayMedium.copy(fontFamily = f),
                displaySmall = base.displaySmall.copy(fontFamily = f),
                headlineLarge = base.headlineLarge.copy(fontFamily = f),
                headlineMedium = base.headlineMedium.copy(fontFamily = f),
                headlineSmall = base.headlineSmall.copy(fontFamily = f),
                titleLarge = base.titleLarge.copy(fontFamily = f),
                titleMedium = base.titleMedium.copy(fontFamily = f),
                titleSmall = base.titleSmall.copy(fontFamily = f),
                bodyLarge = base.bodyLarge.copy(fontFamily = f),
                bodyMedium = base.bodyMedium.copy(fontFamily = f),
                bodySmall = base.bodySmall.copy(fontFamily = f),
                labelLarge = base.labelLarge.copy(fontFamily = f),
                labelMedium = base.labelMedium.copy(fontFamily = f),
                labelSmall = base.labelSmall.copy(fontFamily = f)
            )
        }
}

/** The archive theme now on screen. */
val LocalArchiveTheme = staticCompositionLocalOf { ArchiveTheme.NOTEBOOK }
