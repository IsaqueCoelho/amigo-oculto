package com.cdi.amigooculto.ui

import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.util.Locale

/** Formatação de datas, horas e dinheiro em português do Brasil. */
object Formatos {
    private val ptBR: Locale = Locale.forLanguageTag("pt-BR")
    private val dataLonga = DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(ptBR)
    private val dataCurta = DateTimeFormatter.ofPattern("dd/MM/yyyy", ptBR)
    private val hora = DateTimeFormatter.ofPattern("HH:mm", ptBR)

    fun data(data: LocalDate): String = dataLonga.format(data)

    fun dataCurta(data: LocalDate): String = dataCurta.format(data)

    fun hora(valor: LocalTime): String = hora.format(valor)

    fun momento(instante: Instant, zona: ZoneId = ZoneId.systemDefault()): Pair<String, String> {
        val local = instante.atZone(zona)
        return dataCurta.format(local) to hora.format(local)
    }

    fun reais(centavos: Long): String = NumberFormat.getCurrencyInstance(ptBR).format(centavos / 100.0)
}
