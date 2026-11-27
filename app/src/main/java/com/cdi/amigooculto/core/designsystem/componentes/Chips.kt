package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * O tom do chip (DS §5.1). As features escolhem o tom; o componente não conhece "pendente" nem "revelou":
 * [Contorno] = Pendente e Montando, [Sucesso] = Revelou e Concluído, [Contagem] = "7 pessoas", [Destaque] = Sorteado.
 */
enum class AmigoChipTom { Contorno, Sucesso, Contagem, Destaque }

/** Medidas e forma do chip. */
object AmigoChipDefaults {
    /** Chips são pílulas. */
    val Shape: Shape = CircleShape

    /** Altura mínima: cresce com a escala da fonte. */
    val Altura: Dp = 32.dp

    /** Tamanho do ícone do chip. */
    val TamanhoDoIcone: Dp = 18.dp

    /** Folga entre o ícone e o texto. */
    val Folga: Dp = 6.dp

    /** Espessura do contorno do chip de tom [AmigoChipTom.Contorno]. */
    val EspessuraDoContorno: Dp = 1.dp
}

private class CoresDoChip(val container: Color, val conteudo: Color, val contorno: BorderStroke?)

@Composable
private fun coresDoChip(tom: AmigoChipTom): CoresDoChip {
    val c = AmigoTheme.componentColors
    return when (tom) {
        AmigoChipTom.Contorno -> CoresDoChip(
            container = Color.Transparent,
            conteudo = c.chipPendenteLabel,
            contorno = BorderStroke(AmigoChipDefaults.EspessuraDoContorno, c.chipPendenteOutline),
        )

        AmigoChipTom.Sucesso -> CoresDoChip(c.chipRevelouContainer, c.chipRevelouLabel, null)

        AmigoChipTom.Contagem -> CoresDoChip(c.chipContagemContainer, c.chipContagemLabel, null)

        AmigoChipTom.Destaque -> CoresDoChip(
            container = MaterialTheme.colorScheme.tertiaryContainer,
            conteudo = MaterialTheme.colorScheme.onTertiaryContainer,
            contorno = null,
        )
    }
}

/**
 * Chip de status (DS §5.1): pílula de 32 dp, ícone de 18 dp + [texto] em `labelMedium`. O status nunca é só cor: o
 * ícone e o texto dizem o mesmo que o tom. Não interativo (sem alvo de toque); o [icone] é decorativo.
 */
@Composable
fun StatusChip(texto: String, @DrawableRes icone: Int, tom: AmigoChipTom, modifier: Modifier = Modifier) {
    val cores = coresDoChip(tom)
    Surface(
        modifier = modifier.semantics(mergeDescendants = true) {},
        shape = AmigoChipDefaults.Shape,
        color = cores.container,
        contentColor = cores.conteudo,
        border = cores.contorno,
    ) {
        Row(
            modifier = Modifier
                .heightIn(min = AmigoChipDefaults.Altura)
                .padding(horizontal = AmigoTheme.spacing.s3),
            horizontalArrangement = Arrangement.spacedBy(AmigoChipDefaults.Folga),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AmigoIcon(icone, contentDescription = null, tamanho = AmigoChipDefaults.TamanhoDoIcone)
            Text(text = texto, style = MaterialTheme.typography.labelMedium)
        }
    }
}

/** Chip de contagem ("7 pessoas"): [StatusChip] no tom [AmigoChipTom.Contagem] com o ícone `group`. */
@Composable
fun CountChip(texto: String, modifier: Modifier = Modifier, @DrawableRes icone: Int = AmigoIcons.Group) {
    StatusChip(texto = texto, icone = icone, tom = AmigoChipTom.Contagem, modifier = modifier)
}
