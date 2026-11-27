package com.cdi.amigooculto.feature.grupo.domain

import kotlinx.coroutines.flow.Flow

/**
 * O contrato de armazenamento dos grupos (ADR-4). As leituras devolvem só o modelo de leitura [Grupo]: pares e seed
 * só aparecem dentro de [alterar], e só a uma função de domínio. Toda falha vira [ErroGrupo], nunca exceção.
 */
interface GrupoRepository {
    /** Todos os grupos, na ordem em que foram criados; emite de novo a cada mudança. */
    fun observarGrupos(): Flow<List<Grupo>>

    /** O grupo [id], ou nulo se não existe (ou foi excluído); emite de novo a cada mudança. */
    fun observar(id: String): Flow<Grupo?>

    /** Guarda um grupo novo. */
    suspend fun criar(grupo: GrupoCompleto): ResultadoGrupo<Unit>

    /**
     * Lê o grupo [id], deixa [transformacao] decidir e, se ela [Alteracao.Aplicar], grava o resultado: tudo atômico
     * e serializado com as outras alterações (duas `revelar` ao mesmo tempo: uma aplica, a outra vê o resultado da
     * primeira). [transformacao] deve ser pura e rápida: roda sob a trava do armazenamento. Grupo inexistente é
     * [ErroGrupo.NaoEncontrado]; falha de gravação é [ErroGrupo.FalhaAoSalvar] e o documento anterior fica intacto.
     */
    suspend fun <R> alterar(id: String, transformacao: (GrupoCompleto) -> Alteracao<R>): ResultadoGrupo<R>

    /** Apaga o grupo [id] e tudo que é dele: pares, seed e PINs (RN11). Apagar o que não existe também dá certo. */
    suspend fun excluir(id: String): ResultadoGrupo<Unit>
}
