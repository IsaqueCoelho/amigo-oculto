package com.cdi.amigooculto.feature.revelacao.presentation.vez

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Immutable

/** Para onde a vez leva quando termina: a Passagem, ou o Fim se quem revelou era a última pessoa. */
enum class DestinoDaVez { Passagem, Fim }

/**
 * Os estados do destino único `Vez` (ADR-14). Confirmar, o PIN e a Raspadinha da spec são estados, não rotas:
 * [Confirmando] (tela 8, passo 1, sem segredo e fora da `TelaSegura`) → [CriandoPin] (tela 8, passo 2, o PIN só em
 * memória) → [Raspadinha] → [Gravando] → [Revelado] (+ [FalhaAoGravar]), e [Saindo] quando a vez acabou e só falta a
 * navegação. O nome sorteado só existe em [Revelado], e o [toString] de todo estado é redigido (T6): este tipo vai
 * parar em log, em relatório de teste e em mensagem de exceção. Nada aqui é salvável (`SigiloDaRevelacaoTest`).
 */
@Immutable
sealed interface VezUiState {
    /** A vez ainda está lendo o grupo: nada é mostrado. */
    data object Carregando : VezUiState {
        override fun toString(): String = "VezUiState.Carregando"
    }

    /** "Passe o celular para [nome]": o nome de **quem** revela, público. Nenhum segredo existe ainda. */
    data class Confirmando(val nome: String) : VezUiState {
        override fun toString(): String = "VezUiState.Confirmando(redigido)"
    }

    /**
     * O passo "Crie um PIN" (tela 8, passo 2): [pin] é o `TextFieldState` criado no ViewModel e o **único** lugar
     * onde o PIN em claro vive (T22); [mostrar] só troca o desenho das casas. Daqui em diante a vez fica dentro da
     * `TelaSegura`.
     */
    data class CriandoPin(val nome: String, val pin: TextFieldState, val mostrar: Boolean = false) : VezUiState {
        override fun toString(): String = "VezUiState.CriandoPin(redigido)"
    }

    /** A película inteira, em repouso: o nome ainda não existe na memória. */
    data object Raspadinha : VezUiState {
        override fun toString(): String = "VezUiState.Raspadinha"
    }

    /** O 1º toque foi entregue e a revelação está sendo gravada: a película não apaga e o nome ainda não existe. */
    data object Gravando : VezUiState {
        override fun toString(): String = "VezUiState.Gravando"
    }

    /** Gravado: o único estado que carrega o nome sorteado ([amigo]). [comPin] diz que a pessoa selou um PIN. */
    data class Revelado(val amigo: String, val comPin: Boolean = false) : VezUiState {
        override fun toString(): String = "VezUiState.Revelado(redigido)"
    }

    /** A gravação falhou: o nome nunca apareceu, a pessoa segue pendente e nenhum PIN foi guardado. */
    data object FalhaAoGravar : VezUiState {
        override fun toString(): String = "VezUiState.FalhaAoGravar"
    }

    /**
     * A vez acabou (Esconder, Voltar, ON_STOP, "já revelou"): sem nome e sem cartão, só falta a navegação.
     * [daRaspadinha] diz que a tela estava na `TelaSegura`, que então só solta a proteção quando a tela sair.
     */
    data class Saindo(val daRaspadinha: Boolean) : VezUiState {
        override fun toString(): String = "VezUiState.Saindo"
    }
}

/** A raspadinha está na tela (da película em repouso ao nome revelado): a vez fica dentro da `TelaSegura`. */
internal val VezUiState.naRaspadinha: Boolean
    get() = when (this) {
        VezUiState.Raspadinha, VezUiState.Gravando, VezUiState.FalhaAoGravar, is VezUiState.Revelado -> true
        is VezUiState.Saindo -> daRaspadinha
        VezUiState.Carregando, is VezUiState.Confirmando, is VezUiState.CriandoPin -> false
    }

/** A vez está na `TelaSegura`: do passo "Crie um PIN" até sair do revelado. */
internal val VezUiState.naTelaSegura: Boolean
    get() = naRaspadinha || this is VezUiState.CriandoPin
