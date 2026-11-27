package com.cdi.amigooculto.domain

import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** Limites e regras gerais de um grupo. */
object RegrasGrupo {
    const val MIN_PARTICIPANTES = 3
    const val MAX_PARTICIPANTES = 100
    const val MAX_NOME_PARTICIPANTE = 40
    const val MAX_NOME_GRUPO = 50
    const val MAX_LOCAL = 120
}

/** Um grupo de amigo oculto, com seus participantes, restrições e, se já houve, o sorteio. */
data class Grupo(
    val id: String,
    val nome: String,
    val criadoEm: Instant,
    val participantes: List<Participante> = emptyList(),
    val restricoes: List<Restricao> = emptyList(),
    val detalhes: DetalhesTroca = DetalhesTroca(),
    val sorteio: Sorteio? = null,
) {
    fun participante(id: String): Participante? = participantes.firstOrNull { it.id == id }

    /**
     * Aplica uma edição ao grupo. Se a lista de participantes ou as restrições mudarem, o sorteio
     * antigo deixa de valer e é apagado. Renomear alguém não muda o sorteio.
     */
    fun editado(nome: String, detalhes: DetalhesTroca, rascunho: RascunhoGrupo): Grupo {
        val invalida = alteracaoInvalidaSorteio(rascunho)
        return copy(
            nome = Nomes.limpar(nome),
            detalhes = detalhes,
            participantes = rascunho.participantes,
            restricoes = rascunho.restricoes,
            sorteio = if (invalida) null else sorteio,
        )
    }

    /** Diz se trocar os participantes e as restrições por [rascunho] apagaria o sorteio atual. */
    fun alteracaoInvalidaSorteio(rascunho: RascunhoGrupo): Boolean {
        if (sorteio == null) return false
        val mesmosParticipantes = participantes.map { it.id }.toSet() == rascunho.participantes.map { it.id }.toSet()
        val mesmasRestricoes = restricoes.toSet() == rascunho.restricoes.toSet()
        return !(mesmosParticipantes && mesmasRestricoes)
    }
}

/** Informações da troca de presentes. Todas são opcionais. */
data class DetalhesTroca(
    val data: LocalDate? = null,
    val hora: LocalTime? = null,
    val local: String = "",
    val valorSugeridoCentavos: Long? = null,
)

/**
 * Resultado de um sorteio já feito.
 * [pares] liga o id de quem tira ao id de quem foi tirado; [revelacoes] guarda quem já viu o próprio resultado.
 */
data class Sorteio(
    val pares: Map<String, String>,
    val realizadoEm: Instant,
    val revelacoes: Map<String, Revelacao> = emptyMap(),
) {
    fun situacao(participanteId: String): SituacaoRevelacao {
        val revelacao = revelacoes[participanteId] ?: return SituacaoRevelacao.NAO_VIU
        return if (revelacao.pin == null) SituacaoRevelacao.VIU_SEM_PIN else SituacaoRevelacao.VIU_COM_PIN
    }

    fun quantosViram(): Int = revelacoes.keys.count { it in pares }

    /** Marca que [participanteId] viu o resultado. Não apaga um PIN já criado. */
    fun comRevelacao(participanteId: String, momento: Instant): Sorteio {
        if (revelacoes.containsKey(participanteId)) return this
        return copy(revelacoes = revelacoes + (participanteId to Revelacao(vistoEm = momento)))
    }

    fun comPin(participanteId: String, pin: PinProtegido): Sorteio {
        val atual = revelacoes[participanteId] ?: return this
        return copy(revelacoes = revelacoes + (participanteId to atual.copy(pin = pin)))
    }
}

enum class SituacaoRevelacao { NAO_VIU, VIU_SEM_PIN, VIU_COM_PIN }

data class Revelacao(val vistoEm: Instant, val pin: PinProtegido? = null)

/** PIN guardado só como hash com sal; o PIN em si nunca é salvo. */
data class PinProtegido(val sal: String, val hash: String)
