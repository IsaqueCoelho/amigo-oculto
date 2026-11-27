package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.progressBarRangeInfo
import androidx.compose.ui.semantics.ProgressBarRangeInfo
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextOverflow
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Progresso "N de M" (DS §5.2): rótulo `titleMedium` com números tabulares, a [ProgressoBarra] e, quando [feitos] =
 * [total], o ícone `check_circle` com o [rotuloDeConclusao] no lugar do rótulo. Os textos vêm do chamador
 * ([rotulo] = "3 de 7 revelaram", [rotuloDeConclusao] = "Todos revelaram"): o componente não conhece o produto.
 *
 * Semântica: `progressBarRangeInfo` e `stateDescription` = [rotulo] num único nó. Ao mudar, a barra anima e o texto troca
 * com fade de 120 ms.
 */
@Composable
fun ProgressCount(
    feitos: Int,
    total: Int,
    rotulo: String,
    rotuloDeConclusao: String,
    modifier: Modifier = Modifier,
) {
    val c = AmigoTheme.componentColors
    val concluido = feitos == total
    Column(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {
                progressBarRangeInfo = ProgressBarRangeInfo(feitos.toFloat() / total, 0f..1f)
                stateDescription = rotulo
            },
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
    ) {
        Crossfade(
            targetState = if (concluido) rotuloDeConclusao else rotulo,
            animationSpec = tween(AmigoTheme.motion.fade),
            label = "rotuloDoProgresso",
        ) { texto ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (concluido) {
                    AmigoIcon(AmigoIcons.CheckCircle, contentDescription = null, tint = AmigoTheme.colors.success)
                }
                Text(
                    text = texto,
                    color = c.progressLabel,
                    style = MaterialTheme.typography.titleMedium.copy(fontFeatureSettings = "tnum"),
                    overflow = TextOverflow.Clip,
                )
            }
        }
        ProgressoBarra(
            feitos = feitos,
            total = total,
            modifier = Modifier.clearAndSetSemantics {},
        )
    }
}
