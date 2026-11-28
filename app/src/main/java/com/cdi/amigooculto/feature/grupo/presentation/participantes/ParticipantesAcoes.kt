package com.cdi.amigooculto.feature.grupo.presentation.participantes

/**
 * Tudo o que a tela Grupo pode pedir. As ações de dados vão ao [ParticipantesViewModel]; [aoVoltar] e
 * [aoAbrirPassagem] são navegação (o grafo e o `AppNavHost` as traduzem em rota). [aoAbrirRestricoes] abre "Quem não se
 * tira" (a linha da tela); [aoAjustarRestricoes] é o "Ajustar restrições" do diálogo "Não deu para sortear";
 * [aoRever] abre o Rever de quem revelou e criou PIN ("Revelou · rever com PIN"); o Grupo só entrega o id. Apagar o
 * grupo é pelo ⋮: pedir abre o diálogo "Apagar o grupo?", cancelar o fecha e confirmar apaga de verdade (RN11).
 */
@Suppress("LongParameterList") // TASK-013: uma ação por botão da tela; o agrupamento seria só indireção.
class ParticipantesAcoes(
    val aoVoltar: () -> Unit,
    val aoAbrirPassagem: () -> Unit,
    val aoEditarGrupo: () -> Unit,
    val aoMudarCampo: (String) -> Unit,
    val aoAdicionar: () -> Unit,
    val aoEditar: (participanteId: String) -> Unit,
    val aoRemover: (participanteId: String) -> Unit,
    val aoTentarDeNovo: () -> Unit,
    val aoPedirSorteio: () -> Unit,
    val aoCancelarSorteio: () -> Unit,
    val aoConfirmarSorteio: () -> Unit,
    val aoFecharFalhaDoSorteio: () -> Unit,
    val aoMudarEdicao: (String) -> Unit,
    val aoSalvarEdicao: () -> Unit,
    val aoCancelarEdicao: () -> Unit,
    val aoAbrirRestricoes: () -> Unit,
    val aoAjustarRestricoes: () -> Unit,
    val aoPedirApagar: () -> Unit,
    val aoCancelarApagar: () -> Unit,
    val aoConfirmarApagar: () -> Unit,
    val aoRever: (participanteId: String) -> Unit,
)
