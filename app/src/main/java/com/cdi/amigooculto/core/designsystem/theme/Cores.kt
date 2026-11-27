package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

/**
 * Papéis de cor extras (marca e feedback) que o `ColorScheme` do Material não tem (DS §3.7, coluna
 * `AmigoTheme.colors`). Um valor por tema, mesmo hex do `tokens.json`; o `TokensSincronizadosTest` confere cada um.
 */
@Immutable
data class AmigoColors(
    val disabledContent: Color,
    val disabledContainer: Color,
    val success: Color,
    val onSuccess: Color,
    val successContainer: Color,
    val onSuccessContainer: Color,
    val warning: Color,
    val onWarning: Color,
    val warningContainer: Color,
    val onWarningContainer: Color,
    val focusRing: Color,
    val letreiroPrimary: Color,
    val letreiroTertiary: Color,
    val glowPrimary: Color,
    val glowTertiary: Color,
    val skyZenith: Color,
    val skyHigh: Color,
    val skyLow: Color,
    val skyHorizon: Color,
    val sunTop: Color,
    val sunBottom: Color,
    val sea: Color,
    val onSky: Color,
    val onSkyVariant: Color,
    val scratchFoil: Color,
    val scratchSheenA: Color,
    val scratchSheenB: Color,
    val onScratchFoil: Color,
)

/** `ColorScheme` claro com todos os papéis do `tokens.json` (nada no padrão do Material). */
val AmigoLightColors: ColorScheme = lightColorScheme(
    primary = Paleta.magenta40,
    onPrimary = Paleta.magenta100,
    primaryContainer = Paleta.magenta90,
    onPrimaryContainer = Paleta.magenta10,
    inversePrimary = Paleta.magenta80,
    secondary = Paleta.coral40,
    onSecondary = Paleta.coral100,
    secondaryContainer = Paleta.coral90,
    onSecondaryContainer = Paleta.coral10,
    tertiary = Paleta.turquesa40,
    onTertiary = Paleta.turquesa100,
    tertiaryContainer = Paleta.turquesa90,
    onTertiaryContainer = Paleta.turquesa10,
    primaryFixed = Paleta.magenta90,
    primaryFixedDim = Paleta.magenta80,
    onPrimaryFixed = Paleta.magenta10,
    onPrimaryFixedVariant = Paleta.magenta30,
    secondaryFixed = Paleta.coral90,
    secondaryFixedDim = Paleta.coral80,
    onSecondaryFixed = Paleta.coral10,
    onSecondaryFixedVariant = Paleta.coral30,
    tertiaryFixed = Paleta.turquesa90,
    tertiaryFixedDim = Paleta.turquesa80,
    onTertiaryFixed = Paleta.turquesa10,
    onTertiaryFixedVariant = Paleta.turquesa30,
    surface = Paleta.areia98,
    background = Paleta.areia98,
    surfaceDim = Paleta.areia87,
    surfaceBright = Paleta.areia98,
    surfaceContainerLowest = Paleta.areia100,
    surfaceContainerLow = Paleta.areia96,
    surfaceContainer = Paleta.areia94,
    surfaceContainerHigh = Paleta.areia92,
    surfaceContainerHighest = Paleta.areia90,
    surfaceVariant = Paleta.noite90,
    inverseSurface = Paleta.noite20,
    surfaceTint = Paleta.magenta40,
    onSurface = Paleta.noite10,
    onBackground = Paleta.noite10,
    onSurfaceVariant = Paleta.noite30,
    inverseOnSurface = Paleta.areia95,
    outline = Paleta.noite50,
    outlineVariant = Paleta.noite80,
    error = Paleta.erro40,
    onError = Paleta.erro100,
    errorContainer = Paleta.erro90,
    onErrorContainer = Paleta.erro10,
    scrim = Paleta.noite4.copy(alpha = 0.56f),
)

/** `ColorScheme` escuro com todos os papéis do `tokens.json` (nada no padrão do Material). */
val AmigoDarkColors: ColorScheme = darkColorScheme(
    primary = Paleta.magenta80,
    onPrimary = Paleta.magenta20,
    primaryContainer = Paleta.magenta30,
    onPrimaryContainer = Paleta.magenta90,
    inversePrimary = Paleta.magenta40,
    secondary = Paleta.coral80,
    onSecondary = Paleta.coral20,
    secondaryContainer = Paleta.coral30,
    onSecondaryContainer = Paleta.coral90,
    tertiary = Paleta.turquesa80,
    onTertiary = Paleta.turquesa20,
    tertiaryContainer = Paleta.turquesa30,
    onTertiaryContainer = Paleta.turquesa90,
    primaryFixed = Paleta.magenta90,
    primaryFixedDim = Paleta.magenta80,
    onPrimaryFixed = Paleta.magenta10,
    onPrimaryFixedVariant = Paleta.magenta30,
    secondaryFixed = Paleta.coral90,
    secondaryFixedDim = Paleta.coral80,
    onSecondaryFixed = Paleta.coral10,
    onSecondaryFixedVariant = Paleta.coral30,
    tertiaryFixed = Paleta.turquesa90,
    tertiaryFixedDim = Paleta.turquesa80,
    onTertiaryFixed = Paleta.turquesa10,
    onTertiaryFixedVariant = Paleta.turquesa30,
    surface = Paleta.noite6,
    background = Paleta.noite6,
    surfaceDim = Paleta.noite6,
    surfaceBright = Paleta.noite24,
    surfaceContainerLowest = Paleta.noite4,
    surfaceContainerLow = Paleta.noite10,
    surfaceContainer = Paleta.noite12,
    surfaceContainerHigh = Paleta.noite17,
    surfaceContainerHighest = Paleta.noite22,
    surfaceVariant = Paleta.noite30,
    inverseSurface = Paleta.areia90,
    surfaceTint = Paleta.magenta80,
    onSurface = Paleta.areia90,
    onBackground = Paleta.areia90,
    onSurfaceVariant = Paleta.noite80,
    inverseOnSurface = Paleta.noite20,
    outline = Paleta.noite60,
    outlineVariant = Paleta.noite30,
    error = Paleta.erro80,
    onError = Paleta.erro20,
    errorContainer = Paleta.erro30,
    onErrorContainer = Paleta.erro90,
    scrim = Paleta.noite4.copy(alpha = 0.56f),
)

/** Papéis extras do tema claro. */
val AmigoLightExtras = AmigoColors(
    disabledContent = Paleta.noite10.copy(alpha = 0.38f),
    disabledContainer = Paleta.noite10.copy(alpha = 0.12f),
    success = Paleta.sucesso40,
    onSuccess = Paleta.sucesso100,
    successContainer = Paleta.sucesso90,
    onSuccessContainer = Paleta.sucesso10,
    warning = Paleta.aviso40,
    onWarning = Paleta.aviso100,
    warningContainer = Paleta.aviso90,
    onWarningContainer = Paleta.aviso10,
    focusRing = Paleta.turquesa40,
    letreiroPrimary = Paleta.magenta40,
    letreiroTertiary = Paleta.turquesa40,
    glowPrimary = Paleta.turquesa80,
    glowTertiary = Paleta.magenta80,
    skyZenith = Paleta.noite90,
    skyHigh = Paleta.magenta90,
    skyLow = Paleta.coral90,
    skyHorizon = Paleta.coral80,
    sunTop = Paleta.coral70,
    sunBottom = Paleta.magenta60,
    sea = Paleta.turquesa70,
    onSky = Paleta.noite10,
    onSkyVariant = Paleta.noite30,
    scratchFoil = Paleta.noite80,
    scratchSheenA = Paleta.magenta90.copy(alpha = 0.55f),
    scratchSheenB = Paleta.turquesa90.copy(alpha = 0.55f),
    onScratchFoil = Paleta.noite10,
)

/** Papéis extras do tema escuro. */
val AmigoDarkExtras = AmigoColors(
    disabledContent = Paleta.areia90.copy(alpha = 0.38f),
    disabledContainer = Paleta.areia90.copy(alpha = 0.12f),
    success = Paleta.sucesso80,
    onSuccess = Paleta.sucesso20,
    successContainer = Paleta.sucesso30,
    onSuccessContainer = Paleta.sucesso90,
    warning = Paleta.aviso80,
    onWarning = Paleta.aviso20,
    warningContainer = Paleta.aviso30,
    onWarningContainer = Paleta.aviso90,
    focusRing = Paleta.turquesa80,
    letreiroPrimary = Paleta.magenta90,
    letreiroTertiary = Paleta.turquesa90,
    glowPrimary = Paleta.magenta60,
    glowTertiary = Paleta.turquesa70,
    skyZenith = Paleta.noite4,
    skyHigh = Paleta.noite17,
    skyLow = Paleta.magenta20,
    skyHorizon = Paleta.coral40,
    sunTop = Paleta.coral80,
    sunBottom = Paleta.magenta60,
    sea = Paleta.turquesa60,
    onSky = Paleta.areia95,
    onSkyVariant = Paleta.noite80,
    scratchFoil = Paleta.noite80,
    scratchSheenA = Paleta.magenta90.copy(alpha = 0.55f),
    scratchSheenB = Paleta.turquesa90.copy(alpha = 0.55f),
    onScratchFoil = Paleta.noite10,
)

/**
 * Tokens `component.*` (DS §3.6, camada 3): cada propriedade tem o nome do caminho no JSON em camelCase
 * (`button.primary.container` → `buttonPrimaryContainer`) e aponta para o papel que o JSON nomeia. Os componentes
 * do design system leem daqui, nunca de um hex.
 */
@Immutable
class AmigoComponentColors(private val esquema: ColorScheme, private val extras: AmigoColors) {
    val buttonPrimaryContainer: Color get() = esquema.primary
    val buttonPrimaryLabel: Color get() = esquema.onPrimary
    val buttonPrimaryGlow: Color get() = extras.glowPrimary
    val buttonSecondaryContainer: Color get() = esquema.secondaryContainer
    val buttonSecondaryLabel: Color get() = esquema.onSecondaryContainer
    val buttonTextLabel: Color get() = esquema.primary
    val buttonDangerContainer: Color get() = esquema.error
    val buttonDangerLabel: Color get() = esquema.onError
    val buttonDisabledContainer: Color get() = extras.disabledContainer
    val buttonDisabledLabel: Color get() = extras.disabledContent
    val textfieldOutline: Color get() = esquema.outline
    val textfieldOutlineFocused: Color get() = esquema.primary
    val textfieldOutlineError: Color get() = esquema.error
    val textfieldLabel: Color get() = esquema.onSurfaceVariant
    val textfieldInput: Color get() = esquema.onSurface
    val textfieldSupporting: Color get() = esquema.onSurfaceVariant
    val textfieldError: Color get() = esquema.error
    val chipPendenteOutline: Color get() = esquema.outline
    val chipPendenteLabel: Color get() = esquema.onSurfaceVariant
    val chipRevelouContainer: Color get() = extras.successContainer
    val chipRevelouLabel: Color get() = extras.onSuccessContainer
    val chipContagemContainer: Color get() = esquema.secondaryContainer
    val chipContagemLabel: Color get() = esquema.onSecondaryContainer
    val listitemParticipanteContainer: Color get() = esquema.surfaceContainerLow
    val listitemParticipanteName: Color get() = esquema.onSurface
    val listitemParticipanteSupporting: Color get() = esquema.onSurfaceVariant
    val listitemParticipanteIcon: Color get() = esquema.onSurfaceVariant
    val cardGrupoContainer: Color get() = esquema.surfaceContainer
    val cardGrupoTitle: Color get() = esquema.onSurface
    val cardGrupoMeta: Color get() = esquema.onSurfaceVariant
    val cardGrupoBorder: Color get() = esquema.outlineVariant
    val appbarContainer: Color get() = esquema.surface
    val appbarContainerScrolled: Color get() = esquema.surfaceContainer
    val appbarTitle: Color get() = esquema.onSurface
    val appbarIcon: Color get() = esquema.onSurface
    val dialogContainer: Color get() = esquema.surfaceContainerHigh
    val dialogTitle: Color get() = esquema.onSurface
    val dialogBody: Color get() = esquema.onSurfaceVariant
    val dialogScrim: Color get() = esquema.scrim
    val sheetContainer: Color get() = esquema.surfaceContainerLow
    val sheetHandle: Color get() = esquema.onSurfaceVariant
    val snackbarContainer: Color get() = esquema.inverseSurface
    val snackbarLabel: Color get() = esquema.inverseOnSurface
    val snackbarAction: Color get() = esquema.inversePrimary
    val progressIndicator: Color get() = esquema.primary
    val progressTrack: Color get() = esquema.surfaceContainerHighest
    val progressLabel: Color get() = esquema.onSurface
    val emptyArt: Color get() = extras.letreiroPrimary
    val emptyTitle: Color get() = esquema.onSurface
    val emptyBody: Color get() = esquema.onSurfaceVariant
    val raspadinhaFoil: Color get() = extras.scratchFoil
    val raspadinhaSheenA: Color get() = extras.scratchSheenA
    val raspadinhaSheenB: Color get() = extras.scratchSheenB
    val raspadinhaLabel: Color get() = extras.onScratchFoil
    val raspadinhaCard: Color get() = esquema.surfaceContainerHighest
    val raspadinhaName: Color get() = esquema.onSurface
    val raspadinhaCaption: Color get() = esquema.onSurfaceVariant
    val raspadinhaBorder: Color get() = esquema.outlineVariant
    val raspadinhaGlow: Color get() = extras.glowPrimary
    val letreiroPrimaryText: Color get() = extras.letreiroPrimary
    val letreiroPrimaryGlow: Color get() = extras.glowPrimary
    val letreiroTertiaryText: Color get() = extras.letreiroTertiary
    val letreiroTertiaryGlow: Color get() = extras.glowTertiary
    val ceuZenith: Color get() = extras.skyZenith
    val ceuHigh: Color get() = extras.skyHigh
    val ceuLow: Color get() = extras.skyLow
    val ceuHorizon: Color get() = extras.skyHorizon
    val ceuSunTop: Color get() = extras.sunTop
    val ceuSunBottom: Color get() = extras.sunBottom
    val ceuSea: Color get() = extras.sea
    val ceuText: Color get() = extras.onSky
    val focusRing: Color get() = extras.focusRing
}
