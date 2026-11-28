package com.cdi.amigooculto.feature.revelacao.presentation.vez

import com.cdi.amigooculto.feature.revelacao.domain.Pin
import com.cdi.amigooculto.feature.revelacao.domain.ehFacil

/**
 * O que o domínio diz do que foi digitado no passo "Crie um PIN" (tela 8): a regra (4 dígitos, não ser um dos 114
 * fáceis de adivinhar) é do domínio (`Pin.de`, `ehFacil`); a tela só a reflete na linha de apoio e no "Revelar".
 */
internal sealed interface VereditoDoPin {
    /** Ainda não são 4 números: faltam [numeros] (4 = nada digitado). */
    data class Faltam(val numeros: Int) : VereditoDoPin

    /** 4 números que o domínio aceita: "Revelar" habilita. */
    data object Pronto : VereditoDoPin

    /** 4 números óbvios (1111, 1234, 1212…): o domínio recusa. */
    data object Facil : VereditoDoPin
}

/** O veredito sobre os [digitos] do campo; o texto não sai daqui. */
internal fun vereditoDoPin(digitos: CharSequence): VereditoDoPin {
    val pin = Pin.de(digitos.toString())
    return when {
        pin == null -> VereditoDoPin.Faltam((Pin.TAMANHO - digitos.length).coerceAtLeast(1))
        pin.ehFacil() -> VereditoDoPin.Facil
        else -> VereditoDoPin.Pronto
    }
}
