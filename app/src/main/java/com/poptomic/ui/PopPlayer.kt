package com.poptomic.ui

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import com.poptomic.R
import kotlin.random.Random

/**
 * Spielt das Popcorn-Platzen ab. Jedes Pop klingt etwas anders (Tonhöhe, Lautstärke),
 * damit lange Ketten nicht monoton werden. Das Stereo-Panorama folgt der Position.
 */
class PopPlayer(context: Context) {

    private val pool: SoundPool = SoundPool.Builder()
        .setMaxStreams(MAX_STREAMS)
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_GAME)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build(),
        )
        .build()

    private val popId: Int = pool.load(context, R.raw.pop, 1)

    var enabled: Boolean = true

    /**
     * @param pan -1 = ganz links, 0 = Mitte, 1 = ganz rechts
     * @param pitch Grund-Tonhöhe; wird zufällig leicht verändert
     */
    fun pop(pan: Float = 0f, pitch: Float = 1f) {
        if (!enabled) return
        val p = pan.coerceIn(-1f, 1f)
        val volume = Random.nextFloat() * 0.3f + 0.7f
        val left = volume * if (p > 0f) 1f - p * 0.7f else 1f
        val right = volume * if (p < 0f) 1f + p * 0.7f else 1f
        val rate = (pitch * (0.85f + Random.nextFloat() * 0.4f)).coerceIn(0.5f, 2f)
        pool.play(popId, left, right, 1, 0, rate)
    }

    fun release() = pool.release()

    companion object {
        const val MAX_STREAMS = 10
    }
}
