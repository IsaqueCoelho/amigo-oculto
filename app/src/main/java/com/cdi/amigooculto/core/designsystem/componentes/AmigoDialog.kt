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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.DialogWindowProvider
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Diálogo do sistema (DS §5.3): container `surface-container-high`, raio `xl`, padding 24, largura de 280 a 560 dp,
 * ícone opcional de 24 dp, [titulo] em `headlineSmall`, [corpo] em `bodyMedium` `on-surface-variant` e as ações
 * à direita (Texto "Cancelar" + Primário ou Perigo). Voltar e o toque fora (o `scrim` de 56 %) cancelam: [aoCancelar].
 *
 * **Destrutivo** ([destrutivo]): o botão de confirmação é o Perigo (`error`/`on-error`), o ícone padrão é `warning` e o
 * foco inicial vai para "Cancelar"; nos demais o foco inicial é o da confirmação (TASK-013: "Sortear agora?"). Sem
 * [rotuloCancelar] o diálogo só tem a confirmação ("Entendi"); Voltar e o toque fora continuam chamando [aoCancelar].
 * O [titulo] deve nomear o objeto e a consequência ("Apagar o grupo Família 2026?"),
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
    rotuloCancelar: String?,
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
            CorpoDoDialogo(
                titulo = titulo,
                corpo = corpo,
                rotuloConfirmar = rotuloConfirmar,
                aoConfirmar = aoConfirmar,
                rotuloCancelar = rotuloCancelar,
                aoCancelar = aoCancelar,
                modifier = modifier,
                destrutivo = destrutivo,
                icone = icone,
            )
        }
    }
}

/** O cartão do diálogo (container, texto e ações), sem a janela nem o `scrim`: é o que `AmigoDialog` põe no centro. */
@Suppress("LongParameterList") // TASK-010: composable interno que repassa os parametros do AmigoDialog.
@Composable
internal fun CorpoDoDialogo(
    titulo: String,
    corpo: String,
    rotuloConfirmar: String,
    aoConfirmar: () -> Unit,
    rotuloCancelar: String?,
    aoCancelar: () -> Unit,
    modifier: Modifier,
    destrutivo: Boolean,
    @DrawableRes icone: Int?,
) {
    ContainerDoDialogo(
        modifier = modifier,
        titulo = titulo,
        corpo = corpo,
        icone = icone,
        destrutivo = destrutivo,
        acoes = { foco ->
            // O foco inicial é o de "Cancelar" no diálogo destrutivo; nos demais (e sem "Cancelar") é o da confirmação.
            val focoNoCancelar = destrutivo && rotuloCancelar != null
            if (rotuloCancelar != null) {
                AmigoButton(
                    texto = rotuloCancelar,
                    onClick = aoCancelar,
                    modifier = if (focoNoCancelar) Modifier.focusRequester(foco) else Modifier,
                    variante = AmigoButtonVariant.Texto,
                    tamanho = AmigoButtonSize.M,
                )
            }
            AmigoButton(
                texto = rotuloConfirmar,
                onClick = aoConfirmar,
                modifier = if (focoNoCancelar) Modifier else Modifier.focusRequester(foco),
                variante = if (destrutivo) AmigoButtonVariant.Perigo else AmigoButtonVariant.Primario,
                tamanho = AmigoButtonSize.M,
            )
        },
    )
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

@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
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
    LaunchedEffect(Unit) { visivel = true }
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
        // O foco só pode ser pedido com o botão já composto; vale no teclado e no D-pad (no toque, botões não focam).
        LaunchedEffect(Unit) { foco.requestFocus() }
        Surface(
            modifier = modifier
                .widthIn(min = AmigoDialogDefaults.LarguraMinima, max = AmigoTheme.layout.contentMax)
                .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {},
            shape = AmigoDialogDefaults.shape,
            color = c.dialogContainer,
            tonalElevation = 0.dp,
            shadowElevation = AmigoTheme.elevation.sombra(AmigoDialogDefaults.NIVEL_DE_ELEVACAO),
        ) {
            // TASK-018: a copy longa do "Apagar o grupo?" a 200 % em 320 dp passa da altura da janela; rolar mantém
            // "Apagar grupo" ao alcance em vez de cortá-lo fora da tela (sem efeito quando cabe).
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()).padding(AmigoTheme.spacing.s6),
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
