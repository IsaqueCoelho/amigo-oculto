package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoArteDoVazio
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIconButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextField
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextFieldDefaults
import com.cdi.amigooculto.core.designsystem.componentes.CountChip
import com.cdi.amigooculto.core.designsystem.componentes.EmptyState
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.componentes.PrivacyNote
import com.cdi.amigooculto.core.designsystem.componentes.ProgressCount
import com.cdi.amigooculto.core.designsystem.componentes.animarPosicao
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_NOME
import com.cdi.amigooculto.feature.grupo.presentation.textoDePessoas
import com.cdi.amigooculto.feature.grupo.presentation.textoDoProgresso

/** A mensagem de [ErroDoCampo], com as strings da spec (tela 3, "erros do campo"). */
@Composable
internal fun ErroDoCampo.texto(): String = when (this) {
    ErroDoCampo.Vazio -> stringResource(R.string.grupo_erro_nome_vazio)
    is ErroDoCampo.Repetido -> stringResource(R.string.grupo_erro_nome_repetido, nome)
    ErroDoCampo.Limite -> stringResource(R.string.grupo_erro_limite)
}

/**
 * O cabeçalho "Participantes" com a contagem, anunciada quando muda ("4 pessoas"). Com fonte grande o chip desce para a
 * linha de baixo em vez de espremer a palavra (protótipo: `.sec{flex-wrap:wrap}`).
 */
@Composable
private fun CabecalhoDaLista(total: Int) {
    FlowRow(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s1),
        itemVerticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = stringResource(R.string.grupo_participantes_cabecalho),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
        )
        CountChip(
            texto = textoDePessoas(total),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

/**
 * O corpo da tela Grupo, nas três etapas. Montando: banner de falha, cabeçalho, campo + "Adicionar", nota de
 * privacidade e a lista (ou o estado vazio). Sorteado e Concluído: o bloco de status no topo, o cabeçalho e a lista A→Z
 * só leitura. É um corpo só para a troca Montando → Sorteado animar (spec, tela 3, "Movimento"): o campo e a nota saem
 * em fade `fast`, o bloco de status entra e os itens, que são os mesmos (pela chave), deslizam para a ordem A→Z.
 */
@Composable
internal fun ColumnScope.ConteudoDoGrupo(estado: ParticipantesUiState, acoes: ParticipantesAcoes) {
    val montando = estado.etapa == EtapaDoGrupo.Montando
    val foco = remember { FocusRequester() }
    LaunchedEffect(estado.recemAdicionado, montando) {
        if (montando && estado.recemAdicionado != null) foco.requestFocus()
    }
    val estadoDoStatus = remember { MutableTransitionState(!montando) }
    estadoDoStatus.targetState = !montando
    val estadoDoCampo = remember { MutableTransitionState(montando) }
    estadoDoCampo.targetState = montando
    BannerDoSorteioDesfeito(estado, acoes)
    if (estado.falhaAoSalvar) {
        InlineBanner(
            tom = AmigoBannerTom.Erro,
            texto = stringResource(R.string.grupo_banner_falha_ao_salvar),
            acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_tentar_de_novo), acoes.aoTentarDeNovo),
            anunciar = true,
        )
    }
    TrocaDoGrupo(estado.troca, acoes.aoEditarGrupo)
    // Só entra na coluna enquanto aparece ou anima: um AnimatedVisibility vazio ainda ganharia o espaço entre blocos.
    if (estadoDoStatus.currentState || estadoDoStatus.targetState) {
        AnimatedVisibility(visibleState = estadoDoStatus, enter = entradaDoStatus(), exit = ExitTransition.None) {
            BlocoDeStatus(estado, acoes)
        }
    }
    CabecalhoDaLista(estado.total)
    if (estadoDoCampo.currentState || estadoDoCampo.targetState) {
        AnimatedVisibility(visibleState = estadoDoCampo, enter = EnterTransition.None, exit = saidaDoCampo()) {
            Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2)) {
                CampoDeParticipante(estado, acoes, foco)
                PrivacyNote(texto = stringResource(R.string.grupo_privacidade))
            }
        }
    }
    if (montando && estado.participantes.isEmpty()) {
        EmptyState(
            arte = { AmigoArteDoVazio(it) },
            titulo = stringResource(R.string.grupo_vazio_titulo),
            corpo = stringResource(R.string.grupo_vazio_corpo),
            compacto = true,
        )
    }
    ListaDeParticipantes(estado, acoes)
    LinhaDeDuplas(estado = estado, aoAbrir = acoes.aoAbrirRestricoes)
}

/** A lista: os itens do estado mais quem está saindo; ao sortear, os itens deslizam para a ordem A→Z. */
@Composable
private fun ListaDeParticipantes(estado: ParticipantesUiState, acoes: ParticipantesAcoes) {
    val exibidos = remember { ItensExibidos() }
    val montando = estado.etapa == EtapaDoGrupo.Montando
    exibidos.calcular(estado.participantes).forEach { item ->
        val id = item.pessoa.id
        key(id) {
            ParticipanteItem(
                item = item,
                etapa = estado.etapa,
                destaque = estado.destaque,
                entra = id == estado.recemAdicionado,
                aoEditar = { acoes.aoEditar(id) },
                aoRemover = { acoes.aoRemover(id) },
                aoRever = { acoes.aoRever(id) },
                aoSaiu = { exibidos.saiu(id) },
                // Na montagem cada mudança já tem a sua animação (entra, sai); o deslize é só da troca de etapa.
                modifier = Modifier.animarPosicao(habilitado = !montando),
            )
        }
    }
}

/** O campo "Nome de quem participa" com o `IconButton` Adicionar; no limite de 50, fica desabilitado com o aviso. */
@Composable
private fun CampoDeParticipante(estado: ParticipantesUiState, acoes: ParticipantesAcoes, foco: FocusRequester) {
    Row(horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2), verticalAlignment = Alignment.Top) {
        AmigoTextField(
            valor = estado.campo,
            aoMudar = acoes.aoMudarCampo,
            rotulo = stringResource(R.string.grupo_campo_rotulo),
            modifier = Modifier.weight(1f).focusRequester(foco),
            apoio = stringResource(apoioDoCampo(estado)),
            erro = estado.erroDoCampo?.texto(),
            limite = TAMANHO_MAXIMO_DO_NOME,
            enabled = !estado.limiteAtingido,
            teclado = AmigoTextFieldDefaults.campoDeNome(ImeAction.Done),
            acoesDoTeclado = KeyboardActions(onDone = { acoes.aoAdicionar() }),
        )
        AmigoIconButton(
            icone = AmigoIcons.Add,
            contentDescription = stringResource(R.string.grupo_campo_adicionar),
            onClick = acoes.aoAdicionar,
            modifier = Modifier.padding(top = AmigoTheme.spacing.s3),
            enabled = !estado.limiteAtingido,
            tint = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun BlocoDeStatus(estado: ParticipantesUiState, acoes: ParticipantesAcoes) {
    val concluido = estado.etapa == EtapaDoGrupo.Concluido
    Surface(
        modifier = Modifier.fillMaxWidth().padding(bottom = AmigoTheme.spacing.s2),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier.padding(AmigoTheme.spacing.s4),
            verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        ) {
            if (!concluido) {
                Text(
                    text = stringResource(R.string.grupo_sorteio_feito),
                    color = MaterialTheme.colorScheme.onSurface,
                    style = MaterialTheme.typography.titleMedium,
                )
            }
            ProgressCount(
                feitos = estado.revelaram,
                total = estado.total.coerceAtLeast(1),
                rotulo = textoDoProgresso(estado.revelaram, estado.total),
                rotuloDeConclusao = stringResource(R.string.grupo_todos_revelaram),
            )
            if (concluido) {
                Text(
                    text = stringResource(R.string.grupo_guardar_segredo),
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    style = MaterialTheme.typography.bodyMedium,
                )
            }
            // TASK-019: depois do sorteio a lista é só leitura e o texto diz como destravar; vale em Sorteado e Concluído.
            LinhaComCadeado(stringResource(R.string.grupo_lista_travada))
            if (estado.temAlguemComPin) LinhaComCadeado(stringResource(R.string.grupo_status_rever))
            RefazerSorteioTexto(acoes)
        }
    }
}

/**
 * Uma linha `lock` do bloco de status (tela 3): a lista travada com o sorteio e, com pelo menos um PIN, o aviso de que
 * quem criou PIN pode rever tocando no nome.
 */
@Composable
private fun LinhaComCadeado(texto: String) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        verticalAlignment = Alignment.Top,
    ) {
        AmigoIcon(
            icone = AmigoIcons.Lock,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            tamanho = AmigoTheme.spacing.s5,
        )
        Text(
            text = texto,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}

private fun apoioDoCampo(estado: ParticipantesUiState): Int =
    if (estado.limiteAtingido) R.string.grupo_erro_limite else R.string.grupo_campo_apoio
