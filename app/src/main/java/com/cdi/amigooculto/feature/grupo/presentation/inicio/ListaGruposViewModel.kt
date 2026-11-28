package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupos
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * "Meus grupos" (tela 1, ADR-3): todos os grupos guardados, do `atualizadoEm` mais recente para o mais antigo, cada
 * um só com o que o cartão mostra (nome, contagem, situação, "N de M", data e local da troca). O ViewModel não apaga
 * nem cria nada: "Novo grupo" só abre o formulário, e "Apagar grupo" é do Grupo, que avisa por aqui.
 *
 * O aviso "Família 2026 foi apagado." chega pelo [estadoDaEntrada], o `SavedStateHandle` da própria entrada de Meus
 * grupos na pilha: o Grupo, ao apagar, deixa o nome ali (só o nome, que já estava no cartão) e volta; quem mostra o
 * snackbar avisa [avisoDeApagadoEncerrado] no fim, para ele não repetir ao girar a tela ou voltar a esta.
 */
class ListaGruposViewModel(private val estadoDaEntrada: SavedStateHandle, observarGrupos: ObservarGrupos) :
    ViewModel() {
    private val _estado = MutableStateFlow(ListaGruposUiState())
    val estado: StateFlow<ListaGruposUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            observarGrupos().collect { grupos ->
                _estado.update { it.copy(carregando = false, grupos = resumir(grupos)) }
            }
        }
        viewModelScope.launch {
            estadoDaEntrada.getStateFlow<String?>(CHAVE_GRUPO_APAGADO, null).collect { nome ->
                _estado.update { it.copy(grupoApagado = nome) }
            }
        }
    }

    /** O snackbar do grupo apagado já foi mostrado (ou dispensado): não há mais o que avisar. */
    fun avisoDeApagadoEncerrado() {
        estadoDaEntrada[CHAVE_GRUPO_APAGADO] = null
    }

    private fun resumir(grupos: List<Grupo>): List<GrupoResumo> =
        grupos.sortedByDescending { it.atualizadoEm }.map { it.paraResumo() }

    private fun Grupo.paraResumo(): GrupoResumo {
        val total = participantes.size
        val base = GrupoResumo(
            id = id,
            nome = nome,
            pessoas = total,
            situacao = SituacaoDoCartao.Montando,
            revelaram = 0,
            dataDaTroca = troca?.data,
            localDaTroca = troca?.local,
        )
        return when (val atual = situacao) {
            Situacao.Montando -> base

            is Situacao.Sorteado -> base.copy(situacao = SituacaoDoCartao.Sorteado, revelaram = atual.revelados.size)

            is Situacao.Concluido -> base.copy(situacao = SituacaoDoCartao.Concluido, revelaram = total)
        }
    }

    companion object {
        /** A chave, no `SavedStateHandle` da entrada de Meus grupos, do nome do grupo que acabou de ser apagado. */
        internal const val CHAVE_GRUPO_APAGADO = "grupo_apagado"
    }
}

/** Deixa em Meus grupos o aviso de que o grupo [nome] foi apagado (quem apaga é o Grupo, que depois volta para cá). */
internal fun SavedStateHandle.avisarGrupoApagado(nome: String) {
    this[ListaGruposViewModel.CHAVE_GRUPO_APAGADO] = nome
}
