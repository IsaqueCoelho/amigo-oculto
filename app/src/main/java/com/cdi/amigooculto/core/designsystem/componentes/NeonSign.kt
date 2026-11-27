package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.withTransform
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cdi.amigooculto.core.designsystem.theme.AmigoGlow
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.designsystem.theme.GlowLevel
import com.cdi.amigooculto.core.designsystem.theme.GlowMode
import com.cdi.amigooculto.core.designsystem.theme.brilhoDeCaixa
import com.cdi.amigooculto.core.designsystem.theme.desenharHalo
import kotlin.math.max

/** O tom do letreiro (DS §5.1): `primary` (magenta no escuro, turquesa pintado atrás no claro) ou `tertiary`. */
enum class NeonTone { Primary, Tertiary }

/** O tamanho do letreiro: `Large` é o wordmark (`displayLarge`, brilho `hero`); `Medium` e `Small` usam o `sign`. */
enum class NeonSize { Large, Medium, Small }

/** Medidas e curvas do letreiro neon (DS §5.1, §4.8). */
object NeonSignDefaults {
    /** Espessura do "tubo" abaixo do texto. */
    val TuboEspessura: Dp = 3.dp

    /** Largura do tubo em relação à largura do texto. */
    const val TUBO_FRACAO: Float = 0.4f

    /** O letreiro nunca passa de 1,5× de escala de fonte (só ele): vale em qualquer API, ver [NeonSign]. */
    const val ESCALA_MAXIMA: Float = 1.5f

    /** Quanto o letreiro sobe ao entrar no tema claro. */
    val SobeNaEntrada: Dp = 8.dp

    private const val DURACAO_DO_CINTILAR_MS = 900f

    /** Pontos do cintilar (ms, alfa): 0 → 1 (60) → 0,35 (120) → 1 (200) → 0,6 (300) → 1 (420), de `motion.flicker`. */
    private val PontosDoCintilar = listOf(
        0f to 0f,
        60f to 1f,
        120f to 0.35f,
        200f to 1f,
        300f to 0.6f,
        420f to 1f,
        DURACAO_DO_CINTILAR_MS to 1f,
    )

    /**
     * Alfa do letreiro [fracao] (0 a 1) do caminho da entrada no tema escuro: sobe, cai a 0,35, sobe, cai a 0,6 e fica
     * em 1, tudo nos primeiros 420 ms dos 900 do `flicker` (três apagões, uma única vez).
     */
    fun alfaDoCintilar(fracao: Float): Float {
        val instante = fracao.coerceIn(0f, 1f) * DURACAO_DO_CINTILAR_MS
        val depois = PontosDoCintilar.indexOfFirst { it.first >= instante }
        if (depois <= 0) return PontosDoCintilar.first().second
        val (t0, a0) = PontosDoCintilar[depois - 1]
        val (t1, a1) = PontosDoCintilar[depois]
        return a0 + (a1 - a0) * (instante - t0) / (t1 - t0)
    }
}

/** Uma camada de brilho aceso do letreiro: [raio] do blur e [alfa] (um par de `glow.sign` ou `glow.hero`). */
internal class CamadaDeBrilho(val raio: Dp, val alfa: Float)

/** As camadas do [nivel] no modo aceso, da mais fina para a mais larga. */
internal fun camadasDoBrilho(nivel: GlowLevel): List<CamadaDeBrilho> =
    nivel.blurs.zip(nivel.alphas) { raio, alfa -> CamadaDeBrilho(raio, alfa) }

/**
 * Letreiro neon (DS §5.1): [text] em Righteous (`displayLarge/Medium/Small` por [size]) na cor do [tone], com o "tubo"
 * opcional (3 dp, 40 % da largura do texto) e o [kicker] opcional acima (`titleSmall` em `on-sky-variant`). Só texto
 * fixo do app, até 4 palavras, centralizado, nunca nome digitado.
 *
 * - **Aceso** (`AmigoTheme.glow.mode == Lit`, tema escuro): camadas de `glow.sign` (`glow.hero` no [NeonSize.Large]).
 * - **Pintado** (claro): sombra dura deslocada 2/2 dp (3/3 no wordmark) em `glow-*`, sem blur.
 * - **Plano** (aparelho modesto ou economia de bateria): contorno de 2 dp mais halo radial, sem blur.
 *
 * Entrada ([animateEntry], uma vez): no escuro cintila em `flicker` (900 ms); no claro faz fade e sobe 8 dp em
 * `base decelerate`; com "Remover animações" aparece direto num fade de 120 ms, sem cintilar. Uma luz por tela: o
 * chamador passa [lit] = `false` quando outra peça (a raspadinha revelada) acende, e o brilho apaga em `fast`. O
 * letreiro é um título para o leitor de tela; o tubo e o brilho são decorativos. A escala de fonte efetiva do
 * letreiro é limitada a 1,5× (abaixo da API 34 a escala é linear; a partir da 34 a não linear já fica abaixo disso).
 */
@Suppress("LongParameterList") // TASK-011: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun NeonSign(
    text: String,
    modifier: Modifier = Modifier,
    size: NeonSize = NeonSize.Medium,
    tone: NeonTone = NeonTone.Primary,
    kicker: String? = null,
    tube: Boolean = true,
    lit: Boolean = true,
    animateEntry: Boolean = true,
) {
    val cores = AmigoTheme.componentColors
    val cor = if (tone == NeonTone.Primary) cores.letreiroPrimaryText else cores.letreiroTertiaryText
    val corDoBrilho = if (tone == NeonTone.Primary) cores.letreiroPrimaryGlow else cores.letreiroTertiaryGlow
    val intensidade by animateFloatAsState(
        targetValue = if (lit) 1f else 0f,
        animationSpec = tween(AmigoTheme.motion.fast),
        label = "intensidadeDoLetreiro",
    )
    Column(
        modifier = modifier.entradaDoLetreiro(animateEntry),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        if (kicker != null) {
            Text(
                text = kicker,
                modifier = Modifier.padding(bottom = AmigoTheme.spacing.s2),
                color = AmigoTheme.colors.onSkyVariant,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.titleSmall,
            )
        }
        // O tubo mede 40 % da largura do texto: texto e tubo ficam numa coluna que tem a largura do texto.
        Column(modifier = Modifier.width(IntrinsicSize.Max), horizontalAlignment = Alignment.CenterHorizontally) {
            LimitarEscalaDaFonte { TextoDoLetreiro(text, size, cor, corDoBrilho, intensidade) }
            if (tube) Tubo(corDoBrilho, intensidade)
        }
    }
}

@Composable
private fun TextoDoLetreiro(text: String, size: NeonSize, cor: Color, corDoBrilho: Color, intensidade: Float) {
    val glow = AmigoTheme.glow
    val nivel = if (size == NeonSize.Large) glow.hero else glow.sign
    val escuro = AmigoTheme.escuro
    val estilo = when (size) {
        NeonSize.Large -> MaterialTheme.typography.displayLarge
        NeonSize.Medium -> MaterialTheme.typography.displayMedium
        NeonSize.Small -> MaterialTheme.typography.displaySmall
    }
    var layout by remember { mutableStateOf<TextLayoutResult?>(null) }
    Text(
        text = text,
        modifier = Modifier
            .drawBehind { layout?.let { desenharBrilho(it, glow, nivel, cor, corDoBrilho, intensidade, escuro) } }
            .semantics { heading() },
        color = cor,
        textAlign = TextAlign.Center,
        onTextLayout = { layout = it },
        style = estilo.semSombra(),
    )
}

private fun TextStyle.semSombra(): TextStyle = copy(shadow = null)

/** Desenha o brilho do modo corrente atrás do texto já medido em [layout]; o texto em si vem do `Text`. */
@Suppress("LongParameterList") // TASK-011: desenho interno, todos os parametros sao do mesmo brilho.
private fun DrawScope.desenharBrilho(
    layout: TextLayoutResult,
    glow: AmigoGlow,
    nivel: GlowLevel,
    corDoTexto: Color,
    cor: Color,
    intensidade: Float,
    escuro: Boolean,
) {
    if (intensidade <= 0f) return
    when (glow.mode) {
        GlowMode.Lit -> camadasDoBrilho(nivel).forEach { camada ->
            drawText(
                textLayoutResult = layout,
                color = corDoTexto,
                shadow = Shadow(
                    color = cor.copy(alpha = camada.alfa * intensidade),
                    offset = Offset.Zero,
                    blurRadius = camada.raio.toPx(),
                ),
            )
        }

        GlowMode.Painted -> drawText(
            textLayoutResult = layout,
            color = cor.copy(alpha = intensidade),
            topLeft = Offset(nivel.offsetX.toPx(), nivel.offsetY.toPx()),
        )

        GlowMode.Flat -> {
            haloDoLetreiro(cor, glow.flatHaloAlpha(escuro) * intensidade, glow.flatHaloRadius)
            drawText(
                textLayoutResult = layout,
                color = cor.copy(alpha = intensidade),
                // O traço é centrado no contorno do glifo: 4 dp deixam 2 dp para fora; o texto cobre os de dentro.
                drawStyle = Stroke(width = glow.flatStroke.toPx() * 2f, join = StrokeJoin.Round),
            )
        }
    }
}

/** Halo radial elíptico (o raio é [relativo] vezes o elemento) atrás do letreiro plano. */
private fun DrawScope.haloDoLetreiro(cor: Color, alfa: Float, relativo: Float) {
    val maior = max(size.width, size.height)
    if (maior <= 0f) return
    withTransform({ scale(size.width / maior, size.height / maior, pivot = center) }) {
        desenharHalo(cor, alfa, maior / 2f * relativo)
    }
}

@Composable
private fun Tubo(cor: Color, intensidade: Float) {
    val glow = AmigoTheme.glow
    Box(
        modifier = Modifier
            .padding(top = AmigoTheme.spacing.s2)
            .fillMaxWidth(NeonSignDefaults.TUBO_FRACAO)
            .height(NeonSignDefaults.TuboEspessura)
            .then(
                if (glow.mode != GlowMode.Flat && intensidade > 0f) {
                    Modifier.brilhoDeCaixa(
                        glow = glow,
                        nivel = glow.soft,
                        cor = cor.copy(alpha = intensidade),
                        forma = CircleShape,
                        escuro = AmigoTheme.escuro,
                    )
                } else {
                    Modifier
                },
            )
            .drawBehind {
                drawRoundRect(
                    color = cor,
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            },
    )
}

/** Entrada do letreiro: cintila no escuro, sobe e aparece no claro, só aparece com "Remover animações". */
@Composable
private fun Modifier.entradaDoLetreiro(animar: Boolean): Modifier {
    val movimento = AmigoTheme.motion
    val escuro = AmigoTheme.escuro
    val progresso = remember { Animatable(if (animar) 0f else 1f) }
    LaunchedEffect(animar) {
        if (!animar) {
            progresso.snapTo(1f)
            return@LaunchedEffect
        }
        val cintilando = escuro && !movimento.reduceMotion
        val duracao = when {
            movimento.reduceMotion -> movimento.fade
            escuro -> movimento.flicker
            else -> movimento.base
        }
        val curva = if (cintilando || movimento.reduceMotion) LinearEasing else movimento.decelerate
        progresso.animateTo(1f, tween(duracao, easing = curva))
    }
    val sobe = with(LocalDensity.current) { NeonSignDefaults.SobeNaEntrada.toPx() }
    return graphicsLayer {
        val p = progresso.value
        if (escuro && !movimento.reduceMotion) {
            alpha = NeonSignDefaults.alfaDoCintilar(p)
        } else {
            alpha = p
            translationY = if (movimento.reduceMotion) 0f else (1f - p) * sobe
        }
    }
}

/** Reduz a escala de fonte do [conteudo] a [NeonSignDefaults.ESCALA_MAXIMA] se a efetiva passar disso. */
@Composable
private fun LimitarEscalaDaFonte(conteudo: @Composable () -> Unit) {
    val densidade = LocalDensity.current
    val referencia = ESCALA_DE_REFERENCIA_SP
    val efetiva = with(densidade) { referencia.sp.toDp().value / referencia }
    if (efetiva > NeonSignDefaults.ESCALA_MAXIMA) {
        CompositionLocalProvider(
            LocalDensity provides DensidadeLimitada(densidade.density),
            content = conteudo,
        )
    } else {
        conteudo()
    }
}

/** Densidade com escala de fonte linear fixa em [NeonSignDefaults.ESCALA_MAXIMA]: o teto do letreiro. */
private class DensidadeLimitada(override val density: Float) : Density {
    override val fontScale: Float = NeonSignDefaults.ESCALA_MAXIMA

    override fun TextUnit.toDp(): Dp = Dp(value * fontScale)

    override fun Dp.toSp(): TextUnit = (value / fontScale).sp
}

/** Tamanho (sp) usado para medir a escala efetiva (a linear e a não linear coincidem nele só na escala 1). */
private const val ESCALA_DE_REFERENCIA_SP = 36f
