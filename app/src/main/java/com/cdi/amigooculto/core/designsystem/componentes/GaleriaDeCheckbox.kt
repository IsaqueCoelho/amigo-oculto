package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Item com caixa de seleção: desmarcado, marcado (que anuncia a posição), desabilitado com o motivo no apoio e
 * desabilitado sem apoio (quando já há duas marcadas). O primeiro item alterna de verdade, para o teste tocar.
 */
@Composable
internal fun GaleriaDeCheckbox() {
    var ana by remember { mutableStateOf(false) }
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2)) {
        CheckboxItem(titulo = "Ana", marcado = ana, aoAlternar = { ana = it })
        CheckboxItem(
            titulo = "Beto",
            marcado = true,
            aoAlternar = {},
            descricaoDeEstado = "marcada, 1 de 2",
        )
        CheckboxItem(
            titulo = "Carla Souza",
            marcado = false,
            aoAlternar = {},
            apoio = "Já não se tiram",
            habilitado = false,
        )
        CheckboxItem(titulo = "Davi", marcado = false, aoAlternar = {}, habilitado = false)
    }
}

@PreviewsDoSistema
@Composable
internal fun PreviewDeCheckbox() = PalcoDaGaleria { GaleriaDeCheckbox() }
