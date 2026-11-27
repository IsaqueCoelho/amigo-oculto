package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import java.text.Normalizer

/**
 * Duas pessoas que não se tiram (RN2): quem marca uma dupla grava as duas [Restricao] (A→B e B→A). [primeira] e
 * [segunda] saem em ordem alfabética (A→Z, sem diferenciar caixa nem acento), seja qual for a ordem em que foram
 * marcadas. Só tem nomes e ids de quem é proibido de se tirar: nunca um par sorteado (T19).
 */
data class Dupla(val primeira: Participante, val segunda: Participante) {
    /** Os ids das duas pessoas, como o [Dupla.contem] e a tela os comparam. */
    val ids: Set<String> get() = setOf(primeira.id, segunda.id)

    /** [id] é uma das duas pessoas. */
    fun contem(id: String): Boolean = id == primeira.id || id == segunda.id

    /** A outra pessoa da dupla, vista de [id]; nulo se [id] não é de nenhuma das duas. */
    fun parceiroDe(id: String): Participante? = when (id) {
        primeira.id -> segunda
        segunda.id -> primeira
        else -> null
    }
}

/**
 * As duplas que [restricoes] formam, a mais recente primeiro. Só conta quem está nos dois sentidos (A→B e B→A): uma
 * restrição solta não é dupla. A recência é a posição da última das duas restrições na lista (quem marca acrescenta as
 * duas no fim). Restrições que citam alguém que não está em [participantes], a própria pessoa ou ids repetidos são
 * ignorados, como o `Sorteador` faz (ADR-6).
 */
fun duplasDe(restricoes: List<Restricao>, participantes: List<Participante>): List<Dupla> {
    val porId = participantes.associateBy { it.id }
    val posicaoDe = HashMap<Pair<String, String>, Int>()
    restricoes.forEachIndexed { indice, restricao ->
        posicaoDe[restricao.quem to restricao.naoPodeTirar] = indice
    }
    return posicaoDe.keys
        .filter { (a, b) -> a < b && (b to a) in posicaoDe && a in porId && b in porId }
        .sortedByDescending { (a, b) -> maxOf(posicaoDe.getValue(a to b), posicaoDe.getValue(b to a)) }
        .map { (a, b) -> duplaDe(porId.getValue(a), porId.getValue(b)) }
}

/** A dupla de [a] e [b], com os dois em ordem alfabética. */
internal fun duplaDe(a: Participante, b: Participante): Dupla {
    val (primeira, segunda) = listOf(a, b).sortedWith(PorNome)
    return Dupla(primeira, segunda)
}

/** [participantes] em ordem alfabética (A→Z, sem diferenciar caixa nem acento; empate pelo id). */
fun emOrdemAlfabetica(participantes: List<Participante>): List<Participante> = participantes.sortedWith(PorNome)

/** A→Z sem diferenciar caixa nem acento: "Álvaro" fica ao lado de "Alvaro", não depois de "Zé". */
private val PorNome: Comparator<Participante> =
    compareBy<Participante> { chaveDeOrdem(it.nome) }.thenBy { it.id }

private fun chaveDeOrdem(nome: String): String = Normalizer.normalize(nome, Normalizer.Form.NFD)
    .filter { it.category != CharCategory.NON_SPACING_MARK }
    .lowercase()
