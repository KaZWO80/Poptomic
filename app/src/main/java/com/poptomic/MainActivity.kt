package com.poptomic

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Scaffold
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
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
        hideNavigationBar()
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
                        Screen.Game -> GameScreen(vm, contentPadding = padding)
                    }
                }
            }
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideNavigationBar()
    }

    /**
     * Blendet die Navigationstasten aus, damit das Popcorn bis ganz unten fallen kann.
     * Wischt man vom unteren Rand hoch, erscheinen sie kurz und verschwinden dann wieder.
     */
    private fun hideNavigationBar() {
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }
}
