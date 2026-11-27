package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetState
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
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

    /** Alça: 32 × 4 dp. */
    val LarguraDaAlca: Dp = 32.dp
    val AlturaDaAlca: Dp = 4.dp

    /** Opacidade da alça (`on-surface-variant` a 40 %). */
    const val OPACIDADE_DA_ALCA: Float = 0.4f
}

/**
 * Folha de baixo (DS §5.3): `ModalBottomSheet` com container `surface-container-low`, cantos de cima `xl`, alça de
 * 32 × 4 dp, altura de até 90 % da tela e `imePadding()` (o campo sobe com o teclado). Voltar e o toque no `scrim`
 * fecham via [aoFechar]; o Voltar preditivo é do `ModalBottomSheet`. O conteúdo é do chamador.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmigoSheet(
    aoFechar: () -> Unit,
    modifier: Modifier = Modifier,
    estado: SheetState = rememberModalBottomSheetState(),
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val c = AmigoTheme.componentColors
    val alturaDaTela = LocalConfiguration.current.screenHeightDp.dp
    ModalBottomSheet(
        onDismissRequest = aoFechar,
        modifier = modifier.heightIn(max = alturaDaTela * AmigoSheetDefaults.ALTURA_MAXIMA),
        sheetState = estado,
        shape = AmigoSheetDefaults.shape,
        containerColor = c.sheetContainer,
        tonalElevation = 0.dp,
        scrimColor = c.dialogScrim,
        dragHandle = { AlcaDaFolha(c.sheetHandle) },
    ) {
        Column(modifier = Modifier.imePadding().padding(bottom = AmigoTheme.spacing.s4), content = conteudo)
    }
}

@Composable
private fun AlcaDaFolha(cor: Color) {
    val descricao = stringResource(R.string.ds_alca_da_folha)
    Box(
        modifier = Modifier
            .padding(vertical = AmigoTheme.spacing.s3)
            .size(AmigoSheetDefaults.LarguraDaAlca, AmigoSheetDefaults.AlturaDaAlca)
            .semantics { contentDescription = descricao }
            .background(cor.copy(alpha = AmigoSheetDefaults.OPACIDADE_DA_ALCA), CircleShape),
    )
}
