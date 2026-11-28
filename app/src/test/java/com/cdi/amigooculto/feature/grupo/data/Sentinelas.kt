package com.cdi.amigooculto.feature.grupo.data

import java.util.Base64

/** Os segredos de teste (só nomes fictícios): nunca podem aparecer em `toString`, em erro nem depois de excluir. */
object Sentinelas {
    const val NOME_SECRETO = "Zé Segredo"
    const val SEED = 123456789L
    const val ID_DO_GRUPO = "id-do-grupo-secreto"
    const val ID_SECRETO = "id-ze-segredo"

    /** A troca do grupo secreto (E2): data, local e valor que também não podem vazar em `toString` nem sobreviver. */
    const val LOCAL_DA_TROCA = "Casa da Vó Secreta"
    const val DATA_DA_TROCA = "2026-12-20"
    const val VALOR_DA_TROCA = 7_391L

    val hash = ByteArray(32) { (it * 7 + 3).toByte() }
    val sal = ByteArray(16) { (it * 11 + 5).toByte() }

    val hashEmBase64: String = Base64.getEncoder().encodeToString(hash)
    val salEmBase64: String = Base64.getEncoder().encodeToString(sal)

    /** O que não pode sobreviver ao grupo: nomes, ids, seed, hash e sal (Base64) e as chaves do PIN. */
    val rastros = listOf(
        NOME_SECRETO,
        "Ana",
        "Beto",
        ID_DO_GRUPO,
        ID_SECRETO,
        "id-ana",
        "id-beto",
        SEED.toString(),
        LOCAL_DA_TROCA,
        DATA_DA_TROCA,
        VALOR_DA_TROCA.toString(),
        "valorCentavos",
        hashEmBase64,
        salEmBase64,
        "pins",
        "tentativas",
        "pbkdf2",
    )
}
