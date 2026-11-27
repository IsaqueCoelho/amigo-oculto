package com.cdi.amigooculto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

/**
 * Propriedades do Sorteador (ADR-11), feitas à mão: laços sobre seeds e instâncias fixas, sem biblioteca.
 * O oráculo é a força bruta (todas as permutações), independente do algoritmo de produção.
 */
class SorteadorPropriedadesTest {
    private val sorteador: Sorteador = SorteadorPorBusca()
    private val soExato: Sorteador = SorteadorPorBusca(tentativasUniformes = 0)

    /** Quem pode tirar quem, por índice (a ordem dos ids `p00`, `p01`…), e as restrições que dizem o mesmo. */
    private class Instancia(val pode: Array<BooleanArray>) {
        val n = pode.size
        val participantes = (0 until n).map { Participante("p%02d".format(it), "Pessoa %02d".format(it)) }
        val restricoes = (0 until n).flatMap { i ->
            (0 until n).filter { it != i && !pode[i][it] }.map { Restricao(participantes[i].id, participantes[it].id) }
        }
        val permitidos = Array(n) { i -> (0 until n).filter { it != i && pode[i][it] }.toIntArray() }

        /** Restrições que não mudam nada: ids desconhecidos, contra si mesmo e repetidas. */
        val ruido = listOf(
            Restricao("desconhecido", "p00"),
            Restricao("p00", "desconhecido"),
            Restricao("p00", "p00"),
        ) + restricoes.take(3)
    }

    private fun instancia(n: Int, densidade: Double, rng: Random) =
        Instancia(Array(n) { i -> BooleanArray(n) { j -> i != j && rng.nextDouble() >= densidade } })

    private val tamanhos = 2..7
    private val densidades = listOf(0.0, 0.15, 0.3, 0.45, 0.6, 0.75)

    private fun todasAsInstancias(porCombinacao: Int): List<Instancia> {
        val rng = Random(20_260_001)
        return tamanhos.flatMap { n -> densidades.flatMap { d -> List(porCombinacao) { instancia(n, d, rng) } } }
    }

    // ---- oráculos ----

    /** Força bruta: gera todas as n! permutações e confere cada uma. */
    private fun existeAtribuicaoPorForcaBruta(pode: Array<BooleanArray>): Boolean {
        val n = pode.size
        val permutacao = IntArray(n) { it }

        fun trocar(a: Int, b: Int) {
            val guardado = permutacao[a]
            permutacao[a] = permutacao[b]
            permutacao[b] = guardado
        }

        fun gerar(posicao: Int): Boolean = if (posicao == n) {
            (0 until n).all { pode[it][permutacao[it]] }
        } else {
            (posicao until n).any { i ->
                trocar(posicao, i)
                val achou = gerar(posicao + 1)
                trocar(posicao, i)
                achou
            }
        }
        return gerar(0)
    }

    /** Segundo oráculo, de outra natureza (programação dinâmica sobre máscaras de receptores) para n maiores. */
    private fun existeAtribuicaoPorMascara(pode: Array<BooleanArray>): Boolean {
        val n = pode.size
        var estados = setOf(0)
        for (doador in 0 until n) {
            estados = estados.flatMap { usados ->
                (0 until n).filter { pode[doador][it] && (usados shr it) and 1 == 0 }.map { usados or (1 shl it) }
            }.toSet()
        }
        return estados.isNotEmpty()
    }

    // ---- correção e completude ----

    @Test
    fun sucesso_se_e_so_se_existe_atribuicao_valida_e_todo_sucesso_e_valido() {
        var comSucesso = 0
        var comFalha = 0
        for (inst in todasAsInstancias(porCombinacao = 40)) {
            val existe = existeAtribuicaoPorForcaBruta(inst.pode)
            for (seed in 0L until 3L) {
                for (qual in listOf(sorteador, soExato)) {
                    val resultado = qual.sortear(inst.participantes, inst.restricoes, seed)
                    if (existe) {
                        assertSucessoValido(inst.participantes, inst.restricoes, resultado)
                    } else {
                        val mensagem = "n=${inst.n}: não existe atribuição, mas veio Sucesso"
                        assertTrue(mensagem, resultado is ResultadoSorteio.Falha)
                    }
                }
            }
            if (existe) comSucesso++ else comFalha++
        }
        assertTrue("poucos casos com solução: $comSucesso", comSucesso >= 300)
        assertTrue("poucos casos sem solução: $comFalha", comFalha >= 300)
    }

    @Test
    fun a_fase_b_e_exata_tambem_em_grupos_maiores_contra_o_oraculo_por_mascara() {
        val rng = Random(20_260_002)
        var comSucesso = 0
        var comFalha = 0
        for (n in 8..12) {
            for (densidade in listOf(0.5, 0.65, 0.75, 0.8, 0.85)) {
                repeat(20) {
                    val inst = instancia(n, densidade, rng)
                    val existe = existeAtribuicaoPorMascara(inst.pode)
                    val resultado = sorteador.sortear(inst.participantes, inst.restricoes, seed = n.toLong())
                    if (existe) assertSucessoValido(inst.participantes, inst.restricoes, resultado)
                    assertEquals("n=$n d=$densidade", existe, resultado is ResultadoSorteio.Sucesso)
                    if (existe) comSucesso++ else comFalha++
                }
            }
        }
        assertTrue("poucos casos com solução: $comSucesso", comSucesso >= 15)
        assertTrue("poucos casos sem solução: $comFalha", comFalha >= 15)
    }

    @Test
    fun os_dois_oraculos_concordam() {
        val rng = Random(20_260_003)
        repeat(300) {
            val inst = instancia(n = 2 + rng.nextInt(6), densidade = rng.nextDouble(), rng = rng)

            assertEquals(existeAtribuicaoPorForcaBruta(inst.pode), existeAtribuicaoPorMascara(inst.pode))
        }
    }

    @Test
    fun a_falha_traz_um_diagnostico_verdadeiro_e_o_sucesso_uma_atribuicao_que_vale() {
        val rng = Random(20_260_004)
        val vistos = mutableMapOf<String, Int>()
        for (inst in todasAsInstancias(porCombinacao = 40) + List(300) { instancia(8 + rng.nextInt(5), 0.7, rng) }) {
            val existe = existeAtribuicaoPorMascara(inst.pode)
            val busca = BuscaDeAtribuicao.buscar(inst.permitidos, Random(inst.n.toLong()), tentativasUniformes = 200)
            vistos.merge(busca::class.simpleName.orEmpty(), 1, Int::plus)
            when (busca) {
                is ResultadoDaBusca.Atribuicao -> {
                    assertTrue("veio atribuição, mas não existe nenhuma", existe)
                    assertEquals((0 until inst.n).toList(), busca.tirado.toList().sorted())
                    busca.tirado.forEachIndexed { doador, receptor -> assertTrue(inst.pode[doador][receptor]) }
                }

                is ResultadoDaBusca.SemOpcao -> {
                    assertTrue(!existe)
                    assertEquals(inst.permitidos.indices.filter { inst.permitidos[it].isEmpty() }, busca.pessoas)
                }

                is ResultadoDaBusca.SemDoador -> {
                    assertTrue(!existe)
                    val tiraveis = inst.permitidos.flatMap { it.toList() }.toSet()
                    assertEquals((0 until inst.n).filter { it !in tiraveis }, busca.pessoas)
                }

                is ResultadoDaBusca.Travada -> {
                    assertTrue(!existe)
                    val vizinhos = busca.doadores.flatMap { inst.permitidos[it].toList() }.toSortedSet().toList()
                    assertEquals("N(S) tem de ser exatamente o que S pode tirar", vizinhos, busca.receptores)
                    assertTrue("Hall: |N(S)| < |S|", busca.receptores.size < busca.doadores.size)
                    assertTrue(busca.receptores.isNotEmpty())
                    assertEquals(busca.doadores.sorted(), busca.doadores)
                }
            }
        }
        listOf("Atribuicao", "SemOpcao", "SemDoador", "Travada").forEach {
            assertTrue("o diagnóstico $it nunca apareceu: $vistos", (vistos[it] ?: 0) >= 20)
        }
    }

    // ---- determinismo e independência de ordem ----

    @Test
    fun mesmo_seed_e_mesma_entrada_dao_o_mesmo_resultado() {
        for (inst in todasAsInstancias(porCombinacao = 5)) {
            for (seed in listOf(0L, 1L, 42L, -7L, Long.MAX_VALUE, Long.MIN_VALUE)) {
                val primeiro = SorteadorPorBusca().sortear(inst.participantes, inst.restricoes, seed)

                assertEquals(primeiro, SorteadorPorBusca().sortear(inst.participantes, inst.restricoes, seed))
                assertEquals(primeiro, SorteadorProvider.criar().sortear(inst.participantes, inst.restricoes, seed))
            }
        }
    }

    @Test
    fun a_ordem_dos_participantes_e_das_restricoes_e_o_ruido_nao_mudam_o_resultado() {
        val ordem = Random(20_260_005)
        for (inst in todasAsInstancias(porCombinacao = 6)) {
            for (seed in 0L until 3L) {
                val referencia = sorteador.sortear(inst.participantes, inst.restricoes, seed)
                repeat(3) {
                    val embaralhado = sorteador.sortear(
                        inst.participantes.shuffled(ordem),
                        (inst.restricoes + inst.ruido + inst.restricoes).shuffled(ordem),
                        seed,
                    )

                    assertEquals("n=${inst.n}", referencia, embaralhado)
                }
            }
        }
    }

    @Test
    fun o_motivo_da_falha_nao_depende_do_seed_da_ordem_nem_da_fase() {
        val ordem = Random(20_260_006)
        var falhas = 0
        val maiores = List(100) { instancia(8 + ordem.nextInt(8), 0.8, ordem) }
        for (inst in todasAsInstancias(porCombinacao = 10) + maiores) {
            val referencia = sorteador.sortear(inst.participantes, inst.restricoes, seed = 0)
            if (referencia !is ResultadoSorteio.Falha) continue
            falhas++
            for (seed in 1L until 6L) {
                for (qual in listOf(sorteador, soExato)) {
                    val outro = qual.sortear(
                        inst.participantes.shuffled(ordem),
                        (inst.restricoes + inst.restricoes).shuffled(ordem),
                        seed,
                    )

                    assertEquals(referencia, outro)
                }
            }
        }
        assertTrue("poucas falhas para provar algo: $falhas", falhas >= 100)
    }

    @Test
    fun seeds_diferentes_dao_atribuicoes_diferentes() {
        val grupo = pessoas("Ana", "Beto", "Carla", "Davi", "Eva")

        val distintas = (0L until 100L).map { sorteador.sortear(grupo, emptyList(), it) }.toSet()

        // Há 44 desarranjos de 5; 100 seeds têm de passar bem de uma dúzia deles.
        assertTrue("só ${distintas.size} atribuições distintas", distintas.size >= 25)
    }

    // ---- distribuição ----

    @Test
    fun n_4_sem_restricao_os_9_desarranjos_saem_cada_um_entre_800_e_1200_vezes_em_9000_seeds() {
        val contagem = contar(pessoas("Ana", "Beto", "Carla", "Davi"), emptyList(), seeds = 9_000L)

        assertEquals("deviam ser 9 desarranjos", 9, contagem.size)
        println("DISTRIBUICAO n=4 sem restricao: ${contagem.values.sorted()}")
        contagem.forEach { (_, vezes) -> assertTrue("contagem fora de [800, 1200]: $vezes", vezes in 800..1_200) }
    }

    @Test
    fun n_4_com_uma_restricao_os_6_desarranjos_que_sobram_saem_cada_um_entre_1300_e_1700_vezes() {
        val contagem = contar(pessoas("Ana", "Beto", "Carla", "Davi"), naoPodeTirar("Ana", "Beto"), seeds = 9_000L)

        assertEquals("deviam ser 6 atribuições", 6, contagem.size)
        println("DISTRIBUICAO n=4 com 1 restricao: ${contagem.values.sorted()}")
        contagem.forEach { (_, vezes) -> assertTrue("contagem fora de [1300, 1700]: $vezes", vezes in 1_300..1_700) }
    }

    private fun contar(
        grupo: List<Participante>,
        restricoes: List<Restricao>,
        seeds: Long,
    ): Map<Map<String, String>, Int> {
        val contagem = HashMap<Map<String, String>, Int>()
        for (seed in 0L until seeds) {
            val resultado = sorteador.sortear(grupo, restricoes, seed)
            assertSucessoValido(grupo, restricoes, resultado)
            contagem.merge((resultado as ResultadoSorteio.Sucesso).pares, 1, Int::plus)
        }
        return contagem
    }

    @Test
    fun a_ordem_dos_ids_e_a_do_texto_e_nao_a_do_numero() {
        // "p10" vem antes de "p2" no texto; a atribuição só pode depender dos ids, nunca da ordem em que chegam.
        val grupo = listOf("p2", "p10", "p1", "p3").map { Participante(it, "Nome $it") }
        val restricoes = listOf(Restricao("p2", "p10"), Restricao("p10", "p2"))

        for (seed in 0L until 30L) {
            val direto = sorteador.sortear(grupo, restricoes, seed)

            assertSucessoValido(grupo, restricoes, direto)
            assertEquals(direto, sorteador.sortear(grupo.reversed(), restricoes.reversed(), seed))
        }
    }
}
