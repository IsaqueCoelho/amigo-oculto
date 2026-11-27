package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.BasicAlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Medidas e forma do diálogo (DS §5.3). */
object AmigoDialogDefaults {
    /** Largura mínima do container: 280 dp. */
    val LarguraMinima: Dp = 280.dp

    /** Forma do diálogo: `extraLarge` (raio `xl`, 32 dp). */
    val shape
        @Composable get() = MaterialTheme.shapes.extraLarge

    /** Escala inicial da entrada (fade + escala 0,92 → 1). */
    const val ESCALA_DE_ENTRADA: Float = 0.92f
}

/**
 * Diálogo do sistema (DS §5.3): container `surface-container-high`, raio `xl`, padding 24, largura de 280 a 560 dp, ícone
 * opcional de 24 dp, [titulo] em `headlineSmall`, [corpo] em `bodyMedium` `on-surface-variant` e as ações à direita
 * (Texto "Cancelar" + Primário ou Perigo). Voltar e o toque fora (o `scrim` de 56 %) cancelam: [aoCancelar].
 *
 * **Destrutivo** ([destrutivo]): o botão de confirmação é o Perigo (`error`/`on-error`), o ícone padrão é `warning` e o
 * foco inicial vai para "Cancelar". O [titulo] deve nomear o objeto e a consequência ("Apagar o grupo Família 2026?"),
 * o [corpo] dizer o que some e se dá para desfazer, e [rotuloConfirmar] repetir o verbo ("Apagar grupo"). Os textos são
 * do chamador. Entra com fade e escala 0,92 → 1 em `base`; com "Remover animações", só fade de 120 ms.
 */
@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmigoDialog(
    titulo: String,
    corpo: String,
    rotuloConfirmar: String,
    aoConfirmar: () -> Unit,
    rotuloCancelar: String,
    aoCancelar: () -> Unit,
    modifier: Modifier = Modifier,
    destrutivo: Boolean = false,
    @DrawableRes icone: Int? = if (destrutivo) AmigoIcons.Warning else null,
) {
    BasicAlertDialog(
        onDismissRequest = aoCancelar,
        modifier = Modifier,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        SemDimDaJanela()
        CenaDoDialogo(aoCancelar) {
            ContainerDoDialogo(
                modifier = modifier,
                titulo = titulo,
                corpo = corpo,
                icone = icone,
                destrutivo = destrutivo,
                acoes = { foco ->
                    AmigoButton(
                        texto = rotuloCancelar,
                        onClick = aoCancelar,
                        modifier = if (destrutivo) Modifier.focusRequester(foco) else Modifier,
                        variante = AmigoButtonVariant.Texto,
                        tamanho = AmigoButtonSize.M,
                    )
                    AmigoButton(
                        texto = rotuloConfirmar,
                        onClick = aoConfirmar,
                        variante = if (destrutivo) AmigoButtonVariant.Perigo else AmigoButtonVariant.Primario,
                        tamanho = AmigoButtonSize.M,
                    )
                },
            )
        }
    }
}

/** O `scrim` do tema (56 %) substitui o escurecimento padrão da janela do diálogo. */
@Composable
private fun SemDimDaJanela() {
    val janela = (LocalView.current.parent as? DialogWindowProvider)?.window
    LaunchedEffect(janela) { janela?.setDimAmount(0f) }
}

@Composable
private fun CenaDoDialogo(aoCancelar: () -> Unit, conteudo: @Composable () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(AmigoTheme.componentColors.dialogScrim)
            .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) { aoCancelar() }
            .padding(AmigoTheme.spacing.s6),
        contentAlignment = Alignment.Center,
    ) {
        conteudo()
    }
}

@Composable
private fun ContainerDoDialogo(
    modifier: Modifier,
    titulo: String,
    corpo: String,
    icone: Int?,
    destrutivo: Boolean,
    acoes: @Composable (FocusRequester) -> Unit,
) {
    val c = AmigoTheme.componentColors
    val motion = AmigoTheme.motion
    val foco = remember { FocusRequester() }
    var visivel by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        visivel = true
        if (destrutivo) foco.requestFocus()
    }
    val entrada = fadeIn(tween(motion.base.coerceAtLeast(motion.fade), easing = motion.emphasizedDecelerate)) +
        if (motion.reduceMotion) {
            EnterTransition.None
        } else {
            scaleIn(
                animationSpec = tween(motion.base, easing = motion.emphasizedDecelerate),
                initialScale = AmigoDialogDefaults.ESCALA_DE_ENTRADA,
            )
        }
    AnimatedVisibility(visible = visivel, enter = entrada) {
        Surface(
            modifier = modifier
                .widthIn(min = AmigoDialogDefaults.LarguraMinima, max = AmigoTheme.layout.contentMax)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            shape = AmigoDialogDefaults.shape,
            color = c.dialogContainer,
            tonalElevation = 0.dp,
        ) {
            Column(
                modifier = Modifier.padding(AmigoTheme.spacing.s6),
                verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4),
            ) {
                if (icone != null) {
                    AmigoIcon(
                        icone = icone,
                        contentDescription = null,
                        tint = if (destrutivo) MaterialTheme.colorScheme.error else c.dialogBody,
                    )
                }
                Text(
                    text = titulo,
                    modifier = Modifier.semantics { heading() },
                    color = c.dialogTitle,
                    style = MaterialTheme.typography.headlineSmall,
                )
                Text(text = corpo, color = c.dialogBody, style = MaterialTheme.typography.bodyMedium)
                FlowRow(
                    modifier = Modifier.align(Alignment.End),
                    horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.End),
                ) { acoes(foco) }
            }
        }
    }
}
