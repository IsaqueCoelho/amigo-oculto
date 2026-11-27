package com.cdi.amigooculto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue

/** Apoio dos testes do Sorteador. Só nomes fictícios; o id é o nome em minúsculas. */
internal fun pessoa(nome: String) = Participante(id = nome.lowercase(), nome = nome)

internal fun pessoas(vararg nomes: String): List<Participante> = nomes.map(::pessoa)

/** "[quem] não pode tirar" cada um de [alvos], todos por nome. */
internal fun naoPodeTirar(quem: String, vararg alvos: String): List<Restricao> =
    alvos.map { Restricao(quem.lowercase(), it.lowercase()) }

/** Atribuição válida: bijeção sobre os ids, ninguém tira a si, ninguém tira um restrito. */
internal fun assertSucessoValido(
    participantes: List<Participante>,
    restricoes: List<Restricao>,
    resultado: ResultadoSorteio,
) {
    assertTrue("esperava Sucesso e veio uma Falha", resultado is ResultadoSorteio.Sucesso)
    val pares = (resultado as ResultadoSorteio.Sucesso).pares
    val ids = participantes.map { it.id }.toSet()
    assertEquals(ids, pares.keys)
    assertEquals(ids, pares.values.toSet())
    pares.forEach { (quem, tirado) ->
        assertTrue("alguém tirou a si mesmo", quem != tirado)
        assertTrue("alguém tirou um restrito", Restricao(quem, tirado) !in restricoes)
    }
}

/** O texto da Falha, ou falha o teste se veio Sucesso. */
internal fun motivoDe(resultado: ResultadoSorteio): String {
    assertTrue("esperava Falha e veio um Sucesso", resultado is ResultadoSorteio.Falha)
    return (resultado as ResultadoSorteio.Falha).motivo
}

/** `n` pessoas em fila; cada uma só pode tirar as [opcoes] seguintes da fila, as demais viram restrições. */
internal fun circulante(n: Int, opcoes: Int): Pair<List<Participante>, List<Restricao>> {
    val grupo = (0 until n).map { Participante("p%02d".format(it), "Pessoa $it") }
    val restricoes = grupo.indices.flatMap { i ->
        (opcoes + 1 until n).map { passo -> Restricao(grupo[i].id, grupo[(i + passo) % n].id) }
    }
    return grupo to restricoes
}
