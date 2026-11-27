package com.cdi.amigooculto.feature.revelacao.presentation.vez

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.revelacao.domain.AmigoRevelado
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.DadosDaVez
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
import kotlinx.coroutines.CoroutineScope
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
)

/**
 * O destino único `Vez(grupoId, participanteId)` (ADR-14): Confirmando → Raspadinha → Gravando → Revelado
 * (+ FalhaAoGravar). É o **único** portador do nome sorteado, só em memória e só depois de gravado (ADR-7):
 *
 * - o 1º toque chama `RevelarAmigo` uma única vez (dois toques seguidos chamam uma), e um `JaRevelado` tardio nunca
 *   apaga o nome já mostrado;
 * - "Esconder e passar", Voltar e ON_STOP tiram o nome do estado **antes** de qualquer navegação (o estado vira
 *   [VezUiState.Saindo] na mesma chamada) e [onCleared] o limpa também; o evento de saída só sai depois, e quem apaga o
 *   sinal da vez ([EncerrarVez]) roda no [escopoDaAplicacao], que sobrevive a este ViewModel;
 * - girar a tela mantém o ViewModel (e o nome); processo morto não restaura nada: um destino novo vê "já revelou" e sai
 *   para a Passagem com o recado.
 *
 * O nome nunca vai a `SavedStateHandle`, `rememberSaveable`, rota, log, notificação nem área de transferência.
 */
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

    private var ultimaPendente = false

    init {
        viewModelScope.launch { carregar() }
    }

    private suspend fun carregar() {
        when (val dados = casos.obterVez(grupoId, participanteId)) {
            is DadosDaVez.Pronta -> {
                ultimaPendente = dados.ultimaPendente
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

    /** "Sou eu, revelar": entra na raspadinha e deixa o sinal da vez (se o app sair da frente, a Passagem avisa). */
    fun confirmar() {
        if (_estado.value !is VezUiState.Confirmando) return
        _estado.value = VezUiState.Raspadinha
        escopoDaAplicacao.launch { casos.iniciarVez(grupoId, participanteId) }
    }

    /**
     * O 1º toque na película, "Revelar sem raspar" ou a ação "Revelar" (também "Tentar de novo"): chama `RevelarAmigo`
     * uma única vez. Toques repetidos enquanto grava, ou depois de revelado, não chamam de novo.
     */
    fun aoPrimeiroToque() {
        val atual = _estado.value
        if (atual != VezUiState.Raspadinha && atual != VezUiState.FalhaAoGravar) return
        _estado.value = VezUiState.Gravando
        viewModelScope.launch { aoReceber(casos.revelarAmigo(grupoId, participanteId)) }
    }

    /** O resultado de `RevelarAmigo`: o nome só entra no estado se a vez ainda está esperando por ele. */
    internal fun aoReceber(resultado: ResultadoGrupo<AmigoRevelado>) {
        // Em qualquer outro estado (já revelado, já saiu) uma resposta tardia, `JaRevelado` inclusive, não muda nada.
        if (_estado.value != VezUiState.Gravando) return
        when (resultado) {
            is ResultadoGrupo.Ok -> _estado.value = VezUiState.Revelado(resultado.valor.nome)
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
     * sistema em cada ponto*): na confirmação e na raspadinha antes do 1º toque sai sem revelar e a pessoa segue
     * pendente; depois do 1º toque é o mesmo que [esconder]; enquanto grava, nada acontece.
     */
    fun voltar() {
        when (_estado.value) {
            VezUiState.Carregando, is VezUiState.Confirmando -> sair(DestinoDaVez.Passagem, encerrar = false)
            VezUiState.Raspadinha, VezUiState.FalhaAoGravar -> sair(DestinoDaVez.Passagem, encerrar = true)
            is VezUiState.Revelado -> esconder()
            VezUiState.Gravando, is VezUiState.Saindo -> Unit
        }
    }

    /**
     * ON_STOP (Home, recentes, tela apagada; nunca girar a tela): esconde e volta à Passagem, **sem** apagar o sinal da
     * vez, que é o que faz a Passagem avisar "revelação interrompida" (tela 13). Na confirmação nada foi guardado e não
     * há aviso (decisão do tech-lead da W1).
     */
    fun aoParar() {
        when (_estado.value) {
            is VezUiState.Revelado -> sair(destinoDaUltima(), encerrar = false)
            is VezUiState.Saindo -> Unit
            else -> sair(DestinoDaVez.Passagem, encerrar = false)
        }
    }

    private fun destinoDaUltima(): DestinoDaVez = if (ultimaPendente) DestinoDaVez.Fim else DestinoDaVez.Passagem

    /**
     * Tira o nome do estado **agora** e só então manda a navegação. Quando [encerrar], o sinal da vez é apagado antes
     * de sair (a Passagem não pisca o aviso), no escopo da aplicação para a gravação terminar mesmo se este ViewModel
     * for limpo no meio.
     */
    private fun sair(destino: DestinoDaVez, encerrar: Boolean) {
        _estado.value = VezUiState.Saindo(daRaspadinha = _estado.value.naRaspadinha)
        viewModelScope.launch {
            if (encerrar) {
                escopoDaAplicacao.async { casos.encerrarVez(grupoId, participanteId) }.await()
            }
            _saidas.send(destino)
        }
    }

    override fun onCleared() {
        _estado.value = VezUiState.Saindo(daRaspadinha = _estado.value.naRaspadinha)
        _saidas.close()
    }
}
