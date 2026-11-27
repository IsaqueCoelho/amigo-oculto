package com.cdi.amigooculto.feature.grupo.domain

/**
 * Tira uma pessoa da lista (S3), com as duplas dela. Devolve quem saiu, de que posição, as restrições que saíram e com
 * quem ela formava dupla, para o "Desfazer" ([RestaurarParticipante]) e para o aviso da tela.
 */
class RemoverParticipante(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(grupoId: String, participanteId: String): ResultadoGrupo<ParticipanteRemovido> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.removerParticipante(participanteId, agora) }
    }
}
