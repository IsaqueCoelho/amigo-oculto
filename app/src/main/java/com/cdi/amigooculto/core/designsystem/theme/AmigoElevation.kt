package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Elevação (DS §4.5): no claro a altura é `shadowElevation`; no escuro **nunca** há sombra, a altura vem do tom do
 * container. Os níveis são os 0 a 4 do `tokens.json` (`elevation.N`).
 */
@Immutable
class AmigoElevation(private val escuro: Boolean) {
    /** Sombra do nível [nivel] (0 a 4): `elevation.N.dp` no claro, sempre zero no escuro. */
    fun sombra(nivel: Int): Dp = if (escuro) 0.dp else SOMBRAS[nivel]

    /** Container do nível [nivel] no escuro (`elevation.N.dark`). */
    fun containerEscuro(nivel: Int, esquema: ColorScheme): Color = listOf(
        esquema.surface,
        esquema.surfaceContainerLow,
        esquema.surfaceContainer,
        esquema.surfaceContainerHigh,
        esquema.surfaceContainerHighest,
    )[nivel]

    private companion object {
        val SOMBRAS = listOf(0.dp, 1.dp, 3.dp, 6.dp, 8.dp)
    }
}
