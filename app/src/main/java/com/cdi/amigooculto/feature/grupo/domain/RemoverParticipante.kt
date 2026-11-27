package com.cdi.amigooculto.feature.grupo.domain

/** Tira uma pessoa da lista (S3). Devolve quem saiu e de que posição, para o "Desfazer" ([RestaurarParticipante]). */
class RemoverParticipante(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(grupoId: String, participanteId: String): ResultadoGrupo<ParticipanteRemovido> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.removerParticipante(participanteId, agora) }
    }
}
