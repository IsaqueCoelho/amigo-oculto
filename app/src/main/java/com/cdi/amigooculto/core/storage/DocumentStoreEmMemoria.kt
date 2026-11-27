package com.cdi.amigooculto.core.storage

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * [DocumentStore] sem disco, para testes de apresentação e para o e2e hermético: o container de teste o usa
 * no lugar do armazenamento em arquivo e o devolve ao estado inicial com [limpar] antes de cada teste.
 */
class DocumentStoreEmMemoria<T>(private val inicial: T) : DocumentStore<T> {
    private val estado = MutableStateFlow(inicial)
    private val trava = Mutex()

    override val dados: Flow<T> = estado.asStateFlow()

    override suspend fun atualizar(transformacao: (T) -> T) {
        trava.withLock { estado.value = transformacao(estado.value) }
    }

    /** Volta ao valor inicial. Só para o ciclo de vida do teste; não concorre com [atualizar]. */
    fun limpar() {
        estado.value = inicial
    }
}
