package com.cdi.amigooculto.feature.revelacao.presentation.vez

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.focusable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.revelacao.presentation.rememberLeitorDeTelaLigado

/** Nomes com mais caracteres que isto descem de `headlineLarge` para `headlineSmall`: nenhuma palavra quebra no meio. */
internal const val LIMITE_DO_NOME_GRANDE = 20

/**
 * Tela 8, "Passe o celular para…" (template Palco), o estado `Confirmando` do destino da vez. Fica **fora** da
 * `TelaSegura`: nenhum segredo existe ainda. [nome] é o de quem revela (público); `null` é a leitura do grupo, que não
 * desenha nada além do céu. O aviso "tocar já conta" está sempre presente; o do fone só com o leitor de tela ligado.
 */
@Composable
internal fun ConfirmandoScreen(nome: String?, acoes: VezAcoes, modifier: Modifier = Modifier) {
    val leitorLigado = rememberLeitorDeTelaLigado()
    TemplatePalco(
        modifier = modifier,
        navegacao = AmigoNavegacao.Voltar,
        aoNavegar = if (nome != null) acoes.aoVoltar else null,
        descricaoDaNavegacao = stringResource(R.string.revelacao_confirmar_voltar),
        corpo = {
            if (nome != null) {
                Text(
                    text = stringResource(R.string.revelacao_confirmar_kicker),
                    color = AmigoTheme.colors.onSkyVariant,
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.titleSmall,
                )
                NomeDeQuemRevela(nome)
                Text(text = stringResource(R.string.revelacao_confirmar_instrucao))
                AvisoDoCeu(AmigoIcons.VisibilityOff, stringResource(R.string.revelacao_confirmar_aviso_uma_vez))
                if (leitorLigado) {
                    AvisoDoCeu(AmigoIcons.Info, stringResource(R.string.revelacao_confirmar_aviso_fone))
                }
            }
        },
        acoes = {
            if (nome != null) {
                AmigoButton(
                    texto = stringResource(R.string.revelacao_confirmar_revelar),
                    onClick = acoes.aoConfirmar,
                    brilho = true,
                )
                AmigoButton(
                    texto = stringResource(R.string.revelacao_confirmar_outro),
                    onClick = acoes.aoVoltar,
                    variante = AmigoButtonVariant.Texto,
                )
            }
        },
    )
}

/** O nome de quem revela: `headlineLarge` (`headlineSmall` se tiver mais de 20 caracteres), título e foco inicial. */
@Composable
private fun NomeDeQuemRevela(nome: String) {
    val foco = remember { FocusRequester() }
    val movimento = AmigoTheme.motion
    // O nome sobe 8 dp (`space.2`) junto do fade, em `base decelerate` (spec, tela 8, *Movimento*).
    val subida = with(LocalDensity.current) { AmigoTheme.spacing.s2.toPx() }
    val entrada = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        foco.requestFocus()
        val duracao = if (movimento.reduceMotion) movimento.fade else movimento.base
        entrada.animateTo(1f, tween(duracao, easing = movimento.decelerate))
    }
    Text(
        text = nome,
        modifier = Modifier
            .graphicsLayer {
                alpha = entrada.value
                translationY = if (movimento.reduceMotion) 0f else (1f - entrada.value) * subida
            }
            .focusRequester(foco)
            .focusable()
            .semantics { heading() },
        textAlign = TextAlign.Center,
        style = if (nome.length > LIMITE_DO_NOME_GRANDE) {
            MaterialTheme.typography.headlineSmall
        } else {
            MaterialTheme.typography.headlineLarge
        },
    )
}

/** Um aviso no céu: ícone de 20 dp e `bodyMedium` em `on-sky` (spec, tela 8). */
@Composable
internal fun AvisoDoCeu(icone: Int, texto: String, modifier: Modifier = Modifier) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        AmigoIcon(icone, contentDescription = null, tamanho = AmigoTheme.spacing.s5)
        Text(text = texto, modifier = Modifier.weight(1f, fill = false), style = MaterialTheme.typography.bodyMedium)
    }
}
