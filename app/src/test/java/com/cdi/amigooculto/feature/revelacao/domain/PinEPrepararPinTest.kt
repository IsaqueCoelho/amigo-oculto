package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.IOException

/** RN12, RN14, D14, T22, T27: o `Pin`, a regra dos 114 PINs óbvios no domínio e o `PrepararPin`. */
class PinEPrepararPinTest {
    private val hasher = HasherDePinFalso()
    private val prepararPin = PrepararPin(hasher)

    @Test
    fun pin_so_aceita_exatamente_4_digitos_ascii() {
        assertNotNull(Pin.de("2468"))
        assertNotNull(Pin.de("0000"))
        assertNotNull(Pin.de("0123"))
        val invalidos = listOf("12 4", "١٢٣٤", "١٢34", "12345", "123", "", " ", "abcd", "12a4", "-123", "12.4", "１２３４")
        for (invalido in invalidos) {
            assertNull("\"$invalido\" não é um PIN", Pin.de(invalido))
        }
    }

    @Test
    fun pin_toString_e_template_nao_contem_os_digitos() {
        val pin = pinDe(PIN_SENTINELA)

        assertFalse(pin.toString().contains(PIN_SENTINELA))
        assertFalse("$pin".contains(PIN_SENTINELA))
        assertFalse("[${listOf(pin)}]".contains(PIN_SENTINELA))
        assertFalse(Result.success(pin).toString().contains(PIN_SENTINELA))
        assertFalse(Pair(pin, 1).toString().contains(PIN_SENTINELA))
        assertFalse(pin.toString().contains("2") || pin.toString().contains("4") || pin.toString().contains("6"))
    }

    @Test
    fun pin_tem_igualdade_por_conteudo() {
        assertEquals(pinDe("2468"), pinDe("2468"))
        assertEquals(pinDe("2468").hashCode(), pinDe("2468").hashCode())
        assertFalse(pinDe("2468") == pinDe("2469"))
    }

    @Test
    fun pin_facil_recusa_exatamente_114() {
        val faceis = (0..9999).map { "%04d".format(it) }.filter { pinDe(it).ehFacil() }.toSet()

        val iguais = (0..9).map { "$it$it$it$it" }
        val subindo = (0..6).map { "$it${it + 1}${it + 2}${it + 3}" }
        val descendo = (3..9).map { "$it${it - 1}${it - 2}${it - 3}" }
        val abab = (0..9).flatMap { a -> (0..9).filter { it != a }.map { b -> "$a$b$a$b" } }
        assertEquals(10, iguais.size)
        assertEquals(7, subindo.size)
        assertEquals(7, descendo.size)
        assertEquals(90, abab.size)
        assertEquals(114, faceis.size)
        assertEquals((iguais + subindo + descendo + abab).toSet(), faceis)
        assertTrue(listOf("0000", "9999", "0123", "6789", "9876", "3210", "1212", "0101", "9090").all { it in faceis })
    }

    @Test
    fun pin_facil_aceita_os_que_parecem_mas_nao_sao() {
        for (aceito in listOf("1987", "1122", "1235", "0102", "7890", "0987", "2468", "1221", "1231", "1213", "5057")) {
            assertFalse("$aceito não é óbvio", pinDe(aceito).ehFacil())
        }
    }

    @Test
    fun prepararpin_devolve_so_a_credencial_e_deriva_uma_vez() = runTest {
        val resultado = prepararPin(pinDe(PIN_SENTINELA))

        val pronto = resultado as PinPreparado.Pronto
        assertEquals(hasher.credencialDe(PIN_SENTINELA), pronto.credencial)
        assertEquals(1, hasher.criacoes)
        assertEquals(0, hasher.conferencias)
        assertFalse(resultado.toString().contains(PIN_SENTINELA))
    }

    @Test
    fun prepararpin_recusa_pin_facil_e_nao_chama_o_hasher() = runTest {
        val facil = listOf("0000", "1234", "4321", "1212", "7777", "0123", "9876")

        for (texto in facil) {
            assertEquals(PinPreparado.PinFacil, prepararPin(pinDe(texto)))
        }
        assertEquals("o hasher não é chamado para PIN fácil", 0, hasher.criacoes)
    }

    @Test
    fun prepararpin_so_deriva_nada_e_gravado_aqui() = runTest {
        // O caso de uso só conhece o hasher: não recebe repositório, então não há como gravar a credencial.
        val construtores = PrepararPin::class.java.declaredConstructors.map { it.parameterTypes.toList() }

        assertEquals(listOf(listOf(HasherDePin::class.java)), construtores)
    }

    @Test
    fun excecao_do_hasher_nao_leva_o_pin() = runTest {
        hasher.falhaAoCriar = IOException("falha do provedor")

        val erro = runCatching { prepararPin(pinDe(PIN_SENTINELA)) }.exceptionOrNull()

        assertNotNull(erro)
        assertFalse(erro!!.stackTraceToString().contains(PIN_SENTINELA))
        assertFalse(erro.message.orEmpty().contains(PIN_SENTINELA))
    }

    @Test
    fun a_credencial_do_hasher_falso_nao_contem_os_digitos_em_utf8_nem_utf16() {
        val credencial: CredencialPin = hasher.credencialDe(PIN_SENTINELA)

        assertFalse(credencial.hash.indexOfSubarray(PIN_SENTINELA.toByteArray(Charsets.UTF_8)) >= 0)
        assertFalse(credencial.hash.indexOfSubarray(PIN_SENTINELA.toByteArray(Charsets.UTF_16BE)) >= 0)
        assertFalse(credencial.hash.indexOfSubarray(PIN_SENTINELA.toByteArray(Charsets.UTF_16LE)) >= 0)
    }
}

/** A posição de [trecho] em [this], ou -1. */
private fun ByteArray.indexOfSubarray(trecho: ByteArray): Int =
    (0..size - trecho.size).firstOrNull { inicio -> trecho.indices.all { this[inicio + it] == trecho[it] } } ?: -1
