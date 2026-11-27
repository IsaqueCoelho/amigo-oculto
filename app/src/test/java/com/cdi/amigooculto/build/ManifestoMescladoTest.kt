package com.cdi.amigooculto.build

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.File
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

/**
 * O1 (T5, T9, T18, MASVS-PLATFORM-1): regras do manifesto mesclado de release. O teste lê
 * `build/intermediates/merged_manifests/release/` (recursivo) (a tarefa `processReleaseManifest` roda antes)
 * e prova, com manifestos de fixture, que cada regra reprova o que deve reprovar.
 *
 * TASK-008: o manifesto passou a declarar `allowBackup="false"` (T5, ADR-7) e a regra entrou aqui.
 */
class ManifestoMescladoTest {
    @Test
    fun manifesto_mesclado_de_release_cumpre_as_regras() {
        val caminho = requireNotNull(System.getProperty("amigo.manifest.release")) { "amigo.manifest.release ausente" }
        val diretorio = File(caminho)
        val manifestos = diretorio.walkTopDown().filter { it.name == "AndroidManifest.xml" }.toList()
        assertEquals("esperava 1 manifesto mesclado de release sob $diretorio", 1, manifestos.size)

        val violacoes = Regras.violacoes(carregar(manifestos.single().readText()))
        assertTrue("violações: $violacoes", violacoes.isEmpty())
    }

    @Test
    fun fixture_valida_passa() {
        assertEquals(emptyList<String>(), Regras.violacoes(carregar(valido())))
    }

    @Test
    fun permissao_alem_da_propria_reprova() {
        val xml = valido("<uses-permission android:name='android.permission.CAMERA'/>", "<application")
        assertEquals(1, Regras.violacoes(carregar(xml)).count { it.startsWith("permissão") })
    }

    @Test
    fun permissao_sdk23_alem_da_propria_reprova() {
        val xml = valido("<uses-permission-sdk-23 android:name='android.permission.INTERNET'/>", "<application")
        assertEquals(1, Regras.violacoes(carregar(xml)).count { it.startsWith("permissão") })
    }

    @Test
    fun segundo_componente_exportado_reprova() {
        val xml = valido("<service android:name='.Servico' android:exported='true'/>", "</application>")
        assertEquals(1, Regras.violacoes(carregar(xml)).count { it.startsWith("exportado") })
    }

    @Test
    fun componente_com_intent_filter_sem_exported_conta_como_exportado() {
        val receiver = "<receiver android:name='.R'><intent-filter>" +
            "<action android:name='x.Y'/></intent-filter></receiver>"
        val xml = valido(receiver, "</application>")
        assertEquals(1, Regras.violacoes(carregar(xml)).count { it.startsWith("exportado") })
    }

    @Test
    fun receiver_do_profileinstaller_protegido_por_dump_e_aceito() {
        val receiver = "<receiver android:name='androidx.profileinstaller.ProfileInstallReceiver' " +
            "android:exported='true' android:permission='android.permission.DUMP'>" +
            "<intent-filter><action android:name='androidx.profileinstaller.action.INSTALL_PROFILE'/></intent-filter>" +
            "</receiver>"
        assertEquals(emptyList<String>(), Regras.violacoes(carregar(valido(receiver, "</application>"))))
    }

    @Test
    fun receiver_do_profileinstaller_sem_dump_reprova() {
        val receiver = "<receiver android:name='androidx.profileinstaller.ProfileInstallReceiver' " +
            "android:exported='true'/>"
        val xml = valido(receiver, "</application>")
        assertEquals(1, Regras.violacoes(carregar(xml)).count { it.startsWith("exportado") })
    }

    @Test
    fun data_em_intent_filter_reprova() {
        val xml = valido("<data android:scheme='https'/>", "</intent-filter>")
        assertEquals(1, Regras.violacoes(carregar(xml)).count { it.startsWith("intent-filter") })
    }

    @Test
    fun acao_view_ou_send_reprova() {
        val acoes = listOf(
            "android.intent.action.VIEW",
            "android.intent.action.SEND",
            "android.intent.action.SEND_MULTIPLE",
        )
        for (acao in acoes) {
            val xml = valido("<action android:name='$acao'/>", "</intent-filter>")
            assertEquals(acao, 1, Regras.violacoes(carregar(xml)).count { it.startsWith("intent-filter") })
        }
    }

    @Test
    fun allow_backup_ausente_ou_ligado_reprova() {
        val ligado = valido("android:allowBackup=\"true\"", ANDROID_ALLOW_BACKUP_FALSE, depois = false)
        assertEquals(1, Regras.violacoes(carregar(ligado)).count { it.startsWith("backup") })
        val ausente = valido("", ANDROID_ALLOW_BACKUP_FALSE, depois = false)
        assertEquals(1, Regras.violacoes(carregar(ausente)).count { it.startsWith("backup") })
    }

    @Test
    fun debuggable_reprova() {
        val xml = valido("<application android:debuggable='true' ", "<application", depois = false)
        assertEquals(1, Regras.violacoes(carregar(xml)).count { it.startsWith("debuggable") })
    }

    /** Manifesto válido (fixture) com [trecho] inserido antes de [ancora], ou no lugar dela se [depois] for falso. */
    private fun valido(trecho: String = "", ancora: String = "", depois: Boolean = true): String {
        val recurso = requireNotNull(javaClass.getResource(FIXTURE_VALIDA)) { "fixture ausente" }
        val base = File(recurso.toURI()).readText()
        if (ancora.isEmpty()) return base
        return if (depois) base.replace(ancora, trecho + ancora) else base.replace(ancora, trecho)
    }

    private fun carregar(xml: String): Document {
        val fabrica = DocumentBuilderFactory.newInstance()
        fabrica.isNamespaceAware = true
        fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
        fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
        return fabrica.newDocumentBuilder().parse(InputSource(StringReader(xml)))
    }

    private object Regras {
        const val NS = "http://schemas.android.com/apk/res/android"
        val COMPONENTES = listOf("activity", "activity-alias", "service", "receiver", "provider")

        fun violacoes(documento: Document): List<String> {
            val raiz = documento.documentElement
            val pacote = raiz.getAttribute("package")
            val achados = mutableListOf<String>()
            achados += permissoes(documento, pacote)
            achados += exportados(documento, pacote)
            achados += intentFilters(documento)
            val aplicacao = elementos(documento, "application").single()
            if (aplicacao.getAttributeNS(NS, "allowBackup") != "false") {
                achados += "backup: application precisa declarar android:allowBackup=\"false\""
            }
            if (aplicacao.getAttributeNS(NS, "debuggable") == "true") {
                achados += "debuggable: application declara android:debuggable=\"true\""
            }
            return achados
        }

        private fun permissoes(documento: Document, pacote: String): List<String> {
            val permitida = "$pacote.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION"
            return listOf("uses-permission", "uses-permission-sdk-23")
                .flatMap { tag -> elementos(documento, tag) }
                .map { it.getAttributeNS(NS, "name") }
                .filter { it != permitida }
                .map { "permissão não permitida: $it" }
        }

        private fun exportados(documento: Document, pacote: String): List<String> {
            val exportados = COMPONENTES.flatMap { elementos(documento, it) }.filter(::estaExportado)
            return exportados.mapNotNull { componente ->
                val nome = nomeCompleto(componente.getAttributeNS(NS, "name"), pacote)
                val ehMain = componente.tagName == "activity" && nome == "$pacote.MainActivity"
                val ehProfileInstaller = componente.tagName == "receiver" &&
                    nome == "androidx.profileinstaller.ProfileInstallReceiver" &&
                    componente.getAttributeNS(NS, "permission") == "android.permission.DUMP"
                if (ehMain || ehProfileInstaller) null else "exportado: ${componente.tagName} $nome"
            }
        }

        private fun estaExportado(componente: Element): Boolean {
            val declarado = componente.getAttributeNS(NS, "exported")
            return when (declarado) {
                "true" -> true
                "false" -> false
                else -> componente.getElementsByTagName("intent-filter").length > 0
            }
        }

        private fun intentFilters(documento: Document): List<String> {
            val achados = mutableListOf<String>()
            for (filtro in elementos(documento, "intent-filter")) {
                if (filtro.getElementsByTagName("data").length > 0) achados += "intent-filter: contém <data>"
                for (acao in filhos(filtro, "action")) {
                    val nome = acao.getAttributeNS(NS, "name")
                    if (nome in ACOES_PROIBIDAS) achados += "intent-filter: ação $nome"
                }
            }
            return achados
        }

        val ACOES_PROIBIDAS = setOf(
            "android.intent.action.VIEW",
            "android.intent.action.SEND",
            "android.intent.action.SEND_MULTIPLE",
            "android.intent.action.SENDTO",
        )

        private fun nomeCompleto(nome: String, pacote: String) = if (nome.startsWith(".")) pacote + nome else nome

        private fun elementos(documento: Document, tag: String): List<Element> {
            val lista = documento.getElementsByTagName(tag)
            return (0 until lista.length).map { lista.item(it) as Element }
        }

        private fun filhos(pai: Element, tag: String): List<Element> {
            val lista = pai.childNodes
            return (0 until lista.length).map { lista.item(it) }
                .filter { it.nodeType == Node.ELEMENT_NODE && (it as Element).tagName == tag }
                .map { it as Element }
        }
    }

    private companion object {
        const val FIXTURE_VALIDA = "/fixtures/manifestos/sem-internet.xml"
        const val ANDROID_ALLOW_BACKUP_FALSE = "android:allowBackup=\"false\""
    }
}
