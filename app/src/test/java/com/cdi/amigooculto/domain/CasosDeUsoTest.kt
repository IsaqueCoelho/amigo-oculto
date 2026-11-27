package com.cdi.amigooculto.domain

import com.cdi.amigooculto.testutil.FakeGrupoRepositorio
import com.cdi.amigooculto.testutil.INSTANTE_TESTE
import com.cdi.amigooculto.testutil.RelogioTeste
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CasosDeUsoTest {
    private val pessoas = listOf(Participante("a", "Ana"), Participante("b", "Bia"), Participante("c", "Caio"))
    private val grupo = Grupo("g", "Família", INSTANTE_TESTE, participantes = pessoas)
    private val relogio = RelogioTeste()

    @Test
    fun `sortear grava o resultado`() = runTest {
        val repo = FakeGrupoRepositorio(grupo)
        val resultado = RealizarSorteio(repo, SorteadorProvider.criar(), relogio) { 10L }("g")
        assertTrue(resultado is ResultadoSorteio.Sucesso)
        val sorteio = repo.grupo("g")!!.sorteio
        assertNotNull(sorteio)
        assertEquals((resultado as ResultadoSorteio.Sucesso).pares, sorteio!!.pares)
        assertEquals(INSTANTE_TESTE, sorteio.realizadoEm)
    }

    @Test
    fun `refazer sorteio zera as revelacoes`() = runTest {
        val antigo = Sorteio(mapOf("a" to "b", "b" to "c", "c" to "a"), INSTANTE_TESTE, mapOf("a" to Revelacao(INSTANTE_TESTE)))
        val repo = FakeGrupoRepositorio(grupo.copy(sorteio = antigo))
        RealizarSorteio(repo, SorteadorProvider.criar(), relogio) { 3L }("g")
        assertTrue(repo.grupo("g")!!.sorteio!!.revelacoes.isEmpty())
    }

    @Test
    fun `falha nao grava nada`() = runTest {
        val repo = FakeGrupoRepositorio(grupo.copy(participantes = pessoas.take(2)))
        val resultado = RealizarSorteio(repo, SorteadorProvider.criar(), relogio) { 1L }("g")
        assertTrue(resultado is ResultadoSorteio.Falha)
        assertNull(repo.grupo("g")!!.sorteio)
    }

    @Test
    fun `grupo inexistente falha com mensagem`() = runTest {
        val resultado = RealizarSorteio(FakeGrupoRepositorio(), SorteadorProvider.criar(), relogio) { 1L }("x")
        assertEquals(ResultadoSorteio.Falha("Este grupo não existe mais."), resultado)
    }

    @Test
    fun `registra revelacao e pin`() = runTest {
        val sorteio = Sorteio(mapOf("a" to "b", "b" to "c", "c" to "a"), INSTANTE_TESTE)
        val repo = FakeGrupoRepositorio(grupo.copy(sorteio = sorteio))
        val registrar = RegistrarRevelacao(repo, relogio)
        registrar.marcarVisto("g", "a")
        assertEquals(SituacaoRevelacao.VIU_SEM_PIN, repo.grupo("g")!!.sorteio!!.situacao("a"))
        registrar.definirPin("g", "a", "2580")
        val revelacao = repo.grupo("g")!!.sorteio!!.revelacoes.getValue("a")
        assertTrue(ProtetorPin.confere("2580", revelacao.pin!!))
    }
}
