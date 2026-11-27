package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalDensity
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Entrada do cartão da lista (spec, tela 1, "Movimento"): fade + sobe 8 dp (`base decelerate`) em cascata de 30 ms por
 * cartão, até o 5º (os seguintes entram junto com o 5º). Roda uma vez, quando a lista entra na tela. Com "Remover
 * animações" sobra só o fade de 120 ms, sem deslocamento nem cascata.
 */
@Composable
internal fun EntradaDoCartao(indice: Int, conteudo: @Composable () -> Unit) {
    val motion = AmigoTheme.motion
    val subida = with(LocalDensity.current) { GrupoCardDefaults.DescidaDaEntrada.roundToPx() }
    val posicaoNaCascata = indice.coerceIn(0, GrupoCardDefaults.CARTOES_NA_CASCATA - 1)
    val atraso = if (motion.reduceMotion) 0 else posicaoNaCascata * GrupoCardDefaults.ATRASO_DA_CASCATA_MS
    val entrada: EnterTransition = if (motion.reduceMotion) {
        fadeIn(tween(motion.fade, easing = LinearEasing))
    } else {
        fadeIn(tween(motion.base, delayMillis = atraso, easing = motion.decelerate)) +
            slideInVertically(tween(motion.base, delayMillis = atraso, easing = motion.decelerate)) { subida }
    }
    val visibilidade = remember { MutableTransitionState(false).apply { targetState = true } }
    AnimatedVisibility(visibleState = visibilidade, enter = entrada, exit = ExitTransition.None) { conteudo() }
}
