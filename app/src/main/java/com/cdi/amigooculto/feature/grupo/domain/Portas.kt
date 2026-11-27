package com.cdi.amigooculto.feature.grupo.domain

/** Relógio de parede, só para `criadoEm`, `atualizadoEm` e `realizadoEm`. Não serve para bloqueio de PIN (W2). */
fun interface Relogio {
    /** Milissegundos desde 1970. */
    fun agora(): Long
}

/** Gera o id de grupos e participantes. O id é só um identificador: nunca carrega nome nem ordem. */
fun interface GeradorDeId {
    fun novo(): String
}

/** Gera a seed do sorteio (RN9). A implementação de produção usa `SecureRandom`: ninguém escolhe nem prevê. */
fun interface GeradorDeSeed {
    fun nova(): Long
}
