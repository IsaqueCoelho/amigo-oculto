package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoColors
import kotlin.math.ceil
import kotlin.math.min

/** Fração da arte da palmeira (viewport 120) onde fica a base do tronco: 78 / 120. */
private const val BASE_DA_PALMEIRA = 0.65f

/**
 * Quanto da arte da palmeira, de cima para baixo, vai da ponta das folhas à base: (78 - 30) / 120 mais a meia espessura
 * do traço e a folga das curvas, para as folhas nunca invadirem a zona de texto.
 */
private const val ALTURA_DA_PALMEIRA = 0.45f

/**
 * O que a arte do céu precisa para desenhar: as cores do tema, a subida do sol (em dp, lida só na fase de desenho) e
 * as artes opcionais.
 */
internal class ArteDoCeu(
    val cores: AmigoColors,
    val superficie: Color,
    val subidaDoSolDp: () -> Float,
    val palmeira: Painter?,
)

/**
 * Céu do palco desenhado numa tela de altura de **referência** (a altura deste nó): degradê, sol com cortes, mar e
 * palmeiras. A referência pode ser maior que o céu visível (o `SkyBackdrop` recorta): assim o texto nunca cai no
 * horizonte quando a fonte cresce. Degradê, sol e mar são montados uma vez por tamanho (`drawWithCache`); só a
 * subida do sol é lida a cada quadro, sem recomposição.
 */
internal fun Modifier.ceuDePalco(variant: SkyVariant, arte: ArteDoCeu): Modifier = drawWithCache {
    val largura = size.width
    val referencia = size.height
    val cores = arte.cores
    val horizonte = variant.horizon * referencia
    val ceu = Brush.verticalGradient(
        0f to cores.skyZenith,
        variant.highStop to cores.skyHigh,
        variant.lowStop to cores.skyLow,
        variant.horizon to cores.skyHorizon,
        1f to cores.skyHorizon,
        startY = 0f,
        endY = referencia,
    )
    val diametro = min(variant.sunFraction * referencia, variant.sunMax.toPx())
    val topoDoSol = horizonte - diametro / 2f
    val sol = Brush.verticalGradient(
        colors = listOf(cores.sunTop, cores.sunBottom),
        startY = topoDoSol,
        endY = topoDoSol + diametro,
    )
    val mar = Brush.verticalGradient(
        colors = listOf(cores.skyLow, cores.skyHigh),
        startY = horizonte,
        endY = referencia,
    )
    val passoDoMar = SkyBackdropDefaults.SeaLineSpacing.toPx()
    val espessuraDoMar = SkyBackdropDefaults.SeaLineThickness.toPx()
    val linhaDoMar = cores.sea.copy(alpha = SkyBackdropDefaults.SEA_LINE_ALPHA)
    onDrawBehind {
        drawRect(ceu, size = Size(largura, referencia))
        translate(top = arte.subidaDoSolDp().dp.toPx()) {
            desenharSol(sol, centroX = largura / 2f, topo = topoDoSol, diametro = diametro)
        }
        drawRect(mar, topLeft = Offset(0f, horizonte), size = Size(largura, referencia - horizonte))
        var y = horizonte
        while (y < referencia) {
            drawRect(linhaDoMar, topLeft = Offset(0f, y), size = Size(largura, espessuraDoMar))
            y += passoDoMar
        }
        arte.palmeira?.let { desenharPalmeiras(it, variant, cores.sea, largura, referencia) }
    }
}

/** O sol retrô: círculo em degradê `sun-top` → `sun-bottom` visto só pelas faixas opacas (os cortes são as folgas). */
private fun DrawScope.desenharSol(sol: Brush, centroX: Float, topo: Float, diametro: Float) {
    val raio = diametro / 2f
    SkyBackdropDefaults.SunBands.forEach { faixa ->
        clipRect(
            left = centroX - raio,
            top = topo + faixa.start * diametro,
            right = centroX + raio,
            bottom = topo + faixa.endInclusive * diametro,
        ) {
            drawCircle(sol, radius = raio, center = Offset(centroX, topo + raio))
        }
    }
}

/**
 * Uma palmeira em cada lateral, com a base no horizonte e as folhas sempre abaixo da zona de texto: a arte encolhe
 * quando o piso é baixo. A da direita é o espelho da esquerda.
 */
private fun DrawScope.desenharPalmeiras(
    palmeira: Painter,
    variant: SkyVariant,
    cor: Color,
    largura: Float,
    referencia: Float,
) {
    val piso = (variant.horizon - variant.textFraction) * referencia
    val lado = min(SkyBackdropDefaults.PalmMax.toPx(), piso / ALTURA_DA_PALMEIRA)
    val topo = variant.horizon * referencia - BASE_DA_PALMEIRA * lado
    val tamanho = Size(lado, lado)
    translate(left = 0f, top = topo) {
        with(palmeira) { draw(tamanho, colorFilter = ColorFilter.tint(cor)) }
    }
    translate(left = largura, top = topo) {
        scale(scaleX = -1f, scaleY = 1f, pivot = Offset.Zero) {
            with(palmeira) { draw(tamanho, colorFilter = ColorFilter.tint(cor)) }
        }
    }
}

/** Céu da `Orla`: `sky-zenith` → `surface` nos primeiros 200 dp; o resto é `surface`. */
internal fun Modifier.ceuDaOrla(arte: ArteDoCeu): Modifier = drawWithCache {
    val faixa = SkyBackdropDefaults.OrlaStrip.toPx()
    val degrade = Brush.verticalGradient(
        colors = listOf(arte.cores.skyZenith, arte.superficie),
        startY = 0f,
        endY = faixa,
    )
    onDrawBehind {
        drawRect(arte.superficie)
        drawRect(degrade, size = Size(size.width, min(faixa, size.height)))
    }
}

/** Fundo sem céu: só `surface`. */
internal fun Modifier.ceuNenhum(arte: ArteDoCeu): Modifier = drawWithCache {
    onDrawBehind { drawRect(arte.superficie) }
}

/**
 * Borda de ondas do calçadão no pé do céu: o ladrilho `pattern_ondas_calcadao` repetido na horizontal, na cor da
 * superfície, de modo que os semicírculos do calçadão subam sobre o mar.
 */
internal fun Modifier.bordaDeOndas(ondas: Painter, cor: Color): Modifier = drawWithCache {
    val ladrilho = Size(SkyBackdropDefaults.WaveTileWidth.toPx(), SkyBackdropDefaults.WaveTileHeight.toPx())
    val colunas = ceil(size.width / ladrilho.width).toInt()
    val filtro = ColorFilter.tint(cor)
    onDrawWithContent {
        drawContent()
        repeat(colunas) { coluna ->
            translate(left = coluna * ladrilho.width, top = size.height - ladrilho.height) {
                with(ondas) { draw(ladrilho, colorFilter = filtro) }
            }
        }
    }
}
