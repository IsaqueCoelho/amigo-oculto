package com.cdi.amigooculto.domain

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Orçamento do ADR-5: n = 30 denso e n = 50 em até 50 ms por chamada. O assert usa a média de várias chamadas
 * depois do aquecimento da JVM (sem flakiness); a medida de cada caso sai no relatório do teste.
 */
class SorteadorDesempenhoTest {
    private val sorteador: Sorteador = SorteadorPorBusca()

    private fun mediaEmMs(nome: String, participantes: List<Participante>, restricoes: List<Restricao>) {
        repeat(AQUECIMENTO) { sorteador.sortear(participantes, restricoes, it.toLong()) }
        val inicio = System.nanoTime()
        repeat(CHAMADAS) { sorteador.sortear(participantes, restricoes, (AQUECIMENTO + it).toLong()) }
        val media = (System.nanoTime() - inicio) / CHAMADAS / NANOS_POR_MS
        println("DESEMPENHO %s: media=%.3f ms por chamada (%d chamadas)".format(nome, media, CHAMADAS))
        val mensagem = "%s: %.3f ms de média passa do orçamento de %.0f ms".format(nome, media, ORCAMENTO_MS)
        assertTrue(mensagem, media <= ORCAMENTO_MS)
    }

    private fun sucessoEm(participantes: List<Participante>, restricoes: List<Restricao>) =
        assertSucessoValido(participantes, restricoes, sorteador.sortear(participantes, restricoes, seed = 99))

    /** Os [quantos] primeiros não podem tirar uns aos outros: só sobram n - [quantos] pessoas para eles tirarem. */
    private fun travados(n: Int, quantos: Int): Pair<List<Participante>, List<Restricao>> {
        val grupo = (0 until n).map { Participante("p%02d".format(it), "Pessoa $it") }
        val primeiros = grupo.take(quantos)
        val restricoes = primeiros.flatMap { quem -> primeiros.map { Restricao(quem.id, it.id) } }
        return grupo to restricoes
    }

    @Test
    fun n_30_denso_so_quatro_opcoes_cada_um_cabe_no_orcamento() {
        val (grupo, restricoes) = circulante(n = 30, opcoes = 4)

        sucessoEm(grupo, restricoes)
        mediaEmMs("n=30 denso (4 opcoes cada, fase B)", grupo, restricoes)
    }

    @Test
    fun n_30_denso_e_travado_cabe_no_orcamento() {
        val (grupo, restricoes) = travados(n = 30, quantos = 16)

        assertTrue(motivoDe(sorteador.sortear(grupo, restricoes, seed = 1)).contains("só podem tirar"))
        mediaEmMs("n=30 denso (16 travados em 14, Falha)", grupo, restricoes)
    }

    @Test
    fun n_30_denso_aleatorio_cabe_no_orcamento() {
        val (grupo, restricoes) = aleatorioDenso(n = 30, densidade = 0.85, seed = 30)

        mediaEmMs("n=30 denso aleatorio (85% restrito)", grupo, restricoes)
    }

    @Test
    fun n_50_sem_restricao_cabe_no_orcamento() {
        val grupo = (0 until 50).map { Participante("p%02d".format(it), "Pessoa $it") }

        sucessoEm(grupo, emptyList())
        mediaEmMs("n=50 sem restricao (fase A)", grupo, emptyList())
    }

    @Test
    fun n_50_denso_so_tres_opcoes_cada_um_cabe_no_orcamento() {
        val (grupo, restricoes) = circulante(n = 50, opcoes = 3)

        sucessoEm(grupo, restricoes)
        mediaEmMs("n=50 denso (3 opcoes cada, fase B)", grupo, restricoes)
    }

    @Test
    fun n_50_denso_e_travado_cabe_no_orcamento() {
        val (grupo, restricoes) = travados(n = 50, quantos = 26)

        assertTrue(motivoDe(sorteador.sortear(grupo, restricoes, seed = 1)).contains("só podem tirar"))
        mediaEmMs("n=50 denso (26 travados em 24, Falha)", grupo, restricoes)
    }

    @Test
    fun n_50_denso_aleatorio_cabe_no_orcamento() {
        val (grupo, restricoes) = aleatorioDenso(n = 50, densidade = 0.9, seed = 50)

        mediaEmMs("n=50 denso aleatorio (90% restrito)", grupo, restricoes)
    }

    private fun aleatorioDenso(n: Int, densidade: Double, seed: Long): Pair<List<Participante>, List<Restricao>> {
        val rng = Random(seed)
        val grupo = (0 until n).map { Participante("p%02d".format(it), "Pessoa $it") }
        val restricoes = grupo.flatMap { quem ->
            grupo.filter { it != quem && rng.nextDouble() < densidade }.map { Restricao(quem.id, it.id) }
        }
        return grupo to restricoes
    }

    private companion object {
        const val AQUECIMENTO = 30
        const val CHAMADAS = 100
        const val NANOS_POR_MS = 1_000_000.0
        const val ORCAMENTO_MS = 50.0
    }
}
