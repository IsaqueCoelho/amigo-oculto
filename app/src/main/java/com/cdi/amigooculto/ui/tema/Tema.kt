package com.cdi.amigooculto.ui.tema

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

/** Paleta base: pôr do sol neon numa cidade de praia dos anos 80. */
object Neon {
    val Magenta = Color(0xFFFF2E93)
    val Coral = Color(0xFFFF7A59)
    val Turquesa = Color(0xFF1DE9D6)
    val Sol = Color(0xFFFFD166)
    val RoxoNoite = Color(0xFF140828)
    val RoxoProfundo = Color(0xFF2D0B5A)
    val Ameixa = Color(0xFF6A1B7A)
}

private val Escuro = darkColorScheme(
    primary = Color(0xFFFF6FB0),
    onPrimary = Color(0xFF4A0026),
    primaryContainer = Color(0xFF7A1052),
    onPrimaryContainer = Color(0xFFFFD9E8),
    secondary = Color(0xFF4FF5E4),
    onSecondary = Color(0xFF00332E),
    secondaryContainer = Color(0xFF00504A),
    onSecondaryContainer = Color(0xFFA6FFF3),
    tertiary = Color(0xFFFFA184),
    onTertiary = Color(0xFF4A1300),
    tertiaryContainer = Color(0xFF7A2A12),
    onTertiaryContainer = Color(0xFFFFDBD0),
    background = Neon.RoxoNoite,
    onBackground = Color(0xFFF6EBFF),
    surface = Neon.RoxoNoite,
    onSurface = Color(0xFFF6EBFF),
    surfaceVariant = Color(0xFF3A2556),
    onSurfaceVariant = Color(0xFFDCC8EE),
    surfaceContainerLowest = Color(0xFF0E041D),
    surfaceContainerLow = Color(0xFF1B0D34),
    surfaceContainer = Color(0xFF22123F),
    surfaceContainerHigh = Color(0xFF2C1A4C),
    surfaceContainerHighest = Color(0xFF372259),
    outline = Color(0xFFA38FBB),
    outlineVariant = Color(0xFF4F3A6B),
    error = Color(0xFFFFB4AB),
    onError = Color(0xFF690005),
    errorContainer = Color(0xFF93000A),
    onErrorContainer = Color(0xFFFFDAD6),
    inverseSurface = Color(0xFFF6EBFF),
    inverseOnSurface = Color(0xFF22123F),
    inversePrimary = Color(0xFFB3005E),
)

private val Claro = lightColorScheme(
    primary = Color(0xFFB0005C),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFFFD9E6),
    onPrimaryContainer = Color(0xFF3E001C),
    secondary = Color(0xFF00685F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFF9EF2E6),
    onSecondaryContainer = Color(0xFF00201C),
    tertiary = Color(0xFF9F3B1B),
    onTertiary = Color.White,
    tertiaryContainer = Color(0xFFFFDBD0),
    onTertiaryContainer = Color(0xFF3A0A00),
    background = Color(0xFFFFF7FB),
    onBackground = Color(0xFF22102F),
    surface = Color(0xFFFFF7FB),
    onSurface = Color(0xFF22102F),
    surfaceVariant = Color(0xFFF1DDF0),
    onSurfaceVariant = Color(0xFF4F3F59),
    surfaceContainerLowest = Color.White,
    surfaceContainerLow = Color(0xFFFCEFF8),
    surfaceContainer = Color(0xFFF7E8F3),
    surfaceContainerHigh = Color(0xFFF1E2EE),
    surfaceContainerHighest = Color(0xFFEBDCE8),
    outline = Color(0xFF7F6D89),
    outlineVariant = Color(0xFFD4C0D8),
    error = Color(0xFFBA1A1A),
    onError = Color.White,
    errorContainer = Color(0xFFFFDAD6),
    onErrorContainer = Color(0xFF410002),
    inverseSurface = Color(0xFF372259),
    inverseOnSurface = Color(0xFFFCEFF8),
    inversePrimary = Color(0xFFFF6FB0),
)

/** Cores de efeito que o Material não tem: gradientes de céu e brilho de letreiro. */
@Immutable
data class Efeitos(
    val ceu: Brush,
    val faixaTopo: Brush,
    val brilho: Color,
    val brilhoSecundario: Color,
    val textoSobreCeu: Color,
    val escuro: Boolean,
)

private val EfeitosEscuro = Efeitos(
    ceu = Brush.verticalGradient(listOf(Neon.RoxoNoite, Neon.RoxoProfundo, Neon.Ameixa, Color(0xFFB0246E))),
    faixaTopo = Brush.horizontalGradient(listOf(Neon.RoxoProfundo, Color(0xFF7A1A78), Color(0xFFA8205E))),
    brilho = Neon.Magenta,
    brilhoSecundario = Neon.Turquesa,
    textoSobreCeu = Color.White,
    escuro = true,
)

private val EfeitosClaro = Efeitos(
    ceu = Brush.verticalGradient(listOf(Color(0xFF3B1170), Color(0xFF7A1F86), Color(0xFFB8266F), Color(0xFFE0565A))),
    faixaTopo = Brush.horizontalGradient(listOf(Color(0xFF3B1170), Color(0xFF7A1F86), Color(0xFF9E1F6A))),
    brilho = Color(0xFFFF5CA8),
    brilhoSecundario = Color(0xFF00A99A),
    textoSobreCeu = Color.White,
    escuro = false,
)

val LocalEfeitos = staticCompositionLocalOf { EfeitosEscuro }

private val Base = Typography()

private val Tipografia = Typography(
    displayLarge = Base.displayLarge.copy(fontWeight = FontWeight.Black),
    displayMedium = Base.displayMedium.copy(fontWeight = FontWeight.Black),
    displaySmall = Base.displaySmall.copy(fontWeight = FontWeight.Black),
    headlineLarge = Base.headlineLarge.copy(fontWeight = FontWeight.ExtraBold),
    headlineMedium = Base.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
    headlineSmall = Base.headlineSmall.copy(fontWeight = FontWeight.Bold),
    titleLarge = Base.titleLarge.copy(fontWeight = FontWeight.Bold),
    titleMedium = Base.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = Base.labelLarge.copy(fontWeight = FontWeight.Bold, letterSpacing = 0.6.sp),
)

/** Estilo de letreiro neon para títulos de destaque. */
@Composable
fun estiloLetreiro(base: TextStyle, cor: Color = LocalEfeitos.current.brilho): TextStyle =
    base.copy(
        fontFamily = FontFamily.Cursive,
        fontWeight = FontWeight.Bold,
        shadow = Shadow(color = cor, blurRadius = if (LocalEfeitos.current.escuro) 24f else 14f),
    )

@Composable
fun AmigoOcultoTheme(escuro: Boolean = isSystemInDarkTheme(), content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalEfeitos provides if (escuro) EfeitosEscuro else EfeitosClaro) {
        MaterialTheme(colorScheme = if (escuro) Escuro else Claro, typography = Tipografia, content = content)
    }
}
