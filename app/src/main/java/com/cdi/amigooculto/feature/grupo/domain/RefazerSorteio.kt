package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Aplicar
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Recusar

/**
 * "Refazer sorteio" (tela 11, S16): o grupo volta à montagem (D8 = A) e o sorteio some inteiro, numa só `alterar`
 * (RN10): pares, seed, quem já revelou, as credenciais e as tentativas de PIN de cada pessoa e o sinal de vez
 * interrompida moram dentro do [SorteioSelado], então saem todos juntos e o próximo documento gravado não tem mais
 * rastro deles (T13, T17). O grupo, a lista, as duplas e a troca ficam; a lista volta a poder mudar e o próximo
 * [SortearGrupo] gera uma seed nova (RN9), então os pares são outros. Num grupo ainda em montagem não há o que
 * refazer ([ErroGrupo.GrupoNaoSorteado]). Sem PIN do organizador: ele é da W3 (D10).
 */
class RefazerSorteio(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(grupoId: String): ResultadoGrupo<Unit> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.refazerSorteio(agora) }
    }
}

/** O grupo sem sorteio nenhum (ADR-13: o `SorteioSelado` leva tudo que é do sorteio), ou a recusa se ainda não havia. */
internal fun GrupoCompleto.refazerSorteio(agora: Long): Alteracao<Unit> =
    if (sorteio == null) {
        Recusar(ErroGrupo.GrupoNaoSorteado)
    } else {
        Aplicar(copy(sorteio = null, atualizadoEm = agora), Unit)
    }
