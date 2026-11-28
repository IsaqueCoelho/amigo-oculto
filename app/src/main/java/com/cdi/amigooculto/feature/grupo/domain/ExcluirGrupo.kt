package com.cdi.amigooculto.feature.grupo.domain

/**
 * Apaga o grupo e tudo que é dele: nomes, duplas, troca, pares, seed, credenciais de PIN e tentativas (RN11). É o
 * "Apagar grupo" do ⋮ do Grupo (S15): sem "Desfazer", o documento não guarda nada do grupo depois disto.
 */
class ExcluirGrupo(private val repositorio: GrupoRepository) {
    suspend operator fun invoke(grupoId: String): ResultadoGrupo<Unit> = repositorio.excluir(grupoId)
}
