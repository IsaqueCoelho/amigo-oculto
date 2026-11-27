package com.cdi.amigooculto.domain

import java.security.MessageDigest
import java.security.SecureRandom
import java.time.Duration
import java.time.Instant
import java.util.Locale

/** PIN de 4 dígitos que a pessoa cria para poder rever quem tirou. */
object ProtetorPin {
    const val TAMANHO = 4

    fun valido(pin: String): Boolean = pin.length == TAMANHO && pin.all { it in '0'..'9' }

    fun proteger(pin: String, sal: String = novoSal()): PinProtegido {
        require(valido(pin)) { "PIN inválido" }
        return PinProtegido(sal = sal, hash = hash(pin, sal))
    }

    fun confere(pin: String, protegido: PinProtegido): Boolean =
        valido(pin) && MessageDigest.isEqual(
            hash(pin, protegido.sal).toByteArray(),
            protegido.hash.toByteArray(),
        )

    private fun novoSal(): String {
        val bytes = ByteArray(16).also { SecureRandom().nextBytes(it) }
        return bytes.toHex()
    }

    private fun hash(pin: String, sal: String): String =
        MessageDigest.getInstance("SHA-256").digest("$sal:$pin".toByteArray()).toHex()

    private fun ByteArray.toHex(): String = joinToString("") { String.format(Locale.ROOT, "%02x", it) }
}

/**
 * Limita tentativas de PIN: depois de [maximo] erros seguidos, bloqueia por [espera].
 * Imutável; cada chamada devolve o novo estado.
 */
data class ControleTentativas(
    val erros: Int = 0,
    val bloqueadoAte: Instant? = null,
    private val maximo: Int = 5,
    private val espera: Duration = Duration.ofSeconds(30),
) {
    fun bloqueado(agora: Instant): Boolean = bloqueadoAte?.isAfter(agora) == true

    /** Segundos que faltam para liberar, arredondados para cima; 0 se não está bloqueado. */
    fun segundosRestantes(agora: Instant): Long {
        val ate = bloqueadoAte ?: return 0
        if (!ate.isAfter(agora)) return 0
        return (Duration.between(agora, ate).toMillis() + 999) / 1000
    }

    fun comErro(agora: Instant): ControleTentativas {
        val total = erros + 1
        return if (total >= maximo) copy(erros = 0, bloqueadoAte = agora.plus(espera)) else copy(erros = total)
    }

    fun tentativasRestantes(): Int = maximo - erros
}
