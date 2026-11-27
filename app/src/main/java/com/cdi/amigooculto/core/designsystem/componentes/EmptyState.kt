package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.designsystem.theme.GlowMode
import com.cdi.amigooculto.core.designsystem.theme.brilhoDeCaixa
import kotlin.math.roundToInt

/** Medidas do estado vazio (DS §5.2 e adição "EmptyState compacto" da spec de telas). */
object EmptyStateDefaults {
    /** Arte do estado vazio padrão. */
    val Arte: Dp = 120.dp

    /** Arte da variante compacta, para quando o campo que resolve o vazio está logo acima. */
    val ArteCompacta: Dp = 72.dp

    /** Onde o conteúdo se ancora na altura livre. */
    const val ANCORAGEM_VERTICAL: Float = 0.4f
}

/**
 * Arte de linha do estado vazio (sol retrô e palmeira): decorativa (sem `contentDescription`), traço de 3 dp em
 * `letreiro-primary` e brilho `soft` em `glow-primary`: aceso no escuro, pintado (deslocado 2 dp) no claro, sem brilho no
 * modo plano.
 */
@Composable
fun AmigoArteDoVazio(tamanho: Dp, modifier: Modifier = Modifier) {
    val glow = AmigoTheme.glow
    val cor = AmigoTheme.componentColors.emptyArt
    Box(
        modifier = modifier
            .size(tamanho)
            .then(
                if (glow.mode == GlowMode.Lit) {
                    Modifier.brilhoDeCaixa(glow, glow.soft, AmigoTheme.colors.glowPrimary, CircleShape, AmigoTheme.escuro)
                } else {
                    Modifier
                },
            ),
    ) {
        if (glow.mode == GlowMode.Painted) {
            ArteDeLinha(AmigoTheme.colors.glowPrimary, Modifier.offset(y = glow.soft.offsetY))
        }
        ArteDeLinha(cor, Modifier)
    }
}

@Composable
private fun ArteDeLinha(cor: Color, modifier: Modifier) {
    Box(modifier = modifier.fillMaxSize()) {
        listOf(AmigoIcons.SolRetro, AmigoIcons.Palmeira).forEach { arte ->
            Image(
                painter = painterResource(arte),
                contentDescription = null,
                modifier = Modifier.matchParentSize(),
                colorFilter = ColorFilter.tint(cor),
            )
        }
    }
}

/**
 * Estado vazio (DS §5.2): [arte] (recebe o tamanho: 120 dp, ou 72 dp no [compacto]), [titulo] em `headlineSmall`,
 * [corpo] em `bodyMedium` `on-surface-variant` que ensina o próximo passo e [acao] opcional (Primário ou Secundário).
 * Centralizado e ancorado a 40 % da altura livre; o [compacto] tem padding 16/24 e arte de 72 dp, para quando o campo
 * que resolve o vazio está logo acima. A arte é decorativa e o brilho nunca pulsa.
 */
@Composable
fun EmptyState(
    arte: @Composable (Dp) -> Unit,
    titulo: String,
    corpo: String,
    modifier: Modifier = Modifier,
    compacto: Boolean = false,
    acao: (@Composable () -> Unit)? = null,
) {
    val c = AmigoTheme.componentColors
    val espacamento = AmigoTheme.spacing
    val margem = if (compacto) {
        PaddingValues(horizontal = espacamento.s6, vertical = espacamento.s4)
    } else {
        PaddingValues(horizontal = espacamento.s4, vertical = espacamento.s8)
    }
    Ancorado(modifier = modifier.fillMaxWidth(), ancorar = !compacto) {
        Column(
            modifier = Modifier.padding(margem),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(espacamento.s3),
        ) {
            arte(if (compacto) EmptyStateDefaults.ArteCompacta else EmptyStateDefaults.Arte)
            Text(
                text = titulo,
                modifier = Modifier.semantics { heading() },
                color = c.emptyTitle,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.headlineSmall,
            )
            Text(
                text = corpo,
                color = c.emptyBody,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyMedium,
            )
            if (acao != null) acao()
        }
    }
}

/** Centraliza na horizontal e, havendo altura limitada, ancora o topo do conteúdo a 40 % da altura livre que sobra. */
@Composable
private fun Ancorado(modifier: Modifier, ancorar: Boolean, conteudo: @Composable () -> Unit) {
    Layout(content = conteudo, modifier = modifier) { medidas, restricoes ->
        val peca = medidas.single().measure(restricoes.copy(minWidth = 0, minHeight = 0))
        val largura = if (restricoes.hasBoundedWidth) restricoes.maxWidth else peca.width
        val altura = if (ancorar && restricoes.hasBoundedHeight) restricoes.maxHeight else peca.height
        val sobra = (altura - peca.height).coerceAtLeast(0)
        layout(largura, altura) {
            peca.place((largura - peca.width) / 2, (sobra * EmptyStateDefaults.ANCORAGEM_VERTICAL).roundToInt())
        }
    }
}
