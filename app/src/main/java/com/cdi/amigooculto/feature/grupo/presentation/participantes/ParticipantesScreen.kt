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
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.snapshotFlow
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
import com.cdi.amigooculto.core.designsystem.componentes.ItemDoMenu
import com.cdi.amigooculto.core.designsystem.componentes.OverflowMenu
import com.cdi.amigooculto.core.designsystem.componentes.rememberAmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.templates.TemplateOrla
import com.cdi.amigooculto.feature.grupo.presentation.nomesPorExtenso
import com.cdi.amigooculto.feature.grupo.presentation.textoDePendentes
import com.cdi.amigooculto.feature.grupo.presentation.textoDoSorteio
import kotlinx.coroutines.flow.filter

/**
 * Liga o [ParticipantesViewModel] à tela: abre a passagem quando o sorteio dá certo, mostra o snackbar "Ana saiu do
 * grupo." com "Desfazer" (10 s) e sai se o grupo deixou de existir.
 */
@Composable
@Suppress("LongParameterList") // TASK-018, TASK-023: uma navegação por saída da tela (passagem, restrições, rever...).
fun ParticipantesRoute(
    viewModel: ParticipantesViewModel,
    aoVoltar: () -> Unit,
    aoAbrirPassagem: () -> Unit,
    aoAbrirRestricoes: () -> Unit,
    aoEditarGrupo: () -> Unit,
    aoApagado: (nomeDoGrupo: String) -> Unit,
    aoRever: (participanteId: String) -> Unit,
    modifier: Modifier = Modifier,
    pinsPerderamOValor: Boolean = false,
    aoMostrarOAvisoDosPins: () -> Unit = {},
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = rememberAmigoSnackbarState()
    LaunchedEffect(estado.naoEncontrado) { if (estado.naoEncontrado) aoVoltar() }
    LaunchedEffect(estado.grupoApagado) {
        val nome = estado.grupoApagado ?: return@LaunchedEffect
        aoApagado(nome)
        viewModel.apagadoAvisado()
    }
    LaunchedEffect(estado.abrirPassagem) {
        if (estado.abrirPassagem) {
            aoAbrirPassagem()
            viewModel.passagemAberta()
        }
    }
    AvisoDaRemocao(estado.remocao, snackbar, viewModel)
    RecadoDosPins(pinsPerderamOValor, aoMostrarOAvisoDosPins, snackbar)
    val acoes = ParticipantesAcoes(
        aoVoltar = aoVoltar,
        aoAbrirPassagem = aoAbrirPassagem,
        aoEditarGrupo = aoEditarGrupo,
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
        aoAbrirRestricoes = aoAbrirRestricoes,
        aoAjustarRestricoes = {
            viewModel.fecharFalhaDoSorteio()
            aoAbrirRestricoes()
        },
        aoPedirApagar = viewModel::pedirApagar,
        aoCancelarApagar = viewModel::cancelarApagar,
        aoConfirmarApagar = viewModel::confirmarApagar,
        aoRever = aoRever,
        aoPedirRefazer = viewModel::pedirRefazer,
        aoCancelarRefazer = viewModel::cancelarRefazer,
        aoConfirmarRefazer = viewModel::confirmarRefazer,
        aoDispensarSorteioDesfeito = viewModel::dispensarSorteioDesfeito,
    )
    ParticipantesScreen(estado = estado, snackbar = snackbar, acoes = acoes, modifier = modifier)
}

/** O snackbar "Ana saiu do grupo." com "Desfazer": desfaz se tocou, encerra se passou o tempo. */
@Composable
private fun AvisoDaRemocao(
    remocao: RemocaoDesfazivel?,
    snackbar: AmigoSnackbarState,
    viewModel: ParticipantesViewModel,
) {
    val recursos = LocalResources.current
    LaunchedEffect(remocao?.serial) {
        remocao ?: return@LaunchedEffect
        val mensagem = if (remocao.duplasCom.isEmpty()) {
            recursos.getString(R.string.grupo_saiu_do_grupo, remocao.participante.nome)
        } else {
            recursos.getString(
                R.string.grupo_saiu_da_dupla,
                remocao.participante.nome,
                recursos.nomesPorExtenso(remocao.duplasCom),
            )
        }
        val resultado = snackbar.mostrar(mensagem, recursos.getString(R.string.grupo_acao_desfazer))
        if (resultado == SnackbarResult.ActionPerformed) {
            viewModel.desfazerRemocao()
        } else {
            viewModel.remocaoEncerrada(remocao.serial)
        }
    }
}

/** Voltando de um Rever de rota velha: "Os PINs deixaram de valer com o novo sorteio.", uma vez. */
@Composable
private fun RecadoDosPins(perderam: Boolean, aoConsumir: () -> Unit, snackbar: AmigoSnackbarState) {
    val recursos = LocalResources.current
    val recado by rememberUpdatedState(perderam)
    val consumir by rememberUpdatedState(aoConsumir)
    LaunchedEffect(Unit) {
        snapshotFlow { recado }.filter { it }.collect {
            // Consome antes de mostrar: o recado não se repete e consumir não cancela o snackbar.
            consumir()
            snackbar.mostrar(recursos.getString(R.string.grupo_pins_perderam_o_valor))
        }
    }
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
        acoesDaBarra = { OverflowMenu(itens = itensDoMenuDoGrupo(estado, acoes)) },
        rodape = if (estado.etapa == EtapaDoGrupo.Concluido) null else ({ RodapeDoGrupo(estado, snackbar, acoes) }),
    ) {
        ConteudoDoGrupo(estado, acoes)
    }
    DialogosDoSorteio(estado, acoes)
    DialogoDeApagar(estado, acoes)
    DialogoDeRefazer(estado, acoes)
    estado.edicao?.let { EditarNomeSheet(edicao = it, acoes = acoes) }
}

/**
 * Os itens do menu ⋮ da app bar, na ordem da spec: "Editar grupo" · "Refazer sorteio" (só Sorteado e Concluído, TASK-019)
 * · "Apagar grupo" (em `error`).
 */
@Composable
private fun itensDoMenuDoGrupo(estado: ParticipantesUiState, acoes: ParticipantesAcoes): List<ItemDoMenu> {
    val editar = ItemDoMenu(
        rotulo = stringResource(R.string.grupo_editar_grupo),
        icone = AmigoIcons.Edit,
        aoClicar = acoes.aoEditarGrupo,
    )
    val refazer = ItemDoMenu(
        rotulo = stringResource(R.string.grupo_refazer_sorteio),
        icone = AmigoIcons.RestartAlt,
        aoClicar = acoes.aoPedirRefazer,
    )
    val apagar = ItemDoMenu(
        rotulo = stringResource(R.string.grupo_apagar_menu),
        icone = AmigoIcons.Delete,
        aoClicar = acoes.aoPedirApagar,
        destrutivo = true,
    )
    return if (estado.etapa == EtapaDoGrupo.Montando) listOf(editar, apagar) else listOf(editar, refazer, apagar)
}

/**
 * "Apagar o grupo Família 2026?" (tela 12, destrutivo): o corpo diz o que some e que não dá para desfazer, e, se o
 * sorteio já saiu, quantos ainda não revelaram. O foco inicial é o "Cancelar"; o Perigo confirma. Nunca mostra par.
 */
@Composable
internal fun DialogoDeApagar(estado: ParticipantesUiState, acoes: ParticipantesAcoes) {
    if (!estado.confirmarApagar) return
    val corpo = stringResource(R.string.grupo_apagar_corpo)
    AmigoDialog(
        titulo = stringResource(R.string.grupo_apagar_titulo, estado.nomeDoGrupo),
        corpo = if (estado.pendentes > 0) "$corpo ${textoDePendentes(estado.pendentes)}" else corpo,
        rotuloConfirmar = stringResource(R.string.grupo_apagar_confirmar),
        aoConfirmar = acoes.aoConfirmarApagar,
        rotuloCancelar = stringResource(R.string.grupo_acao_cancelar),
        aoCancelar = acoes.aoCancelarApagar,
        destrutivo = true,
    )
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
                enabled = estado.faltam == 0 && !estado.restricoesTravam,
                motivoDesabilitado = motivoDoSortearDesabilitado(estado),
                carregando = estado.sorteando,
                rotuloCarregando = stringResource(R.string.grupo_sorteando),
            )
        } else {
            AmigoSnackbarHost(snackbar)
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
        val corpo = textoDoSorteio(estado.total) + " " +
            stringResource(R.string.grupo_sortear_corpo_refazer)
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
        val comRestricoes = estado.duplas.isNotEmpty()
        AmigoDialog(
            titulo = stringResource(R.string.grupo_falha_titulo),
            corpo = motivo,
            rotuloConfirmar = stringResource(
                if (comRestricoes) R.string.grupo_falha_ajustar else R.string.grupo_acao_entendi,
            ),
            aoConfirmar = if (comRestricoes) acoes.aoAjustarRestricoes else acoes.aoFecharFalhaDoSorteio,
            rotuloCancelar = if (comRestricoes) stringResource(R.string.grupo_falha_fechar) else null,
            aoCancelar = acoes.aoFecharFalhaDoSorteio,
            icone = AmigoIcons.Info,
        )
    }
}
