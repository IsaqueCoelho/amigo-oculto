package com.cdi.amigooculto.feature.revelacao.presentation.placeholder

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R

// TASK-008: tudo neste pacote é provisório e a W1 o apaga inteiro, junto com os textos `esqueleto_*`.

/** Id fictício do participante que o placeholder da passagem entrega à rota da vez. */
internal const val PARTICIPANTE_DO_ESQUELETO = "participante-esqueleto"

@Composable
internal fun PassagemPlaceholder(onChamarAVez: () -> Unit) {
    TelaPlaceholder(
        titulo = stringResource(R.string.esqueleto_passagem_titulo),
        acao = stringResource(R.string.esqueleto_passagem_vez),
        onAcao = onChamarAVez,
    )
}

@Composable
internal fun VezPlaceholder(onConcluir: () -> Unit) {
    TelaPlaceholder(
        titulo = stringResource(R.string.esqueleto_vez_titulo),
        acao = stringResource(R.string.esqueleto_vez_concluir),
        onAcao = onConcluir,
    )
}

@Composable
internal fun FimPlaceholder(onRecomecar: () -> Unit) {
    TelaPlaceholder(
        titulo = stringResource(R.string.esqueleto_fim_titulo),
        acao = stringResource(R.string.esqueleto_fim_recomecar),
        onAcao = onRecomecar,
    )
}

@Composable
private fun TelaPlaceholder(titulo: String, acao: String, onAcao: () -> Unit) {
    Surface(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier.safeDrawingPadding().padding(24.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(text = titulo, style = MaterialTheme.typography.headlineMedium)
            Button(onClick = onAcao) { Text(text = acao) }
        }
    }
}
