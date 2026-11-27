package com.cdi.amigooculto.domain

import kotlin.random.Random

/**
 * Implementação do [Sorteador].
 *
 * 1. Valida a entrada e verifica se existe algum sorteio possível (emparelhamento perfeito
 *    num grafo bipartido "quem tira" x "quem é tirado"). Se não existir, explica o motivo
 *    apontando quem está travando o sorteio.
 * 2. Sorteia permutações aleatórias e fica com a primeira que respeita as regras. Isso dá a
 *    todas as combinações válidas a mesma chance.
 * 3. Se as restrições forem tantas que as tentativas aleatórias se esgotam, monta um
 *    emparelhamento com ordem embaralhada, que sempre termina.
 *
 * Tudo depende só de [seed]: a mesma entrada com o mesmo seed dá o mesmo resultado.
 */
internal class SorteadorPadrao(
    private val tentativasAleatorias: Int = TENTATIVAS_PADRAO,
) : Sorteador {

    override fun sortear(
        participantes: List<Participante>,
        restricoes: List<Restricao>,
        seed: Long,
    ): ResultadoSorteio {
        validar(participantes, restricoes)?.let { return ResultadoSorteio.Falha(it) }

        val n = participantes.size
        val posicao = participantes.withIndex().associate { (i, p) -> p.id to i }
        val proibido = Array(n) { i -> BooleanArray(n).also { it[i] = true } }
        restricoes.forEach { proibido[posicao.getValue(it.quem)][posicao.getValue(it.naoPodeTirar)] = true }

        explicarImpossibilidade(participantes, proibido)?.let { return ResultadoSorteio.Falha(it) }

        val random = Random(seed)
        val destinos = sortearPermutacao(proibido, random) ?: emparelharAleatorio(proibido, random)
        return ResultadoSorteio.Sucesso(
            participantes.indices.associate { participantes[it].id to participantes[destinos[it]].id },
        )
    }

    private fun validar(participantes: List<Participante>, restricoes: List<Restricao>): String? {
        if (participantes.size < RegrasGrupo.MIN_PARTICIPANTES) {
            return "São necessários pelo menos ${RegrasGrupo.MIN_PARTICIPANTES} participantes para o sorteio."
        }
        if (participantes.map { it.id }.toSet().size != participantes.size) {
            return "Há participantes repetidos no grupo."
        }
        if (participantes.any { Nomes.limpar(it.nome).isEmpty() }) {
            return "Todos os participantes precisam ter um nome."
        }
        participantes.groupBy { Nomes.chave(it.nome) }.values.firstOrNull { it.size > 1 }?.let {
            return "O nome \"${Nomes.limpar(it.first().nome)}\" aparece mais de uma vez. " +
                "Use um nome diferente para cada pessoa."
        }
        val ids = participantes.map { it.id }.toSet()
        if (restricoes.any { it.quem !in ids || it.naoPodeTirar !in ids }) {
            return "Há uma restrição com alguém que não está no grupo. Revise as restrições."
        }
        return null
    }

    private fun explicarImpossibilidade(participantes: List<Participante>, proibido: Array<BooleanArray>): String? {
        val n = participantes.size
        fun nome(i: Int) = Nomes.limpar(participantes[i].nome)
        fun nomes(indices: List<Int>) = Nomes.juntar(indices.sorted().map(::nome))

        (0 until n).firstOrNull { i -> proibido[i].all { it } }?.let {
            return "${nome(it)} não pode tirar ninguém. Remova alguma restrição de ${nome(it)} e tente de novo."
        }
        (0 until n).firstOrNull { j -> (0 until n).all { i -> proibido[i][j] } }?.let {
            return "Ninguém pode tirar ${nome(it)}. Remova alguma restrição que envolva ${nome(it)} e tente de novo."
        }

        val porQuemTira = emparelhar(opcoes(proibido, transposto = false, random = null)) as? Bloqueio
        val porQuemETirado = emparelhar(opcoes(proibido, transposto = true, random = null)) as? Bloqueio
        val bloqueio = listOfNotNull(porQuemTira, porQuemETirado).minByOrNull { it.grupo.size } ?: return null
        val final = " Remova alguma restrição e tente de novo."
        return if (bloqueio === porQuemTira) {
            "Não dá para sortear: ${nomes(bloqueio.grupo)} só podem tirar ${nomes(bloqueio.opcoes)}, " +
                "e cada pessoa só pode ser tirada uma vez.$final"
        } else {
            val verbo = if (bloqueio.opcoes.size == 1) "pode" else "podem"
            "Não dá para sortear: só ${nomes(bloqueio.opcoes)} $verbo tirar ${nomes(bloqueio.grupo)}, " +
                "e cada pessoa tira apenas uma.$final"
        }
    }

    private fun sortearPermutacao(proibido: Array<BooleanArray>, random: Random): IntArray? {
        val n = proibido.size
        val destinos = IntArray(n) { it }
        repeat(tentativasAleatorias) {
            for (i in n - 1 downTo 1) {
                val j = random.nextInt(i + 1)
                val troca = destinos[i]
                destinos[i] = destinos[j]
                destinos[j] = troca
            }
            if (destinos.indices.none { proibido[it][destinos[it]] }) return destinos
        }
        return null
    }

    private fun emparelharAleatorio(proibido: Array<BooleanArray>, random: Random): IntArray {
        val ordem = proibido.indices.shuffled(random)
        val resultado = emparelhar(opcoes(proibido, transposto = false, random = random), ordem)
        // A viabilidade já foi verificada antes; um bloqueio aqui seria um erro de programação.
        return (resultado as Completo).destinos
    }

    /** Para cada pessoa, a lista de quem ela pode tirar (ou, se [transposto], por quem pode ser tirada). */
    private fun opcoes(proibido: Array<BooleanArray>, transposto: Boolean, random: Random?): Array<List<Int>> {
        val n = proibido.size
        return Array(n) { i ->
            val lista = (0 until n).filter { j -> if (transposto) !proibido[j][i] else !proibido[i][j] }
            if (random != null) lista.shuffled(random) else lista
        }
    }

    private sealed interface Emparelhamento
    private class Completo(val destinos: IntArray) : Emparelhamento

    /** Pela regra de Hall: as pessoas de [grupo] juntas só têm [opcoes], que são menos que elas. */
    private class Bloqueio(val grupo: List<Int>, val opcoes: List<Int>) : Emparelhamento

    /** Algoritmo de Kuhn (caminhos aumentantes). Quando falha, devolve o conjunto que viola a regra de Hall. */
    private fun emparelhar(opcoes: Array<List<Int>>, ordem: List<Int> = opcoes.indices.toList()): Emparelhamento {
        val n = opcoes.size
        val donoDe = IntArray(n) { -1 }

        fun aumentar(u: Int, visitado: BooleanArray): Boolean {
            for (v in opcoes[u]) {
                if (visitado[v]) continue
                visitado[v] = true
                if (donoDe[v] == -1 || aumentar(donoDe[v], visitado)) {
                    donoDe[v] = u
                    return true
                }
            }
            return false
        }

        for (u in ordem) {
            val visitado = BooleanArray(n)
            if (!aumentar(u, visitado)) {
                val alcancados = (0 until n).filter { visitado[it] }
                return Bloqueio(grupo = listOf(u) + alcancados.map { donoDe[it] }, opcoes = alcancados)
            }
        }
        val destinos = IntArray(n)
        for (v in 0 until n) destinos[donoDe[v]] = v
        return Completo(destinos)
    }

    private companion object {
        const val TENTATIVAS_PADRAO = 5_000
    }
}
