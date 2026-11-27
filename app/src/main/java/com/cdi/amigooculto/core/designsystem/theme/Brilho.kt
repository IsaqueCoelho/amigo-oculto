package com.cdi.amigooculto.core.designsystem.theme

import android.app.ActivityManager
import android.content.Context
import android.os.PowerManager
import androidx.compose.runtime.Immutable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.DrawStyle
import androidx.compose.ui.graphics.drawscope.Fill
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlin.math.max

/** Como o brilho é desenhado (DS §4.6): aceso no escuro, pintado no claro, plano em aparelho modesto. */
enum class GlowMode { Lit, Painted, Flat }

/**
 * Um nível de brilho (`glow.soft`, `glow.sign`, `glow.hero`): camadas de blur e alfa para o modo [GlowMode.Lit] e o
 * deslocamento da sombra dura do modo [GlowMode.Painted].
 */
@Immutable
class GlowLevel(val blurs: List<Dp>, val alphas: List<Float>, val offsetX: Dp, val offsetY: Dp)

/** `AmigoTheme.glow`: o [mode] calculado uma vez no tema e os níveis do `tokens.json`. */
@Immutable
class AmigoGlow(val mode: GlowMode = GlowMode.Lit) {
    val soft = GlowLevel(blurs = listOf(8.dp), alphas = listOf(0.55f), offsetX = 0.dp, offsetY = 2.dp)
    val sign = GlowLevel(
        blurs = listOf(2.dp, 10.dp, 24.dp),
        alphas = listOf(0.9f, 0.6f, 0.35f),
        offsetX = 2.dp,
        offsetY = 2.dp,
    )
    val hero = GlowLevel(
        blurs = listOf(3.dp, 16.dp, 40.dp),
        alphas = listOf(0.95f, 0.65f, 0.4f),
        offsetX = 3.dp,
        offsetY = 3.dp,
    )

    /** `glow.flat`: contorno atrás do texto, em qualquer tema. */
    val flatStroke: Dp = 2.dp

    /** `glow.flat`: raio do halo radial, em múltiplos do elemento. */
    val flatHaloRadius: Float = 1.4f

    /** `glow.flat`: alfa do halo radial no tema escuro. */
    val flatHaloAlphaEscuro: Float = 0.35f

    /** `glow.flat`: alfa do halo radial no tema claro. */
    val flatHaloAlphaClaro: Float = 0.5f

    fun flatHaloAlpha(escuro: Boolean): Float = if (escuro) flatHaloAlphaEscuro else flatHaloAlphaClaro
}

/** `ActivityManager.isLowRamDevice()` ou economia de bateria viram `Flat`; senão aceso (escuro) ou pintado (claro). */
fun calcularModoDeBrilho(contexto: Context, escuro: Boolean): GlowMode {
    val gerente = contexto.getSystemService(ActivityManager::class.java)
    val energia = contexto.getSystemService(PowerManager::class.java)
    val modesto = (gerente?.isLowRamDevice == true) || (energia?.isPowerSaveMode == true)
    return when {
        modesto -> GlowMode.Flat
        escuro -> GlowMode.Lit
        else -> GlowMode.Painted
    }
}

/**
 * Brilho de uma caixa (botão, ilustração) em [cor]: halo radial em `drawBehind`, nunca `Modifier.blur` (só API 31+).
 * Aceso: halo com o primeiro alfa do [nivel]; pintado: [forma] deslocada em cor sólida; plano: contorno + halo.
 */
fun Modifier.brilhoDeCaixa(glow: AmigoGlow, nivel: GlowLevel, cor: Color, forma: Shape, escuro: Boolean): Modifier =
    drawBehind {
        when (glow.mode) {
            GlowMode.Lit -> {
                val raio = max(size.width, size.height) / 2f + nivel.blurs.maxOf { it.toPx() }
                desenharHalo(cor, nivel.alphas.first(), raio)
            }

            GlowMode.Painted -> translate(nivel.offsetX.toPx(), nivel.offsetY.toPx()) {
                desenharContorno(forma.createOutline(size, LayoutDirection.Ltr, this@drawBehind), cor, Fill)
            }

            GlowMode.Flat -> {
                desenharHalo(cor, glow.flatHaloAlpha(escuro), max(size.width, size.height) / 2f * glow.flatHaloRadius)
                desenharContorno(
                    forma.createOutline(size, LayoutDirection.Ltr, this@drawBehind),
                    cor,
                    Stroke(width = glow.flatStroke.toPx()),
                )
            }
        }
    }

/** Halo radial de [cor] (alfa [alfa] no centro, transparente na borda), centrado no desenho; o raio é do chamador. */
internal fun DrawScope.desenharHalo(cor: Color, alfa: Float, raio: Float) {
    drawCircle(
        brush = Brush.radialGradient(
            colors = listOf(cor.copy(alpha = alfa), Color.Transparent),
            center = Offset(size.width / 2f, size.height / 2f),
            radius = raio,
        ),
        radius = raio,
    )
}

private fun DrawScope.desenharContorno(contorno: Outline, cor: Color, estilo: DrawStyle) {
    when (contorno) {
        is Outline.Rectangle -> drawRect(cor, contorno.rect.topLeft, contorno.rect.size, style = estilo)

        is Outline.Rounded -> drawRoundRect(
            color = cor,
            topLeft = Offset(contorno.roundRect.left, contorno.roundRect.top),
            size = Size(contorno.roundRect.width, contorno.roundRect.height),
            cornerRadius = contorno.roundRect.topLeftCornerRadius,
            style = estilo,
        )

        is Outline.Generic -> drawPath(contorno.path, cor, style = estilo)
    }
}
