package com.cdi.amigooculto.build

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.io.IOException

/** T9 / MASVS-NETWORK-1: a verificação que o `check` roda precisa reprovar manifesto com INTERNET. */
class VerificarSemInternetTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private fun fixture(nome: String): File {
        val recurso = requireNotNull(javaClass.getResource("/fixtures/manifestos/$nome")) { "fixture ausente: $nome" }
        return File(recurso.toURI())
    }

    @Test
    fun manifesto_com_internet_reprova() {
        val violacoes = VerificarSemInternet.violacoes(fixture("com-internet.xml").toPath())
        assertEquals(1, violacoes.size)
        assertTrue(violacoes.single().contains(VerificarSemInternet.INTERNET))
    }

    @Test
    fun manifesto_com_internet_sdk23_reprova() {
        assertEquals(1, VerificarSemInternet.violacoes(fixture("com-internet-sdk23.xml").toPath()).size)
    }

    @Test
    fun manifesto_sem_internet_passa() {
        assertTrue(VerificarSemInternet.violacoes(fixture("sem-internet.xml").toPath()).isEmpty())
    }

    @Test
    fun diretorio_sem_manifesto_falha_em_vez_de_aprovar() {
        val vazio = pasta.newFolder("vazio").toPath()
        assertThrows(IOException::class.java) { VerificarSemInternet.manifestosEm(listOf(vazio)) }
    }

    @Test
    fun diretorio_inexistente_falha_em_vez_de_aprovar() {
        val inexistente = File(pasta.root, "nao-existe").toPath()
        assertThrows(IOException::class.java) { VerificarSemInternet.manifestosEm(listOf(inexistente)) }
    }

    @Test
    fun varredura_acha_manifesto_em_subpastas() {
        val destino = pasta.newFolder("a", "b")
        fixture("com-internet.xml").copyTo(File(destino, "AndroidManifest.xml"))
        val achados = VerificarSemInternet.manifestosEm(listOf(pasta.root.toPath()))
        assertEquals(1, achados.size)
        assertEquals(1, VerificarSemInternet.violacoes(achados.single()).size)
    }
}
