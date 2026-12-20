package com.poptomic.ui

import app.cash.paparazzi.DeviceConfig
import app.cash.paparazzi.Paparazzi
import org.junit.Rule
import org.junit.Test

/** Vorschaubilder des Menüs (./gradlew recordPaparazziDebug → app/src/test/snapshots/images). */
class MenuScreenshotTest {

    @get:Rule
    val paparazzi = Paparazzi(
        deviceConfig = DeviceConfig.PIXEL_5,
        theme = "android:Theme.Material.Light.NoActionBar",
    )

    @Test
    fun menuEmpty() = paparazzi.snapshot {
        PoptomicTheme {
            SetupScreen(GameConfig(), {}, {}, soundOn = true, onToggleSound = {}, onPop = {})
        }
    }

    @Test
    fun menuWithPopcorn() = paparazzi.snapshot {
        PoptomicTheme {
            SetupScreen(GameConfig(), {}, {}, soundOn = true, onToggleSound = {}, onPop = {}, prefillKernels = 220)
        }
    }
}
