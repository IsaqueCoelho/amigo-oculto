package com.cdi.amigooculto.feature.grupo.navigation

import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.cdi.amigooculto.feature.grupo.di.GrupoModule
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioAcoes
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioRoute
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioViewModel
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposAcoes
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposRoute
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposViewModel
import com.cdi.amigooculto.feature.grupo.presentation.inicio.avisarGrupoApagado
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoRoute
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoViewModel
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesRoute
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesViewModel
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesRoute
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesViewModel

/**
 * A chave do recado que o Rever (feature revelação) deixa na entrada do Grupo ao sair de uma rota velha ("Os PINs
 * deixaram de valer com o novo sorteio."): só um booleano, nunca dado secreto. É a mesma chave do grafo da revelação
 * (uma feature não importa a outra); `AppNavHostTest` prova que as duas são iguais.
 */
const val CHAVE_DO_RECADO_DOS_PINS = "recado_dos_pins"

/**
 * Destinos da feature grupo. A navegação entre eles é da feature; o que sai dela vira callback, e o `AppNavHost`
 * traduz o callback em rota da outra feature (a feature não conhece as rotas das outras).
 *
 * - `Inicio` é só a abertura (S9), sem UI: decide a etapa do grupo mais recente uma vez por abertura, sai da pilha e
 *   leva a ela, com a pilha Meus grupos › Grupo (› Passagem, pelo [onAbrirPassagem]).
 * - `ListaGrupos` é "Meus grupos", a raiz da pilha: um cartão abre o Grupo; "Novo grupo" só cria, sem apagar nada.
 * - `NovoGrupo` grava e abre o Grupo no lugar dele na pilha (Voltar do Grupo vai a Meus grupos).
 * - `Participantes` apaga o grupo pelo ⋮: Meus grupos fica sozinha na pilha e mostra "Família 2026 foi apagado.".
 * - `Restricoes` é "Quem não se tira", aberta pela linha do Grupo (ou pelo "Ajustar restrições" do diálogo de falha);
 *   Voltar leva ao Grupo, e o modo só leitura depois do sorteio vem da situação do grupo, não da rota.
 * - `Troca(grupoId)` é o "Editar grupo" (nome e troca): guardar volta ao Grupo que o abriu, que já está na pilha.
 *
 * @param modulo as fábricas de ViewModel da feature (ADR-9).
 * @param onAbrirPassagem a passagem do celular do grupo [grupoId] (depois do sorteio, ou "Começar/Continuar a
 *   passagem"); o `AppNavHost` a liga à rota da revelação sem tirar o Grupo da pilha.
 * @param onRever o Rever de quem revelou e criou PIN (grupo e pessoa, só ids): o `AppNavHost` o liga ao destino da
 *   revelação, que volta a este Grupo ao sair (ADR-8, *Implementation notes* 13).
 * @param onAberturaResolvida a etapa da abertura já foi decidida: o splash pode sair.
 */
fun NavGraphBuilder.grupoGraph(
    navController: NavController,
    modulo: GrupoModule,
    onAbrirPassagem: (grupoId: String) -> Unit,
    onRever: (grupoId: String, participanteId: String) -> Unit,
    onAberturaResolvida: () -> Unit = {},
) {
    destinoInicio(navController, modulo, onAbrirPassagem, onAberturaResolvida)
    destinoListaGrupos(navController, modulo)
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
        val pinsPerderamOValor by entrada.savedStateHandle.getStateFlow(CHAVE_DO_RECADO_DOS_PINS, false)
            .collectAsStateWithLifecycle()
        ParticipantesRoute(
            viewModel = viewModel,
            aoVoltar = { navController.popBackStack() },
            aoAbrirPassagem = { onAbrirPassagem(rota.grupoId) },
            aoAbrirRestricoes = { navController.navigate(GrupoRotas.Restricoes(rota.grupoId)) },
            aoEditarGrupo = { navController.navigate(GrupoRotas.Troca(rota.grupoId)) },
            aoApagado = { nomeDoGrupo ->
                // O grupo já saiu do documento: Meus grupos fica sozinha na pilha e mostra o aviso (sem "Desfazer").
                navController.getBackStackEntry<GrupoRotas.ListaGrupos>().savedStateHandle
                    .avisarGrupoApagado(nomeDoGrupo)
                navController.popBackStack<GrupoRotas.ListaGrupos>(inclusive = false)
            },
            aoRever = { participanteId -> onRever(rota.grupoId, participanteId) },
            pinsPerderamOValor = pinsPerderamOValor,
            aoMostrarOAvisoDosPins = { entrada.savedStateHandle[CHAVE_DO_RECADO_DOS_PINS] = false },
        )
    }
    composable<GrupoRotas.Restricoes> { entrada ->
        val rota = entrada.toRoute<GrupoRotas.Restricoes>()
        val viewModel: RestricoesViewModel = viewModel(factory = modulo.fabricaDasRestricoes(rota.grupoId))
        RestricoesRoute(viewModel = viewModel, aoVoltar = { navController.popBackStack() })
    }
}

/** `Inicio`: a abertura (S9). Leva a Meus grupos (a raiz) e, se há um grupo em andamento, empilha a etapa dele. */
private fun NavGraphBuilder.destinoInicio(
    navController: NavController,
    modulo: GrupoModule,
    onAbrirPassagem: (grupoId: String) -> Unit,
    onAberturaResolvida: () -> Unit,
) {
    composable<GrupoRotas.Inicio> {
        val viewModel: InicioViewModel = viewModel(factory = modulo.fabricaDoInicio())
        InicioRoute(
            viewModel = viewModel,
            acoes = InicioAcoes(
                aoIrParaMeusGrupos = {
                    navController.navigate(GrupoRotas.ListaGrupos) { popUpTo<GrupoRotas.Inicio> { inclusive = true } }
                },
                aoAbrirGrupo = { grupoId -> navController.navigate(GrupoRotas.Participantes(grupoId)) },
                aoAbrirPassagem = onAbrirPassagem,
                aoResolverAbertura = onAberturaResolvida,
            ),
        )
    }
}

/** `ListaGrupos`: Meus grupos, a raiz da pilha. */
private fun NavGraphBuilder.destinoListaGrupos(navController: NavController, modulo: GrupoModule) {
    composable<GrupoRotas.ListaGrupos> { entrada ->
        val viewModel: ListaGruposViewModel = viewModel(
            factory = modulo.fabricaDaListaDeGrupos(entrada.savedStateHandle),
        )
        ListaGruposRoute(
            viewModel = viewModel,
            acoes = ListaGruposAcoes(
                aoAbrirGrupo = { grupoId -> navController.navigate(GrupoRotas.Participantes(grupoId)) },
                aoCriarGrupo = { navController.navigate(GrupoRotas.NovoGrupo) },
            ),
        )
    }
}
