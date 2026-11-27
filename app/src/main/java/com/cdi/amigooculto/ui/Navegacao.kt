package com.cdi.amigooculto.ui

import androidx.compose.runtime.Composable
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cdi.amigooculto.AppContainer
import com.cdi.amigooculto.ui.edicao.EditarGrupoTela
import com.cdi.amigooculto.ui.edicao.EditarGrupoViewModel
import com.cdi.amigooculto.ui.grupo.GrupoTela
import com.cdi.amigooculto.ui.grupo.GrupoViewModel
import com.cdi.amigooculto.ui.lista.ListaGruposTela
import com.cdi.amigooculto.ui.lista.ListaGruposViewModel
import com.cdi.amigooculto.ui.revelacao.RevelacaoTela
import com.cdi.amigooculto.ui.revelacao.RevelacaoViewModel
import kotlinx.serialization.Serializable

@Serializable
object RotaLista

@Serializable
data class RotaEditar(val grupoId: String? = null)

@Serializable
data class RotaGrupo(val grupoId: String)

@Serializable
data class RotaRevelacao(val grupoId: String)

@Composable
fun Navegacao(container: AppContainer) {
    val nav = rememberNavController()
    NavHost(navController = nav, startDestination = RotaLista) {
        composable<RotaLista> {
            ListaGruposTela(
                viewModel = viewModel { ListaGruposViewModel(container.repositorio) },
                onNovoGrupo = { nav.navigate(RotaEditar()) },
                onAbrirGrupo = { nav.navigate(RotaGrupo(it)) },
            )
        }
        composable<RotaEditar> { entrada ->
            val rota = entrada.toRoute<RotaEditar>()
            EditarGrupoTela(
                viewModel = viewModel {
                    EditarGrupoViewModel(rota.grupoId, container.repositorio, container.relogio, container.gerarId)
                },
                onSalvo = { id ->
                    if (rota.grupoId == null) {
                        nav.navigate(RotaGrupo(id)) { popUpTo<RotaEditar> { inclusive = true } }
                    } else {
                        nav.popBackStack()
                    }
                },
                onSair = { nav.popBackStack() },
            )
        }
        composable<RotaGrupo> { entrada ->
            val rota = entrada.toRoute<RotaGrupo>()
            GrupoTela(
                viewModel = viewModel { GrupoViewModel(rota.grupoId, container.repositorio, container.realizarSorteio) },
                onVoltar = { nav.popBackStack() },
                onEditar = { nav.navigate(RotaEditar(rota.grupoId)) },
                onRevelar = { nav.navigate(RotaRevelacao(rota.grupoId)) },
            )
        }
        composable<RotaRevelacao> { entrada ->
            val rota = entrada.toRoute<RotaRevelacao>()
            RevelacaoTela(
                viewModel = viewModel {
                    RevelacaoViewModel(
                        rota.grupoId,
                        container.repositorio,
                        container.registrarRevelacao,
                        container.relogio,
                        container.tentativasPin,
                    )
                },
                onSair = { nav.popBackStack() },
            )
        }
    }
}
