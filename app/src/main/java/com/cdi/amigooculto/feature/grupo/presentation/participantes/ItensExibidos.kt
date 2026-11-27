package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue

/** Um item da lista na tela. [saindo]: já saiu do estado e ainda faz a animação de saída (fade + recolhe). */
@Immutable
internal data class ItemExibido(val pessoa: ParticipanteUi, val saindo: Boolean = false)

/**
 * Mantém na tela, até a animação de saída acabar, quem acabou de sair da lista. A saída segue o estado, não o toque:
 * o item só sai se o grupo realmente o removeu (se a remoção falhou ao salvar, ele continua lá), e "Desfazer" o traz
 * de volta no mesmo lugar. Numa coluna comum não há `animateItem`, então a lista que a tela desenha é a do estado mais
 * os que estão saindo, cada um na posição em que estava.
 */
internal class ItensExibidos {
    /** Sobe quando uma saída termina, para a tela recompor e tirar o item. */
    private var versao by mutableIntStateOf(0)
    private val concluidas = mutableSetOf<String>()
    private var ultimos: List<ItemExibido> = emptyList()

    /** O que desenhar para [participantes]: eles mais quem está saindo, cada um na posição em que estava. */
    fun calcular(participantes: List<ParticipanteUi>): List<ItemExibido> {
        check(versao >= 0) // a leitura inscreve a composição em `versao`: recompõe quando uma saída termina
        val ids = participantes.mapTo(HashSet()) { it.id }
        concluidas.retainAll { it !in ids }
        val resultado = participantes.mapTo(ArrayList()) { ItemExibido(it) }
        ultimos.forEachIndexed { indice, item ->
            val id = item.pessoa.id
            if (id !in ids && id !in concluidas) {
                resultado.add(indice.coerceAtMost(resultado.size), item.copy(saindo = true))
            }
        }
        ultimos = resultado
        return resultado
    }

    /** A animação de saída de [id] terminou: ele deixa de ser desenhado. */
    fun saiu(id: String) {
        concluidas += id
        versao++
    }
}
