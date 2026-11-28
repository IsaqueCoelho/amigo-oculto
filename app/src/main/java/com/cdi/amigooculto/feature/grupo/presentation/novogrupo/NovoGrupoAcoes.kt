package com.cdi.amigooculto.feature.grupo.presentation.novogrupo

import java.time.LocalDate

/**
 * Tudo o que a tela "Novo grupo · Editar grupo" pode pedir. As ações de dados vão ao [NovoGrupoViewModel]; [aoFechar]
 * é o ✕ (que pergunta antes de descartar) e [aoDescartar], a saída sem guardar.
 */
@Suppress("LongParameterList") // TASK-017: uma ação por campo e por botão da tela; o agrupamento seria só indireção.
class NovoGrupoAcoes(
    val aoMudarNome: (String) -> Unit,
    val aoSairDoNome: () -> Unit,
    val aoAbrirSeletorDeData: () -> Unit,
    val aoEscolherData: (LocalDate) -> Unit,
    val aoFecharSeletorDeData: () -> Unit,
    val aoTirarData: () -> Unit,
    val aoMudarLocal: (String) -> Unit,
    val aoMudarValor: (String) -> Unit,
    val aoSairDoValor: () -> Unit,
    val aoSalvar: () -> Unit,
    val aoFechar: () -> Unit,
    val aoContinuarEditando: () -> Unit,
    val aoDescartar: () -> Unit,
)
