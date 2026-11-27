package com.cdi.amigooculto.core.designsystem.theme

import android.content.Context
import android.provider.Settings
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.spring
import androidx.compose.runtime.Immutable

/**
 * Movimento (DS §4.8). Durações em ms; com [reduceMotion] só restam fades de até 120 ms: `fast`, `base`, `slow`,
 * `reveal`, `flicker` e `hint` colapsam a 0 e `fade` fica (o `tokens.json` lista isso em `motion.reduce`).
 */
@Immutable
class AmigoMotion(val reduceMotion: Boolean = false) {
    val instant: Int = 0

    /** Esmaecer: o único movimento que sobrevive a "Remover animações". */
    val fade: Int = DURACAO_FADE
    val fast: Int = reduzivel(DURACAO_FADE)
    val base: Int = reduzivel(DURACAO_BASE)
    val slow: Int = reduzivel(DURACAO_SLOW)
    val reveal: Int = reduzivel(DURACAO_REVEAL)
    val flicker: Int = reduzivel(DURACAO_FLICKER)
    val hint: Int = reduzivel(DURACAO_HINT)

    val standard = CubicBezierEasing(0.2f, 0f, 0f, 1f)
    val decelerate = CubicBezierEasing(0f, 0f, 0f, 1f)
    val accelerate = CubicBezierEasing(0.3f, 0f, 1f, 1f)
    val emphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1f)
    val emphasizedAccelerate = CubicBezierEasing(0.3f, 0f, 0.8f, 0.15f)

    /** `spring.reveal`: o nome "salta" de 0,92 para 1. */
    fun <T> springReveal(): SpringSpec<T> = spring(dampingRatio = 0.6f, stiffness = 380f)

    /** `spring.press`: o botão vai a 0,98 ao ser pressionado. */
    fun <T> springPress(): SpringSpec<T> = spring(dampingRatio = 1f, stiffness = 1500f)

    private fun reduzivel(ms: Int) = if (reduceMotion) 0 else ms

    private companion object {
        const val DURACAO_FADE = 120
        const val DURACAO_BASE = 220
        const val DURACAO_SLOW = 360
        const val DURACAO_REVEAL = 480
        const val DURACAO_FLICKER = 900
        const val DURACAO_HINT = 1600
    }
}

/** "Remover animações" ligado: `ANIMATOR_DURATION_SCALE == 0` (DS §4.8). */
fun lerReduzirMovimento(contexto: Context): Boolean =
    Settings.Global.getFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
