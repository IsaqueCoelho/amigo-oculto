package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/**
 * A abertura (S9), sem UI de verdade: enquanto a etapa não chega (e no quadro em que ela leva à lista ou ao grupo) a
 * tela é só o fundo `surface`, o mesmo do splash, então nenhum quadro de "Meus grupos" pisca antes de o app ir ao grupo
 * em andamento. Ao decidir, põe Meus grupos como raiz e empilha por cima o Grupo (e a Passagem), depois avisa que a
 * abertura foi resolvida (o splash sai).
 */
@Composable
fun InicioRoute(viewModel: InicioViewModel, acoes: InicioAcoes, modifier: Modifier = Modifier) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.abrir) {
        val abertura = estado.abrir ?: return@LaunchedEffect
        acoes.aoIrParaMeusGrupos()
        when (abertura) {
            is AberturaDoApp.Grupo -> acoes.aoAbrirGrupo(abertura.grupoId)

            is AberturaDoApp.Passagem -> {
                acoes.aoAbrirGrupo(abertura.grupoId)
                acoes.aoAbrirPassagem(abertura.grupoId)
            }

            AberturaDoApp.MeusGrupos -> Unit
        }
        acoes.aoResolverAbertura()
    }
    Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
}
