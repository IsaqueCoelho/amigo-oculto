package com.cdi.amigooculto.core.storage

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.core.okio.OkioSerializer
import androidx.datastore.core.okio.OkioStorage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.KSerializer
import kotlinx.serialization.json.Json
import okio.BufferedSink
import okio.BufferedSource
import okio.FileSystem
import okio.Path

/**
 * [DocumentStore] em um arquivo JSON, sobre `DataStore` com `OkioStorage`: a gravação vai a um arquivo
 * temporário e só então o substitui, então uma falha no meio deixa o documento antigo intacto e nenhum
 * temporário sobra. Arquivo ilegível vira [valorPadrao]; nenhuma exceção sobe na abertura.
 *
 * [dados] só publica o que já foi gravado. O cache do DataStore 1.3.0 troca de valor antes de o arquivo
 * temporário ser movido para o lugar do documento: se esse último passo falha, ele fica com um valor que o
 * disco não tem, e uma nova tentativa da mesma alteração seria tomada por "nada a gravar". Por isso este tipo
 * guarda o último valor gravado, transforma sempre a partir dele e, depois de uma falha, repõe o cache do
 * DataStore antes da próxima alteração.
 *
 * Uma instância por arquivo e por processo (o DataStore proíbe duas): o composition root a cria.
 */
class DataStoreDocumentStore<T : Any>(
    serializador: KSerializer<T>,
    valorPadrao: T,
    caminho: Path,
    escopo: CoroutineScope,
    sistemaDeArquivos: FileSystem = FileSystem.SYSTEM,
    json: Json = JSON_PADRAO,
) : DocumentStore<T> {
    private val dataStore: DataStore<T> = DataStoreFactory.create(
        storage = OkioStorage(sistemaDeArquivos, SerializadorJson(serializador, valorPadrao, json)) { caminho },
        corruptionHandler = ReplaceFileCorruptionHandler { valorPadrao },
        scope = escopo,
    )
    private val trava = Mutex()
    private val gravado = MutableStateFlow<T?>(null)
    private var cacheSuspeito = false

    override val dados: Flow<T> = flow {
        trava.withLock { lerGravado() }
        emitAll(gravado.filterNotNull())
    }

    override suspend fun atualizar(transformacao: (T) -> T) {
        trava.withLock {
            val atual = lerGravado()
            if (cacheSuspeito) {
                dataStore.updateData { atual }
                cacheSuspeito = false
            }
            cacheSuspeito = true
            val novo = dataStore.updateData { transformacao(atual) }
            cacheSuspeito = false
            gravado.value = novo
        }
    }

    /** Chamar com [trava]. Só a primeira chamada lê o disco. */
    private suspend fun lerGravado(): T = gravado.value ?: dataStore.data.first().also { gravado.value = it }

    companion object {
        /** Formato do documento (ADR-3): campo novo e opcional não exige migração, campo desconhecido é ignorado. */
        val JSON_PADRAO: Json = Json {
            ignoreUnknownKeys = true
            explicitNulls = false
            encodeDefaults = true
        }
    }
}

internal class SerializadorJson<T : Any>(
    private val serializador: KSerializer<T>,
    override val defaultValue: T,
    private val json: Json,
) : OkioSerializer<T> {
    override suspend fun readFrom(source: BufferedSource): T = try {
        json.decodeFromString(serializador, source.readUtf8())
    } catch (_: IllegalArgumentException) {
        // SerializationException é um IllegalArgumentException, como a violação de `require` do modelo. T6: a causa
        // não é encadeada; a mensagem do kotlinx.serialization cita um trecho do JSON lido.
        throw CorruptionException("Documento ilegível.")
    }

    override suspend fun writeTo(t: T, sink: BufferedSink) {
        sink.writeUtf8(json.encodeToString(serializador, t))
    }
}
