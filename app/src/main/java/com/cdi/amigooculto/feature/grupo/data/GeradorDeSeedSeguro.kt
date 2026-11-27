package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.feature.grupo.domain.GeradorDeSeed
import java.security.SecureRandom

/**
 * A seed do sorteio vem de `java.security.SecureRandom` (RN9, T13): ninguém escolhe nem prevê. Nunca o `Random` do
 * Kotlin: o `ArquiteturaTest` reprova o `Random` do Kotlin e a hora do sistema como fonte neste pacote.
 */
internal class GeradorDeSeedSeguro(private val aleatorio: SecureRandom = SecureRandom()) : GeradorDeSeed {
    override fun nova(): Long = aleatorio.nextLong()
}
