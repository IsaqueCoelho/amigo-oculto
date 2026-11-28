package com.cdi.amigooculto.feature.revelacao.presentation.rever

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Immutable

/**
 * Para onde o Rever leva quando acaba: sempre à origem (a Passagem ou o Grupo, quem o abriu), nunca com dado secreto.
 * [OrigemComRecado] é a saída de uma rota velha (o sorteio foi refeito ou a pessoa não tem PIN): a origem mostra
 * "Os PINs deixaram de valer com o novo sorteio.".
 */
enum class SaidaDoRever { Origem, OrigemComRecado }

/** A linha de apoio e o aviso do campo quando a pessoa digita (tela 15); nenhum carrega o PIN. */
sealed interface AvisoDoRever {
    /** Nada de novo: "O PIN que você criou na sua vez.". */
    data object Nenhum : AvisoDoRever

    /** O PIN não conferiu: "PIN incorreto. Faltam [restantes] tentativas." (conta só até o próximo bloqueio). */
    data class Errado(val restantes: Int) : AvisoDoRever

    /** A espera do bloqueio acabou: "Pode tentar de novo." (anunciado; o teclado abre no toque). */
    data object PodeTentarDeNovo : AvisoDoRever

    /** Não deu para conferir (gravação): banner de erro, o campo limpo e nenhum nome. */
    data object FalhaAoConferir : AvisoDoRever
}

/**
 * Os estados do destino `Rever(grupoId, participanteId)` (ADR-14): [DigitandoPin] → [Verificando] → [Revisto] |
 * [Bloqueado]. O nome sorteado só existe em [Revisto], e só depois de o acerto estar gravado; o PIN em claro vive só no
 * `TextFieldState` [pin] criado no ViewModel (T22). O [toString] de todo estado é redigido (T6): este tipo vai parar em
 * log e em relatório de teste. Nada aqui é salvável (`SigiloDaRevelacaoTest`).
 */
@Immutable
sealed interface ReverUiState {
    /** A conferência do estado do rever (livre, bloqueado, sem PIN) ainda está lendo o grupo: nada é mostrado. */
    data object Carregando : ReverUiState {
        override fun toString(): String = "ReverUiState.Carregando"
    }

    /** O campo ativo. [nome] é o de quem revê (público). [tremor] sobe a cada erro para as casas tremerem. */
    data class DigitandoPin(
        val nome: String,
        val pin: TextFieldState,
        val aviso: AvisoDoRever = AvisoDoRever.Nenhum,
        val tremor: Int = 0,
    ) : ReverUiState {
        override fun toString(): String = "ReverUiState.DigitandoPin(redigido)"
    }

    /** O 4º número foi digitado e o hash está conferindo: campo e "Esqueci o PIN" desabilitados ("Conferindo…"). */
    data class Verificando(val nome: String, val pin: TextFieldState) : ReverUiState {
        override fun toString(): String = "ReverUiState.Verificando(redigido)"
    }

    /**
     * Muitas tentativas: campo desabilitado e a espera restante ([restanteMs], do relógio monotônico) contada a cada
     * segundo. [rodada] distingue um bloqueio do outro (o anúncio acontece uma vez por bloqueio, não a cada segundo).
     */
    data class Bloqueado(
        val nome: String,
        val pin: TextFieldState,
        val restanteMs: Long,
        val rodada: Int,
    ) : ReverUiState {
        override fun toString(): String = "ReverUiState.Bloqueado(redigido)"
    }

    /** O PIN conferiu e o acerto foi gravado: o único estado que carrega o nome sorteado ([amigo]). */
    data class Revisto(val nome: String, val amigo: String) : ReverUiState {
        override fun toString(): String = "ReverUiState.Revisto(redigido)"
    }

    /** O Rever acabou (Esconder, Voltar, ON_STOP, rota velha): sem nome, sem PIN, só falta a navegação. */
    data object Saindo : ReverUiState {
        override fun toString(): String = "ReverUiState.Saindo"
    }
}
