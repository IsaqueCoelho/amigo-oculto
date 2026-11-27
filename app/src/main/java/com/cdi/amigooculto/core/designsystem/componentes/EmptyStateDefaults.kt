package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Medidas do estado vazio (DS §5.2 e adição "EmptyState compacto" da spec de telas). */
object EmptyStateDefaults {
    /** Arte do estado vazio padrão. */
    val Arte: Dp = 120.dp

    /** Arte da variante compacta, para quando o campo que resolve o vazio está logo acima. */
    val ArteCompacta: Dp = 72.dp

    /** Onde o conteúdo se ancora na altura livre. */
    const val ANCORAGEM_VERTICAL: Float = 0.4f
}
