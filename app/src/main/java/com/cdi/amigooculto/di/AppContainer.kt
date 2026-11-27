package com.cdi.amigooculto.di

import com.cdi.amigooculto.core.storage.FabricaDeDocumentStore
import com.cdi.amigooculto.domain.Sorteador
import com.cdi.amigooculto.feature.grupo.di.GrupoModule
import com.cdi.amigooculto.feature.revelacao.di.RevelacaoModule

/**
 * Única composition root do app (ADR-9): recebe os insumos genéricos, a [FabricaDeDocumentStore] (onde os documentos
 * moram: arquivo em produção, memória no e2e) e o [Sorteador], cria os módulos das features e é o único lugar que
 * sabe como se ligam. Sem regra, sem tela e sem datasource aqui: o esquema do documento é da feature grupo, que o
 * abre pelo seu módulo; a revelação recebe só o contrato `GrupoRepository`.
 */
class AppContainer(documentos: FabricaDeDocumentStore, sorteador: Sorteador) {
    val grupo: GrupoModule = GrupoModule(documentos, sorteador)
    val revelacao: RevelacaoModule = RevelacaoModule(grupo.repositorio)
}
