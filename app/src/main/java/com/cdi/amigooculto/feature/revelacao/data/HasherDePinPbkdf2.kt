package com.cdi.amigooculto.feature.revelacao.data

import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePin
import com.cdi.amigooculto.feature.revelacao.domain.Pin
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.security.GeneralSecurityException
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.PBEKeySpec

/**
 * O hash do PIN para rever (ADR-13, T21, MASVS-CRYPTO-1): PBKDF2-HMAC-SHA256 com [iteracoes] (padrão
 * [ITERACOES_PADRAO] = 600 000, e **nunca** menos: se o aparelho for lento, a correção é outra implementação do
 * mesmo algoritmo, não menos iterações), sal de [TAMANHO_DO_SAL] bytes de um [SecureRandom] novo por credencial e
 * saída de [TAMANHO_DO_HASH] bytes. As iterações vão gravadas na credencial, então subir o padrão depois não migra
 * nada: a conferência usa as da credencial. A conferência é de tempo constante, por [MessageDigest.isEqual].
 *
 * O trabalho roda em [dispatcher] (fora da thread principal e fora do lock do armazenamento). O PIN em claro só
 * existe aqui dentro como um array de chars que é apagado ao terminar, e nenhuma exceção o carrega: o erro do provedor
 * é trocado por uma mensagem fixa, sem causa encadeada.
 */
internal class HasherDePinPbkdf2(
    private val aleatorio: SecureRandom = SecureRandom(),
    private val dispatcher: CoroutineDispatcher = Dispatchers.Default,
    private val iteracoes: Int = ITERACOES_PADRAO,
) : HasherDePin {
    override suspend fun criar(pin: Pin): CredencialPin = withContext(dispatcher) {
        val sal = ByteArray(TAMANHO_DO_SAL).also { aleatorio.nextBytes(it) }
        val hash = derivar(pin.paraChars(), sal, iteracoes, TAMANHO_DO_HASH)
        CredencialPin(hash = hash, sal = sal, iteracoes = iteracoes)
    }

    override suspend fun confere(pin: Pin, credencial: CredencialPin): Boolean = withContext(dispatcher) {
        val derivado = derivar(pin.paraChars(), credencial.sal, credencial.iteracoes, credencial.hash.size)
        MessageDigest.isEqual(derivado, credencial.hash)
    }

    companion object {
        /** OWASP 2023 para PBKDF2-HMAC-SHA256. Afirmado em teste: baixar este número reprova o `test`. */
        const val ITERACOES_PADRAO = 600_000
        const val TAMANHO_DO_SAL = 16
        const val TAMANHO_DO_HASH = 32
        private const val BITS_POR_BYTE = 8

        /**
         * PBKDF2-HMAC-SHA256 de [senha] com [sal] e [iteracoes], em [bytes] bytes. Apaga [senha] ao terminar. O vetor
         * da RFC 7914 §11 (com 1 iteração) confere o resultado em teste.
         */
        internal fun derivar(senha: CharArray, sal: ByteArray, iteracoes: Int, bytes: Int): ByteArray {
            var especificacao: PBEKeySpec? = null
            try {
                especificacao = PBEKeySpec(senha, sal, iteracoes, bytes * BITS_POR_BYTE)
                return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(especificacao).encoded
            } catch (_: GeneralSecurityException) {
                // A causa não é encadeada: a mensagem de uma exceção de criptografia pode citar o que foi processado.
                error("Não foi possível derivar o PIN.")
            } finally {
                especificacao?.clearPassword()
                senha.fill('0')
            }
        }
    }
}
