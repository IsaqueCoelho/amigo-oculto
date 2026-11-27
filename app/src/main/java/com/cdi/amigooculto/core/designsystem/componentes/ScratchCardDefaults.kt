package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Medidas da raspadinha (DS §5.3, tela 9). */
object ScratchCardDefaults {
    /** Diâmetro do pincel que apaga a película. */
    val Brush: Dp = 44.dp

    /** Raio do entalhe semicircular de cada lateral do bilhete. */
    val Notch: Dp = 10.dp

    /** Atraso (ms) do indicador "Só um instante…", como o "carregando" do botão. */
    const val WAIT_DELAY_MS: Long = 150L

    /** Atraso (ms) da dica de raspar depois do repouso. */
    const val HINT_DELAY_MS: Long = 1_500L

    /** Ciclos da dica, no máximo. */
    const val HINT_CYCLES: Int = 3
}
