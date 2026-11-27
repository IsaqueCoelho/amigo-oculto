package com.cdi.amigooculto.domain

import kotlin.random.Random

/**
 * [Sorteador] por busca (ADR-5, ADR-6). Sem estado: pode ser chamado de qualquer thread.
 *
 * 1. Valida a entrada (menos de 2 pessoas, ids repetidos).
 * 2. Canoniza: participantes por id, restrições num conjunto; o resultado depende só de {ids, restrições, seed},
 *    nunca da ordem das listas nem dos nomes.
 * 3. Fase A: até [tentativasUniformes] permutações; a primeira válida vence (uniforme entre as atribuições válidas).
 * 4. Fase B: emparelhamento exato de Kuhn. Perfeito = sucesso; senão, a testemunha de Hall vira o motivo.
 *
 * Pares e seed nunca saem daqui em log nem em mensagem de erro.
 */
internal class SorteadorPorBusca(private val tentativasUniformes: Int = TENTATIVAS_UNIFORMES) : Sorteador {
    override fun sortear(
        participantes: List<Participante>,
        restricoes: List<Restricao>,
        seed: Long,
    ): ResultadoSorteio {
        val invalida = entradaInvalida(participantes)
        if (invalida != null) return ResultadoSorteio.Falha(invalida)
        val ordenados = participantes.sortedBy { it.id }
        val busca = BuscaDeAtribuicao.buscar(permitidosDe(ordenados, restricoes), Random(seed), tentativasUniformes)
        return when (busca) {
            is ResultadoDaBusca.Atribuicao -> ResultadoSorteio.Sucesso(
                busca.tirado.indices.associate { ordenados[it].id to ordenados[busca.tirado[it]].id },
            )

            is ResultadoDaBusca.SemOpcao -> falha(MotivosDoSorteio.semOpcao(quem(ordenados, busca.pessoas)))

            is ResultadoDaBusca.SemDoador -> falha(MotivosDoSorteio.ninguemPodeTirar(quem(ordenados, busca.pessoas)))

            is ResultadoDaBusca.Travada -> falha(
                MotivosDoSorteio.grupoTravado(quem(ordenados, busca.doadores), quem(ordenados, busca.receptores)),
            )
        }
    }

    private fun falha(motivo: String) = ResultadoSorteio.Falha(motivo)

    private fun quem(ordenados: List<Participante>, indices: List<Int>) = indices.map { ordenados[it] }

    private fun entradaInvalida(participantes: List<Participante>): String? = when {
        participantes.size < 2 -> MotivosDoSorteio.MENOS_DE_DUAS_PESSOAS
        participantes.mapTo(HashSet()) { it.id }.size != participantes.size -> MotivosDoSorteio.IDS_REPETIDOS
        else -> null
    }

    /**
     * `permitidos[i]` = índices de quem [ordenados]`[i]` pode tirar: todos menos ele mesmo e menos os restritos.
     * Restrição com id desconhecido, de alguém contra si mesmo ou repetida não muda nada.
     */
    private fun permitidosDe(ordenados: List<Participante>, restricoes: List<Restricao>): Array<IntArray> {
        val n = ordenados.size
        val indiceDoId = ordenados.indices.associateBy { ordenados[it].id }
        val proibido = Array(n) { i -> BooleanArray(n).also { it[i] = true } }
        for (restricao in restricoes) {
            val quem = indiceDoId[restricao.quem]
            val tirado = indiceDoId[restricao.naoPodeTirar]
            if (quem != null && tirado != null) proibido[quem][tirado] = true
        }
        return Array(n) { i -> (0 until n).filter { !proibido[i][it] }.toIntArray() }
    }

    companion object {
        /** ADR-5: quantas permutações a fase A tenta antes de passar ao emparelhamento exato. */
        const val TENTATIVAS_UNIFORMES = 200
    }
}

/** Resultado da busca sobre índices canônicos (0 até n-1, na ordem dos ids). Não é `data`: nada imprime pares. */
internal sealed interface ResultadoDaBusca {
    /** `tirado[i]` = índice de quem `i` tira. */
    class Atribuicao(val tirado: IntArray) : ResultadoDaBusca

    /** Pessoas que não podem tirar ninguém. */
    class SemOpcao(val pessoas: List<Int>) : ResultadoDaBusca

    /** Pessoas que ninguém pode tirar. */
    class SemDoador(val pessoas: List<Int>) : ResultadoDaBusca

    /** Testemunha de Hall: [doadores] só têm [receptores] como opção e [receptores] são menos que [doadores]. */
    class Travada(val doadores: List<Int>, val receptores: List<Int>) : ResultadoDaBusca
}

/** O algoritmo, sobre índices: sem nomes, sem ids. `internal` para os testes por propriedade. */
internal object BuscaDeAtribuicao {
    private const val SEM_DOADOR = -1

    fun buscar(permitidos: Array<IntArray>, rng: Random, tentativasUniformes: Int): ResultadoDaBusca =
        diagnosticoRapido(permitidos)
            ?: faseA(permitidos, rng, tentativasUniformes)
            ?: faseB(permitidos, rng)

    private fun diagnosticoRapido(permitidos: Array<IntArray>): ResultadoDaBusca? {
        val semOpcao = permitidos.indices.filter { permitidos[it].isEmpty() }
        if (semOpcao.isNotEmpty()) return ResultadoDaBusca.SemOpcao(semOpcao)
        val tiravel = BooleanArray(permitidos.size)
        permitidos.forEach { lista -> lista.forEach { tiravel[it] = true } }
        val semDoador = tiravel.indices.filter { !tiravel[it] }
        return if (semDoador.isEmpty()) null else ResultadoDaBusca.SemDoador(semDoador)
    }

    /** Rejeição: embaralha uma permutação por tentativa e devolve a primeira que respeita as listas. */
    private fun faseA(permitidos: Array<IntArray>, rng: Random, tentativas: Int): ResultadoDaBusca? {
        val n = permitidos.size
        val pode = Array(n) { i -> BooleanArray(n).also { linha -> permitidos[i].forEach { linha[it] = true } } }
        val tirado = IntArray(n) { it }
        repeat(tentativas) { _ ->
            embaralhar(tirado, rng)
            if (tirado.indices.all { pode[it][tirado[it]] }) return ResultadoDaBusca.Atribuicao(tirado)
        }
        return null
    }

    /** Kuhn com doadores e listas embaralhados. Sem par para alguém = não há atribuição (Hall). */
    private fun faseB(permitidos: Array<IntArray>, rng: Random): ResultadoDaBusca {
        val n = permitidos.size
        val ordem = IntArray(n) { it }.also { embaralhar(it, rng) }
        val listas = Array(n) { i -> permitidos[i].copyOf().also { embaralhar(it, rng) } }
        val quemTira = IntArray(n) { SEM_DOADOR }
        val semPar = ordem.filter { !acharPar(it, listas, quemTira, BooleanArray(n)) }
        if (semPar.isNotEmpty()) return testemunhaDeHall(permitidos, quemTira, semPar)
        val tirado = IntArray(n)
        quemTira.forEachIndexed { receptor, doador -> tirado[doador] = receptor }
        return ResultadoDaBusca.Atribuicao(tirado)
    }

    /** Caminho aumentante a partir de [doador]; [quemTira] é indexado pelo receptor. */
    private fun acharPar(doador: Int, listas: Array<IntArray>, quemTira: IntArray, visitado: BooleanArray): Boolean {
        for (receptor in listas[doador]) {
            if (visitado[receptor]) continue
            visitado[receptor] = true
            if (quemTira[receptor] == SEM_DOADOR || acharPar(quemTira[receptor], listas, quemTira, visitado)) {
                quemTira[receptor] = doador
                return true
            }
        }
        return false
    }

    /**
     * Com o emparelhamento máximo em [quemTira] e [semPar] sem par, `D` = doadores alcançáveis por caminho alternante a
     * partir de [semPar]. `D` e `N(D)` são os mesmos para qualquer emparelhamento máximo (Gallai–Edmonds), então o
     * motivo não depende do sorteio. Cada componente conexa `C` de `D` tem mais doadores que `N(C)`: devolve a menor.
     */
    private fun testemunhaDeHall(permitidos: Array<IntArray>, quemTira: IntArray, semPar: List<Int>): ResultadoDaBusca {
        val n = permitidos.size
        val emD = BooleanArray(n)
        val alcancado = BooleanArray(n)
        val fila = ArrayDeque(semPar)
        semPar.forEach { emD[it] = true }
        while (fila.isNotEmpty()) {
            for (receptor in permitidos[fila.removeFirst()]) {
                val par = quemTira[receptor]
                if (!alcancado[receptor] && par != SEM_DOADOR) {
                    alcancado[receptor] = true
                    if (!emD[par]) {
                        emD[par] = true
                        fila.add(par)
                    }
                }
            }
        }
        // Dois doadores de D que dividem um receptor ficam na mesma componente (via o par do receptor).
        val grupos = ConjuntosDisjuntos(n)
        for (doador in 0 until n) {
            if (emD[doador]) permitidos[doador].forEach { grupos.unir(doador, quemTira[it]) }
        }
        val componente = (0 until n).filter { emD[it] }.groupBy { grupos.raiz(it) }.values
            .minWith(compareBy<List<Int>> { it.size }.thenBy { it.first() })
        val raiz = grupos.raiz(componente.first())
        val receptores = (0 until n).filter { alcancado[it] && grupos.raiz(quemTira[it]) == raiz }
        return ResultadoDaBusca.Travada(componente, receptores)
    }

    /** Fisher–Yates no próprio RNG (nunca `shuffled`: a ordem das sorteadas precisa ser a nossa). */
    private fun embaralhar(valores: IntArray, rng: Random) {
        for (i in valores.size - 1 downTo 1) {
            val j = rng.nextInt(i + 1)
            val guardado = valores[i]
            valores[i] = valores[j]
            valores[j] = guardado
        }
    }
}

private class ConjuntosDisjuntos(n: Int) {
    private val pai = IntArray(n) { it }

    fun raiz(x: Int): Int {
        var atual = x
        while (pai[atual] != atual) {
            pai[atual] = pai[pai[atual]]
            atual = pai[atual]
        }
        return atual
    }

    fun unir(a: Int, b: Int) {
        pai[raiz(a)] = raiz(b)
    }
}
