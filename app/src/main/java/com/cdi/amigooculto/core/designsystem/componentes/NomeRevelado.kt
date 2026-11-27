package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.sp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * O texto grande da raspadinha revelada (`revealName`, DS §4.1): Lexend 800 de 40 sp que se ajusta até 28 sp e ocupa
 * até 3 linhas (textos de até 40 caracteres). Genérico: recebe um [text] do chamador, não conhece de onde ele vem, e
 * por isso não é selecionável nem copiável. Só faz sentido dentro do `content` de uma [ScratchCard].
 */
@Composable
fun NomeRevelado(
    text: String,
    modifier: Modifier = Modifier,
    color: Color = AmigoTheme.componentColors.raspadinhaName,
) {
    Text(
        text = text,
        modifier = modifier,
        color = color,
        textAlign = TextAlign.Center,
        maxLines = LINHAS_DO_NOME,
        autoSize = TextAutoSize.StepBased(
            minFontSize = AmigoTheme.type.revealNameMinimo,
            maxFontSize = AmigoTheme.type.revealName.fontSize,
            stepSize = PASSO_DO_AJUSTE_SP.sp,
        ),
        style = AmigoTheme.type.revealName,
    )
}

private const val LINHAS_DO_NOME = 3
private const val PASSO_DO_AJUSTE_SP = 1
