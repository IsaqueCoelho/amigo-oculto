package com.cdi.amigooculto.core.storage

import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

class DocumentStoreEmMemoriaTest {
    @Test
    fun comeca_no_valor_inicial() = runTest {
        assertEquals(listOf("Ana"), DocumentStoreEmMemoria(listOf("Ana")).dados.first())
    }

    @Test
    fun atualizar_aplica_a_transformacao_ao_valor_corrente() = runTest {
        val armazenamento = DocumentStoreEmMemoria(listOf("Ana"))
        armazenamento.atualizar { it + "Beto" }
        assertEquals(listOf("Ana", "Beto"), armazenamento.dados.first())
    }

    @Test
    fun atualizacoes_concorrentes_nao_perdem_nenhuma() = runTest {
        val armazenamento = DocumentStoreEmMemoria(emptyList<Int>())
        (1..50).map { n -> launch { armazenamento.atualizar { it + n } } }.joinAll()
        assertEquals((1..50).toSet(), armazenamento.dados.first().toSet())
        assertEquals(50, armazenamento.dados.first().size)
    }

    @Test
    fun limpar_devolve_o_valor_inicial() = runTest {
        val armazenamento = DocumentStoreEmMemoria(listOf("Ana"))
        armazenamento.atualizar { it + "Beto" }
        armazenamento.limpar()
        assertEquals(listOf("Ana"), armazenamento.dados.first())
    }
}
