package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.RowScope
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * App bar pequena (DS §5.2): 64 dp, [titulo] em `titleLarge` à esquerda como título de tela, ícone de navegação de
 * 48 dp opcional ([aoNavegar] nulo = sem ícone), até 2 [acoes] e respeito ao inset da status bar. O [titulo] ocupa
 * até 2 linhas e a barra cresce com a escala da fonte (64 dp × escala, nunca menos de 64 dp): com a fonte a 200 % o
 * título não é cortado. O container é
 * transparente sobre a faixa de céu e vira `surface-container` com [rolado] (o conteúdo rolou por baixo), em `fast`.
 * Nunca é letreiro: o letreiro é do palco.
 */
@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmigoTopBar(
    titulo: String,
    modifier: Modifier = Modifier,
    navegacao: AmigoNavegacao = AmigoNavegacao.Voltar,
    aoNavegar: (() -> Unit)? = null,
    rolado: Boolean = false,
    acoes: @Composable RowScope.() -> Unit = {},
) {
    val c = AmigoTheme.componentColors
    val container by animateColorAsState(
        targetValue = if (rolado) c.appbarContainerScrolled else Color.Transparent,
        animationSpec = tween(AmigoTheme.motion.fast),
        label = "containerDaAppBar",
    )
    TopAppBar(
        title = {
            Text(
                text = titulo,
                modifier = Modifier.semantics { heading() },
                maxLines = LINHAS_DO_TITULO,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        modifier = modifier.then(
            if (rolado) Modifier.shadow(AmigoTheme.elevation.sombra(NIVEL_DE_ELEVACAO)) else Modifier,
        ),
        navigationIcon = {
            if (aoNavegar != null) {
                AmigoIconButton(
                    icone = navegacao.icone,
                    contentDescription = stringResource(navegacao.descricao),
                    onClick = aoNavegar,
                    tint = c.appbarIcon,
                )
            }
        },
        actions = acoes,
        expandedHeight = AmigoTheme.layout.appBar * LocalDensity.current.fontScale.coerceAtLeast(1f),
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = container,
            scrolledContainerColor = container,
            navigationIconContentColor = c.appbarIcon,
            titleContentColor = c.appbarTitle,
            actionIconContentColor = c.appbarIcon,
        ),
    )
}

/** Nível 2 do §4.5: app bar rolada, 3 dp de sombra no claro e nenhuma no escuro (o tom `surface-container` separa). */
private const val NIVEL_DE_ELEVACAO = 2

private const val LINHAS_DO_TITULO = 2
