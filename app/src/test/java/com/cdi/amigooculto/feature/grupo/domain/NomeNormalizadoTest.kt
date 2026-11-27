package com.cdi.amigooculto.feature.grupo.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.text.Normalizer

/** T8, ASVS V5.1: o nome é limpo no domínio; invisíveis, caixa e espaços não criam dois "Ana". */
class NomeNormalizadoTest {
    private fun texto(bruto: String) = NomeNormalizado.de(bruto)?.texto

    private fun chave(bruto: String) = NomeNormalizado.de(bruto)?.chave

    @Test
    fun tira_espacos_das_pontas_e_colapsa_os_do_meio() {
        assertEquals("Carla Souza", texto("   Carla \t  \n Souza  "))
    }

    @Test
    fun vazio_ou_so_espacos_ou_so_invisiveis_nao_e_nome() {
        assertNull(NomeNormalizado.de(""))
        assertNull(NomeNormalizado.de("   \t\n"))
        assertNull(NomeNormalizado.de("​‌‍‎‏"))
        assertNull(NomeNormalizado.de("‪‫‬‭‮"))
        assertNull(NomeNormalizado.de("⁦⁧⁨⁩"))
        assertNull(NomeNormalizado.de("\u0000\u0001\u007F"))
    }

    @Test
    fun remove_controle_e_formato_de_dentro_do_nome() {
        assertEquals("Ana", texto("A​n‮a\u0000"))
        assertEquals("Ana Silva", texto("Ana​ ⁦Silva⁩"))
    }

    @Test
    fun separador_de_linha_e_de_paragrafo_e_espaco_nao_separavel_viram_espaco() {
        assertEquals("Ana Silva", texto("Ana Silva"))
        assertEquals("Ana Silva", texto("Ana Silva"))
        assertEquals("Ana Silva", texto("Ana　Silva"))
    }

    @Test
    fun normaliza_para_NFC() {
        val decomposto = "Lúcia"
        assertEquals("Lúcia", texto(decomposto))
        assertEquals(Normalizer.normalize("Lúcia", Normalizer.Form.NFC), texto(decomposto))
    }

    @Test
    fun remover_invisivel_entre_base_e_acento_ainda_compoe_em_NFC() {
        assertEquals("Lúcia", texto("Lu‌́cia"))
    }

    @Test
    fun ana_ana_com_espaco_ana_com_invisivel_e_ANA_tem_a_mesma_chave() {
        val chaves = listOf("Ana", "ana ", "Ana​", "ANA", " a‮n\u0000a ").map { chave(it) }
        assertEquals(setOf("ana"), chaves.toSet())
    }

    @Test
    fun acento_diferencia_Lucia_de_Lucia_com_acento() {
        assertNotEquals(chave("Lúcia"), chave("Lucia"))
    }

    @Test
    fun quarenta_caracteres_cabem_e_quarenta_e_um_sao_cortados_em_quarenta() {
        val quarenta = "a".repeat(TAMANHO_MAXIMO_DO_NOME)
        assertEquals(quarenta, texto(quarenta))
        assertEquals(quarenta, texto(quarenta + "b"))
        assertEquals(TAMANHO_MAXIMO_DO_NOME, texto("x".repeat(500))!!.length)
    }

    @Test
    fun o_corte_nao_parte_um_par_substituto_nem_deixa_espaco_no_fim() {
        val emoji = "🎉"
        val cortado = texto("a".repeat(TAMANHO_MAXIMO_DO_NOME - 1) + emoji + "zzz")!!
        assertEquals("a".repeat(TAMANHO_MAXIMO_DO_NOME - 1) + emoji, cortado)
        assertEquals(TAMANHO_MAXIMO_DO_NOME, cortado.codePointCount(0, cortado.length))

        val comEspacoNoCorte = texto("a".repeat(TAMANHO_MAXIMO_DO_NOME - 1) + " resto")!!
        assertEquals("a".repeat(TAMANHO_MAXIMO_DO_NOME - 1), comEspacoNoCorte)
    }

    @Test
    fun substituto_solto_nao_entra_no_nome() {
        assertEquals("Ana", texto("An\uD800a"))
    }

    @Test
    fun dois_nomes_com_a_mesma_chave_sao_iguais() {
        assertEquals(NomeNormalizado.de("Ana"), NomeNormalizado.de("ana​ "))
        assertNotEquals(NomeNormalizado.de("Ana"), NomeNormalizado.de("Anna"))
    }
}
