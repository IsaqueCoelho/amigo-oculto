package com.cdi.amigooculto.testsupport

import org.w3c.dom.Document
import org.w3c.dom.Element
import org.w3c.dom.Node
import org.xml.sax.InputSource
import java.io.File
import java.io.StringReader
import javax.xml.XMLConstants
import javax.xml.parsers.DocumentBuilderFactory

const val NS_ANDROID = "http://schemas.android.com/apk/res/android"
const val NS_TOOLS = "http://schemas.android.com/tools"

/** Raiz de `src/main` do app (a pasta que tem `AndroidManifest.xml` e `res/`), a partir da propriedade do Gradle. */
fun raizDoMain(): File {
    val fontes = requireNotNull(System.getProperty("amigo.src.main")) { "amigo.src.main ausente" }
    return requireNotNull(File(fontes).parentFile) { "amigo.src.main sem pasta pai: $fontes" }
}

/** XML com namespaces, sem DTD nem entidades externas. */
fun carregarXml(texto: String): Document {
    val fabrica = DocumentBuilderFactory.newInstance()
    fabrica.isNamespaceAware = true
    fabrica.setFeature(XMLConstants.FEATURE_SECURE_PROCESSING, true)
    fabrica.setFeature("http://apache.org/xml/features/disallow-doctype-decl", true)
    return fabrica.newDocumentBuilder().parse(InputSource(StringReader(texto)))
}

fun carregarXml(arquivo: File): Document = carregarXml(arquivo.readText())

/** Todos os elementos [tag] do documento, em ordem. */
fun Document.elementos(tag: String): List<Element> {
    val lista = getElementsByTagName(tag)
    return (0 until lista.length).map { lista.item(it) as Element }
}

/** Filhos diretos [tag] (ou todos os filhos elemento, sem [tag]). */
fun Element.filhos(tag: String? = null): List<Element> {
    val lista = childNodes
    return (0 until lista.length).map { lista.item(it) }
        .filter { it.nodeType == Node.ELEMENT_NODE }
        .map { it as Element }
        .filter { tag == null || it.tagName == tag }
}
