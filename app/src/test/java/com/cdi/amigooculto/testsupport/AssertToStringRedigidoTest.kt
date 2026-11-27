package com.cdi.amigooculto.testsupport

import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/** O verificador reutilizável de `toString()` redigido reprova o vazamento e não passa em vão (T6). */
class AssertToStringRedigidoTest {
    private data class Vaza(val nome: String, val seed: Long)

    private class Redigido(val nome: String, val seed: Long) {
        override fun toString() = "Redigido(***)"
    }

    private class SemToString(val nome: String)

    @Test
    fun aceita_tipo_com_toString_redigido() {
        assertToStringRedigido(Redigido("Zé Segredo", 123456789L), "Zé Segredo", "123456789")
    }

    @Test
    fun reprova_data_class_com_toString_padrao_que_mostra_nome_e_seed() {
        val erro = assertThrows(AssertionError::class.java) {
            assertToStringRedigido(Vaza("Zé Segredo", 123456789L), "Zé Segredo", "123456789")
        }
        assertTrue(erro.message!!.contains("2 segredo(s)"))
    }

    @Test
    fun reprova_quando_so_um_dos_segredos_vaza() {
        val erro = assertThrows(AssertionError::class.java) {
            assertToStringRedigido(Vaza("Zé Segredo", 1L), "Zé Segredo", "123456789")
        }
        assertTrue(erro.message!!.contains("1 segredo(s)"))
    }

    @Test
    fun reprova_independente_de_maiusculas() {
        assertThrows(AssertionError::class.java) {
            assertToStringRedigido(Vaza("ZÉ SEGREDO", 1L), "zé segredo")
        }
    }

    @Test
    fun a_mensagem_de_falha_nao_repete_o_texto_do_objeto() {
        val erro = assertThrows(AssertionError::class.java) {
            assertToStringRedigido(Vaza("Nome Que Nao Deve Repetir", 987654321L), "Nome Que Nao Deve Repetir")
        }
        assertTrue("a mensagem cita só o sentinela", !erro.message!!.contains("987654321"))
    }

    @Test
    fun aceita_tipo_sem_toString_proprio_porque_o_padrao_de_Object_so_traz_o_hash() {
        // O toString padrão de Object não mostra campos: passa, e é por isso que o teste do tipo real deve pôr o
        // sentinela em todos os campos secretos e conferir o resultado.
        assertToStringRedigido(SemToString("Zé Segredo"), "Zé Segredo")
    }

    @Test
    fun chamar_sem_segredo_falha() {
        assertThrows(IllegalArgumentException::class.java) { assertToStringRedigido(Redigido("a", 1L)) }
    }

    @Test
    fun segredo_em_branco_falha() {
        assertThrows(IllegalArgumentException::class.java) { assertToStringRedigido(Redigido("a", 1L), " ") }
        assertThrows(IllegalArgumentException::class.java) { assertToStringRedigido(Redigido("a", 1L), "") }
    }
}
