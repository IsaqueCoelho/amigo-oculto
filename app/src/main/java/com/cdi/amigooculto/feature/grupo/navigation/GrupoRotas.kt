package com.cdi.amigooculto.feature.grupo.navigation

import kotlinx.serialization.Serializable

/** Rotas da feature grupo (ADR-8). Só ids: nenhum dado do grupo, e nunca segredo, viaja na rota. */
@Serializable
sealed interface GrupoRotas {
    /** A abertura (S9): sem UI, decide a etapa do grupo mais recente e leva a ela. Sai da pilha ao decidir. */
    @Serializable
    data object Inicio : GrupoRotas

    /** "Meus grupos" (tela 1): a lista dos grupos guardados e a raiz da pilha. Sem argumento (ADR-8). */
    @Serializable
    data object ListaGrupos : GrupoRotas

    @Serializable
    data object NovoGrupo : GrupoRotas

    @Serializable
    data class Participantes(val grupoId: String) : GrupoRotas

    /** "Quem não se tira" (tela 5): só o id do grupo; o modo só leitura vem da `Situacao`, nunca da rota. */
    @Serializable
    data class Restricoes(val grupoId: String) : GrupoRotas

    /** "Editar grupo": o mesmo formulário do Novo grupo, com o nome e a troca do grupo [grupoId] (só o id viaja). */
    @Serializable
    data class Troca(val grupoId: String) : GrupoRotas
}
