package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Aplicar
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Recusar

/*
 * As regras da lista de participantes, como funções puras sobre o [GrupoCompleto] (ADR-4): recebem o relógio e o id
 * já resolvidos, não leem nada de fora e devolvem a [Alteracao] que [GrupoRepository.alterar] aplica ou recusa.
 * Depois do sorteio a lista não muda (T13).
 */

private fun GrupoCompleto.temNome(nome: NomeNormalizado, ignorandoId: String? = null) = participantes.any {
    it.id != ignorandoId && NomeNormalizado.chaveDe(it.nome) == nome.chave
}

/** Acrescenta [nome] ao fim da lista com o [id] dado. A ordem de exibição ("mais recente em cima") é da tela. */
internal fun GrupoCompleto.adicionarParticipante(id: String, nome: String, agora: Long): Alteracao<Participante> {
    val normalizado = NomeNormalizado.de(nome)
    return when {
        sorteio != null -> Recusar(ErroGrupo.GrupoJaSorteado)

        normalizado == null -> Recusar(ErroGrupo.NomeVazio)

        temNome(normalizado) -> Recusar(ErroGrupo.NomeRepetido)

        participantes.size >= LIMITE_DE_PARTICIPANTES -> Recusar(ErroGrupo.GrupoCheio)

        else -> {
            val novo = Participante(id, normalizado.texto)
            Aplicar(copy(participantes = participantes + novo, atualizadoEm = agora), novo)
        }
    }
}

/** Troca o nome de [participanteId], que mantém o id e a posição. O nome atual dele não conta como repetido. */
internal fun GrupoCompleto.editarParticipante(
    participanteId: String,
    nome: String,
    agora: Long,
): Alteracao<Participante> {
    val normalizado = NomeNormalizado.de(nome)
    return when {
        sorteio != null -> Recusar(ErroGrupo.GrupoJaSorteado)

        participantes.none { it.id == participanteId } -> Recusar(ErroGrupo.NaoEncontrado)

        normalizado == null -> Recusar(ErroGrupo.NomeVazio)

        temNome(normalizado, ignorandoId = participanteId) -> Recusar(ErroGrupo.NomeRepetido)

        else -> {
            val editado = Participante(participanteId, normalizado.texto)
            val lista = participantes.map { if (it.id == participanteId) editado else it }
            Aplicar(copy(participantes = lista, atualizadoEm = agora), editado)
        }
    }
}

/**
 * Tira [participanteId] da lista, com as restrições dele (as duplas), e devolve quem era, onde estava e com quem
 * formava dupla. O "Desfazer" ([restaurarParticipante]) devolve a pessoa e as restrições que saíram com ela.
 */
internal fun GrupoCompleto.removerParticipante(participanteId: String, agora: Long): Alteracao<ParticipanteRemovido> {
    val posicao = participantes.indexOfFirst { it.id == participanteId }
    return when {
        sorteio != null -> Recusar(ErroGrupo.GrupoJaSorteado)

        posicao < 0 -> Recusar(ErroGrupo.NaoEncontrado)

        else -> {
            val parceiros = duplasDe(restricoes, participantes).mapNotNull { it.parceiroDe(participanteId) }
            val removido = ParticipanteRemovido(
                participante = participantes[posicao],
                posicao = posicao,
                restricoes = restricoes.queCitam(participanteId),
                duplasCom = emOrdemAlfabetica(parceiros),
            )
            Aplicar(
                copy(
                    participantes = participantes.filterIndexed { indice, _ -> indice != posicao },
                    restricoes = restricoes - removido.restricoes.toSet(),
                    atualizadoEm = agora,
                ),
                removido,
            )
        }
    }
}

/**
 * O "Desfazer" de [removerParticipante]: [participante] volta com o mesmo id e nome, em [posicao] (ou no fim), e com
 * as [restricoes] dele que ainda fazem sentido: só as que citam a pessoa, com a outra ponta ainda no grupo e que não
 * existem de novo (quem ficou no grupo nesse meio-tempo pode ter marcado a dupla de novo).
 */
internal fun GrupoCompleto.restaurarParticipante(
    participante: Participante,
    posicao: Int,
    restricoesDele: List<Restricao>,
    agora: Long,
): Alteracao<Participante> {
    val normalizado = NomeNormalizado.de(participante.nome)
    return when {
        sorteio != null -> Recusar(ErroGrupo.GrupoJaSorteado)

        normalizado == null -> Recusar(ErroGrupo.NomeVazio)

        participantes.any { it.id == participante.id } || temNome(normalizado) -> Recusar(ErroGrupo.NomeRepetido)

        participantes.size >= LIMITE_DE_PARTICIPANTES -> Recusar(ErroGrupo.GrupoCheio)

        else -> {
            val volta = Participante(participante.id, normalizado.texto)
            val lista = participantes.toMutableList().apply { add(posicao.coerceIn(0, size), volta) }
            val noGrupo = lista.mapTo(HashSet()) { it.id }
            val devolvidas = restricoesDele.queCitam(volta.id).distinct().filter {
                it.quem != it.naoPodeTirar && it !in restricoes && it.quem in noGrupo && it.naoPodeTirar in noGrupo
            }
            Aplicar(copy(participantes = lista, restricoes = restricoes + devolvidas, atualizadoEm = agora), volta)
        }
    }
}
