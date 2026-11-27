package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante

/**
 * O "Desfazer" da tela 3: devolve [participante] à lista com o mesmo id e nome, na [posicao] em que estava. É caso
 * de uso do domínio, não estado da tela: a lista de verdade é a do repositório.
 */
class RestaurarParticipante(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(
        grupoId: String,
        participante: Participante,
        posicao: Int,
    ): ResultadoGrupo<Participante> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.restaurarParticipante(participante, posicao, agora) }
    }
}
