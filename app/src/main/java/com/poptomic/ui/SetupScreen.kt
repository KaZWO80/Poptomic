package com.poptomic.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.poptomic.engine.Board
import kotlin.math.roundToInt

private data class Preset(val label: String, val width: Int, val height: Int)

private val PRESETS = listOf(
    Preset("Klein", 5, 5),
    Preset("Mittel", 6, 9),
    Preset("Groß", 8, 12),
)

@Composable
fun SetupScreen(
    config: GameConfig,
    onConfigChange: (GameConfig) -> Unit,
    onStart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            "Poptomic",
            fontSize = 40.sp,
            fontWeight = FontWeight.Bold,
            color = PopColors.player(0),
        )
        Text(
            "Lege abwechselnd Körner. Ist ein Feld voll, poppt es auf und erobert seine Nachbarn.",
            style = MaterialTheme.typography.bodyLarge,
        )

        Text("Spielfeld", style = MaterialTheme.typography.titleMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            for (p in PRESETS) {
                val selected = p.width == config.width && p.height == config.height
                val onClick = { onConfigChange(config.copy(width = p.width, height = p.height)) }
                val label = "${p.label}\n${p.width}×${p.height}"
                val padding = PaddingValues(horizontal = 4.dp, vertical = 8.dp)
                val buttonModifier = Modifier.weight(1f)
                if (selected) {
                    Button(onClick = onClick, modifier = buttonModifier, contentPadding = padding) {
                        Text(label, textAlign = TextAlign.Center)
                    }
                } else {
                    OutlinedButton(onClick = onClick, modifier = buttonModifier, contentPadding = padding) {
                        Text(label, textAlign = TextAlign.Center)
                    }
                }
            }
        }

        SizeSlider("Breite", config.width, Board.MIN_SIZE, Board.MAX_WIDTH) {
            onConfigChange(config.copy(width = it))
        }
        SizeSlider("Höhe", config.height, Board.MIN_SIZE, Board.MAX_HEIGHT) {
            onConfigChange(config.copy(height = it))
        }

        Text("Spieler", style = MaterialTheme.typography.titleMedium)
        for (player in 0..1) {
            OutlinedTextField(
                value = config.names[player],
                onValueChange = { name ->
                    val names = config.names.toMutableList().also { it[player] = name.take(16) }
                    onConfigChange(config.copy(names = names))
                },
                label = { Text("Spieler ${player + 1}") },
                singleLine = true,
                textStyle = MaterialTheme.typography.bodyLarge.copy(color = PopColors.player(player)),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        Spacer(Modifier.height(8.dp))
        Button(onClick = onStart, modifier = Modifier.fillMaxWidth().height(56.dp)) {
            Text("Spiel starten", fontSize = 18.sp)
        }

        Text(
            "Regeln: Ecken platzen bei 2, Randfelder bei 3, innere Felder bei 4 Körnern. " +
                "Du darfst nur in leere oder eigene Felder legen. Wer keine Felder mehr hat, scheidet aus.",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
        )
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
            colors = SliderDefaults.colors(),
        )
    }
}
