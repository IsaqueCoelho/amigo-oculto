package com.cdi.amigooculto.navigation

import android.content.Intent
import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.rememberNavController
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.feature.grupo.navigation.GrupoRotas
import com.cdi.amigooculto.feature.grupo.navigation.grupoGraph
import com.cdi.amigooculto.feature.revelacao.navigation.RevelacaoRotas
import com.cdi.amigooculto.feature.revelacao.navigation.revelacaoGraph

/**
 * Host de navegação (ADR-8): compõe os grafos das features e traduz os callbacks de uma em rotas da outra. É o
 * único lugar que conhece as rotas de todas; as features não importam as rotas umas das outras.
 */
@Composable
@Suppress("UnusedParameter") // TASK-012: os grafos só consomem os módulos do container a partir da TASK-013/014.
fun AppNavHost(
    container: AppContainer,
    modifier: Modifier = Modifier,
    navController: NavHostController = rememberNavController(),
) {
    // T18: antes de o Navigation ler a Intent da atividade (o que ele faz ao receber o grafo).
    val intent = LocalActivity.current?.intent
    remember(intent) { intent?.descartarDeepLinkDoNavigation() }
    NavHost(navController = navController, startDestination = GrupoRotas.Inicio, modifier = modifier) {
        grupoGraph(
            navController = navController,
            onSorteado = { grupoId ->
                // O sorteio não se desfaz: a passagem substitui a montagem do grupo na pilha.
                navController.navigate(RevelacaoRotas.Passagem(grupoId)) {
                    popUpTo<GrupoRotas.Inicio>()
                }
            },
        )
        revelacaoGraph(
            navController = navController,
            onRevelacaoConcluida = {
                navController.navigate(GrupoRotas.Inicio) {
                    popUpTo<GrupoRotas.Inicio> { inclusive = true }
                }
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
