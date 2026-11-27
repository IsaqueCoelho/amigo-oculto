package com.cdi.amigooculto.feature.grupo.domain

/**
 * O que a política diz de quem tenta rever com PIN: [Livre] (pode tentar; [Livre.restantes] erros até o próximo
 * bloqueio) ou [Bloqueado] até uma marca do relógio monotônico (RN13).
 */
sealed interface EstadoDoBloqueio {
    data class Livre(val restantes: Int) : EstadoDoBloqueio

    data class Bloqueado(val ate: MarcaMonotonica) : EstadoDoBloqueio
}

/** O estado do bloqueio e as [tentativas] que o domínio deve guardar depois de avaliá-lo (ver [PoliticaDeBloqueio]). */
data class AvaliacaoDoBloqueio(val estado: EstadoDoBloqueio, val tentativas: TentativasPin)

/**
 * A política de bloqueio do PIN para rever (RN13, ADR-13, T24, T28), só funções puras e só relógio monotônico:
 * bloqueado ⇔ `erros ≥ 3 ∧ erros % 3 = 0 ∧ agora < ultimoErro + 30 s × 2^(min(erros / 3, 11) − 1)`. Só múltiplos de 3
 * bloqueiam; a cada 3 erros a espera dobra, até o teto de 30 s × 2^10 (≈ 8,5 h), que existe só contra overflow e
 * bloqueio eterno. Nada aqui lê relógio nenhum: o chamador entrega o [agora] do `RelogioMonotonico`.
 */
object PoliticaDeBloqueio {
    /** De quantos em quantos erros seguidos o bloqueio acontece. */
    const val ERROS_POR_BLOQUEIO = 3

    /** A primeira espera (3 erros): 30 s. */
    const val ESPERA_INICIAL_MS = 30_000L

    private const val EXPOENTE_MAXIMO = 10

    /** O mesmo que `min(erros / 3, 11) − 1`: o teto vale a partir do 11º bloqueio. */
    private const val BLOQUEIOS_ATE_O_TETO = EXPOENTE_MAXIMO + 1

    /** O teto da espera: 30 s × 2^10, atingido a partir de 33 erros. */
    const val ESPERA_MAXIMA_MS = ESPERA_INICIAL_MS shl EXPOENTE_MAXIMO

    /** Esta contagem de erros bloqueia (3, 6, 9…)? Qualquer outra deixa tentar. */
    fun bloqueia(erros: Int): Boolean = erros >= ERROS_POR_BLOQUEIO && erros % ERROS_POR_BLOQUEIO == 0

    /** Quantos erros faltam até o próximo bloqueio: 3, 2 ou 1. */
    fun restantes(erros: Int): Int = ERROS_POR_BLOQUEIO - erros.coerceAtLeast(0) % ERROS_POR_BLOQUEIO

    /** A espera, em ms, de quem chegou a [erros] erros: 0 abaixo de 3; 30 s, 60 s, 120 s… até o teto, sem overflow. */
    fun esperaMs(erros: Int): Long = if (erros < ERROS_POR_BLOQUEIO) {
        0L
    } else {
        ESPERA_INICIAL_MS shl (minOf(erros / ERROS_POR_BLOQUEIO, BLOQUEIOS_ATE_O_TETO) - 1)
    }

    /**
     * Conta mais um erro de [tentativas], cometido em [agora]. A contagem não passa de `Int.MAX_VALUE`.
     */
    fun registrarErro(tentativas: TentativasPin, agora: MarcaMonotonica): TentativasPin =
        TentativasPin(erros = if (tentativas.erros == Int.MAX_VALUE) Int.MAX_VALUE else tentativas.erros + 1, agora)

    /**
     * Avalia [tentativas] em [agora]. Se a contagem bloqueia mas o último erro é de outro boot (a marca não é do
     * mesmo relógio monotônico), ou não existe, ou parece no futuro, o bloqueio recomeça inteiro em [agora] e a
     * [AvaliacaoDoBloqueio.tentativas] devolvida traz essa marca nova, para o chamador gravá-la.
     */
    fun avaliar(tentativas: TentativasPin, agora: MarcaMonotonica): AvaliacaoDoBloqueio {
        val erros = tentativas.erros
        if (!bloqueia(erros)) return AvaliacaoDoBloqueio(EstadoDoBloqueio.Livre(restantes(erros)), tentativas)
        val ultimo = tentativas.ultimoErro?.takeIf { it.ehDaMesmaLinhaDoTempoQue(agora) } ?: agora
        val ate = ultimo.ms.somaSaturada(esperaMs(erros))
        val estado = if (agora.ms < ate) {
            EstadoDoBloqueio.Bloqueado(MarcaMonotonica(agora.boot, ate))
        } else {
            EstadoDoBloqueio.Livre(restantes(erros))
        }
        return AvaliacaoDoBloqueio(estado, tentativas.copy(ultimoErro = ultimo))
    }

    /**
     * Mesmo boot e sem recuo dos milissegundos. Um boot ilegível (negativo) nos dois lados não prova nada sozinho, mas
     * o recuo dos ms apanha o reinício; sem isso o bloqueio recomeçaria a cada consulta e nunca acabaria.
     */
    private fun MarcaMonotonica.ehDaMesmaLinhaDoTempoQue(agora: MarcaMonotonica) = boot == agora.boot && ms <= agora.ms

    private fun Long.somaSaturada(outro: Long): Long =
        if (this > Long.MAX_VALUE - outro) Long.MAX_VALUE else this + outro
}
