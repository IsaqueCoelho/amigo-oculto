package com.cdi.amigooculto.feature.revelacao.presentation.vez

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.revelacao.domain.AmigoRevelado
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.DadosDaVez
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.Pin
import com.cdi.amigooculto.feature.revelacao.domain.PinPreparado
import com.cdi.amigooculto.feature.revelacao.domain.PrepararPin
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
import com.cdi.amigooculto.feature.revelacao.domain.ehFacil
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Os casos de uso da vez (todos do domínio da feature). Só [revelarAmigo] devolve o segredo, e só depois de gravar. */
class CasosDaVez(
    val obterVez: ObterVez,
    val revelarAmigo: RevelarAmigo,
    val iniciarVez: IniciarVez,
    val encerrarVez: EncerrarVez,
    val avisos: AvisosDaPassagem,
    val prepararPin: PrepararPin,
)

/**
 * O destino único `Vez(grupoId, participanteId)` (ADR-14): Confirmando → CriandoPin → Raspadinha → Gravando → Revelado
 * (+ FalhaAoGravar). É o **único** portador do nome sorteado, só em memória e só depois de gravado (ADR-7), e do PIN em
 * claro (T22), só no [pin] (um `TextFieldState` criado aqui, sem `Saver`) e só até o hash terminar:
 *
 * - "Revelar" no passo do PIN deriva a credencial (`PrepararPin`, o PBKDF2) enquanto a raspadinha entra; quando termina
 *   o texto do campo é limpo e o ViewModel guarda só a `CredencialPin`, aguardada no 1º toque e selada junto do
 *   "revelou" (RN12). "Pular" segue sem credencial. Sem 1º toque nenhum PIN é guardado;
 * - o 1º toque chama `RevelarAmigo` uma única vez (dois toques seguidos chamam uma), e um `JaRevelado` tardio nunca
 *   apaga o nome já mostrado. Com `FalhaAoGravar` a credencial segue na memória: "Tentar de novo" a reaproveita;
 * - "Esconder e passar", Voltar, ON_STOP e [onCleared] tiram o nome **e o PIN** do estado antes de qualquer navegação
 *   (o estado vira [VezUiState.Saindo] na mesma chamada); no passo do PIN, Voltar e ON_STOP só apagam o PIN e voltam ao
 *   passo de identidade. Quem apaga o sinal da vez ([EncerrarVez]) roda no [escopoDaAplicacao];
 * - girar a tela mantém o ViewModel (nome, PIN e credencial); processo morto não restaura nada: um destino novo vê "já
 *   revelou" e sai para a Passagem com o recado.
 *
 * Nem o nome nem o PIN vão a `SavedStateHandle`, `rememberSaveable`, rota, log, notificação nem área de transferência.
 */
@Suppress("TooManyFunctions") // TASK-023: ViewModel da vez, uma função por ação da tela e por estado.
class VezViewModel(
    private val grupoId: String,
    private val participanteId: String,
    private val casos: CasosDaVez,
    private val escopoDaAplicacao: CoroutineScope,
) : ViewModel() {
    private val _estado = MutableStateFlow<VezUiState>(VezUiState.Carregando)
    val estado: StateFlow<VezUiState> = _estado.asStateFlow()

    private val _saidas = Channel<DestinoDaVez>(Channel.BUFFERED)

    /** Eventos de uma vez: para onde ir quando a vez acabou. */
    val saidas: Flow<DestinoDaVez> = _saidas.receiveAsFlow()

    /** O PIN em claro, digitado no passo 2: o campo é do ViewModel e nunca vira estado salvo (ADR-14). */
    private val pin = TextFieldState()

    /** A credencial em derivação (ou pronta), aguardada no 1º toque; `null` sem PIN ("Pular") e depois de revelar. */
    private var credencial: Deferred<CredencialPin?>? = null

    /** A pessoa selou um PIN nesta vez: guardado até o nome chegar, para a nota "Se esquecer…" do cartão. */
    private var comPin = false

    private var nomeDeQuemRevela = ""
    private var ultimaPendente = false

    init {
        viewModelScope.launch { carregar() }
    }

    private suspend fun carregar() {
        when (val dados = casos.obterVez(grupoId, participanteId)) {
            is DadosDaVez.Pronta -> {
                ultimaPendente = dados.ultimaPendente
                nomeDeQuemRevela = dados.nome
                _estado.value = VezUiState.Confirmando(dados.nome)
            }

            // Rota velha, recriação ou processo morto: a pessoa já revelou. Sai na hora, sem nome e com o recado.
            is DadosDaVez.JaRevelou -> {
                casos.avisos.avisarQueJaRevelou(participanteId)
                sair(DestinoDaVez.Passagem, encerrar = false)
            }

            DadosDaVez.Indisponivel -> sair(DestinoDaVez.Passagem, encerrar = false)
        }
    }

    /** "Sou eu": do passo de identidade para o passo "Crie um PIN" (o campo nasce vazio). */
    fun confirmar() {
        if (_estado.value !is VezUiState.Confirmando) return
        limparOPin()
        _estado.value = VezUiState.CriandoPin(nomeDeQuemRevela, pin)
    }

    /** "Mostrar PIN" / "Esconder PIN": só troca o desenho das casas. */
    fun mostrarPin(mostrar: Boolean) {
        val atual = _estado.value as? VezUiState.CriandoPin ?: return
        _estado.value = VezUiState.CriandoPin(atual.nome, atual.pin, mostrar)
    }

    /** "Pular": a raspadinha segue sem PIN e sem diálogo. */
    fun pular() {
        if (_estado.value !is VezUiState.CriandoPin) return
        limparOPin()
        entrarNaRaspadinha()
    }

    /**
     * "Revelar" (ou "Concluído" do teclado) com 4 números que o domínio aceita: começa a derivar a credencial e entra
     * na raspadinha. Um PIN que o domínio recusa (incompleto ou fácil de adivinhar) não faz nada: a tela já o mostra.
     */
    fun revelarComPin() {
        if (_estado.value !is VezUiState.CriandoPin) return
        val digitado = Pin.de(pin.text.toString())?.takeUnless { it.ehFacil() } ?: return
        credencial = viewModelScope.async { derivar(digitado) }
        entrarNaRaspadinha()
    }

    /** Deriva a credencial e só então limpa o texto do campo: o ViewModel passa a guardar apenas a `CredencialPin`. */
    private suspend fun derivar(digitado: Pin): CredencialPin? {
        val preparado = casos.prepararPin(digitado)
        pin.clearText()
        return (preparado as? PinPreparado.Pronto)?.credencial
    }

    private fun entrarNaRaspadinha() {
        _estado.value = VezUiState.Raspadinha
        escopoDaAplicacao.launch { casos.iniciarVez(grupoId, participanteId) }
    }

    /**
     * O 1º toque na película, "Revelar sem raspar" ou a ação "Revelar" (também "Tentar de novo"): chama `RevelarAmigo`
     * uma única vez, com a credencial pronta ou `null`. Toques repetidos enquanto grava, ou depois de revelado, não
     * chamam de novo. Se o hash tinha falhado, recomeça a derivação (veja [recomecarADerivacaoSeFalhou]).
     */
    fun aoPrimeiroToque() {
        val atual = _estado.value
        if (atual != VezUiState.Raspadinha && atual != VezUiState.FalhaAoGravar) return
        _estado.value = VezUiState.Gravando
        recomecarADerivacaoSeFalhou()
        comPin = credencial != null
        viewModelScope.launch {
            val aguardada = aguardarACredencial() ?: return@launch
            aoReceber(casos.revelarAmigo(grupoId, participanteId, aguardada.credencial))
        }
    }

    /**
     * Um `Deferred` que falhou nunca é reaproveitado (esperá-lo de novo só repetiria a falha): se o hash caiu, o texto
     * do campo ainda tem o PIN (só é limpo quando a derivação termina) e o toque deriva outra vez a partir dele.
     * Sem PIN no campo, o `Deferred` falho fica e a falha se repete: nunca revela sem o PIN que a pessoa escolheu.
     */
    private fun recomecarADerivacaoSeFalhou() {
        if (credencial?.isCancelled != true) return
        val digitado = Pin.de(pin.text.toString()) ?: return
        credencial = viewModelScope.async { derivar(digitado) }
    }

    /** A credencial da vez, esperando o hash se preciso; `null` se o hash falhou (a falha já foi entregue à vez). */
    private suspend fun aguardarACredencial(): CredencialAguardada? {
        val derivando = credencial
        val resultado: Result<CredencialPin?> =
            if (derivando == null) Result.success(null) else runCatching { derivando.await() }
        val falha = resultado.exceptionOrNull()
        if (falha is CancellationException) throw falha
        if (falha != null) aoReceber(ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar))
        return if (falha == null) CredencialAguardada(resultado.getOrNull()) else null
    }

    /** Embrulha a credencial, que pode ser `null` ("Pular"): `null` solto também seria "o hash falhou". */
    private class CredencialAguardada(val credencial: CredencialPin?)

    /** O resultado de `RevelarAmigo`: o nome só entra no estado se a vez ainda está esperando por ele. */
    internal fun aoReceber(resultado: ResultadoGrupo<AmigoRevelado>) {
        // Em qualquer outro estado (já revelado, já saiu) uma resposta tardia, `JaRevelado` inclusive, não muda nada.
        if (_estado.value != VezUiState.Gravando) return
        when (resultado) {
            is ResultadoGrupo.Ok -> {
                credencial = null
                _estado.value = VezUiState.Revelado(resultado.valor.nome, comPin)
            }

            is ResultadoGrupo.Erro -> aoFalhar(resultado.erro)
        }
    }

    private fun aoFalhar(erro: ErroGrupo) {
        when (erro) {
            ErroGrupo.JaRevelado -> {
                casos.avisos.avisarQueJaRevelou(participanteId)
                sair(DestinoDaVez.Passagem, encerrar = false)
            }

            ErroGrupo.NaoEncontrado -> sair(DestinoDaVez.Passagem, encerrar = false)

            // A credencial fica na memória: "Tentar de novo" a reaproveita, nunca o texto (que já foi limpo).
            else -> _estado.value = VezUiState.FalhaAoGravar
        }
    }

    /** "Esconder e passar": o nome some no mesmo quadro e a vez volta à Passagem (ou vai ao Fim, se era a última). */
    fun esconder() {
        if (_estado.value !is VezUiState.Revelado) return
        sair(destinoDaUltima(), encerrar = true)
    }

    /**
     * Voltar do sistema, `arrow_back`, ✕ "Sair sem revelar", "Escolher outro nome" e "Voltar à lista" (spec, *Voltar do
     * sistema em cada ponto*): na identidade e na raspadinha antes do 1º toque sai sem revelar e a pessoa segue
     * pendente (o PIN digitado é descartado); no passo do PIN volta à identidade com o PIN apagado; depois do 1º toque
     * é o mesmo que [esconder]; enquanto grava, nada acontece.
     */
    fun voltar() {
        when (_estado.value) {
            VezUiState.Carregando, is VezUiState.Confirmando -> sair(DestinoDaVez.Passagem, encerrar = false)
            is VezUiState.CriandoPin -> voltarParaAIdentidade()
            VezUiState.Raspadinha, VezUiState.FalhaAoGravar -> sair(DestinoDaVez.Passagem, encerrar = true)
            is VezUiState.Revelado -> esconder()
            VezUiState.Gravando, is VezUiState.Saindo -> Unit
        }
    }

    /**
     * ON_STOP (Home, recentes, tela apagada; nunca girar a tela): no passo do PIN apaga o PIN e volta à identidade, sem
     * aviso (nada foi guardado); na raspadinha e no revelado esconde e volta à Passagem, **sem** apagar o sinal da vez,
     * que é o que faz a Passagem avisar "revelação interrompida" (tela 13). Na identidade nada foi guardado e não há
     * aviso (decisão do tech-lead da W1).
     */
    fun aoParar() {
        when (_estado.value) {
            is VezUiState.Revelado -> sair(destinoDaUltima(), encerrar = false)
            is VezUiState.CriandoPin -> voltarParaAIdentidade()
            is VezUiState.Saindo -> Unit
            else -> sair(DestinoDaVez.Passagem, encerrar = false)
        }
    }

    private fun voltarParaAIdentidade() {
        limparOPin()
        _estado.value = VezUiState.Confirmando(nomeDeQuemRevela)
    }

    private fun destinoDaUltima(): DestinoDaVez = if (ultimaPendente) DestinoDaVez.Fim else DestinoDaVez.Passagem

    /** Apaga o texto do campo e descarta a credencial pendente (cancelando o hash que ainda corre). */
    private fun limparOPin() {
        credencial?.cancel()
        credencial = null
        comPin = false
        pin.clearText()
    }

    /**
     * Tira o nome e o PIN do estado **agora** e só então manda a navegação. Quando [encerrar], o sinal da vez é apagado
     * antes de sair (a Passagem não pisca o aviso), no escopo da aplicação para a gravação terminar mesmo se este
     * ViewModel for limpo no meio.
     */
    private fun sair(destino: DestinoDaVez, encerrar: Boolean) {
        limparOPin()
        _estado.value = VezUiState.Saindo(daRaspadinha = _estado.value.naRaspadinha)
        viewModelScope.launch {
            if (encerrar) {
                escopoDaAplicacao.async { casos.encerrarVez(grupoId, participanteId) }.await()
            }
            _saidas.send(destino)
        }
    }

    override fun onCleared() {
        limparOPin()
        _estado.value = VezUiState.Saindo(daRaspadinha = _estado.value.naRaspadinha)
        _saidas.close()
    }
}
