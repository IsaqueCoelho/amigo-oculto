package com.cdi.amigooculto.feature.grupo.navigation

import kotlinx.serialization.Serializable

/** Rotas da feature grupo (ADR-8). Só ids: nenhum dado do grupo, e nunca segredo, viaja na rota. */
@Serializable
sealed interface GrupoRotas {
    @Serializable
    data object Inicio : GrupoRotas

    @Serializable
    data object NovoGrupo : GrupoRotas

    @Serializable
    data class Participantes(val grupoId: String) : GrupoRotas
}
