package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante

/** Troca o nome de um participante, que mantém o id e a posição (S3). */
class EditarParticipante(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(grupoId: String, participanteId: String, nome: String): ResultadoGrupo<Participante> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.editarParticipante(participanteId, nome, agora) }
    }
}
