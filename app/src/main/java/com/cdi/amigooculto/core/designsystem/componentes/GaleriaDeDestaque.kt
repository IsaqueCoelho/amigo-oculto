package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Letreiros: o wordmark, o médio em cada tom e o pequeno com kicker. Sem entrada animada, para a captura sair já
 * acesa. Só texto fixo do app.
 */
@Composable
internal fun GaleriaDeLetreiros() {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s6),
    ) {
        NeonSign(text = "Amigo Oculto", size = NeonSize.Large, animateEntry = false)
        NeonSign(text = "Sua vez", size = NeonSize.Medium, animateEntry = false)
        NeonSign(text = "Raspe e descubra", size = NeonSize.Small, tone = NeonTone.Tertiary, animateEntry = false)
        NeonSign(
            text = "Quem revela agora?",
            size = NeonSize.Small,
            kicker = "Família 2026",
            animateEntry = false,
        )
    }
}

@PreviewsDoSistema
@Composable
internal fun PreviewDeLetreiros() = PalcoDaGaleria { GaleriaDeLetreiros() }

/** Conteúdo fictício da raspadinha na galeria e nos testes: nunca um nome real. */
internal const val NOME_FICTICIO_DA_GALERIA = "Beto Souza"

/**
 * A raspadinha: em repouso (`gravando = false`), esperando o chamador gravar (`gravando = true`, sem conteúdo) ou
 * revelada (`revelada = true`, com o conteúdo fictício e a película já fora).
 */
@Composable
internal fun GaleriaDeRaspadinha(gravando: Boolean = false, revelada: Boolean = false) {
    val estado = rememberScratchCardState()
    LaunchedEffect(revelada) { if (revelada) estado.revealWithoutScratching() }
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3),
    ) {
        ScratchCard(
            content = if (revelada) {
                { ConteudoFicticioDaGaleria() }
            } else {
                null
            },
            onFirstTouch = {},
            state = estado,
            armed = gravando,
        )
        ScratchCardRevealButton(estado)
    }
}

/** O conteúdo da tela 9 depois de revelar ("Você tirou" + o nome em `revealName`), com o nome fictício da galeria. */
@Composable
internal fun ConteudoFicticioDaGaleria() {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = "Você tirou",
            color = AmigoTheme.componentColors.raspadinhaCaption,
            style = MaterialTheme.typography.titleMedium,
        )
        NomeRevelado(text = NOME_FICTICIO_DA_GALERIA)
    }
}

@PreviewsDoSistema
@Composable
internal fun PreviewDeRaspadinha() = PalcoDaGaleria { GaleriaDeRaspadinha() }

@PreviewsDoSistema
@Composable
internal fun PreviewDeRaspadinhaRevelada() = PalcoDaGaleria { GaleriaDeRaspadinha(revelada = true) }
