package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Medidas da barra de progresso (DS §5.1). */
object ProgressoBarraDefaults {
    /** Altura da barra, raio total. */
    val Altura: Dp = 8.dp

    /** Até este total a barra é segmentada (um segmento por item); acima, contínua. */
    const val MAXIMO_SEGMENTADO: Int = 12

    /** Folga entre segmentos. */
    val FolgaDosSegmentos: Dp = 4.dp
}
