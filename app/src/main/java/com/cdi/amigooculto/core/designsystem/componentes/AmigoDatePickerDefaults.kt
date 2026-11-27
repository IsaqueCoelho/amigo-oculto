package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import java.util.Locale

/** Localidade e forma do seletor de data (DESIGN.md → adições ao design system). */
object AmigoDatePickerDefaults {
    /** Largura fixa do seletor do Material: 7 colunas de 48 dp mais as margens. */
    const val LARGURA_DO_SELETOR_DP: Int = 360

    /** Folga de cada lado do seletor quando a tela é mais estreita que ele. */
    const val FOLGA_DA_TELA_DP: Int = 8

    /**
     * Teto da escala de fonte dentro do calendário (cabeçalho e grade; "Cancelar" e "Ok" seguem a fonte da pessoa).
     * A linha "dezembro de 2025 ▾" divide 336 dp com os botões de mês, e os dias moram em células de 40 dp: acima disso
     * o Material espreme o "mês seguinte" até sumir e o número do dia transborda o círculo da seleção.
     */
    const val FONTE_MAXIMA_DO_CALENDARIO: Float = 1.3f

    /** O app é só em português do Brasil: a semana começa no domingo e os nomes de mês e dia são os de lá. */
    val Localidade: Locale = Locale.forLanguageTag("pt-BR")

    /** Cores do seletor a partir do tema: seleção `primary`/`on-primary` e hoje com contorno `primary`. */
    @Composable
    fun cores(): DatePickerColors {
        val esquema = MaterialTheme.colorScheme
        return DatePickerDefaults.colors(
            containerColor = AmigoTheme.componentColors.dialogContainer,
            titleContentColor = esquema.onSurfaceVariant,
            headlineContentColor = esquema.onSurface,
            weekdayContentColor = esquema.onSurfaceVariant,
            subheadContentColor = esquema.onSurfaceVariant,
            navigationContentColor = esquema.onSurfaceVariant,
            yearContentColor = esquema.onSurfaceVariant,
            currentYearContentColor = esquema.primary,
            selectedYearContentColor = esquema.onPrimary,
            selectedYearContainerColor = esquema.primary,
            dayContentColor = esquema.onSurface,
            disabledDayContentColor = AmigoTheme.colors.disabledContent,
            selectedDayContentColor = esquema.onPrimary,
            selectedDayContainerColor = esquema.primary,
            todayContentColor = esquema.primary,
            todayDateBorderColor = esquema.primary,
        )
    }
}
