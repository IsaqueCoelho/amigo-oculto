package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.feature.grupo.domain.Relogio
import java.time.Clock

/** O relógio de parede, só para `criadoEm`, `atualizadoEm` e `realizadoEm`. Não é o relógio monotônico do PIN (W2). */
internal class RelogioDeParede(private val relogio: Clock = Clock.systemUTC()) : Relogio {
    override fun agora(): Long = relogio.millis()
}
