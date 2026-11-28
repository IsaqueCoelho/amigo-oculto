package com.cdi.amigooculto.feature.revelacao.presentation.vez

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.cdi.amigooculto.core.designsystem.theme.AmigoMotion
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.ui.AoSairDoPrimeiroPlano
import com.cdi.amigooculto.core.ui.TelaSegura

/** Escala de entrada da "luz que muda" (0,96 → 1): é a do `TransicoesDeTela`, que o app aplica entre destinos. */
private const val ESCALA_DA_LUZ = 0.96f

/**
 * Liga o [VezViewModel] à tela e ao sistema:
 *
 * - [AoSairDoPrimeiroPlano] manda o ON_STOP (que nunca é girar a tela) ao ViewModel, que tira o nome e volta à
 *   Passagem;
 * - um `BackHandler` (sem prévia de Voltar preditivo, que encolheria a tela com o nome à mostra) cobre o passo do PIN e
 *   a raspadinha em diante; na identidade vale o Voltar do Navigation, com prévia;
 * - o estado é coletado **sem** atrelar ao ciclo de vida: parada, a composição ainda reflete o ViewModel e o nome já
 *   não está nela quando a tela volta.
 *
 * [aoSair] leva ao [DestinoDaVez]; quem navega é o grafo.
 */
@Composable
fun VezRoute(viewModel: VezViewModel, aoSair: (DestinoDaVez) -> Unit, modifier: Modifier = Modifier) {
    val estado by viewModel.estado.collectAsState()
    val sair by rememberUpdatedState(aoSair)
    LaunchedEffect(viewModel) { viewModel.saidas.collect { destino -> sair(destino) } }
    AoSairDoPrimeiroPlano(viewModel::aoParar)
    BackHandler(enabled = estado.naTelaSegura, onBack = viewModel::voltar)
    VezScreen(
        estado = estado,
        acoes = VezAcoes(
            aoVoltar = viewModel::voltar,
            aoConfirmar = viewModel::confirmar,
            aoPrimeiroToque = viewModel::aoPrimeiroToque,
            aoEsconder = viewModel::esconder,
            aoRevelarComPin = viewModel::revelarComPin,
            aoPular = viewModel::pular,
            aoMostrarPin = viewModel::mostrarPin,
        ),
        modifier = modifier,
    )
}

/** As três "luzes" do destino: a identidade (sem segredo), o passo do PIN e a raspadinha (ambos na `TelaSegura`). */
private enum class LuzDaVez { Confirmacao, CriandoPin, Raspadinha }

/**
 * O destino da vez: a identidade (tela 8, passo 1), o passo "Crie um PIN" (passo 2) e a raspadinha (tela 9); do passo do
 * PIN ao último quadro da raspadinha ele fica dentro da [TelaSegura]. A troca é o fade-through "a luz muda" (spec,
 * *Movimento*); com "Remover animações", só fade de 120 ms. [VezUiState.Carregando] não desenha nada além do céu. Ao
 * voltar do passo do PIN para a identidade a flag só cai depois de o campo sair da composição.
 */
@Composable
fun VezScreen(estado: VezUiState, acoes: VezAcoes, modifier: Modifier = Modifier) {
    val luz = when {
        estado.naRaspadinha -> LuzDaVez.Raspadinha
        estado is VezUiState.CriandoPin -> LuzDaVez.CriandoPin
        else -> LuzDaVez.Confirmacao
    }
    // O nome de quem revela é público e só chega na confirmação: a saída da confirmação ainda precisa dele.
    var nome by remember { mutableStateOf<String?>(null) }
    (estado as? VezUiState.Confirmando)?.let { nome = it.nome }
    // O passo do PIN que está saindo precisa do último estado dele (o campo, já vazio), não do que o substituiu.
    var criando by remember { mutableStateOf<VezUiState.CriandoPin?>(null) }
    (estado as? VezUiState.CriandoPin)?.let { criando = it }
    val movimento = AmigoTheme.motion
    AnimatedContent(
        targetState = luz,
        modifier = modifier,
        transitionSpec = { luzQueMuda(movimento) },
        label = "luzDaVez",
    ) { alvo ->
        when (alvo) {
            LuzDaVez.Confirmacao -> ConfirmandoScreen(nome = nome, acoes = acoes)

            LuzDaVez.CriandoPin -> criando?.let { passo -> TelaSegura { CriandoPinScreen(passo, acoes) } }

            LuzDaVez.Raspadinha -> TelaSegura { RaspadinhaScreen(estado = estado, acoes = acoes) }
        }
    }
}

/** Sai em `fast` (120 ms) e entra em `base` (220 ms) com escala 0,96 → 1; sem animações, só fade de até 120 ms. */
private fun luzQueMuda(movimento: AmigoMotion): ContentTransform = if (movimento.reduceMotion) {
    fadeIn(tween(movimento.fade)) togetherWith fadeOut(tween(movimento.fade))
} else {
    (
        fadeIn(tween(movimento.base, delayMillis = movimento.fast)) +
            scaleIn(tween(movimento.base, delayMillis = movimento.fast), initialScale = ESCALA_DA_LUZ)
        ) togetherWith fadeOut(tween(movimento.fast))
}
