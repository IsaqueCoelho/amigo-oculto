package com.cdi.amigooculto.core.designsystem.templates

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.SkyBackdrop
import com.cdi.amigooculto.core.designsystem.componentes.SkyBackdropDefaults
import com.cdi.amigooculto.core.designsystem.componentes.SkyVariant
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import androidx.compose.foundation.lazy.items as itensDoLazy

private const val CHAVE_DO_CABECALHO = "palco-lista-cabecalho"
private const val CHAVE_DA_FOLGA = "palco-lista-folga"
private const val CHAVE_DO_FIM = "palco-lista-fim"

/**
 * Template **Palco + lista** (spec *Templates e adições*, DS §5.4: passagem): o cabeçalho é um `SkyBackdrop(palco
 * compacto)` com a altura do conteúdo (no mínimo 280 dp) e, logo abaixo, o calçadão que **contém a lista**. A tela
 * inteira rola num `LazyColumn` e o cabeçalho é o primeiro item.
 *
 * - [cabecalho] vai no céu, nos 80 % de cima (um letreiro ou título e uma instrução em `on-sky`); sem botão.
 * - [lista] monta os itens do calçadão: use `item`/`items` do [PalcoListaScope], que já põem a margem lateral e a
 *   coluna de 560 dp. Itens da lista ficam 8 dp separados.
 * - [aoNavegar] mostra o `close`/`arrow_back` de 48 dp no topo do céu; [descricaoDaNavegacao] troca o rótulo de
 *   acessibilidade dele (a copy é da tela).
 *
 * O template não conhece grupo nem participante: cabeçalho e itens são slots.
 */
@Suppress("LongParameterList") // TASK-011: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun TemplatePalcoLista(
    cabecalho: @Composable ColumnScope.() -> Unit,
    lista: PalcoListaScope.() -> Unit,
    modifier: Modifier = Modifier,
    navegacao: AmigoNavegacao = AmigoNavegacao.Fechar,
    aoNavegar: (() -> Unit)? = null,
    descricaoDaNavegacao: String? = null,
    estado: LazyListState = rememberLazyListState(),
) {
    BoxWithConstraints(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface)) {
        val gutter = AmigoTheme.layout.gutterPara(maxWidth)
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = estado,
            verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        ) {
            item(key = CHAVE_DO_CABECALHO) {
                SkyBackdrop(
                    variant = SkyVariant.PalcoCompacto,
                    modifier = Modifier.fillMaxWidth().heightIn(min = SkyBackdropDefaults.ListHeaderMinHeight),
                    bordaDeCalcadao = true,
                    top = { TopoDoCeu(navegacao, aoNavegar, descricaoDaNavegacao) },
                    content = { ColunaCentral(gutter, conteudo = cabecalho) },
                )
            }
            item(key = CHAVE_DA_FOLGA) { Spacer(Modifier.height(AmigoTheme.spacing.s4)) }
            PalcoListaScope(this, gutter).lista()
            item(key = CHAVE_DO_FIM) {
                Spacer(Modifier.windowInsetsBottomHeight(WindowInsets.navigationBars).height(AmigoTheme.spacing.s6))
            }
        }
    }
}

/**
 * Onde a lista do [TemplatePalcoLista] é montada: os mesmos `item` e `items` do `LazyListScope`, mas cada item já
 * sai com a margem lateral e a coluna de até 560 dp do template.
 */
class PalcoListaScope internal constructor(private val escopo: LazyListScope, private val gutter: Dp) {
    /** Um item da lista. */
    fun item(key: Any? = null, content: @Composable LazyItemScope.() -> Unit) {
        escopo.item(key) {
            ColunaCentral(gutter = gutter, alinhamento = Alignment.Start) { content() }
        }
    }

    /** Um item para cada elemento de [itens]. */
    fun <T> items(
        itens: List<T>,
        key: ((item: T) -> Any)? = null,
        conteudo: @Composable LazyItemScope.(item: T) -> Unit,
    ) {
        escopo.itensDoLazy(items = itens, key = key) { item ->
            ColunaCentral(gutter = gutter, alinhamento = Alignment.Start) { conteudo(item) }
        }
    }
}
