package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

/** As duplas que não se tiram (RN2, tela 5): marcar, desmarcar e como as restrições viram duplas. */
class DuplasTest {
    private val lista = participantes("Ana", "Beto", "Carla Souza", "Davi")
    private val repositorio = GrupoRepositoryFalso(listOf(grupoCompleto(participantes = lista)))
    private val relogio = RelogioFalso()
    private val marcar = MarcarDupla(repositorio, relogio)
    private val desmarcar = DesmarcarDupla(repositorio, relogio)

    private val restricoes: List<Restricao>
        get() = repositorio.completo("g1")!!.restricoes

    private fun nomesDeDuplas(restricoes: List<Restricao>): List<String> =
        duplasDe(restricoes, lista).map { "${it.primeira.nome} e ${it.segunda.nome}" }

    private fun nomesDasDuplas(): List<String> = nomesDeDuplas(restricoes)

    // --- MarcarDupla ---

    @Test
    fun marcar_grava_exatamente_as_duas_restricoes_e_atualiza_a_data() = runTest {
        relogio.avancar()

        marcar("g1", "p1", "p2").valor()

        assertEquals(listOf(Restricao("p1", "p2"), Restricao("p2", "p1")), restricoes)
        assertEquals(relogio.agora, repositorio.completo("g1")!!.atualizadoEm)
        assertEquals(1, repositorio.chamadasDeAlterar)
        assertEquals("as duas restrições numa só gravação", 1, repositorio.gravacoes)
    }

    @Test
    fun marcar_e_idempotente_em_qualquer_ordem() = runTest {
        marcar("g1", "p1", "p2").valor()
        val depoisDaPrimeira = repositorio.completo("g1")

        marcar("g1", "p1", "p2").valor()
        marcar("g1", "p2", "p1").valor()

        assertEquals(depoisDaPrimeira, repositorio.completo("g1"))
        assertEquals(2, restricoes.size)
    }

    @Test
    fun marcar_completa_a_dupla_que_so_tinha_um_sentido() = runTest {
        repositorio.substituir(grupoCompleto(participantes = lista, restricoes = listOf(Restricao("p2", "p1"))))

        marcar("g1", "p1", "p2").valor()

        assertEquals(listOf(Restricao("p2", "p1"), Restricao("p1", "p2")), restricoes)
        assertEquals(listOf("Ana e Beto"), nomesDasDuplas())
    }

    @Test
    fun marcar_a_mesma_pessoa_e_recusado_sem_gravar() = runTest {
        assertEquals(ErroGrupo.DuplaInvalida, marcar("g1", "p1", "p1").erro())

        assertEquals(emptyList<Restricao>(), restricoes)
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun marcar_com_id_desconhecido_e_nao_encontrado_sem_gravar() = runTest {
        assertEquals(ErroGrupo.NaoEncontrado, marcar("g1", "p1", "fantasma").erro())
        assertEquals(ErroGrupo.NaoEncontrado, marcar("g1", "fantasma", "p1").erro())
        assertEquals(ErroGrupo.NaoEncontrado, marcar("nao-existe", "p1", "p2").erro())

        assertEquals(emptyList<Restricao>(), restricoes)
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun marcar_depois_do_sorteio_da_GrupoJaSorteado_e_nao_muda_nada() = runTest {
        repositorio.substituir(grupoCompleto(participantes = lista, sorteio = sorteioDeTeste(lista)))
        val antes = repositorio.completo("g1")

        assertEquals(ErroGrupo.GrupoJaSorteado, marcar("g1", "p1", "p2").erro())
        assertEquals(ErroGrupo.GrupoJaSorteado, desmarcar("g1", "p1", "p2").erro())

        assertEquals(antes, repositorio.completo("g1"))
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun marcar_com_falha_ao_gravar_devolve_FalhaAoSalvar_e_nao_deixa_meia_dupla() = runTest {
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, marcar("g1", "p1", "p2").erro())

        assertEquals(emptyList<Restricao>(), restricoes)
    }

    // --- DesmarcarDupla ---

    @Test
    fun desmarcar_tira_as_duas_restricoes_e_deixa_as_outras_duplas() = runTest {
        marcar("g1", "p1", "p2").valor()
        marcar("g1", "p3", "p4").valor()

        desmarcar("g1", "p2", "p1").valor()

        assertEquals(listOf(Restricao("p3", "p4"), Restricao("p4", "p3")), restricoes)
        assertEquals(listOf("Carla Souza e Davi"), nomesDasDuplas())
    }

    @Test
    fun desmarcar_o_que_nao_esta_marcado_da_certo_e_nao_grava_diferenca() = runTest {
        marcar("g1", "p1", "p2").valor()
        val antes = repositorio.completo("g1")

        desmarcar("g1", "p3", "p4").valor()

        assertEquals(antes, repositorio.completo("g1"))
    }

    @Test
    fun desmarcar_tira_a_sobra_que_cita_quem_nao_esta_mais_no_grupo() = runTest {
        repositorio.substituir(
            grupoCompleto(participantes = lista, restricoes = listOf(Restricao("p1", "x9"), Restricao("x9", "p1"))),
        )

        desmarcar("g1", "p1", "x9").valor()

        assertEquals(emptyList<Restricao>(), restricoes)
    }

    @Test
    fun desmarcar_e_marcar_de_novo_devolve_a_dupla() = runTest {
        marcar("g1", "p1", "p2").valor()
        desmarcar("g1", "p1", "p2").valor()
        assertEquals(emptyList<String>(), nomesDasDuplas())

        marcar("g1", "p1", "p2").valor()

        assertEquals(listOf("Ana e Beto"), nomesDasDuplas())
    }

    // --- duplasDe ---

    @Test
    fun duplas_vem_com_os_nomes_de_A_a_Z_dentro_da_dupla() {
        val gente = listOf(Participante("a", "Zé"), Participante("b", "Álvaro"), Participante("c", "Beto"))
        val duplas = duplasDe(listOf(Restricao("a", "b"), Restricao("b", "a")), gente)

        assertEquals(listOf(Dupla(Participante("b", "Álvaro"), Participante("a", "Zé"))), duplas)
    }

    @Test
    fun duplas_ordenam_pela_inclusao_mais_recente_primeiro() {
        val restricoes = listOf(
            Restricao("p1", "p2"),
            Restricao("p2", "p1"),
            Restricao("p3", "p4"),
            Restricao("p4", "p3"),
            Restricao("p1", "p3"),
            Restricao("p3", "p1"),
        )

        val nomes = nomesDeDuplas(restricoes)

        assertEquals(listOf("Ana e Carla Souza", "Carla Souza e Davi", "Ana e Beto"), nomes)
    }

    @Test
    fun duplas_ignoram_restricao_so_de_um_sentido_auto_restricao_e_id_desconhecido() {
        val restricoes = listOf(
            Restricao("p1", "p2"),
            Restricao("p3", "p3"),
            Restricao("p1", "x9"),
            Restricao("x9", "p1"),
            Restricao("p3", "p4"),
            Restricao("p4", "p3"),
        )

        assertEquals(listOf("Carla Souza e Davi"), nomesDeDuplas(restricoes))
    }

    @Test
    fun dupla_sabe_quem_e_o_parceiro() {
        val dupla = duplaDe(Participante("p2", "Beto"), Participante("p1", "Ana"))

        assertEquals(Participante("p2", "Beto"), dupla.parceiroDe("p1"))
        assertEquals(Participante("p1", "Ana"), dupla.parceiroDe("p2"))
        assertEquals(null, dupla.parceiroDe("p3"))
        assertEquals(setOf("p1", "p2"), dupla.ids)
        assertTrue(dupla.contem("p1"))
        assertFalse(dupla.contem("p3"))
    }

    @Test
    fun ordem_alfabetica_ignora_caixa_e_acento_e_desempata_pelo_id() {
        val gente = listOf(
            Participante("3", "zé"),
            Participante("2", "Álvaro"),
            Participante("1", "alvaro"),
            Participante("4", "Beto"),
        )

        assertEquals(listOf("alvaro", "Álvaro", "Beto", "zé"), emOrdemAlfabetica(gente).map { it.nome })
    }
}
