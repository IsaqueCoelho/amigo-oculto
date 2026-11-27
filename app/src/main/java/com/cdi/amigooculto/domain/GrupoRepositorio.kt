package com.cdi.amigooculto.domain

import kotlinx.coroutines.flow.Flow

/** Onde os grupos ficam guardados. A implementação real grava só no aparelho. */
interface GrupoRepositorio {
    /** Todos os grupos, do mais novo para o mais antigo. Emite [FalhaArmazenamento] se os dados não puderem ser lidos. */
    fun observarGrupos(): Flow<List<Grupo>>

    /** Um grupo; emite null se ele não existir (por exemplo, depois de excluído). */
    fun observarGrupo(id: String): Flow<Grupo?>

    suspend fun salvar(grupo: Grupo)

    /**
     * Lê o grupo, aplica [transformar] e grava o resultado, sem que outra escrita aconteça no meio.
     * Devolve o grupo gravado, ou null se ele não existir.
     */
    suspend fun atualizar(id: String, transformar: (Grupo) -> Grupo): Grupo?

    suspend fun excluir(id: String)
}

/** Erro ao ler ou gravar os dados no aparelho. */
class FalhaArmazenamento(mensagem: String, causa: Throwable? = null) : Exception(mensagem, causa)
