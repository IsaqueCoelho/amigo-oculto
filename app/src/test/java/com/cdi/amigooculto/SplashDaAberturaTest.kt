package com.cdi.amigooculto

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** A regra da splash (S9): segura só a abertura a frio, até a etapa ser decidida. */
class SplashDaAberturaTest {
    @Test
    fun na_abertura_a_frio_segura_ate_a_etapa_ser_decidida() {
        val splash = SplashDaAbertura(aberturaAFrio = true)

        assertTrue(splash.segurando)
        splash.resolver()
        assertFalse(splash.segurando)
    }

    @Test
    fun numa_recriacao_nao_segura_nada() {
        assertFalse(SplashDaAbertura(aberturaAFrio = false).segurando)
    }

    @Test
    fun resolver_duas_vezes_continua_solta() {
        val splash = SplashDaAbertura(aberturaAFrio = true)

        splash.resolver()
        splash.resolver()

        assertFalse(splash.segurando)
    }
}
