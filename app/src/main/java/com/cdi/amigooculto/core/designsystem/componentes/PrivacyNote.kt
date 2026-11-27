package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Tamanho do ícone `lock` da nota de privacidade. */
val PrivacyNoteIcone: Dp = 20.dp

/**
 * Nota de privacidade (DS §5.2): ícone `lock` de 20 dp e o [texto] em `bodySmall` `on-surface-variant` sobre
 * `surface-container-low`, raio `md`, padding 12. Fica no passo que coleta o dado, antes da confirmação; o texto
 * ("Os nomes ficam só neste aparelho.") é de cada tela e prometer só o que o app faz. O texto não é selecionável.
 */
@Composable
fun PrivacyNote(texto: String, modifier: Modifier = Modifier) {
    val c = AmigoTheme.componentColors
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics(mergeDescendants = true) {},
        shape = MaterialTheme.shapes.medium,
        color = c.listitemParticipanteContainer,
    ) {
        Row(
            modifier = Modifier.padding(AmigoTheme.spacing.s3),
            horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            AmigoIcon(
                icone = AmigoIcons.Lock,
                contentDescription = null,
                tint = c.textfieldSupporting,
                tamanho = PrivacyNoteIcone,
            )
            Text(text = texto, color = c.textfieldSupporting, style = MaterialTheme.typography.bodySmall)
        }
    }
}
