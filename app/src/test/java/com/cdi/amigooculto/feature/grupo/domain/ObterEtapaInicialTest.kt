package com.cdi.amigooculto.feature.grupo.domain

import org.junit.Assert.assertEquals
import org.junit.Test

/** S9: a abertura retoma o grupo de `atualizadoEm` mais recente. */
class ObterEtapaInicialTest {
    private val obterEtapaInicial = ObterEtapaInicial()

    private fun grupo(id: String, situacao: Situacao, atualizadoEm: Long) = Grupo(
        id = id,
        nome = "Grupo $id",
        participantes = participantes("Ana", "Beto", "Carla Souza"),
        restricoes = emptyList(),
        situacao = situacao,
        atualizadoEm = atualizadoEm,
    )

    private val montando = Situacao.Montando
    private val sorteado = Situacao.Sorteado(revelados = setOf("p1"), comPin = emptySet())
    private val concluido = Situacao.Concluido(comPin = emptySet())

    @Test
    fun sem_nenhum_grupo_vai_para_meus_grupos() {
        assertEquals(EtapaInicial.MeusGrupos, obterEtapaInicial(emptyList()))
    }

    @Test
    fun montando_vai_para_a_montagem_do_grupo() {
        assertEquals(EtapaInicial.Montagem("a"), obterEtapaInicial(listOf(grupo("a", montando, 10L))))
    }

    @Test
    fun sorteado_com_pendentes_vai_para_a_passagem() {
        assertEquals(EtapaInicial.Passagem("a"), obterEtapaInicial(listOf(grupo("a", sorteado, 10L))))
    }

    @Test
    fun concluido_vai_para_meus_grupos() {
        assertEquals(EtapaInicial.MeusGrupos, obterEtapaInicial(listOf(grupo("a", concluido, 10L))))
    }

    @Test
    fun vale_o_grupo_de_atualizadoEm_mais_recente_em_qualquer_posicao_da_lista() {
        val antigo = grupo("antigo", sorteado, 10L)
        val recente = grupo("recente", montando, 20L)
        val meio = grupo("meio", concluido, 15L)

        assertEquals(EtapaInicial.Montagem("recente"), obterEtapaInicial(listOf(antigo, recente, meio)))
        assertEquals(EtapaInicial.Montagem("recente"), obterEtapaInicial(listOf(recente, meio, antigo)))
        assertEquals(EtapaInicial.Montagem("recente"), obterEtapaInicial(listOf(meio, antigo, recente)))
    }

    @Test
    fun o_mais_recente_concluido_manda_para_meus_grupos_mesmo_com_outro_ainda_sorteado() {
        val pendente = grupo("pendente", sorteado, 10L)
        val terminado = grupo("terminado", concluido, 20L)

        assertEquals(EtapaInicial.MeusGrupos, obterEtapaInicial(listOf(pendente, terminado)))
    }

    @Test
    fun empate_em_atualizadoEm_fica_com_o_criado_depois() {
        val primeiro = grupo("primeiro", montando, 10L)
        val segundo = grupo("segundo", sorteado, 10L)

        assertEquals(EtapaInicial.Passagem("segundo"), obterEtapaInicial(listOf(primeiro, segundo)))
        assertEquals(EtapaInicial.Montagem("primeiro"), obterEtapaInicial(listOf(segundo, primeiro)))
    }

    @Test
    fun a_etapa_vem_do_grupo_completo_pela_regra_de_situacao() {
        val todos = participantes("Ana", "Beto", "Carla Souza")
        val sorteio = sorteioDeTeste(todos, revelados = setOf("p1", "p2"))
        val parcial = grupoCompleto(id = "x", participantes = todos, sorteio = sorteio).paraLeitura()
        val completo = grupoCompleto(
            id = "x",
            participantes = todos,
            sorteio = sorteio.copy(revelados = setOf("p1", "p2", "p3")),
        ).paraLeitura()

        assertEquals(EtapaInicial.Passagem("x"), obterEtapaInicial(listOf(parcial)))
        assertEquals(EtapaInicial.MeusGrupos, obterEtapaInicial(listOf(completo)))
    }
}
