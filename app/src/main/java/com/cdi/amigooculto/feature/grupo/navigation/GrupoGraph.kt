package com.cdi.amigooculto.feature.grupo.navigation

import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.cdi.amigooculto.feature.grupo.di.GrupoModule
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioAcoes
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioRoute
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioViewModel
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoRoute
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoViewModel
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesRoute
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesViewModel
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesRoute
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesViewModel

/**
 * Destinos da feature grupo. A navegação entre eles é da feature; o que sai dela vira callback, e o `AppNavHost`
 * traduz o callback em rota da outra feature (a feature não conhece as rotas das outras).
 *
 * - `Inicio` é "Meus grupos" e também a abertura (S9): decide a etapa do grupo mais recente uma vez por abertura e
 *   leva a ela, com a pilha Meus grupos › Grupo (› Passagem, pelo [onAbrirPassagem]).
 * - `NovoGrupo` grava e abre o Grupo no lugar dele na pilha (Voltar do Grupo vai a Meus grupos).
 * - `Restricoes` é "Quem não se tira", aberta pela linha do Grupo (ou pelo "Ajustar restrições" do diálogo de falha);
 *   Voltar leva ao Grupo, e o modo só leitura depois do sorteio vem da situação do grupo, não da rota.
 * - `Troca(grupoId)` é o "Editar grupo" (nome e troca): guardar volta ao Grupo que o abriu, que já está na pilha.
 *
 * @param modulo as fábricas de ViewModel da feature (ADR-9).
 * @param onAbrirPassagem a passagem do celular do grupo [grupoId] (depois do sorteio, ou "Começar/Continuar a
 *   passagem"); o `AppNavHost` a liga à rota da revelação sem tirar o Grupo da pilha.
 * @param onAberturaResolvida a etapa da abertura já foi decidida: o splash pode sair.
 */
fun NavGraphBuilder.grupoGraph(
    navController: NavController,
    modulo: GrupoModule,
    onAbrirPassagem: (grupoId: String) -> Unit,
    onAberturaResolvida: () -> Unit = {},
) {
    composable<GrupoRotas.Inicio> {
        val viewModel: InicioViewModel = viewModel(factory = modulo.fabricaDoInicio())
        InicioRoute(
            viewModel = viewModel,
            acoes = InicioAcoes(
                aoAbrirGrupo = { grupoId -> navController.navigate(GrupoRotas.Participantes(grupoId)) },
                aoAbrirPassagem = onAbrirPassagem,
                aoCriarGrupo = { navController.navigate(GrupoRotas.NovoGrupo) },
                aoResolverAbertura = onAberturaResolvida,
            ),
        )
    }
    composable<GrupoRotas.NovoGrupo> {
        val viewModel: NovoGrupoViewModel = viewModel(factory = modulo.fabricaDoNovoGrupo())
        NovoGrupoRoute(
            viewModel = viewModel,
            aoFechar = { navController.popBackStack() },
            aoSalvar = { grupoId ->
                navController.navigate(GrupoRotas.Participantes(grupoId)) {
                    popUpTo<GrupoRotas.NovoGrupo> { inclusive = true }
                }
            },
        )
    }
    composable<GrupoRotas.Troca> { entrada ->
        val rota = entrada.toRoute<GrupoRotas.Troca>()
        val viewModel: NovoGrupoViewModel = viewModel(factory = modulo.fabricaDoEditarGrupo(rota.grupoId))
        NovoGrupoRoute(
            viewModel = viewModel,
            aoFechar = { navController.popBackStack() },
            aoSalvar = { navController.popBackStack() },
        )
    }
    composable<GrupoRotas.Participantes> { entrada ->
        val rota = entrada.toRoute<GrupoRotas.Participantes>()
        val viewModel: ParticipantesViewModel = viewModel(factory = modulo.fabricaDosParticipantes(rota.grupoId))
        ParticipantesRoute(
            viewModel = viewModel,
            aoVoltar = { navController.popBackStack() },
            aoAbrirPassagem = { onAbrirPassagem(rota.grupoId) },
            aoAbrirRestricoes = { navController.navigate(GrupoRotas.Restricoes(rota.grupoId)) },
            aoEditarGrupo = { navController.navigate(GrupoRotas.Troca(rota.grupoId)) },
        )
    }
    composable<GrupoRotas.Restricoes> { entrada ->
        val rota = entrada.toRoute<GrupoRotas.Restricoes>()
        val viewModel: RestricoesViewModel = viewModel(factory = modulo.fabricaDasRestricoes(rota.grupoId))
        RestricoesRoute(viewModel = viewModel, aoVoltar = { navController.popBackStack() })
    }
}
