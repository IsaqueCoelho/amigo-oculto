package com.cdi.amigooculto.feature.grupo.presentation.inicio

/**
 * O que a abertura faz para fora dela: o grafo traduz cada um em rota. [aoIrParaMeusGrupos] põe a lista no lugar do
 * `Inicio` (a raiz da pilha); [aoAbrirGrupo] e [aoAbrirPassagem] empilham a etapa em andamento por cima dela.
 */
class InicioAcoes(
    val aoIrParaMeusGrupos: () -> Unit,
    val aoAbrirGrupo: (grupoId: String) -> Unit,
    val aoAbrirPassagem: (grupoId: String) -> Unit,
    val aoResolverAbertura: () -> Unit,
)
