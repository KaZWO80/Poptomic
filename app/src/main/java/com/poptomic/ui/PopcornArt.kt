package com.poptomic.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.withTransform
import kotlin.math.PI
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.sin
import kotlin.random.Random

/** Farben im Kino-Popcorn-Stil. */
object CinemaColors {
    val CurtainDark = Color(0xFF06363B)
    val CurtainMid = Color(0xFF0D5E66)
    val CurtainLight = Color(0xFF2A9AA0)
    val StripeRed = Color(0xFFD32F2F)
    val StripeRedDark = Color(0xFFA51C1C)
    val StripeWhite = Color(0xFFFFF8F0)
    val Gold = Color(0xFFFFC23A)
    val GoldLight = Color(0xFFFFE9A8)
    val Glow = Color(0xFFFFB300)
    val PopCream = Color(0xFFFFF4D6)
    val PopButter = Color(0xFFFCDD86)
    val PopShade = Color(0xFFE0A23E)
    val Hull = Color(0xFF9C5A22)
}

// ---------------------------------------------------------------- Vorhang

/** Türkiser Bühnenvorhang mit Falten, Spotlicht und dunklem Rand. */
fun DrawScope.drawCurtain() {
    drawRect(Brush.verticalGradient(listOf(CinemaColors.CurtainMid, CinemaColors.CurtainDark)))
    val foldWidth = 44f * density
    val folds = ceil(size.width / foldWidth).toInt() + 1
    for (i in 0 until folds) {
        val x0 = i * foldWidth - foldWidth * 0.25f
        drawRect(
            brush = Brush.horizontalGradient(
                0f to CinemaColors.CurtainDark.copy(alpha = 0.55f),
                0.45f to CinemaColors.CurtainLight.copy(alpha = 0.45f),
                0.6f to CinemaColors.CurtainLight.copy(alpha = 0.25f),
                1f to CinemaColors.CurtainDark.copy(alpha = 0.55f),
                startX = x0,
                endX = x0 + foldWidth,
            ),
            topLeft = Offset(x0, 0f),
            size = Size(foldWidth, size.height),
        )
    }
    // Spotlicht von oben
    drawRect(
        Brush.radialGradient(
            listOf(Color.White.copy(alpha = 0.22f), Color.Transparent),
            center = Offset(size.width * 0.5f, size.height * 0.22f),
            radius = size.width * 0.85f,
        ),
    )
    // dunkler Rand unten
    drawRect(
        Brush.verticalGradient(
            0.6f to Color.Transparent,
            1f to Color.Black.copy(alpha = 0.45f),
        ),
    )
}

// ---------------------------------------------------------------- Lichtspuren

/** Goldene, leuchtende Schwünge an den Seiten; [time] in Sekunden lässt Funken wandern. */
fun DrawScope.drawGoldenSwirls(time: Float) {
    val w = size.width
    val h = size.height
    val left = Path().apply {
        moveTo(-0.05f * w, 0.62f * h)
        cubicTo(0.25f * w, 0.52f * h, 0.30f * w, 0.78f * h, 0.02f * w, 0.74f * h)
        cubicTo(-0.12f * w, 0.72f * h, 0.05f * w, 0.60f * h, 0.20f * w, 0.66f * h)
    }
    val right = Path().apply {
        moveTo(1.05f * w, 0.30f * h)
        cubicTo(0.72f * w, 0.36f * h, 0.70f * w, 0.52f * h, 0.98f * w, 0.50f * h)
        cubicTo(1.10f * w, 0.49f * h, 0.92f * w, 0.42f * h, 0.80f * w, 0.47f * h)
    }
    for (path in listOf(left, right)) {
        drawPath(path, CinemaColors.Glow.copy(alpha = 0.10f), style = Stroke(26f * density, cap = StrokeCap.Round))
        drawPath(path, CinemaColors.Glow.copy(alpha = 0.22f), style = Stroke(10f * density, cap = StrokeCap.Round))
        drawPath(path, CinemaColors.GoldLight.copy(alpha = 0.9f), style = Stroke(2.2f * density, cap = StrokeCap.Round))
    }
    // funkelnde Punkte
    val rnd = Random(7)
    repeat(28) {
        val x = rnd.nextFloat() * w
        val y = rnd.nextFloat() * h * 0.85f
        val phase = rnd.nextFloat() * 2f * PI.toFloat()
        val speed = 1.5f + rnd.nextFloat() * 2f
        val a = (0.5f + 0.5f * sin(time * speed + phase)).let { it * it }
        drawSparkle(Offset(x, y), (2.5f + rnd.nextFloat() * 4f) * density, a)
    }
}

fun DrawScope.drawSparkle(center: Offset, radius: Float, alpha: Float) {
    if (alpha < 0.02f) return
    drawCircle(
        Brush.radialGradient(
            listOf(CinemaColors.GoldLight.copy(alpha = alpha), Color.Transparent),
            center = center,
            radius = radius * 3f,
        ),
        radius * 3f,
        center,
    )
    val c = CinemaColors.GoldLight.copy(alpha = alpha)
    drawLine(c, center - Offset(radius * 2f, 0f), center + Offset(radius * 2f, 0f), strokeWidth = radius * 0.35f)
    drawLine(c, center - Offset(0f, radius * 2f), center + Offset(0f, radius * 2f), strokeWidth = radius * 0.35f)
}

// ---------------------------------------------------------------- Popcorn

/**
 * Form eines Popcorns: einige überlappende „Blasen“. Wird einmal pro Korn erzeugt,
 * damit jedes Korn anders aussieht, aber beim Zeichnen nicht neu gewürfelt wird.
 * Pro Blase: dx, dy, Radius (alles relativ zum Korn-Radius), Farbtyp.
 */
class KernelShape(seed: Int) {
    val lobes: FloatArray
    val hullAngle: Float

    init {
        val rnd = Random(seed)
        val n = 5 + rnd.nextInt(3)
        lobes = FloatArray(n * 4)
        val start = rnd.nextFloat() * 2f * PI.toFloat()
        for (i in 0 until n) {
            val a = start + i * 2f * PI.toFloat() / n + (rnd.nextFloat() - 0.5f) * 0.6f
            val dist = if (i == 0) 0f else 0.32f + rnd.nextFloat() * 0.18f
            lobes[i * 4] = cos(a) * dist
            lobes[i * 4 + 1] = sin(a) * dist
            lobes[i * 4 + 2] = 0.42f + rnd.nextFloat() * 0.2f
            lobes[i * 4 + 3] = if (rnd.nextFloat() < 0.35f) 1f else 0f
        }
        hullAngle = rnd.nextFloat() * 2f * PI.toFloat()
    }
}

/**
 * Zeichnet ein Popcorn. [puff] 0 = noch ein Maiskorn, 1 = voll aufgepoppt (Werte > 1 überschwingen kurz).
 */
fun DrawScope.drawKernel(
    center: Offset,
    radius: Float,
    shape: KernelShape,
    rotation: Float = 0f,
    puff: Float = 1f,
    alpha: Float = 1f,
    outline: Color? = null,
) {
    if (alpha <= 0f) return
    if (puff < 0.25f) {
        // noch geschlossenes Maiskorn
        val r = radius * 0.32f
        if (outline != null) {
            drawOval(
                outline.copy(alpha = alpha),
                topLeft = center - Offset(r * 0.8f + r * 0.3f, r * 1.3f),
                size = Size(r * 2.2f, r * 2.6f),
            )
        }
        drawOval(
            CinemaColors.PopShade.copy(alpha = alpha),
            topLeft = center - Offset(r * 0.8f, r),
            size = Size(r * 1.6f, r * 2f),
        )
        drawOval(
            CinemaColors.Hull.copy(alpha = alpha * 0.6f),
            topLeft = center - Offset(r * 0.5f, -r * 0.1f),
            size = Size(r, r * 0.8f),
        )
        return
    }
    val s = radius * puff
    withTransform({ rotate(rotation, center) }) {
        val l = shape.lobes
        val n = l.size / 4
        // Umriss in Spielerfarbe
        if (outline != null) {
            val ow = 0.13f * s
            for (i in 0 until n) {
                drawCircle(
                    outline.copy(alpha = alpha),
                    l[i * 4 + 2] * s + ow,
                    Offset(center.x + l[i * 4] * s + 0.03f * s, center.y + l[i * 4 + 1] * s + 0.045f * s),
                )
            }
        }
        // Schatten
        for (i in 0 until n) {
            drawCircle(
                CinemaColors.PopShade.copy(alpha = alpha),
                l[i * 4 + 2] * s,
                Offset(center.x + l[i * 4] * s + 0.06f * s, center.y + l[i * 4 + 1] * s + 0.09f * s),
            )
        }
        // Körper
        for (i in 0 until n) {
            val color = if (l[i * 4 + 3] > 0.5f) CinemaColors.PopButter else CinemaColors.PopCream
            drawCircle(
                color.copy(alpha = alpha),
                l[i * 4 + 2] * s * 0.92f,
                Offset(center.x + l[i * 4] * s, center.y + l[i * 4 + 1] * s),
            )
        }
        // Glanzlichter
        for (i in 0 until n) {
            drawCircle(
                Color.White.copy(alpha = alpha * 0.7f),
                l[i * 4 + 2] * s * 0.28f,
                Offset(center.x + l[i * 4] * s - 0.12f * s, center.y + l[i * 4 + 1] * s - 0.14f * s),
            )
        }
        // Schalenrest
        val hx = center.x + cos(shape.hullAngle) * 0.18f * s
        val hy = center.y + sin(shape.hullAngle) * 0.18f * s
        drawOval(
            CinemaColors.Hull.copy(alpha = alpha * 0.85f),
            topLeft = Offset(hx - 0.12f * s, hy - 0.08f * s),
            size = Size(0.24f * s, 0.16f * s),
        )
    }
}

// ---------------------------------------------------------------- Tüten

/** Rot-weiß gestreifte Popcorn-Tüte, gefüllt mit einem Häufchen Popcorn. [bottom] = Mitte der Unterkante. */
fun DrawScope.drawBucket(
    bottom: Offset,
    width: Float,
    height: Float,
    tilt: Float,
    seed: Int,
    outline: Color? = null,
    kernels: Int = 16,
) {
    rotate(tilt, bottom) {
        val topW = width
        val botW = width * 0.74f
        val top = bottom.y - height
        val body = Path().apply {
            moveTo(bottom.x - topW / 2, top)
            lineTo(bottom.x + topW / 2, top)
            lineTo(bottom.x + botW / 2, bottom.y)
            lineTo(bottom.x - botW / 2, bottom.y)
            close()
        }
        // Popcorn-Häufchen oben
        val rnd = Random(seed)
        val kr = width * 0.13f
        repeat(kernels) { i ->
            val fx = (rnd.nextFloat() - 0.5f) * topW * 0.95f
            val bump = (1f - (2f * fx / topW) * (2f * fx / topW)) * height * 0.32f
            val fy = top - rnd.nextFloat() * bump
            drawKernel(
                Offset(bottom.x + fx, fy),
                kr * (0.85f + rnd.nextFloat() * 0.3f),
                KernelShape(seed * 100 + i),
                rnd.nextFloat() * 360f,
                outline = outline,
            )
        }
        clipPath(body) {
            drawRect(CinemaColors.StripeWhite, Offset(bottom.x - topW / 2, top), Size(topW, height))
            val stripes = 7
            val sw = topW / stripes
            for (k in 0 until stripes step 2) {
                val xt = bottom.x - topW / 2 + (k + 0.5f) * sw
                val xb = bottom.x - botW / 2 + (k + 0.5f) * (botW / stripes)
                val stripe = Path().apply {
                    moveTo(xt, top)
                    lineTo(xt + sw, top)
                    lineTo(xb + botW / stripes, bottom.y)
                    lineTo(xb, bottom.y)
                    close()
                }
                drawPath(stripe, CinemaColors.StripeRed)
            }
            // Rundung / Schatten
            drawRect(
                Brush.horizontalGradient(
                    0f to Color.Black.copy(alpha = 0.25f),
                    0.35f to Color.Transparent,
                    0.7f to Color.Transparent,
                    1f to Color.Black.copy(alpha = 0.3f),
                    startX = bottom.x - topW / 2,
                    endX = bottom.x + topW / 2,
                ),
                Offset(bottom.x - topW / 2, top),
                Size(topW, height),
            )
        }
        // Rand oben
        drawRect(
            CinemaColors.StripeWhite,
            Offset(bottom.x - topW / 2 - width * 0.02f, top - width * 0.02f),
            Size(topW + width * 0.04f, width * 0.05f),
        )
        // ein paar Körner vor dem Rand
        repeat(4) { i ->
            val fx = (rnd.nextFloat() - 0.5f) * topW * 0.8f
            drawKernel(
                Offset(bottom.x + fx, top - kr * 0.2f),
                kr,
                KernelShape(seed * 100 + 50 + i),
                rnd.nextFloat() * 360f,
                outline = outline,
            )
        }
    }
}

// ---------------------------------------------------------------- Plakette

/** Fünfzackiger Stern als Pfad. */
fun starPath(center: Offset, outer: Float, inner: Float = outer * 0.45f): Path = Path().apply {
    for (i in 0 until 10) {
        val r = if (i % 2 == 0) outer else inner
        val a = -PI / 2 + i * PI / 5
        val p = Offset(center.x + (r * cos(a)).toFloat(), center.y + (r * sin(a)).toFloat())
        if (i == 0) moveTo(p.x, p.y) else lineTo(p.x, p.y)
    }
    close()
}

/** Runde Kino-Plakette mit Strahlen, goldenem Ring und Sternen, wie hinter einem Logo-Schriftzug. */
fun DrawScope.drawBadge(center: Offset, radius: Float) {
    // Strahlen
    clipPath(Path().apply { addOval(Rect(center, radius)) }) {
        drawCircle(CinemaColors.StripeWhite, radius, center)
        val rays = 20
        for (i in 0 until rays step 2) {
            val a0 = i * 2 * PI / rays
            val a1 = (i + 1) * 2 * PI / rays
            val ray = Path().apply {
                moveTo(center.x, center.y)
                lineTo(center.x + (radius * 1.5f * cos(a0)).toFloat(), center.y + (radius * 1.5f * sin(a0)).toFloat())
                lineTo(center.x + (radius * 1.5f * cos(a1)).toFloat(), center.y + (radius * 1.5f * sin(a1)).toFloat())
                close()
            }
            drawPath(ray, CinemaColors.StripeRed)
        }
        drawCircle(
            Brush.radialGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.25f)), center, radius),
            radius,
            center,
        )
    }
    // Ringe
    drawCircle(CinemaColors.Gold, radius * 1.0f, center, style = Stroke(radius * 0.16f))
    drawCircle(CinemaColors.StripeRedDark, radius * 1.09f, center, style = Stroke(radius * 0.04f))
    drawCircle(CinemaColors.StripeRedDark, radius * 0.91f, center, style = Stroke(radius * 0.025f))
    // Sterne auf dem Ring
    for (k in -2..2) {
        val a = -PI / 2 + k * 0.36
        val p = Offset(center.x + (radius * cos(a)).toFloat(), center.y + (radius * sin(a)).toFloat())
        drawPath(starPath(p, radius * 0.07f), CinemaColors.StripeRedDark)
    }
    for (k in -1..1 step 2) {
        val a = PI / 2 + k * 0.5
        val p = Offset(center.x + (radius * cos(a)).toFloat(), center.y + (radius * sin(a)).toFloat())
        drawPath(starPath(p, radius * 0.07f), CinemaColors.StripeRedDark)
    }
}

/** Lineare Interpolation, kleine Hilfe für Animationen. */
fun lerpF(a: Float, b: Float, t: Float): Float = a + (b - a) * t

/** Überschwingende Kurve für das Aufpoppen. */
fun easeOutBack(t: Float): Float {
    val c1 = 1.9f
    val c3 = c1 + 1f
    val x = t - 1f
    return max(0f, 1f + c3 * x * x * x + c1 * x * x)
}
