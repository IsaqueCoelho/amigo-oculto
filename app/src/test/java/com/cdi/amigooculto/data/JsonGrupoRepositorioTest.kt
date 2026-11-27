package com.cdi.amigooculto.data

import com.cdi.amigooculto.domain.DetalhesTroca
import com.cdi.amigooculto.domain.FalhaArmazenamento
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.PinProtegido
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.Revelacao
import com.cdi.amigooculto.domain.Sorteio
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

class JsonGrupoRepositorioTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private val momento = Instant.ofEpochMilli(1_780_000_000_000)

    private val completo = Grupo(
        id = "g1",
        nome = "Família 2026",
        criadoEm = momento,
        participantes = listOf(Participante("a", "Ana"), Participante("b", "Bia"), Participante("c", "João")),
        restricoes = listOf(Restricao("a", "b"), Restricao("b", "a")),
        detalhes = DetalhesTroca(LocalDate.of(2026, 12, 24), LocalTime.of(20, 30), "Casa da vó", 5000),
        sorteio = Sorteio(
            pares = mapOf("a" to "c", "b" to "a", "c" to "b"),
            realizadoEm = momento,
            revelacoes = mapOf("a" to Revelacao(momento, PinProtegido("sal", "hash")), "b" to Revelacao(momento)),
        ),
    )

    private fun arquivo() = pasta.root.resolve("grupos.json")

    @Test
    fun `sem arquivo comeca vazio`() = runTest {
        val repo = JsonGrupoRepositorio(arquivo(), StandardTestDispatcher(testScheduler))
        assertTrue(repo.observarGrupos().first().isEmpty())
    }

    @Test
    fun `salva e le de volta todos os campos em outra instancia`() = runTest {
        val dispatcher = StandardTestDispatcher(testScheduler)
        JsonGrupoRepositorio(arquivo(), dispatcher).salvar(completo)
        val lido = JsonGrupoRepositorio(arquivo(), dispatcher).observarGrupo("g1").first()
        assertEquals(completo, lido)
        assertFalse("não sobra arquivo temporário", pasta.root.resolve("grupos.json.tmp").exists())
    }

    @Test
    fun `lista do mais novo para o mais antigo`() = runTest {
        val repo = JsonGrupoRepositorio(arquivo(), StandardTestDispatcher(testScheduler))
        repo.salvar(Grupo("velho", "Velho", momento))
        repo.salvar(Grupo("novo", "Novo", momento.plusSeconds(60)))
        assertEquals(listOf("novo", "velho"), repo.observarGrupos().first().map { it.id })
    }

    @Test
    fun `atualizar e excluir`() = runTest {
        val repo = JsonGrupoRepositorio(arquivo(), StandardTestDispatcher(testScheduler))
        repo.salvar(completo)
        val atualizado = repo.atualizar("g1") { it.copy(nome = "Firma") }
        assertEquals("Firma", atualizado?.nome)
        assertNull(repo.atualizar("nao-existe") { it })
        repo.excluir("g1")
        assertNull(repo.observarGrupo("g1").first())
        assertTrue(JsonGrupoRepositorio(arquivo(), StandardTestDispatcher(testScheduler)).observarGrupos().first().isEmpty())
    }

    @Test
    fun `arquivo danificado gera falha e nao e sobrescrito`() = runTest {
        arquivo().writeText("{isso não é json")
        val repo = JsonGrupoRepositorio(arquivo(), StandardTestDispatcher(testScheduler))
        try {
            repo.observarGrupos().first()
            fail("deveria falhar")
        } catch (e: FalhaArmazenamento) {
            assertTrue(e.message!!.contains("danificados"))
        }
        try {
            repo.salvar(completo)
            fail("não deveria gravar por cima de dados ilegíveis")
        } catch (_: FalhaArmazenamento) {
        }
        assertEquals("{isso não é json", arquivo().readText())
    }

    @Test
    fun `campos novos desconhecidos sao ignorados`() = runTest {
        arquivo().writeText("""{"versao":1,"extra":true,"grupos":[{"id":"x","nome":"X","criadoEm":0,"futuro":1}]}""")
        val repo = JsonGrupoRepositorio(arquivo(), StandardTestDispatcher(testScheduler))
        assertEquals("X", repo.observarGrupo("x").first()?.nome)
    }
}
