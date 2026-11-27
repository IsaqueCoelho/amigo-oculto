package com.cdi.amigooculto.ui.revelacao

import android.view.WindowManager
import androidx.activity.compose.BackHandler
import androidx.activity.compose.LocalActivity
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.domain.ProtetorPin
import com.cdi.amigooculto.domain.SituacaoRevelacao
import com.cdi.amigooculto.ui.componentes.CarregandoTela
import com.cdi.amigooculto.ui.componentes.Icone
import com.cdi.amigooculto.ui.componentes.MensagemTela
import com.cdi.amigooculto.ui.componentes.Raspadinha
import com.cdi.amigooculto.ui.componentes.TopoNeon
import com.cdi.amigooculto.ui.tema.LocalEfeitos
import com.cdi.amigooculto.ui.tema.estiloLetreiro

@Composable
fun RevelacaoTela(viewModel: RevelacaoViewModel, onSair: () -> Unit) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }

    ProtegerTela()
    // Se o app for para segundo plano, nada fica aberto na tela.
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) { viewModel.esconder() }
    BackHandler(enabled = estado !is RevelacaoUiState.Escolha && estado !is RevelacaoUiState.Indisponivel) {
        viewModel.esconder()
    }

    val aviso = when (val e = estado) {
        is RevelacaoUiState.Escolha -> e.aviso
        is RevelacaoUiState.Raspadinha -> e.aviso
        else -> null
    }
    val textoPinSalvo = stringResource(R.string.revelar_pin_salvo)
    val textoErroSalvar = stringResource(R.string.erro_salvar)
    LaunchedEffect(aviso) {
        if (aviso == null) return@LaunchedEffect
        snackbar.showSnackbar(if (aviso == AvisoRevelacao.PIN_SALVO) textoPinSalvo else textoErroSalvar)
        viewModel.avisoExibido()
    }

    val efeitos = LocalEfeitos.current
    Scaffold(
        topBar = {
            val titulo = (estado as? RevelacaoUiState.Escolha)?.nomeGrupo ?: stringResource(R.string.revelar_titulo)
            TopoNeon(titulo = titulo, onVoltar = if (estado is RevelacaoUiState.Escolha || estado is RevelacaoUiState.Indisponivel) onSair else viewModel::esconder)
        },
        snackbarHost = { SnackbarHost(snackbar) },
        containerColor = Color.Transparent,
        modifier = Modifier.background(efeitos.ceu),
    ) { padding ->
        Box(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
            when (val e = estado) {
                RevelacaoUiState.Carregando -> CarregandoTela()
                is RevelacaoUiState.Indisponivel -> Indisponivel(e.motivo, onSair)
                is RevelacaoUiState.Escolha -> Escolha(e, viewModel::escolher, onSair)
                is RevelacaoUiState.Confirmacao -> Confirmacao(e, viewModel::confirmarIdentidade, viewModel::esconder)
                is RevelacaoUiState.JaViu -> JaViu(e, viewModel::esconder)
                is RevelacaoUiState.PedirPin -> PedirPin(e, viewModel)
                is RevelacaoUiState.Raspadinha -> key(e.pessoa.id) { TelaRaspadinha(e, viewModel) }
            }
        }
    }
}

/** Impede print e gravação de tela e esconde o conteúdo na lista de apps recentes. */
@Composable
private fun ProtegerTela() {
    val janela = LocalActivity.current?.window
    DisposableEffect(janela) {
        janela?.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
        onDispose { janela?.clearFlags(WindowManager.LayoutParams.FLAG_SECURE) }
    }
}

@Composable
private fun Painel(modifier: Modifier = Modifier, conteudo: @Composable () -> Unit) {
    Column(
        modifier
            .fillMaxSize()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) { conteudo() }
}

@Composable
private fun TextoCeu(texto: String, modifier: Modifier = Modifier, estilo: androidx.compose.ui.text.TextStyle = MaterialTheme.typography.bodyLarge) {
    Text(texto, style = estilo, color = LocalEfeitos.current.textoSobreCeu, textAlign = TextAlign.Center, modifier = modifier.fillMaxWidth())
}

@Composable
private fun Indisponivel(motivo: MotivoIndisponivel, onSair: () -> Unit) {
    Box(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        val (titulo, texto) = when (motivo) {
            MotivoIndisponivel.ERRO_LEITURA -> R.string.erro_leitura_titulo to R.string.erro_leitura_texto
            MotivoIndisponivel.GRUPO_INEXISTENTE -> R.string.grupo_nao_encontrado_titulo to R.string.grupo_nao_encontrado_texto
            MotivoIndisponivel.SEM_SORTEIO -> R.string.revelar_sem_sorteio_titulo to R.string.revelar_sem_sorteio_texto
        }
        MensagemTela(
            icone = R.drawable.ic_error,
            titulo = stringResource(titulo),
            texto = stringResource(texto),
            acao = stringResource(R.string.acao_voltar),
            onAcao = onSair,
        )
    }
}

@Composable
private fun Escolha(e: RevelacaoUiState.Escolha, onEscolher: (String) -> Unit, onSair: () -> Unit) {
    Painel {
        TextoCeu(
            stringResource(R.string.revelar_quem_e_voce),
            Modifier.semantics { heading() },
            estiloLetreiro(MaterialTheme.typography.displaySmall),
        )
        TextoCeu(stringResource(R.string.revelar_instrucao))
        TextoCeu(
            stringResource(R.string.grupo_progresso, e.vistos, e.pessoas.size),
            estilo = MaterialTheme.typography.titleMedium,
        )
        if (e.todosViram) {
            Card(
                Modifier.fillMaxWidth().semantics { liveRegion = LiveRegionMode.Polite },
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer),
            ) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.revelar_todos_viram_titulo), style = MaterialTheme.typography.titleLarge)
                    Text(stringResource(R.string.revelar_todos_viram_texto), style = MaterialTheme.typography.bodyMedium)
                    Button(onClick = onSair, modifier = Modifier.align(Alignment.End)) { Text(stringResource(R.string.acao_concluir)) }
                }
            }
        }
        e.pessoas.forEach { p -> BotaoPessoa(p, onClick = { onEscolher(p.id) }) }
    }
}

@Composable
private fun BotaoPessoa(p: PessoaRevelacao, onClick: () -> Unit) {
    val (situacao, icone) = when (p.situacao) {
        SituacaoRevelacao.NAO_VIU -> stringResource(R.string.revelar_situacao_nao_viu) to null
        SituacaoRevelacao.VIU_SEM_PIN -> stringResource(R.string.revelar_situacao_viu) to R.drawable.ic_check
        SituacaoRevelacao.VIU_COM_PIN -> stringResource(R.string.revelar_situacao_viu_pin) to R.drawable.ic_lock
    }
    Card(
        Modifier
            .fillMaxWidth()
            .clickable(onClickLabel = stringResource(R.string.revelar_sou_eu_rotulo), onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh),
    ) {
        Row(
            Modifier.heightIn(min = 64.dp).padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(Modifier.weight(1f)) {
                Text(p.nome, style = MaterialTheme.typography.titleLarge)
                Text(situacao, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (icone != null) Icone(icone, null, tint = MaterialTheme.colorScheme.secondary)
        }
    }
}

@Composable
private fun Confirmacao(e: RevelacaoUiState.Confirmacao, onSim: () -> Unit, onNao: () -> Unit) {
    Painel {
        Spacer(Modifier.height(24.dp))
        TextoCeu(
            stringResource(R.string.revelar_voce_e, e.pessoa.nome),
            Modifier.semantics { heading() },
            estiloLetreiro(MaterialTheme.typography.displaySmall),
        )
        TextoCeu(stringResource(R.string.revelar_confirmar_texto))
        Spacer(Modifier.height(8.dp))
        Button(onClick = onSim, enabled = !e.registrando, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            if (e.registrando) {
                CircularProgressIndicator(Modifier.size(20.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(12.dp))
            }
            Text(stringResource(R.string.revelar_sim_sou_eu))
        }
        OutlinedButton(
            onClick = onNao,
            enabled = !e.registrando,
            modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp),
        ) {
            Text(stringResource(R.string.revelar_nao_sou), color = LocalEfeitos.current.textoSobreCeu)
        }
    }
}

@Composable
private fun JaViu(e: RevelacaoUiState.JaViu, onVoltar: () -> Unit) {
    Painel {
        Spacer(Modifier.height(24.dp))
        Icone(R.drawable.ic_block, null, Modifier.size(56.dp), tint = LocalEfeitos.current.textoSobreCeu)
        TextoCeu(
            stringResource(R.string.revelar_ja_viu_titulo, e.pessoa.nome),
            Modifier.semantics { heading() },
            MaterialTheme.typography.headlineSmall,
        )
        TextoCeu(stringResource(R.string.revelar_ja_viu_texto))
        Button(onClick = onVoltar, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
            Text(stringResource(R.string.revelar_voltar_lista))
        }
    }
}

@Composable
private fun PedirPin(e: RevelacaoUiState.PedirPin, vm: RevelacaoViewModel) {
    Painel {
        Spacer(Modifier.height(24.dp))
        Icone(R.drawable.ic_lock, null, Modifier.size(48.dp), tint = LocalEfeitos.current.textoSobreCeu)
        TextoCeu(
            stringResource(R.string.revelar_pin_titulo, e.pessoa.nome),
            Modifier.semantics { heading() },
            MaterialTheme.typography.headlineSmall,
        )
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                val erro = when (e.erro) {
                    null -> null
                    ErroPin.INCOMPLETO -> stringResource(R.string.revelar_pin_incompleto)
                    ErroPin.NAO_CONFERE -> stringResource(R.string.revelar_pin_nao_confere)
                    ErroPin.INCORRETO -> pluralStringResource(
                        R.plurals.revelar_pin_incorreto,
                        e.tentativasRestantes ?: 0,
                        e.tentativasRestantes ?: 0,
                    )
                    ErroPin.BLOQUEADO -> pluralStringResource(
                        R.plurals.revelar_pin_bloqueado,
                        e.segundosBloqueio.toInt(),
                        e.segundosBloqueio.toInt(),
                    )
                }
                CampoPin(
                    valor = e.pin,
                    onValor = vm::alterarPin,
                    rotulo = stringResource(R.string.revelar_pin_rotulo),
                    erro = erro,
                    onConcluir = vm::verificarPin,
                )
                Button(onClick = vm::verificarPin, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                    Text(stringResource(R.string.revelar_ver_resultado))
                }
                TextButton(onClick = vm::esconder, modifier = Modifier.fillMaxWidth()) {
                    Text(stringResource(R.string.revelar_voltar_lista))
                }
            }
        }
    }
}

@Composable
private fun CampoPin(valor: String, onValor: (String) -> Unit, rotulo: String, erro: String?, onConcluir: () -> Unit) {
    OutlinedTextField(
        value = valor,
        onValueChange = onValor,
        label = { Text(rotulo) },
        isError = erro != null,
        supportingText = {
            Text(
                erro ?: stringResource(R.string.revelar_pin_ajuda, ProtetorPin.TAMANHO),
                modifier = if (erro != null) Modifier.semantics { liveRegion = LiveRegionMode.Polite } else Modifier,
            )
        },
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword, imeAction = ImeAction.Done),
        keyboardActions = KeyboardActions(onDone = { onConcluir() }),
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun TelaRaspadinha(e: RevelacaoUiState.Raspadinha, vm: RevelacaoViewModel) {
    val efeitos = LocalEfeitos.current
    Painel {
        TextoCeu(
            stringResource(R.string.revelar_voce_tirou, e.pessoa.nome),
            Modifier.semantics { heading() },
            MaterialTheme.typography.headlineSmall,
        )
        Raspadinha(
            revelado = e.revelado,
            onRevelar = vm::revelar,
            textoCapa = stringResource(R.string.revelar_raspe_aqui),
            descricaoAcessivel = stringResource(R.string.revelar_raspadinha_descricao),
            rotuloAcao = stringResource(R.string.revelar_sem_raspar),
        ) {
            val escala = remember { Animatable(0.6f) }
            LaunchedEffect(e.revelado) {
                if (e.revelado) escala.animateTo(1f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
            }
            Text(
                e.tirado,
                style = estiloLetreiro(MaterialTheme.typography.displayLarge, efeitos.brilho),
                color = MaterialTheme.colorScheme.primary,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .padding(24.dp)
                    .scale(if (e.revelado) escala.value else 1f)
                    .semantics { liveRegion = LiveRegionMode.Assertive },
            )
        }
        if (!e.revelado) {
            TextoCeu(stringResource(R.string.revelar_dica_raspar))
            OutlinedButton(onClick = vm::revelar, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                Text(stringResource(R.string.revelar_sem_raspar), color = efeitos.textoSobreCeu)
            }
        } else {
            TextoCeu(stringResource(R.string.revelar_segredo))
            if (!e.temPin) {
                OutlinedButton(onClick = vm::abrirCriacaoPin, modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp)) {
                    Icone(R.drawable.ic_lock, null, tint = efeitos.textoSobreCeu)
                    Spacer(Modifier.width(8.dp))
                    Text(stringResource(R.string.revelar_criar_pin), color = efeitos.textoSobreCeu)
                }
            }
            Button(onClick = vm::esconder, modifier = Modifier.fillMaxWidth().heightIn(min = 56.dp)) {
                Text(stringResource(R.string.revelar_esconder))
            }
        }
    }

    e.criacaoPin?.let { c ->
        AlertDialog(
            onDismissRequest = vm::fecharCriacaoPin,
            title = { Text(stringResource(R.string.revelar_criar_pin_titulo)) },
            text = {
                Column(Modifier.verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.revelar_criar_pin_texto))
                    val erro = when (c.erro) {
                        ErroPin.INCOMPLETO -> stringResource(R.string.revelar_pin_incompleto)
                        ErroPin.NAO_CONFERE -> stringResource(R.string.revelar_pin_nao_confere)
                        else -> null
                    }
                    CampoPin(c.pin, { vm.alterarCriacaoPin(it, c.confirmacao) }, stringResource(R.string.revelar_pin_rotulo), null, {})
                    CampoPin(
                        c.confirmacao,
                        { vm.alterarCriacaoPin(c.pin, it) },
                        stringResource(R.string.revelar_pin_confirmar),
                        erro,
                        vm::salvarPin,
                    )
                }
            },
            confirmButton = { TextButton(onClick = vm::salvarPin) { Text(stringResource(R.string.acao_salvar)) } },
            dismissButton = { TextButton(onClick = vm::fecharCriacaoPin) { Text(stringResource(R.string.acao_cancelar)) } },
        )
    }
}
