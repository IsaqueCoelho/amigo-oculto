package com.cdi.amigooculto.ui.lista

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.domain.FalhaArmazenamento
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.GrupoRepositorio
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.launch
import java.time.LocalDate

sealed interface ListaGruposUiState {
    data object Carregando : ListaGruposUiState
    data object Erro : ListaGruposUiState
    data class Pronto(val grupos: List<ResumoGrupo>) : ListaGruposUiState
}

data class ResumoGrupo(
    val id: String,
    val nome: String,
    val participantes: Int,
    val data: LocalDate?,
    val situacao: SituacaoGrupo,
)

sealed interface SituacaoGrupo {
    data object Rascunho : SituacaoGrupo
    data class Sorteado(val vistos: Int, val total: Int) : SituacaoGrupo
}

class ListaGruposViewModel(private val repositorio: GrupoRepositorio) : ViewModel() {

    private val _estado = MutableStateFlow<ListaGruposUiState>(ListaGruposUiState.Carregando)
    val estado: StateFlow<ListaGruposUiState> = _estado.asStateFlow()

    private var observacao: Job? = null

    init {
        observar()
    }

    fun tentarDeNovo() = observar()

    private fun observar() {
        observacao?.cancel()
        _estado.value = ListaGruposUiState.Carregando
        observacao = viewModelScope.launch {
            repositorio.observarGrupos()
                .catch { erro ->
                    if (erro !is FalhaArmazenamento) throw erro
                    _estado.value = ListaGruposUiState.Erro
                }
                .collect { grupos -> _estado.value = ListaGruposUiState.Pronto(grupos.map(::resumir)) }
        }
    }

    private fun resumir(grupo: Grupo) = ResumoGrupo(
        id = grupo.id,
        nome = grupo.nome,
        participantes = grupo.participantes.size,
        data = grupo.detalhes.data,
        situacao = grupo.sorteio?.let { SituacaoGrupo.Sorteado(it.quantosViram(), it.pares.size) }
            ?: SituacaoGrupo.Rascunho,
    )
}
