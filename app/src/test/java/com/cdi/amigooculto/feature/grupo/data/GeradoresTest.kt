package com.cdi.amigooculto.feature.grupo.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.security.SecureRandom
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset
import java.util.UUID

/** RN9, T13: a seed vem de `SecureRandom`; o id é UUID; o relógio de parede é o `Clock` injetado. */
class GeradoresTest {
    @Test
    fun duas_seeds_seguidas_diferem() {
        val gerador = GeradorDeSeedSeguro()

        val seeds = List(50) { gerador.nova() }

        assertEquals("50 seeds de 64 bits não podem repetir", 50, seeds.toSet().size)
        assertNotEquals(gerador.nova(), gerador.nova())
    }

    @Test
    fun a_seed_sai_do_SecureRandom_injetado() {
        val aleatorio = object : SecureRandom() {
            override fun nextLong(): Long = 42L
        }

        assertEquals(42L, GeradorDeSeedSeguro(aleatorio).nova())
    }

    @Test
    fun a_seed_de_producao_usa_um_SecureRandom() {
        val campo = GeradorDeSeedSeguro::class.java.getDeclaredField("aleatorio")

        assertEquals(SecureRandom::class.java, campo.type)
    }

    @Test
    fun ids_sao_uuids_diferentes() {
        val gerador = GeradorDeIdUuid()

        val ids = List(100) { gerador.novo() }

        assertEquals(100, ids.toSet().size)
        ids.forEach { assertEquals(it, UUID.fromString(it).toString()) }
    }

    @Test
    fun o_relogio_de_parede_devolve_os_milissegundos_do_clock() {
        val instante = Instant.parse("2026-11-27T12:00:00.123Z")
        val relogio = RelogioDeParede(Clock.fixed(instante, ZoneOffset.UTC))

        assertEquals(instante.toEpochMilli(), relogio.agora())
    }

    @Test
    fun o_relogio_de_parede_de_producao_anda_com_o_relogio_do_sistema() {
        val antes = System.currentTimeMillis()
        val agora = RelogioDeParede().agora()
        val depois = System.currentTimeMillis()

        assertTrue("$antes <= $agora <= $depois", agora in antes..depois)
    }
}
