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
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Folha de baixo (DS §5.3): `ModalBottomSheet` com container `surface-container-low`, cantos de cima `xl`, alça de
 * 32 × 4 dp, altura de até 90 % da tela e `imePadding()` (o campo sobe com o teclado). O limite de 90 % vale para
 * alça e conteúdo juntos e é aplicado ao conteúdo (nunca ao `modifier` da folha: com o limite ali a folha para acima
 * do rodapé da tela, como a captura mostrou); conteúdo mais alto que isso rola por conta de quem o passa (um
 * `verticalScroll` ou uma lista dentro do slot, que já recebe altura limitada). Voltar e o toque no `scrim`
 * fecham via [aoFechar], depois da animação de saída; o Voltar preditivo é do `ModalBottomSheet`. A folha abre
 * expandida e quem a mostra decide por estado próprio quando compô-la; nenhum tipo experimental do Material aparece
 * na assinatura. O conteúdo é do chamador.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmigoSheet(aoFechar: () -> Unit, modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    val c = AmigoTheme.componentColors
    val alturaDaTela = with(LocalDensity.current) { LocalWindowInfo.current.containerSize.height.toDp() }
    ModalBottomSheet(
        onDismissRequest = aoFechar,
        modifier = modifier,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
        shape = AmigoSheetDefaults.shape,
        containerColor = c.sheetContainer,
        tonalElevation = 0.dp,
        scrimColor = c.dialogScrim,
        dragHandle = { AlcaDaFolha(c.sheetHandle) },
    ) {
        Column(
            modifier = Modifier
                .heightIn(max = alturaDaTela * AmigoSheetDefaults.ALTURA_MAXIMA - AmigoSheetDefaults.alturaDaAlca())
                .imePadding()
                .padding(bottom = AmigoTheme.spacing.s4),
            content = conteudo,
        )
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
