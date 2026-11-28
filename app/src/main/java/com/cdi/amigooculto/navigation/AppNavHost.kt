package com.cdi.amigooculto.navigation

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.feature.grupo.navigation.GrupoRotas
import com.cdi.amigooculto.feature.grupo.navigation.grupoGraph
import com.cdi.amigooculto.feature.revelacao.navigation.RevelacaoRotas
import com.cdi.amigooculto.feature.revelacao.navigation.revelacaoGraph

/**
 * Host de navegação (ADR-8): compõe os grafos das features e traduz os callbacks de uma em rotas da outra. É o
 * único lugar que conhece as rotas de todas; as features não importam as rotas umas das outras.
 *
 * - A passagem do celular abre **sem** tirar o Grupo da pilha: Meus grupos › Grupo › Passagem, e o Voltar da
 *   Passagem volta ao Grupo (spec, tabela "Voltar do sistema em cada ponto").
 * - Orla → Orla desliza no eixo X; entrar no palco ou sair dele é "a luz muda" (fade-through); com "Remover
 *   animações" só restam fades de 120 ms (DS §4.8).
 * - `Inicio` não tem UI: decide a etapa da abertura, põe "Meus grupos" como raiz da pilha e sai dela; essa saída não
 *   anima. [aoResolverAbertura] avisa que a etapa já foi decidida (a `MainActivity` solta o splash).
 */
@Composable
fun AppNavHost(
    container: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
    aoResolverAbertura: () -> Unit = {},
) {
    // T18: antes de o Navigation ler a Intent da atividade (o que ele faz ao receber o grafo).
    val intent = LocalActivity.current?.intent
    remember(intent) { intent?.descartarDeepLinkDoNavigation() }
    val movimento = AmigoTheme.motion
    val transicoes = remember(movimento) { TransicoesDeTela(movimento) }
    NavHost(
        navController = navController,
        startDestination = GrupoRotas.Inicio,
        modifier = modifier,
        enterTransition = {
            if (initialState.eAbertura()) {
                EnterTransition.None
            } else {
                transicoes.entrar(initialState.cena(), targetState.cena(), voltando = false)
            }
        },
        exitTransition = {
            if (initialState.eAbertura()) {
                ExitTransition.None
            } else {
                transicoes.sair(initialState.cena(), targetState.cena())
            }
        },
        popEnterTransition = { transicoes.entrar(initialState.cena(), targetState.cena(), voltando = true) },
        popExitTransition = { transicoes.sair(initialState.cena(), targetState.cena()) },
    ) {
        grupoGraph(
            navController = navController,
            modulo = container.grupo,
            onAbrirPassagem = { grupoId -> navController.navigate(RevelacaoRotas.Passagem(grupoId)) },
            onRever = { grupoId, participanteId ->
                navController.navigate(RevelacaoRotas.Rever(grupoId, participanteId))
            },
            onAberturaResolvida = aoResolverAbertura,
        )
        revelacaoGraph(
            navController = navController,
            modulo = container.revelacao,
            onRevelacaoConcluida = {
                // Concluir leva de volta a Meus grupos: tudo acima dele sai da pilha.
                navController.popBackStack<GrupoRotas.ListaGrupos>(inclusive = false)
            },
        )
    }
}

// As chaves em que o Navigation lê o deep link na Intent. São constantes da biblioteca restritas a ela (RestrictedApi);
// o `AppNavHostTest` prova, com a Intent real, que apagar estas chaves basta para o app abrir em `Inicio`.
private const val EXTRA_DEEP_LINK_IDS = "android-support-nav:controller:deepLinkIds"
private const val EXTRA_DEEP_LINK_ARGS = "android-support-nav:controller:deepLinkArgs"
private const val EXTRA_DEEP_LINK_EXTRAS = "android-support-nav:controller:deepLinkExtras"
private const val EXTRA_DEEP_LINK_INTENT = "android-support-nav:controller:deepLinkIntent"

/**
 * T18, MASVS-PLATFORM-1: a `MainActivity` é exportada, e o Navigation leva à rota nomeada nos extras de deep link
 * de uma Intent (`deepLinkIds`, `deepLinkArgs`, `deepLinkExtras`), mesmo sem `navDeepLink` declarado, e assim
 * abriria `Vez(grupoId, participanteId)` direto. A versão 2.10 só confia nesses extras quando a origem é o próprio
 * pacote; o app não depende dessa regra da biblioteca: os extras saem da Intent e ele sempre abre em `Inicio`,
 * que decide o destino.
 */
private fun Intent.descartarDeepLinkDoNavigation(): Boolean {
    val chaves = listOf(EXTRA_DEEP_LINK_IDS, EXTRA_DEEP_LINK_ARGS, EXTRA_DEEP_LINK_EXTRAS, EXTRA_DEEP_LINK_INTENT)
    val tinha = chaves.any { hasExtra(it) }
    chaves.forEach { removeExtra(it) }
    return tinha
}

/** A cena (Orla ou palco) em que a tela da entrada vive. */
private fun NavBackStackEntry.cena(): CenaDaTela = destination.cena()

/** A abertura (`Inicio`) não tem UI: a saída dela para Meus grupos, ou para o grupo em andamento, não anima. */
private fun NavBackStackEntry.eAbertura(): Boolean = destination.hasRoute<GrupoRotas.Inicio>()
