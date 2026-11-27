package com.cdi.amigooculto.feature.revelacao.domain

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * O recado "Carla já revelou." que a vez deixa para a Passagem quando alguém chega a uma rota velha (spec, tela 9):
 * um evento de uma vez, só em memória e só com o **id** do participante (decisão do tech-lead da W1). Nunca viaja
 * em rota nem em estado salvo: se o processo morre antes da Passagem mostrá-lo, ele se perde, e a Passagem continua
 * mostrando o certo. O módulo da feature guarda uma instância só.
 */
class AvisosDaPassagem {
    private val pendente = MutableStateFlow<String?>(null)

    /** O id de quem já tinha revelado e foi chamado de novo, ou nulo se não há recado. */
    val jaRevelou: StateFlow<String?> = pendente.asStateFlow()

    /** A vez de [participanteId] encontrou "já revelou": deixa o recado para a Passagem. */
    fun avisarQueJaRevelou(participanteId: String) {
        pendente.value = participanteId
    }

    /** A Passagem já mostrou o recado de [participanteId]: ele não aparece de novo. */
    fun recadoMostrado(participanteId: String) {
        pendente.compareAndSet(participanteId, null)
    }
}
