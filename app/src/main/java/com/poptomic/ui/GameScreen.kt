package com.poptomic.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.poptomic.engine.PLAYER_COUNT

@Composable
fun GameScreen(vm: GameViewModel, modifier: Modifier = Modifier) {
    BackHandler { vm.backToSetup() }

    val state = vm.state
    val board = vm.shownBoard

    Column(modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            for (player in 0 until PLAYER_COUNT) {
                PlayerBadge(
                    name = vm.playerName(player),
                    color = PopColors.player(player),
                    cells = board.cellsOf(player),
                    active = !state.isOver && state.currentPlayer == player,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        val status = when {
            vm.animating -> "Popp, popp, popp …"
            state.isOver -> "${vm.playerName(state.winner!!)} hat gewonnen"
            vm.lastChain > 1 -> "Kettenreaktion: ${vm.lastChain} Felder geplatzt! " +
                "${vm.playerName(state.currentPlayer)} ist dran."
            else -> "${vm.playerName(state.currentPlayer)} ist dran."
        }
        Text(status, style = MaterialTheme.typography.bodyLarge, maxLines = 2)

        BoardView(
            board = board,
            popping = vm.popping,
            lastPlaced = vm.lastPlaced,
            currentPlayer = state.currentPlayer,
            enabled = !vm.animating && !state.isOver,
            onTap = vm::tap,
            modifier = Modifier.weight(1f).fillMaxWidth(),
        )

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = vm::undo,
                enabled = vm.canUndo && !vm.animating,
                modifier = Modifier.weight(1f),
            ) { Text("Rückgängig") }
            OutlinedButton(
                onClick = vm::backToSetup,
                enabled = !vm.animating,
                modifier = Modifier.weight(1f),
            ) { Text("Neues Spiel") }
        }
    }

    val winner = state.winner
    if (winner != null && !vm.animating) {
        AlertDialog(
            onDismissRequest = {},
            title = { Text("${vm.playerName(winner)} gewinnt!") },
            text = {
                Text("Alle Felder von ${vm.playerName((winner + 1) % PLAYER_COUNT)} sind aufgepoppt.")
            },
            confirmButton = { Button(onClick = vm::rematch) { Text("Revanche") } },
            dismissButton = { TextButton(onClick = vm::backToSetup) { Text("Menü") } },
        )
    }
}

@Composable
private fun PlayerBadge(name: String, color: Color, cells: Int, active: Boolean, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(12.dp)
    Row(
        modifier
            .border(BorderStroke(if (active) 3.dp else 1.dp, color.copy(alpha = if (active) 1f else 0.35f)), shape)
            .background(color.copy(alpha = if (active) 0.12f else 0.04f), shape)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(Modifier.size(14.dp).background(color, CircleShape))
        Spacer(Modifier.width(8.dp))
        Column(Modifier.weight(1f)) {
            Text(
                name,
                fontWeight = if (active) FontWeight.Bold else FontWeight.Normal,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text("$cells Felder", style = MaterialTheme.typography.bodySmall)
        }
    }
}
