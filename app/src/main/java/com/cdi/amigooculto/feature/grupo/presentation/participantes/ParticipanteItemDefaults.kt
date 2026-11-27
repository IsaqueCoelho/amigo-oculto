package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.ui.unit.dp

/** Medidas do item de participante que o tema não nomeia. */
internal object ParticipanteItemDefaults {
    /** O contorno `error` de 2 dp do item existente que pisca quando se tenta repetir o nome (DS §5.3). */
    val EspessuraDoDestaque = 2.dp

    /** Quantas vezes o contorno pisca (2 × `base`). */
    const val PISCADAS = 2

    /** Com "Remover animações" o contorno fica fixo por 1 s. */
    const val DESTAQUE_FIXO_MS = 1_000L

    /** O item novo entra descendo 8 dp (`space.2`). */
    val DescidaDaEntrada = 8.dp
}
