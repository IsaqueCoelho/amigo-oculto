package com.cdi.amigooculto.feature.grupo.presentation

import androidx.compose.runtime.Immutable
import com.cdi.amigooculto.feature.grupo.domain.Dupla

/**
 * Uma dupla que não se tira, como as telas a mostram: os dois nomes já em ordem A→Z e os ids para desmarcar. Só quem
 * está proibido de se tirar: nunca um par do sorteio (T19).
 */
@Immutable
data class DuplaUi(val primeiraId: String, val primeira: String, val segundaId: String, val segunda: String) {
    /** Identifica a dupla na lista (as duas pessoas, na ordem em que aparecem). */
    val chave: String get() = "$primeiraId/$segundaId"

    /** Os ids das duas pessoas. */
    val ids: Set<String> get() = setOf(primeiraId, segundaId)

    /** Esta dupla é a de [a] e [b], em qualquer ordem. */
    fun forma(a: String, b: String): Boolean =
        (primeiraId == a && segundaId == b) || (primeiraId == b && segundaId == a)
}

internal fun Dupla.paraUi() = DuplaUi(primeira.id, primeira.nome, segunda.id, segunda.nome)
