package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Medidas do item de lista (DS §5.2). */
object AmigoListItemDefaults {
    /** Tamanho do slot líder. */
    val TamanhoDoLider: Dp = 24.dp

    /** Elevação do item: nível 1 (sombra de 1 dp no claro; no escuro o tom `surface-container-low` já separa). */
    const val NIVEL_DE_ELEVACAO: Int = 1

    /** Linhas do título antes das reticências. */
    const val LINHAS_DO_TITULO: Int = 2
}
