package com.cdi.amigooculto.feature.grupo.domain

import kotlinx.coroutines.flow.Flow

/** Todos os grupos, só no modelo de leitura. */
class ObservarGrupos(private val repositorio: GrupoRepository) {
    operator fun invoke(): Flow<List<Grupo>> = repositorio.observarGrupos()
}

/** Um grupo, só no modelo de leitura; nulo se ele não existe (mais). */
class ObservarGrupo(private val repositorio: GrupoRepository) {
    operator fun invoke(grupoId: String): Flow<Grupo?> = repositorio.observar(grupoId)
}
