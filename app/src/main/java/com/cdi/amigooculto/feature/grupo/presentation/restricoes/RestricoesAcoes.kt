package com.cdi.amigooculto.feature.grupo.presentation.restricoes

import com.cdi.amigooculto.feature.grupo.presentation.DuplaUi

/**
 * Tudo o que a tela 5 pode pedir. As ações de dados vão ao [RestricoesViewModel]; [aoVoltar] é navegação (o grafo a
 * traduz em rota).
 */
@Suppress("LongParameterList") // TASK-016: uma ação por botão da tela; o agrupamento seria só indireção.
class RestricoesAcoes(
    val aoVoltar: () -> Unit,
    val aoMarcar: () -> Unit,
    val aoDesmarcar: (DuplaUi) -> Unit,
    val aoAlternarPessoa: (pessoaId: String) -> Unit,
    val aoSalvarDupla: () -> Unit,
    val aoCancelarEscolha: () -> Unit,
    val aoTentarDeNovo: () -> Unit,
)
