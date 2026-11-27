package com.cdi.amigooculto.ui.edicao

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExposedDropdownMenuAnchorType
import androidx.compose.material3.ExposedDropdownMenuBox
import androidx.compose.material3.ExposedDropdownMenuDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.domain.ErroEdicao
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.RegrasGrupo
import com.cdi.amigooculto.ui.Formatos
import com.cdi.amigooculto.ui.componentes.CarregandoTela
import com.cdi.amigooculto.ui.componentes.Icone
import com.cdi.amigooculto.ui.componentes.MensagemTela
import com.cdi.amigooculto.ui.componentes.Secao
import com.cdi.amigooculto.ui.componentes.TituloSecao
import com.cdi.amigooculto.ui.componentes.TopoNeon
import com.cdi.amigooculto.ui.tema.LocalEfeitos
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneOffset

@Composable
fun EditarGrupoTela(
    viewModel: EditarGrupoViewModel,
    onSalvo: (String) -> Unit,
    onSair: () -> Unit,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    LaunchedEffect(estado.salvoId) { estado.salvoId?.let(onSalvo) }
    LaunchedEffect(estado.saiu) { if (estado.saiu) onSair() }
    val textoErroSalvar = stringResource(R.string.erro_salvar)
    LaunchedEffect(estado.erroSalvar) {
        if (estado.erroSalvar) {
            snackbar.showSnackbar(textoErroSalvar)
            viewModel.erroSalvarExibido()
        }
    }
    BackHandler(enabled = !estado.saiu && estado.salvoId == null) { viewModel.voltar() }

    Scaffold(
        topBar = {
            TopoNeon(
                titulo = stringResource(if (estado.novo) R.string.editar_titulo_novo else R.string.editar_titulo),
                onVoltar = viewModel::voltar,
                acoes = {
                    if (!estado.carregando && !estado.indisponivel) {
                        TextButton(
                            onClick = viewModel::salvar,
                            enabled = !estado.salvando,
                            colors = ButtonDefaults.textButtonColors(contentColor = LocalEfeitos.current.textoSobreCeu),
                        ) {
                            Text(stringResource(R.string.acao_salvar))
                        }
                    }
                },
            )
        },
        snackbarHost = { SnackbarHost(snackbar) },
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when {
                estado.carregando -> CarregandoTela()
                estado.indisponivel -> MensagemTela(
                    icone = R.drawable.ic_error,
                    titulo = stringResource(R.string.grupo_nao_encontrado_titulo),
                    texto = stringResource(R.string.editar_indisponivel_texto),
                    acao = stringResource(R.string.acao_voltar),
                    onAcao = onSair,
                )
                else -> Formulario(estado, viewModel)
            }
        }
    }

    Dialogos(estado, viewModel)
}

@Composable
private fun Formulario(estado: EditarGrupoUiState, vm: EditarGrupoViewModel) {
    Column(
        Modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        Secao {
            TituloSecao(stringResource(R.string.editar_secao_grupo))
            OutlinedTextField(
                value = estado.nome,
                onValueChange = vm::alterarNome,
                label = { Text(stringResource(R.string.editar_nome_grupo)) },
                placeholder = { Text(stringResource(R.string.editar_nome_grupo_exemplo)) },
                isError = estado.erroNome != null,
                supportingText = {
                    if (estado.erroNome != null) {
                        Text(stringResource(R.string.editar_nome_grupo_obrigatorio))
                    } else {
                        Text(stringResource(R.string.contador, estado.nome.length, RegrasGrupo.MAX_NOME_GRUPO))
                    }
                },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
                modifier = Modifier.fillMaxWidth(),
            )
        }

        SecaoTroca(estado, vm)
        SecaoParticipantes(estado, vm)
        SecaoRestricoes(estado, vm)

        Button(
            onClick = vm::salvar,
            enabled = !estado.salvando,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            if (estado.salvando) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            }
            Text(stringResource(R.string.editar_salvar_grupo))
        }
    }
}

@Composable
private fun SecaoTroca(estado: EditarGrupoUiState, vm: EditarGrupoViewModel) {
    var escolherData by rememberSaveable { mutableStateOf(false) }
    var escolherHora by rememberSaveable { mutableStateOf(false) }

    Secao {
        TituloSecao(stringResource(R.string.editar_secao_troca))
        Text(
            stringResource(R.string.editar_troca_opcional),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        CampoSelecao(
            icone = R.drawable.ic_event,
            rotulo = stringResource(R.string.editar_data),
            valor = estado.data?.let(Formatos::data),
            vazio = stringResource(R.string.editar_escolher_data),
            onClick = { escolherData = true },
            onLimpar = { vm.alterarData(null) },
            descricaoLimpar = stringResource(R.string.editar_limpar_data),
        )
        if (estado.data != null) {
            CampoSelecao(
                icone = R.drawable.ic_schedule,
                rotulo = stringResource(R.string.editar_hora),
                valor = estado.hora?.let(Formatos::hora),
                vazio = stringResource(R.string.editar_escolher_hora),
                onClick = { escolherHora = true },
                onLimpar = { vm.alterarHora(null) },
                descricaoLimpar = stringResource(R.string.editar_limpar_hora),
            )
        }
        OutlinedTextField(
            value = estado.local,
            onValueChange = vm::alterarLocal,
            label = { Text(stringResource(R.string.editar_local)) },
            placeholder = { Text(stringResource(R.string.editar_local_exemplo)) },
            leadingIcon = { Icone(R.drawable.ic_place, null) },
            singleLine = true,
            keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
        OutlinedTextField(
            value = estado.valor,
            onValueChange = vm::alterarValor,
            label = { Text(stringResource(R.string.editar_valor)) },
            prefix = { Text(stringResource(R.string.editar_valor_prefixo)) },
            placeholder = { Text(stringResource(R.string.editar_valor_exemplo)) },
            isError = estado.erroValor,
            supportingText = if (estado.erroValor) {
                { Text(stringResource(R.string.editar_valor_invalido)) }
            } else {
                null
            },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth(),
        )
    }

    if (escolherData) {
        SeletorData(
            inicial = estado.data,
            onConfirmar = {
                vm.alterarData(it)
                escolherData = false
            },
            onCancelar = { escolherData = false },
        )
    }
    if (escolherHora) {
        SeletorHora(
            inicial = estado.hora,
            onConfirmar = {
                vm.alterarHora(it)
                escolherHora = false
            },
            onCancelar = { escolherHora = false },
        )
    }
}

@Composable
private fun CampoSelecao(
    icone: Int,
    rotulo: String,
    valor: String?,
    vazio: String,
    onClick: () -> Unit,
    onLimpar: () -> Unit,
    descricaoLimpar: String,
) {
    OutlinedCard(Modifier.fillMaxWidth()) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Row(
                Modifier
                    .weight(1f)
                    .clickable(role = Role.Button, onClickLabel = vazio, onClick = onClick)
                    .heightIn(min = 56.dp)
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icone(icone, null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(Modifier.width(16.dp))
                Column {
                    Text(rotulo, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text(
                        valor ?: vazio,
                        style = MaterialTheme.typography.bodyLarge,
                        color = if (valor == null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    )
                }
            }
            if (valor != null) {
                IconButton(onClick = onLimpar) { Icone(R.drawable.ic_close, descricaoLimpar) }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorData(inicial: LocalDate?, onConfirmar: (LocalDate) -> Unit, onCancelar: () -> Unit) {
    val estado = rememberDatePickerState(
        initialSelectedDateMillis = inicial?.atStartOfDay(ZoneOffset.UTC)?.toInstant()?.toEpochMilli(),
    )
    DatePickerDialog(
        onDismissRequest = onCancelar,
        confirmButton = {
            TextButton(
                onClick = {
                    estado.selectedDateMillis?.let {
                        onConfirmar(Instant.ofEpochMilli(it).atZone(ZoneOffset.UTC).toLocalDate())
                    }
                },
                enabled = estado.selectedDateMillis != null,
            ) { Text(stringResource(R.string.acao_ok)) }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.acao_cancelar)) } },
    ) {
        DatePicker(state = estado)
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorHora(inicial: LocalTime?, onConfirmar: (LocalTime) -> Unit, onCancelar: () -> Unit) {
    val estado = rememberTimePickerState(initialHour = inicial?.hour ?: 20, initialMinute = inicial?.minute ?: 0, is24Hour = true)
    AlertDialog(
        onDismissRequest = onCancelar,
        title = { Text(stringResource(R.string.editar_escolher_hora)) },
        text = {
            Box(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()), contentAlignment = Alignment.Center) {
                TimePicker(state = estado)
            }
        },
        confirmButton = {
            TextButton(onClick = { onConfirmar(LocalTime.of(estado.hour, estado.minute)) }) {
                Text(stringResource(R.string.acao_ok))
            }
        },
        dismissButton = { TextButton(onClick = onCancelar) { Text(stringResource(R.string.acao_cancelar)) } },
    )
}

@Composable
private fun SecaoParticipantes(estado: EditarGrupoUiState, vm: EditarGrupoViewModel) {
    Secao {
        TituloSecao(pluralStringResource(R.plurals.participantes, estado.participantes.size, estado.participantes.size))
        Row(verticalAlignment = Alignment.Top) {
            OutlinedTextField(
                value = estado.novoParticipante,
                onValueChange = vm::alterarNovoParticipante,
                label = { Text(stringResource(R.string.editar_nome_participante)) },
                isError = estado.erroNovoParticipante != null,
                supportingText = estado.erroNovoParticipante?.let { erro -> { Text(textoErro(erro)) } },
                singleLine = true,
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { vm.adicionarParticipante() }),
                modifier = Modifier.weight(1f),
            )
            Spacer(Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = { vm.adicionarParticipante() },
                modifier = Modifier.padding(top = 8.dp).size(56.dp),
            ) {
                Icone(R.drawable.ic_add, stringResource(R.string.editar_adicionar_participante))
            }
        }
        val faltam = RegrasGrupo.MIN_PARTICIPANTES - estado.participantes.size
        if (faltam > 0) {
            Text(
                pluralStringResource(R.plurals.grupo_faltam, faltam, faltam),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        estado.participantes.forEach { p -> LinhaParticipante(p, vm) }
    }
}

@Composable
private fun LinhaParticipante(p: Participante, vm: EditarGrupoViewModel) {
    Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
        Text(p.nome, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
        IconButton(onClick = { vm.abrirRenomear(p.id) }) {
            Icone(R.drawable.ic_edit, stringResource(R.string.editar_renomear, p.nome))
        }
        IconButton(onClick = { vm.removerParticipante(p.id) }) {
            Icone(R.drawable.ic_delete, stringResource(R.string.editar_remover, p.nome))
        }
    }
}

@Composable
private fun SecaoRestricoes(estado: EditarGrupoUiState, vm: EditarGrupoViewModel) {
    Secao {
        TituloSecao(stringResource(R.string.grupo_secao_restricoes))
        Text(
            stringResource(R.string.editar_restricoes_explicacao),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        estado.restricoes.forEach { r ->
            val quem = estado.nomeDe(r.quem)
            val alvo = estado.nomeDe(r.naoPodeTirar)
            val texto = if (r.mutua) {
                stringResource(R.string.restricao_mutua, quem, alvo)
            } else {
                stringResource(R.string.restricao_simples, quem, alvo)
            }
            Row(Modifier.fillMaxWidth().heightIn(min = 48.dp), verticalAlignment = Alignment.CenterVertically) {
                Icone(
                    if (r.mutua) R.drawable.ic_swap else R.drawable.ic_block,
                    null,
                    Modifier.size(20.dp),
                    tint = MaterialTheme.colorScheme.tertiary,
                )
                Spacer(Modifier.width(12.dp))
                Text(texto, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                IconButton(onClick = { vm.removerRestricao(r) }) {
                    Icone(R.drawable.ic_delete, stringResource(R.string.editar_remover_restricao, texto))
                }
            }
        }
        if (estado.participantes.size < 2) {
            Text(
                stringResource(R.string.editar_restricoes_precisa_participantes),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        OutlinedButton(onClick = vm::abrirRestricao, enabled = estado.participantes.size >= 2) {
            Icone(R.drawable.ic_add, null)
            Spacer(Modifier.width(8.dp))
            Text(stringResource(R.string.editar_adicionar_restricao))
        }
    }
}

@Composable
private fun Dialogos(estado: EditarGrupoUiState, vm: EditarGrupoViewModel) {
    estado.dialogoRestricao?.let { DialogoNovaRestricao(it, estado.participantes, vm) }

    estado.dialogoRenomear?.let { d ->
        AlertDialog(
            onDismissRequest = vm::fecharRenomear,
            title = { Text(stringResource(R.string.editar_renomear_titulo)) },
            text = {
                OutlinedTextField(
                    value = d.texto,
                    onValueChange = vm::alterarTextoRenomear,
                    label = { Text(stringResource(R.string.editar_nome_participante)) },
                    isError = d.erro != null,
                    supportingText = d.erro?.let { erro -> { Text(textoErro(erro)) } },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = { vm.confirmarRenomear() }),
                )
            },
            confirmButton = { TextButton(onClick = vm::confirmarRenomear) { Text(stringResource(R.string.acao_salvar)) } },
            dismissButton = { TextButton(onClick = vm::fecharRenomear) { Text(stringResource(R.string.acao_cancelar)) } },
        )
    }

    if (estado.confirmarApagarSorteio) {
        AlertDialog(
            onDismissRequest = vm::cancelarApagarSorteio,
            title = { Text(stringResource(R.string.editar_apagar_sorteio_titulo)) },
            text = { Text(stringResource(R.string.editar_apagar_sorteio_texto)) },
            confirmButton = {
                TextButton(onClick = vm::confirmarApagarSorteio) { Text(stringResource(R.string.editar_apagar_sorteio_confirmar)) }
            },
            dismissButton = { TextButton(onClick = vm::cancelarApagarSorteio) { Text(stringResource(R.string.acao_cancelar)) } },
        )
    }

    if (estado.confirmarDescarte) {
        AlertDialog(
            onDismissRequest = vm::continuarEditando,
            title = { Text(stringResource(R.string.editar_descartar_titulo)) },
            text = { Text(stringResource(R.string.editar_descartar_texto)) },
            confirmButton = { TextButton(onClick = vm::descartar) { Text(stringResource(R.string.editar_descartar_confirmar)) } },
            dismissButton = { TextButton(onClick = vm::continuarEditando) { Text(stringResource(R.string.editar_continuar)) } },
        )
    }
}

@Composable
private fun DialogoNovaRestricao(d: DialogoRestricao, participantes: List<Participante>, vm: EditarGrupoViewModel) {
    AlertDialog(
        onDismissRequest = vm::fecharRestricao,
        title = { Text(stringResource(R.string.editar_nova_restricao)) },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SeletorPessoa(
                    rotulo = stringResource(R.string.editar_restricao_quem),
                    selecionado = d.quem,
                    participantes = participantes,
                    onEscolher = { vm.alterarRestricao(d.copy(quem = it)) },
                )
                SeletorPessoa(
                    rotulo = stringResource(R.string.editar_restricao_nao_pode_tirar),
                    selecionado = d.naoPodeTirar,
                    participantes = participantes.filter { it.id != d.quem },
                    onEscolher = { vm.alterarRestricao(d.copy(naoPodeTirar = it)) },
                )
                Row(
                    Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .toggleable(
                            value = d.nosDoisSentidos,
                            role = Role.Checkbox,
                            onValueChange = { vm.alterarRestricao(d.copy(nosDoisSentidos = it)) },
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Checkbox(checked = d.nosDoisSentidos, onCheckedChange = null)
                    Spacer(Modifier.width(12.dp))
                    Text(stringResource(R.string.editar_restricao_dois_sentidos), style = MaterialTheme.typography.bodyLarge)
                }
                d.erro?.let {
                    Text(textoErro(it), color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodyMedium)
                }
            }
        },
        confirmButton = {
            TextButton(onClick = vm::confirmarRestricao, enabled = d.podeConfirmar) {
                Text(stringResource(R.string.acao_adicionar))
            }
        },
        dismissButton = { TextButton(onClick = vm::fecharRestricao) { Text(stringResource(R.string.acao_cancelar)) } },
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SeletorPessoa(
    rotulo: String,
    selecionado: String?,
    participantes: List<Participante>,
    onEscolher: (String) -> Unit,
) {
    var aberto by remember { mutableStateOf(false) }
    val nome = participantes.firstOrNull { it.id == selecionado }?.nome.orEmpty()
    val escolha = stringResource(R.string.editar_escolher_pessoa)
    ExposedDropdownMenuBox(expanded = aberto, onExpandedChange = { aberto = it }) {
        OutlinedTextField(
            value = nome,
            onValueChange = {},
            readOnly = true,
            label = { Text(rotulo) },
            placeholder = { Text(escolha) },
            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = aberto) },
            modifier = Modifier
                .fillMaxWidth()
                .menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable)
                .semantics { contentDescription = if (nome.isEmpty()) "$rotulo: $escolha" else "$rotulo: $nome" },
        )
        ExposedDropdownMenu(expanded = aberto, onDismissRequest = { aberto = false }) {
            participantes.forEach { p ->
                DropdownMenuItem(
                    text = { Text(p.nome) },
                    onClick = {
                        onEscolher(p.id)
                        aberto = false
                    },
                    contentPadding = ExposedDropdownMenuDefaults.ItemContentPadding,
                )
            }
        }
    }
}

@Composable
private fun textoErro(erro: ErroEdicao): String = when (erro) {
    ErroEdicao.NOME_VAZIO -> stringResource(R.string.erro_nome_vazio)
    ErroEdicao.NOME_MUITO_LONGO -> stringResource(R.string.erro_nome_longo, RegrasGrupo.MAX_NOME_PARTICIPANTE)
    ErroEdicao.NOME_REPETIDO -> stringResource(R.string.erro_nome_repetido)
    ErroEdicao.LIMITE_PARTICIPANTES -> stringResource(R.string.erro_limite_participantes, RegrasGrupo.MAX_PARTICIPANTES)
    ErroEdicao.PARTICIPANTE_INEXISTENTE -> stringResource(R.string.erro_participante_inexistente)
    ErroEdicao.RESTRICAO_CONSIGO_MESMO -> stringResource(R.string.erro_restricao_consigo)
    ErroEdicao.RESTRICAO_REPETIDA -> stringResource(R.string.erro_restricao_repetida)
}
