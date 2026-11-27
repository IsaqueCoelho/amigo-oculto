package com.cdi.amigooculto.feature.revelacao.domain

/**
 * O PIN para rever (RN12, RN14): exatamente 4 dígitos ASCII, `0` a `9`. É um segredo como o par: o [toString] é
 * redigido (também dentro de um template de texto, de uma exceção ou de um estado de tela) e só o hasher chega aos
 * dígitos, por [paraChars]. O PIN em claro vive só no ViewModel do destino que o recebe (ADR-14) e nunca persiste;
 * só a `CredencialPin` derivada dele persiste. Não se constrói direto: use [Pin.de].
 */
@JvmInline
value class Pin private constructor(private val digitos: String) {
    /** Os dígitos, para o hasher derivar a credencial. Quem pede apaga o array depois de usar. */
    internal fun paraChars(): CharArray = digitos.toCharArray()

    /** Os dígitos como número de 0 a 9999, para a regra de [ehFacil]; nunca sai do domínio. */
    internal fun valor(): Int = digitos.toInt()

    override fun toString(): String = "Pin(redigido)"

    companion object {
        /** A quantidade de dígitos de um PIN. */
        const val TAMANHO = 4

        /** O PIN de [texto], ou `null` se não for exatamente 4 dígitos ASCII (nem espaço, nem dígito de outro alfabeto). */
        fun de(texto: String): Pin? = if (texto.length == TAMANHO && texto.all { it in '0'..'9' }) Pin(texto) else null
    }
}

/**
 * PIN fácil de adivinhar (D14 = B, T27): as 114 combinações óbvias que o domínio recusa, para a tela só refletir:
 * os 4 dígitos iguais (10), as sequências de 1 em 1 subindo (0123 a 6789, 7) ou descendo (9876 a 3210, 7) e
 * `abab` com a ≠ b (90). Datas e anos não são recusados (risco residual aceito, T27).
 */
fun Pin.ehFacil(): Boolean {
    val d = listOf(valor() / MIL, valor() / CEM % DEZ, valor() / DEZ % DEZ, valor() % DEZ)
    val iguais = d.all { it == d[0] }
    val sequencia = d.zipWithNext { a, b -> b - a }.let { passos -> passos.all { it == 1 } || passos.all { it == -1 } }
    val abab = d[0] == d[2] && d[1] == d[3] && d[0] != d[1]
    return iguais || sequencia || abab
}

private const val MIL = 1000
private const val CEM = 100
private const val DEZ = 10
