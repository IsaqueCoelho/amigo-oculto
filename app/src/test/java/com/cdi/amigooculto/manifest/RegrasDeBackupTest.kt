package com.cdi.amigooculto.manifest

import com.cdi.amigooculto.testsupport.carregarXml
import com.cdi.amigooculto.testsupport.elementos
import com.cdi.amigooculto.testsupport.filhos
import com.cdi.amigooculto.testsupport.raizDoMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document

/**
 * T5, MASVS-STORAGE-2: nada do app vai para o backup em nuvem nem para a transferência entre aparelhos. Cada
 * seção exclui todos os domínios documentados e nenhuma inclui coisa alguma. O próprio verificador é provado com
 * regras de amostra que precisam reprovar.
 */
class RegrasDeBackupTest {
    private val xml = raizDoMain().resolve("res/xml")

    @Test
    fun data_extraction_rules_exclui_todos_os_dominios_em_cloud_backup() {
        val regras = carregarXml(xml.resolve("data_extraction_rules.xml"))
        assertEquals(emptyList<String>(), problemas(regras, "cloud-backup", DOMINIOS_DA_EXTRACAO))
    }

    @Test
    fun data_extraction_rules_exclui_todos_os_dominios_em_device_transfer() {
        val regras = carregarXml(xml.resolve("data_extraction_rules.xml"))
        assertEquals(emptyList<String>(), problemas(regras, "device-transfer", DOMINIOS_DA_EXTRACAO))
    }

    @Test
    fun data_extraction_rules_tem_so_as_duas_secoes() {
        val raiz = carregarXml(xml.resolve("data_extraction_rules.xml")).documentElement
        assertEquals(listOf("cloud-backup", "device-transfer"), raiz.filhos().map { it.tagName })
    }

    @Test
    fun backup_rules_exclui_todos_os_dominios_do_formato() {
        val regras = carregarXml(xml.resolve("backup_rules.xml"))
        assertEquals(emptyList<String>(), problemas(regras, "full-backup-content", DOMINIOS_DO_BACKUP_COMPLETO))
    }

    @Test
    fun nenhum_arquivo_de_regras_tem_include() {
        for (nome in listOf("data_extraction_rules.xml", "backup_rules.xml")) {
            assertTrue("$nome tem <include>", carregarXml(xml.resolve(nome)).elementos("include").isEmpty())
        }
    }

    @Test
    fun o_verificador_reprova_dominio_sem_exclude() {
        val regras = amostra("<cloud-backup><exclude domain='root' path='.'/></cloud-backup>")
        val achados = problemas(regras, "cloud-backup", setOf("root", "file"))
        assertEquals(listOf("cloud-backup: falta <exclude> para o domínio file"), achados)
    }

    @Test
    fun o_verificador_reprova_secao_ausente() {
        val achados = problemas(amostra("<cloud-backup/>"), "device-transfer", setOf("root"))
        assertEquals(listOf("device-transfer: seção ausente"), achados)
    }

    @Test
    fun o_verificador_reprova_include() {
        val regras = amostra(
            "<cloud-backup><include domain='file' path='.'/><exclude domain='root' path='.'/></cloud-backup>",
        )
        val achados = problemas(regras, "cloud-backup", setOf("root"))
        assertEquals(listOf("<include> proibido: domain=file"), achados)
    }

    @Test
    fun o_verificador_reprova_exclude_que_nao_cobre_a_raiz_do_dominio() {
        val regras = amostra("<cloud-backup><exclude domain='root' path='cache/'/></cloud-backup>")
        val achados = problemas(regras, "cloud-backup", setOf("root"))
        assertEquals(listOf("cloud-backup: falta <exclude> para o domínio root"), achados)
    }

    private fun amostra(secoes: String) = carregarXml("<data-extraction-rules>$secoes</data-extraction-rules>")

    /** Problemas de [secao] (no formato antigo a própria raiz é a seção): domínios sem exclude e todo include. */
    private fun problemas(regras: Document, secao: String, dominios: Set<String>): List<String> {
        val achados = mutableListOf<String>()
        regras.elementos("include").forEach { achados += "<include> proibido: domain=${it.getAttribute("domain")}" }
        val raiz = regras.documentElement
        val alvo = if (raiz.tagName == secao) raiz else raiz.filhos(secao).singleOrNull()
        if (alvo == null) return achados + "$secao: seção ausente"
        val excluidos = alvo.filhos("exclude")
            .filter { it.getAttribute("path") == "." }
            .map { it.getAttribute("domain") }
        dominios.filterNot { it in excluidos }.forEach { achados += "$secao: falta <exclude> para o domínio $it" }
        return achados
    }

    private companion object {
        /** Domínios documentados de `<cloud-backup>` e `<device-transfer>` (Android 12+). */
        val DOMINIOS_DA_EXTRACAO = setOf(
            "root", "file", "database", "sharedpref", "external",
            "device_root", "device_file", "device_database", "device_sharedpref",
        )

        /** Domínios documentados de `<full-backup-content>` (Android 11 e anteriores): sem os `device_*`. */
        val DOMINIOS_DO_BACKUP_COMPLETO = setOf("root", "file", "database", "sharedpref", "external")
    }
}
