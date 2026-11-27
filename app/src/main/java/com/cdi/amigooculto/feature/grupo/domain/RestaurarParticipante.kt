package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao

/**
 * O "Desfazer" da tela 3: devolve [participante] à lista com o mesmo id e nome, na [posicao] em que estava, e com as
 * [restricoes] (as duplas) que saíram com ele. É caso de uso do domínio, não estado da tela: a lista de verdade é a do
 * repositório.
 */
class RestaurarParticipante(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(
        grupoId: String,
        participante: Participante,
        posicao: Int,
        restricoes: List<Restricao> = emptyList(),
    ): ResultadoGrupo<Participante> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.restaurarParticipante(participante, posicao, restricoes, agora) }
    }
}
