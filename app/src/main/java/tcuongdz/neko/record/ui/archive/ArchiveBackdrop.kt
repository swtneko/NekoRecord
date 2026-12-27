package tcuongdz.neko.record.ui.archive

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.dp
import kotlin.math.cos
import kotlin.math.sin

/**
 * Paints the background art of each Neko Archive theme. Every theme has its own
 * picture, so no two look the same.
 */
@Composable
fun ArchiveBackdrop(theme: ArchiveTheme, modifier: Modifier = Modifier) {
    val ink = theme.inkColor
    val accent = theme.accentColor
    val second = theme.accentSecond
    val faint = ink.copy(alpha = 0.10f)
    val hair = ink.copy(alpha = 0.18f)
    Canvas(modifier.fillMaxSize()) {
        val w = size.width
        val h = size.height
        when (theme.decor) {
            ArchiveDecor.PAPER_RULED -> {
                var y = 0f
                while (y < h) {
                    drawLine(hair, Offset(0f, y), Offset(w, y), 1f)
                    y += 26.dp.toPx()
                }
                drawLine(accent.copy(alpha = 0.28f), Offset(26.dp.toPx(), 0f), Offset(26.dp.toPx(), h), 2f)
            }

            ArchiveDecor.GRID_SKETCH -> {
                val step = 22.dp.toPx()
                var x = 0f
                while (x < w) {
                    drawLine(faint, Offset(x, 0f), Offset(x, h), 1f)
                    x += step
                }
                var y = 0f
                while (y < h) {
                    drawLine(faint, Offset(0f, y), Offset(w, y), 1f)
                    y += step
                }
                val hole = 5.dp.toPx()
                var hy = 20.dp.toPx()
                while (hy < h) {
                    drawCircle(hair, hole, Offset(10.dp.toPx(), hy), style = Stroke(2f))
                    hy += 46.dp.toPx()
                }
            }

            ArchiveDecor.BLOSSOM -> {
                val petal = accent.copy(alpha = 0.22f)
                var i = 0
                while (i < 22) {
                    val x = ((i * 137) % 100) / 100f * w
                    val y = ((i * 61) % 100) / 100f * h
                    drawCircle(petal, 7.dp.toPx(), Offset(x, y))
                    drawCircle(second.copy(alpha = 0.14f), 3.dp.toPx(), Offset(x + 10.dp.toPx(), y + 8.dp.toPx()))
                    i++
                }
            }

            ArchiveDecor.HERBARIUM -> {
                val stem = accent.copy(alpha = 0.30f)
                val baseX = w * 0.84f
                drawLine(stem, Offset(baseX, h * 0.92f), Offset(baseX - 24.dp.toPx(), h * 0.58f), 3f)
                var i = 0
                while (i < 6) {
                    val t = i / 6f
                    val y = h * 0.88f - t * h * 0.26f
                    val side = if (i % 2 == 0) 1 else -1
                    drawOval(
                        accent.copy(alpha = 0.22f),
                        Offset(baseX - 24.dp.toPx() + side * 8.dp.toPx(), y - 6.dp.toPx()),
                        Size(30.dp.toPx(), 14.dp.toPx())
                    )
                    i++
                }
            }

            ArchiveDecor.NEWSPRINT -> {
                val rule = ink.copy(alpha = 0.16f)
                var x = w / 4f
                while (x < w) {
                    drawLine(rule, Offset(x, h * 0.12f), Offset(x, h), 1f)
                    x += w / 4f
                }
                var y = h * 0.94f
                while (y > 0f) {
                    drawLine(ink.copy(alpha = 0.04f), Offset(0f, y), Offset(w, y), 6f)
                    y -= 5.dp.toPx()
                }
            }

            ArchiveDecor.ZEN -> {
                drawCircle(
                    accent.copy(alpha = 0.16f),
                    120.dp.toPx(),
                    Offset(w * 0.82f, h * 0.20f),
                    style = Stroke(width = 10.dp.toPx())
                )
                drawLine(hair, Offset(0f, h * 0.78f), Offset(w, h * 0.78f), 1f)
                drawLine(hair, Offset(0f, h * 0.82f), Offset(w, h * 0.82f), 1f)
            }

            ArchiveDecor.DECO_ARCH -> {
                var i = 0
                while (i < 3) {
                    val inset = i * 16.dp.toPx()
                    drawArc(
                        color = accent.copy(alpha = 0.20f),
                        startAngle = 180f,
                        sweepAngle = 180f,
                        useCenter = false,
                        topLeft = Offset(w * 0.22f + inset, h * 0.30f + inset),
                        size = Size(w * 0.56f - inset * 2, h * 0.40f - inset),
                        style = Stroke(2f)
                    )
                    i++
                }
                drawLine(accent.copy(alpha = 0.24f), Offset(0f, h * 0.10f), Offset(40.dp.toPx(), 0f), 2f)
                drawLine(accent.copy(alpha = 0.24f), Offset(w, h * 0.10f), Offset(w - 40.dp.toPx(), 0f), 2f)
            }

            ArchiveDecor.CANDLE -> {
                drawCircle(second.copy(alpha = 0.16f), 150.dp.toPx(), Offset(w * 0.5f, h * 0.10f))
                var i = 0
                while (i < 4) {
                    val y = h * (0.32f + i * 0.14f)
                    drawLine(accent.copy(alpha = 0.16f), Offset(w * 0.08f, y), Offset(w * 0.92f, y), 1f)
                    i++
                }
                drawRect(ink.copy(alpha = 0.06f), Offset(0f, h * 0.86f), Size(w, h * 0.14f))
            }

            ArchiveDecor.AERO_BUBBLES -> {
                drawRect(
                    second.copy(alpha = 0.20f),
                    Offset(0f, h * 0.82f),
                    Size(w, h * 0.18f)
                )
                var i = 0
                while (i < 9) {
                    val r = (10 + (i * 7) % 34).dp.toPx()
                    val x = ((i * 53) % 100) / 100f * w
                    val y = ((i * 31) % 70) / 100f * h
                    drawCircle(accent.copy(alpha = 0.13f), r, Offset(x, y))
                    drawCircle(Color.White.copy(alpha = 0.55f), r * 0.28f, Offset(x - r * 0.3f, y - r * 0.35f))
                    i++
                }
            }

            ArchiveDecor.Y2K_DESKTOP -> {
                drawRect(second.copy(alpha = 0.10f), Offset(0f, 0f), Size(w, 26.dp.toPx()))
                drawRect(ink.copy(alpha = 0.10f), Offset(0f, h - 30.dp.toPx()), Size(w, 30.dp.toPx()))
                drawRect(accent.copy(alpha = 0.16f), Offset(10.dp.toPx(), h - 26.dp.toPx()), Size(64.dp.toPx(), 22.dp.toPx()))
                var i = 0
                while (i < 5) {
                    val x = 18.dp.toPx() + i * 62.dp.toPx()
                    drawRect(Color.White.copy(alpha = 0.45f), Offset(x, 48.dp.toPx()), Size(44.dp.toPx(), 38.dp.toPx()))
                    i++
                }
            }

            ArchiveDecor.BAUHAUS -> {
                drawRect(accent.copy(alpha = 0.20f), Offset(w * 0.62f, 0f), Size(w * 0.38f, h * 0.16f))
                drawRect(second.copy(alpha = 0.18f), Offset(w * 0.62f, h * 0.16f), Size(w * 0.20f, h * 0.10f))
                drawRect(ink.copy(alpha = 0.14f), Offset(w * 0.82f, h * 0.16f), Size(w * 0.18f, h * 0.10f))
            }

            ArchiveDecor.TERMINAL_SCAN -> {
                var y = 0f
                while (y < h) {
                    drawLine(accent.copy(alpha = 0.05f), Offset(0f, y), Offset(w, y), 2f)
                    y += 4.dp.toPx()
                }
                val corner = 22.dp.toPx()
                val t = 2f
                drawLine(accent.copy(alpha = 0.35f), Offset(0f, corner), Offset(0f, 0f), t)
                drawLine(accent.copy(alpha = 0.35f), Offset(0f, 0f), Offset(corner, 0f), t)
                drawLine(accent.copy(alpha = 0.35f), Offset(w, h - corner), Offset(w, h), t)
                drawLine(accent.copy(alpha = 0.35f), Offset(w, h), Offset(w - corner, h), t)
            }

            ArchiveDecor.CAD_GRID -> {
                val step = 20.dp.toPx()
                var x = 0f
                while (x < w) {
                    drawLine(accent.copy(alpha = 0.08f), Offset(x, 0f), Offset(x, h), 1f)
                    x += step
                }
                var y = 0f
                while (y < h) {
                    drawLine(accent.copy(alpha = 0.08f), Offset(0f, y), Offset(w, y), 1f)
                    y += step
                }
                drawRect(accent.copy(alpha = 0.30f), Offset(4.dp.toPx(), 4.dp.toPx()), Size(w - 8.dp.toPx(), h - 8.dp.toPx()), style = Stroke(2f))
            }

            ArchiveDecor.OUTRUN -> {
                val sunY = h * 0.24f
                val sunR = 78.dp.toPx()
                drawCircle(second.copy(alpha = 0.35f), sunR, Offset(w * 0.5f, sunY))
                var i = 0
                while (i < 7) {
                    val y = sunY + i * 12.dp.toPx() - 20.dp.toPx()
                    drawRect(theme.background, Offset(w * 0.5f - sunR, y), Size(sunR * 2, 4.dp.toPx()))
                    i++
                }
                var k = -6
                while (k <= 6) {
                    drawLine(accent.copy(alpha = 0.18f), Offset(w * 0.5f + k * 12.dp.toPx(), h * 0.62f), Offset(w * 0.5f + k * 90.dp.toPx(), h), 1f)
                    k++
                }
                var j = 0
                while (j < 6) {
                    val y = h * 0.62f + j * j * 8.dp.toPx()
                    drawLine(accent.copy(alpha = 0.18f), Offset(0f, y), Offset(w, y), 1f)
                    j++
                }
            }

            ArchiveDecor.ARCADE -> {
                val cell = 16.dp.toPx()
                var x = 0f
                while (x < w) {
                    var y = 0f
                    while (y < h * 0.35f) {
                        if (((x / cell).toInt() + (y / cell).toInt()) % 5 == 0) {
                            drawRect(ink.copy(alpha = 0.10f), Offset(x, y), Size(cell / 2, cell / 2))
                        }
                        y += cell
                    }
                    x += cell
                }
                drawRect(accent.copy(alpha = 0.16f), Offset(0f, h * 0.88f), Size(w, h * 0.12f))
            }

            ArchiveDecor.LOFI_NIGHT -> {
                drawCircle(second.copy(alpha = 0.28f), 50.dp.toPx(), Offset(w * 0.78f, h * 0.14f))
                drawCircle(theme.background, 44.dp.toPx(), Offset(w * 0.83f, h * 0.12f))
                var i = 0
                while (i < 4) {
                    drawRect(accent.copy(alpha = 0.10f), Offset(w * 0.10f, h * (0.30f + i * 0.10f)), Size(w * 0.36f, 10.dp.toPx()))
                    i++
                }
                drawCircle(second.copy(alpha = 0.18f), 130.dp.toPx(), Offset(w * 0.5f, h * 0.95f))
            }

            ArchiveDecor.YAHOO -> {
                drawRect(second.copy(alpha = 0.16f), Offset(0f, 0f), Size(w, 56.dp.toPx()))
                var i = 0
                while (i < 7) {
                    drawCircle(accent.copy(alpha = 0.20f), 5.dp.toPx(), Offset(w * 0.08f + i * 26.dp.toPx(), h * 0.20f + (i % 2) * 12.dp.toPx()))
                    i++
                }
            }

            ArchiveDecor.WIN95 -> {
                drawRect(Color.White.copy(alpha = 0.10f), Offset(14.dp.toPx(), 70.dp.toPx()), Size(w - 28.dp.toPx(), h * 0.42f))
                drawRect(second.copy(alpha = 0.55f), Offset(14.dp.toPx(), 70.dp.toPx()), Size(w - 28.dp.toPx(), 20.dp.toPx()))
                drawRect(ink.copy(alpha = 0.18f), Offset(w - 66.dp.toPx(), 74.dp.toPx()), Size(48.dp.toPx(), 12.dp.toPx()))
            }

            ArchiveDecor.MANGA -> {
                val step = 7.dp.toPx()
                var gx = 0f
                while (gx < w * 0.5f) {
                    var gy = h * 0.08f
                    while (gy < h * 0.30f) {
                        drawCircle(ink.copy(alpha = 0.13f), 1.6f, Offset(gx, gy))
                        gy += step
                    }
                    gx += step
                }
                var i = 0
                while (i < 26) {
                    val start = Offset(0f, h * 0.55f + i * 14.dp.toPx())
                    drawLine(ink.copy(alpha = 0.07f), start, Offset(w * 0.45f, start.y - 40.dp.toPx()), 1.5f)
                    i++
                }
            }

            ArchiveDecor.TAROT -> {
                var i = 0
                while (i < 16) {
                    val x = ((i * 73) % 100) / 100f * w
                    val y = ((i * 37) % 60) / 100f * h
                    drawCircle(accent.copy(alpha = 0.30f), 1.8f, Offset(x, y))
                    i++
                }
                drawCircle(accent.copy(alpha = 0.22f), 46.dp.toPx(), Offset(w * 0.84f, h * 0.16f))
                drawCircle(theme.background, 38.dp.toPx(), Offset(w * 0.90f, h * 0.13f))
                drawArc(
                    accent.copy(alpha = 0.18f), 200f, 140f, false,
                    Offset(10.dp.toPx(), 60.dp.toPx()),
                    Size(w - 20.dp.toPx(), h * 0.6f),
                    style = Stroke(2f)
                )
            }

            ArchiveDecor.BRUTALIST -> {
                drawRect(accent.copy(alpha = 0.35f), Offset(0f, h * 0.62f), Size(w, 22.dp.toPx()))
                var i = 0
                while (i < 10) {
                    drawLine(ink.copy(alpha = 0.10f), Offset(0f, h * 0.62f + i * 4.dp.toPx()), Offset(w, h * 0.62f + i * 4.dp.toPx()), 1f)
                    i++
                }
                drawRect(ink.copy(alpha = 0.12f), Offset(w * 0.66f, h * 0.08f), Size(w * 0.26f, w * 0.26f), style = Stroke(3f))
            }

            ArchiveDecor.CORK -> {
                val step = 9.dp.toPx()
                var x = 0f
                while (x < w) {
                    var y = 0f
                    while (y < h) {
                        if (((x / step).toInt() * 31 + (y / step).toInt() * 17) % 7 == 0) {
                            drawCircle(ink.copy(alpha = 0.07f), 1.6f, Offset(x, y))
                        }
                        y += step
                    }
                    x += step
                }
                drawLine(ink.copy(alpha = 0.14f), Offset(w * 0.3f, 0f), Offset(w * 0.5f, h * 0.4f), 1.5f)
                drawLine(ink.copy(alpha = 0.14f), Offset(w * 0.8f, 0f), Offset(w * 0.62f, h * 0.35f), 1.5f)
            }

            ArchiveDecor.HANDHELD -> {
                drawRoundRect(
                    second.copy(alpha = 0.20f),
                    Offset(w * 0.06f, h * 0.55f),
                    Size(w * 0.88f, h * 0.38f),
                    androidx.compose.ui.geometry.CornerRadius(28.dp.toPx(), 28.dp.toPx())
                )
                val pad = Offset(w * 0.16f, h * 0.78f)
                val arm = 16.dp.toPx()
                drawRect(ink.copy(alpha = 0.35f), Offset(pad.x - arm, pad.y - 5.dp.toPx()), Size(arm * 2, 10.dp.toPx()))
                drawRect(ink.copy(alpha = 0.35f), Offset(pad.x - 5.dp.toPx(), pad.y - arm), Size(10.dp.toPx(), arm * 2))
                drawCircle(accent.copy(alpha = 0.55f), 13.dp.toPx(), Offset(w * 0.82f, h * 0.76f))
                drawCircle(accent.copy(alpha = 0.40f), 13.dp.toPx(), Offset(w * 0.68f, h * 0.80f))
            }

            ArchiveDecor.LOOKBOOK -> {
                val path = Path().apply {
                    moveTo(w * 0.45f, 0f)
                    lineTo(w, 0f)
                    lineTo(w, h * 0.55f)
                    close()
                }
                drawPath(path, ink.copy(alpha = 0.05f))
                drawLine(ink.copy(alpha = 0.12f), Offset(0f, h * 0.18f), Offset(w * 0.42f, h * 0.18f), 1f)
                drawLine(ink.copy(alpha = 0.12f), Offset(0f, h * 0.20f), Offset(w * 0.30f, h * 0.20f), 1f)
                var i = 0
                while (i < 3) {
                    val y = h * (0.80f + i * 0.05f)
                    drawLine(accent.copy(alpha = 0.18f), Offset(w * 0.55f, y), Offset(w * 0.95f, y), 1f)
                    i++
                }
            }
        }
    }
}

/**
 * Small drawn flourishes used by the chrome: a tape strip, a stitched border, a
 * pixel corner. Kept here next to the backdrop so both use the same colors.
 */
@Composable
fun ArchiveTape(theme: ArchiveTheme, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val step = 12.dp.toPx()
        var x = 0f
        while (x < size.width) {
            drawLine(
                theme.accentSecond.copy(alpha = 0.75f),
                Offset(x, 0f),
                Offset(x, size.height),
                step / 3f,
                cap = StrokeCap.Butt
            )
            x += step
        }
    }
}

/** A ring of dots, used by the arcade and handheld headers. */
@Composable
fun ArchiveDotRow(theme: ArchiveTheme, modifier: Modifier = Modifier, dots: Int = 5) {
    Canvas(modifier.fillMaxSize()) {
        val r = size.height / 3f
        val gap = size.width / dots
        var i = 0
        while (i < dots) {
            drawCircle(theme.inkMuted.copy(alpha = 0.55f), r, Offset(gap * i + gap / 2f, size.height / 2f))
            i++
        }
    }
}

/** Diagonal stripes, used behind brutalist and Y2K chips. */
@Composable
fun ArchiveStripes(theme: ArchiveTheme, modifier: Modifier = Modifier) {
    Canvas(modifier.fillMaxSize()) {
        val step = 14.dp.toPx()
        var x = -size.height
        while (x < size.width) {
            drawLine(theme.accentColor.copy(alpha = 0.16f), Offset(x, size.height), Offset(x + size.height, 0f), 6f)
            x += step
        }
    }
}
