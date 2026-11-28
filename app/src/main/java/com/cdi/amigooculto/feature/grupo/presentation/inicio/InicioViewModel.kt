package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.EtapaInicial
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupos
import com.cdi.amigooculto.feature.grupo.domain.ObterEtapaInicial
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * A abertura do app (S9, ADR-8): na primeira leitura do documento pergunta ao [ObterEtapaInicial] para onde ir e põe o
 * resultado em [InicioUiState.abrir]. O destino `Inicio` não tem UI e sai da pilha ao levar à etapa, então a decisão
 * acontece **uma vez por abertura** e voltar a Meus grupos, girar a tela ou restaurar o processo nunca decide de novo:
 * quem a lista é o `ListaGruposViewModel`.
 */
class InicioViewModel(observarGrupos: ObservarGrupos, obterEtapaInicial: ObterEtapaInicial) : ViewModel() {
    private val _estado = MutableStateFlow(InicioUiState())
    val estado: StateFlow<InicioUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            val etapa = obterEtapaInicial(observarGrupos().first())
            _estado.update {
                it.copy(
                    abrir = when (etapa) {
                        is EtapaInicial.Montagem -> AberturaDoApp.Grupo(etapa.grupoId)
                        is EtapaInicial.Passagem -> AberturaDoApp.Passagem(etapa.grupoId)
                        EtapaInicial.MeusGrupos -> AberturaDoApp.MeusGrupos
                    },
                )
            }
        }
    }
}
