package com.cdi.amigooculto.core.designsystem.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTopBar
import com.cdi.amigooculto.core.designsystem.componentes.SkyBackdrop
import com.cdi.amigooculto.core.designsystem.componentes.SkyVariant
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Template **Orla** (DS §5.4: listas e formulários): edge-to-edge, [SkyBackdrop] `Orla` (faixa de 200 dp de céu atrás
 * da app bar), [AmigoTopBar] com o [titulo], coluna rolável (gutter e no máximo 560 dp) e, se houver [rodape], o
 * rodapé de ação fixo.
 *
 * - [rodape] é a ação principal (Primária L, largura total); o motivo de um botão desabilitado já vem acima dele no
 *   próprio `AmigoButton`. O conteúdo rola por baixo do degradê de 24 dp que antecede o rodapé.
 * - O teclado empurra só o rodapé e a coluna (`imePadding`): o céu e a barra ficam parados.
 * - A barra vira `surface-container` assim que a coluna rola.
 * - [arranjo] é o espaço entre os blocos da coluna (padrão: 8 dp, o espaço entre itens de lista).
 */
@Suppress("LongParameterList") // TASK-011: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun TemplateOrla(
    titulo: String,
    modifier: Modifier = Modifier,
    navegacao: AmigoNavegacao = AmigoNavegacao.Voltar,
    aoNavegar: (() -> Unit)? = null,
    acoesDaBarra: @Composable RowScope.() -> Unit = {},
    rodape: (@Composable ColumnScope.() -> Unit)? = null,
    arranjo: Arrangement.Vertical = Arrangement.spacedBy(AmigoTheme.spacing.s2),
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    val rolagem = rememberScrollState()
    val rolado by remember { derivedStateOf { rolagem.value > 0 } }
    BoxWithConstraints(modifier = modifier.fillMaxSize()) {
        val gutter = AmigoTheme.layout.gutterPara(maxWidth)
        SkyBackdrop(variant = SkyVariant.Orla, modifier = Modifier.matchParentSize())
        Column(modifier = Modifier.fillMaxSize().imePadding()) {
            AmigoTopBar(
                titulo = titulo,
                navegacao = navegacao,
                aoNavegar = aoNavegar,
                rolado = rolado,
                acoes = acoesDaBarra,
            )
            Column(modifier = Modifier.weight(1f).fillMaxWidth().verticalScroll(rolagem)) {
                ColunaCentral(
                    gutter = gutter,
                    modifier = Modifier.padding(bottom = AmigoTheme.spacing.s4),
                    arranjo = arranjo,
                    alinhamento = Alignment.Start,
                    conteudo = conteudo,
                )
            }
            if (rodape != null) RodapeDeAcao(gutter, rodape)
        }
    }
}

/**
 * Rodapé de ação fixo: `surface` com padding de 16 dp mais o inset da barra de navegação, e um degradê de 24 dp por
 * cima (do transparente à superfície) para o conteúdo rolar por baixo sem corte seco.
 */
@Composable
private fun RodapeDeAcao(gutter: Dp, conteudo: @Composable ColumnScope.() -> Unit) {
    val superficie = MaterialTheme.colorScheme.surface
    val degrade = AmigoTheme.spacing.s6
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .drawBehind {
                val altura = degrade.toPx()
                translate(top = -altura) {
                    drawRect(
                        brush = Brush.verticalGradient(
                            colors = listOf(superficie.copy(alpha = 0f), superficie),
                            startY = 0f,
                            endY = altura,
                        ),
                        size = Size(size.width, altura),
                    )
                }
            }
            .background(superficie)
            .navigationBarsPadding(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .padding(horizontal = gutter, vertical = AmigoTheme.layout.bottomBarPadding)
                .widthIn(max = AmigoTheme.layout.contentMax)
                .fillMaxWidth(),
            content = conteudo,
        )
    }
}
