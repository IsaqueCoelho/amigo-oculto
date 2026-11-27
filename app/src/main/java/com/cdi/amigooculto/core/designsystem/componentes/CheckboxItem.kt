package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.material3.Checkbox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.semantics.toggleableState
import androidx.compose.ui.state.ToggleableState
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Item de lista com caixa de seleção (adição da spec de telas, molécula): o [AmigoListItem] com o [Checkbox] do
 * Material no final, e a linha inteira é o alvo (ripple, anel de foco e 64 dp de altura do item). [marcado] é de quem
 * usa: [aoAlternar] recebe o valor novo. Desabilitado ([habilitado] falso) o item todo vai a 38 %
 * (`disabled-content`), não responde ao toque e anuncia "desativado": use o [apoio] para dizer o porquê ("Já não se
 * tiram").
 *
 * [descricaoDeEstado] substitui o "marcada" que o leitor de tela diria sozinho; é como a tela anuncia "Ana, marcada,
 * 1 de 2". Sem ele vale o padrão do sistema. O papel é `Checkbox` e o estado é o de [marcado].
 */
@Suppress("LongParameterList") // TASK-016: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun CheckboxItem(
    titulo: String,
    marcado: Boolean,
    aoAlternar: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    apoio: String? = null,
    habilitado: Boolean = true,
    descricaoDeEstado: String? = null,
) {
    val alfa = if (habilitado) 1f else AmigoTheme.state.disabledContent
    AmigoListItem(
        titulo = titulo,
        modifier = modifier
            .graphicsLayer { alpha = alfa }
            .semantics {
                role = Role.Checkbox
                toggleableState = ToggleableState(marcado)
                if (descricaoDeEstado != null) stateDescription = descricaoDeEstado
                if (!habilitado) disabled()
            },
        apoio = apoio,
        // Só o desenho: o toque é da linha toda, e o 38 % do item inteiro já esmaece a caixa (sem escurecer duas
        // vezes).
        final = { Checkbox(checked = marcado, onCheckedChange = null) },
        aoClicar = { aoAlternar(!marcado) },
        habilitado = habilitado,
    )
}
