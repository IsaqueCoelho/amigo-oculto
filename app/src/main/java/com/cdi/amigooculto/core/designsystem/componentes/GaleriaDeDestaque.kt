package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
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
