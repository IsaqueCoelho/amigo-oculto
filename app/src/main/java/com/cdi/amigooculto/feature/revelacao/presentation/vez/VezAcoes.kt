package com.cdi.amigooculto.feature.revelacao.presentation.vez

/** O que a vez pede ao ViewModel. */
class VezAcoes(
    val aoVoltar: () -> Unit,
    val aoConfirmar: () -> Unit,
    val aoPrimeiroToque: () -> Unit,
    val aoEsconder: () -> Unit,
)
