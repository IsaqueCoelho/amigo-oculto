package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao

/**
 * Um participante tirado da lista, para o "Desfazer" da tela 3: quem era, a [posicao] em que estava, as [restricoes]
 * que saíram com ele (as duplas dele) e [duplasCom], quem formava dupla com ele (A→Z), para o aviso "Ana saiu do grupo
 * e da dupla com Beto.". Só ids e nomes: nada do sorteio.
 */
data class ParticipanteRemovido(
    val participante: Participante,
    val posicao: Int,
    val restricoes: List<Restricao> = emptyList(),
    val duplasCom: List<Participante> = emptyList(),
)
