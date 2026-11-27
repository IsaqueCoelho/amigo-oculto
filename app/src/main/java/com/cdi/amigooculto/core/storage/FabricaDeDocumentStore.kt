package com.cdi.amigooculto.core.storage

import kotlinx.coroutines.CoroutineScope
import kotlinx.serialization.KSerializer
import okio.FileSystem
import okio.Path

/**
 * Abre o [DocumentStore] de um documento pelo [nome]. É o que o composition root entrega a cada feature: quem decide
 * onde os bytes moram (arquivo em produção, memória no e2e) é o container, e o esquema do documento continua sendo
 * da feature, que passa o [serializador] e o [valorPadrao]. Genérico: não conhece nenhum documento do produto.
 *
 * Um nome é aberto uma vez por processo (o DataStore proíbe duas instâncias do mesmo arquivo).
 */
interface FabricaDeDocumentStore {
    fun <T : Any> abrir(nome: String, serializador: KSerializer<T>, valorPadrao: T): DocumentStore<T>
}

/** Produção: cada documento é o arquivo `<diretorio>/<nome>.json`, no [DataStoreDocumentStore]. */
class FabricaDeDocumentStoreEmArquivo(
    private val diretorio: Path,
    private val escopo: CoroutineScope,
    private val sistemaDeArquivos: FileSystem = FileSystem.SYSTEM,
) : FabricaDeDocumentStore {
    override fun <T : Any> abrir(nome: String, serializador: KSerializer<T>, valorPadrao: T): DocumentStore<T> =
        DataStoreDocumentStore(
            serializador = serializador,
            valorPadrao = valorPadrao,
            caminho = diretorio / "$nome.json",
            escopo = escopo,
            sistemaDeArquivos = sistemaDeArquivos,
        )
}

/** Testes de apresentação e e2e hermético: nenhum arquivo é tocado, e cada fábrica nova começa com tudo vazio. */
class FabricaDeDocumentStoreEmMemoria : FabricaDeDocumentStore {
    override fun <T : Any> abrir(nome: String, serializador: KSerializer<T>, valorPadrao: T): DocumentStore<T> =
        DocumentStoreEmMemoria(valorPadrao)
}
