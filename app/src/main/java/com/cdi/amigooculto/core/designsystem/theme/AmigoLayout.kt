package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** `layout.*` e `breakpoint.*` do `tokens.json` (DS §4.3). Uma coluna em todos os tamanhos neste slice. */
@Immutable
class AmigoLayout {
    val gutterNarrow: Dp = 16.dp
    val gutter: Dp = 20.dp
    val gutterMedium: Dp = 24.dp

    /** Abaixo desta largura a margem lateral é [gutterNarrow]. */
    val narrowBelow: Dp = 360.dp
    val contentMax: Dp = 560.dp

    /** Mínimo de qualquer alvo tocável. */
    val touchTarget: Dp = 48.dp

    /** Rodapé de ação e palco. */
    val buttonHeight: Dp = 56.dp

    /** Inline e diálogo. */
    val buttonHeightCompact: Dp = 48.dp
    val appBar: Dp = 64.dp
    val bottomBarPadding: Dp = 16.dp

    /** Largura sobre altura da raspadinha (4:3 no mínimo; cresce com o texto). */
    val raspadinhaAspect: Float = 4f / 3f
    val raspadinhaMaxWidth: Dp = 360.dp

    val breakpointCompact: Dp = 0.dp
    val breakpointMedium: Dp = 600.dp
    val breakpointExpanded: Dp = 840.dp
}
