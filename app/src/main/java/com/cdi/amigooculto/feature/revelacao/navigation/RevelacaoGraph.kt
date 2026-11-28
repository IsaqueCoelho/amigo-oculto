package com.cdi.amigooculto.feature.revelacao.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverRoute
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.rever.SaidaDoRever
import com.cdi.amigooculto.feature.revelacao.presentation.vez.DestinoDaVez
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezRoute
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezViewModel

/**
 * Destinos da feature revelação (ADR-8, ADR-14): `Passagem`, `Vez` (a confirmação e a raspadinha são estados dela),
 * `Rever` (tela 15; aberto pela Passagem ou, por callback do app, pelo Grupo) e `Fim`, cada um só com ids na rota. A
 * navegação entre eles é da feature; o que sai dela vira callback. A `Vez` cuida da própria `TelaSegura`, do primeiro
 * ao último quadro da raspadinha. As transições entre destinos (fade-through "a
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
        val pinsPerderamOValor by entrada.savedStateHandle.getStateFlow(CHAVE_DO_RECADO_DOS_PINS, false)
            .collectAsStateWithLifecycle()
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
            aoRever = { participanteId ->
                navController.navigate(RevelacaoRotas.Rever(rota.grupoId, participanteId))
            },
            pinsPerderamOValor = pinsPerderamOValor,
            aoMostrarOAvisoDosPins = { entrada.savedStateHandle[CHAVE_DO_RECADO_DOS_PINS] = false },
        )
    }
    composable<RevelacaoRotas.Rever> { entrada ->
        val rota = entrada.toRoute<RevelacaoRotas.Rever>()
        val viewModel: ReverViewModel = viewModel(factory = modulo.fabricaDoRever(rota.grupoId, rota.participanteId))
        ReverRoute(
            viewModel = viewModel,
            aoSair = { saida -> sairDoRever(navController, saida) },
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
        FimRoute(
            viewModel = viewModel,
            aoConcluir = onRevelacaoConcluida,
            // O sorteio foi refeito: o Fim é de um sorteio que não vale mais e o Grupo está logo abaixo na pilha.
            aoVoltarAoGrupo = { navController.popBackStack() },
        )
    }
}

/**
 * A chave do recado "Os PINs deixaram de valer com o novo sorteio." que o Rever deixa na entrada da origem (Passagem ou
 * Grupo) ao sair de uma rota velha. É só um sinal (um booleano), nunca dado secreto; o Grupo usa a mesma chave no grafo
 * dele (uma feature não importa a outra, e `AppNavHostTest` prova que as duas são iguais).
 */
const val CHAVE_DO_RECADO_DOS_PINS = "recado_dos_pins"

/**
 * O Rever acabou: volta **uma** entrada, à origem que o abriu (a Passagem ou o Grupo), sem aviso. Numa rota velha
 * (o sorteio foi refeito, ou a pessoa não tem PIN) deixa antes o recado para a origem mostrar o snackbar.
 */
private fun sairDoRever(navController: NavController, saida: SaidaDoRever) {
    if (saida == SaidaDoRever.OrigemComRecado) {
        navController.previousBackStackEntry?.savedStateHandle?.set(CHAVE_DO_RECADO_DOS_PINS, true)
    }
    navController.popBackStack()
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
