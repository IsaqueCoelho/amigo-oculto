package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoChipTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIconButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoListItem
import com.cdi.amigooculto.core.designsystem.componentes.StatusChip
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlinx.coroutines.delay

/**
 * Item de participante (DS §5.3). Na montagem: líder `person`, nome e `delete` ("Remover Ana") no final; tocar no nome
 * abre o sheet "Editar nome". Depois do sorteio: só leitura, líder `hourglass_empty` ou `check_circle` e o chip
 * Pendente ou Revelou (ícone, texto e contorno: o status nunca é só cor), lido como "Ana, pendente" ou "Ana, já
 * revelou". Quem criou PIN aparece tocável ("Revelou · rever com PIN", `chevron_right`, lido como "Ana, já revelou.
 * Toque duas vezes para rever com PIN."); quem não criou não tem ação. Nada aqui diz quem tirou quem. Compõe o
 * `AmigoListItem`.
 *
 * Movimento (spec, tela 3): [entra] = fade + desce 8 dp (`base decelerate`); [ItemExibido.saindo] = fade + recolhe
 * (`base`) e, no fim, [aoSaiu]; ao sortear o `delete` esmaece em `fast` antes de o chip aparecer. Quando [destacar]
 * é este item, ele rola até a tela e o contorno `error` pisca duas vezes (nome repetido).
 */
@Suppress("LongParameterList") // TASK-013: item Compose, um callback por ação do item.
@Composable
internal fun ParticipanteItem(
    item: ItemExibido,
    etapa: EtapaDoGrupo,
    destaque: DestaqueDoItem?,
    entra: Boolean,
    aoEditar: () -> Unit,
    aoRemover: () -> Unit,
    aoRever: () -> Unit,
    aoSaiu: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val visibilidade = remember { MutableTransitionState(!entra) }
    visibilidade.targetState = !item.saindo
    if (item.saindo) AvisarQuandoSair(visibilidade, aoSaiu)
    AnimatedVisibility(
        visibleState = visibilidade,
        modifier = modifier,
        enter = entradaDoItem(),
        exit = saidaDoItem(),
    ) {
        ItemQuePisca(destacar = destaque?.takeIf { it.id == item.pessoa.id }) {
            CorpoDoItem(item, etapa == EtapaDoGrupo.Montando, aoEditar, aoRemover, aoRever)
        }
    }
}

/** Chama [aoSaiu] uma vez, quando a animação de saída do item acaba. */
@Composable
private fun AvisarQuandoSair(visibilidade: MutableTransitionState<Boolean>, aoSaiu: () -> Unit) {
    val terminou = visibilidade.isIdle && !visibilidade.currentState
    val atual by rememberUpdatedState(aoSaiu)
    LaunchedEffect(terminou) { if (terminou) atual() }
}

/**
 * O item em si. O `delete` e o toque para editar valem enquanto [montando]; ao sortear, o `delete` esmaece em `fast` e
 * só então o item vira a versão só leitura (o `AmigoListItem` troca de estrutura ao perder o toque, então a troca não
 * pode acontecer no meio do esmaecer).
 */
@Composable
private fun CorpoDoItem(
    item: ItemExibido,
    montando: Boolean,
    aoEditar: () -> Unit,
    aoRemover: () -> Unit,
    aoRever: () -> Unit,
) {
    val pessoa = item.pessoa
    val remover = rememberRemoverDoItem(montando)
    val comRemover = remover.visivel
    // Só quem revelou e criou PIN tem o que fazer depois do sorteio: rever (o item todo é o alvo, como na Passagem).
    val reve = !comRemover && pessoa.revelou && pessoa.comPin
    val descricao = stringResource(
        when {
            reve -> R.string.grupo_item_revelou_com_pin
            pessoa.revelou -> R.string.grupo_item_revelou
            else -> R.string.grupo_item_pendente
        },
        pessoa.nome,
    )
    AmigoListItem(
        titulo = pessoa.nome,
        modifier = when {
            comRemover -> Modifier
            reve -> Modifier.semantics { contentDescription = descricao }
            else -> Modifier.clearAndSetSemantics { contentDescription = descricao }
        },
        apoio = if (reve) stringResource(R.string.grupo_item_apoio_rever) else null,
        lider = { AmigoIcon(iconeDoLider(comRemover, pessoa.revelou), contentDescription = null) },
        final = { FinalDoItem(item, comRemover, reve, remover.alfa.value, aoRemover) },
        aoClicar = when {
            comRemover -> ({ if (!item.saindo) aoEditar() })
            reve -> aoRever
            else -> null
        },
    )
}

/** O `delete` na montagem, o `chevron_right` de quem tem PIN, o chip de status nos outros casos. */
@Composable
private fun FinalDoItem(
    item: ItemExibido,
    comRemover: Boolean,
    reve: Boolean,
    alfaDoRemover: Float,
    aoRemover: () -> Unit,
) {
    when {
        comRemover -> AmigoIconButton(
            icone = AmigoIcons.Delete,
            contentDescription = stringResource(R.string.grupo_remover_descricao, item.pessoa.nome),
            onClick = { if (!item.saindo) aoRemover() },
            modifier = Modifier.graphicsLayer { alpha = alfaDoRemover },
        )

        reve -> AmigoIcon(AmigoIcons.ChevronRight, contentDescription = null)

        else -> ChipDeStatus(item.pessoa.revelou)
    }
}

/** O `delete` do item: visível enquanto se monta e, ao sortear, esmaece em `fast` antes de sumir. */
private class RemoverDoItem(montando: Boolean) {
    var visivel by mutableStateOf(montando)
    val alfa = Animatable(if (montando) 1f else 0f)

    suspend fun acompanhar(montando: Boolean, esmaecerMs: Int) {
        if (montando) {
            alfa.snapTo(1f)
            visivel = true
        } else {
            alfa.animateTo(0f, tween(esmaecerMs))
            visivel = false
        }
    }
}

@Composable
private fun rememberRemoverDoItem(montando: Boolean): RemoverDoItem {
    val remover = remember { RemoverDoItem(montando) }
    val esmaecerMs = AmigoTheme.motion.fast
    LaunchedEffect(montando) { remover.acompanhar(montando, esmaecerMs) }
    return remover
}

private fun iconeDoLider(montando: Boolean, revelou: Boolean): Int = when {
    montando -> AmigoIcons.Person
    revelou -> AmigoIcons.CheckCircle
    else -> AmigoIcons.HourglassEmpty
}

@Composable
private fun ChipDeStatus(revelou: Boolean) {
    if (revelou) {
        StatusChip(stringResource(R.string.grupo_chip_revelou), AmigoIcons.Check, AmigoChipTom.Sucesso)
    } else {
        StatusChip(stringResource(R.string.grupo_chip_pendente), AmigoIcons.HourglassEmpty, AmigoChipTom.Contorno)
    }
}

/** Rola até o item quando [destacar] chega e pisca o contorno `error` 2 vezes (fixo por 1 s se reduzir movimento). */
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
