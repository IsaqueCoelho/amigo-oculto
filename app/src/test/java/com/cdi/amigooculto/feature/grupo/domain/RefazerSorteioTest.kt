package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.SorteadorProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/**
 * TASK-019, E4 (T13, T17, RN9, RN10, D3, D8): refazer o sorteio volta o grupo à montagem numa só `alterar`, apaga
 * pares, seed, revelações, PINs e tentativas, mantém a lista, as duplas e a troca, e deixa o próximo "Sortear" usar
 * seed nova.
 */
class RefazerSorteioTest {
    private val lista = participantes("Ana", "Beto", "Carla Souza", "Davi", "Eva", "Fábio")
    private val dupla = listOf(Restricao("p1", "p2"), Restricao("p2", "p1"))
    private val troca = Troca(LocalDate.of(2031, 12, 20), "Casa da Vó", 5_000L)
    private val credencial = CredencialPin(hash = byteArrayOf(1, 2, 3), sal = byteArrayOf(9, 8, 7), iteracoes = 600_000)

    private val relogio = RelogioFalso(agora = 8_000L)
    private val sorteador = SorteadorFalso()
    private val geradorDeSeed = GeradorDeSeedFixo(seed = 111L)
    private val repositorio = GrupoRepositoryFalso(listOf(grupoCompleto(participantes = lista, restricoes = dupla)))
    private val sortear = SortearGrupo(repositorio, sorteador, geradorDeSeed, relogio)
    private val refazer = RefazerSorteio(repositorio, relogio)

    /** Um sorteio com tudo preenchido: revelados, PIN e tentativas de quem revelou e a vez interrompida. */
    private fun sorteioMontado(revelados: Set<String> = setOf("p1", "p3")) = sorteioDeTeste(lista, seed = 111L).copy(
        revelados = revelados,
        credenciais = mapOf("p1" to credencial),
        tentativas = mapOf("p1" to TentativasPin(erros = 2, ultimoErro = MarcaMonotonica(boot = 3, ms = 99L))),
        vezEmAndamento = VezEmAndamento("p3", jaTocou = true),
    )

    private fun montarGrupoSorteado(selado: SorteioSelado = sorteioMontado()) = repositorio.substituir(
        grupoCompleto(participantes = lista, restricoes = dupla, sorteio = selado, troca = troca),
    )

    private val grupo: GrupoCompleto
        get() = repositorio.completo("g1")!!

    @Test
    fun refazer_num_grupo_ainda_em_montagem_e_recusado_e_nao_grava() = runTest {
        val antes = grupo

        assertEquals(ErroGrupo.GrupoNaoSorteado, refazer("g1").erro())

        assertEquals(antes, grupo)
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun refazer_depois_de_revelacoes_deixa_o_grupo_montando_sem_nenhum_rastro_do_sorteio() = runTest {
        montarGrupoSorteado()
        val gravacoesAntes = repositorio.gravacoes
        val alteracoesAntes = repositorio.chamadasDeAlterar

        assertEquals(ResultadoGrupo.Ok(Unit), refazer("g1"))

        assertNull("sem pares, seed, revelados, credenciais, tentativas nem vez interrompida", grupo.sorteio)
        assertEquals(Situacao.Montando, grupo.paraLeitura().situacao)
        assertEquals("numa só alterar", alteracoesAntes + 1, repositorio.chamadasDeAlterar)
        assertEquals("numa só gravação", gravacoesAntes + 1, repositorio.gravacoes)
    }

    @Test
    fun refazer_avanca_atualizadoEm_e_mantem_o_resto_do_grupo() = runTest {
        montarGrupoSorteado()
        val antes = grupo

        refazer("g1").valor()

        assertEquals(8_000L, grupo.atualizadoEm)
        assertEquals(antes.copy(sorteio = null, atualizadoEm = 8_000L), grupo)
        assertEquals(lista, grupo.participantes)
        assertEquals(dupla, grupo.restricoes)
        assertEquals(troca, grupo.troca)
        assertEquals("Família 2026", grupo.nome)
    }

    @Test
    fun os_tres_casos_do_dialogo_refazem_do_mesmo_jeito() = runTest {
        val casos = listOf(
            setOf<String>(),
            setOf("p1", "p3"),
            lista.map { it.id }.toSet(),
        )
        for (revelados in casos) {
            montarGrupoSorteado(sorteioMontado(revelados))

            assertEquals(ResultadoGrupo.Ok(Unit), refazer("g1"))

            assertNull(grupo.sorteio)
            assertEquals(Situacao.Montando, grupo.paraLeitura().situacao)
        }
    }

    @Test
    fun o_modelo_de_leitura_volta_sem_revelados_e_sem_comPin() = runTest {
        montarGrupoSorteado()
        val antes = grupo.paraLeitura().situacao as Situacao.Sorteado
        assertEquals(setOf("p1"), antes.comPin)
        assertEquals(setOf("p1", "p3"), antes.revelados)

        refazer("g1").valor()

        // Montando não carrega revelados nem comPin: ninguém revelou, nenhuma pessoa tem PIN.
        assertEquals(Situacao.Montando, grupo.paraLeitura().situacao)
        assertNull(grupo.sorteio?.credenciais)
    }

    @Test
    fun sortear_logo_depois_de_refazer_usa_a_seed_nova_e_sela_um_sorteio_zerado() = runTest {
        sortear("g1").valor()
        val primeiro = grupo.sorteio!!
        // O sorteio antigo ganha revelações, PIN e tentativas antes de ser refeito.
        montarGrupoSorteado(sorteioMontado().copy(seed = primeiro.seed, pares = primeiro.pares))
        refazer("g1").valor()
        geradorDeSeed.seed = 222L

        sortear("g1").valor()

        val segundo = grupo.sorteio!!
        assertEquals(111L, primeiro.seed)
        assertEquals(222L, segundo.seed)
        assertNotEquals("a seed do sorteio refeito não repete a do anterior", primeiro.seed, segundo.seed)
        assertEquals(listOf(111L, 222L), sorteador.chamadas.map { it.seed })
        assertEquals(emptySet<String>(), segundo.revelados)
        assertEquals(emptyMap<String, CredencialPin>(), segundo.credenciais)
        assertEquals(emptyMap<String, TentativasPin>(), segundo.tentativas)
        assertNull(segundo.vezEmAndamento)
        assertEquals(8_000L, segundo.realizadoEm)
    }

    @Test
    fun com_o_sorteador_real_o_sorteio_depois_de_refazer_tem_seed_nova_e_pares_novos() = runTest {
        val real = GrupoRepositoryFalso(listOf(grupoCompleto(participantes = lista, restricoes = dupla)))
        val semente = GeradorDeSeedFixo(seed = 1L)
        val sortearDeVerdade = SortearGrupo(real, SorteadorProvider.criar(), semente, relogio)
        val refazerDeVerdade = RefazerSorteio(real, relogio)

        sortearDeVerdade("g1").valor()
        val antes = real.completo("g1")!!.sorteio!!
        refazerDeVerdade("g1").valor()
        semente.seed = 2L
        sortearDeVerdade("g1").valor()
        val depois = real.completo("g1")!!.sorteio!!

        assertNotEquals(antes.seed, depois.seed)
        assertNotEquals("os pares mudam com a seed nova", antes.pares, depois.pares)
        // Os pares novos seguem as regras: ninguém tira a si mesmo nem a sua dupla, e cada um é tirado uma vez.
        assertTrue(depois.pares.all { (quem, tirado) -> quem != tirado })
        assertFalse(depois.pares["p1"] == "p2" || depois.pares["p2"] == "p1")
        assertEquals(lista.map { it.id }.toSet(), depois.pares.values.toSet())
    }

    @Test
    fun refazer_duas_vezes_seguidas_recusa_a_segunda_sem_gravar() = runTest {
        montarGrupoSorteado()

        assertEquals(ResultadoGrupo.Ok(Unit), refazer("g1"))
        val gravacoes = repositorio.gravacoes
        assertEquals(ErroGrupo.GrupoNaoSorteado, refazer("g1").erro())

        assertEquals(gravacoes, repositorio.gravacoes)
    }

    @Test
    fun falha_ao_gravar_deixa_o_sorteio_como_estava() = runTest {
        montarGrupoSorteado()
        val antes = grupo
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, refazer("g1").erro())

        assertEquals(antes, grupo)
        assertTrue(grupo.sorteio!!.credenciais.isNotEmpty())
    }

    @Test
    fun grupo_inexistente_e_nao_encontrado() = runTest {
        assertEquals(ErroGrupo.NaoEncontrado, refazer("nao-existe").erro())
    }
}
