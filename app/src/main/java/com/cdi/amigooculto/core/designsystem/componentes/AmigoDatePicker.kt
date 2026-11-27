package com.cdi.amigooculto.core.designsystem.componentes

import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerColors
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.util.Locale

/** Localidade e forma do seletor de data (DESIGN.md → adições ao design system). */
object AmigoDatePickerDefaults {
    /** Largura fixa do seletor do Material: 7 colunas de 48 dp mais as margens. */
    const val LARGURA_DO_SELETOR_DP: Int = 360

    /** Folga de cada lado do seletor quando a tela é mais estreita que ele. */
    const val FOLGA_DA_TELA_DP: Int = 8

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

/**
 * Seletor de data (organismo do design system): o `DatePickerDialog` do Material com as cores do tema, em português do
 * Brasil (localidade `pt-BR`, semana começando no domingo, textos do próprio seletor em português) e os botões
 * "Cancelar" e "Ok" ([rotuloCancelar], [rotuloConfirmar]). [dataInicial] vem marcada. "Ok" entrega a data marcada a
 * [aoConfirmar]; "Cancelar", Voltar e o toque fora chamam [aoCancelar] e não mudam nada; "Ok" sem nenhuma data
 * marcada é o mesmo que cancelar. Entra com fade e escala 0,92 → 1 em `base`; com "Remover animações", só fade.
 *
 * A data é só um dia (`LocalDate`): o Material fala em milissegundos UTC e a conversão fica aqui dentro.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AmigoDatePicker(
    dataInicial: LocalDate?,
    aoConfirmar: (LocalDate) -> Unit,
    aoCancelar: () -> Unit,
    modifier: Modifier = Modifier,
    rotuloConfirmar: String = stringResource(R.string.ds_ok),
    rotuloCancelar: String = stringResource(R.string.ds_cancelar),
) {
    EmPortuguesDoBrasil {
        val estado = rememberDatePickerState(initialSelectedDateMillis = dataInicial?.emMilissegundosUtc())
        val movimento = AmigoTheme.motion
        val entrada by animateFloatAsState(
            targetValue = 1f,
            animationSpec = tween(if (movimento.reduceMotion) movimento.fade else movimento.base),
            label = "entradaDoSeletorDeData",
        )
        val comeco = if (movimento.reduceMotion) 1f else AmigoDialogDefaults.ESCALA_DE_ENTRADA
        val encaixe = escalaParaCaberNaTela()
        DatePickerDialog(
            onDismissRequest = aoCancelar,
            confirmButton = {
                AmigoButton(
                    texto = rotuloConfirmar,
                    onClick = {
                        val marcada = estado.selectedDateMillis?.deMilissegundosUtc()
                        if (marcada == null) aoCancelar() else aoConfirmar(marcada)
                    },
                    variante = AmigoButtonVariant.Texto,
                    tamanho = AmigoButtonSize.M,
                )
            },
            modifier = modifier.graphicsLayer {
                alpha = entrada
                scaleX = (comeco + (1f - comeco) * entrada) * encaixe
                scaleY = scaleX
            },
            dismissButton = {
                AmigoButton(
                    texto = rotuloCancelar,
                    onClick = aoCancelar,
                    variante = AmigoButtonVariant.Texto,
                    tamanho = AmigoButtonSize.M,
                )
            },
            shape = AmigoDialogDefaults.shape,
            tonalElevation = 0.dp,
            colors = AmigoDatePickerDefaults.cores(),
        ) {
            ScrimDoSeletor()
            // A janela do diálogo tem o próprio contexto e o devolve ao Compose: o português entra de novo aqui dentro.
            EmPortuguesDoBrasil {
                DatePicker(
                    state = estado,
                    dateFormatter = remember { DatePickerDefaults.dateFormatter(selectedDateSkeleton = "MMMd") },
                    colors = AmigoDatePickerDefaults.cores(),
                )
            }
        }
    }
}

/**
 * O seletor do Material tem 360 dp de largura fixa e uma tela de 320 dp o cortaria dos dois lados (a coluna do domingo
 * e a do sábado ficariam pela metade). Em tela mais estreita ele encolhe, inteiro, até caber com uma folga de cada lado;
 * o toque acompanha o desenho porque a escala é da própria camada.
 */
@Composable
private fun escalaParaCaberNaTela(): Float {
    val disponivel = LocalConfiguration.current.screenWidthDp - 2 * AmigoDatePickerDefaults.FOLGA_DA_TELA_DP
    return (disponivel.toFloat() / AmigoDatePickerDefaults.LARGURA_DO_SELETOR_DP).coerceAtMost(1f)
}

/** O escurecimento da janela do seletor é o `scrim` do tema (56 %), como nos diálogos. */
@Composable
private fun ScrimDoSeletor() {
    val janela = (LocalView.current.parent as? DialogWindowProvider)?.window
    val opacidade = AmigoTheme.componentColors.dialogScrim.alpha
    LaunchedEffect(janela) { janela?.setDimAmount(opacidade) }
}

/** Compõe [conteudo] com o contexto e os recursos em `pt-BR`: o Material lê a localidade e os textos deles. */
@Composable
private fun EmPortuguesDoBrasil(conteudo: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val configuracao = remember(contexto) {
        Configuration(contexto.resources.configuration).apply { setLocale(AmigoDatePickerDefaults.Localidade) }
    }
    val contextoEmPortugues = remember(contexto, configuracao) { contexto.createConfigurationContext(configuracao) }
    CompositionLocalProvider(
        LocalContext provides contextoEmPortugues,
        LocalConfiguration provides configuracao,
        LocalResources provides contextoEmPortugues.resources,
        content = conteudo,
    )
}

private fun LocalDate.emMilissegundosUtc(): Long = atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

private fun Long.deMilissegundosUtc(): LocalDate = Instant.ofEpochMilli(this).atZone(ZoneOffset.UTC).toLocalDate()
