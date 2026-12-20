package com.poptomic.ui

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Canvas
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.drawscope.CanvasDrawScope
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.random.Random

/**
 * Popcorn im Menü: Jeder Tipp lässt ein Korn aufpoppen; es springt hoch, fällt herunter
 * und bleibt unten auf einem wachsenden Haufen liegen.
 *
 * Gelandete Körner werden einmal in ein Bild gezeichnet, damit auch Hunderte flüssig bleiben.
 */
class PopcornField(private val random: Random = Random.Default) {

    private class Kernel(
        var x: Float,
        var y: Float,
        var vx: Float,
        var vy: Float,
        var rotation: Float,
        val spin: Float,
        val radius: Float,
        val shape: KernelShape,
        val outline: Color?,
    ) {
        var age = 0f
        var fading = false
        var alpha = 1f
    }

    private val flying = mutableListOf<Kernel>()
    private var heights = FloatArray(0)
    private var binWidth = 1f
    private var width = 0f
    private var height = 0f
    private var density = 1f
    private var pile: ImageBitmap? = null
    private val pileScope = CanvasDrawScope()
    private var seedCounter = 0

    var settledCount = 0
        private set

    val isBusy: Boolean get() = flying.isNotEmpty()

    /** Muss bei jeder Größenänderung aufgerufen werden; ein neuer Bildschirm beginnt mit leerem Haufen. */
    fun resize(w: Float, h: Float, density: Float) {
        if (w == width && h == height) return
        width = w
        height = h
        this.density = density
        binWidth = 6f * density
        heights = FloatArray(max(1, (w / binWidth).toInt() + 1))
        flying.clear()
        settledCount = 0
        pile = if (w >= 1f && h >= 1f) ImageBitmap(w.roundToInt(), h.roundToInt()) else null
    }

    /** Ein neues Korn poppt an [at] auf; [outline] = Randfarbe, z. B. die Spielerfarbe. */
    fun spawn(at: Offset, outline: Color? = null, sizeScale: Float = 1f) {
        if (width <= 0f) return
        val d = density
        flying += Kernel(
            x = at.x,
            y = at.y,
            vx = (random.nextFloat() - 0.5f) * 260f * d,
            vy = -(220f + random.nextFloat() * 260f) * d,
            rotation = random.nextFloat() * 360f,
            spin = (random.nextFloat() - 0.5f) * 540f,
            radius = (13f + random.nextFloat() * 6f) * d * sizeScale,
            shape = KernelShape(seedCounter++ * 7919 + random.nextInt(1000)),
            outline = outline,
        )
        if (flying.size > MAX_FLYING) flying.removeAt(0)
    }

    /** Schreitet die Simulation um [dt] Sekunden fort. */
    fun step(dt: Float) {
        if (width <= 0f) return
        val t = min(dt, 0.05f)
        val g = 1500f * density
        val iter = flying.iterator()
        while (iter.hasNext()) {
            val k = iter.next()
            k.age += t
            if (k.fading) {
                k.alpha -= t * 2.5f
                k.vy += g * t * 0.3f
                k.y += k.vy * t
                if (k.alpha <= 0f) iter.remove()
                continue
            }
            if (k.age < POP_TIME) continue // poppt gerade auf der Stelle auf
            k.vy += g * t
            k.x += k.vx * t
            k.y += k.vy * t
            k.rotation += k.spin * t
            // Wände
            if (k.x < k.radius) { k.x = k.radius; k.vx = abs(k.vx) * 0.5f }
            if (k.x > width - k.radius) { k.x = width - k.radius; k.vx = -abs(k.vx) * 0.5f }
            if (k.vy > 0f && k.y + k.radius * 0.55f >= surfaceAt(k.x)) {
                if (!trySlide(k)) {
                    land(k)
                    if (!k.fading) iter.remove()
                }
            }
        }
    }

    private fun bin(x: Float): Int = (x / binWidth).toInt().coerceIn(0, heights.size - 1)

    private fun surfaceAt(x: Float): Float = height - heights[bin(x)]

    /** Liegt daneben eine deutlich tiefere Stelle, rutscht das Korn dorthin weiter. */
    private fun trySlide(k: Kernel): Boolean {
        val b = bin(k.x)
        val span = max(1, (k.radius / binWidth).toInt())
        val here = heights[b]
        val left = heights[max(0, b - span)]
        val right = heights[min(heights.size - 1, b + span)]
        val drop = k.radius * 0.7f
        val goLeft = here - left > drop && b - span >= 0
        val goRight = here - right > drop && b + span < heights.size
        if (!goLeft && !goRight) return false
        val dir = when {
            goLeft && goRight -> if (left < right) -1 else if (right < left) 1 else if (random.nextBoolean()) -1 else 1
            goLeft -> -1
            else -> 1
        }
        k.x += dir * k.radius * 0.6f
        k.vx = dir * 60f * density
        k.vy = 40f * density
        k.y = surfaceAt(k.x) - k.radius * 1.2f
        return true
    }

    private fun land(k: Kernel) {
        val top = surfaceAt(k.x)
        if (height - top > height * MAX_PILE_FRACTION || settledCount >= MAX_SETTLED) {
            k.fading = true // Haufen ist voll: Korn verblasst
            return
        }
        k.y = top - k.radius * 0.45f
        // Höhenprofil anheben (Hügel um das Korn)
        val reach = k.radius * 1.1f
        val from = bin(k.x - reach)
        val to = bin(k.x + reach)
        for (b in from..to) {
            val dx = (b * binWidth + binWidth / 2f - k.x) / reach
            val bump = (k.y - k.radius * 0.35f) + k.radius * 0.8f * dx * dx
            heights[b] = max(heights[b], height - bump)
        }
        settledCount++
        val image = pile ?: return
        pileScope.draw(Density(density), LayoutDirection.Ltr, Canvas(image), Size(width, height)) {
            drawKernel(Offset(k.x, k.y), k.radius, k.shape, k.rotation, outline = k.outline)
        }
    }

    /** Zeichnet Haufen und fliegende Körner. */
    fun DrawScope.drawField() {
        pile?.let { drawImage(it) }
        for (k in flying) {
            val puff = if (k.age < POP_TIME) easeOutBack(k.age / POP_TIME) else 1f
            if (k.age < POP_TIME) {
                // kleiner Lichtblitz beim Aufpoppen
                drawSparkle(Offset(k.x, k.y), k.radius * 0.5f, 1f - k.age / POP_TIME)
            }
            drawKernel(Offset(k.x, k.y), k.radius, k.shape, k.rotation, puff, k.alpha, k.outline)
        }
    }

    /** Füllt den Haufen sofort mit [count] Körnern, z. B. für Vorschaubilder. */
    fun prefill(count: Int, outlines: List<Color?> = listOf(null)) {
        repeat(count) {
            spawn(
                Offset(random.nextFloat() * width, height * (0.2f + random.nextFloat() * 0.4f)),
                outlines[random.nextInt(outlines.size)],
            )
            repeat(200) { step(1f / 60f) }
        }
    }

    companion object {
        const val POP_TIME = 0.14f
        const val MAX_FLYING = 120
        const val MAX_SETTLED = 1500
        const val MAX_PILE_FRACTION = 0.32f
    }
}
