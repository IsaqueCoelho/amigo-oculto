package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante

/** Um participante tirado da lista e a posição em que estava, para o "Desfazer" da tela 3. */
data class ParticipanteRemovido(val participante: Participante, val posicao: Int)
