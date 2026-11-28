package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.ui.unit.dp

/** Medidas do cartão do grupo (DS §5.3) que o tema não nomeia. */
internal object GrupoCardDefaults {
    /** A faixa da orla no topo do cartão: 4 dp de degradê `primary → secondary → tertiary`, decorativa. */
    val AlturaDaFaixa = 4.dp

    /** Borda de 1 dp `outline-variant`, só no tema claro. */
    val EspessuraDaBorda = 1.dp

    /** Nível 2 do §4.5: sombra só no claro; no escuro o tom `surface-container` já separa. */
    const val NIVEL_DE_ELEVACAO = 2

    const val LINHAS_DO_NOME = 2

    /** A linha da troca ("Sáb., 20 de dez. · Casa da vó") quebra em até 2 linhas com a fonte grande. */
    const val LINHAS_DA_TROCA = 2

    /** O cartão entra subindo 8 dp (`space.2`). */
    val DescidaDaEntrada = 8.dp

    /** Cascata de entrada: 30 ms entre um cartão e o seguinte, até o 5º. */
    const val ATRASO_DA_CASCATA_MS = 30
    const val CARTOES_NA_CASCATA = 5
}
