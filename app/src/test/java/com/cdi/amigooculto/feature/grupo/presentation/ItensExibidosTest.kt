package com.cdi.amigooculto.feature.grupo.presentation

import com.cdi.amigooculto.feature.grupo.presentation.participantes.ItemExibido
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ItensExibidos
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipanteUi
import org.junit.Assert.assertEquals
import org.junit.Test

/** Quem sai da lista continua desenhado, no mesmo lugar, até a animação de saída acabar (spec, tela 3). */
class ItensExibidosTest {
    private val ana = ParticipanteUi("ana", "Ana", revelou = false)
    private val beto = ParticipanteUi("beto", "Beto", revelou = false)
    private val carla = ParticipanteUi("carla", "Carla Souza", revelou = false)

    private fun nomes(itens: List<ItemExibido>) = itens.map { it.pessoa.id to it.saindo }

    @Test
    fun a_lista_inicial_so_tem_itens_que_ficam() {
        val itens = ItensExibidos().calcular(listOf(ana, beto, carla))
        assertEquals(listOf("ana" to false, "beto" to false, "carla" to false), nomes(itens))
    }

    @Test
    fun quem_sai_continua_na_mesma_posicao_marcado_como_saindo() {
        val exibidos = ItensExibidos()
        exibidos.calcular(listOf(ana, beto, carla))
        val depois = exibidos.calcular(listOf(ana, carla))
        assertEquals(listOf("ana" to false, "beto" to true, "carla" to false), nomes(depois))
        // Recompor com a mesma lista não muda nada: o item segue saindo.
        assertEquals(nomes(depois), nomes(exibidos.calcular(listOf(ana, carla))))
    }

    @Test
    fun quando_a_saida_acaba_o_item_deixa_de_ser_desenhado() {
        val exibidos = ItensExibidos()
        exibidos.calcular(listOf(ana, beto, carla))
        exibidos.calcular(listOf(ana, carla))
        exibidos.saiu("beto")
        assertEquals(listOf("ana" to false, "carla" to false), nomes(exibidos.calcular(listOf(ana, carla))))
    }

    @Test
    fun desfazer_no_meio_da_saida_traz_o_item_de_volta_sem_saindo() {
        val exibidos = ItensExibidos()
        exibidos.calcular(listOf(ana, beto, carla))
        exibidos.calcular(listOf(ana, carla))
        val volta = exibidos.calcular(listOf(ana, beto, carla))
        assertEquals(listOf("ana" to false, "beto" to false, "carla" to false), nomes(volta))
    }

    @Test
    fun remover_de_novo_depois_de_desfazer_anima_outra_vez() {
        val exibidos = ItensExibidos()
        exibidos.calcular(listOf(ana, beto, carla))
        exibidos.calcular(listOf(ana, carla))
        exibidos.saiu("beto")
        exibidos.calcular(listOf(ana, carla))
        exibidos.calcular(listOf(ana, beto, carla)) // Desfazer
        val outra = exibidos.calcular(listOf(ana, carla))
        assertEquals(listOf("ana" to false, "beto" to true, "carla" to false), nomes(outra))
    }

    @Test
    fun a_ordem_nova_nao_cria_saidas() {
        val exibidos = ItensExibidos()
        exibidos.calcular(listOf(carla, beto, ana))
        val ordenados = exibidos.calcular(listOf(ana, beto, carla))
        assertEquals(listOf("ana" to false, "beto" to false, "carla" to false), nomes(ordenados))
    }

    @Test
    fun duas_remocoes_seguidas_ficam_cada_uma_no_seu_lugar() {
        val exibidos = ItensExibidos()
        exibidos.calcular(listOf(ana, beto, carla))
        exibidos.calcular(listOf(ana, carla))
        val depois = exibidos.calcular(listOf(carla))
        assertEquals(listOf("ana" to true, "beto" to true, "carla" to false), nomes(depois))
    }
}
