package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Medidas e forma da folha (DS §5.3). */
object AmigoSheetDefaults {
    /** Cantos de cima `extraLarge` (raio `xl`, 32 dp); embaixo, retos. */
    val shape
        @Composable get() = MaterialTheme.shapes.extraLarge.copy(
            bottomStart = CornerSize(0.dp),
            bottomEnd = CornerSize(0.dp),
        )

    /** A folha cresce até esta fração da altura da tela. */
    const val ALTURA_MAXIMA: Float = 0.9f

    /** Quanto a alça ocupa da altura da folha: os 4 dp dela mais a folga de `space.3` em cima e embaixo. */
    @Composable
    fun alturaDaAlca(): Dp = AmigoTheme.spacing.s3 * 2 + AlturaDaAlca

    /** Alça: 32 × 4 dp. */
    val LarguraDaAlca: Dp = 32.dp
    val AlturaDaAlca: Dp = 4.dp

    /** Opacidade da alça (`on-surface-variant` a 40 %). */
    const val OPACIDADE_DA_ALCA: Float = 0.4f
}
