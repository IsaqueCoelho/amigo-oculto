package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao

/**
 * Uma pessoa na lista da passagem: o id, o nome e se criou PIN para rever ([comPin], público como o "revelou", RN14);
 * nunca quem ela tirou (tela 7, "Objeto").
 */
data class PessoaDaPassagem(val id: String, val nome: String, val comPin: Boolean = false)

/**
 * O aviso de revelação interrompida (tela 13): o nome de **quem** estava com a vez (público), se ela já tinha tocado na
 * raspadinha ([jaTocou], o que faz contar como revelado) e se tem PIN para rever ([comPin], que escolhe a variante do
 * aviso: "use o PIN" ou "só refazendo o sorteio"). Nunca o nome que ela tirou.
 */
data class AvisoDeInterrupcao(val nome: String, val jaTocou: Boolean, val comPin: Boolean = false)

/**
 * O que a Passagem mostra: o nome do [grupo][nomeDoGrupo], quem ainda não revelou ([pendentes], A→Z), quem já revelou
 * ([reveladas], A→Z) e o [aviso][interrupcao] da última vez interrompida, se houver. [revelaram] e [total] são o "N de
 * M". Não há par em lugar nenhum desta lista.
 */
data class Passagem(
    val grupoId: String,
    val nomeDoGrupo: String,
    val pendentes: List<PessoaDaPassagem>,
    val reveladas: List<PessoaDaPassagem>,
    val interrupcao: AvisoDeInterrupcao?,
) {
    val revelaram: Int get() = reveladas.size

    val total: Int get() = pendentes.size + reveladas.size

    /** "Primeira vez" da Passagem (decisão do tech-lead da W1): ninguém revelou ainda. */
    val primeiraVez: Boolean get() = reveladas.isEmpty()
}

/** Para onde o grupo leva quem chega à Passagem. */
sealed interface EtapaDaPassagem {
    /** Ainda há quem revelar: a lista da [passagem]. */
    data class EmCurso(val passagem: Passagem) : EtapaDaPassagem

    /** N = M: não há Passagem, o destino é o Fim ([nomeDoGrupo] é o do kicker dele). */
    data class Concluida(val nomeDoGrupo: String, val total: Int) : EtapaDaPassagem

    /** O grupo não existe (mais) ou ainda não foi sorteado: não há passagem a mostrar. */
    data object Indisponivel : EtapaDaPassagem
}

/**
 * Monta a Passagem a partir do modelo de leitura [Grupo], que não tem pares (ADR-4): pendentes A→Z, quem já revelou
 * A→Z e o N de M. Com N = M o destino é o Fim. O aviso de interrupção só vale se o sinal bate com o que o grupo diz
 * (quem "já tocou" está entre os que revelaram, e quem "não tocou" ainda está pendente); um sinal velho é ignorado.
 */
class ObterPassagem {
    operator fun invoke(grupo: Grupo?): EtapaDaPassagem {
        if (grupo == null) return EtapaDaPassagem.Indisponivel
        return when (val situacao = grupo.situacao) {
            Situacao.Montando -> EtapaDaPassagem.Indisponivel

            is Situacao.Concluido -> EtapaDaPassagem.Concluida(grupo.nome, grupo.participantes.size)

            is Situacao.Sorteado -> {
                val ordem = compareBy<PessoaDaPassagem, String>(String.CASE_INSENSITIVE_ORDER) { it.nome }
                    .thenBy { it.id }
                val gente = grupo.participantes.map { PessoaDaPassagem(it.id, it.nome, it.id in situacao.comPin) }
                    .sortedWith(ordem)
                val (reveladas, pendentes) = gente.partition { it.id in situacao.revelados }
                EtapaDaPassagem.EmCurso(
                    Passagem(
                        grupoId = grupo.id,
                        nomeDoGrupo = grupo.nome,
                        pendentes = pendentes,
                        reveladas = reveladas,
                        interrupcao = situacao.interrupcaoEm(gente),
                    ),
                )
            }
        }
    }

    private fun Situacao.Sorteado.interrupcaoEm(gente: List<PessoaDaPassagem>): AvisoDeInterrupcao? {
        val vez = vezEmAndamento ?: return null
        val pessoa = gente.firstOrNull { it.id == vez.participanteId }
        return pessoa?.takeIf { (it.id in revelados) == vez.jaTocou }
            ?.let { AvisoDeInterrupcao(it.nome, vez.jaTocou, comPin = it.comPin) }
    }
}
