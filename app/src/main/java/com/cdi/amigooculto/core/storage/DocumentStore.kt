package com.cdi.amigooculto.core.storage

import kotlinx.coroutines.flow.Flow

/**
 * Armazenamento de um documento inteiro, lido e gravado de uma vez. Genérico de propósito: não conhece o
 * esquema do produto (o documento de grupos nasce na TASK-012, em cima desta interface).
 *
 * Falhas de disco (`IOException`) saem de [atualizar] sem embrulho: quem transforma erro de armazenamento em
 * erro do produto é o datasource da feature, e só ele.
 */
interface DocumentStore<T> {
    /** Valor corrente; emite de novo a cada [atualizar]. Sem arquivo, ou com arquivo corrompido, é o valor padrão. */
    val dados: Flow<T>

    /**
     * Aplica [transformacao] ao valor corrente e persiste o resultado antes de retornar. As chamadas são
     * serializadas: cada uma enxerga o resultado da anterior. Se a gravação falhar, o valor anterior continua.
     */
    suspend fun atualizar(transformacao: (T) -> T)
}
