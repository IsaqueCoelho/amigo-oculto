package com.cdi.amigooculto.navigation

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.slideInHorizontally
import androidx.navigation.NavDestination
import androidx.navigation.NavDestination.Companion.hasRoute
import com.cdi.amigooculto.core.designsystem.theme.AmigoMotion
import com.cdi.amigooculto.feature.revelacao.navigation.RevelacaoRotas

/** Em que "luz" uma tela vive: as telas Orla (listas e formulários) ou o palco da passagem e da revelação. */
internal enum class CenaDaTela { Orla, Palco }

/** A cena do destino: Passagem, Vez, Rever e Fim são o palco; o resto é Orla. */
internal fun NavDestination?.cena(): CenaDaTela = when {
    this == null -> CenaDaTela.Orla

    hasRoute<RevelacaoRotas.Passagem>() || hasRoute<RevelacaoRotas.Vez>() || hasRoute<RevelacaoRotas.Rever>() ||
        hasRoute<RevelacaoRotas.Fim>() -> CenaDaTela.Palco

    else -> CenaDaTela.Orla
}

/** Como uma troca de tela se move (DS §4.8, "Coreografia"). */
internal enum class TipoDeTransicao {
    /** Orla → Orla: eixo X compartilhado, entra deslizando 8 % com fade em `base emphasizedDecelerate`. */
    EixoX,

    /** Entrar no palco ou sair dele, "a luz muda": a saída leva 120 ms, a entrada 220 com escala 0,96 → 1. */
    FadeThrough,

    /** "Remover animações": só fades de até 120 ms. */
    SoFade,
}

/** Decide e monta as transições do `NavHost` a partir do [movimento] do tema (que já sabe se reduz animações). */
internal class TransicoesDeTela(private val movimento: AmigoMotion) {
    fun tipoDe(origem: CenaDaTela, destino: CenaDaTela): TipoDeTransicao = when {
        movimento.reduceMotion -> TipoDeTransicao.SoFade
        origem == CenaDaTela.Orla && destino == CenaDaTela.Orla -> TipoDeTransicao.EixoX
        else -> TipoDeTransicao.FadeThrough
    }

    /** A tela que entra. [voltando] espelha o deslize do eixo X. */
    fun entrar(origem: CenaDaTela, destino: CenaDaTela, voltando: Boolean): EnterTransition =
        when (tipoDe(origem, destino)) {
            TipoDeTransicao.EixoX -> slideInHorizontally(
                animationSpec = tween(movimento.base, easing = movimento.emphasizedDecelerate),
            ) { largura -> (largura * DESLIZE_DO_EIXO_X).toInt() * if (voltando) -1 else 1 } +
                fadeIn(tween(movimento.base, easing = movimento.emphasizedDecelerate))

            TipoDeTransicao.FadeThrough -> fadeIn(tween(movimento.base, delayMillis = movimento.fade)) +
                scaleIn(tween(movimento.base, delayMillis = movimento.fade), initialScale = ESCALA_DA_LUZ)

            TipoDeTransicao.SoFade -> fadeIn(tween(movimento.fade))
        }

    /** A tela que sai: sempre um fade de `fast` (120 ms). */
    fun sair(origem: CenaDaTela, destino: CenaDaTela): ExitTransition =
        fadeOut(tween(if (tipoDe(origem, destino) == TipoDeTransicao.SoFade) movimento.fade else movimento.fast))

    companion object {
        /** O eixo X desloca 8 % da largura. */
        const val DESLIZE_DO_EIXO_X = 0.08f

        /** A "luz que muda" entra de 0,96 a 1. */
        const val ESCALA_DA_LUZ = 0.96f
    }
}
