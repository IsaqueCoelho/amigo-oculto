package com.cdi.amigooculto.feature.grupo.navigation

import androidx.navigation.NavController
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import androidx.navigation.toRoute
import com.cdi.amigooculto.feature.grupo.presentation.placeholder.GRUPO_DO_ESQUELETO
import com.cdi.amigooculto.feature.grupo.presentation.placeholder.InicioPlaceholder
import com.cdi.amigooculto.feature.grupo.presentation.placeholder.NovoGrupoPlaceholder
import com.cdi.amigooculto.feature.grupo.presentation.placeholder.ParticipantesPlaceholder

/**
 * Destinos da feature grupo. A navegação entre eles é da feature; o que sai dela vira callback, e o `AppNavHost`
 * traduz o callback em rota da outra feature (a feature não conhece as rotas das outras).
 *
 * @param onSorteado o grupo foi sorteado: [grupoId] segue para a passagem do celular.
 */
fun NavGraphBuilder.grupoGraph(navController: NavController, onSorteado: (grupoId: String) -> Unit) {
    composable<GrupoRotas.Inicio> {
        InicioPlaceholder(onNovoGrupo = { navController.navigate(GrupoRotas.NovoGrupo) })
    }
    composable<GrupoRotas.NovoGrupo> {
        NovoGrupoPlaceholder(
            onContinuar = { navController.navigate(GrupoRotas.Participantes(GRUPO_DO_ESQUELETO)) },
        )
    }
    composable<GrupoRotas.Participantes> { entrada ->
        val rota = entrada.toRoute<GrupoRotas.Participantes>()
        ParticipantesPlaceholder(onSortear = { onSorteado(rota.grupoId) })
    }
}
