package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.CredencialPin

/** O que [PrepararPin] devolve: a credencial pronta para selar, ou a recusa de um PIN fácil de adivinhar. */
sealed interface PinPreparado {
    /** A [credencial] derivada do PIN, e só ela: o PIN em claro não volta. */
    class Pronto(val credencial: CredencialPin) : PinPreparado {
        override fun toString(): String = "Pronto(redigido)"
    }

    /** O PIN é um dos 114 óbvios (D14 = B): o hasher nem foi chamado. */
    data object PinFacil : PinPreparado
}

/**
 * Prepara o PIN para ser selado com o "revelou" (RN12, ADR-13): recusa PIN fácil de adivinhar (a regra mora aqui, não
 * na tela) e deriva a credencial **fora** do lock do DataStore, enquanto a pessoa ainda lê a raspadinha. Só deriva:
 * nada é gravado aqui. Quem grava é `RevelarAmigo`, junto do primeiro toque.
 */
class PrepararPin(private val hasher: HasherDePin) {
    suspend operator fun invoke(pin: Pin): PinPreparado =
        if (pin.ehFacil()) PinPreparado.PinFacil else PinPreparado.Pronto(hasher.criar(pin))
}
