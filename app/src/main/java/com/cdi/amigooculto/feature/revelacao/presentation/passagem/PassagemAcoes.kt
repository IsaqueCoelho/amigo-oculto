package com.cdi.amigooculto.feature.revelacao.presentation.passagem

/**
 * O que a Passagem pede à navegação e ao ViewModel. [aoRever] abre o Rever de quem já revelou e criou PIN
 * ("Revelou · rever com PIN"); o item de quem não criou PIN não é tocável.
 */
class PassagemAcoes(
    val aoVoltar: () -> Unit,
    val aoEscolher: (participanteId: String) -> Unit,
    val aoDispensarAviso: () -> Unit,
    val aoAcenderLetreiro: () -> Unit = {},
    val aoRever: (participanteId: String) -> Unit = {},
)
