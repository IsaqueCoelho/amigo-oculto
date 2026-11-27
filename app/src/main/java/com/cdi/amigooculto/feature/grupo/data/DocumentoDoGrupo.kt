package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.core.storage.DocumentStore
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStore

/**
 * Onde e como o documento de grupos é aberto. O nome do arquivo é `amigo-oculto`: com a fábrica de produção em
 * `noBackupFilesDir/datastore` o documento fica em `noBackupFilesDir/datastore/amigo-oculto.json`, fora de qualquer
 * backup (T5).
 */
internal object DocumentoDoGrupo {
    const val NOME = "amigo-oculto"

    fun abrir(fabrica: FabricaDeDocumentStore): DocumentStore<DocumentoDto> =
        fabrica.abrir(NOME, DocumentoSerializer, DocumentoDto())
}
