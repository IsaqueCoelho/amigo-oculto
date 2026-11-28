package com.cdi.amigooculto.feature.revelacao.presentation.fim

import androidx.compose.runtime.Immutable
import com.cdi.amigooculto.feature.grupo.domain.Troca

/**
 * O estado do Fim (tela 10): o nome do grupo, quantas pessoas revelaram ("N de N") e a [troca] combinada, se houver
 * (data, local e valor sugerido: públicos, não são segredo). Nunca lista quem tirou quem.
 * [naoEncontrado] é o grupo que deixou de existir: a tela volta ao começo. [sorteioRefeito] é o grupo que voltou à
 * montagem (ou já sorteou de novo): esta rota é velha, a tela sai para o Grupo sem mostrar nada. O [toString] é
 * redigido, como o de todo estado da revelação.
 */
@Immutable
data class FimUiState(
    val carregando: Boolean = true,
    val naoEncontrado: Boolean = false,
    val sorteioRefeito: Boolean = false,
    val nomeDoGrupo: String = "",
    val total: Int = 0,
    val troca: Troca? = null,
    /** Alguém criou PIN para rever (quem tem PIN é público, RN14): o Fim lembra que dá para rever no grupo. */
    val comPin: Boolean = false,
) {
    override fun toString(): String = "FimUiState(redigido)"
}
