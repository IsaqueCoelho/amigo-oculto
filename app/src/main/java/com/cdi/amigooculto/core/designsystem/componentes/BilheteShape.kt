package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection

/**
 * Forma de bilhete da raspadinha (DS §5.3): retângulo de cantos [cantos] com um entalhe semicircular de raio
 * [entalhe] no meio de cada lateral.
 */
class BilheteShape(private val cantos: Dp, private val entalhe: Dp) : Shape {
    override fun createOutline(size: Size, layoutDirection: LayoutDirection, density: Density): Outline {
        val r = with(density) { cantos.toPx() }.coerceAtMost(minOf(size.width, size.height) / 2f)
        val n = with(density) { entalhe.toPx() }
        val w = size.width
        val h = size.height
        val meio = h / 2f
        val caminho = Path().apply {
            moveTo(r, 0f)
            lineTo(w - r, 0f)
            arcTo(Rect(w - 2 * r, 0f, w, 2 * r), -QUARTO, QUARTO, false)
            lineTo(w, meio - n)
            arcTo(Rect(w - n, meio - n, w + n, meio + n), -QUARTO, -MEIA_VOLTA, false)
            lineTo(w, h - r)
            arcTo(Rect(w - 2 * r, h - 2 * r, w, h), 0f, QUARTO, false)
            lineTo(r, h)
            arcTo(Rect(0f, h - 2 * r, 2 * r, h), QUARTO, QUARTO, false)
            lineTo(0f, meio + n)
            arcTo(Rect(-n, meio - n, n, meio + n), QUARTO, -MEIA_VOLTA, false)
            lineTo(0f, r)
            arcTo(Rect(0f, 0f, 2 * r, 2 * r), MEIA_VOLTA, QUARTO, false)
            close()
        }
        return Outline.Generic(caminho)
    }

    private companion object {
        const val QUARTO = 90f
        const val MEIA_VOLTA = 180f
    }
}
