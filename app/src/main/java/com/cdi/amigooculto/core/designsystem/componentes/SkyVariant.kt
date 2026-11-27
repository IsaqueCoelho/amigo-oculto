package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * As quatro composições do céu (DS §5.3, `SkyBackdrop(variant)`).
 *
 * Cada uma diz ao chamador onde o texto **pode** ficar: [textFraction] é a fração de cima da altura do céu em que há
 * texto e botão (o contraste de `on-sky` é auditado só em zênite, alto e baixo) e [decorativeFraction] é o piso que
 * sobra embaixo (sol, horizonte, mar), que fica sempre sem texto e sem alvo de toque. As ações vão no calçadão, fora
 * do céu. `Orla` e `Nenhum` não têm piso: o céu é só um fundo.
 */
enum class SkyVariant(
    val textFraction: Float,
    internal val highStop: Float,
    internal val lowStop: Float,
    internal val horizon: Float,
    internal val sunFraction: Float,
    internal val sunMax: Dp,
) {
    /**
     * Passagem, confirmação, revelação, fim: degradê zênite 0 % → alto 45 % → baixo 70 % → horizonte 80 %; sol de 40 %
     * da altura do céu (máx. 240 dp); texto nos 58 % de cima, piso decorativo de 42 %.
     */
    Palco(
        textFraction = 0.58f,
        highStop = 0.45f,
        lowStop = 0.70f,
        horizon = 0.80f,
        sunFraction = 0.40f,
        sunMax = 240.dp,
    ),

    /**
     * Revelação (a raspadinha precisa de altura): zênite 0 % → alto 50 % → baixo 80 % → horizonte 90 %; sol de 20 %
     * (máx. 120 dp); texto e raspadinha nos 80 % de cima, piso decorativo de 20 %.
     */
    PalcoCompacto(
        textFraction = 0.80f,
        highStop = 0.50f,
        lowStop = 0.80f,
        horizon = 0.90f,
        sunFraction = 0.20f,
        sunMax = 120.dp,
    ),

    /** Formulários e listas: faixa de 200 dp `sky-zenith` → `surface` atrás da app bar; o resto é `surface`. */
    Orla(
        textFraction = 1f,
        highStop = 0f,
        lowStop = 0f,
        horizon = 0f,
        sunFraction = 0f,
        sunMax = 0.dp,
    ),

    /** Diálogos e sheets: só `surface`. */
    Nenhum(
        textFraction = 1f,
        highStop = 0f,
        lowStop = 0f,
        horizon = 0f,
        sunFraction = 0f,
        sunMax = 0.dp,
    ),
    ;

    /** O que sobra embaixo do texto: 42 % no `Palco`, 20 % no `PalcoCompacto`, 0 nas outras. */
    val decorativeFraction: Float get() = 1f - textFraction

    /** Só o palco tem sol, horizonte e mar (e, por isso, piso decorativo). */
    internal val hasStage: Boolean get() = horizon > 0f
}

/** Medidas do céu e do calçadão (DS §5.3 e §5.4) que não estão no `tokens.json`. */
object SkyBackdropDefaults {
    /** Piso decorativo mínimo: com a fonte a 200 % o céu encolhe, mas nunca abaixo disto (DS §5.4). */
    val MinFloor: Dp = 48.dp

    /** O sol do `Palco` sobe esta distância, uma vez (`slow decelerate`). */
    const val SUN_RISE_DP: Float = 12f

    /** Altura da faixa de céu da `Orla`. */
    val OrlaStrip: Dp = 200.dp

    /** O mar tem uma linha `sea` a 60 % a cada 11 dp, de 2 dp de espessura. */
    val SeaLineSpacing: Dp = 11.dp
    val SeaLineThickness: Dp = 2.dp
    const val SEA_LINE_ALPHA: Float = 0.6f

    /** Ladrilho da borda de ondas do calçadão (`pattern_ondas_calcadao`): semicírculos de 10 dp de raio. */
    val WaveTileWidth: Dp = 20.dp
    val WaveTileHeight: Dp = 12.dp

    /** Tamanho máximo da arte de cada palmeira (opcionais, nas laterais). */
    val PalmMax: Dp = 96.dp

    /** Altura mínima do cabeçalho do template Palco + lista. */
    val ListHeaderMinHeight: Dp = 280.dp

    /**
     * Faixas opacas do sol, em fração do diâmetro, de cima para baixo: os cortes horizontais ficam entre elas e a
     * metade de baixo (abaixo do horizonte) some. É a máscara `.sky__sun` da galeria.
     */
    val SunBands: List<ClosedFloatingPointRange<Float>> = listOf(
        0f..0.28f,
        0.295f..0.34f,
        0.36f..0.40f,
        0.425f..0.455f,
        0.48f..0.50f,
    )
}
