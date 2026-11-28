package com.cdi.amigooculto.feature.grupo.domain

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

/** S1 (criar), RN11 e S15 (excluir, "Apagar grupo") e as leituras do repositório. */
class CriarEExcluirGrupoTest {
    private val repositorio = GrupoRepositoryFalso()
    private val relogio = RelogioFalso(agora = 3_000L)
    private val criar = CriarGrupo(repositorio, GeradorDeIdSequencial("grupo"), relogio)
    private val excluir = ExcluirGrupo(repositorio)
    private val observarGrupos = ObservarGrupos(repositorio)
    private val observarGrupo = ObservarGrupo(repositorio)

    @Test
    fun cria_um_grupo_vazio_com_nome_limpo_id_da_porta_e_as_datas_do_relogio() = runTest {
        val id = criar("  Família​   2026 ").valor()

        assertEquals("grupo-1", id)
        val grupo = repositorio.completo(id)!!
        assertEquals("Família 2026", grupo.nome)
        assertEquals(3_000L, grupo.criadoEm)
        assertEquals(3_000L, grupo.atualizadoEm)
        assertEquals(emptyList<Any>(), grupo.participantes)
        assertEquals(emptyList<Any>(), grupo.restricoes)
        assertNull(grupo.sorteio)
        assertEquals(Situacao.Montando, grupo.paraLeitura().situacao)
    }

    @Test
    fun nome_vazio_nao_cria_nada() = runTest {
        for (vazio in listOf("", "   ", "​‮")) {
            assertEquals(ErroGrupo.NomeVazio, criar(vazio).erro())
        }
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun nome_de_grupo_acima_de_quarenta_e_cortado_e_o_mesmo_nome_pode_se_repetir_entre_grupos() = runTest {
        val primeiro = criar("a".repeat(80)).valor()
        val segundo = criar("a".repeat(80)).valor()

        assertEquals("a".repeat(TAMANHO_MAXIMO_DO_NOME), repositorio.completo(primeiro)!!.nome)
        assertEquals(2, observarGrupos().first().size)
        assertEquals("grupo-2", segundo)
    }

    @Test
    fun falha_ao_gravar_devolve_FalhaAoSalvar() = runTest {
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, criar("Firma").erro())
    }

    @Test
    fun as_leituras_devolvem_o_modelo_de_leitura() = runTest {
        val id = criar("Firma").valor()

        assertEquals(listOf(repositorio.completo(id)!!.paraLeitura()), observarGrupos().first())
        assertEquals(repositorio.completo(id)!!.paraLeitura(), observarGrupo(id).first())
        assertNull(observarGrupo("nao-existe").first())
    }

    @Test
    fun excluir_apaga_o_grupo_com_o_sorteio_dentro() = runTest {
        val lista = participantes("Ana", "Beto", "Carla Souza")
        repositorio.substituir(grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista)))

        assertEquals(ResultadoGrupo.Ok(Unit), excluir("g1"))

        assertNull(repositorio.completo("g1"))
        assertEquals(emptyList<Grupo>(), observarGrupos().first())
        assertNull(observarGrupo("g1").first())
    }

    @Test
    fun excluir_o_que_nao_existe_tambem_da_certo_e_so_apaga_o_pedido() = runTest {
        repositorio.substituir(grupoCompleto(id = "g1"))
        repositorio.substituir(grupoCompleto(id = "g2"))

        assertEquals(ResultadoGrupo.Ok(Unit), excluir("nao-existe"))
        assertEquals(ResultadoGrupo.Ok(Unit), excluir("g1"))

        assertEquals(listOf("g2"), observarGrupos().first().map { it.id })
    }

    @Test
    fun excluir_leva_junto_as_credenciais_de_pin_e_as_tentativas_do_sorteio() = runTest {
        val lista = participantes("Ana", "Beto", "Carla Souza")
        val sorteio = sorteioDeTeste(lista, revelados = setOf("p1")).copy(
            credenciais = mapOf("p1" to CredencialPin(ByteArray(32) { 1 }, ByteArray(16) { 2 }, iteracoes = 600_000)),
            tentativas = mapOf("p1" to TentativasPin(erros = 2, ultimoErro = MarcaMonotonica(boot = 3, ms = 99L))),
        )
        repositorio.substituir(grupoCompleto(id = "g1", participantes = lista, sorteio = sorteio))
        repositorio.substituir(grupoCompleto(id = "g2", nome = "Firma"))

        assertEquals(ResultadoGrupo.Ok(Unit), excluir("g1"))

        assertNull("o grupo, o sorteio, as credenciais e as tentativas sumiram", repositorio.completo("g1"))
        assertNull(observarGrupo("g1").first())
        assertEquals(listOf("g2"), observarGrupos().first().map { it.id })
    }

    @Test
    fun excluir_com_falha_ao_gravar_devolve_o_erro_e_deixa_o_grupo_como_estava() = runTest {
        repositorio.substituir(grupoCompleto(id = "g1"))
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, excluir("g1").erro())

        assertEquals(listOf("g1"), observarGrupos().first().map { it.id })
    }
}
