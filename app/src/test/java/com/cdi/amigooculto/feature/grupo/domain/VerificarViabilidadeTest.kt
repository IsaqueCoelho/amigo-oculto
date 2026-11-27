package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.domain.SorteadorProvider
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test
import java.lang.reflect.Modifier

/** T19: a viabilidade só diz `Possivel` ou `Impossivel(motivo)`; nunca grava nem deixa um par sair. */
class VerificarViabilidadeTest {
    private val seedDoGrupo = 123_456_789L
    private val lista = participantes("Ana", "Beto", "Carla Souza")
    private val repositorio = GrupoRepositoryFalso(
        listOf(grupoCompleto(participantes = lista, sorteio = sorteioDeTeste(lista, seed = seedDoGrupo))),
    )
    private val sorteador = SorteadorFalso()
    private val verificar = VerificarViabilidade(repositorio, sorteador)

    @Test
    fun viabilidade_nao_expoe_pares_nem_grava() = runTest {
        val resultado = verificar("g1")

        // com um Sorteador falso que devolve Sucesso (com pares), o resultado é só `Possivel`
        assertEquals(ResultadoGrupo.Ok(Viabilidade.Possivel), resultado)
        assertEquals(0, repositorio.chamadasDeAlterar)
        assertEquals(0, repositorio.gravacoes)
        assertEquals("Ok(valor=Possivel)", resultado.toString())
        assertEquals(emptyList<String>(), camposDeDados(Viabilidade.Possivel::class.java).map { it.name })
    }

    @Test
    fun usa_uma_seed_constante_que_nao_e_a_do_grupo() = runTest {
        verificar("g1")
        verificar("g1")

        val seeds = sorteador.chamadas.map { it.seed }
        assertEquals(listOf(VerificarViabilidade.SEED_DA_VIABILIDADE, VerificarViabilidade.SEED_DA_VIABILIDADE), seeds)
        assertNotEquals(seedDoGrupo, VerificarViabilidade.SEED_DA_VIABILIDADE)
        assertNotEquals(repositorio.completo("g1")!!.sorteio!!.seed, seeds.first())
    }

    @Test
    fun falha_do_sorteador_vira_Impossivel_com_o_motivo() = runTest {
        sorteador.resposta = { ResultadoSorteio.Falha("Beto não tem com quem sortear.") }

        assertEquals(
            ResultadoGrupo.Ok(Viabilidade.Impossivel("Beto não tem com quem sortear.")),
            verificar("g1"),
        )
        assertEquals(0, repositorio.chamadasDeAlterar)
    }

    @Test
    fun entrega_ao_sorteador_so_o_que_o_modelo_de_leitura_tem() = runTest {
        verificar("g1")

        val chamada = sorteador.chamadas.single()
        assertEquals(lista, chamada.participantes)
        assertEquals(emptyList<Any>(), chamada.restricoes)
    }

    @Test
    fun grupo_inexistente_e_nao_encontrado_e_nao_chama_o_sorteador() = runTest {
        assertEquals(ErroGrupo.NaoEncontrado, verificar("nao-existe").erro())
        assertEquals(emptyList<SorteadorFalso.Chamada>(), sorteador.chamadas)
    }

    @Test
    fun o_tipo_de_retorno_nao_tem_como_carregar_pares() {
        // Viabilidade só tem estes dois casos, e nenhum guarda um Map.
        val casos = Viabilidade::class.java.permittedSubclasses.map { it.simpleName }.toSet()
        assertEquals(setOf("Possivel", "Impossivel"), casos)
        val campos = camposDeDados(Viabilidade.Impossivel::class.java).map { it.type }
        assertEquals(listOf(String::class.java), campos)
    }

    @Test
    fun sobre_um_grupo_na_mao_responde_com_a_mesma_regra_sem_tocar_o_repositorio() {
        val grupo = grupoCompleto(
            participantes = lista,
            restricoes = listOf(Restricao("p1", "p2"), Restricao("p2", "p1")),
        ).paraLeitura()

        assertEquals(Viabilidade.Possivel, verificar.paraGrupo(grupo))
        sorteador.resposta = { ResultadoSorteio.Falha("Ana e Beto só podem tirar Carla Souza.") }
        assertEquals(Viabilidade.Impossivel("Ana e Beto só podem tirar Carla Souza."), verificar.paraGrupo(grupo))

        val chamada = sorteador.chamadas.last()
        assertEquals(grupo.restricoes, chamada.restricoes)
        assertEquals(VerificarViabilidade.SEED_DA_VIABILIDADE, chamada.seed)
        assertEquals(0, repositorio.chamadasDeAlterar)
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun ao_vivo_so_pergunta_ao_sorteador_com_grupo_montando_restricoes_e_pessoas_para_sortear() {
        sorteador.resposta = { ResultadoSorteio.Falha("Beto não tem com quem sortear.") }
        val mutua = listOf(Restricao("p1", "p2"), Restricao("p2", "p1"))
        fun grupo(restricoes: List<Restricao>, gente: List<Participante> = lista) =
            grupoCompleto(participantes = gente, restricoes = restricoes).paraLeitura()

        assertEquals(Viabilidade.Impossivel("Beto não tem com quem sortear."), verificar.aoVivo(grupo(mutua)))
        assertEquals(1, sorteador.chamadas.size)

        // sem restrições, com menos de 3 pessoas ou já sorteado: nada a verificar, o sorteador nem é chamado
        assertEquals(Viabilidade.Possivel, verificar.aoVivo(grupo(emptyList())))
        assertEquals(Viabilidade.Possivel, verificar.aoVivo(grupo(mutua, participantes("Ana", "Beto"))))
        val sorteado = grupoCompleto(participantes = lista, restricoes = mutua, sorteio = sorteioDeTeste(lista))
        assertEquals(Viabilidade.Possivel, verificar.aoVivo(sorteado.paraLeitura()))
        assertEquals(1, sorteador.chamadas.size)
    }

    @Test
    fun duplas_que_travam_o_grupo_viram_Impossivel_com_o_motivo_do_sorteador_de_verdade() = runTest {
        val gente = participantes("Ana", "Beto", "Carla Souza", "Davi")
        val real = GrupoRepositoryFalso(listOf(grupoCompleto(participantes = gente)))
        val marcar = MarcarDupla(real, RelogioFalso())
        val verificarDeVerdade = VerificarViabilidade(real, SorteadorProvider.criar())
        assertEquals(Viabilidade.Possivel, verificarDeVerdade("g1").valor())

        // Ana, Beto e Davi não se tiram entre si: os três só podem tirar Carla Souza.
        marcar("g1", "p1", "p2").valor()
        marcar("g1", "p1", "p4").valor()
        marcar("g1", "p2", "p4").valor()
        val gravacoes = real.gravacoes

        assertEquals(
            Viabilidade.Impossivel(
                "Ana, Beto e Davi só podem tirar Carla Souza, e cada pessoa só pode ser tirada uma vez. " +
                    "Desmarque uma dupla de um deles ou chame mais gente.",
            ),
            verificarDeVerdade("g1").valor(),
        )
        assertEquals("verificar nunca grava", gravacoes, real.gravacoes)
    }

    /** Os campos de dados de [classe], sem o `INSTANCE` do objeto nem o `$stable` que o compilador do Compose põe. */
    private fun camposDeDados(classe: Class<*>) =
        classe.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic && !it.name.startsWith("$") }
}
