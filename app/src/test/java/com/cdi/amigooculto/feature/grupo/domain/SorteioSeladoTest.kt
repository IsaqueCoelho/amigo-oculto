package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** RN5, RN6, RN8, RN12, T23: só se revela uma vez, e a credencial de PIN entra junto, na mesma operação. */
class SorteioSeladoTest {
    private val lista = participantes("Ana", "Beto", "Carla Souza")
    private val selado = sorteioDeTeste(lista)
    private val credencial = CredencialPin(hash = byteArrayOf(1, 2, 3), sal = byteArrayOf(9, 8, 7), iteracoes = 600_000)

    @Test
    fun as_credenciais_e_as_tentativas_comecam_vazias() {
        assertEquals(emptyMap<String, CredencialPin>(), selado.credenciais)
        assertEquals(emptyMap<String, TentativasPin>(), selado.tentativas)
        assertEquals(emptySet<String>(), selado.revelados)
    }

    @Test
    fun revelar_com_credencial_nula_grava_so_o_revelou() {
        val depois = selado.revelar("p1", null).valor()

        assertEquals(setOf("p1"), depois.revelados)
        assertEquals(emptyMap<String, CredencialPin>(), depois.credenciais)
        assertEquals(selado.pares, depois.pares)
        assertEquals(selado.seed, depois.seed)
    }

    @Test
    fun revelar_sem_o_argumento_de_credencial_e_o_mesmo_que_nulo() {
        assertEquals(selado.revelar("p1", null).valor(), selado.revelar("p1").valor())
    }

    @Test
    fun revelar_sela_a_credencial_na_mesma_operacao() {
        val depois = selado.revelar("p2", credencial).valor()

        assertEquals(setOf("p2"), depois.revelados)
        assertEquals(mapOf("p2" to credencial), depois.credenciais)
    }

    @Test
    fun revelar_ja_revelado_nao_troca_credencial() {
        val depois = selado.revelar("p1", credencial).valor()
        val outra = CredencialPin(byteArrayOf(5), byteArrayOf(6), 1)

        val segunda = depois.revelar("p1", outra)

        assertEquals(ResultadoGrupo.Erro(ErroGrupo.JaRevelado), segunda)
        assertEquals(mapOf("p1" to credencial), depois.credenciais)
    }

    @Test
    fun segunda_revelacao_sem_credencial_tambem_e_recusada_e_nao_apaga_a_credencial() {
        val depois = selado.revelar("p1", credencial).valor()

        assertEquals(ResultadoGrupo.Erro(ErroGrupo.JaRevelado), depois.revelar("p1", null))
        assertEquals(mapOf("p1" to credencial), depois.credenciais)
    }

    @Test
    fun quem_nao_esta_no_sorteio_e_nao_encontrado() {
        assertEquals(ResultadoGrupo.Erro(ErroGrupo.NaoEncontrado), selado.revelar("fantasma"))
    }

    @Test
    fun cada_pessoa_revela_a_sua_vez_e_so_a_sua() {
        val depois = selado.revelar("p1").valor().revelar("p3").valor()

        assertEquals(setOf("p1", "p3"), depois.revelados)
        assertTrue("p2" !in depois.revelados)
    }

    @Test
    fun credencial_e_igual_por_conteudo_nao_por_referencia() {
        val copia = CredencialPin(byteArrayOf(1, 2, 3), byteArrayOf(9, 8, 7), 600_000)

        assertEquals(credencial, copia)
        assertEquals(credencial.hashCode(), copia.hashCode())
        assertNotEquals(credencial, CredencialPin(byteArrayOf(1, 2, 4), byteArrayOf(9, 8, 7), 600_000))
        assertNotEquals(credencial, CredencialPin(byteArrayOf(1, 2, 3), byteArrayOf(9, 8, 6), 600_000))
        assertNotEquals(credencial, CredencialPin(byteArrayOf(1, 2, 3), byteArrayOf(9, 8, 7), 1))
    }

    @Test
    fun grupo_completo_revelar_devolve_o_amigo_e_atualiza_a_data() {
        val grupo = grupoCompleto(participantes = lista, sorteio = selado)

        val alteracao = grupo.revelar("p1", credencial = null, agora = 7_000L) as Alteracao.Aplicar

        assertEquals(Participante("p2", "Beto"), alteracao.retorno)
        assertEquals(setOf("p1"), alteracao.novo.sorteio!!.revelados)
        assertEquals(7_000L, alteracao.novo.atualizadoEm)
    }

    @Test
    fun grupo_completo_revelar_sem_sorteio_ou_ja_revelado_e_recusado() {
        val semSorteio = grupoCompleto(participantes = lista, sorteio = null)
        assertEquals(Alteracao.Recusar(ErroGrupo.NaoEncontrado), semSorteio.revelar("p1", null, 1L))

        val jaRevelou = grupoCompleto(participantes = lista, sorteio = selado.revelar("p1").valor())
        assertEquals(Alteracao.Recusar(ErroGrupo.JaRevelado), jaRevelou.revelar("p1", null, 1L))
    }

    @Test
    fun a_situacao_vira_concluido_quando_o_ultimo_revela_e_comPin_acompanha_as_credenciais() {
        var corrente = selado
        lista.forEach { corrente = corrente.revelar(it.id, if (it.id == "p2") credencial else null).valor() }
        val grupo = grupoCompleto(participantes = lista, sorteio = corrente)

        assertEquals(Situacao.Concluido(comPin = setOf("p2")), grupo.paraLeitura().situacao)
        val parcial = grupoCompleto(participantes = lista, sorteio = selado.revelar("p2", credencial).valor())
        assertEquals(
            Situacao.Sorteado(revelados = setOf("p2"), comPin = setOf("p2")),
            parcial.paraLeitura().situacao,
        )
    }
}
