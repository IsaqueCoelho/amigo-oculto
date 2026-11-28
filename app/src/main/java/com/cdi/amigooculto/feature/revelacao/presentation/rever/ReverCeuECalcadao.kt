package com.cdi.amigooculto.feature.revelacao.presentation.rever

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.ScratchCard
import com.cdi.amigooculto.core.designsystem.componentes.rememberScratchCardState
import com.cdi.amigooculto.core.designsystem.theme.AmigoMotion
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.revelacao.presentation.vez.AvisoDoCeu
import com.cdi.amigooculto.feature.revelacao.presentation.vez.ConteudoDoCartao
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/** Escala de entrada do cartão (0,92 → 1, `spring.reveal`): é a do nome na Revelação, a que a spec chama de salto. */
private const val ESCALA_DE_ENTRADA = 0.92f

/**
 * O céu da tela 15. Digitando, conferindo, errado e bloqueado mostram o título; ao acertar, o título sai em fade `fast`
 * e o cartão **já revelado** entra (spec, *Movimento*: "casas somem; cartão entra sem película, salta e brilha").
 *
 * - [campo] é o último estado com campo: o título que está saindo precisa do nome de quem revê, que o estado novo
 *   ([ReverUiState.Revisto], [ReverUiState.Saindo]) já não leva;
 * - o título é público (o nome de quem revê) e pode demorar o fade para sair; o **nome sorteado** nunca: o cartão só
 *   existe enquanto o estado é [ReverUiState.Revisto], sem animação de saída, e some no mesmo quadro de Voltar,
 *   Esconder e ON_STOP.
 */
@Composable
internal fun CeuDoRever(estado: ReverUiState, campo: ReverUiState?, leitorLigado: Boolean) {
    Box(modifier = Modifier.fillMaxWidth()) {
        AnimatedVisibility(
            visible = estado.campoDoPin() != null,
            modifier = Modifier.fillMaxWidth(),
            enter = EnterTransition.None,
            exit = fadeOut(tween(AmigoTheme.motion.fade)),
        ) {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                CorpoDoCampo(nome = campo?.nomeDeQuemReve().orEmpty(), leitorLigado = leitorLigado)
            }
        }
        if (estado is ReverUiState.Revisto) CorpoDoRevisto(estado.amigo)
    }
}

/** O céu enquanto a pessoa digita: kicker (quem revê), título, subtítulo e, só com TalkBack, o aviso do fone. */
@Composable
private fun CorpoDoCampo(nome: String, leitorLigado: Boolean) {
    Text(
        text = nome,
        color = AmigoTheme.colors.onSkyVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = stringResource(R.string.rever_titulo),
        modifier = Modifier.semantics { heading() },
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineSmall,
    )
    Text(
        text = stringResource(R.string.rever_subtitulo),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
    )
    if (leitorLigado) AvisoDoCeu(AmigoIcons.Info, stringResource(R.string.revelacao_confirmar_aviso_fone))
}

/**
 * O céu depois de acertar: o cartão **sem película** ("Você tirou" + nome) e "Esconda antes de passar o celular.". O
 * cartão nasce já revelado no primeiro quadro (`jaRevelado`): nenhum quadro desenha a película nem diz "Raspadinha…", e
 * o nome está na composição desde então (também depois de girar a tela: quem guarda o nome é o ViewModel, nunca o
 * cartão). A entrada (esperar as casas saírem, depois fade e salto) é só desenho por cima.
 */
@Composable
private fun CorpoDoRevisto(amigo: String) {
    val cartao = rememberScratchCardState(jaRevelado = true)
    val entrada = rememberEntradaDoCartao()
    Column(
        modifier = Modifier.fillMaxWidth().graphicsLayer { alpha = entrada.alfa.value },
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ScratchCard(
            content = { ConteudoDoCartao(amigo) },
            onFirstTouch = {},
            modifier = Modifier.graphicsLayer {
                scaleX = entrada.escala.value
                scaleY = entrada.escala.value
            },
            state = cartao,
        )
        Text(
            text = stringResource(R.string.rever_esconda),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

/** A entrada do cartão: a opacidade e a escala, animadas só por desenho (o cartão já está na composição). */
private class EntradaDoCartao(
    val alfa: Animatable<Float, AnimationVector1D>,
    val escala: Animatable<Float, AnimationVector1D>,
)

/**
 * Espera as casas saírem (`fade`, 120 ms) e então o cartão aparece em fade e "salta" (`spring.reveal`, 0,92 → 1). Com
 * "Remover animações" só o fade de 120 ms, sem salto.
 */
@Composable
private fun rememberEntradaDoCartao(): EntradaDoCartao {
    val movimento = AmigoTheme.motion
    val reduzido = movimento.reduceMotion
    val entrada = remember {
        EntradaDoCartao(Animatable(0f), Animatable(if (reduzido) 1f else ESCALA_DE_ENTRADA))
    }
    LaunchedEffect(Unit) {
        delay(movimento.fade.toLong())
        coroutineScope {
            if (!reduzido) launch { entrada.escala.animateTo(1f, movimento.springReveal()) }
            entrada.alfa.animateTo(1f, tween(if (reduzido) movimento.fade else movimento.base))
        }
    }
    return entrada
}

/** O que o calçadão mostra: o campo, "Esconder e passar" (depois de acertar) ou nada (carregando e saindo). */
private enum class AcaoDoCalcadao { Campo, Esconder, Nenhuma }

/**
 * O calçadão da tela 15: o campo enquanto a pessoa digita e "Esconder e passar" depois de acertar. As casas saem em
 * fade `fast` **antes** de o botão entrar (fade-through), e o campo já está vazio: o PIN nunca fica à vista depois de
 * conferido. Os demais estados trocam o conteúdo do campo sem animar a troca (o foco e o teclado não piscam).
 */
@Composable
internal fun CalcadaoDoRever(estado: ReverUiState, campo: ReverUiState?, acoes: ReverAcoes) {
    val movimento = AmigoTheme.motion
    val alvo = when {
        estado is ReverUiState.Revisto -> AcaoDoCalcadao.Esconder
        estado.campoDoPin() != null -> AcaoDoCalcadao.Campo
        else -> AcaoDoCalcadao.Nenhuma
    }
    AnimatedContent(
        targetState = alvo,
        modifier = Modifier.fillMaxWidth(),
        transitionSpec = { fadeThrough(movimento, aoAcertar = targetState == AcaoDoCalcadao.Esconder) },
        label = "calcadaoDoRever",
    ) { acao ->
        when (acao) {
            AcaoDoCalcadao.Campo -> campo?.let { ultimo ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
                ) { CampoDoRever(ultimo, acoes) }
            }

            AcaoDoCalcadao.Esconder ->
                AmigoButton(texto = stringResource(R.string.revelacao_vez_esconder), onClick = acoes.aoVoltar)

            AcaoDoCalcadao.Nenhuma -> Unit
        }
    }
}

/**
 * Ao acertar, as casas saem em `fast` e só então o botão entra (e o calçadão toma o tamanho novo); sem "Remover
 * animações", o mesmo com fades de 120 ms. Qualquer outra troca (entrar, sair) não anima.
 */
private fun fadeThrough(movimento: AmigoMotion, aoAcertar: Boolean): ContentTransform = if (aoAcertar) {
    ContentTransform(
        targetContentEnter = fadeIn(tween(movimento.fade, delayMillis = movimento.fade)),
        initialContentExit = fadeOut(tween(movimento.fade)),
        sizeTransform = SizeTransform(clip = false) { _, _ -> snap(delayMillis = movimento.fade) },
    )
} else {
    ContentTransform(
        targetContentEnter = EnterTransition.None,
        initialContentExit = ExitTransition.None,
        sizeTransform = SizeTransform(clip = false) { _, _ -> snap() },
    )
}
