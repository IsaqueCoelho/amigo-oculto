package com.cdi.amigooculto.core.ui

import java.time.LocalDate

/**
 * Os formatos de data e de valor do app, em português do Brasil (DESIGN.md → *Formatos e plurais*). Recebe só
 * primitivos (`LocalDate`, centavos): não conhece a troca nem o grupo. Os nomes de dia e de mês são tabelas daqui, e
 * não do `Locale` do aparelho, para o texto ser o mesmo em qualquer versão do Android e do ICU (as abreviações com
 * ponto mudaram entre versões) e não depender do idioma do celular.
 */
object FormatosPtBr {
    private val DIAS_CURTOS = listOf("seg.", "ter.", "qua.", "qui.", "sex.", "sáb.", "dom.")
    private val DIAS_LONGOS = listOf(
        "segunda-feira",
        "terça-feira",
        "quarta-feira",
        "quinta-feira",
        "sexta-feira",
        "sábado",
        "domingo",
    )
    private val MESES_CURTOS = listOf(
        "jan.",
        "fev.",
        "mar.",
        "abr.",
        "mai.",
        "jun.",
        "jul.",
        "ago.",
        "set.",
        "out.",
        "nov.",
        "dez.",
    )
    private val MESES_LONGOS = listOf(
        "janeiro",
        "fevereiro",
        "março",
        "abril",
        "maio",
        "junho",
        "julho",
        "agosto",
        "setembro",
        "outubro",
        "novembro",
        "dezembro",
    )

    private const val CENTAVOS_POR_REAL = 100L
    private const val DIGITOS_POR_GRUPO = 3

    /** Data curta (cartão, Grupo): `EEE., d 'de' MMM.` com inicial maiúscula, como "Sáb., 20 de dez.". */
    fun dataCurta(data: LocalDate): String =
        "${DIAS_CURTOS[data.dayOfWeek.ordinal].capitalizada()}, ${data.dayOfMonth} de ${MESES_CURTOS[data.monthValue - 1]}"

    /** Data curta com o ano, como no campo "Data": "Sáb., 20 de dez. de 2026". */
    fun dataCurtaComAno(data: LocalDate): String = "${dataCurta(data)} de ${data.year}"

    /** Data longa (Fim): `EEEE, d 'de' MMMM` com inicial maiúscula, como "Sábado, 20 de dezembro". */
    fun dataLonga(data: LocalDate): String =
        "${DIAS_LONGOS[data.dayOfWeek.ordinal].capitalizada()}, ${data.dayOfMonth} de ${MESES_LONGOS[data.monthValue - 1]}"

    /** A mesma data longa em minúsculas, para a frase lida em voz alta: "sábado, 20 de dezembro". */
    fun dataLongaParaFala(data: LocalDate): String =
        "${DIAS_LONGOS[data.dayOfWeek.ordinal]}, ${data.dayOfMonth} de ${MESES_LONGOS[data.monthValue - 1]}"

    /** Valor em reais, sem centavos quando inteiro: "R$ 100" · "R$ 49,90" · "R$ 1.200". */
    fun valor(centavos: Long): String = "R$ ${valorSemMoeda(centavos, milhar = true)}"

    /** O valor como o campo o mostra para editar: "49,90" ou "50", sem moeda nem ponto de milhar. */
    fun valorParaCampo(centavos: Long): String = valorSemMoeda(centavos, milhar = false)

    private fun valorSemMoeda(centavos: Long, milhar: Boolean): String {
        val reais = centavos / CENTAVOS_POR_REAL
        val resto = centavos % CENTAVOS_POR_REAL
        val inteiro = if (milhar) comPontoDeMilhar(reais) else reais.toString()
        return if (resto == 0L) inteiro else "$inteiro,${resto.toString().padStart(2, '0')}"
    }

    private fun comPontoDeMilhar(valor: Long): String =
        valor.toString().reversed().chunked(DIGITOS_POR_GRUPO).joinToString(".").reversed()

    private fun String.capitalizada(): String = replaceFirstChar { it.uppercase() }
}
