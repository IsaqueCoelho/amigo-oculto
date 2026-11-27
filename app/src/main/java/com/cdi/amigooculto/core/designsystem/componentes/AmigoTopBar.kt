package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** O que o ícone de navegação da app bar faz: voltar (`arrow_back`) ou fechar (`close`). */
enum class AmigoNavegacao(@get:DrawableRes val icone: Int, val descricao: Int) {
    Voltar(AmigoIcons.ArrowBack, R.string.ds_voltar),
    Fechar(AmigoIcons.Close, R.string.ds_fechar),
}

/**
 * App bar pequena (DS §5.2): 64 dp, [titulo] em `titleLarge` à esquerda como título de tela, ícone de navegação de
 * 48 dp opcional ([aoNavegar] nulo = sem ícone), até 2 [acoes] e respeito ao inset da status bar. O container é
 * transparente sobre a faixa de céu e vira `surface-container` com [rolado] (o conteúdo rolou por baixo), em `fast`.
 * Nunca é letreiro: o letreiro é do palco.
 */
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
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleLarge,
            )
        },
        modifier = modifier,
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
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = container,
            scrolledContainerColor = container,
            navigationIconContentColor = c.appbarIcon,
            titleContentColor = c.appbarTitle,
            actionIconContentColor = c.appbarIcon,
        ),
    )
}
