package com.cdi.amigooculto.core.designsystem.componentes

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Os quatro previews obrigatórios de cada componente (DS §5.4): claro, escuro, `fontScale = 2f` e largura 320 dp. */
@Preview(name = "claro", showBackground = true, widthDp = 360)
@Preview(
    name = "escuro",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "fonte 2x 320dp", showBackground = true, widthDp = 320, fontScale = 2f)
internal annotation class PreviewsDoSistema

/**
 * Palco das galerias: tema Orla Neon e fundo `surface`, como uma tela. É o que as capturas Roborazzi e os previews
 * compartilham, para o design-reviewer ver exatamente o que o IDE mostra. Só nomes fictícios (Ana, Beto, Carla Souza).
 */
@Composable
internal fun PalcoDaGaleria(escuro: Boolean = isSystemInDarkTheme(), conteudo: @Composable ColumnScope.() -> Unit) {
    AmigoOcultoTheme(escuro = escuro) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(AmigoTheme.spacing.s4),
                verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4),
                content = conteudo,
            )
        }
    }
}
