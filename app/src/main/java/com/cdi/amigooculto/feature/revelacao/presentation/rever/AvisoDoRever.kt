package com.cdi.amigooculto.feature.revelacao.presentation.rever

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
