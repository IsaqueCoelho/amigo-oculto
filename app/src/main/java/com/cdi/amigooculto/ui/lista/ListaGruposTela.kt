package com.cdi.amigooculto.ui.lista

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.ui.Formatos
import com.cdi.amigooculto.ui.componentes.CarregandoTela
import com.cdi.amigooculto.ui.componentes.Icone
import com.cdi.amigooculto.ui.componentes.MensagemConteudo
import com.cdi.amigooculto.ui.componentes.MensagemTela
import com.cdi.amigooculto.ui.componentes.SolRetro
import com.cdi.amigooculto.ui.tema.LocalEfeitos
import com.cdi.amigooculto.ui.tema.estiloLetreiro

@Composable
fun ListaGruposTela(
    viewModel: ListaGruposViewModel,
    onNovoGrupo: () -> Unit,
    onAbrirGrupo: (String) -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    Scaffold(
        contentWindowInsets = WindowInsets.navigationBars,
        floatingActionButton = {
            if (estado is ListaGruposUiState.Pronto) {
                ExtendedFloatingActionButton(
                    onClick = onNovoGrupo,
                    icon = { Icone(R.drawable.ic_add, null) },
                    text = { Text(stringResource(R.string.lista_novo_grupo)) },
                )
            }
        },
    ) { padding ->
        Column(Modifier.fillMaxSize().padding(padding)) {
            when (val e = estado) {
                ListaGruposUiState.Carregando -> {
                    Cabecalho()
                    CarregandoTela()
                }
                ListaGruposUiState.Erro -> {
                    Cabecalho()
                    MensagemTela(
                        icone = R.drawable.ic_error,
                        titulo = stringResource(R.string.erro_leitura_titulo),
                        texto = stringResource(R.string.erro_leitura_texto),
                        acao = stringResource(R.string.acao_tentar_de_novo),
                        onAcao = viewModel::tentarDeNovo,
                        corIcone = MaterialTheme.colorScheme.error,
                    )
                }
                is ListaGruposUiState.Pronto -> Lista(e.grupos, onAbrirGrupo)
            }
        }
    }
}

@Composable
private fun Lista(grupos: List<ResumoGrupo>, onAbrirGrupo: (String) -> Unit) {
    if (grupos.isEmpty()) {
        Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            Cabecalho()
            MensagemConteudo(
                icone = R.drawable.ic_gift,
                titulo = stringResource(R.string.lista_vazia_titulo),
                texto = stringResource(R.string.lista_vazia_texto),
                modifier = Modifier.padding(bottom = 96.dp),
            )
        }
        return
    }
    LazyColumn(
        Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item { Cabecalho() }
        item {
            Text(
                stringResource(R.string.lista_seus_grupos),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(horizontal = 16.dp).semantics { heading() },
            )
        }
        items(grupos, key = { it.id }) { grupo ->
            CartaoGrupo(grupo, onClick = { onAbrirGrupo(grupo.id) }, Modifier.padding(horizontal = 16.dp))
        }
    }
}

@Composable
private fun Cabecalho() {
    val efeitos = LocalEfeitos.current
    Column(
        Modifier
            .fillMaxWidth()
            .background(efeitos.ceu)
            .statusBarsPadding()
            .padding(top = 24.dp),
    ) {
        Text(
            stringResource(R.string.app_name),
            style = estiloLetreiro(MaterialTheme.typography.displayMedium),
            color = efeitos.textoSobreCeu,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).semantics { heading() },
        )
        Spacer(Modifier.height(4.dp))
        Text(
            stringResource(R.string.lista_slogan),
            style = MaterialTheme.typography.titleMedium,
            color = efeitos.textoSobreCeu,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp),
        )
        SolRetro(Modifier.fillMaxWidth().height(140.dp))
    }
}

@Composable
private fun CartaoGrupo(grupo: ResumoGrupo, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val forma = CardDefaults.shape
    Card(
        modifier = modifier
            .fillMaxWidth()
            .clip(forma)
            .clickable(onClickLabel = stringResource(R.string.lista_abrir_grupo), onClick = onClick),
        shape = forma,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(grupo.nome, style = MaterialTheme.typography.titleLarge)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    pluralStringResource(R.plurals.participantes, grupo.participantes, grupo.participantes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                grupo.data?.let {
                    Text(
                        Formatos.dataCurta(it),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            val situacao = when (val s = grupo.situacao) {
                SituacaoGrupo.Rascunho -> stringResource(R.string.lista_situacao_rascunho)
                is SituacaoGrupo.Sorteado -> stringResource(R.string.lista_situacao_sorteado, s.vistos, s.total)
            }
            Text(
                situacao,
                style = MaterialTheme.typography.labelLarge,
                color = if (grupo.situacao is SituacaoGrupo.Sorteado) {
                    MaterialTheme.colorScheme.secondary
                } else {
                    MaterialTheme.colorScheme.tertiary
                },
            )
        }
    }
}
