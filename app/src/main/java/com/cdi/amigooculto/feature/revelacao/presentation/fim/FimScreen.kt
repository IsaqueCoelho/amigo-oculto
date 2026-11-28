package com.cdi.amigooculto.feature.revelacao.presentation.fim

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.NeonSign
import com.cdi.amigooculto.core.designsystem.componentes.NeonSize
import com.cdi.amigooculto.core.designsystem.componentes.TrocaResumo
import com.cdi.amigooculto.core.designsystem.componentes.descricaoDaTroca
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.ui.FormatosPtBr
import com.cdi.amigooculto.feature.grupo.domain.Troca

/**
 * Liga o [FimViewModel] à tela. "Concluir" e Voltar fazem a mesma coisa: [aoConcluir] (o app leva a Meus grupos com a
 * pilha limpa). Se o grupo deixou de existir, também. Se o sorteio foi refeito, esta é uma rota velha: [aoVoltarAoGrupo].
 */
@Composable
fun FimRoute(
    viewModel: FimViewModel,
    aoConcluir: () -> Unit,
    aoVoltarAoGrupo: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val concluir by rememberUpdatedState(aoConcluir)
    val voltarAoGrupo by rememberUpdatedState(aoVoltarAoGrupo)
    LaunchedEffect(estado.naoEncontrado) { if (estado.naoEncontrado) concluir() }
    LaunchedEffect(estado.sorteioRefeito) { if (estado.sorteioRefeito) voltarAoGrupo() }
    BackHandler(onBack = aoConcluir)
    FimScreen(estado = estado, aoConcluir = aoConcluir, modifier = modifier)
}

/**
 * Tela 10, "Todos revelaram!" (template Palco): o letreiro (título e foco inicial), "N de N", "Agora é guardar segredo
 * até a troca." e "Concluir" no calçadão. Nunca lista quem tirou quem. Antes de o grupo chegar, nada é desenhado.
 */
@Composable
fun FimScreen(estado: FimUiState, aoConcluir: () -> Unit, modifier: Modifier = Modifier) {
    if (estado.carregando || estado.naoEncontrado || estado.sorteioRefeito) {
        Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    TemplatePalco(
        modifier = modifier,
        aoNavegar = null,
        corpo = {
            NeonSign(
                text = stringResource(R.string.revelacao_fim_titulo),
                modifier = Modifier.focusRequester(foco).focusable(),
                size = NeonSize.Medium,
                kicker = estado.nomeDoGrupo,
            )
            Text(
                text = stringResource(R.string.revelacao_fim_contagem, estado.total, estado.total),
                style = MaterialTheme.typography.titleMedium,
            )
            Text(text = stringResource(R.string.revelacao_fim_apoio))
        },
        acoes = {
            TrocaDoFim(estado.troca)
            if (estado.comPin) NotaDoPin()
            AmigoButton(texto = stringResource(R.string.revelacao_fim_concluir), onClick = aoConcluir)
        },
    )
}

/**
 * O resumo da troca no calçadão do Fim (tela 10): só quando há troca, só de leitura e com a data por extenso ("Sábado,
 * 20 de dezembro"). É o único dado do grupo que o Fim mostra além do nome e da contagem: nunca a lista de quem tirou
 * quem (E2).
 */
@Composable
private fun TrocaDoFim(troca: Troca?) {
    if (troca == null) return
    val valor = troca.valorCentavos?.let { FormatosPtBr.valor(it) }
    TrocaResumo(
        data = troca.data?.let { FormatosPtBr.dataLonga(it) },
        local = troca.local,
        valor = valor,
        descricao = descricaoDaTroca(
            dataPorExtenso = troca.data?.let { FormatosPtBr.dataLongaParaFala(it) },
            local = troca.local,
            valor = valor,
            editavel = false,
        ),
    )
}

/** A nota `lock` do Fim (tela 10): com pelo menos um PIN no grupo, lembra que dá para rever no Grupo. */
@Composable
private fun NotaDoPin() {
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
            text = stringResource(R.string.revelacao_fim_nota_pin),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
