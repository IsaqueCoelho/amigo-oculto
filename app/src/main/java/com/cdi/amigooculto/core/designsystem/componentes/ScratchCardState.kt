package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import kotlin.math.ceil
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min

/**
 * Lembra o estado de uma [ScratchCard]. **Nunca** vai para `rememberSaveable`: nada do cartão sobrevive. Com
 * [jaRevelado] o cartão nasce **sem película** (veja [ScratchCardState]).
 */
@Composable
fun rememberScratchCardState(jaRevelado: Boolean = false): ScratchCardState = remember { ScratchCardState(jaRevelado) }

/**
 * Estado de uma [ScratchCard], compartilhado com o [ScratchCardRevealButton] que a tela põe no calçadão. Guarda só o
 * que é mecânica do cartão: se o 1º toque já foi entregue, se a revelação já começou, o traço raspado e a fração
 * raspada. **Nunca** guarda o conteúdo (o segredo), e o [toString] também não o mostra. Vive só na composição.
 *
 * Todos os caminhos (o primeiro `pointerDown` na película, o botão "Revelar sem raspar" e a ação de acessibilidade
 * "Revelar") passam por [touch], a única guarda de "uma vez só" do `onFirstTouch`.
 *
 * [jaRevelado] é o cartão que não se raspa (o "Rever": quem já acertou o PIN só revê o nome): ele **nasce** revelado,
 * no primeiro quadro, sem película, sem dica e sem chamar o `onFirstTouch`; o conteúdo entra na semântica e o cartão
 * acende. Diferente de `revealWithoutScratching`, que só começa a revelar depois da primeira composição, e por isso
 * desenharia um quadro de película opaca por cima do conteúdo.
 */
@Stable
class ScratchCardState(jaRevelado: Boolean = false) {
    /** O 1º toque já foi entregue ao chamador (por qualquer caminho, ou por `armed` na criação). */
    var touched: Boolean by mutableStateOf(jaRevelado)
        private set

    /** O toque veio de "Revelar sem raspar" ou da ação "Revelar": a película some sozinha quando o conteúdo chegar. */
    var skipScratch: Boolean by mutableStateOf(jaRevelado)
        private set

    /** A película começou a sumir (55 % raspado ou revelar sem raspar com o conteúdo pronto). */
    var revealing: Boolean by mutableStateOf(jaRevelado)
        private set

    /** A animação de revelação terminou. */
    var revealed: Boolean by mutableStateOf(jaRevelado)
        internal set

    internal var onFirstTouch: () -> Unit = {}

    /** O traço apagado da película (só geometria, nenhum conteúdo). */
    internal val stroke = Path()

    /** Muda a cada novo trecho do traço, para o desenho da película ser invalidado. */
    internal var strokeVersion: Int by mutableIntStateOf(0)
        private set

    private val cells = BooleanArray(COLUMNS * ROWS)
    private var scratchedCells = 0

    /** Fração (0 a 1) da película já raspada, medida numa grade de 24 × 18. */
    val scratchedFraction: Float get() = scratchedCells / cells.size.toFloat()

    /** O 1º toque: chama o `onFirstTouch` uma única vez, por mais que cheguem toques ou ações. */
    fun touch() {
        if (touched) return
        touched = true
        onFirstTouch()
    }

    /** "Revelar sem raspar" e a ação de acessibilidade: conta como 1º toque e pula a raspagem. */
    fun revealWithoutScratching() {
        skipScratch = true
        touch()
    }

    /** Marca o cartão como já tocado sem chamar o `onFirstTouch` (o chamador já o recebeu, p. ex. ao girar). */
    internal fun markArmed() {
        if (!touched) touched = true
    }

    internal fun startReveal() {
        if (!revealing) revealing = true
    }

    /**
     * Apaga um trecho do traço de [from] (ou do ponto, se nulo) até [to] com pincel de [radius] px e devolve a fração
     * já raspada. [width] e [height] são o tamanho da película, em px.
     */
    internal fun scratch(from: Offset?, to: Offset, radius: Float, width: Float, height: Float): Float {
        if (from == null) {
            stroke.moveTo(to.x, to.y)
            stroke.lineTo(to.x + DOT, to.y)
        } else {
            stroke.lineTo(to.x, to.y)
        }
        val start = from ?: to
        val steps = max(1, ceil(hypot(to.x - start.x, to.y - start.y) / (radius / STEP_DIVISOR)).toInt())
        for (i in 0..steps) {
            val f = i / steps.toFloat()
            mark(start.x + (to.x - start.x) * f, start.y + (to.y - start.y) * f, radius, width, height)
        }
        strokeVersion++
        return scratchedFraction
    }

    private fun mark(x: Float, y: Float, radius: Float, width: Float, height: Float) {
        val cw = width / COLUMNS
        val ch = height / ROWS
        val firstRow = max(0, ((y - radius) / ch).toInt())
        val lastRow = min(ROWS - 1, ((y + radius) / ch).toInt())
        val firstColumn = max(0, ((x - radius) / cw).toInt())
        val lastColumn = min(COLUMNS - 1, ((x + radius) / cw).toInt())
        for (row in firstRow..lastRow) {
            for (column in firstColumn..lastColumn) {
                val dx = (column + CENTER) * cw - x
                val dy = (row + CENTER) * ch - y
                val index = row * COLUMNS + column
                if (!cells[index] && dx * dx + dy * dy <= radius * radius) {
                    cells[index] = true
                    scratchedCells++
                }
            }
        }
    }

    /** Sem conteúdo: o estado nunca carrega o segredo, nem no texto de depuração. */
    override fun toString(): String = "ScratchCardState(touched=$touched, revealing=$revealing, revealed=$revealed)"

    companion object {
        /** Colunas da grade que mede a fração raspada. */
        const val COLUMNS: Int = 24

        /** Linhas da grade que mede a fração raspada. */
        const val ROWS: Int = 18

        /** Ao passar desta fração raspada a película some sozinha. */
        const val REVEAL_THRESHOLD: Float = 0.55f

        private const val DOT = 0.01f
        private const val STEP_DIVISOR = 3f
        private const val CENTER = 0.5f
    }
}
