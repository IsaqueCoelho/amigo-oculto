package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext

internal val LocalAmigoColors = staticCompositionLocalOf { AmigoLightExtras }
internal val LocalAmigoComponentColors = staticCompositionLocalOf {
    AmigoComponentColors(AmigoLightColors, AmigoLightExtras)
}
internal val LocalAmigoType = staticCompositionLocalOf { AmigoType() }
internal val LocalAmigoSpacing = staticCompositionLocalOf { AmigoSpacing() }
internal val LocalAmigoRadius = staticCompositionLocalOf { AmigoRadius() }
internal val LocalAmigoGlow = staticCompositionLocalOf { AmigoGlow() }
internal val LocalAmigoState = staticCompositionLocalOf { AmigoState() }
internal val LocalAmigoMotion = staticCompositionLocalOf { AmigoMotion() }
internal val LocalAmigoLayout = staticCompositionLocalOf { AmigoLayout() }
internal val LocalAmigoElevation = staticCompositionLocalOf { AmigoElevation(escuro = false) }
internal val LocalAmigoEscuro = staticCompositionLocalOf { false }

/** Acesso tipado aos tokens do design system (DS §9): papéis extras, componentes, tipo, espaçamento, brilho… */
object AmigoTheme {
    /** Papéis de marca e feedback fora do `ColorScheme` (`success`, `warning`, `onSky`, `glow*`, `scratch*`…). */
    val colors: AmigoColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoColors.current

    /** Tokens `component.*` do JSON como cores (`buttonPrimaryContainer`…). */
    val componentColors: AmigoComponentColors
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoComponentColors.current

    val type: AmigoType
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoType.current

    val spacing: AmigoSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoSpacing.current

    val radius: AmigoRadius
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoRadius.current

    val glow: AmigoGlow
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoGlow.current

    val state: AmigoState
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoState.current

    val motion: AmigoMotion
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoMotion.current

    val layout: AmigoLayout
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoLayout.current

    val elevation: AmigoElevation
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoElevation.current

    /** O tema em uso é o escuro ("Noite na orla")? */
    val escuro: Boolean
        @Composable
        @ReadOnlyComposable
        get() = LocalAmigoEscuro.current
}

/**
 * Tema do app "Orla Neon" (ADR-10, DS §9): escolhe o claro ("Entardecer") ou o escuro ("Noite na orla") por
 * [escuro] (`isSystemInDarkTheme()`) e **nunca** usa cor dinâmica (Material You): o papel de parede não troca o pôr
 * do sol. Provê todos os locals de [AmigoTheme] e liga o `MaterialTheme` aos tokens do `tokens.json`.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmigoOcultoTheme(escuro: Boolean = isSystemInDarkTheme(), conteudo: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val esquema = if (escuro) AmigoDarkColors else AmigoLightColors
    val extras = if (escuro) AmigoDarkExtras else AmigoLightExtras
    val componentes = remember(esquema, extras) { AmigoComponentColors(esquema, extras) }
    val movimento = remember(contexto) { AmigoMotion(reduceMotion = lerReduzirMovimento(contexto)) }
    val brilho = remember(contexto, escuro) { AmigoGlow(calcularModoDeBrilho(contexto, escuro)) }
    val estado = remember { AmigoState() }
    val ripple = remember(estado) {
        RippleConfiguration(
            rippleAlpha = RippleAlpha(
                draggedAlpha = estado.dragged,
                focusedAlpha = estado.focus,
                hoveredAlpha = estado.hover,
                pressedAlpha = estado.pressed,
            ),
        )
    }
    CompositionLocalProvider(
        LocalAmigoColors provides extras,
        LocalAmigoComponentColors provides componentes,
        LocalAmigoMotion provides movimento,
        LocalAmigoGlow provides brilho,
        LocalAmigoState provides estado,
        LocalAmigoType provides remember { AmigoType() },
        LocalAmigoSpacing provides remember { AmigoSpacing() },
        LocalAmigoRadius provides remember { AmigoRadius() },
        LocalAmigoLayout provides remember { AmigoLayout() },
        LocalAmigoElevation provides remember(escuro) { AmigoElevation(escuro) },
        LocalAmigoEscuro provides escuro,
        LocalRippleConfiguration provides ripple,
    ) {
        MaterialTheme(colorScheme = esquema, typography = AmigoTypography, shapes = AmigoShapes, content = conteudo)
    }
}
