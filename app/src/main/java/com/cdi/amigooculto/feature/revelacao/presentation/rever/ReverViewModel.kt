package com.cdi.amigooculto.feature.revelacao.presentation.rever

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.revelacao.domain.ConsultarRever
import com.cdi.amigooculto.feature.revelacao.domain.EstadoDoRever
import com.cdi.amigooculto.feature.revelacao.domain.Pin
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonico
import com.cdi.amigooculto.feature.revelacao.domain.ResultadoRever
import com.cdi.amigooculto.feature.revelacao.domain.ReverAmigo
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Os casos de uso do Rever (todos do domínio da feature) e o relógio monotônico da contagem visual do bloqueio. */
class CasosDoRever(
    val observarGrupo: ObservarGrupo,
    val consultarRever: ConsultarRever,
    val reverAmigo: ReverAmigo,
    val relogio: RelogioMonotonico,
)

private const val MS_POR_SEGUNDO = 1_000L

/**
 * O destino `Rever(grupoId, participanteId)` (ADR-14, tela 15): `DigitandoPin` → `Verificando` → `Revisto` |
 * `Bloqueado`. É, com a `Vez`, o único portador do nome sorteado, só em memória e só **depois** de o acerto estar
 * gravado (`ReverAmigo`), e do PIN em claro, só no [pin] (um `TextFieldState` criado aqui, sem `Saver`) e só até a
 * conferência terminar.
 *
 * - sempre abre com o campo vazio; abrir durante um bloqueio já entra `Bloqueado` com o tempo que o domínio calculou, e
 *   uma rota velha (sem PIN, ou o sorteio refeito) sai para a origem **sem** mostrar campo nem contar tentativa;
 * - o 4º número confere sozinho ([conferir]): o erro é contado pelo domínio antes do hash (contagem pessimista), então
 *   girar a tela, cancelar ou matar o app no meio não devolve a tentativa; a contagem de erros mora no documento;
 * - a contagem visual do bloqueio é só desenho: usa `delay` e o [RelogioMonotonico] (nunca o relógio de parede) e não
 *   anuncia nada a cada segundo (o anúncio é da tela, uma vez por bloqueio);
 * - [voltar], [aoParar] (ON_STOP, nunca girar a tela) e [onCleared] tiram o nome **e o PIN** do estado antes de
 *   qualquer navegação (o estado vira [ReverUiState.Saindo] na mesma chamada) e cancelam a conferência e a contagem;
 * - girar a tela mantém o ViewModel (nome, contagem); processo morto não restaura nada.
 *
 * Nem o nome nem o PIN vão a `SavedStateHandle`, `rememberSaveable`, rota, log, notificação nem área de transferência.
 */
@Suppress("TooManyFunctions") // TASK-023: ViewModel do Rever, uma função por ação da tela e por estado.
class ReverViewModel(
    private val grupoId: String,
    private val participanteId: String,
    private val casos: CasosDoRever,
) : ViewModel() {
    private val _estado = MutableStateFlow<ReverUiState>(ReverUiState.Carregando)
    val estado: StateFlow<ReverUiState> = _estado.asStateFlow()

    private val _saidas = Channel<SaidaDoRever>(Channel.BUFFERED)

    /** Eventos de uma vez: para onde ir quando o Rever acabou. */
    val saidas: Flow<SaidaDoRever> = _saidas.receiveAsFlow()

    private val _esqueceu = MutableStateFlow(false)

    /** O diálogo "Esqueceu o PIN?" está aberto (mantido no ViewModel para sobreviver à rotação). */
    val esqueceu: StateFlow<Boolean> = _esqueceu.asStateFlow()

    /** O PIN em claro: o campo é do ViewModel e nunca vira estado salvo (ADR-14, T22). */
    private val pin = TextFieldState()

    private var nomeDeQuemReve = ""
    private var tremores = 0
    private var rodadasDeBloqueio = 0
    private var conferencia: Job? = null
    private var contagem: Job? = null

    init {
        viewModelScope.launch { carregar() }
    }

    private suspend fun carregar() {
        when (val situacao = casos.consultarRever(grupoId, participanteId)) {
            // Rota velha, id fora de `comPin` ou sorteio refeito: nada a rever, nada contado, volta à origem.
            EstadoDoRever.SemPin, EstadoDoRever.NaoEncontrado -> sair(SaidaDoRever.OrigemComRecado)

            is EstadoDoRever.Livre -> comONome { _estado.value = ReverUiState.DigitandoPin(nomeDeQuemReve, pin) }

            is EstadoDoRever.Bloqueado -> comONome { bloquear(situacao.ate) }

            EstadoDoRever.FalhaAoSalvar -> comONome {
                _estado.value = ReverUiState.DigitandoPin(nomeDeQuemReve, pin, AvisoDoRever.FalhaAoConferir)
            }
        }
    }

    /** O nome de quem revê é público (a lista da Passagem o mostra); sem ele a tela não tem o que mostrar. */
    private suspend fun comONome(depois: () -> Unit) {
        val nome = casos.observarGrupo(grupoId).first()?.participantes?.firstOrNull { it.id == participanteId }?.nome
        if (nome == null) {
            sair(SaidaDoRever.Origem)
        } else {
            nomeDeQuemReve = nome
            if (_estado.value !is ReverUiState.Saindo) depois()
        }
    }

    /**
     * O 4º número foi digitado: confere. Conta o erro antes do hash (o domínio), mostra `Verificando` (campo
     * desabilitado) e, ao terminar, limpa o texto do campo: o PIN em claro some da memória ao conferir.
     */
    fun conferir() {
        val atual = _estado.value as? ReverUiState.DigitandoPin ?: return
        val digitado = Pin.de(pin.text.toString()) ?: return
        _estado.value = ReverUiState.Verificando(atual.nome, pin)
        conferencia = viewModelScope.launch {
            val resultado = casos.reverAmigo(grupoId, participanteId, digitado)
            if (_estado.value is ReverUiState.Verificando) aoConferir(resultado)
        }
    }

    private fun aoConferir(resultado: ResultadoRever) {
        pin.clearText()
        when (resultado) {
            is ResultadoRever.Revisto -> _estado.value = ReverUiState.Revisto(nomeDeQuemReve, resultado.amigo.nome)

            is ResultadoRever.PinIncorreto -> _estado.value = ReverUiState.DigitandoPin(
                nome = nomeDeQuemReve,
                pin = pin,
                aviso = AvisoDoRever.Errado(resultado.restantes),
                tremor = ++tremores,
            )

            is ResultadoRever.Bloqueado -> bloquear(resultado.ate)

            ResultadoRever.SemPin, ResultadoRever.NaoEncontrado -> sair(SaidaDoRever.OrigemComRecado)

            ResultadoRever.FalhaAoSalvar ->
                _estado.value = ReverUiState.DigitandoPin(nomeDeQuemReve, pin, AvisoDoRever.FalhaAoConferir)
        }
    }

    /**
     * A contagem visual do bloqueio: a cada segundo (no limite do segundo seguinte) lê o relógio monotônico e mostra o
     * que falta; ao zerar, volta a digitar com "Pode tentar de novo.". Nada daqui lê o relógio de parede.
     */
    private fun bloquear(ate: MarcaMonotonica) {
        contagem?.cancel()
        val rodada = ++rodadasDeBloqueio
        contagem = viewModelScope.launch {
            var restante = restanteAte(ate)
            while (restante > 0) {
                _estado.value = ReverUiState.Bloqueado(nomeDeQuemReve, pin, restante, rodada)
                val ateOProximoSegundo = restante % MS_POR_SEGUNDO
                delay(if (ateOProximoSegundo == 0L) MS_POR_SEGUNDO else ateOProximoSegundo)
                restante = restanteAte(ate)
            }
            _estado.value = ReverUiState.DigitandoPin(nomeDeQuemReve, pin, AvisoDoRever.PodeTentarDeNovo)
        }
    }

    private fun restanteAte(ate: MarcaMonotonica): Long = (ate.ms - casos.relogio.agora().ms).coerceAtLeast(0L)

    /** "Esqueci o PIN": abre o diálogo "Esqueceu o PIN?" (não leva a Refazer). */
    fun esqueci() {
        if (_estado.value is ReverUiState.Verificando) return
        _esqueceu.value = true
    }

    fun fecharEsqueci() {
        _esqueceu.value = false
    }

    /**
     * Voltar do sistema, ✕ "Voltar" e "Esconder e passar": tira o nome e o PIN no mesmo quadro e volta à origem, sem
     * aviso (nada mudou). Antes de acertar a conferência em andamento é cancelada (o erro já está contado).
     */
    fun voltar() = sair(SaidaDoRever.Origem)

    /** ON_STOP (Home, recentes, tela apagada; nunca girar a tela): o mesmo que [voltar]. */
    fun aoParar() = sair(SaidaDoRever.Origem)

    /** Tira o nome e o PIN do estado **agora** e só então manda a navegação. */
    private fun sair(saida: SaidaDoRever) {
        if (_estado.value is ReverUiState.Saindo) return
        limpar()
        _estado.value = ReverUiState.Saindo
        _saidas.trySend(saida)
    }

    private fun limpar() {
        conferencia?.cancel()
        contagem?.cancel()
        conferencia = null
        contagem = null
        _esqueceu.value = false
        pin.clearText()
    }

    override fun onCleared() {
        limpar()
        _estado.value = ReverUiState.Saindo
        _saidas.close()
    }
}
