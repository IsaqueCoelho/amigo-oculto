package com.cdi.amigooculto.core.designsystem.templates

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIconButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.theme.AmigoLayout
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * A margem lateral (`layout.gutter`, DS §4.3) para uma coluna de [largura]: 16 dp abaixo de 360 dp, 20 dp em
 * telefones e 24 dp a partir de 600 dp.
 */
internal fun AmigoLayout.gutterPara(largura: Dp): Dp = when {
    largura < narrowBelow -> gutterNarrow
    largura >= breakpointMedium -> gutterMedium
    else -> gutter
}

/**
 * A coluna do template: [gutter] dos dois lados e no máximo `layout.contentMax` (560 dp) de largura, centralizada
 * quando a tela é mais larga. Os templates arrumam o conteúdo por aqui para que quem os usa nunca pense em margem.
 */
@Composable
internal fun ColunaCentral(
    gutter: Dp,
    modifier: Modifier = Modifier,
    arranjo: Arrangement.Vertical = Arrangement.spacedBy(AmigoTheme.spacing.s4),
    alinhamento: Alignment.Horizontal = Alignment.CenterHorizontally,
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .padding(horizontal = gutter)
                .widthIn(max = AmigoTheme.layout.contentMax)
                .fillMaxWidth(),
            verticalArrangement = arranjo,
            horizontalAlignment = alinhamento,
            content = conteudo,
        )
    }
}

/**
 * O topo do céu do palco: o inset da status bar e, se houver [aoNavegar], o `close`/`arrow_back` de 48 dp em `on-sky`
 * (DS §5.4). É a única coisa interativa que o céu recebe. [descricao] troca o rótulo de acessibilidade do botão
 * ("Voltar ao grupo", "Sair sem revelar"); sem ele vale o padrão da [navegacao].
 */
@Composable
internal fun TopoDoCeu(navegacao: AmigoNavegacao, aoNavegar: (() -> Unit)?, descricao: String? = null) {
    Row(modifier = Modifier.fillMaxWidth().statusBarsPadding().padding(horizontal = AmigoTheme.spacing.s1)) {
        if (aoNavegar != null) {
            AmigoIconButton(
                icone = navegacao.icone,
                contentDescription = descricao ?: stringResource(navegacao.descricao),
                onClick = aoNavegar,
                tint = AmigoTheme.colors.onSky,
            )
        }
    }
}
