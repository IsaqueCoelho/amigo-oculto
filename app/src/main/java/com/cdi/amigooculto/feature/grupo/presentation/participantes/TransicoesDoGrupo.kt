package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/*
 * O movimento da tela Grupo (spec, tela 3, "Movimento"), por tokens de `AmigoTheme.motion`. Com "Remover animações"
 * (`reduceMotion`) sobra só o fade de 120 ms, sem deslocamento, recolhimento nem expansão.
 */

/** Item novo: fade + desce 8 dp (`base decelerate`). */
@Composable
internal fun entradaDoItem(): EnterTransition {
    val motion = AmigoTheme.motion
    val descida = with(LocalDensity.current) { ParticipanteItemDefaults.DescidaDaEntrada.roundToPx() }
    val fade = fadeIn(tween(motion.fade.coerceAtLeast(motion.base), easing = motion.decelerate))
    return if (motion.reduceMotion) {
        fade
    } else {
        fade + slideInVertically(tween(motion.base, easing = motion.decelerate)) { -descida }
    }
}

/** Remover: fade + recolhe (`base`). */
@Composable
internal fun saidaDoItem(): ExitTransition {
    val motion = AmigoTheme.motion
    return if (motion.reduceMotion) {
        fadeOut(tween(motion.fade, easing = LinearEasing))
    } else {
        fadeOut(tween(motion.base, easing = motion.accelerate)) +
            shrinkVertically(tween(motion.base, easing = motion.accelerate))
    }
}

/** Montando para Sorteado: o campo e a nota saem em fade `fast` e a coluna recolhe (`base standard`). */
@Composable
internal fun saidaDoCampo(): ExitTransition {
    val motion = AmigoTheme.motion
    return if (motion.reduceMotion) {
        fadeOut(tween(motion.fade, easing = LinearEasing))
    } else {
        fadeOut(tween(motion.fast, easing = LinearEasing)) +
            shrinkVertically(tween(motion.base, easing = motion.standard))
    }
}

/** O bloco de status entra no topo quando o grupo é sorteado: fade e a coluna abre (`base standard`). */
@Composable
internal fun entradaDoStatus(): EnterTransition {
    val motion = AmigoTheme.motion
    return if (motion.reduceMotion) {
        fadeIn(tween(motion.fade, easing = LinearEasing))
    } else {
        fadeIn(tween(motion.base, easing = motion.standard)) +
            expandVertically(tween(motion.base, easing = motion.standard))
    }
}
