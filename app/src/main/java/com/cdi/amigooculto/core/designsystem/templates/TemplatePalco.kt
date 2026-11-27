package com.cdi.amigooculto.core.designsystem.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Dp
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.SkyBackdrop
import com.cdi.amigooculto.core.designsystem.componentes.SkyVariant
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import kotlin.math.max

/**
 * Template **Palco** e **Palco compacto** (DS §5.4: passagem, confirmação, revelação, fim). A tela é uma coluna:
 * [SkyBackdrop] com o peso que sobra e, embaixo, o calçadão (superfície com borda de ondas) onde ficam as ações.
 *
 * - [corpo] vai no céu, centrado nos 58 % de cima (80 % no [compacto]): um letreiro ou título e uma instrução
 *   (`bodyLarge` `on-sky`, centralizada). Nada de botão aqui: o piso decorativo de baixo (sol, horizonte, mar) fica
 *   livre.
 * - [acoes] vai no calçadão: uma Primária L e, no máximo, uma Texto (o chamador respeita o limite).
 * - [aoNavegar] mostra o `close`/`arrow_back` (conforme [navegacao]) de 48 dp no topo do céu; [descricaoDaNavegacao]
 *   troca o rótulo de acessibilidade dele (a copy é da tela).
 * - [compacto] é a revelação: piso de 20 %, texto e raspadinha nos 80 % de cima.
 *
 * Com a fonte a 200 % o calçadão cresce e o céu encolhe, mantendo ao menos 48 dp de piso; se nem assim couber, a tela
 * rola inteira. O template não conhece grupo nem participante: tudo entra por slot.
 */
@Suppress("LongParameterList") // TASK-011: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun TemplatePalco(
    corpo: @Composable ColumnScope.() -> Unit,
    acoes: @Composable ColumnScope.() -> Unit,
    modifier: Modifier = Modifier,
    compacto: Boolean = false,
    navegacao: AmigoNavegacao = AmigoNavegacao.Fechar,
    aoNavegar: (() -> Unit)? = null,
    descricaoDaNavegacao: String? = null,
    palmeiras: Boolean = false,
) {
    val variante = if (compacto) SkyVariant.PalcoCompacto else SkyVariant.Palco
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val gutter = AmigoTheme.layout.gutterPara(maxWidth)
        val alturaDaJanela = constraints.maxHeight
        Box(modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState())) {
            CeuECalcadao(alturaDaJanela = alturaDaJanela) {
                SkyBackdrop(
                    variant = variante,
                    palmeiras = palmeiras,
                    bordaDeCalcadao = true,
                    top = { TopoDoCeu(navegacao, aoNavegar, descricaoDaNavegacao) },
                    content = { ColunaCentral(gutter, conteudo = corpo) },
                )
                Calcadao(gutter, conteudo = acoes)
            }
        }
    }
}

/**
 * O calçadão (DS §5.3): faixa `surface` com a borda de ondas (desenhada no pé do céu) onde ficam as ações: padding
 * 24 dp em cima e embaixo mais o inset da barra de navegação, gap de 8 dp, coluna de até 560 dp.
 */
@Composable
internal fun Calcadao(gutter: Dp, modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(MaterialTheme.colorScheme.surface)
            .windowInsetsPadding(WindowInsets.navigationBars),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = gutter, vertical = AmigoTheme.spacing.s6)
                .widthIn(max = AmigoTheme.layout.contentMax)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
            content = conteudo,
        )
    }
}

/**
 * Empilha o céu (primeiro filho) e o calçadão (segundo): o calçadão é medido primeiro com a altura livre e o céu leva
 * o que sobra da janela, nunca menos que o conteúdo dele pede. Dentro de um `verticalScroll`, a soma das duas partes
 * pode passar da janela e a tela rola.
 */
@Composable
private fun CeuECalcadao(alturaDaJanela: Int, conteudo: @Composable () -> Unit) {
    Layout(content = conteudo, modifier = Modifier.fillMaxWidth()) { medidas, restricoes ->
        val largura = if (restricoes.hasBoundedWidth) restricoes.maxWidth else restricoes.minWidth
        val calcadao = medidas[1].measure(
            Constraints(minWidth = largura, maxWidth = largura, minHeight = 0, maxHeight = Constraints.Infinity),
        )
        val ceu = medidas[0].measure(
            Constraints(
                minWidth = largura,
                maxWidth = largura,
                minHeight = max(alturaDaJanela - calcadao.height, 0),
                maxHeight = Constraints.Infinity,
            ),
        )
        layout(largura, ceu.height + calcadao.height) {
            ceu.place(0, 0)
            calcadao.place(0, ceu.height)
        }
    }
}
