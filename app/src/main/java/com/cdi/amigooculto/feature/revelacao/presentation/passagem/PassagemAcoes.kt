package com.cdi.amigooculto.feature.revelacao.presentation.passagem

/** O que a Passagem pede à navegação e ao ViewModel. */
class PassagemAcoes(
    val aoVoltar: () -> Unit,
    val aoEscolher: (participanteId: String) -> Unit,
    val aoDispensarAviso: () -> Unit,
    val aoAcenderLetreiro: () -> Unit = {},
)
