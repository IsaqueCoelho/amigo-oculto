package com.cdi.amigooculto.feature.grupo.domain

/**
 * O que a função passada a [GrupoRepository.alterar] decide, sobre o [GrupoCompleto] que recebeu: [Aplicar] grava
 * [Aplicar.novo] e devolve [Aplicar.retorno] a quem chamou; [Recusar] não grava nada e devolve o [ErroGrupo].
 */
sealed interface Alteracao<out R> {
    data class Aplicar<out R>(val novo: GrupoCompleto, val retorno: R) : Alteracao<R>

    data class Recusar(val erro: ErroGrupo) : Alteracao<Nothing>
}

/** O resultado de uma operação do grupo: o valor ou o [ErroGrupo]. Nunca uma exceção. */
sealed interface ResultadoGrupo<out R> {
    data class Ok<out R>(val valor: R) : ResultadoGrupo<R>

    data class Erro(val erro: ErroGrupo) : ResultadoGrupo<Nothing>
}
