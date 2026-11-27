package com.cdi.amigooculto.feature.grupo.presentation.restricoes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.DesmarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.MarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.VerificarViabilidade
import com.cdi.amigooculto.feature.grupo.domain.Viabilidade
import com.cdi.amigooculto.feature.grupo.domain.duplasDe
import com.cdi.amigooculto.feature.grupo.domain.emOrdemAlfabetica
import com.cdi.amigooculto.feature.grupo.presentation.DuplaUi
import com.cdi.amigooculto.feature.grupo.presentation.paraUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Os casos de uso da tela 5 (todos do domínio da feature; nenhum devolve par). */
class CasosDeRestricoes(
    val observarGrupo: ObservarGrupo,
    val marcarDupla: MarcarDupla,
    val desmarcarDupla: DesmarcarDupla,
    val verificarViabilidade: VerificarViabilidade,
)

/**
 * A tela 5, "Quem não se tira": mostra as duplas, marca e desmarca (direto, com "Desfazer") e, a cada mudança do grupo,
 * pergunta ao domínio se o conjunto ainda deixa sortear: só `Possivel` ou `Impossivel(motivo)` chega aqui (T19).
 * Depois do sorteio a tela fica só leitura, pela `Situacao` do grupo (D9 = A, T13): nenhuma ação de escrita sai deste
 * modelo.
 */
@Suppress("TooManyFunctions") // TASK-016: ViewModel da tela 5, uma função por ação da tela.
class RestricoesViewModel(private val grupoId: String, private val casos: CasosDeRestricoes) : ViewModel() {
    private val _estado = MutableStateFlow(RestricoesUiState())
    val estado: StateFlow<RestricoesUiState> = _estado.asStateFlow()

    private var tentarDeNovoAcao: (() -> Unit)? = null
    private var serial = 0

    init {
        viewModelScope.launch {
            casos.observarGrupo(grupoId).collect { grupo ->
                _estado.update { it.comOGrupo(grupo) }
            }
        }
    }

    private fun RestricoesUiState.comOGrupo(grupo: Grupo?): RestricoesUiState {
        if (grupo == null) return copy(carregando = false, naoEncontrado = true)
        val motivo = (casos.verificarViabilidade.aoVivo(grupo) as? Viabilidade.Impossivel)?.motivo
        val somenteLeitura = grupo.situacao !is Situacao.Montando
        return copy(
            carregando = false,
            naoEncontrado = false,
            somenteLeitura = somenteLeitura,
            participantes = emOrdemAlfabetica(grupo.participantes),
            duplas = duplasDe(grupo.restricoes, grupo.participantes).map { it.paraUi() },
            motivoDoImpossivel = motivo,
            // A sheet não sobrevive a um grupo que deixou de aceitar duplas.
            escolha = if (somenteLeitura) null else escolha,
        )
    }

    // --- sheet "Quem não deve se tirar?" ---

    fun abrirEscolha() = _estado.update { if (it.podeMarcar) it.copy(escolha = EscolhaDeDupla()) else it }

    fun cancelarEscolha() = _estado.update { it.copy(escolha = null) }

    /** Marca ou desmarca [pessoaId] na escolha: no máximo duas, e nunca quem já forma dupla com a primeira. */
    fun alternar(pessoaId: String) = _estado.update { estado ->
        val escolha = estado.escolha ?: return@update estado
        val opcao = estado.opcoes().firstOrNull { it.pessoa.id == pessoaId } ?: return@update estado
        val escolhidas = when {
            opcao.marcada -> escolha.escolhidas - pessoaId
            opcao.habilitada -> escolha.escolhidas + pessoaId
            else -> return@update estado
        }
        estado.copy(escolha = escolha.copy(escolhidas = escolhidas, falhaAoSalvar = false))
    }

    /** "Salvar" da sheet: grava as duas restrições numa só gravação e fecha; a dupla entra no topo da lista. */
    fun salvarDupla() {
        val escolha = _estado.value.escolha?.takeIf { it.completa } ?: return
        val (a, b) = escolha.escolhidas
        viewModelScope.launch {
            when (val resultado = casos.marcarDupla(grupoId, a, b)) {
                is ResultadoGrupo.Ok -> _estado.update { it.copy(escolha = null, recemMarcada = setOf(a, b)) }

                is ResultadoGrupo.Erro -> _estado.update {
                    // Falha de gravação: a sheet fica, com o aviso. Qualquer outra recusa (a pessoa saiu do grupo,
                    // o grupo foi sorteado) tira a sheet do caminho: a lista já mostra a verdade.
                    if (resultado.erro == ErroGrupo.FalhaAoSalvar) {
                        it.copy(escolha = escolha.copy(falhaAoSalvar = true))
                    } else {
                        it.copy(escolha = null)
                    }
                }
            }
        }
    }

    // --- desmarcar e desfazer ---

    /** Desmarca direto, sem diálogo (spec): o snackbar "Ana e Beto podem se tirar de novo." traz o "Desfazer". */
    fun desmarcar(dupla: DuplaUi) {
        if (_estado.value.somenteLeitura) return
        _estado.update { it.copy(falhaAoSalvar = false) }
        viewModelScope.launch {
            val resultado = casos.desmarcarDupla(grupoId, dupla.primeiraId, dupla.segundaId)
            if (resultado is ResultadoGrupo.Ok) {
                _estado.update { it.copy(desmarcada = DuplaDesmarcada(dupla, ++serial)) }
            } else if (resultado is ResultadoGrupo.Erro && resultado.erro == ErroGrupo.FalhaAoSalvar) {
                falhouAoSalvar { desmarcar(dupla) }
            }
        }
    }

    /** O "Desfazer" do snackbar: marca a dupla de novo. */
    fun desfazerDesmarcar() {
        val desmarcada = _estado.value.desmarcada ?: return
        val dupla = desmarcada.dupla
        _estado.update { it.copy(desmarcada = null, falhaAoSalvar = false) }
        viewModelScope.launch {
            val resultado = casos.marcarDupla(grupoId, dupla.primeiraId, dupla.segundaId)
            if (resultado is ResultadoGrupo.Ok) {
                _estado.update { it.copy(recemMarcada = dupla.ids) }
            } else if (resultado is ResultadoGrupo.Erro && resultado.erro == ErroGrupo.FalhaAoSalvar) {
                _estado.update { it.copy(desmarcada = desmarcada) }
                falhouAoSalvar { desfazerDesmarcar() }
            }
        }
    }

    /** O snackbar da desmarcação [serial] acabou (tempo ou dispensado): não há mais o que desfazer. */
    fun desmarcadaEncerrada(serial: Int) = _estado.update {
        if (it.desmarcada?.serial == serial) it.copy(desmarcada = null) else it
    }

    // --- falha ao salvar ---

    private fun falhouAoSalvar(repetir: () -> Unit) {
        tentarDeNovoAcao = repetir
        _estado.update { it.copy(falhaAoSalvar = true) }
    }

    /** "Tentar de novo" do banner: repete a última ação que não gravou. */
    fun tentarDeNovo() {
        val acao = tentarDeNovoAcao ?: return
        tentarDeNovoAcao = null
        _estado.update { it.copy(falhaAoSalvar = false) }
        acao()
    }
}
