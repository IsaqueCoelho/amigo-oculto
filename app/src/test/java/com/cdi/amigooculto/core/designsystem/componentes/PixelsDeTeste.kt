package com.cdi.amigooculto.core.designsystem.componentes

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.abs

/** A maior diferença de canal (0 a 255) entre o pixel [argb] e a [cor]. */
internal fun distanciaDeCor(argb: Int, cor: Color): Int {
    val c = cor.toArgb()
    return maxOf(
        abs(((argb shr 16) and 0xFF) - ((c shr 16) and 0xFF)),
        abs(((argb shr 8) and 0xFF) - ((c shr 8) and 0xFF)),
        abs((argb and 0xFF) - (c and 0xFF)),
    )
}

/** A maior diferença de canal entre dois pixels. */
internal fun distanciaEntre(a: Int, b: Int): Int = maxOf(
    abs(((a shr 16) and 0xFF) - ((b shr 16) and 0xFF)),
    abs(((a shr 8) and 0xFF) - ((b shr 8) and 0xFF)),
    abs((a and 0xFF) - (b and 0xFF)),
)

/** O pixel na posição ([xDp], [yDp]) da captura, numa tela de densidade [densidade]. */
internal fun Bitmap.pixelEm(xDp: Float, yDp: Float, densidade: Float): Int =
    getPixel((xDp * densidade).toInt().coerceIn(0, width - 1), (yDp * densidade).toInt().coerceIn(0, height - 1))

/** A cor a [fracao] do caminho entre [de] e [ate], interpolada em sRGB como o degradê do Skia. */
internal fun misturar(de: Color, ate: Color, fracao: Float): Color = Color(
    red = de.red + (ate.red - de.red) * fracao,
    green = de.green + (ate.green - de.green) * fracao,
    blue = de.blue + (ate.blue - de.blue) * fracao,
    alpha = 1f,
)
