package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.runtime.Immutable

/** A situação do grupo como a tela a mostra (chip de status do cartão). */
enum class SituacaoDoCartao { Montando, Sorteado, Concluido }

/**
 * O que o cartão de "Meus grupos" mostra de um grupo: nome, contagem, situação e "N de M". Nunca um par (ADR-4): o
 * modelo de leitura `Grupo` já não tem pares, e este resumo só guarda números.
 */
@Immutable
data class GrupoResumo(
    val id: String,
    val nome: String,
    val pessoas: Int,
    val situacao: SituacaoDoCartao,
    val revelaram: Int,
)

/** Para onde a abertura do app leva quando há um grupo em andamento (S9). `Meus grupos` é a própria tela. */
sealed interface AberturaDoApp {
    /** Abre a montagem do grupo [grupoId]: pilha Meus grupos › Grupo. */
    data class Grupo(val grupoId: String) : AberturaDoApp

    /** Abre a passagem do grupo [grupoId]: pilha Meus grupos › Grupo › Passagem. */
    data class Passagem(val grupoId: String) : AberturaDoApp
}

/**
 * O estado de "Meus grupos". [carregando] vale até o documento chegar: nenhum quadro da tela aparece antes disso (o
 * splash cobre). [abrir] e [novoGrupo] são eventos de uma vez: a tela os consome e avisa o ViewModel.
 */
@Immutable
data class InicioUiState(
    val carregando: Boolean = true,
    val grupos: List<GrupoResumo> = emptyList(),
    val abrir: AberturaDoApp? = null,
    val confirmarComecarOutro: Boolean = false,
    val apagando: Boolean = false,
    val falhaAoApagar: Boolean = false,
    val novoGrupo: Boolean = false,
) {
    /** Primeira vez (nenhum grupo; documento corrompido também chega aqui). */
    val primeiraVez: Boolean get() = !carregando && grupos.isEmpty()
}
