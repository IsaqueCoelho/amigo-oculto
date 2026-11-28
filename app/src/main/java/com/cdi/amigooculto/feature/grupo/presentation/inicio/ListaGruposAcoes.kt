package com.cdi.amigooculto.feature.grupo.presentation.inicio

/** O que "Meus grupos" faz para fora dela: o grafo traduz cada um em rota. */
class ListaGruposAcoes(val aoAbrirGrupo: (grupoId: String) -> Unit, val aoCriarGrupo: () -> Unit)
