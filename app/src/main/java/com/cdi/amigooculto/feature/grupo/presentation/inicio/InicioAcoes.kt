package com.cdi.amigooculto.feature.grupo.presentation.inicio

/** O que "Meus grupos" faz para fora dela: o grafo e o `AppNavHost` traduzem cada um em rota. */
class InicioAcoes(
    val aoAbrirGrupo: (grupoId: String) -> Unit,
    val aoAbrirPassagem: (grupoId: String) -> Unit,
    val aoCriarGrupo: () -> Unit,
    val aoResolverAbertura: () -> Unit,
)
