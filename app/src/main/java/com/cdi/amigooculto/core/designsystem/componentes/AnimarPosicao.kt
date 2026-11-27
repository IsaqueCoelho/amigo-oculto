package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.offset
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.layout.onPlaced
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.round
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.launch

/** A última posição do item dentro do pai; não é estado observável, só memória entre duas colocações. */
private class PosicaoLembrada {
    var valor: IntOffset? = null
}

/**
 * Anima a troca de lugar do item dentro de uma coluna (o equivalente do `animateItem` de uma lista preguiçosa, para
 * colunas comuns): quando a posição dentro do pai muda, o item continua onde estava e desliza até o lugar novo em
 * `base` com `standard` (DS §4.8). Só anima enquanto [habilitado]; a primeira posição nunca anima. Com "Remover
 * animações" a troca é direta.
 *
 * Fica no início da cadeia de modificadores do item: o estado (a última posição e o deslocamento) mora no nó do item.
 */
fun Modifier.animarPosicao(habilitado: Boolean = true): Modifier = composed {
    val motion = AmigoTheme.motion
    val escopo = rememberCoroutineScope()
    val animar by rememberUpdatedState(habilitado && !motion.reduceMotion)
    val duracao by rememberUpdatedState(motion.base)
    val deslocamento = remember { Animatable(IntOffset.Zero, IntOffset.VectorConverter) }
    val ultima = remember { PosicaoLembrada() }
    this
        .onPlaced { coordenadas ->
            val nova = coordenadas.positionInParent().round()
            val anterior = ultima.valor
            ultima.valor = nova
            if (animar && anterior != null && anterior != nova) {
                // O item continua visualmente onde estava (soma o que ainda faltava de uma troca em andamento) e
                // desliza até o lugar novo. UNDISPATCHED: o salto inicial vale no mesmo quadro, sem piscar.
                escopo.launch(start = CoroutineStart.UNDISPATCHED) {
                    deslocamento.snapTo(deslocamento.value + anterior - nova)
                    deslocamento.animateTo(IntOffset.Zero, tween(durationMillis = duracao, easing = motion.standard))
                }
            }
        }
        .offset { deslocamento.value }
}
