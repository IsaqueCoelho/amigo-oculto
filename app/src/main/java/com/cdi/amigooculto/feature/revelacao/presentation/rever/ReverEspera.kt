package com.cdi.amigooculto.feature.revelacao.presentation.rever

import android.content.res.Resources
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonDefaults
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.PinFieldDefaults
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlinx.coroutines.delay
import java.util.Locale

/** Só depois disto "Conferindo…" aparece: uma conferência rápida não pisca texto (spec, tela 15). */
private const val ATRASO_DO_CONFERINDO_MS = 150L

private const val SEGUNDOS_POR_MINUTO = 60
private const val MINUTOS_POR_HORA = 60
private const val MS_POR_SEGUNDO = 1_000L

/** "Conferindo…" só aparece se a conferência passa de 150 ms; some junto com a conferência (a chave é a composição). */
@Composable
internal fun rememberPassouDoAtraso(): Boolean {
    var passou by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(ATRASO_DO_CONFERINDO_MS)
        passou = true
    }
    return passou
}

/** O bloqueio: `lock_clock` e "Muitas tentativas. Tente de novo em 0:30." contando a cada segundo. */
@Composable
internal fun ApoioDoBloqueio(estado: ReverUiState.Bloqueado) {
    val recursos = LocalResources.current
    val visual = stringResource(R.string.rever_bloqueado, textoDaEspera(recursos, estado.restanteMs))
    // O leitor de tela ouve o primeiro valor de cada bloqueio e o fim da espera, nunca a contagem a cada segundo.
    val anunciado = remember(estado.rodada) { visual }
    ApoioDeEspera(carregando = false, texto = visual, anunciado = anunciado)
}

/**
 * A linha de apoio com indicador (conferindo) ou `lock_clock` (bloqueado), no mesmo desenho da linha do `PinField`.
 * [anunciado] é o que o leitor de tela lê (um valor fixo): o texto visível muda a cada segundo sem reanunciar.
 */
@Composable
internal fun ApoioDeEspera(carregando: Boolean, texto: String, anunciado: String = texto) {
    val cor = PinFieldDefaults.cores().apoio
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PinFieldDefaults.AlturaMinimaDoApoio)
            .padding(top = AmigoTheme.spacing.s1),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        if (carregando) {
            CircularProgressIndicator(
                modifier = Modifier.size(PinFieldDefaults.IconeDoApoio),
                color = cor,
                strokeWidth = AmigoButtonDefaults.EspessuraDoIndicador,
            )
        } else {
            AmigoIcon(
                AmigoIcons.LockClock,
                contentDescription = null,
                tint = cor,
                tamanho = PinFieldDefaults.IconeDoApoio,
            )
        }
        Text(
            text = texto,
            modifier = Modifier
                .weight(1f, fill = false)
                .clearAndSetSemantics {
                    contentDescription = anunciado
                    text = AnnotatedString(anunciado)
                    liveRegion = LiveRegionMode.Polite
                },
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = cor,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * A espera do bloqueio, arredondada para cima ao segundo: `m:ss` até 59:59 ("0:30", "1:00", "4:00") e `H h MM min`
 * depois ("1 h 04 min"), spec *Formatos e plurais*.
 */
internal fun textoDaEspera(recursos: Resources, restanteMs: Long): String {
    val segundos = ((restanteMs + MS_POR_SEGUNDO - 1) / MS_POR_SEGUNDO).coerceAtLeast(0L)
    val limite = (SEGUNDOS_POR_MINUTO * MINUTOS_POR_HORA).toLong()
    if (segundos < limite) {
        val resto = segundos % SEGUNDOS_POR_MINUTO
        return String.format(Locale.ROOT, "%d:%02d", segundos / SEGUNDOS_POR_MINUTO, resto)
    }
    val minutos = (segundos + SEGUNDOS_POR_MINUTO - 1) / SEGUNDOS_POR_MINUTO
    return recursos.getString(R.string.rever_espera_horas, minutos / MINUTOS_POR_HORA, minutos % MINUTOS_POR_HORA)
}
