package com.cdi.amigooculto.core.designsystem.componentes

import android.annotation.SuppressLint
import android.content.res.Configuration
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDefaults
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogWindowProvider
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

/**
 * Seletor de data (organismo do design system): o `DatePickerDialog` do Material com as cores do tema, em português do
 * Brasil (localidade `pt-BR`, semana começando no domingo, textos do próprio seletor em português) e os botões
 * "Cancelar" e "Ok". [dataInicial] vem marcada. "Ok" entrega a data marcada a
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
) {
    EmPortuguesDoBrasil {
        val estado = rememberDatePickerState(initialSelectedDateMillis = dataInicial?.emMilissegundosUtc())
        val movimento = AmigoTheme.motion
        val entrada by animateFloatAsState(
            targetValue = 1f,
            animationSpec = tween(
                durationMillis = if (movimento.reduceMotion) movimento.fade else movimento.base,
                easing = movimento.emphasizedDecelerate,
            ),
            label = "entradaDoSeletorDeData",
        )
        val comeco = if (movimento.reduceMotion) 1f else AmigoDialogDefaults.ESCALA_DE_ENTRADA
        val encaixe = escalaParaCaberNaTela()
        DatePickerDialog(
            onDismissRequest = aoCancelar,
            confirmButton = {
                AmigoButton(
                    texto = stringResource(R.string.ds_ok),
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
                    texto = stringResource(R.string.ds_cancelar),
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
                ComFonteLimitadaDoCalendario {
                    DatePicker(
                        state = estado,
                        dateFormatter = remember { DatePickerDefaults.dateFormatter(selectedDateSkeleton = "MMMd") },
                        colors = AmigoDatePickerDefaults.cores(),
                    )
                }
            }
        }
    }
}

/**
 * O seletor do Material tem 360 dp de largura fixa e uma tela de 320 dp o cortaria dos dois lados (a coluna do domingo
 * e a do sábado ficariam pela metade). Em tela mais estreita ele encolhe, inteiro, até caber com uma folga de cada
 * lado; o toque acompanha o desenho porque a escala é da própria camada.
 */
@Composable
private fun escalaParaCaberNaTela(): Float {
    val larguraDaJanela = LocalWindowInfo.current.containerSize.width / LocalDensity.current.density
    val disponivel = larguraDaJanela - 2 * AmigoDatePickerDefaults.FOLGA_DA_TELA_DP
    return (disponivel / AmigoDatePickerDefaults.LARGURA_DO_SELETOR_DP).coerceAtMost(1f)
}

/**
 * O calendário do Material não foi feito para 200 % dentro de 360 dp: a fonte dele para em
 * [AmigoDatePickerDefaults.FONTE_MAXIMA_DO_CALENDARIO] (a spec pede texto legível a 200 %, não que o calendário do
 * sistema cresça junto). Os botões "Cancelar" e "Ok" ficam fora e seguem a fonte inteira da pessoa.
 */
@Composable
private fun ComFonteLimitadaDoCalendario(conteudo: @Composable () -> Unit) {
    val densidade = LocalDensity.current
    val limitada = remember(densidade) {
        Density(densidade.density, densidade.fontScale.coerceAtMost(AmigoDatePickerDefaults.FONTE_MAXIMA_DO_CALENDARIO))
    }
    CompositionLocalProvider(LocalDensity provides limitada, content = conteudo)
}

/** O escurecimento da janela do seletor é o `scrim` do tema (56 %), como nos diálogos. */
@Composable
private fun ScrimDoSeletor() {
    val janela = (LocalView.current.parent as? DialogWindowProvider)?.window
    val opacidade = AmigoTheme.componentColors.dialogScrim.alpha
    LaunchedEffect(janela) { janela?.setDimAmount(opacidade) }
}

/**
 * Compõe [conteudo] com o contexto e os recursos em `pt-BR`: o Material lê a localidade e os textos deles.
 * TASK-017: o app só tem português do Brasil (nenhum idioma baixado depois), então a troca de localidade que o lint
 * (`AppBundleLocaleChanges`) vigia para pacotes por idioma não tem efeito aqui.
 */
@SuppressLint("AppBundleLocaleChanges")
@Composable
private fun EmPortuguesDoBrasil(conteudo: @Composable () -> Unit) {
    val contexto = LocalContext.current
    val base = LocalConfiguration.current
    val configuracao = remember(base) {
        Configuration(base).apply { setLocale(AmigoDatePickerDefaults.Localidade) }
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
