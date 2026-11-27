package com.cdi.amigooculto.feature.grupo.presentation.restricoes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonSize
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSheet
import com.cdi.amigooculto.core.designsystem.componentes.CheckboxItem
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * A sheet "Quem não deve se tirar?" (tela 5): todas as pessoas de A a Z como [CheckboxItem], exatamente duas
 * escolhidas. Quem já forma dupla com a primeira escolhida fica desabilitada com "Já não se tiram"; com duas
 * escolhidas as demais desabilitam; "Salvar" só habilita com as duas e diz o que falta. A lista rola dentro da altura
 * de até 90 % da tela (50 pessoas), com as ações sempre à vista. Voltar e arrastar para baixo cancelam.
 */
@Composable
internal fun EscolherDuplaSheet(estado: RestricoesUiState, escolha: EscolhaDeDupla, acoes: RestricoesAcoes) {
    val opcoes = remember(estado.participantes, estado.duplas, escolha) { estado.opcoes() }
    val gutter = Modifier.padding(horizontal = AmigoTheme.spacing.s5)
    AmigoSheet(aoFechar = acoes.aoCancelarEscolha) {
        Text(
            text = stringResource(R.string.grupo_restricoes_sheet_titulo),
            modifier = gutter.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.headlineSmall,
        )
        ApoioEContador(escolha, gutter.padding(vertical = AmigoTheme.spacing.s4))
        if (escolha.falhaAoSalvar) {
            InlineBanner(
                tom = AmigoBannerTom.Erro,
                texto = stringResource(R.string.grupo_banner_falha_ao_salvar),
                modifier = gutter.padding(bottom = AmigoTheme.spacing.s4),
                acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_tentar_de_novo), acoes.aoSalvarDupla),
                anunciar = true,
            )
        }
        ListaDaEscolha(opcoes, acoes, gutter)
        AcoesDaSheet(escolha, acoes, gutter.padding(top = AmigoTheme.spacing.s4))
    }
}

/** "Uma não vai tirar a outra." e o contador "1 de 2", anunciado a cada mudança. */
@Composable
private fun ApoioEContador(escolha: EscolhaDeDupla, modifier: Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = stringResource(R.string.grupo_restricoes_sheet_apoio),
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodyMedium,
        )
        Text(
            text = stringResource(R.string.grupo_restricoes_sheet_contador, escolha.escolhidas.size),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.labelMedium,
        )
    }
}

/** As pessoas, de A a Z; rola dentro da folga que a sheet deixa (nunca empurra as ações para fora). */
@Composable
private fun ColumnScope.ListaDaEscolha(opcoes: List<OpcaoDaDupla>, acoes: RestricoesAcoes, gutter: Modifier) {
    LazyColumn(
        modifier = gutter.weight(1f, fill = false),
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
    ) {
        items(opcoes, key = { it.pessoa.id }) { opcao ->
            CheckboxItem(
                titulo = opcao.pessoa.nome,
                marcado = opcao.marcada,
                aoAlternar = { acoes.aoAlternarPessoa(opcao.pessoa.id) },
                apoio = if (opcao.jaNaoSeTiram) {
                    stringResource(R.string.grupo_restricoes_sheet_ja_nao_se_tiram)
                } else {
                    null
                },
                habilitado = opcao.habilitada,
                descricaoDeEstado = if (opcao.marcada) {
                    stringResource(R.string.grupo_restricoes_sheet_marcada, opcao.posicao)
                } else {
                    null
                },
            )
        }
    }
}

/**
 * "Cancelar" e "Salvar" (só habilita com as duas pessoas; o motivo, acima do botão, diz quantas faltam), juntos à
 * direita. Com a fonte grande as duas quebram em linhas: cada ação mantém a largura do próprio rótulo, nunca parte uma
 * palavra no meio.
 */
@Composable
private fun AcoesDaSheet(escolha: EscolhaDeDupla, acoes: RestricoesAcoes, modifier: Modifier) {
    val motivo = if (escolha.escolhidas.isEmpty()) {
        R.string.grupo_restricoes_sheet_escolha_2
    } else {
        R.string.grupo_restricoes_sheet_escolha_mais_1
    }
    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
    ) {
        AmigoButton(
            texto = stringResource(R.string.grupo_acao_cancelar),
            onClick = acoes.aoCancelarEscolha,
            modifier = Modifier.align(Alignment.Bottom),
            variante = AmigoButtonVariant.Texto,
            tamanho = AmigoButtonSize.M,
        )
        AmigoButton(
            texto = stringResource(R.string.grupo_acao_salvar),
            onClick = acoes.aoSalvarDupla,
            // O motivo ocupa a largura toda da coluna do botão: a largura intrínseca máxima a prende ao que o motivo
            // e o botão pedem (e ao que sobra na linha), para "Cancelar" e "Salvar" ficarem juntos à direita.
            modifier = Modifier.align(Alignment.Bottom).width(IntrinsicSize.Max),
            tamanho = AmigoButtonSize.M,
            enabled = escolha.completa,
            motivoDesabilitado = stringResource(motivo),
        )
    }
}
