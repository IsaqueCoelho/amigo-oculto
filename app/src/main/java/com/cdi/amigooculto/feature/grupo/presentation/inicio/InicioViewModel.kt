package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.EtapaInicial
import com.cdi.amigooculto.feature.grupo.domain.ExcluirGrupo
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupos
import com.cdi.amigooculto.feature.grupo.domain.ObterEtapaInicial
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * "Meus grupos" e a abertura do app (S9, ADR-8). Na primeira leitura do documento o ViewModel pergunta ao
 * [ObterEtapaInicial] para onde ir e põe o resultado em [InicioUiState.abrir]; isso acontece **uma vez por abertura**:
 * o fato de a decisão já ter sido tomada fica no [SavedStateHandle] (um booleano, nada secreto), então voltar de
 * Grupo a Meus grupos, girar a tela ou restaurar o processo nunca decide de novo nem empilha o grupo outra vez.
 */
class InicioViewModel(
    private val estadoSalvo: SavedStateHandle,
    observarGrupos: ObservarGrupos,
    private val obterEtapaInicial: ObterEtapaInicial,
    private val excluirGrupo: ExcluirGrupo,
) : ViewModel() {
    private val _estado = MutableStateFlow(InicioUiState())
    val estado: StateFlow<InicioUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            observarGrupos().collect { grupos ->
                val abertura = if (estadoSalvo.get<Boolean>(CHAVE_DECIDIDA) == true) null else decidir(grupos)
                _estado.update {
                    it.copy(carregando = false, grupos = resumir(grupos), abrir = abertura ?: it.abrir)
                }
            }
        }
    }

    private fun decidir(grupos: List<Grupo>): AberturaDoApp? {
        estadoSalvo[CHAVE_DECIDIDA] = true
        return when (val etapa = obterEtapaInicial(grupos)) {
            is EtapaInicial.Montagem -> AberturaDoApp.Grupo(etapa.grupoId)
            is EtapaInicial.Passagem -> AberturaDoApp.Passagem(etapa.grupoId)
            EtapaInicial.MeusGrupos -> null
        }
    }

    /** A tela já levou a pessoa à etapa pedida. */
    fun aberturaConsumida() = _estado.update { it.copy(abrir = null) }

    fun pedirComecarOutro() = _estado.update {
        if (it.grupos.isEmpty()) it else it.copy(confirmarComecarOutro = true, falhaAoApagar = false)
    }

    fun cancelarComecarOutro() = _estado.update { it.copy(confirmarComecarOutro = false) }

    /** Apaga o grupo do cartão (RN11: pares e seed vão junto) e, dando certo, pede a tela de Novo grupo. */
    fun confirmarComecarOutro() {
        val alvo = _estado.value.grupos.firstOrNull() ?: return
        _estado.update { it.copy(apagando = true, confirmarComecarOutro = false) }
        viewModelScope.launch {
            val apagou = excluirGrupo(alvo.id) is ResultadoGrupo.Ok
            _estado.update { it.copy(apagando = false, novoGrupo = apagou, falhaAoApagar = !apagou) }
        }
    }

    /** A tela já abriu o Novo grupo. */
    fun novoGrupoAberto() = _estado.update { it.copy(novoGrupo = false) }

    private fun resumir(grupos: List<Grupo>): List<GrupoResumo> =
        grupos.sortedByDescending { it.atualizadoEm }.map { it.paraResumo() }

    private fun Grupo.paraResumo(): GrupoResumo {
        val total = participantes.size
        return when (val atual = situacao) {
            Situacao.Montando -> GrupoResumo(id, nome, total, SituacaoDoCartao.Montando, 0)
            is Situacao.Sorteado -> GrupoResumo(id, nome, total, SituacaoDoCartao.Sorteado, atual.revelados.size)
            is Situacao.Concluido -> GrupoResumo(id, nome, total, SituacaoDoCartao.Concluido, total)
        }
    }

    private companion object {
        const val CHAVE_DECIDIDA = "abertura_decidida"
    }
}
