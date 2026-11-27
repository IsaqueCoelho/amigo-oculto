package com.cdi.amigooculto.feature.grupo.presentation.placeholder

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

/** Id fictício do grupo que os placeholders passam adiante na rota. */
internal const val GRUPO_DO_ESQUELETO = "grupo-esqueleto"

@Composable
internal fun InicioPlaceholder(onNovoGrupo: () -> Unit) {
    TelaPlaceholder(
        titulo = stringResource(R.string.esqueleto_inicio_titulo),
        acao = stringResource(R.string.esqueleto_inicio_novo_grupo),
        onAcao = onNovoGrupo,
    )
}

@Composable
internal fun NovoGrupoPlaceholder(onContinuar: () -> Unit) {
    TelaPlaceholder(
        titulo = stringResource(R.string.esqueleto_novo_grupo_titulo),
        acao = stringResource(R.string.esqueleto_novo_grupo_continuar),
        onAcao = onContinuar,
    )
}

@Composable
internal fun ParticipantesPlaceholder(onSortear: () -> Unit) {
    TelaPlaceholder(
        titulo = stringResource(R.string.esqueleto_participantes_titulo),
        acao = stringResource(R.string.esqueleto_participantes_sortear),
        onAcao = onSortear,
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
