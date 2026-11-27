package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MenuDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Medidas e forma do menu de opções (DESIGN.md → adições ao design system). */
object OverflowMenuDefaults {
    /** Largura mínima do menu. */
    val LarguraMinima: Dp = 220.dp

    /** Nível 3 do §4.5: sombra no claro; no escuro, o tom `surface-container-high` e nenhuma sombra. */
    const val NIVEL_DE_ELEVACAO: Int = 3
}

/**
 * Um item do [OverflowMenu]: o [rotulo], o [icone] de 24 dp à esquerda e o que fazer ao tocar. [destrutivo] pinta
 * ícone e texto de `error` (o "Apagar grupo").
 */
@Immutable
class ItemDoMenu(
    val rotulo: String,
    @DrawableRes val icone: Int,
    val aoClicar: () -> Unit,
    val destrutivo: Boolean = false,
)

/**
 * Menu ⋮ da app bar (molécula do design system): um `IconButton` de 48 dp (`more_vert`) que abre um `DropdownMenu` do
 * Material, container `surface-container-high`, com os [itens] na ordem dada. Cada item tem 48 dp de altura, ícone de
 * 24 dp e `bodyLarge`; o destrutivo vai em `error`. Escolher um item fecha o menu antes de chamar a ação; Voltar e o
 * toque fora só fecham. Sem item, não desenha nada: quem monta o menu decide quais itens existem em cada estado.
 */
@Composable
fun OverflowMenu(
    itens: List<ItemDoMenu>,
    modifier: Modifier = Modifier,
    descricao: String = stringResource(R.string.ds_mais_opcoes),
) {
    if (itens.isEmpty()) return
    var aberto by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        AmigoIconButton(
            icone = AmigoIcons.MoreVert,
            contentDescription = descricao,
            onClick = { aberto = true },
            tint = AmigoTheme.componentColors.appbarIcon,
        )
        DropdownMenu(
            expanded = aberto,
            onDismissRequest = { aberto = false },
            modifier = Modifier.widthIn(min = OverflowMenuDefaults.LarguraMinima),
            shape = MaterialTheme.shapes.extraSmall,
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 0.dp,
            shadowElevation = AmigoTheme.elevation.sombra(OverflowMenuDefaults.NIVEL_DE_ELEVACAO),
        ) {
            itens.forEach { item ->
                ItemDoOverflow(item) {
                    aberto = false
                    item.aoClicar()
                }
            }
        }
    }
}

@Composable
private fun ItemDoOverflow(item: ItemDoMenu, aoEscolher: () -> Unit) {
    val esquema = MaterialTheme.colorScheme
    val corDoTexto = if (item.destrutivo) esquema.error else esquema.onSurface
    val corDoIcone = if (item.destrutivo) esquema.error else esquema.onSurfaceVariant
    DropdownMenuItem(
        text = { Text(text = item.rotulo, style = MaterialTheme.typography.bodyLarge) },
        onClick = aoEscolher,
        leadingIcon = { AmigoIcon(icone = item.icone, contentDescription = null) },
        colors = MenuDefaults.itemColors(textColor = corDoTexto, leadingIconColor = corDoIcone),
    )
}
