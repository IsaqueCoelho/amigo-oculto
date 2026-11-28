package com.cdi.amigooculto.feature.revelacao.presentation.vez

/**
 * O que a vez pede ao ViewModel. [aoConfirmar] é o "Sou eu" (passo 1 → passo 2); [aoRevelarComPin] e [aoPular] saem do
 * passo "Crie um PIN" para a raspadinha; [aoMostrarPin] liga e desliga "Mostrar PIN".
 */
@Suppress("LongParameterList") // TASK-023: uma ação por botão da vez (identidade, passo do PIN e raspadinha).
class VezAcoes(
    val aoVoltar: () -> Unit,
    val aoConfirmar: () -> Unit,
    val aoPrimeiroToque: () -> Unit,
    val aoEsconder: () -> Unit,
    val aoRevelarComPin: () -> Unit = {},
    val aoPular: () -> Unit = {},
    val aoMostrarPin: (Boolean) -> Unit = {},
)
