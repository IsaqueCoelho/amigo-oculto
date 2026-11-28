package com.cdi.amigooculto.core.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate

/** DESIGN.md → *Formatos e plurais*: data curta, data longa e valor, sempre em português do Brasil. */
class FormatosPtBrTest {
    private val sabado = LocalDate.of(2025, 12, 20)

    @Test
    fun data_curta_tem_dia_da_semana_dia_e_mes_abreviados_com_inicial_maiuscula() {
        assertEquals("Sáb., 20 de dez.", FormatosPtBr.dataCurta(sabado))
        assertEquals("Seg., 1 de jan.", FormatosPtBr.dataCurta(LocalDate.of(2024, 1, 1)))
        assertEquals("Dom., 7 de set.", FormatosPtBr.dataCurta(LocalDate.of(2025, 9, 7)))
    }

    @Test
    fun data_curta_com_ano_e_a_do_campo_data() {
        assertEquals("Sáb., 20 de dez. de 2025", FormatosPtBr.dataCurtaComAno(sabado))
        assertEquals("Dom., 20 de dez. de 2026", FormatosPtBr.dataCurtaComAno(LocalDate.of(2026, 12, 20)))
    }

    @Test
    fun data_longa_e_a_do_fim() {
        assertEquals("Sábado, 20 de dezembro", FormatosPtBr.dataLonga(sabado))
        assertEquals("Terça-feira, 3 de março", FormatosPtBr.dataLonga(LocalDate.of(2026, 3, 3)))
    }

    @Test
    fun data_longa_para_fala_e_a_mesma_em_minusculas() {
        assertEquals("sábado, 20 de dezembro", FormatosPtBr.dataLongaParaFala(sabado))
    }

    @Test
    fun cada_dia_da_semana_e_cada_mes_tem_o_seu_nome() {
        val semana = (6..12).map { FormatosPtBr.dataLonga(LocalDate.of(2026, 7, it)).substringBefore(',') }
        assertEquals(
            listOf("Segunda-feira", "Terça-feira", "Quarta-feira", "Quinta-feira", "Sexta-feira", "Sábado", "Domingo"),
            semana,
        )
        val meses = (1..12).map { FormatosPtBr.dataLonga(LocalDate.of(2026, it, 15)).substringAfter(" de ") }
        assertEquals(
            listOf(
                "janeiro", "fevereiro", "março", "abril", "maio", "junho",
                "julho", "agosto", "setembro", "outubro", "novembro", "dezembro",
            ),
            meses,
        )
    }

    @Test
    fun valor_some_os_centavos_quando_inteiro_e_usa_virgula_e_ponto_de_milhar() {
        assertEquals("R$ 100", FormatosPtBr.valor(10_000L))
        assertEquals("R$ 49,90", FormatosPtBr.valor(4_990L))
        assertEquals("R$ 1.200", FormatosPtBr.valor(120_000L))
        assertEquals("R$ 50", FormatosPtBr.valor(5_000L))
        assertEquals("R$ 0,50", FormatosPtBr.valor(50L))
        assertEquals("R$ 0,05", FormatosPtBr.valor(5L))
        assertEquals("R$ 1.234,56", FormatosPtBr.valor(123_456L))
        assertEquals("R$ 99.999", FormatosPtBr.valor(9_999_900L))
        assertEquals("R$ 12.000,01", FormatosPtBr.valor(1_200_001L))
    }

    @Test
    fun valor_do_campo_nao_tem_moeda_nem_ponto_de_milhar() {
        assertEquals("49,90", FormatosPtBr.valorParaCampo(4_990L))
        assertEquals("50", FormatosPtBr.valorParaCampo(5_000L))
        assertEquals("1200", FormatosPtBr.valorParaCampo(120_000L))
        assertEquals("0,05", FormatosPtBr.valorParaCampo(5L))
    }
}
