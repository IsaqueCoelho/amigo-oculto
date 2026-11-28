package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.runtime.Immutable

/**
 * Para onde a abertura do app leva (S9): a etapa do grupo mais recente. Quem a decide é o `Inicio`, que não tem UI e
 * sai da pilha logo depois; "Meus grupos" é a raiz que sobra embaixo de tudo.
 */
sealed interface AberturaDoApp {
    /** Nenhum grupo ou o mais recente já terminou: fica em Meus grupos. */
    data object MeusGrupos : AberturaDoApp

    /** Abre a montagem do grupo [grupoId]: pilha Meus grupos › Grupo. */
    data class Grupo(val grupoId: String) : AberturaDoApp

    /** Abre a passagem do grupo [grupoId]: pilha Meus grupos › Grupo › Passagem. */
    data class Passagem(val grupoId: String) : AberturaDoApp
}

/**
 * O estado da abertura. [abrir] é nulo até o documento chegar e a etapa ser decidida: nenhum quadro aparece antes disso
 * (o splash cobre). Depois é um evento de uma vez, que a tela consome e avisa o ViewModel.
 */
@Immutable
data class InicioUiState(val abrir: AberturaDoApp? = null) {
    /** Ainda não se sabe para onde ir. */
    val carregando: Boolean get() = abrir == null
}
