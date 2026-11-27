package com.cdi.amigooculto.feature.grupo.domain

/** Para onde a abertura do app leva (S9). */
sealed interface EtapaInicial {
    /** Lista de grupos: ainda não há nenhum, ou o mais recente já terminou. */
    data object MeusGrupos : EtapaInicial

    /** A montagem do grupo [grupoId] (ainda sem sorteio). */
    data class Montagem(val grupoId: String) : EtapaInicial

    /** A passagem do celular do grupo [grupoId] (sorteado, com gente por revelar). */
    data class Passagem(val grupoId: String) : EtapaInicial
}

/**
 * A abertura do app retoma o grupo de `atualizadoEm` mais recente (S9): sorteado com pendentes vai à passagem,
 * montando vai ao grupo, concluído ou nenhum vai a Meus grupos. Se dois empatam, vale o que vem mais adiante na
 * lista (o criado depois).
 */
class ObterEtapaInicial {
    operator fun invoke(grupos: List<Grupo>): EtapaInicial {
        val maisRecente = grupos.withIndex().maxWithOrNull(compareBy({ it.value.atualizadoEm }, { it.index }))?.value
        return when (maisRecente?.situacao) {
            is Situacao.Montando -> EtapaInicial.Montagem(maisRecente.id)
            is Situacao.Sorteado -> EtapaInicial.Passagem(maisRecente.id)
            is Situacao.Concluido, null -> EtapaInicial.MeusGrupos
        }
    }
}
