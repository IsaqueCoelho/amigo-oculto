package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import kotlinx.coroutines.flow.first

/** O que se sabe, antes de qualquer segredo, sobre a vez de uma pessoa. Só nomes públicos. */
sealed interface DadosDaVez {
    /**
     * A pessoa [nome] ainda não revelou: dá para chamá-la à vez. [ultimaPendente] diz que ela é a única que falta,
     * então revelar fecha a rodada (o destino ao sair é o Fim).
     */
    data class Pronta(val nome: String, val ultimaPendente: Boolean) : DadosDaVez

    /** A pessoa [nome] já revelou (rota velha, recriação, processo morto): a vez não existe mais. */
    data class JaRevelou(val nome: String) : DadosDaVez

    /** O grupo ou a pessoa não existe, ou o grupo não foi sorteado. */
    data object Indisponivel : DadosDaVez
}

/** Lê o grupo uma vez e diz em que pé está a vez de [participanteId]: nada aqui consulta par. */
class ObterVez(private val repositorio: GrupoRepository) {
    suspend operator fun invoke(grupoId: String, participanteId: String): DadosDaVez {
        val grupo = repositorio.observar(grupoId).first()
        val pessoa = grupo?.participantes?.firstOrNull { it.id == participanteId }
        if (grupo == null || pessoa == null) return DadosDaVez.Indisponivel
        return when (val situacao = grupo.situacao) {
            Situacao.Montando -> DadosDaVez.Indisponivel

            is Situacao.Concluido -> DadosDaVez.JaRevelou(pessoa.nome)

            is Situacao.Sorteado -> if (pessoa.id in situacao.revelados) {
                DadosDaVez.JaRevelou(pessoa.nome)
            } else {
                val faltam = grupo.participantes.size - situacao.revelados.size
                DadosDaVez.Pronta(pessoa.nome, ultimaPendente = faltam == 1)
            }
        }
    }
}
