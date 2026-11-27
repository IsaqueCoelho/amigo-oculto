package com.cdi.amigooculto.feature.grupo.presentation.restricoes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoArteDoVazio
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIconButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoListItem
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarHost
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.EmptyState
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.componentes.rememberAmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.templates.TemplateOrla
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.grupo.presentation.DuplaUi
import com.cdi.amigooculto.feature.grupo.presentation.participantes.entradaDoItem
import com.cdi.amigooculto.feature.grupo.presentation.textoDaDupla

/**
 * Liga o [RestricoesViewModel] à tela 5: mostra o snackbar "Ana e Beto podem se tirar de novo." com "Desfazer" (10 s)
 * e sai se o grupo deixou de existir. Voltar leva ao Grupo: tudo já está gravado.
 */
@Composable
fun RestricoesRoute(viewModel: RestricoesViewModel, aoVoltar: () -> Unit, modifier: Modifier = Modifier) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = rememberAmigoSnackbarState()
    val recursos = LocalResources.current
    LaunchedEffect(estado.naoEncontrado) { if (estado.naoEncontrado) aoVoltar() }
    LaunchedEffect(estado.desmarcada?.serial) {
        val desmarcada = estado.desmarcada ?: return@LaunchedEffect
        val mensagem = recursos.getString(
            R.string.grupo_restricoes_desmarcada,
            desmarcada.dupla.primeira,
            desmarcada.dupla.segunda,
        )
        val resultado = snackbar.mostrar(mensagem, recursos.getString(R.string.grupo_acao_desfazer))
        if (resultado == SnackbarResult.ActionPerformed) {
            viewModel.desfazerDesmarcar()
        } else {
            viewModel.desmarcadaEncerrada(desmarcada.serial)
        }
    }
    val acoes = RestricoesAcoes(
        aoVoltar = aoVoltar,
        aoMarcar = viewModel::abrirEscolha,
        aoDesmarcar = viewModel::desmarcar,
        aoAlternarPessoa = viewModel::alternar,
        aoSalvarDupla = viewModel::salvarDupla,
        aoCancelarEscolha = viewModel::cancelarEscolha,
        aoTentarDeNovo = viewModel::tentarDeNovo,
    )
    RestricoesScreen(estado = estado, snackbar = snackbar, acoes = acoes, modifier = modifier)
}

/**
 * Tela 5, "Quem não se tira" (template Orla): a introdução, o aviso quando as duplas travam o sorteio, a lista de
 * duplas (ou o estado vazio) e o rodapé "Marcar duas pessoas", que abre a sheet. Depois do sorteio
 * ([RestricoesUiState.somenteLeitura]) é só a lista: sem rodapé, sem `close` e sem sheet.
 */
@Composable
fun RestricoesScreen(
    estado: RestricoesUiState,
    snackbar: AmigoSnackbarState,
    acoes: RestricoesAcoes,
    modifier: Modifier = Modifier,
) {
    if (estado.carregando || estado.naoEncontrado) {
        Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    TemplateOrla(
        titulo = stringResource(R.string.grupo_restricoes_titulo),
        modifier = modifier,
        aoNavegar = acoes.aoVoltar,
        rodape = if (estado.somenteLeitura) null else ({ RodapeDasRestricoes(estado, snackbar, acoes) }),
    ) {
        ConteudoDasRestricoes(estado, acoes)
    }
    if (!estado.somenteLeitura) {
        estado.escolha?.let { EscolherDuplaSheet(estado = estado, escolha = it, acoes = acoes) }
    }
}

@Composable
private fun RodapeDasRestricoes(estado: RestricoesUiState, snackbar: AmigoSnackbarState, acoes: RestricoesAcoes) {
    Column {
        AmigoSnackbarHost(snackbar)
        AmigoButton(
            texto = stringResource(R.string.grupo_restricoes_marcar),
            onClick = acoes.aoMarcar,
            icone = AmigoIcons.Add,
            enabled = estado.podeMarcar,
            motivoDesabilitado = stringResource(R.string.grupo_restricoes_poucos),
        )
    }
}

@Composable
private fun ColumnScope.ConteudoDasRestricoes(estado: RestricoesUiState, acoes: RestricoesAcoes) {
    val introducao = when {
        estado.somenteLeitura -> R.string.grupo_restricoes_somente_leitura
        estado.poucos -> R.string.grupo_restricoes_poucos
        else -> R.string.grupo_restricoes_intro
    }
    Text(
        text = stringResource(introducao),
        modifier = Modifier.padding(bottom = AmigoTheme.spacing.s2),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        style = MaterialTheme.typography.bodyMedium,
    )
    if (estado.falhaAoSalvar) {
        InlineBanner(
            tom = AmigoBannerTom.Erro,
            texto = stringResource(R.string.grupo_banner_falha_ao_salvar),
            acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_tentar_de_novo), acoes.aoTentarDeNovo),
            anunciar = true,
        )
    }
    estado.motivoDoImpossivel?.let { motivo ->
        InlineBanner(
            tom = AmigoBannerTom.Aviso,
            texto = motivo,
            destaque = stringResource(R.string.grupo_restricoes_aviso),
            anunciar = true,
        )
    }
    if (estado.duplas.isEmpty()) {
        EmptyState(
            arte = { AmigoArteDoVazio(it) },
            titulo = stringResource(R.string.grupo_restricoes_vazio_titulo),
            corpo = stringResource(
                if (estado.somenteLeitura) {
                    R.string.grupo_restricoes_somente_leitura_vazio
                } else {
                    R.string.grupo_restricoes_vazio_corpo
                },
            ),
        )
    } else {
        estado.duplas.forEach { dupla ->
            key(dupla.chave) {
                ItemDeDupla(
                    dupla = dupla,
                    entra = dupla.ids == estado.recemMarcada,
                    somenteLeitura = estado.somenteLeitura,
                    aoDesmarcar = { acoes.aoDesmarcar(dupla) },
                )
            }
        }
    }
}

/**
 * Uma dupla: líder `block`, "Ana e Beto" (A→Z), apoio "não se tiram" e o `close` "Desmarcar Ana e Beto" no final
 * (só fora do modo leitura). A dupla recém-marcada entra com o destaque do item novo (fade + desce 8 dp).
 */
@Composable
private fun ItemDeDupla(dupla: DuplaUi, entra: Boolean, somenteLeitura: Boolean, aoDesmarcar: () -> Unit) {
    val recursos = LocalResources.current
    val visibilidade = remember { MutableTransitionState(!entra) }
    visibilidade.targetState = true
    AnimatedVisibility(visibleState = visibilidade, enter = entradaDoItem()) {
        AmigoListItem(
            titulo = recursos.textoDaDupla(dupla),
            apoio = stringResource(R.string.grupo_restricoes_dupla_apoio),
            lider = { AmigoIcon(AmigoIcons.Block, contentDescription = null) },
            final = if (somenteLeitura) {
                null
            } else {
                {
                    AmigoIconButton(
                        icone = AmigoIcons.Close,
                        contentDescription = stringResource(
                            R.string.grupo_restricoes_desmarcar,
                            dupla.primeira,
                            dupla.segunda,
                        ),
                        onClick = aoDesmarcar,
                    )
                }
            },
        )
    }
}
