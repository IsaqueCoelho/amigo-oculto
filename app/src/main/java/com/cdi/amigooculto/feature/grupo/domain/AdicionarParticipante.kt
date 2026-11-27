package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante

/** Acrescenta uma pessoa ao fim da lista do grupo (S2). Devolve o participante, já com o nome limpo e o id novo. */
class AdicionarParticipante(
    private val repositorio: GrupoRepository,
    private val geradorDeId: GeradorDeId,
    private val relogio: Relogio,
) {
    suspend operator fun invoke(grupoId: String, nome: String): ResultadoGrupo<Participante> {
        val id = geradorDeId.novo()
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.adicionarParticipante(id, nome, agora) }
    }
}
