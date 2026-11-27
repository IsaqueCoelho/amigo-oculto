package com.cdi.amigooculto.feature.grupo.domain

/** Apaga o grupo e tudo que é dele: pares, seed e PINs (RN11). Serve também ao "Começar outro grupo" (S10). */
class ExcluirGrupo(private val repositorio: GrupoRepository) {
    suspend operator fun invoke(grupoId: String): ResultadoGrupo<Unit> = repositorio.excluir(grupoId)
}
