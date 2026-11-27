package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.CredencialPin

/**
 * A porta do hash do PIN (ADR-13). A implementação é lenta de propósito (PBKDF2), então as duas operações são
 * `suspend` e rodam fora da thread principal e **fora** do lock do armazenamento. Nenhuma exceção carrega o PIN.
 */
interface HasherDePin {
    /** Deriva uma credencial nova de [pin], com sal próprio: dois PINs iguais nunca dão a mesma credencial. */
    suspend fun criar(pin: Pin): CredencialPin

    /** O [pin] confere com a [credencial]? Comparação de tempo constante. */
    suspend fun confere(pin: Pin, credencial: CredencialPin): Boolean
}
