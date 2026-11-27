package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Medidas da barra de progresso (DS §5.1). */
object ProgressoBarraDefaults {
    /** Altura da barra, raio total. */
    val Altura: Dp = 8.dp

    /** Até este total a barra é segmentada (um segmento por item); acima, contínua. */
    const val MAXIMO_SEGMENTADO: Int = 12

    /** Folga entre segmentos. */
    val FolgaDosSegmentos: Dp = 4.dp
}

/**
 * Barra de progresso do sistema (DS §5.1): 8 dp, trilho `surface-container-highest`, indicador `primary`. Até
 * [ProgressoBarraDefaults.MAXIMO_SEGMENTADO] itens é segmentada ([total] segmentos, folga de 4 dp); acima, contínua.
 * O preenchimento anima em `base standard` e é instantâneo com "Remover animações". Mostra [feitos] de [total]:
 * semântica `progressBarRangeInfo` e, se dada, [descricaoDoEstado] como `stateDescription` ("3 de 7 revelaram").
 */
@Composable
fun ProgressoBarra(feitos: Int, total: Int, modifier: Modifier = Modifier, descricaoDoEstado: String? = null) {
    require(total > 0 && feitos in 0..total) { "ProgressoBarra: $feitos de $total é inválido" }
    val c = AmigoTheme.componentColors
    val motion = AmigoTheme.motion
    val fracao = feitos.toFloat() / total
    val semantica = Modifier.semantics {
        progressBarRangeInfo = ProgressBarRangeInfo(fracao, 0f..1f)
        if (descricaoDoEstado != null) stateDescription = descricaoDoEstado
    }
    val base = modifier
        .fillMaxWidth()
        .height(ProgressoBarraDefaults.Altura)
        .then(semantica)
    if (total <= ProgressoBarraDefaults.MAXIMO_SEGMENTADO) {
        val cores = List(total) { indice ->
            val cor by animateColorAsState(
                targetValue = if (indice < feitos) c.progressIndicator else c.progressTrack,
                animationSpec = tween(motion.base, easing = motion.standard),
                label = "segmento$indice",
            )
            cor
        }
        Canvas(base) {
            val folga = ProgressoBarraDefaults.FolgaDosSegmentos.toPx()
            val largura = (size.width - folga * (total - 1)) / total
            cores.forEachIndexed { indice, cor ->
                drawRoundRect(
                    color = cor,
                    topLeft = Offset(indice * (largura + folga), 0f),
                    size = Size(largura, size.height),
                    cornerRadius = CornerRadius(size.height / 2f),
                )
            }
        }
    } else {
        val preenchido by animateFloatAsState(fracao, tween(motion.base, easing = motion.standard), label = "barra")
        Canvas(base) {
            val raio = CornerRadius(size.height / 2f)
            drawRoundRect(color = c.progressTrack, cornerRadius = raio)
            drawRoundRect(color = c.progressIndicator, size = Size(size.width * preenchido, size.height), cornerRadius = raio)
        }
    }
}
