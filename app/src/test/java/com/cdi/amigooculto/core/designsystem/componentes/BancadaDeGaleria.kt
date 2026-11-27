package com.cdi.amigooculto.core.designsystem.componentes

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsNode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.rules.TemporaryFolder
import java.io.File

/** Uma das quatro situações do §5.4 em que cada componente é conferido e capturado. */
internal data class ConfigDeCaptura(val nome: String, val escuro: Boolean, val fonte: Float, val larguraDp: Int) {
    val fonteGrande: Boolean get() = fonte > 1f
}

/** Claro e escuro em 360 dp, e os dois de novo com `fontScale = 2f` em 320 dp (DS §5.4, checks 5 e 6). */
internal val CAPTURAS = listOf(
    ConfigDeCaptura("claro", escuro = false, fonte = 1f, larguraDp = 360),
    ConfigDeCaptura("escuro", escuro = true, fonte = 1f, larguraDp = 360),
    ConfigDeCaptura("claro-fonte2x-320dp", escuro = false, fonte = 2f, larguraDp = 320),
    ConfigDeCaptura("escuro-fonte2x-320dp", escuro = true, fonte = 2f, larguraDp = 320),
)

/** As duas de fonte normal. */
internal val CAPTURAS_NORMAIS = CAPTURAS.filterNot { it.fonteGrande }

/**
 * As duas de fonte grande. Quem monta o componente numa janela própria (diálogo, folha) roda estas num teste com
 * `@Config(qualifiers = "w320dp-…", fontScale = 2f)`: a janela lê a escala da configuração do sistema, não do
 * `CompositionLocal` da galeria.
 */
internal val CAPTURAS_FONTE_GRANDE = CAPTURAS.filter { it.fonteGrande }

/** Tela de 320 dp, onde a fonte a 200 % é conferida (DS §5.4, check 6). */
internal const val TELA_320_DP = "w320dp-h800dp-xhdpi"

internal const val TAG_DA_GALERIA = "galeria"

/** Pasta das capturas (não versionada): `recordRoborazziDebug` as grava, o `testDebugUnitTest` comum só confere. */
internal const val PASTA_DAS_CAPTURAS = "build/outputs/roborazzi"

/**
 * Monta uma galeria do design system uma única vez e a percorre pelas [CAPTURAS]: o estado da configuração troca o
 * tema, a escala da fonte e a largura sem recompor do zero, e cada passo roda as verificações e a captura Roborazzi.
 */
internal class BancadaDeGaleria(private val compose: ComposeContentTestRule) {
    private var atual by mutableStateOf(CAPTURAS.first())

    val configuracao: ConfigDeCaptura get() = atual

    fun montar(conteudo: @Composable () -> Unit) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, atual.fonte)) {
                PalcoDaGaleria(escuro = atual.escuro) {
                    Box(modifier = Modifier.width(atual.larguraDp.dp).testTag(TAG_DA_GALERIA)) { conteudo() }
                }
            }
        }
        compose.waitForIdle()
    }

    fun usar(config: ConfigDeCaptura) {
        atual = config
        compose.waitForIdle()
        // Os 150 ms do "carregando" e as entradas animadas passam antes de conferir e capturar.
        compose.mainClock.advanceTimeBy(ESPERA_DA_GALERIA_MS)
    }

    /**
     * Percorre as quatro configurações: captura `<componente>-<config>.png` e depois [verificar] (a imagem fica
     * mesmo se falhar). [avancarAntesDeCapturarMs] move o relógio antes de cada captura (animações que giram sem fim).
     */
    fun percorrer(
        componente: String,
        configs: List<ConfigDeCaptura> = CAPTURAS,
        alvo: () -> SemanticsNodeInteraction = { compose.onNodeWithTag(TAG_DA_GALERIA) },
        avancarAntesDeCapturarMs: Long = 0L,
        verificar: (ConfigDeCaptura) -> Unit = {},
    ) {
        configs.forEach { config ->
            usar(config)
            if (avancarAntesDeCapturarMs > 0L) compose.mainClock.advanceTimeBy(avancarAntesDeCapturarMs)
            alvo().captureRoboImage("$PASTA_DAS_CAPTURAS/$componente-${config.nome}.png")
            verificar(config)
        }
    }

    /** O diálogo é outra janela: a captura e as verificações olham o nó dele. */
    fun alvoDoDialogo(): SemanticsNodeInteraction = compose.onNode(isDialog())
}

/** Check 5: todo alvo tocável mede pelo menos 48 x 48 dp (a altura mínima do item de lista é conferida à parte). */
internal fun ComposeContentTestRule.assertAlvosTocaveis(minimo: Dp = 48.dp) {
    val nos = onAllNodes(hasClickAction()).fetchSemanticsNodes()
    assertTrue("a galeria precisa ter alvos tocáveis", nos.isNotEmpty())
    val densidade = density.density
    nos.forEach { no ->
        val alvo = no.touchBoundsInRoot
        val largura = alvo.width / densidade
        val altura = alvo.height / densidade
        assertTrue("alvo de ${largura}x$altura dp (< $minimo): ${no.config}", largura >= minimo.value - 0.5f)
        assertTrue("alvo de ${largura}x$altura dp (< $minimo): ${no.config}", altura >= minimo.value - 0.5f)
    }
}

/**
 * Check 6: nenhum texto fica cortado (reticências ou excesso de altura) nem sai da largura da galeria, e dois textos
 * nunca se sobrepõem.
 */
internal fun ComposeContentTestRule.assertTextosInteiros(
    raiz: () -> Rect = { onNodeWithTag(TAG_DA_GALERIA).fetchSemanticsNode().boundsInRoot },
) {
    val galeria = raiz()
    val textos = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
    assertTrue("a galeria precisa ter textos", textos.isNotEmpty())
    textos.forEach { no ->
        val resultados = mutableListOf<TextLayoutResult>()
        no.config[SemanticsActions.GetTextLayoutResult].action?.invoke(resultados)
        resultados.forEach { texto ->
            val linhas = 0 until texto.lineCount
            val editavel = no.config.contains(SemanticsProperties.EditableText)
            val reticencias = linhas.any { texto.isLineEllipsized(it) }
            val larguraDaLinha = linhas.maxOf { texto.getLineRight(it) - texto.getLineLeft(it) }
            val detalhe = "linhas=${texto.lineCount} reticencias=$reticencias linha=$larguraDaLinha " +
                "caixa=${texto.size} altura=${texto.didOverflowHeight}"
            assertTrue("texto cortado ($detalhe): ${no.config}", !reticencias && (!texto.didOverflowHeight || editavel))
            assertTrue("texto mais largo que a caixa ($detalhe): ${no.config}", larguraDaLinha <= texto.size.width + 1f)
        }
        val caixa = no.boundsInRoot
        assertTrue("texto fora da largura: ${no.config}", caixa.left >= galeria.left - TOLERANCIA_PX)
        assertTrue("texto fora da largura: ${no.config}", caixa.right <= galeria.right + TOLERANCIA_PX)
    }
    // O nó do texto digitado é a própria caixa do campo (o rótulo flutua dentro dela): só os rótulos entram na conta.
    val rotulos = textos.filterNot { it.config.contains(SemanticsProperties.EditableText) }
    for (a in rotulos.indices) {
        for (b in a + 1 until rotulos.size) {
            val comum = rotulos[a].boundsInRoot.intersect(rotulos[b].boundsInRoot)
            val sobrepoe = comum.width > TOLERANCIA_PX && comum.height > TOLERANCIA_PX
            val nomes = "${rotulos[a].descricao()} (${rotulos[a].boundsInRoot}) e ${rotulos[b].descricao()} " +
                "(${rotulos[b].boundsInRoot})"
            assertEquals("textos sobrepostos: $nomes", false, sobrepoe)
        }
    }
}

private const val TOLERANCIA_PX = 1.5f

private const val ESPERA_DA_GALERIA_MS = 400L

private fun SemanticsNode.descricao(): String = if (config.contains(SemanticsProperties.Text)) {
    config[SemanticsProperties.Text].joinToString { it.text }
} else {
    config.toString()
}

/**
 * A imagem do nó como bitmap. O `captureToImage` do Compose não fecha no Robolectric com o Roborazzi na pilha, então
 * o nó é gravado num PNG temporário (como o harness faz) e lido de volta.
 */
@OptIn(ExperimentalRoborazziApi::class)
internal fun SemanticsNodeInteraction.paraBitmap(arquivo: File): Bitmap {
    captureRoboImage(arquivo, roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record))
    return requireNotNull(BitmapFactory.decodeFile(arquivo.path)) { "captura vazia: ${arquivo.path}" }
}

/** A tela inteira (todas as janelas) como bitmap, pelo mesmo caminho do [paraBitmap]. */
@OptIn(ExperimentalRoborazziApi::class)
internal fun telaParaBitmap(arquivo: File): Bitmap {
    captureScreenRoboImage(arquivo, roborazziOptions = RoborazziOptions(taskType = RoborazziTaskType.Record))
    return requireNotNull(BitmapFactory.decodeFile(arquivo.path)) { "captura vazia: ${arquivo.path}" }
}

/** Um PNG novo na pasta temporária do teste. */
internal fun TemporaryFolder.novaCaptura(): File = newFile("captura-${System.nanoTime()}.png")
