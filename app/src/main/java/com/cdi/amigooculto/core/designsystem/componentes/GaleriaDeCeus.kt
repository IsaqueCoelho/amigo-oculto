package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Altura de cada amostra de céu na galeria: a de um palco de celular pequeno, sem o calçadão. */
internal val AlturaDaAmostraDeCeu: Dp = 360.dp

/** Marca do nó de cada céu da galeria, para os testes acharem a amostra (`ceu-<variante>`). */
internal fun SkyVariant.marcaDaGaleria(): String = "ceu-${name.lowercase()}"

/**
 * Cada variante do céu com um texto fictício na zona de texto: o palco, o palco compacto, o palco com palmeiras, a
 * orla e o fundo sem céu. O sol já nasce no lugar (`animateSun = false`) para a captura sair estável.
 */
@Composable
internal fun GaleriaDeCeus() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4)) {
        AmostraDeCeu(SkyVariant.Palco)
        AmostraDeCeu(SkyVariant.Palco, palmeiras = true, marca = "ceu-palco-palmeiras")
        AmostraDeCeu(SkyVariant.PalcoCompacto)
        AmostraDeCeu(SkyVariant.Orla)
        AmostraDeCeu(SkyVariant.Nenhum)
    }
}

@Composable
private fun AmostraDeCeu(variant: SkyVariant, palmeiras: Boolean = false, marca: String = variant.marcaDaGaleria()) {
    Box(modifier = Modifier.fillMaxWidth().height(AlturaDaAmostraDeCeu).testTag(marca)) {
        SkyBackdrop(
            variant = variant,
            modifier = Modifier.fillMaxWidth().height(AlturaDaAmostraDeCeu),
            palmeiras = palmeiras,
            animateSun = false,
            content = {
                Column(
                    modifier = Modifier.padding(horizontal = AmigoTheme.spacing.s4),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    NeonSign(text = "Sua vez", size = NeonSize.Small, animateEntry = false)
                    Text(
                        text = "Só Carla deve olhar a próxima tela.",
                        modifier = Modifier.testTag("$marca-texto"),
                        style = MaterialTheme.typography.bodyLarge,
                    )
                }
            },
        )
    }
}

@PreviewsDoSistema
@Composable
internal fun PreviewDeCeus() = PalcoDaGaleria { GaleriaDeCeus() }
