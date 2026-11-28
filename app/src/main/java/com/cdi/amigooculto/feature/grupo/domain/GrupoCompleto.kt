package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao

/**
 * O grupo inteiro, com o [sorteio] selado: existe só dentro de [GrupoRepository.alterar] e de [GrupoRepository.criar]
 * (ADR-4), nunca numa leitura, numa tela nem num estado de tela (`ArquiteturaTest`). O [toString] é redigido, também
 * quando este tipo aparece aninhado em outro (T6).
 */
data class GrupoCompleto(
    val id: String,
    val nome: String,
    val criadoEm: Long,
    val atualizadoEm: Long,
    val participantes: List<Participante>,
    val restricoes: List<Restricao>,
    val sorteio: SorteioSelado?,
    val troca: Troca? = null,
) {
    /** O modelo de leitura: o mesmo grupo sem pares, seed nem credenciais. */
    fun paraLeitura(): Grupo = Grupo(
        id = id,
        nome = nome,
        participantes = participantes,
        restricoes = restricoes,
        situacao = situacaoDe(
            participantes = participantes,
            sorteado = sorteio != null,
            revelados = sorteio?.revelados.orEmpty(),
            comPin = sorteio?.credenciais?.keys.orEmpty(),
            vezEmAndamento = sorteio?.vezEmAndamento,
        ),
        atualizadoEm = atualizadoEm,
        troca = troca,
    )

    override fun toString(): String = "GrupoCompleto(redigido)"
}
