package tcuongdz.neko.record.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Article
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.StopCircle
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import tcuongdz.neko.record.data.AppTheme

/** Shared 5-tab labels used by Material, Glass and Anime chrome. */
val NekoNavIcons: List<ImageVector> = listOf(
    Icons.Rounded.Home,
    Icons.Rounded.Videocam,
    Icons.Rounded.StopCircle,
    Icons.Rounded.Article,
    Icons.Rounded.Settings
)

val NekoNavLabels = listOf("Trang chủ", "Phát", "Kết thúc", "Log", "Cài đặt")

val GlassNavItems: List<GlassNavItem> = NekoNavIcons.zip(NekoNavLabels) { icon, label ->
    GlassNavItem(icon, label)
}

val AnimeNavItems: List<AnimeNavItem> = NekoNavIcons.zip(NekoNavLabels) { icon, label ->
    AnimeNavItem(icon, label)
}

/**
 * App shell for Liquid Glass and Anime themes.
 * Material / Cute keep their existing Scaffold in Screens.kt.
 */
@Composable
fun ThemedChromeScaffold(
    theme: AppTheme,
    tab: Int,
    onTab: (Int) -> Unit,
    title: String,
    scrolled: Boolean = false,
    content: @Composable (PaddingValues) -> Unit
) {
    when (theme) {
        AppTheme.LIQUID_GLASS -> {
            Box(Modifier.fillMaxSize()) {
                GlassBackdrop()
                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = {
                        GlassLargeTitle(title = title, scrolled = scrolled)
                    },
                    bottomBar = {
                        GlassTabBar(
                            items = GlassNavItems,
                            selected = tab,
                            onSelect = onTab
                        )
                    }
                ) { padding ->
                    content(padding)
                }
            }
        }
        AppTheme.ANIME -> {
            Box(Modifier.fillMaxSize()) {
                AnimeBackdrop()
                Scaffold(
                    containerColor = Color.Transparent,
                    topBar = {
                        AnimeHeader(title = title)
                    },
                    bottomBar = {
                        AnimeDock(
                            items = AnimeNavItems,
                            selected = tab,
                            onSelect = onTab
                        )
                    }
                ) { padding ->
                    content(padding)
                }
            }
        }
        else -> {
            // Caller should not use this for Material/Cute.
            Scaffold { padding -> content(padding) }
        }
    }
}
