package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Sorteador

/**
 * Sorteia o grupo (S4). O `Sorteador` roda dentro da alteração atômica e os pares ficam selados no grupo: o que
 * volta é só `Unit` ou o erro. A seed vem da porta [GeradorDeSeed] (RN9).
 */
class SortearGrupo(
    private val repositorio: GrupoRepository,
    private val sorteador: Sorteador,
    private val geradorDeSeed: GeradorDeSeed,
    private val relogio: Relogio,
) {
    suspend operator fun invoke(grupoId: String): ResultadoGrupo<Unit> {
        val seed = geradorDeSeed.nova()
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.sortear(sorteador, seed, agora) }
    }
}
