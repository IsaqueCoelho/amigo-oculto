package com.cdi.amigooculto.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Duration
import java.time.Instant

class NomesTest {
    @Test
    fun `limpa espacos`() = assertEquals("Ana Paula", Nomes.limpar("  Ana   Paula "))

    @Test
    fun `chave ignora acento e maiusculas`() = assertEquals(Nomes.chave("joão"), Nomes.chave(" JOAO "))

    @Test
    fun `junta nomes em portugues`() {
        assertEquals("", Nomes.juntar(emptyList()))
        assertEquals("Ana", Nomes.juntar(listOf("Ana")))
        assertEquals("Ana e Bia", Nomes.juntar(listOf("Ana", "Bia")))
        assertEquals("Ana, Bia e Caio", Nomes.juntar(listOf("Ana", "Bia", "Caio")))
    }
}

class RascunhoGrupoTest {

    private fun RascunhoGrupo.ok(r: (RascunhoGrupo) -> ResultadoEdicao): RascunhoGrupo =
        (r(this) as ResultadoEdicao.Ok).rascunho

    private val base = RascunhoGrupo()
        .ok { it.adicionarParticipante("a", "Ana") }
        .ok { it.adicionarParticipante("b", "Bia") }
        .ok { it.adicionarParticipante("c", "Caio") }

    @Test
    fun `adiciona participante com nome limpo`() {
        val r = RascunhoGrupo().ok { it.adicionarParticipante("x", "  Ana   Paula ") }
        assertEquals(listOf(Participante("x", "Ana Paula")), r.participantes)
    }

    @Test
    fun `recusa nome vazio, longo e repetido`() {
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.NOME_VAZIO), base.adicionarParticipante("d", "   "))
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.NOME_MUITO_LONGO), base.adicionarParticipante("d", "a".repeat(41)))
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.NOME_REPETIDO), base.adicionarParticipante("d", "ána"))
    }

    @Test
    fun `respeita o limite de participantes`() {
        var r = RascunhoGrupo()
        repeat(RegrasGrupo.MAX_PARTICIPANTES) { r = r.ok { atual -> atual.adicionarParticipante("p$it", "Pessoa $it") } }
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.LIMITE_PARTICIPANTES), r.adicionarParticipante("x", "Mais um"))
    }

    @Test
    fun `renomeia mantendo o id e permite manter o proprio nome`() {
        val r = base.ok { it.renomearParticipante("a", "ANA") }
        assertEquals(Participante("a", "ANA"), r.participantes.first())
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.NOME_REPETIDO), base.renomearParticipante("a", "bia"))
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.PARTICIPANTE_INEXISTENTE), base.renomearParticipante("z", "Zé"))
    }

    @Test
    fun `restricao nos dois sentidos cria duas e aparece como mutua`() {
        val r = base.ok { it.adicionarRestricao("a", "b", nosDoisSentidos = true) }
        assertEquals(setOf(Restricao("a", "b"), Restricao("b", "a")), r.restricoes.toSet())
        assertEquals(listOf(RestricaoExibida("a", "b", mutua = true)), r.restricoesExibidas())
    }

    @Test
    fun `restricao de um sentido so`() {
        val r = base.ok { it.adicionarRestricao("a", "b", nosDoisSentidos = false) }
        assertEquals(listOf(RestricaoExibida("a", "b", mutua = false)), r.restricoesExibidas())
    }

    @Test
    fun `recusa restricao consigo, repetida e com desconhecido`() {
        val r = base.ok { it.adicionarRestricao("a", "b", nosDoisSentidos = true) }
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.RESTRICAO_CONSIGO_MESMO), r.adicionarRestricao("a", "a", false))
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.RESTRICAO_REPETIDA), r.adicionarRestricao("b", "a", true))
        assertEquals(ResultadoEdicao.Erro(ErroEdicao.PARTICIPANTE_INEXISTENTE), r.adicionarRestricao("a", "z", false))
    }

    @Test
    fun `completar o outro sentido vira mutua`() {
        val r = base.ok { it.adicionarRestricao("a", "b", false) }.ok { it.adicionarRestricao("b", "a", true) }
        assertEquals(2, r.restricoes.size)
        assertEquals(listOf(RestricaoExibida("a", "b", mutua = true)), r.restricoesExibidas())
    }

    @Test
    fun `remover restricao mutua remove os dois sentidos`() {
        val r = base.ok { it.adicionarRestricao("a", "b", true) }.ok { it.adicionarRestricao("c", "a", false) }
        val sem = r.removerRestricao(RestricaoExibida("a", "b", mutua = true))
        assertEquals(listOf(Restricao("c", "a")), sem.restricoes)
    }

    @Test
    fun `remover participante remove as restricoes dele`() {
        val r = base.ok { it.adicionarRestricao("a", "b", true) }.ok { it.adicionarRestricao("c", "b", false) }
        val sem = r.removerParticipante("b")
        assertEquals(listOf("a", "c"), sem.participantes.map { it.id })
        assertTrue(sem.restricoes.isEmpty())
    }
}

class GrupoTest {
    private val agora = Instant.parse("2026-12-01T10:00:00Z")
    private val participantes = listOf(Participante("a", "Ana"), Participante("b", "Bia"), Participante("c", "Caio"))
    private val sorteado = Grupo(
        id = "g",
        nome = "Família",
        criadoEm = agora,
        participantes = participantes,
        sorteio = Sorteio(mapOf("a" to "b", "b" to "c", "c" to "a"), agora),
    )

    @Test
    fun `renomear e mudar detalhes mantem o sorteio`() {
        val rascunho = RascunhoGrupo(participantes.map { if (it.id == "a") it.copy(nome = "Aninha") else it })
        val editado = sorteado.editado("  Família  2026 ", DetalhesTroca(local = "Praia"), rascunho)
        assertEquals("Família 2026", editado.nome)
        assertEquals(sorteado.sorteio, editado.sorteio)
    }

    @Test
    fun `mudar participantes ou restricoes apaga o sorteio`() {
        val semCaio = RascunhoGrupo(participantes.dropLast(1))
        assertTrue(sorteado.alteracaoInvalidaSorteio(semCaio))
        assertNull(sorteado.editado("Família", DetalhesTroca(), semCaio).sorteio)

        val comRestricao = RascunhoGrupo(participantes, listOf(Restricao("a", "b")))
        assertNull(sorteado.editado("Família", DetalhesTroca(), comRestricao).sorteio)
    }

    @Test
    fun `sem sorteio nada e invalidado`() {
        assertFalse(sorteado.copy(sorteio = null).alteracaoInvalidaSorteio(RascunhoGrupo()))
    }

    @Test
    fun `revelacao e pin mudam a situacao`() {
        val s = sorteado.sorteio!!
        assertEquals(SituacaoRevelacao.NAO_VIU, s.situacao("a"))
        val visto = s.comRevelacao("a", agora)
        assertEquals(SituacaoRevelacao.VIU_SEM_PIN, visto.situacao("a"))
        assertEquals(1, visto.quantosViram())
        val comPin = visto.comPin("a", ProtetorPin.proteger("1234"))
        assertEquals(SituacaoRevelacao.VIU_COM_PIN, comPin.situacao("a"))
        assertEquals("registrar de novo não apaga o PIN", comPin, comPin.comRevelacao("a", agora.plusSeconds(5)))
        assertEquals("PIN só para quem já viu", visto, visto.comPin("b", ProtetorPin.proteger("1234")))
    }
}

class DinheiroTest {
    @Test
    fun `le formatos comuns`() {
        assertEquals(5000L, Dinheiro.lerReais("50"))
        assertEquals(5050L, Dinheiro.lerReais("50,5"))
        assertEquals(5005L, Dinheiro.lerReais("50,05"))
        assertEquals(125000L, Dinheiro.lerReais("1.250,00"))
        assertEquals(8000L, Dinheiro.lerReais("R$ 80"))
        assertEquals(123456L, Dinheiro.lerReais("1234,56"))
    }

    @Test
    fun `recusa invalidos`() {
        listOf("", "abc", "0", "0,00", "-5", "1,234", "12.34", "1.2345", "50,", "9999999999").forEach {
            assertNull("deveria recusar '$it'", Dinheiro.lerReais(it))
        }
    }

    @Test
    fun `formata para edicao e volta`() {
        assertEquals("50,00", Dinheiro.paraEdicao(5000))
        assertEquals("1234,05", Dinheiro.paraEdicao(123405))
        assertEquals(123405L, Dinheiro.lerReais(Dinheiro.paraEdicao(123405)))
    }
}

class PinTest {
    @Test
    fun `valida formato`() {
        assertTrue(ProtetorPin.valido("0123"))
        listOf("", "123", "12345", "12a4", "١٢٣٤").forEach { assertFalse(it, ProtetorPin.valido(it)) }
    }

    @Test
    fun `protege e confere`() {
        val protegido = ProtetorPin.proteger("4321")
        assertFalse("não guarda o PIN em claro", protegido.hash.contains("4321"))
        assertTrue(ProtetorPin.confere("4321", protegido))
        assertFalse(ProtetorPin.confere("1234", protegido))
        assertFalse(ProtetorPin.confere("abc", protegido))
    }

    @Test
    fun `sal diferente gera hash diferente`() {
        assertTrue(ProtetorPin.proteger("1111").hash != ProtetorPin.proteger("1111").hash)
    }

    @Test
    fun `bloqueia depois de cinco erros e libera depois da espera`() {
        val t0 = Instant.parse("2026-12-01T10:00:00Z")
        var c = ControleTentativas()
        repeat(4) { c = c.comErro(t0) }
        assertFalse(c.bloqueado(t0))
        assertEquals(1, c.tentativasRestantes())
        c = c.comErro(t0)
        assertTrue(c.bloqueado(t0))
        assertEquals(30, c.segundosRestantes(t0))
        assertEquals(1, c.segundosRestantes(t0.plus(Duration.ofMillis(29_500))))
        assertFalse(c.bloqueado(t0.plusSeconds(30)))
        assertEquals(0, c.segundosRestantes(t0.plusSeconds(31)))
        assertEquals(5, c.tentativasRestantes())
    }
}
