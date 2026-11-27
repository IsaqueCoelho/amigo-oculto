package com.cdi.amigooculto.harness

import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Prova que o Gradle entrega os caminhos absolutos que os testes de sincronia e de arquitetura usam. */
class PropriedadesDoHarnessTest {
    @Test
    fun amigo_tokens_aponta_para_o_json_de_tokens() {
        val tokens = File(requireNotNull(System.getProperty("amigo.tokens")) { "amigo.tokens ausente" })
        assertTrue(tokens.isAbsolute)
        assertTrue(tokens.isFile)
        assertTrue(tokens.readText().isNotBlank())
    }

    @Test
    fun amigo_src_main_aponta_para_o_codigo_de_producao() {
        val raiz = File(requireNotNull(System.getProperty("amigo.src.main")) { "amigo.src.main ausente" })
        assertTrue(raiz.isAbsolute)
        assertTrue(File(raiz, "com/cdi/amigooculto/domain/Sorteador.kt").isFile)
    }
}
