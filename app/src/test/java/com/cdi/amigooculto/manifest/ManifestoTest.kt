package com.cdi.amigooculto.manifest

import com.cdi.amigooculto.testsupport.NS_ANDROID
import com.cdi.amigooculto.testsupport.NS_TOOLS
import com.cdi.amigooculto.testsupport.carregarXml
import com.cdi.amigooculto.testsupport.elementos
import com.cdi.amigooculto.testsupport.filhos
import com.cdi.amigooculto.testsupport.raizDoMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element

/**
 * O manifesto-fonte (ADR-7; T5, T9, T18): backup desligado, sem INTERNET, só `MainActivity` exportada e só com
 * MAIN/LAUNCHER. O manifesto mesclado de release tem o seu próprio teste (`ManifestoMescladoTest`).
 */
class ManifestoTest {
    private val manifesto = carregarXml(raizDoMain().resolve("AndroidManifest.xml"))

    @Test
    fun allow_backup_desligado() {
        assertEquals("false", aplicacao(manifesto).getAttributeNS(NS_ANDROID, "allowBackup"))
    }

    @Test
    fun as_duas_regras_de_backup_estao_ligadas_ao_manifesto() {
        val atributo = aplicacao(manifesto).getAttributeNS(NS_ANDROID, "dataExtractionRules")
        assertEquals("@xml/data_extraction_rules", atributo)
        assertEquals("@xml/backup_rules", aplicacao(manifesto).getAttributeNS(NS_ANDROID, "fullBackupContent"))
    }

    @Test
    fun internet_e_removida_do_manifesto_mesclado() {
        val pedidos = manifesto.elementos("uses-permission")
            .filter { it.getAttributeNS(NS_ANDROID, "name") == "android.permission.INTERNET" }
        assertEquals("a remoção de INTERNET deve estar declarada uma vez", 1, pedidos.size)
        assertEquals("remove", pedidos.single().getAttributeNS(NS_TOOLS, "node"))
    }

    @Test
    fun o_manifesto_nao_pede_nenhuma_permissao_alem_da_remocao_de_internet() {
        val permissoes = manifesto.elementos("uses-permission").map { it.getAttributeNS(NS_ANDROID, "name") }
        assertEquals(listOf("android.permission.INTERNET"), permissoes)
    }

    @Test
    fun main_activity_e_o_unico_componente_exportado() {
        val exportados = componentes(manifesto).filter(::exportado).map { it.getAttributeNS(NS_ANDROID, "name") }
        assertEquals(listOf(".MainActivity"), exportados)
    }

    @Test
    fun main_activity_so_tem_main_e_launcher() {
        val atividade = componentes(manifesto).single { it.getAttributeNS(NS_ANDROID, "name") == ".MainActivity" }
        val filtros = atividade.filhos("intent-filter")
        assertEquals("um único intent-filter", 1, filtros.size)
        val filtro = filtros.single()
        assertEquals(listOf("android.intent.action.MAIN"), nomes(filtro, "action"))
        assertEquals(listOf("android.intent.category.LAUNCHER"), nomes(filtro, "category"))
        assertTrue("sem <data> (deep link)", filtro.filhos("data").isEmpty())
    }

    @Test
    fun a_application_e_a_do_app() {
        assertEquals(".AmigoOcultoApplication", aplicacao(manifesto).getAttributeNS(NS_ANDROID, "name"))
    }

    private fun aplicacao(documento: Document) = documento.elementos("application").single()

    private fun componentes(documento: Document) =
        listOf("activity", "activity-alias", "service", "receiver", "provider").flatMap { documento.elementos(it) }

    private fun exportado(componente: Element): Boolean = when (componente.getAttributeNS(NS_ANDROID, "exported")) {
        "true" -> true
        "false" -> false
        else -> componente.filhos("intent-filter").isNotEmpty()
    }

    private fun nomes(filtro: Element, tag: String) = filtro.filhos(tag).map { it.getAttributeNS(NS_ANDROID, "name") }
}
