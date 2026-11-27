package com.cdi.amigooculto.feature.revelacao.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.cdi.amigooculto.core.ui.TelaSegura
import com.cdi.amigooculto.feature.revelacao.presentation.placeholder.FimPlaceholder
import com.cdi.amigooculto.feature.revelacao.presentation.placeholder.PARTICIPANTE_DO_ESQUELETO
import com.cdi.amigooculto.feature.revelacao.presentation.placeholder.PassagemPlaceholder
import com.cdi.amigooculto.feature.revelacao.presentation.placeholder.VezPlaceholder

/**
 * Destinos da feature revelação. A navegação entre eles é da feature; o que sai dela vira callback.
 * O destino [RevelacaoRotas.Vez], onde o segredo aparece, fica dentro de [TelaSegura].
 *
 * @param onRevelacaoConcluida a rodada terminou e a pessoa pediu para voltar ao começo.
 */
fun NavGraphBuilder.revelacaoGraph(navController: NavController, onRevelacaoConcluida: () -> Unit) {
    composable<RevelacaoRotas.Passagem> { entrada ->
        val rota = entrada.toRoute<RevelacaoRotas.Passagem>()
        PassagemPlaceholder(
            onChamarAVez = {
                navController.navigate(RevelacaoRotas.Vez(rota.grupoId, PARTICIPANTE_DO_ESQUELETO))
            },
        )
    }
    composable<RevelacaoRotas.Vez> { entrada ->
        val rota = entrada.toRoute<RevelacaoRotas.Vez>()
        TelaSegura {
            VezPlaceholder(
                onConcluir = {
                    // Concluir tira a vez da pilha: Voltar nunca reabre a tela do segredo (RN7).
                    navController.navigate(RevelacaoRotas.Fim(rota.grupoId)) {
                        popUpTo<RevelacaoRotas.Vez> { inclusive = true }
                    }
                },
            )
        }
    }
    composable<RevelacaoRotas.Fim> {
        FimPlaceholder(onRecomecar = onRevelacaoConcluida)
    }
}
