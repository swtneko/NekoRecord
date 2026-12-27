package tcuongdz.neko.record.ui.archive

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ArrowBack
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import tcuongdz.neko.record.ui.NekoNavIcons
import tcuongdz.neko.record.ui.NekoNavLabels

/**
 * Top bar built from the design of the current Neko Archive theme. Ten shapes
 * exist; the colors, corners and border width come from [theme].
 */
@Composable
fun ArchiveHeaderBar(
    theme: ArchiveTheme,
    title: String,
    scrolled: Boolean,
    showBack: Boolean,
    backLabel: String,
    onBack: () -> Unit,
    trailing: @Composable RowScope.() -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = theme.inkColor
    when (theme.header) {
        ArchiveHeader.PLAIN -> Column(modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = 16.dp, vertical = 10.dp)) {
            Box(
                Modifier
                    .width(38.dp)
                    .height(4.dp)
                    .background(theme.accentColor, RoundedCornerShape(2.dp))
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text(
                        title,
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.ExtraBold,
                        color = ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                trailing()
            }
        }

        ArchiveHeader.TAPE -> Box(
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
                .clip(RoundedCornerShape(theme.radius.dp))
                .background(theme.cardColor)
                .border(1.dp, theme.accentColor.copy(alpha = 0.35f), RoundedCornerShape(theme.radius.dp))
        ) {
            ArchiveTape(
                theme,
                Modifier.align(Alignment.TopCenter).padding(horizontal = 70.dp).height(10.dp)
            )
            Row(
                Modifier.padding(start = 16.dp, end = 12.dp, top = 16.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailing()
            }
        }

        ArchiveHeader.MASTHEAD -> Column(
            modifier
                .fillMaxWidth()
                .background(theme.background)
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 8.dp)
        ) {
            Text(
                "THE NEKO TIMES",
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 3.sp,
                color = theme.inkMuted,
                modifier = Modifier.align(Alignment.CenterHorizontally)
            )
            Box(Modifier.fillMaxWidth().padding(vertical = 4.dp).height(3.dp).background(ink))
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    title,
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Black,
                    color = ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailing()
            }
            Box(Modifier.fillMaxWidth().padding(top = 4.dp).height(1.dp).background(ink))
        }

        ArchiveHeader.SERIF_ARCH -> Column(
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.weight(1f).height(1.dp).background(theme.accentColor.copy(alpha = 0.55f)))
                Spacer(Modifier.width(12.dp))
                trailing()
                Spacer(Modifier.width(4.dp))
            }
            Text(
                title.uppercase(),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                letterSpacing = 2.sp,
                color = ink,
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(Modifier.fillMaxWidth().height(1.dp).background(theme.accentColor.copy(alpha = 0.55f)))
        }

        ArchiveHeader.WINDOW -> {
            val bar = theme.accentSecond
            val onBar = if (theme.background == bar) Color.White else bar.let {
                if (it.red * 0.3f + it.green * 0.6f + it.blue * 0.1f > 0.6f) Color(0xFF101010) else Color.White
            }
            Column(modifier.fillMaxWidth().statusBarsPadding()) {
                Row(
                    Modifier
                        .fillMaxWidth()
                        .background(bar)
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "NekoRecord — $title",
                        style = MaterialTheme.typography.labelLarge,
                        color = onBar,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (theme == ArchiveTheme.FRUTIGER) {
                        Box(Modifier.size(14.dp).clip(RoundedCornerShape(7.dp)).background(theme.accentColor))
                    } else {
                        Text("—  □  ×", style = MaterialTheme.typography.labelMedium, color = onBar)
                    }
                }
                Row(
                    Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (showBack) {
                        Row(
                            Modifier.clip(RoundedCornerShape(6.dp)).clickable(onClick = onBack).padding(end = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.ArrowBack, contentDescription = backLabel, tint = ink)
                            Text(backLabel, color = ink, style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.weight(1f))
                    trailing()
                }
            }
        }

        ArchiveHeader.HUD -> Column(modifier.fillMaxWidth().statusBarsPadding()) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(theme.cardColor.copy(alpha = 0.94f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(Modifier.width(6.dp).height(26.dp).background(theme.accentColor))
                Spacer(Modifier.width(10.dp))
                Text(
                    "> $title".uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = 1.5.sp,
                    color = ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailing()
            }
            Row(Modifier.fillMaxWidth().height(2.dp)) {
                Box(Modifier.weight(1f).height(2.dp).background(theme.accentColor))
                Box(Modifier.width(54.dp).height(2.dp).background(theme.accentSecond))
            }
        }

        ArchiveHeader.PIXEL -> Column(
            modifier
                .fillMaxWidth()
                .background(theme.background)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(theme.cardColor)
                    .border(3.dp, ink)
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    letterSpacing = 1.sp,
                    color = ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailing()
            }
            ArchiveDotRow(theme, Modifier.fillMaxWidth().height(10.dp).padding(horizontal = 4.dp), dots = 12)
        }

        ArchiveHeader.IM -> Column(
            modifier
                .fillMaxWidth()
                .background(theme.accentColor)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Y! $title",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Black,
                    color = theme.accentSecond,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailing()
            }
        }

        ArchiveHeader.PANEL -> Column(
            modifier
                .fillMaxWidth()
                .background(theme.background)
                .statusBarsPadding()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .background(theme.cardColor)
                    .border(3.dp, ink)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    title.uppercase(),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Black,
                    color = ink,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                trailing()
            }
        }

        ArchiveHeader.BADGE -> Column(
            modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    Modifier
                        .background(theme.accentColor, RoundedCornerShape(theme.radius.dp))
                        .padding(horizontal = 8.dp, vertical = 3.dp)
                ) {
                    Text(
                        "NEKO ARCHIVE",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.5.sp,
                        color = theme.onAccent,
                        fontWeight = FontWeight.Bold
                    )
                }
                Spacer(Modifier.weight(1f))
                trailing()
            }
            Spacer(Modifier.height(6.dp))
            Text(
                title,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Black,
                color = ink,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Box(Modifier.padding(top = 4.dp).width(64.dp).height((theme.border.coerceAtLeast(1) * 2).dp).background(theme.accentSecond))
        }
    }
}

/**
 * Tab bar built from the design of the current Neko Archive theme. Eight
 * shapes exist: pill, underline bar, floating dock, folder tabs, HUD, pixel,
 * messenger and the Windows 95 task bar.
 */
@Composable
fun ArchiveNavBar(
    theme: ArchiveTheme,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    val ink = theme.inkColor
    val muted = theme.inkMuted
    val accent = theme.accentColor
    when (theme.nav) {
        ArchiveNav.PILL -> Row(
            modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 10.dp, vertical = 8.dp)
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            NekoNavLabels.forEachIndexed { index, label ->
                val active = index == selected
                Row(
                    Modifier
                        .clip(RoundedCornerShape(50))
                        .background(if (active) accent else theme.cardColor)
                        .border(1.dp, if (active) accent else theme.hairline, RoundedCornerShape(50))
                        .clickable { onSelect(index) }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        NekoNavIcons[index],
                        contentDescription = null,
                        tint = if (active) theme.onAccent else muted,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        label,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                        color = if (active) theme.onAccent else muted
                    )
                }
            }
        }

        ArchiveNav.BAR -> Row(
            modifier
                .fillMaxWidth()
                .background(theme.cardColor)
                .navigationBarsPadding(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            NekoNavIcons.forEachIndexed { index, icon ->
                val active = index == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clickable { onSelect(index) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = null, tint = if (active) accent else muted, modifier = Modifier.size(22.dp))
                    Spacer(Modifier.height(3.dp))
                    Text(
                        NekoNavLabels[index],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) accent else muted,
                        maxLines = 1,
                        softWrap = false
                    )
                    Spacer(Modifier.height(4.dp))
                    Box(
                        Modifier
                            .width(22.dp)
                            .height(3.dp)
                            .background(if (active) accent else Color.Transparent)
                    )
                }
            }
        }

        ArchiveNav.DOCK -> Box(
            modifier.fillMaxWidth().navigationBarsPadding().padding(horizontal = 14.dp, vertical = 10.dp)
        ) {
            Row(
                Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(26.dp))
                    .background(theme.cardColor)
                    .border(1.dp, theme.hairline, RoundedCornerShape(26.dp))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                NekoNavIcons.forEachIndexed { index, icon ->
                    val active = index == selected
                    Column(
                        Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(if (active) accent else Color.Transparent)
                            .clickable { onSelect(index) }
                            .padding(vertical = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            icon,
                            contentDescription = null,
                            tint = if (active) theme.onAccent else muted,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            NekoNavLabels[index],
                            style = MaterialTheme.typography.labelSmall,
                            color = if (active) theme.onAccent else muted,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }
        }

        ArchiveNav.TABS -> Row(
            modifier
                .fillMaxWidth()
                .background(theme.cardColor)
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.Bottom
        ) {
            NekoNavIcons.forEachIndexed { index, icon ->
                val active = index == selected
                Column(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .background(if (active) accent else theme.background.copy(alpha = 0.45f))
                        .border(1.dp, if (active) accent else theme.hairline, RoundedCornerShape(topStart = 10.dp, topEnd = 10.dp))
                        .clickable { onSelect(index) }
                        .padding(vertical = 8.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (active) theme.onAccent else muted,
                        modifier = Modifier.size(20.dp)
                    )
                    Text(
                        NekoNavLabels[index],
                        style = MaterialTheme.typography.labelSmall,
                        color = if (active) theme.onAccent else muted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        ArchiveNav.HUD -> Row(
            modifier
                .fillMaxWidth()
                .background(theme.cardColor)
                .navigationBarsPadding()
                .padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NekoNavLabels.forEachIndexed { index, label ->
                val active = index == selected
                Box(
                    Modifier
                        .weight(1f)
                        .background(if (active) accent.copy(alpha = 0.16f) else Color.Transparent)
                        .border(1.dp, if (active) accent else theme.hairline)
                        .clickable { onSelect(index) }
                        .padding(vertical = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        if (active) ">$label" else label,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                        color = if (active) accent else muted,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        ArchiveNav.PIXEL -> Row(
            modifier
                .fillMaxWidth()
                .background(theme.background)
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NekoNavIcons.forEachIndexed { index, icon ->
                val active = index == selected
                Column(
                    Modifier
                        .weight(1f)
                        .background(if (active) theme.accentSecond else theme.cardColor)
                        .border(2.dp, ink)
                        .clickable { onSelect(index) }
                        .padding(vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(icon, contentDescription = null, tint = ink, modifier = Modifier.size(20.dp))
                    Text(
                        NekoNavLabels[index],
                        style = MaterialTheme.typography.labelSmall,
                        color = ink,
                        maxLines = 1,
                        softWrap = false
                    )
                }
            }
        }

        ArchiveNav.IM -> Row(
            modifier
                .fillMaxWidth()
                .background(theme.accentSecond)
                .navigationBarsPadding()
                .padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            NekoNavIcons.forEachIndexed { index, icon ->
                val active = index == selected
                Row(
                    Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(4.dp))
                        .background(if (active) theme.accentColor else theme.cardColor)
                        .clickable { onSelect(index) }
                        .padding(vertical = 8.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        icon,
                        contentDescription = null,
                        tint = if (active) theme.accentSecond else theme.accentColor,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        ArchiveNav.TASK -> Row(
            modifier
                .fillMaxWidth()
                .background(theme.cardColor)
                .border(1.dp, theme.inkColor.copy(alpha = 0.5f))
                .navigationBarsPadding()
                .padding(horizontal = 4.dp, vertical = 5.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                Modifier
                    .background(theme.accentSecond)
                    .padding(horizontal = 8.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("▦", color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Black)
            }
            NekoNavIcons.forEachIndexed { index, icon ->
                val active = index == selected
                Box(
                    Modifier
                        .weight(1f)
                        .background(
                            if (active) theme.cardColor.copy(alpha = 0.65f) else theme.cardColor
                        )
                        .border(1.dp, theme.inkColor.copy(alpha = if (active) 0.20f else 0.55f))
                        .clickable { onSelect(index) }
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(icon, contentDescription = NekoNavLabels[index], tint = theme.inkColor, modifier = Modifier.size(18.dp))
                }
            }
        }
    }
}

/** A section card in the current theme: flat paper, thick ink border, or none. */
@Composable
fun ArchiveCard(
    theme: ArchiveTheme,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit
) {
    val shape = RoundedCornerShape(theme.radius.dp)
    val borderWidth: Dp = theme.border.dp
    val base = if (borderWidth > 0.dp) {
        Modifier.border(borderWidth, theme.inkColor.copy(alpha = 0.82f), shape)
    } else {
        Modifier
    }
    Column(
        modifier
            .fillMaxWidth()
            .clip(shape)
            .background(theme.cardColor)
            .then(base)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        content = content
    )
}

/** A thin rule between rows, drawn the way the theme draws lines. */
@Composable
fun ArchiveDivider(theme: ArchiveTheme, modifier: Modifier = Modifier, inset: Dp = 0.dp) {
    Box(
        modifier
            .padding(start = inset)
            .fillMaxWidth()
            .height(if (theme.border >= 2) 2.dp else 1.dp)
            .background(if (theme.border >= 2) theme.inkColor.copy(alpha = 0.55f) else theme.hairline)
    )
}
