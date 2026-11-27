package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/** Medidas e forma do diálogo (DS §5.3). */
object AmigoDialogDefaults {
    /** Largura mínima do container: 280 dp. */
    val LarguraMinima: Dp = 280.dp

    /** Forma do diálogo: `extraLarge` (raio `xl`, 32 dp). */
    val shape
        @Composable get() = MaterialTheme.shapes.extraLarge

    /** Escala inicial da entrada (fade + escala 0,92 → 1). */
    const val ESCALA_DE_ENTRADA: Float = 0.92f

    /** Nível 3 do §4.5: 6 dp de sombra no claro; no escuro, o tom `surface-container-high` e nenhuma sombra. */
    const val NIVEL_DE_ELEVACAO: Int = 3
}
