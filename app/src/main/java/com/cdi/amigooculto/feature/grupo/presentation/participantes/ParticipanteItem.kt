package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoChipTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIconButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoListItem
import com.cdi.amigooculto.core.designsystem.componentes.StatusChip
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlinx.coroutines.delay

/** Medidas do item de participante que o tema não nomeia. */
internal object ParticipanteItemDefaults {
    /** O contorno `error` de 2 dp do item existente que pisca quando se tenta repetir o nome (DS §5.3). */
    val EspessuraDoDestaque = 2.dp

    /** Quantas vezes o contorno pisca (2 × `base`). */
    const val PISCADAS = 2

    /** Com "Remover animações" o contorno fica fixo por 1 s. */
    const val DESTAQUE_FIXO_MS = 1_000L

    /** O item novo entra descendo 8 dp (`space.2`). */
    val DescidaDaEntrada = 8.dp
}

/**
 * Item de participante na montagem (DS §5.3): líder `person`, nome e `delete` ("Remover Ana") no final; tocar no nome
 * abre o sheet "Editar nome". Compõe o `AmigoListItem`. Quando [destacar] é este item, ele rola até a tela e o contorno
 * `error` pisca duas vezes (nome repetido); quando [entra], aparece com fade e descendo 8 dp (`base decelerate`).
 */
@Composable
internal fun ParticipanteItemMontagem(
    participante: ParticipanteUi,
    destaque: DestaqueDoItem?,
    entra: Boolean,
    aoEditar: () -> Unit,
    aoRemover: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibilidade = remember { MutableTransitionState(!entra).apply { targetState = true } }
    AnimatedVisibility(visibleState = visibilidade, modifier = modifier, enter = entradaDoItem()) {
        ItemQuePisca(destacar = destaque?.takeIf { it.id == participante.id }) {
            AmigoListItem(
                titulo = participante.nome,
                lider = { AmigoIcon(AmigoIcons.Person, contentDescription = null) },
                final = {
                    AmigoIconButton(
                        icone = AmigoIcons.Delete,
                        contentDescription = stringResource(R.string.grupo_remover_descricao, participante.nome),
                        onClick = aoRemover,
                    )
                },
                aoClicar = aoEditar,
            )
        }
    }
}

@Composable
private fun entradaDoItem(): EnterTransition {
    val motion = AmigoTheme.motion
    val descida = with(LocalDensity.current) { ParticipanteItemDefaults.DescidaDaEntrada.roundToPx() }
    val fade = fadeIn(tween(motion.fade.coerceAtLeast(motion.base), easing = motion.decelerate))
    return if (motion.reduceMotion) {
        fade
    } else {
        fade + slideInVertically(tween(motion.base, easing = motion.decelerate)) { -descida }
    }
}

/** Rola até o item quando [destacar] chega e pisca o contorno `error` duas vezes (fixo por 1 s se reduzir movimento). */
@Composable
private fun ItemQuePisca(destacar: DestaqueDoItem?, conteudo: @Composable () -> Unit) {
    val requisitor = remember { BringIntoViewRequester() }
    val alfa = remember { Animatable(0f) }
    val motion = AmigoTheme.motion
    LaunchedEffect(destacar) {
        if (destacar == null) return@LaunchedEffect
        requisitor.bringIntoView()
        if (motion.reduceMotion) {
            alfa.snapTo(1f)
            delay(ParticipanteItemDefaults.DESTAQUE_FIXO_MS)
            alfa.snapTo(0f)
        } else {
            repeat(ParticipanteItemDefaults.PISCADAS) {
                alfa.animateTo(1f, tween(motion.base))
                alfa.animateTo(0f, tween(motion.base))
            }
        }
    }
    Box(
        modifier = Modifier
            .bringIntoViewRequester(requisitor)
            .border(
                ParticipanteItemDefaults.EspessuraDoDestaque,
                MaterialTheme.colorScheme.error.copy(alpha = alfa.value),
                MaterialTheme.shapes.medium,
            ),
    ) { conteudo() }
}

/**
 * Item de participante depois do sorteio (só leitura): nome, líder `hourglass_empty` ou `check_circle` e o chip
 * Pendente ou Revelou (ícone, texto e contorno: o status nunca é só cor). TalkBack lê "Ana, pendente" ou "Ana, já
 * revelou". Nada aqui diz quem tirou quem.
 */
@Composable
internal fun ParticipanteItemSorteado(participante: ParticipanteUi, modifier: Modifier = Modifier) {
    val descricao = stringResource(
        if (participante.revelou) R.string.grupo_item_revelou else R.string.grupo_item_pendente,
        participante.nome,
    )
    AmigoListItem(
        titulo = participante.nome,
        modifier = modifier.clearAndSetSemantics { contentDescription = descricao },
        lider = {
            AmigoIcon(
                if (participante.revelou) AmigoIcons.CheckCircle else AmigoIcons.HourglassEmpty,
                contentDescription = null,
            )
        },
        final = {
            if (participante.revelou) {
                StatusChip(stringResource(R.string.grupo_chip_revelou), AmigoIcons.Check, AmigoChipTom.Sucesso)
            } else {
                StatusChip(stringResource(R.string.grupo_chip_pendente), AmigoIcons.HourglassEmpty, AmigoChipTom.Contorno)
            }
        },
    )
}
