package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.interaction.InteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlin.math.min

/** Anel de foco do sistema (DS §4.7): traço de 2 dp, folga de 2 dp e o raio do componente mais a folga. */
object AnelDeFocoDefaults {
    val Espessura: Dp = 2.dp
    val Folga: Dp = 2.dp
}

/**
 * Anel `focus-ring` em volta do componente quando ele tem o foco (teclado, D-pad, switch access): 2 dp de traço com 2 dp
 * de folga e o mesmo raio mais a folga. A camada de 10 % do foco sozinha não basta (DS §4.7). [raio] é o raio dos
 * cantos do componente (use `AmigoTheme.radius.full` para pílula); o anel é desenhado fora dos limites do componente.
 */
@Composable
fun Modifier.anelDeFoco(interactionSource: InteractionSource, raio: Dp): Modifier {
    val focado by interactionSource.collectIsFocusedAsState()
    val cor = AmigoTheme.componentColors.focusRing
    return drawWithContent {
        drawContent()
        if (focado) {
            val espessura = AnelDeFocoDefaults.Espessura.toPx()
            val afastamento = AnelDeFocoDefaults.Folga.toPx() + espessura / 2f
            val tamanho = Size(size.width + 2 * afastamento, size.height + 2 * afastamento)
            val raioDoAnel = min((raio + AnelDeFocoDefaults.Folga).toPx(), min(tamanho.width, tamanho.height) / 2f)
            drawRoundRect(
                color = cor,
                topLeft = Offset(-afastamento, -afastamento),
                size = tamanho,
                cornerRadius = CornerRadius(raioDoAnel),
                style = Stroke(width = espessura),
            )
        }
    }
}
