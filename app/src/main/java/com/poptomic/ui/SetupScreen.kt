package com.poptomic.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poptomic.engine.Board
import kotlin.math.roundToInt
import kotlin.random.Random

private data class Preset(val label: String, val width: Int, val height: Int)

private val PRESETS = listOf(
    Preset("Klein", 5, 5),
    Preset("Mittel", 6, 9),
    Preset("Groß", 8, 12),
)

/**
 * Hauptmenü im Kino-Popcorn-Stil. Jeder Tipp – auch auf Knöpfe oder daneben – lässt im Hintergrund
 * ein Korn aufpoppen, das herunterfällt und sich unten zu einem Haufen sammelt.
 *
 * @param onPop wird bei jedem Tipp mit dem Stereo-Panorama (-1 links … 1 rechts) aufgerufen
 * @param prefillKernels nur für Vorschaubilder: so viele Körner liegen schon zu Beginn
 */
@Composable
fun SetupScreen(
    config: GameConfig,
    onConfigChange: (GameConfig) -> Unit,
    onStart: () -> Unit,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    onPop: (pan: Float) -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(0.dp),
    prefillKernels: Int = 0,
) {
    val field = remember { PopcornField(if (prefillKernels > 0) Random(3) else Random.Default) }
    val prefillDone = remember { BooleanArray(1) }
    var time by remember { mutableFloatStateOf(0f) }
    var frame by remember { mutableIntStateOf(0) }

    LaunchedEffect(field) {
        var last = -1L
        while (true) {
            withFrameNanos { now ->
                if (last >= 0) {
                    val dt = (now - last) / 1_000_000_000f
                    time += dt
                    field.step(dt)
                }
                last = now
                frame++
            }
        }
    }

    Box(
        modifier
            .fillMaxSize()
            .pointerInput(field) {
                awaitEachGesture {
                    // Initial-Pass: sieht jeden Tipp zuerst, ohne ihn den Knöpfen wegzunehmen
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    field.spawn(down.position)
                    onPop(if (size.width > 0) down.position.x / size.width * 2f - 1f else 0f)
                }
            },
    ) {
        Canvas(Modifier.fillMaxSize()) {
            if (frame < 0) return@Canvas // liest den Frame-Zähler, damit jedes Bild neu gezeichnet wird
            field.resize(size.width, size.height, density)
            if (prefillKernels > 0 && !prefillDone[0]) {
                field.prefill(prefillKernels)
                prefillDone[0] = true
            }
            drawCurtain()
            drawGoldenSwirls(time)
            val w = size.width
            val h = size.height
            drawBucket(Offset(w * 0.16f, h * 1.01f), w * 0.34f, w * 0.40f, tilt = -9f, seed = 1)
            drawBucket(Offset(w * 0.86f, h * 1.02f), w * 0.30f, w * 0.36f, tilt = 11f, seed = 2)
            with(field) { drawField() }
        }

        MenuContent(
            config = config,
            onConfigChange = onConfigChange,
            onStart = onStart,
            soundOn = soundOn,
            onToggleSound = onToggleSound,
            contentPadding = contentPadding,
        )
    }
}

@Composable
private fun MenuContent(
    config: GameConfig,
    onConfigChange: (GameConfig) -> Unit,
    onStart: () -> Unit,
    soundOn: Boolean,
    onToggleSound: () -> Unit,
    contentPadding: PaddingValues,
) {
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(contentPadding)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(Modifier.fillMaxWidth()) {
            Spacer(Modifier.weight(1f))
            Surface(
                color = Color.Black.copy(alpha = 0.35f),
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, CinemaColors.Gold.copy(alpha = 0.6f)),
                modifier = Modifier.clickable(onClick = onToggleSound),
            ) {
                Text(
                    if (soundOn) "Ton an" else "Ton aus",
                    color = CinemaColors.GoldLight,
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                )
            }
        }

        LogoBadge()

        Text(
            "Tippe irgendwo hin – es poppt!",
            color = Color.White.copy(alpha = 0.85f),
            style = MaterialTheme.typography.bodyMedium,
        )

        Surface(
            color = PopColors.Cream.copy(alpha = 0.95f),
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(2.dp, CinemaColors.Gold),
            shadowElevation = 10.dp,
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SectionTitle("Spielfeld")
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    for (p in PRESETS) {
                        val selected = p.width == config.width && p.height == config.height
                        val onClick = { onConfigChange(config.copy(width = p.width, height = p.height)) }
                        val label = "${p.label}\n${p.width}×${p.height}"
                        val padding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                        val buttonModifier = Modifier.weight(1f)
                        if (selected) {
                            Button(
                                onClick = onClick,
                                modifier = buttonModifier,
                                contentPadding = padding,
                                colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.StripeRed),
                            ) { Text(label, textAlign = TextAlign.Center) }
                        } else {
                            OutlinedButton(
                                onClick = onClick,
                                modifier = buttonModifier,
                                contentPadding = padding,
                                border = BorderStroke(1.5.dp, CinemaColors.StripeRed),
                                colors = ButtonDefaults.outlinedButtonColors(contentColor = CinemaColors.StripeRedDark),
                            ) { Text(label, textAlign = TextAlign.Center) }
                        }
                    }
                }

                SizeSlider("Breite", config.width, Board.MIN_SIZE, Board.MAX_WIDTH) {
                    onConfigChange(config.copy(width = it))
                }
                SizeSlider("Höhe", config.height, Board.MIN_SIZE, Board.MAX_HEIGHT) {
                    onConfigChange(config.copy(height = it))
                }

                SectionTitle("Spieler")
                for (player in 0..1) {
                    OutlinedTextField(
                        value = config.names[player],
                        onValueChange = { name ->
                            val names = config.names.toMutableList().also { it[player] = name.take(16) }
                            onConfigChange(config.copy(names = names))
                        },
                        label = { Text("Spieler ${player + 1}") },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = PopColors.player(player),
                            fontWeight = FontWeight.SemiBold,
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = PopColors.player(player),
                            focusedLabelColor = PopColors.player(player),
                        ),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }

                Text(
                    "Ecken platzen bei 2, Randfelder bei 3, innere Felder bei 4 Körnern. " +
                        "Gelegt wird nur in leere oder eigene Felder. Wer keine Felder mehr hat, ist raus.",
                    style = MaterialTheme.typography.bodySmall,
                    color = PopColors.Ink.copy(alpha = 0.7f),
                )
            }
        }

        Button(
            onClick = onStart,
            modifier = Modifier.fillMaxWidth().height(62.dp),
            shape = RoundedCornerShape(50),
            border = BorderStroke(3.dp, CinemaColors.Gold),
            colors = ButtonDefaults.buttonColors(containerColor = CinemaColors.StripeRed, contentColor = Color.White),
            elevation = ButtonDefaults.buttonElevation(defaultElevation = 8.dp),
        ) {
            Text("Los geht's!", fontSize = 22.sp, fontWeight = FontWeight.Bold)
        }

        // Platz, damit man über den Popcorn-Haufen hinaus scrollen kann
        Spacer(Modifier.height(120.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text,
        style = MaterialTheme.typography.titleMedium,
        fontWeight = FontWeight.Bold,
        color = CinemaColors.StripeRedDark,
    )
}

/** Schriftzug „Poptomic“ auf einer runden Kino-Plakette. */
@Composable
fun LogoBadge(modifier: Modifier = Modifier) {
    val outline = with(LocalDensity.current) { 9.dp.toPx() }
    val logoStyle = TextStyle(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Bold,
        fontSize = 66.sp,
    )
    Box(modifier.fillMaxWidth().height(190.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(168.dp)) {
            drawBadge(center, size.minDimension / 2f * 0.9f)
        }
        Box(Modifier.rotate(-6f), contentAlignment = Alignment.Center) {
            Text(
                "Poptomic",
                style = logoStyle.copy(
                    drawStyle = Stroke(width = outline, join = StrokeJoin.Round),
                    shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, outline * 0.6f), outline),
                ),
                color = CinemaColors.StripeRedDark,
            )
            Text("Poptomic", style = logoStyle, color = Color.White)
        }
    }
}

@Composable
private fun SizeSlider(label: String, value: Int, min: Int, max: Int, onChange: (Int) -> Unit) {
    Column {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text("$label: ", style = MaterialTheme.typography.bodyLarge)
            Text("$value", style = MaterialTheme.typography.bodyLarge, fontWeight = FontWeight.Bold)
        }
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(min, max)) },
            valueRange = min.toFloat()..max.toFloat(),
            steps = max - min - 1,
            colors = SliderDefaults.colors(
                thumbColor = CinemaColors.StripeRed,
                activeTrackColor = CinemaColors.StripeRed,
                activeTickColor = Color.White,
                inactiveTrackColor = CinemaColors.StripeRed.copy(alpha = 0.2f),
            ),
        )
    }
}
