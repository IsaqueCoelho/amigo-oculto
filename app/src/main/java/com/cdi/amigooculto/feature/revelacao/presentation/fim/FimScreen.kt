package com.cdi.amigooculto.feature.revelacao.presentation.fim

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.NeonSign
import com.cdi.amigooculto.core.designsystem.componentes.NeonSize
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco

/**
 * Liga o [FimViewModel] à tela. "Concluir" e Voltar fazem a mesma coisa: [aoConcluir] (o app leva a Meus grupos com a
 * pilha limpa). Se o grupo deixou de existir, também.
 */
@Composable
fun FimRoute(viewModel: FimViewModel, aoConcluir: () -> Unit, modifier: Modifier = Modifier) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val concluir by rememberUpdatedState(aoConcluir)
    LaunchedEffect(estado.naoEncontrado) { if (estado.naoEncontrado) concluir() }
    BackHandler(onBack = aoConcluir)
    FimScreen(estado = estado, aoConcluir = aoConcluir, modifier = modifier)
}

/**
 * Tela 10, "Todos revelaram!" (template Palco): o letreiro (título e foco inicial), "N de N", "Agora é guardar segredo
 * até a troca." e "Concluir" no calçadão. Nunca lista quem tirou quem. Antes de o grupo chegar, nada é desenhado.
 */
@Composable
fun FimScreen(estado: FimUiState, aoConcluir: () -> Unit, modifier: Modifier = Modifier) {
    if (estado.carregando || estado.naoEncontrado) {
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
            AmigoButton(texto = stringResource(R.string.revelacao_fim_concluir), onClick = aoConcluir)
        },
    )
}
