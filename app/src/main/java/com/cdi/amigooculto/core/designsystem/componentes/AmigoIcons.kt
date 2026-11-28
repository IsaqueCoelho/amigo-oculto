package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Os ícones do §5.1 como vetores em `res/drawable` (arte de linha da galeria do design system; sem
 * `material-icons-extended`). Tamanhos do sistema: 18 (chip), 20 (botão), 24 (padrão), 48 (selo de estado vazio).
 */
object AmigoIcons {
    val Add: Int @DrawableRes get() = R.drawable.ic_add
    val ArrowBack: Int @DrawableRes get() = R.drawable.ic_arrow_back
    val Block: Int @DrawableRes get() = R.drawable.ic_block
    val Celebration: Int @DrawableRes get() = R.drawable.ic_celebration
    val Check: Int @DrawableRes get() = R.drawable.ic_check
    val CheckCircle: Int @DrawableRes get() = R.drawable.ic_check_circle
    val ChevronRight: Int @DrawableRes get() = R.drawable.ic_chevron_right
    val Close: Int @DrawableRes get() = R.drawable.ic_close
    val Delete: Int @DrawableRes get() = R.drawable.ic_delete
    val Edit: Int @DrawableRes get() = R.drawable.ic_edit
    val Error: Int @DrawableRes get() = R.drawable.ic_error
    val Event: Int @DrawableRes get() = R.drawable.ic_event
    val Group: Int @DrawableRes get() = R.drawable.ic_group
    val HourglassEmpty: Int @DrawableRes get() = R.drawable.ic_hourglass_empty
    val Info: Int @DrawableRes get() = R.drawable.ic_info
    val LocationOn: Int @DrawableRes get() = R.drawable.ic_location_on
    val Lock: Int @DrawableRes get() = R.drawable.ic_lock
    val LockClock: Int @DrawableRes get() = R.drawable.ic_lock_clock
    val MoreVert: Int @DrawableRes get() = R.drawable.ic_more_vert
    val Payments: Int @DrawableRes get() = R.drawable.ic_payments
    val Person: Int @DrawableRes get() = R.drawable.ic_person
    val RestartAlt: Int @DrawableRes get() = R.drawable.ic_restart_alt
    val Shuffle: Int @DrawableRes get() = R.drawable.ic_shuffle
    val Swipe: Int @DrawableRes get() = R.drawable.ic_swipe
    val Undo: Int @DrawableRes get() = R.drawable.ic_undo
    val Visibility: Int @DrawableRes get() = R.drawable.ic_visibility
    val VisibilityOff: Int @DrawableRes get() = R.drawable.ic_visibility_off
    val Warning: Int @DrawableRes get() = R.drawable.ic_warning

    /** Arte de linha do estado vazio (sol retrô listrado); decorativa, 120 dp. */
    val SolRetro: Int @DrawableRes get() = R.drawable.ic_sol_retro

    /** Arte de linha do estado vazio (palmeira); decorativa, 120 dp. */
    val Palmeira: Int @DrawableRes get() = R.drawable.ic_palmeira
}

/** Ícone do sistema: a cor herda do conteúdo ([LocalContentColor]) e o tamanho padrão é 24 dp. */
@Composable
fun AmigoIcon(
    @DrawableRes icone: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    tint: Color = LocalContentColor.current,
    tamanho: Dp = 24.dp,
) {
    Icon(
        painter = painterResource(icone),
        contentDescription = contentDescription,
        modifier = modifier.size(tamanho),
        tint = tint,
    )
}

/**
 * Ícone sozinho = botão de 48 dp com [contentDescription] no verbo ("Remover Ana"), alvo mínimo do sistema e o anel
 * `focus-ring` no foco por teclado/D-pad (DS §5.1).
 */
@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun AmigoIconButton(
    @DrawableRes icone: Int,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    tint: Color = LocalContentColor.current,
) {
    val interacao = remember { MutableInteractionSource() }
    val alvo = AmigoTheme.layout.touchTarget
    IconButton(
        onClick = onClick,
        modifier = modifier
            .size(alvo)
            .anelDeFoco(interacao, AmigoTheme.radius.full),
        enabled = enabled,
        interactionSource = interacao,
    ) {
        AmigoIcon(icone, contentDescription, tint = if (enabled) tint else AmigoTheme.colors.disabledContent)
    }
}
