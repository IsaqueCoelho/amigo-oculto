package com.cdi.amigooculto.ui.grupo

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.ui.Formatos
import com.cdi.amigooculto.ui.componentes.CarregandoTela
import com.cdi.amigooculto.ui.componentes.Icone
import com.cdi.amigooculto.ui.componentes.LinhaInfo
import com.cdi.amigooculto.ui.componentes.MensagemTela
import com.cdi.amigooculto.ui.componentes.Secao
import com.cdi.amigooculto.ui.componentes.TituloSecao
import com.cdi.amigooculto.ui.componentes.TopoNeon

@Composable
fun GrupoTela(
    viewModel: GrupoViewModel,
    onVoltar: () -> Unit,
    onEditar: () -> Unit,
    onRevelar: () -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    var confirmarRefazer by rememberSaveable { mutableStateOf(false) }
    var confirmarExcluir by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(estado) {
        if (estado == GrupoUiState.Excluido) onVoltar()
    }

    val pronto = estado as? GrupoUiState.Pronto
    val textoSorteioFeito = stringResource(R.string.grupo_aviso_sorteio_feito)
    val textoErroSalvar = stringResource(R.string.erro_salvar)
    LaunchedEffect(pronto?.aviso) {
        val aviso = pronto?.aviso ?: return@LaunchedEffect
        snackbar.showSnackbar(if (aviso == AvisoGrupo.SORTEIO_FEITO) textoSorteioFeito else textoErroSalvar)
        viewModel.avisoExibido()
    }

    Scaffold(
        topBar = {
            TopoNeon(
                titulo = pronto?.grupo?.nome ?: stringResource(R.string.grupo_titulo),
                onVoltar = onVoltar,
                acoes = {
                    if (pronto != null) {
                        IconButton(onClick = onEditar) { Icone(R.drawable.ic_edit, stringResource(R.string.grupo_editar)) }
                        MenuMais(
                            sorteado = pronto.grupo.sorteado,
                            onRefazer = { confirmarRefazer = true },
                            onExcluir = { confirmarExcluir = true },
                        )
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (val e = estado) {
                GrupoUiState.Carregando, GrupoUiState.Excluido -> CarregandoTela()
                GrupoUiState.ErroLeitura -> MensagemTela(
                    icone = R.drawable.ic_error,
                    titulo = stringResource(R.string.erro_leitura_titulo),
                    texto = stringResource(R.string.erro_leitura_texto),
                    acao = stringResource(R.string.acao_tentar_de_novo),
                    onAcao = viewModel::tentarDeNovo,
                    corIcone = MaterialTheme.colorScheme.error,
                )
                GrupoUiState.NaoEncontrado -> MensagemTela(
                    icone = R.drawable.ic_error,
                    titulo = stringResource(R.string.grupo_nao_encontrado_titulo),
                    texto = stringResource(R.string.grupo_nao_encontrado_texto),
                    acao = stringResource(R.string.acao_voltar),
                    onAcao = onVoltar,
                )
                is GrupoUiState.Pronto -> Conteudo(
                    estado = e,
                    onSortear = viewModel::sortear,
                    onRevelar = onRevelar,
                    onEditar = onEditar,
                    onFecharFalha = viewModel::fecharFalha,
                )
            }
        }
    }

    if (confirmarRefazer) {
        AlertDialog(
            onDismissRequest = { confirmarRefazer = false },
            title = { Text(stringResource(R.string.grupo_refazer_titulo)) },
            text = { Text(stringResource(R.string.grupo_refazer_texto)) },
            confirmButton = {
                TextButton(onClick = {
                    confirmarRefazer = false
                    viewModel.sortear()
                }) { Text(stringResource(R.string.grupo_refazer_confirmar)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarRefazer = false }) { Text(stringResource(R.string.acao_cancelar)) }
            },
        )
    }
    if (confirmarExcluir) {
        AlertDialog(
            onDismissRequest = { confirmarExcluir = false },
            title = { Text(stringResource(R.string.grupo_excluir_titulo, pronto?.grupo?.nome.orEmpty())) },
            text = { Text(stringResource(R.string.grupo_excluir_texto)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        confirmarExcluir = false
                        viewModel.excluir()
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error),
                ) { Text(stringResource(R.string.grupo_excluir_confirmar)) }
            },
            dismissButton = {
                TextButton(onClick = { confirmarExcluir = false }) { Text(stringResource(R.string.acao_cancelar)) }
            },
        )
    }
}

@Composable
private fun MenuMais(sorteado: Boolean, onRefazer: () -> Unit, onExcluir: () -> Unit) {
    var aberto by remember { mutableStateOf(false) }
    Box {
        IconButton(onClick = { aberto = true }) { Icone(R.drawable.ic_more, stringResource(R.string.grupo_mais_opcoes)) }
        DropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            if (sorteado) {
                DropdownMenuItem(
                    text = { Text(stringResource(R.string.grupo_refazer)) },
                    leadingIcon = { Icone(R.drawable.ic_shuffle, null) },
                    onClick = {
                        aberto = false
                        onRefazer()
                    },
                )
            }
            DropdownMenuItem(
                text = { Text(stringResource(R.string.grupo_excluir)) },
                leadingIcon = { Icone(R.drawable.ic_delete, null) },
                onClick = {
                    aberto = false
                    onExcluir()
                },
            )
        }
    }
}

@Composable
private fun Conteudo(
    estado: GrupoUiState.Pronto,
    onSortear: () -> Unit,
    onRevelar: () -> Unit,
    onEditar: () -> Unit,
    onFecharFalha: () -> Unit,
) {
    val grupo = estado.grupo
    Column(
        Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        CartaoSorteio(estado, onSortear, onRevelar, onFecharFalha)

        Secao {
            TituloSecao(stringResource(R.string.grupo_secao_troca))
            val d = grupo.detalhes
            if (d.data == null && d.local.isBlank() && d.valorSugeridoCentavos == null) {
                Text(
                    stringResource(R.string.grupo_sem_detalhes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                TextButton(onClick = onEditar) { Text(stringResource(R.string.grupo_adicionar_detalhes)) }
            }
            d.data?.let { data ->
                val texto = d.hora?.let { stringResource(R.string.grupo_data_hora, Formatos.data(data), Formatos.hora(it)) }
                    ?: Formatos.data(data)
                LinhaInfo(R.drawable.ic_event, texto)
            }
            if (d.local.isNotBlank()) LinhaInfo(R.drawable.ic_place, d.local)
            d.valorSugeridoCentavos?.let {
                LinhaInfo(R.drawable.ic_money, stringResource(R.string.grupo_valor_sugerido, Formatos.reais(it)))
            }
        }

        Secao {
            TituloSecao(pluralStringResource(R.plurals.participantes, grupo.participantes.size, grupo.participantes.size))
            if (grupo.participantes.isEmpty()) {
                Text(
                    stringResource(R.string.grupo_sem_participantes),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            grupo.participantes.forEach { p ->
                val descricao = when {
                    !grupo.sorteado -> p.nome
                    p.jaViu -> stringResource(R.string.grupo_participante_ja_viu, p.nome)
                    else -> stringResource(R.string.grupo_participante_nao_viu, p.nome)
                }
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 40.dp)
                        .clearAndSetSemantics { contentDescription = descricao },
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(p.nome, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                    if (grupo.sorteado && p.jaViu) {
                        Icone(R.drawable.ic_check, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary)
                        Spacer(Modifier.width(4.dp))
                        Text(
                            stringResource(R.string.grupo_ja_viu),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.secondary,
                        )
                    }
                }
            }
        }

        if (grupo.restricoes.isNotEmpty()) {
            Secao {
                TituloSecao(stringResource(R.string.grupo_secao_restricoes))
                grupo.restricoes.forEach { r ->
                    val texto = if (r.mutua) {
                        stringResource(R.string.restricao_mutua, r.quem, r.naoPodeTirar)
                    } else {
                        stringResource(R.string.restricao_simples, r.quem, r.naoPodeTirar)
                    }
                    LinhaInfo(if (r.mutua) R.drawable.ic_swap else R.drawable.ic_block, texto)
                }
            }
        }
    }
}

@Composable
private fun CartaoSorteio(
    estado: GrupoUiState.Pronto,
    onSortear: () -> Unit,
    onRevelar: () -> Unit,
    onFecharFalha: () -> Unit,
) {
    val grupo = estado.grupo
    Card(
        Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
            val sorteadoEm = grupo.sorteadoEm
            if (sorteadoEm == null) {
                TituloSecao(stringResource(R.string.grupo_sorteio_pendente))
                if (grupo.faltamParaSortear > 0) {
                    Text(
                        pluralStringResource(R.plurals.grupo_faltam, grupo.faltamParaSortear, grupo.faltamParaSortear),
                        style = MaterialTheme.typography.bodyMedium,
                    )
                } else {
                    Text(stringResource(R.string.grupo_pronto_para_sortear), style = MaterialTheme.typography.bodyMedium)
                }
                Button(
                    onClick = onSortear,
                    enabled = grupo.faltamParaSortear == 0 && !estado.sorteando,
                    modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
                ) {
                    if (estado.sorteando) {
                        CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                        Spacer(Modifier.width(12.dp))
                        Text(stringResource(R.string.grupo_sorteando))
                    } else {
                        Icone(R.drawable.ic_shuffle, null)
                        Spacer(Modifier.width(8.dp))
                        Text(stringResource(R.string.grupo_sortear))
                    }
                }
            } else {
                val (dia, hora) = Formatos.momento(sorteadoEm)
                TituloSecao(stringResource(R.string.grupo_sorteio_feito))
                Text(
                    stringResource(R.string.grupo_sorteio_feito_em, dia, hora),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                val total = grupo.participantes.size
                val textoProgresso = stringResource(R.string.grupo_progresso, grupo.vistos, total)
                Text(textoProgresso, style = MaterialTheme.typography.titleMedium)
                LinearProgressIndicator(
                    progress = { if (total == 0) 0f else grupo.vistos.toFloat() / total },
                    // O texto acima já anuncia o progresso; a barra é só visual.
                    modifier = Modifier.fillMaxWidth().clearAndSetSemantics { },
                )
                Text(stringResource(R.string.grupo_como_revelar), style = MaterialTheme.typography.bodyMedium)
                Button(onClick = onRevelar, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Icone(R.drawable.ic_visibility, null)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        stringResource(
                            if (grupo.vistos == 0) R.string.grupo_comecar_revelacao else R.string.grupo_continuar_revelacao,
                        ),
                    )
                }
            }
            estado.falhaSorteio?.let { motivo ->
                Card(
                    modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer),
                ) {
                    Column(Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.Top) {
                            Icone(R.drawable.ic_error, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.onErrorContainer)
                            Spacer(Modifier.width(8.dp))
                            Text(motivo, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onErrorContainer)
                        }
                        OutlinedButton(onClick = onFecharFalha, modifier = Modifier.align(Alignment.End)) {
                            Text(stringResource(R.string.acao_entendi))
                        }
                    }
                }
            }
        }
    }
}
