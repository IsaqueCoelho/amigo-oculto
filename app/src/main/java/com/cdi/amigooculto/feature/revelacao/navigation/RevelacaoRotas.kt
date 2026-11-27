package com.cdi.amigooculto.feature.revelacao.navigation

import kotlinx.serialization.Serializable

/**
 * Rotas da feature revelação (ADR-8, ADR-14). Só ids: nenhum nome sorteado nem par viaja na rota.
 * Não há `ConfirmarIdentidade` nem `Revelacao`: a confirmação, a raspadinha e o nome são estados do destino [Vez].
 */
@Serializable
sealed interface RevelacaoRotas {
    @Serializable
    data class Passagem(val grupoId: String) : RevelacaoRotas

    @Serializable
    data class Vez(val grupoId: String, val participanteId: String) : RevelacaoRotas

    @Serializable
    data class Fim(val grupoId: String) : RevelacaoRotas
}
