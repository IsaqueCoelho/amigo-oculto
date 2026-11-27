package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Medidas do item de lista (DS §5.2). */
object AmigoListItemDefaults {
    /** Tamanho do slot líder. */
    val TamanhoDoLider: Dp = 24.dp

    /** Elevação do item: nível 1 (sombra de 1 dp no claro; no escuro o tom `surface-container-low` já separa). */
    const val NIVEL_DE_ELEVACAO: Int = 1

    /** Linhas do título antes das reticências. */
    const val LINHAS_DO_TITULO: Int = 2
}

/**
 * Item de lista base (DS §5.2): no mínimo 64 dp, container `surface-container-low`, raio `md`, padding 16/12 e
 * slots [lider] (24 dp), [titulo] em `titleMedium` (até 2 linhas, depois reticências), [apoio] em `bodySmall` e [final]
 * (chip, ícone de 48 dp ou `chevron_right`). Com [aoClicar] o item todo é o alvo: ripple de 10 % ao pressionar e anel
 * de foco; sem ele (ou [habilitado] falso) não é clicável e o título continua legível em `on-surface`, porque o chip
 * carrega o estado. Os organismos de objeto (item de participante, cartão de grupo) são das features e compõem este.
 */
@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun AmigoListItem(
    titulo: String,
    modifier: Modifier = Modifier,
    apoio: String? = null,
    lider: (@Composable () -> Unit)? = null,
    final: (@Composable () -> Unit)? = null,
    aoClicar: (() -> Unit)? = null,
    habilitado: Boolean = true,
) {
    val c = AmigoTheme.componentColors
    val interacao = remember { MutableInteractionSource() }
    val forma = MaterialTheme.shapes.medium
    val moldura = modifier
        .fillMaxWidth()
        .heightIn(min = AmigoTheme.spacing.s16)
    val sombra = AmigoTheme.elevation.sombra(AmigoListItemDefaults.NIVEL_DE_ELEVACAO)
    val conteudo: @Composable () -> Unit = { ConteudoDoItem(titulo, apoio, lider, final) }
    if (aoClicar != null && habilitado) {
        Surface(
            onClick = aoClicar,
            modifier = moldura.anelDeFoco(interacao, AmigoTheme.radius.md),
            shape = forma,
            color = c.listitemParticipanteContainer,
            contentColor = c.listitemParticipanteName,
            shadowElevation = sombra,
            interactionSource = interacao,
            content = conteudo,
        )
    } else {
        Surface(
            modifier = moldura.semantics(mergeDescendants = true) {},
            shape = forma,
            color = c.listitemParticipanteContainer,
            contentColor = c.listitemParticipanteName,
            shadowElevation = sombra,
            content = conteudo,
        )
    }
}

@Composable
private fun ConteudoDoItem(
    titulo: String,
    apoio: String?,
    lider: (@Composable () -> Unit)?,
    final: (@Composable () -> Unit)?,
) {
    val c = AmigoTheme.componentColors
    val espacamento = AmigoTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = espacamento.s4, vertical = espacamento.s3),
        horizontalArrangement = Arrangement.spacedBy(espacamento.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (lider != null) {
            CompositionLocalProvider(
                LocalContentColor provides c.listitemParticipanteIcon,
                content = lider,
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = titulo,
                color = c.listitemParticipanteName,
                maxLines = AmigoListItemDefaults.LINHAS_DO_TITULO,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.titleMedium,
            )
            if (apoio != null) {
                Text(
                    text = apoio,
                    color = c.listitemParticipanteSupporting,
                    style = MaterialTheme.typography.bodySmall,
                )
            }
        }
        if (final != null) {
            CompositionLocalProvider(
                LocalContentColor provides c.listitemParticipanteIcon,
                content = final,
            )
        }
    }
}
