package com.cdi.amigooculto.domain

/** Por que uma edição de participantes ou restrições foi recusada. */
enum class ErroEdicao {
    NOME_VAZIO,
    NOME_MUITO_LONGO,
    NOME_REPETIDO,
    LIMITE_PARTICIPANTES,
    PARTICIPANTE_INEXISTENTE,
    RESTRICAO_CONSIGO_MESMO,
    RESTRICAO_REPETIDA,
}

sealed interface ResultadoEdicao {
    data class Ok(val rascunho: RascunhoGrupo) : ResultadoEdicao
    data class Erro(val erro: ErroEdicao) : ResultadoEdicao
}

/** Restrição como aparece na tela: [mutua] junta "A não tira B" e "B não tira A" num item só. */
data class RestricaoExibida(val quem: String, val naoPodeTirar: String, val mutua: Boolean)

/**
 * Participantes e restrições em edição. Imutável: cada operação devolve um novo rascunho
 * ou o erro que impediu a mudança.
 */
data class RascunhoGrupo(
    val participantes: List<Participante> = emptyList(),
    val restricoes: List<Restricao> = emptyList(),
) {
    fun adicionarParticipante(id: String, nome: String): ResultadoEdicao {
        if (participantes.size >= RegrasGrupo.MAX_PARTICIPANTES) return ResultadoEdicao.Erro(ErroEdicao.LIMITE_PARTICIPANTES)
        validarNome(nome, ignorarId = null)?.let { return ResultadoEdicao.Erro(it) }
        return ResultadoEdicao.Ok(copy(participantes = participantes + Participante(id, Nomes.limpar(nome))))
    }

    fun renomearParticipante(id: String, nome: String): ResultadoEdicao {
        if (participantes.none { it.id == id }) return ResultadoEdicao.Erro(ErroEdicao.PARTICIPANTE_INEXISTENTE)
        validarNome(nome, ignorarId = id)?.let { return ResultadoEdicao.Erro(it) }
        val limpo = Nomes.limpar(nome)
        return ResultadoEdicao.Ok(copy(participantes = participantes.map { if (it.id == id) it.copy(nome = limpo) else it }))
    }

    /** Remove a pessoa e todas as restrições em que ela aparece. */
    fun removerParticipante(id: String): RascunhoGrupo = copy(
        participantes = participantes.filterNot { it.id == id },
        restricoes = restricoes.filterNot { it.quem == id || it.naoPodeTirar == id },
    )

    fun adicionarRestricao(quem: String, naoPodeTirar: String, nosDoisSentidos: Boolean): ResultadoEdicao {
        val ids = participantes.map { it.id }.toSet()
        if (quem !in ids || naoPodeTirar !in ids) return ResultadoEdicao.Erro(ErroEdicao.PARTICIPANTE_INEXISTENTE)
        if (quem == naoPodeTirar) return ResultadoEdicao.Erro(ErroEdicao.RESTRICAO_CONSIGO_MESMO)
        val novas = buildList {
            add(Restricao(quem, naoPodeTirar))
            if (nosDoisSentidos) add(Restricao(naoPodeTirar, quem))
        }.filterNot { it in restricoes }
        if (novas.isEmpty()) return ResultadoEdicao.Erro(ErroEdicao.RESTRICAO_REPETIDA)
        return ResultadoEdicao.Ok(copy(restricoes = restricoes + novas))
    }

    /** Remove a restrição exibida; se ela for mútua, remove os dois sentidos. */
    fun removerRestricao(item: RestricaoExibida): RascunhoGrupo {
        val alvo = buildSet {
            add(Restricao(item.quem, item.naoPodeTirar))
            if (item.mutua) add(Restricao(item.naoPodeTirar, item.quem))
        }
        return copy(restricoes = restricoes.filterNot { it in alvo })
    }

    /** Agrupa as restrições para exibição, na ordem em que foram criadas. */
    fun restricoesExibidas(): List<RestricaoExibida> {
        val conjunto = restricoes.toSet()
        val jaExibidas = mutableSetOf<Restricao>()
        return restricoes.mapNotNull { r ->
            if (r in jaExibidas) return@mapNotNull null
            val inversa = Restricao(r.naoPodeTirar, r.quem)
            val mutua = inversa in conjunto
            jaExibidas += r
            if (mutua) jaExibidas += inversa
            RestricaoExibida(r.quem, r.naoPodeTirar, mutua)
        }
    }

    private fun validarNome(nome: String, ignorarId: String?): ErroEdicao? {
        val limpo = Nomes.limpar(nome)
        return when {
            limpo.isEmpty() -> ErroEdicao.NOME_VAZIO
            limpo.length > RegrasGrupo.MAX_NOME_PARTICIPANTE -> ErroEdicao.NOME_MUITO_LONGO
            participantes.any { it.id != ignorarId && Nomes.chave(it.nome) == Nomes.chave(limpo) } -> ErroEdicao.NOME_REPETIDO
            else -> null
        }
    }
}
