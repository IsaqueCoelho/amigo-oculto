package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.runtime.Immutable

/** Camadas de estado (DS §4.7): opacidade da cor do conteúdo sobre o container. Foco visível é sempre o anel. */
@Immutable
class AmigoState {
    val hover: Float = 0.08f
    val focus: Float = 0.1f
    val pressed: Float = 0.1f
    val dragged: Float = 0.16f
    val disabledContent: Float = 0.38f
    val disabledContainer: Float = 0.12f
}
