package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao

/**
 * Modelo de leitura de um grupo (ADR-4): é só o que as telas podem ver. Não tem pares, seed nem credencial de PIN,
 * nem por tipo nem por campo: nenhuma leitura consegue listar quem tirou quem. [atualizadoEm] é relógio de parede
 * (milissegundos desde 1970), usado só para ordenar e para escolher a etapa de abertura. A [troca] (data, local e
 * valor sugerido) é pública e opcional.
 */
data class Grupo(
    val id: String,
    val nome: String,
    val participantes: List<Participante>,
    val restricoes: List<Restricao>,
    val situacao: Situacao,
    val atualizadoEm: Long,
    val troca: Troca? = null,
)

/**
 * Em que ponto do amigo oculto o grupo está. Só carrega ids: quem já revelou e quem tem PIN são informação pública
 * (RN14); o que cada um tirou nunca (ADR-4, ADR-13).
 */
sealed interface Situacao {
    /** Lista ainda editável, sem sorteio. */
    data object Montando : Situacao

    /**
     * Sorteio feito e ao menos uma pessoa ainda não revelou. [comPin] são os ids de quem criou PIN para rever;
     * [vezEmAndamento] é o sinal de revelação interrompida (sem segredo), se a última vez não terminou direito.
     */
    data class Sorteado(
        val revelados: Set<String>,
        val comPin: Set<String>,
        val vezEmAndamento: VezEmAndamento? = null,
    ) : Situacao

    /** Todos revelaram. */
    data class Concluido(val comPin: Set<String>) : Situacao
}

/**
 * A regra de "em que situação o grupo está", num só lugar: serve tanto ao [GrupoCompleto.paraLeitura] quanto ao
 * mapeador de dados, que monta o [Grupo] sem nunca instanciar os pares.
 */
fun situacaoDe(
    participantes: List<Participante>,
    sorteado: Boolean,
    revelados: Set<String>,
    comPin: Set<String>,
    vezEmAndamento: VezEmAndamento? = null,
): Situacao = when {
    !sorteado -> Situacao.Montando
    participantes.isNotEmpty() && participantes.all { it.id in revelados } -> Situacao.Concluido(comPin)
    else -> Situacao.Sorteado(revelados, comPin, vezEmAndamento)
}
