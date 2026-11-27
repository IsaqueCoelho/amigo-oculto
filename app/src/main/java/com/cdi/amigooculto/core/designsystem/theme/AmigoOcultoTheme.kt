package com.cdi.amigooculto.core.designsystem.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

/**
 * Tema do app. Esqueleto com o Material padrão: a TASK-010 troca o corpo (tokens, fontes, formas) sem mudar
 * esta assinatura, então quem chama não muda.
 */
@Composable
fun AmigoOcultoTheme(escuro: Boolean = isSystemInDarkTheme(), conteudo: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (escuro) darkColorScheme() else lightColorScheme(),
        content = conteudo,
    )
}
