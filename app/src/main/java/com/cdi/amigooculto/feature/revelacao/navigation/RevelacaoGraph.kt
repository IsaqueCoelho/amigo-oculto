package com.cdi.amigooculto.feature.revelacao.navigation

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.cdi.amigooculto.feature.revelacao.di.RevelacaoModule
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimRoute
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemRoute
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.vez.DestinoDaVez
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezRoute
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezViewModel

/**
 * Destinos da feature revelação (ADR-8, ADR-14): `Passagem`, `Vez` (a confirmação e a raspadinha são estados dela) e
 * `Fim`, cada um só com ids na rota. A navegação entre eles é da feature; o que sai dela vira callback. A `Vez` cuida
 * da própria `TelaSegura`, do primeiro ao último quadro da raspadinha. As transições entre destinos (fade-through "a
 * luz muda" ao entrar e sair do palco) são as do `NavHost` do app, que conhece a cena de cada rota.
 *
 * "Esconder e passar", Voltar e ON_STOP fazem `popUpTo(Passagem)`: a `Vez` sai da pilha e o Voltar nunca a reabre; se
 * quem revelou era a última pessoa, o destino é o Fim no lugar da Passagem.
 *
 * @param modulo as fábricas de ViewModel da feature (ADR-9).
 * @param onRevelacaoConcluida a rodada terminou e a pessoa pediu para voltar ao começo ("Concluir" ou Voltar no Fim).
 */
fun NavGraphBuilder.revelacaoGraph(
    navController: NavController,
    modulo: RevelacaoModule,
    onRevelacaoConcluida: () -> Unit,
) {
    composable<RevelacaoRotas.Passagem> { entrada ->
        val rota = entrada.toRoute<RevelacaoRotas.Passagem>()
        val viewModel: PassagemViewModel = viewModel(factory = modulo.fabricaDaPassagem(rota.grupoId))
        PassagemRoute(
            viewModel = viewModel,
            aoVoltar = { navController.popBackStack() },
            aoEscolher = { participanteId ->
                navController.navigate(RevelacaoRotas.Vez(rota.grupoId, participanteId))
            },
            aoAbrirFim = {
                navController.navigate(RevelacaoRotas.Fim(rota.grupoId)) {
                    popUpTo<RevelacaoRotas.Passagem> { inclusive = true }
                }
            },
        )
    }
    composable<RevelacaoRotas.Vez> { entrada ->
        val rota = entrada.toRoute<RevelacaoRotas.Vez>()
        val viewModel: VezViewModel = viewModel(factory = modulo.fabricaDaVez(rota.grupoId, rota.participanteId))
        VezRoute(
            viewModel = viewModel,
            aoSair = { destino ->
                when (destino) {
                    DestinoDaVez.Passagem -> voltarParaAPassagem(navController, rota)

                    DestinoDaVez.Fim -> navController.navigate(RevelacaoRotas.Fim(rota.grupoId)) {
                        popUpTo<RevelacaoRotas.Passagem> { inclusive = true }
                    }
                }
            },
        )
    }
    composable<RevelacaoRotas.Fim> { entrada ->
        val rota = entrada.toRoute<RevelacaoRotas.Fim>()
        val viewModel: FimViewModel = viewModel(factory = modulo.fabricaDoFim(rota.grupoId))
        FimRoute(viewModel = viewModel, aoConcluir = onRevelacaoConcluida)
    }
}

/**
 * `popUpTo(Passagem)`: tira a `Vez` (e o que estiver acima) da pilha. Se a Passagem não está na pilha (uma pilha
 * restaurada sem ela), abre uma no lugar da `Vez`.
 */
private fun voltarParaAPassagem(navController: NavController, vez: RevelacaoRotas.Vez) {
    // `getBackStackEntry` falha se a Passagem não está na pilha (`currentBackStack` é restrita à biblioteca).
    val passagemNaPilha = runCatching { navController.getBackStackEntry<RevelacaoRotas.Passagem>() }.isSuccess
    if (passagemNaPilha) {
        navController.popBackStack<RevelacaoRotas.Passagem>(inclusive = false)
    } else {
        navController.navigate(RevelacaoRotas.Passagem(vez.grupoId)) {
            popUpTo<RevelacaoRotas.Vez> { inclusive = true }
        }
    }
}
