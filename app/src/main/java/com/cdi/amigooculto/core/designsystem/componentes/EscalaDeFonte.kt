package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalDensity

/** Escala de fonte (acessibilidade) a partir da qual o conteúdo lateral desce para baixo do texto. */
internal const val ESCALA_PARA_EMPILHAR: Float = 1.3f

/**
 * Com a fonte grande (a partir de 130 %), um chip ou uma ação ao lado do texto o espremeria numa coluna de poucos
 * caracteres: o componente empilha o conteúdo lateral embaixo do texto, para que nada seja cortado (DS §10, check 6).
 */
@Composable
internal fun fonteGrande(): Boolean = LocalDensity.current.fontScale >= ESCALA_PARA_EMPILHAR
