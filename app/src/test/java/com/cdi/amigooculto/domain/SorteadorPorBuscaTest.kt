package com.cdi.amigooculto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.concurrent.Callable
import java.util.concurrent.Executors

/** Casos do Sorteador (ADR-5, ADR-6): entradas-limite, restrições ignoradas, as duas fases e o provider. */
class SorteadorPorBuscaTest {
    private val sorteador: Sorteador = SorteadorPorBusca()

    @Test
    fun zero_participantes_e_falha_com_o_motivo_de_menos_de_duas_pessoas() {
        val resultado = sorteador.sortear(emptyList(), emptyList(), seed = 1)

        assertEquals(ResultadoSorteio.Falha("Precisa de pelo menos 2 pessoas para sortear."), resultado)
    }

    @Test
    fun um_participante_e_falha_com_o_motivo_de_menos_de_duas_pessoas() {
        val resultado = sorteador.sortear(pessoas("Ana"), emptyList(), seed = 1)

        assertEquals(ResultadoSorteio.Falha("Precisa de pelo menos 2 pessoas para sortear."), resultado)
    }

    @Test
    fun ids_repetidos_sao_falha_com_o_motivo_de_alguem_repetido() {
        val repetidos = listOf(Participante("x", "Ana"), Participante("x", "Beto"), Participante("y", "Carla"))
        val esperado = ResultadoSorteio.Falha("Tem alguém repetido na lista. Confira os nomes e tente de novo.")

        assertEquals(esperado, sorteador.sortear(repetidos, emptyList(), seed = 1))
        assertEquals(esperado, sorteador.sortear(repetidos.take(2), emptyList(), seed = 1))
    }

    @Test
    fun dois_participantes_sem_restricao_se_tiram_um_ao_outro() {
        val resultado = sorteador.sortear(pessoas("Ana", "Beto"), emptyList(), seed = 7)

        assertEquals(ResultadoSorteio.Sucesso(mapOf("ana" to "beto", "beto" to "ana")), resultado)
    }

    @Test
    fun tres_participantes_sem_restricao_dao_uma_atribuicao_valida() {
        val grupo = pessoas("Ana", "Beto", "Carla")

        for (seed in 0L until 50L) {
            assertSucessoValido(grupo, emptyList(), sorteador.sortear(grupo, emptyList(), seed))
        }
    }

    @Test
    fun a_restricao_e_respeitada_e_uma_so_atribuicao_serve() {
        val grupo = pessoas("Ana", "Beto", "Carla")
        val restricoes = naoPodeTirar("Ana", "Beto") + naoPodeTirar("Beto", "Carla")
        val unica = ResultadoSorteio.Sucesso(mapOf("ana" to "carla", "beto" to "ana", "carla" to "beto"))

        for (seed in 0L until 30L) {
            assertEquals(unica, sorteador.sortear(grupo, restricoes, seed))
        }
    }

    @Test
    fun restricao_com_id_desconhecido_contra_si_mesmo_ou_repetida_e_ignorada() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi")
        val base = naoPodeTirar("Ana", "Beto")
        val ruido = listOf(
            Restricao("ana", "ninguem"),
            Restricao("ninguem", "ana"),
            Restricao("ninguem", "outro"),
            Restricao("carla", "carla"),
            Restricao("ana", "beto"),
            Restricao("ana", "beto"),
        )

        for (seed in 0L until 40L) {
            val limpo = sorteador.sortear(grupo, base, seed)

            assertSucessoValido(grupo, base, limpo)
            assertEquals(limpo, sorteador.sortear(grupo, base + ruido, seed))
        }
    }

    @Test
    fun restricoes_so_de_ids_desconhecidos_nao_impedem_o_sorteio_de_dois() {
        val grupo = pessoas("Ana", "Beto")
        val ruido = listOf(Restricao("ana", "ana"), Restricao("zeca", "ana"), Restricao("beto", "zeca"))

        assertSucessoValido(grupo, emptyList(), sorteador.sortear(grupo, ruido, seed = 3))
    }

    @Test
    fun o_id_e_qualquer_texto() {
        val ids = listOf("", " ", "10", "9", "a b", "A", "a", "Á", "😀", "\u0000")
        val grupo = ids.mapIndexed { i, id -> Participante(id, "Pessoa $i") }

        for (seed in 0L until 20L) {
            assertSucessoValido(grupo, emptyList(), sorteador.sortear(grupo, emptyList(), seed))
        }
    }

    @Test
    fun os_nomes_nao_influenciam_o_sorteio() {
        val ids = listOf("a", "b", "c", "d", "e")
        val comNomes = ids.map { Participante(it, "Nome ${it.uppercase()}") }
        val semNomes = ids.map { Participante(it, "") }
        val restricoes = listOf(Restricao("a", "b"), Restricao("c", "d"))

        for (seed in 0L until 40L) {
            assertEquals(
                sorteador.sortear(comNomes, restricoes, seed),
                sorteador.sortear(semNomes, restricoes, seed),
            )
        }
    }

    @Test
    fun o_resultado_vem_na_ordem_dos_ids() {
        val grupo = pessoas("Davi", "Carla", "Beto", "Ana")

        val sucesso = sorteador.sortear(grupo, emptyList(), seed = 5) as ResultadoSorteio.Sucesso

        assertEquals(listOf("ana", "beto", "carla", "davi"), sucesso.pares.keys.toList())
    }

    @Test
    fun a_fase_b_sozinha_acha_a_atribuicao_quando_a_fase_a_nao_tenta_nada() {
        val soExato = SorteadorPorBusca(tentativasUniformes = 0)
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva")
        val restricoes = naoPodeTirar("Ana", "Beto") + naoPodeTirar("Carla", "Davi")

        for (seed in 0L until 40L) {
            assertSucessoValido(grupo, restricoes, soExato.sortear(grupo, restricoes, seed))
        }
    }

    @Test
    fun n_30_com_so_quatro_opcoes_cada_um_cai_na_fase_b_e_acha_a_atribuicao() {
        val (grupo, restricoes) = circulante(n = 30, opcoes = 4)

        for (seed in 0L until 10L) {
            assertSucessoValido(grupo, restricoes, sorteador.sortear(grupo, restricoes, seed))
        }
    }

    @Test
    fun uma_atribuicao_que_so_existe_num_emparelhamento_exato_e_achada() {
        // Cada um só pode tirar o seguinte da fila: a única atribuição é o anel completo.
        val (grupo, restricoes) = circulante(n = 12, opcoes = 1)
        val anel = grupo.indices.associate { grupo[it].id to grupo[(it + 1) % grupo.size].id }

        for (seed in 0L until 10L) {
            assertEquals(ResultadoSorteio.Sucesso(anel), sorteador.sortear(grupo, restricoes, seed))
        }
    }

    @Test
    fun criar_devolve_um_sorteador_novo_a_cada_chamada() {
        val grupo = pessoas("Ana", "Beto", "Carla")
        val a = SorteadorProvider.criar()
        val b = SorteadorProvider.criar()

        assertTrue(a is SorteadorPorBusca)
        assertNotSame(a, b)
        assertSucessoValido(grupo, emptyList(), a.sortear(grupo, emptyList(), seed = 1))
    }

    @Test
    fun chamadas_de_varias_threads_no_mesmo_sorteador_dao_o_mesmo_que_em_sequencia() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva", "Fabio")
        val restricoes = naoPodeTirar("Ana", "Beto", "Carla") + naoPodeTirar("Davi", "Eva")
        val compartilhado = SorteadorProvider.criar()
        val esperado = (0L until 200L).map { SorteadorProvider.criar().sortear(grupo, restricoes, it) }
        val pool = Executors.newFixedThreadPool(8)
        try {
            val tarefas = (0 until 8).map {
                Callable { (0L until 200L).map { seed -> compartilhado.sortear(grupo, restricoes, seed) } }
            }

            pool.invokeAll(tarefas).forEach { assertEquals(esperado, it.get()) }
        } finally {
            pool.shutdown()
        }
    }
}
