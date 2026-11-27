package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.feature.grupo.domain.EstadoDoBloqueio.Bloqueado
import com.cdi.amigooculto.feature.grupo.domain.EstadoDoBloqueio.Livre
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** RN13, ADR-13, T24, T28: a política pura de bloqueio, em tabela, só com marcas do relógio monotônico. */
class PoliticaDeBloqueioTest {
    private val ultimoErro = MarcaMonotonica(boot = 4, ms = 100_000L)

    private fun estado(erros: Int, agoraMs: Long, boot: Int = 4) = PoliticaDeBloqueio
        .avaliar(TentativasPin(erros, ultimoErro), MarcaMonotonica(boot, agoraMs)).estado

    @Test
    fun politica_0_1_e_2_erros_deixam_tentar_com_3_2_e_1_restantes() {
        assertEquals(Livre(3), estado(0, agoraMs = 100_000L))
        assertEquals(Livre(2), estado(1, agoraMs = 100_000L))
        assertEquals(Livre(1), estado(2, agoraMs = 100_000L))
    }

    @Test
    fun politica_3_erros_bloqueiam_30_s_e_depois_liberam_com_3_restantes() {
        assertEquals(Bloqueado(MarcaMonotonica(4, 130_000L)), estado(3, agoraMs = 100_000L))
        assertEquals(Bloqueado(MarcaMonotonica(4, 130_000L)), estado(3, agoraMs = 129_999L))
        assertEquals(Livre(3), estado(3, agoraMs = 130_000L))
        assertEquals(Livre(3), estado(3, agoraMs = 999_999L))
    }

    @Test
    fun politica_4_e_5_erros_deixam_tentar_com_2_e_1_restantes_so_multiplos_de_3_bloqueiam() {
        assertEquals(Livre(2), estado(4, agoraMs = 100_000L))
        assertEquals(Livre(1), estado(5, agoraMs = 100_000L))
        assertTrue(PoliticaDeBloqueio.bloqueia(3) && PoliticaDeBloqueio.bloqueia(6) && PoliticaDeBloqueio.bloqueia(9))
        assertFalse(listOf(0, 1, 2, 4, 5, 7, 8, 10).any { PoliticaDeBloqueio.bloqueia(it) })
    }

    @Test
    fun politica_a_espera_dobra_a_cada_3_erros() {
        assertEquals(30_000L, PoliticaDeBloqueio.esperaMs(3))
        assertEquals(60_000L, PoliticaDeBloqueio.esperaMs(6))
        assertEquals(120_000L, PoliticaDeBloqueio.esperaMs(9))
        assertEquals(240_000L, PoliticaDeBloqueio.esperaMs(12))
        assertEquals(Bloqueado(MarcaMonotonica(4, 160_000L)), estado(6, agoraMs = 100_000L))
        assertEquals(Bloqueado(MarcaMonotonica(4, 220_000L)), estado(9, agoraMs = 100_000L))
        assertEquals(Bloqueado(MarcaMonotonica(4, 340_000L)), estado(12, agoraMs = 100_000L))
    }

    @Test
    fun politica_agora_igual_ao_ultimo_erro_mais_a_espera_esta_livre_e_um_ms_antes_ainda_bloqueado() {
        for (erros in listOf(3, 6, 9, 12, 30)) {
            val fim = ultimoErro.ms + PoliticaDeBloqueio.esperaMs(erros)

            assertEquals("em $erros erros, 1 ms antes", Bloqueado(MarcaMonotonica(4, fim)), estado(erros, fim - 1))
            assertEquals("em $erros erros, no fim", Livre(PoliticaDeBloqueio.restantes(erros)), estado(erros, fim))
        }
    }

    @Test
    fun politica_teto_sem_overflow() {
        val teto = 30_000L shl 10

        assertEquals(teto, PoliticaDeBloqueio.ESPERA_MAXIMA_MS)
        for (erros in listOf(33, 36, 300, 3_000_000, Int.MAX_VALUE)) {
            assertEquals("erros $erros", teto, PoliticaDeBloqueio.esperaMs(erros))
        }
        assertEquals(30_000L shl 9, PoliticaDeBloqueio.esperaMs(30))
        assertEquals(Bloqueado(MarcaMonotonica(4, 100_000L + teto)), estado(33, agoraMs = 100_000L))
        assertEquals(Bloqueado(MarcaMonotonica(4, 100_000L + teto)), estado(300, agoraMs = 100_000L))
        // Int.MAX_VALUE deixa resto 1 na divisão por 3: não é múltiplo, então a contagem em si não bloqueia.
        assertEquals(Livre(2), estado(Int.MAX_VALUE, agoraMs = 100_000L))
    }

    @Test
    fun politica_marca_gigante_nao_estoura_a_soma() {
        val gigante = TentativasPin(erros = 3, ultimoErro = MarcaMonotonica(4, Long.MAX_VALUE - 5))

        val estado = PoliticaDeBloqueio.avaliar(gigante, MarcaMonotonica(4, Long.MAX_VALUE - 5)).estado

        assertEquals(Bloqueado(MarcaMonotonica(4, Long.MAX_VALUE)), estado)
    }

    @Test
    fun politica_restantes_conta_ate_o_proximo_bloqueio() {
        assertEquals(listOf(3, 2, 1, 3, 2, 1, 3), (0..6).map { PoliticaDeBloqueio.restantes(it) })
    }

    @Test
    fun politica_registrar_erro_soma_um_guarda_o_agora_e_nao_passa_de_int_max() {
        val agora = MarcaMonotonica(4, 777L)

        assertEquals(TentativasPin(1, agora), PoliticaDeBloqueio.registrarErro(TentativasPin(0, null), agora))
        assertEquals(TentativasPin(3, agora), PoliticaDeBloqueio.registrarErro(TentativasPin(2, ultimoErro), agora))
        assertEquals(
            TentativasPin(Int.MAX_VALUE, agora),
            PoliticaDeBloqueio.registrarErro(TentativasPin(Int.MAX_VALUE, null), agora),
        )
    }

    @Test
    fun boot_diferente_recomeca_o_bloqueio_inteiro() {
        val avaliacao = PoliticaDeBloqueio.avaliar(TentativasPin(6, ultimoErro), MarcaMonotonica(boot = 5, ms = 2_000L))

        // A espera inteira de 6 erros (60 s) a partir de agora, e a marca nova vai para ser regravada.
        assertEquals(Bloqueado(MarcaMonotonica(5, 62_000L)), avaliacao.estado)
        assertEquals(TentativasPin(6, MarcaMonotonica(5, 2_000L)), avaliacao.tentativas)
    }

    @Test
    fun boot_diferente_com_contagem_que_nao_bloqueia_nao_bloqueia_e_nao_mexe_nas_tentativas() {
        for (erros in listOf(1, 2, 4, 5)) {
            val tentativas = TentativasPin(erros, ultimoErro)

            val avaliacao = PoliticaDeBloqueio.avaliar(tentativas, MarcaMonotonica(boot = 9, ms = 5L))

            assertEquals(Livre(PoliticaDeBloqueio.restantes(erros)), avaliacao.estado)
            assertEquals(tentativas, avaliacao.tentativas)
        }
    }

    @Test
    fun boot_ilegivel_agora_com_marca_de_outro_boot_recomeca_o_bloqueio() {
        val avaliacao = PoliticaDeBloqueio.avaliar(TentativasPin(3, ultimoErro), MarcaMonotonica(boot = -1, ms = 50L))

        assertEquals(Bloqueado(MarcaMonotonica(-1, 30_050L)), avaliacao.estado)
        assertEquals(MarcaMonotonica(-1, 50L), avaliacao.tentativas.ultimoErro)
    }

    @Test
    fun boot_ilegivel_dos_dois_lados_conta_o_tempo_normalmente_e_nao_estende_o_bloqueio_a_cada_consulta() {
        val gravado = TentativasPin(3, MarcaMonotonica(-1, 50L))

        val primeira = PoliticaDeBloqueio.avaliar(gravado, MarcaMonotonica(-1, 10_050L))
        val segunda = PoliticaDeBloqueio.avaliar(primeira.tentativas, MarcaMonotonica(-1, 20_050L))

        assertEquals(Bloqueado(MarcaMonotonica(-1, 30_050L)), primeira.estado)
        assertEquals(Bloqueado(MarcaMonotonica(-1, 30_050L)), segunda.estado)
        assertEquals(Livre(3), PoliticaDeBloqueio.avaliar(segunda.tentativas, MarcaMonotonica(-1, 30_050L)).estado)
    }

    @Test
    fun boot_ilegivel_com_os_ms_recuando_e_reinicio_e_recomeca_o_bloqueio() {
        val avaliacao = PoliticaDeBloqueio.avaliar(
            TentativasPin(3, MarcaMonotonica(-1, 900_000L)),
            MarcaMonotonica(-1, 1_000L),
        )

        assertEquals(Bloqueado(MarcaMonotonica(-1, 31_000L)), avaliacao.estado)
    }

    @Test
    fun contagem_que_bloqueia_sem_ultimo_erro_recomeca_o_bloqueio_inteiro() {
        val avaliacao = PoliticaDeBloqueio.avaliar(TentativasPin(3, null), MarcaMonotonica(2, 8_000L))

        assertEquals(Bloqueado(MarcaMonotonica(2, 38_000L)), avaliacao.estado)
        assertEquals(MarcaMonotonica(2, 8_000L), avaliacao.tentativas.ultimoErro)
    }
}
