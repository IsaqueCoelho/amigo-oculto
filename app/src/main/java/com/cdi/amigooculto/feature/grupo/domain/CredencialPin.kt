package com.cdi.amigooculto.feature.grupo.domain

/**
 * Credencial de um PIN para rever (ADR-13): só hash, sal e iterações persistem, nunca o PIN. Neste ponto da W1 é
 * só o tipo e o gancho no [SorteioSelado]; nada a calcula nem confere (isso é do W2). O [toString] é redigido (T6,
 * T21) e a igualdade é por conteúdo dos bytes, não por referência. Não altere os arrays recebidos.
 */
class CredencialPin(val hash: ByteArray, val sal: ByteArray, val iteracoes: Int) {
    override fun equals(other: Any?): Boolean = other is CredencialPin &&
        iteracoes == other.iteracoes &&
        hash.contentEquals(other.hash) &&
        sal.contentEquals(other.sal)

    override fun hashCode(): Int = 31 * (31 * iteracoes + hash.contentHashCode()) + sal.contentHashCode()

    override fun toString(): String = "CredencialPin(redigido)"
}

/** Erros de PIN seguidos de uma pessoa e quando foi o último (relógio monotônico, nunca o de parede). */
data class TentativasPin(val erros: Int, val ultimoErro: MarcaMonotonica?) {
    override fun toString(): String = "TentativasPin(redigido)"
}

/** Instante do relógio monotônico: o [boot] em que foi medido e os milissegundos [ms] desde ele. */
data class MarcaMonotonica(val boot: Int, val ms: Long) {
    override fun toString(): String = "MarcaMonotonica(redigido)"
}
