package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

/** RN3, RN9, T13: o sorteio acontece dentro da alteração atômica, com seed da porta, e só uma vez. */
class SortearGrupoTest {
    private val relogio = RelogioFalso(agora = 5_000L)
    private val sorteador = SorteadorFalso()
    private val geradorDeSeed = GeradorDeSeedFixo(seed = 123_456_789L)
    private val repositorio = GrupoRepositoryFalso(listOf(grupoCompleto()))
    private val sortear = SortearGrupo(repositorio, sorteador, geradorDeSeed, relogio)

    @Test
    fun sorteia_sela_os_pares_e_devolve_so_Unit() = runTest {
        val resultado = sortear("g1")

        assertEquals(ResultadoGrupo.Ok(Unit), resultado)
        val selado = repositorio.completo("g1")!!.sorteio!!
        assertEquals(mapOf("p1" to "p2", "p2" to "p3", "p3" to "p1"), selado.pares)
        assertEquals(emptySet<String>(), selado.revelados)
        assertEquals(5_000L, selado.realizadoEm)
        assertEquals(5_000L, repositorio.completo("g1")!!.atualizadoEm)
    }

    @Test
    fun a_seed_vem_da_porta_e_e_a_que_o_sorteador_recebeu_e_a_que_fica_guardada() = runTest {
        geradorDeSeed.seed = 987_654_321L

        sortear("g1").valor()

        assertEquals(1, geradorDeSeed.chamadas)
        assertEquals(listOf(987_654_321L), sorteador.chamadas.map { it.seed })
        assertEquals(987_654_321L, repositorio.completo("g1")!!.sorteio!!.seed)
    }

    @Test
    fun o_sorteador_recebe_os_participantes_e_as_restricoes_do_grupo() = runTest {
        val restricao = Restricao("p1", "p2")
        repositorio.substituir(grupoCompleto(restricoes = listOf(restricao)))

        sortear("g1").valor()

        val chamada = sorteador.chamadas.single()
        assertEquals(participantes("Ana", "Beto", "Carla Souza"), chamada.participantes)
        assertEquals(listOf(restricao), chamada.restricoes)
    }

    @Test
    fun com_menos_de_tres_pessoas_nao_sorteia_e_nem_chama_o_sorteador() = runTest {
        for (quantidade in 0..2) {
            repositorio.substituir(grupoCompleto(participantes = participantes("Ana", "Beto").take(quantidade)))

            assertEquals(ErroGrupo.ParticipantesInsuficientes, sortear("g1").erro())
        }
        assertEquals(emptyList<SorteadorFalso.Chamada>(), sorteador.chamadas)
        assertNull(repositorio.completo("g1")!!.sorteio)
    }

    @Test
    fun com_tres_pessoas_sorteia() = runTest {
        assertEquals(MINIMO_PARA_SORTEAR, repositorio.completo("g1")!!.participantes.size)
        assertEquals(ResultadoGrupo.Ok(Unit), sortear("g1"))
    }

    @Test
    fun falha_do_sorteador_vira_SorteioImpossivel_com_o_motivo_e_nao_grava() = runTest {
        sorteador.resposta = { ResultadoSorteio.Falha("Ana e Beto travam o sorteio.") }
        val gravacoes = repositorio.gravacoes

        val erro = sortear("g1").erro()

        assertEquals(ErroGrupo.SorteioImpossivel("Ana e Beto travam o sorteio."), erro)
        assertNull(repositorio.completo("g1")!!.sorteio)
        assertEquals(gravacoes, repositorio.gravacoes)
    }

    @Test
    fun sortear_grupo_ja_sorteado_nao_muda_pares_nem_seed() = runTest {
        sortear("g1").valor()
        val antes = repositorio.completo("g1")!!
        geradorDeSeed.seed = 42L
        sorteador.resposta = { lista -> ResultadoSorteio.Sucesso(lista.associate { it.id to lista.first().id }) }

        val erro = sortear("g1").erro()

        assertEquals(ErroGrupo.GrupoJaSorteado, erro)
        assertEquals(antes, repositorio.completo("g1"))
        assertEquals(123_456_789L, repositorio.completo("g1")!!.sorteio!!.seed)
        assertEquals(1, sorteador.chamadas.size)
    }

    @Test
    fun grupo_ja_sorteado_so_sorteia_de_novo_depois_de_refazer_e_com_seed_nova() = runTest {
        sortear("g1").valor()
        val primeira = repositorio.completo("g1")!!.sorteio!!
        assertEquals(ErroGrupo.GrupoJaSorteado, sortear("g1").erro())

        RefazerSorteio(repositorio, relogio)("g1").valor()
        geradorDeSeed.seed = 42L
        sortear("g1").valor()

        val segunda = repositorio.completo("g1")!!.sorteio!!
        assertEquals(123_456_789L, primeira.seed)
        assertEquals(42L, segunda.seed)
        assertEquals(listOf(123_456_789L, 42L), sorteador.chamadas.map { it.seed })
        assertEquals(emptySet<String>(), segunda.revelados)
    }

    @Test
    fun toque_duplo_em_sortear_sorteia_uma_vez() = runTest {
        val primeira = sortear("g1")
        val segunda = sortear("g1")

        assertEquals(ResultadoGrupo.Ok(Unit), primeira)
        assertEquals(ResultadoGrupo.Erro(ErroGrupo.GrupoJaSorteado), segunda)
        assertEquals(1, sorteador.chamadas.size)
    }

    @Test
    fun grupo_inexistente_e_nao_encontrado() = runTest {
        assertEquals(ErroGrupo.NaoEncontrado, sortear("nao-existe").erro())
    }

    @Test
    fun falha_ao_gravar_deixa_o_grupo_sem_sorteio() = runTest {
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, sortear("g1").erro())

        assertNull(repositorio.completo("g1")!!.sorteio)
    }

    @Test
    fun depois_de_sortear_o_modelo_de_leitura_diz_sorteado_com_ninguem_revelado() = runTest {
        sortear("g1").valor()

        val grupo = repositorio.completo("g1")!!.paraLeitura()

        assertEquals(Situacao.Sorteado(revelados = emptySet(), comPin = emptySet()), grupo.situacao)
        assertNotNull(grupo)
    }
}
