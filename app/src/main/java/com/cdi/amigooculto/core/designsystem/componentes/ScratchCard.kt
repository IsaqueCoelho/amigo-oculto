package com.cdi.amigooculto.core.designsystem.componentes

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.State
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.designsystem.theme.GlowMode
import com.cdi.amigooculto.core.designsystem.theme.brilhoDeCaixa
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/**
 * Raspadinha (DS §5.3, tela 9, ADR-7): raspa uma película opaca sobre um [content] qualquer. O componente **não
 * conhece o domínio**: o segredo chega só como o `@Composable` de [content], nunca como texto nem como estado, e não
 * passa por `rememberSaveable`. Só pode ser usada dentro de uma `TelaSegura` (a tela que a usa cuida disso).
 *
 * Quem decide quando o [content] existe é o chamador: enquanto for `null` a película **não apaga** (alfa 1, nenhum
 * pixel do conteúdo) e, depois de o 1º toque ser entregue, mostra o indicador e "Só um instante…". Quando passa a
 * existir, o mesmo traço passa a apagar; ao raspar mais de 55 %, ou se o toque veio de "Revelar sem raspar", a
 * película some em `reveal` (480 ms) e o conteúdo salta (`spring.reveal`, 0,92 → 1).
 *
 * - [onFirstTouch] é chamado **exatamente uma vez**, no 1º `pointerDown` na película, no toque em
 *   [ScratchCardRevealButton] ou na ação de acessibilidade "Revelar", em qualquer combinação (guarda em [state]).
 * - [armed]: o chamador já recebeu o 1º toque (p. ex. depois de girar a tela): o cartão nasce tocado e não chama
 *   [onFirstTouch] de novo.
 * - [onRevealAnimationEnd] dispara uma vez quando a película terminou de sumir (nunca num cartão que já nasce revelado:
 *   veja [ScratchCardState]).
 * - Uma luz por tela: o cartão revelado acende (`glow.hero` no escuro, sombra pintada no claro, halo plano no modo
 *   econômico). Se a tela tem um [NeonSign], passe `lit = !state.revealing` a ele para apagar o brilho do letreiro.
 *
 * Acessibilidade: antes de revelar o conteúdo fica **fora** da árvore de semântica (nem texto, nem descrição) e o
 * cartão é um botão ("Raspadinha. Raspe com o dedo ou use Revelar sem raspar") com a ação "Revelar"; com o leitor de
 * tela ligado a película diz "Toque duas vezes para revelar". Depois de revelar, o foco vai para o conteúdo.
 * Com "Remover animações": sem dica, sem salto, a película some num fade de 120 ms.
 */
@Suppress("LongParameterList") // TASK-011: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun ScratchCard(
    content: (@Composable () -> Unit)?,
    onFirstTouch: () -> Unit,
    modifier: Modifier = Modifier,
    state: ScratchCardState = rememberScratchCardState(),
    armed: Boolean = false,
    onRevealAnimationEnd: () -> Unit = {},
    texts: ScratchCardTexts = scratchCardTexts(),
) {
    val ready = content != null
    SideEffect {
        state.onFirstTouch = onFirstTouch
        if (armed) state.markArmed()
    }
    val aoFim by rememberUpdatedState(onRevealAnimationEnd)
    if (ready && state.skipScratch) {
        LaunchedEffect(Unit) { state.startReveal() }
    }
    val animacoes = rememberAnimacoesDaRevelacao(state) { aoFim() }
    val glowAlpha = animateFloatAsState(
        targetValue = if (state.revealing) 1f else 0f,
        animationSpec = tween(if (AmigoTheme.motion.reduceMotion) AmigoTheme.motion.fade else AmigoTheme.motion.reveal),
        label = "brilhoDoCartao",
    )
    val raio = AmigoTheme.radius.lg
    val forma = remember(raio) { BilheteShape(cantos = raio, entalhe = ScratchCardDefaults.Notch) }
    Box(modifier = modifier.widthIn(max = AmigoTheme.layout.raspadinhaMaxWidth).fillMaxWidth()) {
        BrilhoDoCartao(forma, glowAlpha)
        CorpoDoCartao(state, content, ready, forma, animacoes, texts)
    }
}

@Composable
private fun BoxScope.BrilhoDoCartao(forma: BilheteShape, alfa: State<Float>) {
    Box(
        modifier = Modifier
            .matchParentSize()
            .graphicsLayer { this.alpha = alfa.value }
            .brilhoDeCaixa(
                glow = AmigoTheme.glow,
                nivel = AmigoTheme.glow.hero,
                cor = AmigoTheme.componentColors.raspadinhaGlow,
                forma = forma,
                escuro = AmigoTheme.escuro,
            ),
    )
}

@Suppress("LongParameterList") // TASK-011: composable interno que junta os estados do cartao num so lugar.
@Composable
private fun CorpoDoCartao(
    state: ScratchCardState,
    content: (@Composable () -> Unit)?,
    ready: Boolean,
    forma: BilheteShape,
    animacoes: AnimacoesDaRevelacao,
    texts: ScratchCardTexts,
) {
    val c = AmigoTheme.componentColors
    val esperando = rememberEsperando(state.touched && !ready)
    val leitorDeTela = rememberLeitorDeTelaLigado()
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .alturaMinimaPorAspecto(AmigoTheme.layout.raspadinhaAspect)
            .shadow(AmigoTheme.elevation.sombra(NIVEL_DE_ELEVACAO), forma)
            .background(c.raspadinhaCard, forma)
            .border(1.dp, c.raspadinhaBorder, forma)
            .clip(forma)
            .then(
                if (state.revealing) {
                    Modifier
                } else {
                    Modifier.clearAndSetSemantics { descreverCartao(state, texts, esperando) }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        ConteudoDoCartao(state, content, ready, animacoes.nameScale.value)
        if (!state.revealed) {
            ScratchFilm(
                state = state,
                ready = ready,
                waiting = esperando,
                screenReader = leitorDeTela,
                texts = texts,
                hint = animacoes.hint.asState(),
                sheen = animacoes.sheen.asState(),
                alpha = animacoes.filmAlpha.asState(),
                modifier = Modifier.matchParentSize(),
            )
        }
    }
}

/** O cartão antes de revelar é um botão: descrição fixa, ação "Revelar" e nada do conteúdo. */
private fun SemanticsPropertyReceiver.descreverCartao(
    state: ScratchCardState,
    texts: ScratchCardTexts,
    esperando: Boolean,
) {
    role = Role.Button
    contentDescription = texts.description
    if (esperando) stateDescription = texts.wait
    onClick(label = texts.revealAction) {
        state.revealWithoutScratching()
        true
    }
    customActions = listOf(
        CustomAccessibilityAction(texts.revealAction) {
            state.revealWithoutScratching()
            true
        },
    )
}

/** O conteúdo sob a película: fora da semântica até a revelação, e com o foco depois dela. */
@Composable
private fun ConteudoDoCartao(
    state: ScratchCardState,
    content: (@Composable () -> Unit)?,
    ready: Boolean,
    escala: Float,
) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(state.revealing, ready) {
        if (state.revealing && ready) foco.requestFocus()
    }
    Box(
        modifier = Modifier
            .padding(horizontal = AmigoTheme.spacing.s8, vertical = AmigoTheme.spacing.s6)
            .graphicsLayer {
                scaleX = escala
                scaleY = escala
            }
            .focusRequester(foco)
            .focusProperties { canFocus = state.revealing }
            .focusable()
            .then(if (state.revealing) Modifier.semantics(mergeDescendants = true) {} else Modifier),
        contentAlignment = Alignment.Center,
    ) {
        content?.invoke()
    }
}

/** Botão "Revelar sem raspar" (DS §5.3): fica no calçadão, conta como 1º toque e some depois de revelar. */
@Composable
fun ScratchCardRevealButton(
    state: ScratchCardState,
    modifier: Modifier = Modifier,
    texts: ScratchCardTexts = scratchCardTexts(),
) {
    if (state.revealing) return
    AmigoButton(
        texto = texts.revealWithoutScratching,
        onClick = state::revealWithoutScratching,
        modifier = modifier,
        variante = AmigoButtonVariant.Texto,
    )
}

/** As animações da revelação, ligadas ao [ScratchCardState.revealing]. */
private class AnimacoesDaRevelacao(
    val filmAlpha: Animatable<Float, AnimationVector1D>,
    val nameScale: Animatable<Float, AnimationVector1D>,
    val sheen: Animatable<Float, AnimationVector1D>,
    val hint: Animatable<Float, AnimationVector1D>,
)

@Composable
private fun rememberAnimacoesDaRevelacao(state: ScratchCardState, aoFim: () -> Unit): AnimacoesDaRevelacao {
    val movimento = AmigoTheme.motion
    val reduzido = movimento.reduceMotion
    val plano = AmigoTheme.glow.mode == GlowMode.Flat
    val animacoes = remember {
        AnimacoesDaRevelacao(
            filmAlpha = Animatable(1f),
            nameScale = Animatable(if (reduzido || state.revealed) 1f else NAME_SCALE_START),
            sheen = Animatable(0f),
            hint = Animatable(0f),
        )
    }
    val fim by rememberUpdatedState(aoFim)
    LaunchedEffect(state.revealing) {
        // O cartão que já nasceu revelado não tem película para sumir nem salto do nome: quem o usa anima a entrada.
        if (!state.revealing || state.revealed) return@LaunchedEffect
        coroutineScope {
            if (!reduzido) {
                launch { animacoes.nameScale.animateTo(1f, movimento.springReveal()) }
                if (!plano) {
                    launch { animacoes.sheen.animateTo(1f, tween(movimento.reveal, easing = movimento.standard)) }
                }
            }
            val duracao = if (reduzido) movimento.fade else movimento.reveal
            animacoes.filmAlpha.animateTo(0f, tween(duracao, easing = movimento.standard))
        }
        state.revealed = true
        fim()
    }
    LaunchedEffect(state.touched, reduzido) {
        if (state.touched || reduzido) {
            animacoes.hint.snapTo(0f)
            return@LaunchedEffect
        }
        delay(ScratchCardDefaults.HINT_DELAY_MS)
        repeat(ScratchCardDefaults.HINT_CYCLES) {
            animacoes.hint.animateTo(1f, tween(movimento.hint, easing = movimento.standard))
            animacoes.hint.snapTo(0f)
        }
    }
    return animacoes
}

/** O indicador de "gravando" só aparece se a espera passar de 150 ms. */
@Composable
private fun rememberEsperando(esperando: Boolean): Boolean {
    var visivel by remember { mutableStateOf(false) }
    LaunchedEffect(esperando) {
        if (esperando) {
            delay(ScratchCardDefaults.WAIT_DELAY_MS)
            visivel = true
        } else {
            visivel = false
        }
    }
    return visivel && esperando
}

/** O leitor de tela (exploração por toque) está ligado? Acompanha o sistema. */
@Composable
private fun rememberLeitorDeTelaLigado(): Boolean {
    val contexto = LocalContext.current
    val gerente = remember(contexto) {
        contexto.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    }
    var ligado by remember { mutableStateOf(gerente.isTouchExplorationEnabled) }
    DisposableEffect(gerente) {
        val ouvinte = AccessibilityManager.TouchExplorationStateChangeListener { ligado = it }
        gerente.addTouchExplorationStateChangeListener(ouvinte)
        onDispose { gerente.removeTouchExplorationStateChangeListener(ouvinte) }
    }
    return ligado
}

/** A altura nunca é menor que a largura sobre o [aspecto] (4:3), e cresce com o conteúdo. */
private fun Modifier.alturaMinimaPorAspecto(aspecto: Float): Modifier = layout { medida, restricoes ->
    val minimo = (restricoes.maxWidth / aspecto).roundToInt()
    val peca = medida.measure(restricoes.copy(minHeight = maxOf(restricoes.minHeight, minimo)))
    layout(peca.width, peca.height) { peca.placeRelative(0, 0) }
}

/** Nível 4 do §4.5: a raspadinha é o container mais alto (sombra de 8 dp no claro, nenhuma no escuro). */
private const val NIVEL_DE_ELEVACAO = 4

private const val NAME_SCALE_START = 0.92f
