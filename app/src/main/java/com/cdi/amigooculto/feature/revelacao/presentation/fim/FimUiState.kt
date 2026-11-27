package com.cdi.amigooculto.feature.revelacao.presentation.fim

import androidx.compose.runtime.Immutable

/**
 * O estado do Fim (tela 10): o nome do grupo e quantas pessoas revelaram ("N de N"). Nunca lista quem tirou quem.
 * [naoEncontrado] é o grupo que deixou de existir: a tela volta ao começo. O [toString] é redigido, como o de todo
 * estado da revelação.
 */
@Immutable
data class FimUiState(
    val carregando: Boolean = true,
    val naoEncontrado: Boolean = false,
    val nomeDoGrupo: String = "",
    val total: Int = 0,
) {
    override fun toString(): String = "FimUiState(redigido)"
}
