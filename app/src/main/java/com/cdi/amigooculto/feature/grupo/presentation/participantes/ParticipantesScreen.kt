package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoDialog
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarHost
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.rememberAmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.templates.TemplateOrla
import com.cdi.amigooculto.feature.grupo.presentation.plural

/**
 * Tudo o que a tela Grupo pode pedir. As ações de dados vão ao [ParticipantesViewModel]; [aoVoltar] e
 * [aoAbrirPassagem] são navegação (o grafo e o `AppNavHost` as traduzem em rota).
 */
@Suppress("LongParameterList") // TASK-013: uma ação por botão da tela; o agrupamento seria só indireção.
class ParticipantesAcoes(
    val aoVoltar: () -> Unit,
    val aoAbrirPassagem: () -> Unit,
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
)

/**
 * Liga o [ParticipantesViewModel] à tela: abre a passagem quando o sorteio dá certo, mostra o snackbar "Ana saiu do
 * grupo." com "Desfazer" (10 s) e sai se o grupo deixou de existir.
 */
@Composable
fun ParticipantesRoute(
    viewModel: ParticipantesViewModel,
    aoVoltar: () -> Unit,
    aoAbrirPassagem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = rememberAmigoSnackbarState()
    val recursos = LocalResources.current
    LaunchedEffect(estado.naoEncontrado) { if (estado.naoEncontrado) aoVoltar() }
    LaunchedEffect(estado.abrirPassagem) {
        if (estado.abrirPassagem) {
            aoAbrirPassagem()
            viewModel.passagemAberta()
        }
    }
    LaunchedEffect(estado.remocao?.serial) {
        val remocao = estado.remocao ?: return@LaunchedEffect
        val mensagem = recursos.getString(R.string.grupo_saiu_do_grupo, remocao.participante.nome)
        val resultado = snackbar.mostrar(mensagem, recursos.getString(R.string.grupo_acao_desfazer))
        if (resultado == SnackbarResult.ActionPerformed) {
            viewModel.desfazerRemocao()
        } else {
            viewModel.remocaoEncerrada(remocao.serial)
        }
    }
    val acoes = ParticipantesAcoes(
        aoVoltar = aoVoltar,
        aoAbrirPassagem = aoAbrirPassagem,
        aoMudarCampo = viewModel::mudarCampo,
        aoAdicionar = viewModel::adicionar,
        aoEditar = viewModel::editar,
        aoRemover = viewModel::remover,
        aoTentarDeNovo = viewModel::tentarDeNovo,
        aoPedirSorteio = viewModel::pedirSorteio,
        aoCancelarSorteio = viewModel::cancelarSorteio,
        aoConfirmarSorteio = viewModel::confirmarSorteio,
        aoFecharFalhaDoSorteio = viewModel::fecharFalhaDoSorteio,
        aoMudarEdicao = viewModel::mudarEdicao,
        aoSalvarEdicao = viewModel::salvarEdicao,
        aoCancelarEdicao = viewModel::cancelarEdicao,
    )
    ParticipantesScreen(estado = estado, snackbar = snackbar, acoes = acoes, modifier = modifier)
}

/**
 * Tela 3, "Grupo" (template Orla): Montando (campo, lista e "Sortear"), Sorteado (lista travada A→Z e "Começar/
 * Continuar a passagem") e Concluído (sem ação). Antes de o grupo chegar, nada é desenhado.
 */
@Composable
fun ParticipantesScreen(
    estado: ParticipantesUiState,
    snackbar: AmigoSnackbarState,
    acoes: ParticipantesAcoes,
    modifier: Modifier = Modifier,
) {
    if (estado.carregando || estado.naoEncontrado) {
        Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    TemplateOrla(
        titulo = estado.nomeDoGrupo,
        modifier = modifier,
        aoNavegar = acoes.aoVoltar,
        rodape = if (estado.etapa == EtapaDoGrupo.Concluido) null else ({ RodapeDoGrupo(estado, snackbar, acoes) }),
    ) {
        if (estado.etapa == EtapaDoGrupo.Montando) Montagem(estado, acoes) else GrupoSorteado(estado)
    }
    DialogosDoSorteio(estado, acoes)
    estado.edicao?.let { EditarNomeSheet(edicao = it, acoes = acoes) }
}

@Composable
private fun RodapeDoGrupo(estado: ParticipantesUiState, snackbar: AmigoSnackbarState, acoes: ParticipantesAcoes) {
    Column {
        if (estado.etapa == EtapaDoGrupo.Montando) {
            AmigoSnackbarHost(snackbar)
            AmigoButton(
                texto = stringResource(R.string.grupo_sortear),
                onClick = acoes.aoPedirSorteio,
                icone = AmigoIcons.Shuffle,
                enabled = estado.faltam == 0,
                motivoDesabilitado = LocalResources.current.plural(
                    R.plurals.grupo_faltam_para_sortear,
                    estado.faltam,
                    estado.faltam,
                ),
                carregando = estado.sorteando,
                rotuloCarregando = stringResource(R.string.grupo_sorteando),
            )
        } else {
            val comecou = estado.revelaram > 0
            AmigoButton(
                texto = stringResource(
                    if (comecou) R.string.grupo_continuar_passagem else R.string.grupo_comecar_passagem,
                ),
                onClick = acoes.aoAbrirPassagem,
            )
        }
    }
}

/** Os diálogos "Sortear agora?" (confirmar) e "Não deu para sortear" (falha): nenhum mostra par. */
@Composable
private fun DialogosDoSorteio(estado: ParticipantesUiState, acoes: ParticipantesAcoes) {
    if (estado.confirmarSorteio) {
        val corpo = stringResource(R.string.grupo_sortear_corpo, estado.total) + " " +
            stringResource(R.string.grupo_sortear_corpo_w1)
        AmigoDialog(
            titulo = stringResource(R.string.grupo_sortear_titulo),
            corpo = corpo,
            rotuloConfirmar = stringResource(R.string.grupo_sortear),
            aoConfirmar = acoes.aoConfirmarSorteio,
            rotuloCancelar = stringResource(R.string.grupo_sortear_revisar),
            aoCancelar = acoes.aoCancelarSorteio,
            icone = AmigoIcons.Shuffle,
        )
    }
    estado.motivoDaFalhaDoSorteio?.let { motivo ->
        AmigoDialog(
            titulo = stringResource(R.string.grupo_falha_titulo),
            corpo = motivo,
            rotuloConfirmar = stringResource(R.string.grupo_acao_entendi),
            aoConfirmar = acoes.aoFecharFalhaDoSorteio,
            rotuloCancelar = null,
            aoCancelar = acoes.aoFecharFalhaDoSorteio,
            icone = AmigoIcons.Info,
        )
    }
}
