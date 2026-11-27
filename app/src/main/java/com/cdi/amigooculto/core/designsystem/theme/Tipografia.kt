package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.material3.Typography
import androidx.compose.runtime.Immutable
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.sp
import com.cdi.amigooculto.R

/**
 * Famílias do design system (DS §4.1). As duas vêm de `res/font/` (OFL 1.1, licenças em `assets/licenses/`); nenhuma
 * é baixada: o app é 100% offline, sem provedor de fontes.
 */
object AmigoFontes {
    /** Display: só letreiro e títulos fixos de até 4 palavras; nome digitado nunca usa esta família. */
    val Righteous: FontFamily = FontFamily(Font(R.font.righteous_regular))

    /** Texto: eixo `wght` variável (API 26+) nos pesos 400/500/600/700/800 do §9. */
    val Lexend: FontFamily = FontFamily(
        fonteLexend(PESO_REGULAR),
        fonteLexend(PESO_MEDIO),
        fonteLexend(PESO_SEMINEGRITO),
        fonteLexend(PESO_NEGRITO),
        fonteLexend(PESO_EXTRANEGRITO),
    )

    private const val PESO_REGULAR = 400
    private const val PESO_MEDIO = 500
    private const val PESO_SEMINEGRITO = 600
    private const val PESO_NEGRITO = 700
    private const val PESO_EXTRANEGRITO = 800

    @OptIn(ExperimentalTextApi::class)
    private fun fonteLexend(peso: Int) = Font(
        resId = R.font.lexend_variable,
        weight = FontWeight(peso),
        variationSettings = FontVariation.Settings(FontVariation.weight(peso)),
    )
}

private fun estilo(familia: FontFamily, tamanho: Int, linha: Int, peso: Int, tracking: Float) = TextStyle(
    fontFamily = familia,
    fontSize = tamanho.sp,
    lineHeight = linha.sp,
    fontWeight = FontWeight(peso),
    letterSpacing = tracking.sp,
)

/** Os 15 estilos do §4.1, família, tamanho, altura de linha, peso e tracking idênticos à tabela. */
val AmigoTypography: Typography = Typography(
    displayLarge = estilo(AmigoFontes.Righteous, 56, 64, 400, -0.5f),
    displayMedium = estilo(AmigoFontes.Righteous, 44, 52, 400, 0f),
    displaySmall = estilo(AmigoFontes.Righteous, 36, 44, 400, 0f),
    headlineLarge = estilo(AmigoFontes.Lexend, 32, 40, 700, 0f),
    headlineMedium = estilo(AmigoFontes.Lexend, 28, 36, 700, 0f),
    headlineSmall = estilo(AmigoFontes.Lexend, 24, 32, 700, 0f),
    titleLarge = estilo(AmigoFontes.Lexend, 22, 28, 600, 0f),
    titleMedium = estilo(AmigoFontes.Lexend, 18, 24, 600, 0.1f),
    titleSmall = estilo(AmigoFontes.Lexend, 16, 22, 600, 0.1f),
    bodyLarge = estilo(AmigoFontes.Lexend, 18, 28, 400, 0f),
    bodyMedium = estilo(AmigoFontes.Lexend, 16, 24, 400, 0f),
    bodySmall = estilo(AmigoFontes.Lexend, 14, 20, 400, 0.1f),
    labelLarge = estilo(AmigoFontes.Lexend, 16, 20, 600, 0.1f),
    labelMedium = estilo(AmigoFontes.Lexend, 14, 18, 600, 0.2f),
    labelSmall = estilo(AmigoFontes.Lexend, 12, 16, 600, 0.4f),
)

/** Extensões de tipografia fora do `Typography` do Material (DS §4.1: `revealName`). */
@Immutable
class AmigoType {
    /** O nome revelado na raspadinha: o auto-ajuste 40 → 28 sp e as 3 linhas ficam com o componente. */
    val revealName: TextStyle = estilo(AmigoFontes.Lexend, 40, 48, 800, -0.25f)

    /** Menor tamanho que o `revealName` aceita ao se auto-ajustar (DS §4.1). */
    val revealNameMinimo: TextUnit = 28.sp
}
