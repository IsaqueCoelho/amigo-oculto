package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.ResultadoSorteio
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

    /** Os campos de dados de [classe], sem o `INSTANCE` do objeto nem o `$stable` que o compilador do Compose põe. */
    private fun camposDeDados(classe: Class<*>) =
        classe.declaredFields.filter { !Modifier.isStatic(it.modifiers) && !it.isSynthetic && !it.name.startsWith("$") }
}
