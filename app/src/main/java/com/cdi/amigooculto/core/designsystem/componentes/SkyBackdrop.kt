package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.layout.layoutId
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

private const val ID_DA_ARTE = "ceu-arte"
private const val ID_DO_TOPO = "ceu-topo"
private const val ID_DO_CORPO = "ceu-corpo"

/**
 * Fundo de céu (DS §5.3). Desenha o [variant] atrás do conteúdo e arruma o texto **só na zona de texto**
 * ([SkyVariant.textFraction] de cima): o piso decorativo (sol, horizonte, mar) nunca recebe texto nem botão, e as
 * ações do palco vão no calçadão, fora daqui.
 *
 * - [top] fica encostado no topo do céu (o inset da status bar e o `close`/`arrow_back` de 48 dp, em `on-sky`): quem o
 *   passa inclui o inset. [content] fica centrado no que sobra da zona de texto. Os dois herdam `on-sky` como cor.
 * - **Altura**: o céu ocupa o que o pai der (use `weight(1f)` ou `heightIn(min = …)`), mas nunca menos que o conteúdo
 *   mais [SkyBackdropDefaults.MinFloor] de piso: com a fonte a 200 % o calçadão cresce, o céu encolhe e, no limite, o
 *   pai passa a rolar. Se o pai fixar uma altura menor que isso, o degradê e o sol continuam medidos pela altura que o
 *   texto exige (o texto nunca cai no horizonte); o que não cabe é recortado.
 * - O sol do `Palco` sobe [SkyBackdropDefaults.SUN_RISE_DP] dp uma vez (`slow decelerate`) se [animateSun]; com
 *   "Remover animações" ou `animateSun = false` ele já nasce no lugar.
 * - [palmeiras] liga as palmeiras laterais (arte de linha, opcionais); [bordaDeCalcadao] desenha, no pé do céu, a borda
 *   de ondas do calçadão (`pattern_ondas_calcadao`) para quando o calçadão começa logo abaixo.
 * - Acessibilidade: o céu é arte decorativa, sem semântica. O texto só nos [SkyVariant.textFraction] de cima garante o
 *   contraste auditado de `on-sky`.
 */
@Suppress("LongParameterList") // TASK-011: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun SkyBackdrop(
    variant: SkyVariant,
    modifier: Modifier = Modifier,
    palmeiras: Boolean = false,
    bordaDeCalcadao: Boolean = false,
    animateSun: Boolean = true,
    top: (@Composable () -> Unit)? = null,
    content: @Composable () -> Unit = {},
) {
    val cores = AmigoTheme.colors
    val superficie = MaterialTheme.colorScheme.surface
    val subida = rememberSubidaDoSol(variant, animateSun)
    val palmeira = if (palmeiras && variant.hasStage) painterResource(AmigoIcons.Palmeira) else null
    val ondas = painterResource(R.drawable.pattern_ondas_calcadao)
    val arte = remember(cores, superficie, subida, palmeira) {
        ArteDoCeu(cores, superficie, { subida.value }, palmeira)
    }
    val desenho = when (variant) {
        SkyVariant.Palco, SkyVariant.PalcoCompacto -> Modifier.ceuDePalco(variant, arte)
        SkyVariant.Orla -> Modifier.ceuDaOrla(arte)
        SkyVariant.Nenhum -> Modifier.ceuNenhum(arte)
    }
    val corDoTexto = if (variant.hasStage) cores.onSky else LocalContentColor.current
    val estiloDoTexto = MaterialTheme.typography.bodyLarge.copy(textAlign = TextAlign.Center)
    Layout(
        content = {
            Box(Modifier.layoutId(ID_DA_ARTE).then(desenho))
            if (top != null) {
                Box(Modifier.layoutId(ID_DO_TOPO)) {
                    CompositionLocalProvider(LocalContentColor provides corDoTexto, top)
                }
            }
            Box(Modifier.layoutId(ID_DO_CORPO)) {
                CompositionLocalProvider(LocalContentColor provides corDoTexto) {
                    if (variant.hasStage) ProvideTextStyle(estiloDoTexto, content) else content()
                }
            }
        },
        modifier = modifier
            .clipToBounds()
            .then(if (bordaDeCalcadao && variant.hasStage) Modifier.bordaDeOndas(ondas, superficie) else Modifier),
    ) { medidas, restricoes -> medirCeu(variant, medidas, restricoes) }
}

/** O sol sobe de [SkyBackdropDefaults.SUN_RISE_DP] dp até 0 uma vez, só no `Palco` e sem "Remover animações". */
@Composable
private fun rememberSubidaDoSol(variant: SkyVariant, animar: Boolean): Animatable<Float, AnimationVector1D> {
    val movimento = AmigoTheme.motion
    val sobe = animar && variant == SkyVariant.Palco && movimento.slow > 0
    val subida = remember { Animatable(if (sobe) SkyBackdropDefaults.SUN_RISE_DP else 0f) }
    LaunchedEffect(sobe) {
        if (sobe) {
            subida.snapTo(SkyBackdropDefaults.SUN_RISE_DP)
            subida.animateTo(0f, tween(movimento.slow, easing = movimento.decelerate))
        } else {
            subida.snapTo(0f)
        }
    }
    return subida
}

/**
 * Mede o céu. Topo e corpo são medidos com altura livre; a altura do céu é a que o pai pede ou, se o conteúdo mais o
 * piso mínimo pedirem mais, essa. A arte é medida na altura de referência `max(céu, conteúdo ÷ fração de texto)`: assim
 * o conteúdo cabe sempre na zona de texto da arte, mesmo quando o céu visível é menor.
 */
private fun MeasureScope.medirCeu(
    variant: SkyVariant,
    medidas: List<Measurable>,
    restricoes: Constraints,
): MeasureResult {
    val largura = if (restricoes.hasBoundedWidth) restricoes.maxWidth else restricoes.minWidth
    val livre = Constraints(minWidth = largura, maxWidth = largura, minHeight = 0, maxHeight = Constraints.Infinity)
    val topo = medidas.firstOrNull { it.layoutId == ID_DO_TOPO }?.measure(livre)
    val corpo = medidas.first { it.layoutId == ID_DO_CORPO }.measure(livre)
    val alturaDoTopo = topo?.height ?: 0
    val usado = alturaDoTopo + corpo.height
    val altura: Int
    val referencia: Int
    if (variant.hasStage) {
        altura = max(restricoes.minHeight, usado + SkyBackdropDefaults.MinFloor.roundToPx())
            .coerceAtMost(restricoes.maxHeight)
        referencia = max(altura, ceil(usado / variant.textFraction).toInt())
    } else {
        altura = if (restricoes.hasBoundedHeight) restricoes.maxHeight else max(restricoes.minHeight, usado)
        referencia = altura
    }
    val arte = medidas.first { it.layoutId == ID_DA_ARTE }.measure(Constraints.fixed(largura, referencia))
    val zonaDeTexto = (variant.textFraction * referencia).roundToInt()
    val folga = if (variant.hasStage) ((zonaDeTexto - usado) / 2).coerceAtLeast(0) else 0
    val yDoCorpo = alturaDoTopo + folga
    return layout(largura, altura) {
        arte.place(0, 0)
        topo?.place(0, 0)
        corpo.place(0, yDoCorpo)
    }
}
