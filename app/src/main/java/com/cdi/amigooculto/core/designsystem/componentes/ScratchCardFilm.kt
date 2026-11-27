package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlin.math.sin

/** A película (DS §5.3, tela 9): folha opaca que só apaga com o conteúdo pronto; o 1º `pointerDown` é o toque. */
@Suppress("LongParameterList") // TASK-011: composable interno que junta os estados da pelicula num so lugar.
@Composable
internal fun ScratchFilm(
    state: ScratchCardState,
    ready: Boolean,
    waiting: Boolean,
    screenReader: Boolean,
    texts: ScratchCardTexts,
    hint: State<Float>,
    sheen: State<Float>,
    alpha: State<Float>,
    modifier: Modifier = Modifier,
) {
    val c = AmigoTheme.componentColors
    val readyNow = rememberUpdatedState(ready)
    Box(
        modifier = modifier
            .graphicsLayer {
                compositingStrategy = CompositingStrategy.Offscreen
                this.alpha = alpha.value
            }
            .drawWithContent {
                drawContent()
                // Ler a versão do traço aqui invalida o desenho a cada trecho apagado.
                if (state.strokeVersion >= 0) {
                    drawPath(
                        path = state.stroke,
                        color = Color.Black,
                        style = Stroke(
                            width = ScratchCardDefaults.Brush.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                        blendMode = BlendMode.Clear,
                    )
                }
            }
            .foilBehind(c.raspadinhaFoil, c.raspadinhaSheenA, c.raspadinhaSheenB, c.raspadinhaLabel, sheen)
            .pointerInput(state) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    // O 1º pointerDown na película conta como toque (uma vez só); apagar só com o conteúdo pronto.
                    state.touch()
                    var last: Offset? = null
                    val radius = ScratchCardDefaults.Brush.toPx() / 2f
                    fun scratchAt(point: Offset) {
                        if (!readyNow.value || state.revealing) return
                        val fraction = state.scratch(last, point, radius, size.width.toFloat(), size.height.toFloat())
                        last = point
                        if (fraction >= ScratchCardState.REVEAL_THRESHOLD) state.startReveal()
                    }
                    scratchAt(down.position)
                    down.consume()
                    do {
                        val event = awaitPointerEvent()
                        event.changes.filter { it.pressed }.forEach {
                            scratchAt(it.position)
                            it.consume()
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        RotuloDaPelicula(waiting, screenReader, texts, c.raspadinhaLabel, hint)
    }
}

@Composable
private fun RotuloDaPelicula(
    waiting: Boolean,
    screenReader: Boolean,
    texts: ScratchCardTexts,
    cor: Color,
    hint: State<Float>,
) {
    val deslocamento = with(LocalDensity.current) { HINT_DISTANCE.dp.toPx() }
    Column(
        modifier = Modifier.padding(horizontal = AmigoTheme.spacing.s4),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s1),
    ) {
        if (waiting) {
            CircularProgressIndicator(
                modifier = Modifier.size(AmigoButtonDefaults.TamanhoDoIcone),
                color = cor,
                strokeWidth = AmigoButtonDefaults.EspessuraDoIndicador,
            )
        } else {
            AmigoIcon(
                icone = AmigoIcons.Swipe,
                contentDescription = null,
                modifier = Modifier.graphicsLayer {
                    val p = hint.value
                    translationX = deslocamento * p
                    translationY = -deslocamento / 2f * p
                    this.alpha = 1f - ((p - HINT_FADE_START) / (1f - HINT_FADE_START)).coerceIn(0f, 1f)
                },
                tint = cor,
                tamanho = SWIPE_SIZE.dp,
            )
        }
        Text(
            text = when {
                waiting -> texts.wait
                screenReader -> texts.doubleTapToReveal
                else -> texts.scratchHere
            },
            color = cor,
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.titleLarge,
        )
        if (!waiting && !screenReader) {
            Text(
                text = texts.useFinger,
                color = cor,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
        }
    }
}

/** A folha: `scratch-foil`, o brilho holográfico diagonal (que corre na revelação) e as ondas a 8 %. */
private fun Modifier.foilBehind(
    foil: Color,
    sheenA: Color,
    sheenB: Color,
    label: Color,
    sheen: State<Float>,
): Modifier = drawWithCache {
    val waves = ondas(size.width, size.height, density)
    val largura = WAVE_STROKE * density
    onDrawWithContent {
        drawRect(foil)
        val deslocamento = sheen.value * size.width
        drawRect(
            Brush.linearGradient(
                colorStops = arrayOf(0f to sheenA, SHEEN_MIDDLE to Color.Transparent, 1f to sheenB),
                start = Offset(deslocamento, 0f),
                end = Offset(size.width + deslocamento, size.height),
            ),
        )
        drawPath(waves, label.copy(alpha = WAVE_ALPHA), style = Stroke(width = largura))
        drawContent()
    }
}

/** Linhas onduladas (seno) a cada 22 dp, como na galeria do design system. */
private fun ondas(largura: Float, altura: Float, densidade: Float): Path {
    val caminho = Path()
    var y = -WAVE_FIRST * densidade
    while (y < altura + WAVE_LAST * densidade) {
        var x = 0f
        caminho.moveTo(x, y + onda(x, y, densidade))
        while (x <= largura) {
            x += WAVE_STEP * densidade
            caminho.lineTo(x, y + onda(x, y, densidade))
        }
        y += WAVE_SPACING * densidade
    }
    return caminho
}

private fun onda(x: Float, y: Float, densidade: Float): Float =
    sin(x / densidade / WAVE_LENGTH + y / densidade / WAVE_SPACING * WAVE_PHASE) * WAVE_AMPLITUDE * densidade

private const val HINT_DISTANCE = 40
private const val HINT_FADE_START = 0.85f
private const val SWIPE_SIZE = 32
private const val SHEEN_MIDDLE = 0.5f
private const val WAVE_ALPHA = 0.08f
private const val WAVE_STROKE = 6f
private const val WAVE_FIRST = 10f
private const val WAVE_LAST = 20f
private const val WAVE_STEP = 4f
private const val WAVE_SPACING = 22f
private const val WAVE_LENGTH = 18f
private const val WAVE_PHASE = 3.1f
private const val WAVE_AMPLITUDE = 6f
