#!/usr/bin/env python3
"""Wire GlassTabBar / AnimeDock into Screens.kt. Idempotent. Material/Cute untouched."""
from __future__ import annotations

import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parents[1]
SCREENS = ROOT / "app/src/main/java/tcuongdz/neko/record/ui/Screens.kt"

MARKER = "// [wire-glass-anime-nav]"

# Replacement for the gradient Box + first Scaffold open: use AnimeBackdrop/GlassBackdrop.
OLD_BACKDROP = '''    Box(
        Modifier
            .fillMaxSize()
            .then(
                when {
                    glassTheme -> Modifier.background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.34f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.24f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    animeTheme -> Modifier.background(
                        androidx.compose.ui.graphics.Brush.linearGradient(
                            listOf(
                                MaterialTheme.colorScheme.background,
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f),
                                MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.20f),
                                MaterialTheme.colorScheme.background
                            )
                        )
                    )
                    else -> Modifier
                }
            )
    ) {
    if (cute) CuteBackground()'''

NEW_BACKDROP = '''    Box(Modifier.fillMaxSize()) {
    if (cute) CuteBackground()
    if (glassTheme) GlassBackdrop()
    if (animeTheme) AnimeBackdrop()'''

# Find bottomBar lambda that branches on cute and inject glass/anime before material default.
# Pattern used in current Screens: if (cute) { CuteDock... } else { NavigationBar... }

BOTTOM_INJECT_FIND = re.compile(
    r"(if\s*\(\s*cute\s*\)\s*\{)"
    r"([\s\S]*?CuteDock[\s\S]*?\})"
    r"(\s*else\s*\{)"
    r"([\s\S]*?NavigationBar[\s\S]*?\})"
    r"(\s*\})",
    re.MULTILINE,
)

BOTTOM_REPLACEMENT = r'''\1\2
            else if (glassTheme) {
                GlassTabBar(
                    items = GlassNavItems,
                    selected = tab,
                    onSelect = { tab = it }
                )
            } else if (animeTheme) {
                AnimeDock(
                    items = AnimeNavItems,
                    selected = tab,
                    onSelect = { tab = it }
                )
            }\3\4\5'''

SETTINGS_OLD = '''                            when (settings.appTheme) {
                                AppTheme.CUTE -> "Cute: nền kem chấm bi, thẻ pastel, chữ tròn, thanh tab nổi."
                                AppTheme.LIQUID_GLASS -> "Liquid Glass: màu xanh kính dịu, bề mặt trong trẻo và góc bo lớn."
                                AppTheme.ANIME -> "Anime Game: nền arcade tối với điểm nhấn hồng, tím và cam."
                                AppTheme.MATERIAL -> "Material 3: kiểu Pixel, màu theo hệ thống."
                            }'''

SETTINGS_NEW = '''                            when (settings.appTheme) {
                                AppTheme.CUTE -> "Cute: nền kem chấm bi, thẻ pastel, chữ tròn, thanh tab nổi."
                                AppTheme.LIQUID_GLASS -> "Liquid Glass: kiểu iOS Settings — group list, tab bar trong mờ, large title, spring."
                                AppTheme.ANIME -> "Anime Gacha: card nổi, badge rarity, dock game, glow neon (không dùng Material nav)."
                                AppTheme.MATERIAL -> "Material 3: kiểu Pixel, màu theo hệ thống."
                            }'''


def main() -> int:
    if not SCREENS.exists():
        print("Screens.kt not found", file=sys.stderr)
        return 1
    text = SCREENS.read_text(encoding="utf-8")
    if MARKER in text:
        print("Already wired; skip")
        return 0

    original = text

    if OLD_BACKDROP in text:
        text = text.replace(OLD_BACKDROP, NEW_BACKDROP, 1)
        print("Patched backdrop")
    else:
        print("WARN: backdrop block not found (may already differ)")

    m = BOTTOM_INJECT_FIND.search(text)
    if m:
        text = BOTTOM_INJECT_FIND.sub(BOTTOM_REPLACEMENT, text, count=1)
        print("Patched bottomBar")
    else:
        # Fallback: insert after first CuteDock closing within bottomBar-ish region
        print("WARN: cute/else NavigationBar pattern not found; trying fallback")
        # Look for: else {\n            NavigationBar(
        fb = re.search(
            r"(else\s*\{\s*\n\s*)(NavigationBar\s*\()",
            text,
        )
        if fb and "glassTheme" not in text[fb.start() - 200 : fb.start()]:
            insert = (
                "else if (glassTheme) {\n"
                "                GlassTabBar(\n"
                "                    items = GlassNavItems,\n"
                "                    selected = tab,\n"
                "                    onSelect = { tab = it }\n"
                "                )\n"
                "            } else if (animeTheme) {\n"
                "                AnimeDock(\n"
                "                    items = AnimeNavItems,\n"
                "                    selected = tab,\n"
                "                    onSelect = { tab = it }\n"
                "                )\n"
                "            } else {\n"
                "                "
            )
            # Change `else { NavigationBar` to chain — need to be careful.
            # Simpler: before `else {\n            NavigationBar` insert glass/anime branches
            # by transforming the preceding `if (cute)` chain.
            # Find `if (cute)` near NavigationBar
            region_start = text.rfind("if (cute)", 0, fb.start())
            if region_start != -1:
                # insert between cute block end and else
                else_pos = fb.start()
                text = (
                    text[:else_pos]
                    + "else if (glassTheme) {\n"
                    + "                GlassTabBar(\n"
                    + "                    items = GlassNavItems,\n"
                    + "                    selected = tab,\n"
                    + "                    onSelect = { tab = it }\n"
                    + "                )\n"
                    + "            } else if (animeTheme) {\n"
                    + "                AnimeDock(\n"
                    + "                    items = AnimeNavItems,\n"
                    + "                    selected = tab,\n"
                    + "                    onSelect = { tab = it }\n"
                    + "                )\n"
                    + "            } "
                    + text[else_pos:]
                )
                print("Patched bottomBar via fallback")
            else:
                print("ERROR: could not locate nav bottomBar", file=sys.stderr)
                return 2
        else:
            print("ERROR: could not locate NavigationBar else branch", file=sys.stderr)
            return 2

    if SETTINGS_OLD in text:
        text = text.replace(SETTINGS_OLD, SETTINGS_NEW, 1)
        print("Patched settings blurbs")

    # Marker near NekoRecordApp so re-runs are no-ops
    text = text.replace(
        "fun NekoRecordApp(",
        f"{MARKER}\nfun NekoRecordApp(",
        1,
    )

    if text == original:
        print("No changes applied", file=sys.stderr)
        return 3

    SCREENS.write_text(text, encoding="utf-8")
    print("Wrote", SCREENS)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
