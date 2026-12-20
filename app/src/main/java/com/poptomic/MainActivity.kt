package com.poptomic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.poptomic.ui.GameScreen
import com.poptomic.ui.GameViewModel
import com.poptomic.ui.PoptomicTheme
import com.poptomic.ui.Screen
import com.poptomic.ui.SetupScreen

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PoptomicTheme {
                val vm: GameViewModel = viewModel()
                Scaffold(Modifier.fillMaxSize()) { padding ->
                    when (vm.screen) {
                        Screen.Setup -> SetupScreen(
                            config = vm.config,
                            onConfigChange = vm::updateConfig,
                            onStart = vm::startGame,
                            soundOn = vm.soundOn,
                            onToggleSound = vm::toggleSound,
                            onPop = { pan -> vm.popPlayer.pop(pan) },
                            contentPadding = padding,
                        )
                        Screen.Game -> GameScreen(vm, Modifier.padding(padding))
                    }
                }
            }
        }
    }
}
