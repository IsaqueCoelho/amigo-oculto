package com.cdi.amigooculto.feature.grupo.domain

import java.text.Normalizer
import java.util.Locale

/**
 * Nome de grupo ou de participante já limpo (T8, ASVS V5.1): NFC, sem caracteres de controle nem de formato
 * (Cc/Cf: espaços de largura zero, marcas bidirecionais, `\u0000`), com os espaços colapsados em um, sem espaço nas
 * pontas e com no máximo [TAMANHO_MAXIMO_DO_NOME] caracteres. Dois nomes são o mesmo nome quando têm a mesma [chave]:
 * a chave não diferencia caixa ("Ana", "ana " e "Ana​" colidem), mas diferencia acento ("Lúcia" e "Lucia" não).
 *
 * A limpeza mora aqui, no domínio, e não só no campo da tela: um nome com invisíveis criaria dois "Ana" iguais.
 */
class NomeNormalizado private constructor(val texto: String, val chave: String) {
    override fun equals(other: Any?): Boolean = other is NomeNormalizado && chave == other.chave

    override fun hashCode(): Int = chave.hashCode()

    override fun toString(): String = "NomeNormalizado"

    companion object {
        /** O nome limpo de [bruto], ou nulo se não sobrou nada (RN4: nome vazio). */
        fun de(bruto: String): NomeNormalizado? {
            val texto = cortar(textoLimpo(bruto)).trimEnd()
            return if (texto.isEmpty()) null else NomeNormalizado(texto, chaveDe(texto))
        }

        /**
         * O mesmo texto limpo de [de] (NFC, sem controle nem formato, espaços colapsados, sem espaço nas pontas), sem
         * cortar nem exigir que sobre algo: serve ao "Local" da troca, que o domínio limpa e valida à parte.
         */
        internal fun textoLimpo(bruto: String): String = Normalizer.normalize(limpar(bruto), Normalizer.Form.NFC).trim()

        /** A chave de unicidade de um nome (o texto de um participante já guardado serve de entrada). */
        fun chaveDe(texto: String): String {
            val semCaixa = texto.uppercase(Locale.ROOT).lowercase(Locale.ROOT)
            return Normalizer.normalize(semCaixa, Normalizer.Form.NFC)
        }

        /** Troca todo espaço por um só e tira controle, formato e substitutos soltos (não existem em texto válido). */
        private fun limpar(bruto: String): String {
            val saida = StringBuilder(bruto.length)
            var espacoPendente = false
            bruto.codePoints().forEach { ponto ->
                when {
                    ehEspaco(ponto) -> espacoPendente = saida.isNotEmpty()

                    ehInvisivel(ponto) -> Unit

                    else -> {
                        if (espacoPendente) saida.append(' ')
                        espacoPendente = false
                        saida.appendCodePoint(ponto)
                    }
                }
            }
            return saida.toString()
        }

        private fun ehEspaco(ponto: Int) = Character.isWhitespace(ponto) || Character.isSpaceChar(ponto)

        private fun ehInvisivel(ponto: Int) = when (Character.getType(ponto).toByte()) {
            Character.CONTROL, Character.FORMAT, Character.SURROGATE -> true
            else -> false
        }

        /** Corta em [TAMANHO_MAXIMO_DO_NOME] caracteres sem partir um par substituto ao meio. */
        private fun cortar(texto: String): String {
            if (texto.codePointCount(0, texto.length) <= TAMANHO_MAXIMO_DO_NOME) return texto
            return texto.substring(0, texto.offsetByCodePoints(0, TAMANHO_MAXIMO_DO_NOME))
        }
    }
}
