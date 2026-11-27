package com.cdi.amigooculto.domain

import java.util.Locale

/** Conversão do valor sugerido digitado pelo usuário, em reais. */
object Dinheiro {
    /** Teto razoável para um presente: R$ 1.000.000,00. */
    const val MAXIMO_CENTAVOS = 100_000_000L

    private val formato = Regex("""^(\d{1,3}(\.\d{3})+|\d+)(,\d{1,2})?$""")

    /**
     * Lê valores como "50", "50,5", "1.250,00" ou "R$ 80". Devolve centavos, ou null se o texto
     * não for um valor válido, for zero ou passar do máximo.
     */
    fun lerReais(texto: String): Long? {
        val limpo = texto.trim().removePrefix("R$").trim().replace(" ", "")
        if (!formato.matches(limpo)) return null
        val partes = limpo.split(",")
        val reais = partes[0].replace(".", "").toLongOrNull() ?: return null
        val centavos = partes.getOrNull(1)?.padEnd(2, '0')?.toLong() ?: 0L
        if (reais > MAXIMO_CENTAVOS / 100) return null
        val total = reais * 100 + centavos
        return total.takeIf { it in 1..MAXIMO_CENTAVOS }
    }

    /** Texto editável para um valor salvo: 5000 vira "50,00". */
    fun paraEdicao(centavos: Long): String = String.format(Locale.ROOT, "%d,%02d", centavos / 100, centavos % 100)
}
