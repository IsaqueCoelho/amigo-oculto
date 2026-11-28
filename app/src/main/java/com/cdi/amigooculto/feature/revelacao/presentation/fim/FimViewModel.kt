package com.cdi.amigooculto.feature.revelacao.presentation.fim

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/**
 * O Fim (tela 10): lê só o modelo de leitura do grupo (nome e quantas pessoas), nunca pares. Se o sorteio foi refeito
 * (o grupo já não está concluído, RN10), a rota é velha: nada do grupo antigo aparece e a tela sai para o Grupo.
 */
class FimViewModel(grupoId: String, observarGrupo: ObservarGrupo) : ViewModel() {
    private val _estado = MutableStateFlow(FimUiState())
    val estado: StateFlow<FimUiState> = _estado.asStateFlow()

    init {
        viewModelScope.launch {
            observarGrupo(grupoId).collect { grupo ->
                _estado.value = if (grupo == null) {
                    FimUiState(carregando = false, naoEncontrado = true)
                } else if (grupo.situacao !is Situacao.Concluido) {
                    FimUiState(carregando = false, sorteioRefeito = true)
                } else {
                    FimUiState(
                        carregando = false,
                        nomeDoGrupo = grupo.nome,
                        total = grupo.participantes.size,
                        troca = grupo.troca,
                        comPin = grupo.situacao.temAlguemComPin(),
                    )
                }
            }
        }
    }
}

/** Pelo menos uma pessoa criou PIN para rever (RN14: quem tem PIN é público; hash, sal e tentativas, nunca). */
private fun Situacao.temAlguemComPin(): Boolean = when (this) {
    Situacao.Montando -> false
    is Situacao.Sorteado -> comPin.isNotEmpty()
    is Situacao.Concluido -> comPin.isNotEmpty()
}
