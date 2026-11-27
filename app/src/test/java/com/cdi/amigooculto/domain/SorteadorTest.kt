package com.cdi.amigooculto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test

class SorteadorTest {

    private val sorteador = SorteadorProvider.criar()

    private fun pessoas(vararg nomes: String) = nomes.mapIndexed { i, nome -> Participante("p$i", nome) }

    private fun sucesso(resultado: ResultadoSorteio): Map<String, String> = when (resultado) {
        is ResultadoSorteio.Sucesso -> resultado.pares
        is ResultadoSorteio.Falha -> fail("Esperava sucesso, veio falha: ${resultado.motivo}") as Nothing
    }

    private fun falha(resultado: ResultadoSorteio): String = when (resultado) {
        is ResultadoSorteio.Falha -> resultado.motivo
        is ResultadoSorteio.Sucesso -> fail("Esperava falha, veio ${resultado.pares}") as Nothing
    }

    private fun assertValido(participantes: List<Participante>, restricoes: List<Restricao>, pares: Map<String, String>) {
        val ids = participantes.map { it.id }.toSet()
        assertEquals("todos tiram alguém", ids, pares.keys)
        assertEquals("todos são tirados uma vez", ids, pares.values.toSet())
        pares.forEach { (quem, tirado) -> assertNotEquals("ninguém tira a si mesmo", quem, tirado) }
        restricoes.forEach { assertNotEquals("restrição respeitada: $it", it.naoPodeTirar, pares[it.quem]) }
    }

    @Test
    fun `provider devolve a implementacao`() {
        assertTrue(sorteador is SorteadorPadrao)
    }

    @Test
    fun `sorteio simples e valido para varios seeds`() {
        val grupo = pessoas("Ana", "Bia", "Caio", "Dani", "Edu")
        repeat(200) { seed -> assertValido(grupo, emptyList(), sucesso(sorteador.sortear(grupo, emptyList(), seed.toLong()))) }
    }

    @Test
    fun `tres participantes funciona`() {
        val grupo = pessoas("Ana", "Bia", "Caio")
        assertValido(grupo, emptyList(), sucesso(sorteador.sortear(grupo, emptyList(), 42)))
    }

    @Test
    fun `mesmo seed e mesma entrada dao o mesmo resultado`() {
        val grupo = pessoas("Ana", "Bia", "Caio", "Dani", "Edu", "Fábio")
        val restricoes = listOf(Restricao("p0", "p1"), Restricao("p1", "p0"))
        val primeiro = sorteador.sortear(grupo, restricoes, 1234)
        repeat(5) { assertEquals(primeiro, SorteadorProvider.criar().sortear(grupo, restricoes, 1234)) }
    }

    @Test
    fun `seeds diferentes produzem resultados diferentes`() {
        val grupo = pessoas("Ana", "Bia", "Caio", "Dani", "Edu", "Fábio")
        val resultados = (0L until 50L).map { sucesso(sorteador.sortear(grupo, emptyList(), it)) }.toSet()
        assertTrue("esperava variedade, veio ${resultados.size}", resultados.size > 10)
    }

    @Test
    fun `distribuicao e aproximadamente uniforme`() {
        // Com 4 pessoas sem restrições há 9 combinações válidas (desarranjos de 4).
        val grupo = pessoas("Ana", "Bia", "Caio", "Dani")
        val contagem = (0L until 9_000L).groupingBy { sucesso(sorteador.sortear(grupo, emptyList(), it)) }.eachCount()
        assertEquals(9, contagem.size)
        contagem.values.forEach { assertTrue("contagem fora do esperado: $it", it in 800..1200) }
    }

    @Test
    fun `respeita restricoes de casal`() {
        val grupo = pessoas("Ana", "Bia", "Caio", "Dani")
        val restricoes = listOf(Restricao("p0", "p1"), Restricao("p1", "p0"), Restricao("p2", "p3"), Restricao("p3", "p2"))
        repeat(100) { assertValido(grupo, restricoes, sucesso(sorteador.sortear(grupo, restricoes, it.toLong()))) }
    }

    @Test
    fun `restricoes pesadas usam o caminho de emparelhamento e continuam validas`() {
        // Cada pessoa só pode tirar a seguinte: existe exatamente um sorteio válido.
        val grupo = (0 until 12).map { Participante("p$it", "Pessoa $it") }
        val restricoes = grupo.indices.flatMap { i ->
            grupo.indices.filter { j -> j != i && j != (i + 1) % grupo.size }.map { j -> Restricao("p$i", "p$j") }
        }
        val pares = sucesso(SorteadorPadrao(tentativasAleatorias = 1).sortear(grupo, restricoes, 7))
        assertValido(grupo, restricoes, pares)
        grupo.indices.forEach { assertEquals("p${(it + 1) % grupo.size}", pares["p$it"]) }
    }

    @Test
    fun `grupo grande funciona`() {
        val grupo = (0 until 100).map { Participante("p$it", "Pessoa $it") }
        val restricoes = (0 until 100 step 2).flatMap { listOf(Restricao("p$it", "p${it + 1}"), Restricao("p${it + 1}", "p$it")) }
        assertValido(grupo, restricoes, sucesso(sorteador.sortear(grupo, restricoes, 99)))
    }

    @Test
    fun `menos de tres participantes falha`() {
        assertTrue(falha(sorteador.sortear(pessoas("Ana", "Bia"), emptyList(), 1)).contains("pelo menos 3"))
        assertTrue(falha(sorteador.sortear(emptyList(), emptyList(), 1)).contains("pelo menos 3"))
    }

    @Test
    fun `nomes repetidos ignorando acento e maiusculas falham`() {
        val motivo = falha(sorteador.sortear(pessoas("José", "Bia", "jose "), emptyList(), 1))
        assertTrue(motivo, motivo.contains("José"))
    }

    @Test
    fun `nome vazio falha`() {
        assertTrue(falha(sorteador.sortear(pessoas("Ana", "  ", "Caio"), emptyList(), 1)).contains("nome"))
    }

    @Test
    fun `ids repetidos falham`() {
        val grupo = listOf(Participante("a", "Ana"), Participante("a", "Bia"), Participante("c", "Caio"))
        assertTrue(falha(sorteador.sortear(grupo, emptyList(), 1)).contains("repetidos"))
    }

    @Test
    fun `restricao com pessoa de fora falha`() {
        val motivo = falha(sorteador.sortear(pessoas("Ana", "Bia", "Caio"), listOf(Restricao("p0", "x")), 1))
        assertTrue(motivo.contains("não está no grupo"))
    }

    @Test
    fun `restricao consigo mesmo e ignorada`() {
        val grupo = pessoas("Ana", "Bia", "Caio")
        assertValido(grupo, emptyList(), sucesso(sorteador.sortear(grupo, listOf(Restricao("p0", "p0")), 3)))
    }

    @Test
    fun `pessoa sem opcoes e apontada na mensagem`() {
        val grupo = pessoas("Ana", "Bia", "Caio")
        val motivo = falha(sorteador.sortear(grupo, listOf(Restricao("p0", "p1"), Restricao("p0", "p2")), 1))
        assertEquals("Ana não pode tirar ninguém. Remova alguma restrição de Ana e tente de novo.", motivo)
    }

    @Test
    fun `pessoa que ninguem pode tirar e apontada na mensagem`() {
        val grupo = pessoas("Ana", "Bia", "Caio")
        val motivo = falha(sorteador.sortear(grupo, listOf(Restricao("p0", "p2"), Restricao("p1", "p2")), 1))
        assertEquals("Ninguém pode tirar Caio. Remova alguma restrição que envolva Caio e tente de novo.", motivo)
    }

    @Test
    fun `casal em grupo de tres explica o bloqueio`() {
        val grupo = pessoas("Ana", "Bia", "Caio")
        val motivo = falha(sorteador.sortear(grupo, listOf(Restricao("p0", "p1"), Restricao("p1", "p0")), 1))
        assertEquals(
            "Não dá para sortear: Ana e Bia só podem tirar Caio, e cada pessoa só pode ser tirada uma vez. " +
                "Remova alguma restrição e tente de novo.",
            motivo,
        )
    }

    @Test
    fun `bloqueio pelo lado de quem e tirado explica o bloqueio`() {
        // Ana e Bia só podem ser tiradas por Caio.
        val grupo = pessoas("Ana", "Bia", "Caio", "Dani")
        val restricoes = listOf(Restricao("p3", "p0"), Restricao("p3", "p1"), Restricao("p1", "p0"), Restricao("p0", "p1"))
        val motivo = falha(sorteador.sortear(grupo, restricoes, 1))
        assertEquals(
            "Não dá para sortear: só Caio pode tirar Ana e Bia, e cada pessoa tira apenas uma. " +
                "Remova alguma restrição e tente de novo.",
            motivo,
        )
    }

    @Test
    fun `o resultado nao depende de sorteio anterior`() {
        val grupo = pessoas("Ana", "Bia", "Caio", "Dani")
        val a = sorteador.sortear(grupo, emptyList(), 5)
        sorteador.sortear(grupo, emptyList(), 6)
        assertEquals(a, sorteador.sortear(grupo, emptyList(), 5))
    }
}
