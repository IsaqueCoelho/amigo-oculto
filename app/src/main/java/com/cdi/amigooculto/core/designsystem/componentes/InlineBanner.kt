package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** O tom do banner (adição da spec de telas): informação, aviso ou erro, cada um com o ícone de mesmo nome. */
enum class AmigoBannerTom(@get:DrawableRes val icone: Int) {
    Info(AmigoIcons.Info),
    Aviso(AmigoIcons.Warning),
    Erro(AmigoIcons.Error),
}

/** Uma ação textual do banner ("Tentar de novo"). */
class AmigoBannerAcao(val rotulo: String, val aoClicar: () -> Unit)

/** Tamanho do ícone do banner. */
val InlineBannerIcone: Dp = 20.dp

private class CoresDoBanner(val container: Color, val conteudo: Color)

@Composable
private fun coresDoBanner(tom: AmigoBannerTom): CoresDoBanner {
    val esquema = MaterialTheme.colorScheme
    val extras = AmigoTheme.colors
    return when (tom) {
        AmigoBannerTom.Info -> CoresDoBanner(esquema.secondaryContainer, esquema.onSecondaryContainer)
        AmigoBannerTom.Aviso -> CoresDoBanner(extras.warningContainer, extras.onWarningContainer)
        AmigoBannerTom.Erro -> CoresDoBanner(esquema.errorContainer, esquema.onErrorContainer)
    }
}

/**
 * Banner embutido (adição da spec de telas, molécula): container `{tom}-container` (info = `secondary-container`),
 * ícone de 20 dp, [texto] em `bodySmall` `on-{tom}-container`, raio `md`, padding 12/16 e a [acao] textual de 48 dp.
 * O ícone é decorativo: o texto diz o mesmo que a cor. Com [anunciar] (quando aparece por um evento, como uma falha
 * ao salvar)
 * vira região viva educada para o leitor de tela. A [acao] fica sempre embaixo do texto, à direita, como no protótipo
 * (`banner__act`): o texto usa a largura toda do banner em vez de ser espremido numa coluna ao lado do botão.
 * [destaque] é uma frase curta em negrito que abre o texto, no mesmo parágrafo (a frase de aviso e depois o motivo): o
 * leitor de tela lê as duas como um texto só.
 */
@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun InlineBanner(
    tom: AmigoBannerTom,
    texto: String,
    modifier: Modifier = Modifier,
    @DrawableRes icone: Int = tom.icone,
    acao: AmigoBannerAcao? = null,
    anunciar: Boolean = false,
    destaque: String? = null,
) {
    val cores = coresDoBanner(tom)
    val espacamento = AmigoTheme.spacing
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .semantics { if (anunciar) liveRegion = LiveRegionMode.Polite },
        shape = MaterialTheme.shapes.medium,
        color = cores.container,
        contentColor = cores.conteudo,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = espacamento.s4, vertical = espacamento.s3),
            horizontalAlignment = Alignment.End,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(espacamento.s3),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AmigoIcon(icone, contentDescription = null, tamanho = InlineBannerIcone)
                Text(
                    text = textoDoBanner(texto, destaque),
                    modifier = Modifier.weight(1f),
                    style = MaterialTheme.typography.bodySmall,
                )
            }
            if (acao != null) AcaoDoBanner(acao)
        }
    }
}

@Composable
private fun AcaoDoBanner(acao: AmigoBannerAcao) {
    AmigoButton(
        texto = acao.rotulo,
        onClick = acao.aoClicar,
        variante = AmigoButtonVariant.Texto,
        tamanho = AmigoButtonSize.M,
    )
}

/** O [destaque], se houver, em negrito e seguido do [texto], tudo numa frase só. */
private fun textoDoBanner(texto: String, destaque: String?): AnnotatedString =
    if (destaque == null) {
        AnnotatedString(texto)
    } else {
        buildAnnotatedString {
            withStyle(SpanStyle(fontWeight = FontWeight.Bold)) { append(destaque) }
            append(' ')
            append(texto)
        }
    }
