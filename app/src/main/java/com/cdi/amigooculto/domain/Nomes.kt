package com.cdi.amigooculto.domain

import java.text.Normalizer
import java.util.Locale

/** Regras de texto para nomes digitados pelo usuário. */
object Nomes {
    private val espacos = Regex("\\s+")
    private val marcasDiacriticas = Regex("\\p{Mn}+")

    /** Remove espaços nas pontas e junta espaços repetidos: "  Ana   Paula " vira "Ana Paula". */
    fun limpar(nome: String): String = nome.trim().replace(espacos, " ")

    /**
     * Chave de comparação: ignora maiúsculas, acentos e espaços extras.
     * "José" e "jose " são considerados o mesmo nome.
     */
    fun chave(nome: String): String {
        val semAcento = Normalizer.normalize(limpar(nome), Normalizer.Form.NFD)
            .replace(marcasDiacriticas, "")
        return semAcento.lowercase(Locale.ROOT)
    }

    /** Junta nomes no estilo do português: "Ana", "Ana e Bia", "Ana, Bia e Caio". */
    fun juntar(nomes: List<String>): String = when (nomes.size) {
        0 -> ""
        1 -> nomes[0]
        else -> nomes.dropLast(1).joinToString(", ") + " e " + nomes.last()
    }
}
