package com.cdi.amigooculto.core.designsystem.componentes

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/** Chips e progresso (DS §5.1, §5.2): check 12 (status nunca só por cor) e as capturas. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp-xhdpi")
class ChipsEProgressoTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    @Test
    fun galeria_de_chips_tem_textos_inteiros_e_capturas() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeChips() }
        bancada.percorrer("chips") {
            compose.assertTextosInteiros()
            assertTrue(compose.onNodeWithText("Pendente").getUnclippedBoundsInRoot().height >= 32.dp)
        }
    }

    @Test
    fun galeria_de_progresso_tem_textos_inteiros_e_capturas() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeProgresso() }
        bancada.percorrer("progresso") { compose.assertTextosInteiros() }
    }

    @Test
    fun pendente_e_revelou_tem_icone_e_texto_e_se_distinguem_em_escala_de_cinza() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Row(modifier = Modifier.padding(8.dp)) {
                    StatusChip("Chip", AmigoIcons.HourglassEmpty, AmigoChipTom.Contorno, Modifier.testTag("pendente"))
                    StatusChip("Chip", AmigoIcons.CheckCircle, AmigoChipTom.Sucesso, Modifier.testTag("revelou"))
                }
            }
        }
        val pendente = compose.onNodeWithTag("pendente").paraBitmap(temporarios.novaCaptura())
        val revelou = compose.onNodeWithTag("revelou").paraBitmap(temporarios.novaCaptura())
        assertEquals(pendente.width, revelou.width)
        assertEquals(pendente.height, revelou.height)
        assertTrue("o chip tem o rótulo em texto", compose.onAllNodesWithText("Chip").fetchSemanticsNodes().size == 2)

        // Mesmo texto nos dois: o que sobra na diferença em cinza é o ícone e o contorno, não a cor do tom.
        val diferenca = diferencaMediaEmCinza(pendente, revelou)
        assertTrue("Pendente e Revelou iguais em escala de cinza: $diferenca", diferenca > LIMITE_DE_DIFERENCA)
    }

    @Test
    fun barra_expoe_o_intervalo_e_a_contagem_conclui_com_icone_e_texto() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                ProgressCount(feitos = 8, total = 8, rotulo = "8 de 8 revelaram", rotuloDeConclusao = "Todos revelaram")
            }
        }
        compose.onNodeWithText("Todos revelaram").assertIsDisplayed()
        val info = compose.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.ProgressBarRangeInfo))
            .fetchSemanticsNode().config[SemanticsProperties.ProgressBarRangeInfo]
        assertEquals(1f, info.current, 0f)
        assertEquals(0f..1f, info.range)
    }

    @Test
    fun contagem_parcial_mostra_o_rotulo_do_chamador() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                ProgressCount(feitos = 3, total = 8, rotulo = "3 de 8 revelaram", rotuloDeConclusao = "Todos revelaram")
            }
        }
        compose.onNodeWithText("3 de 8 revelaram").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Todos revelaram").fetchSemanticsNodes().isEmpty())
    }

    private fun diferencaMediaEmCinza(a: Bitmap, b: Bitmap): Double {
        var soma = 0.0
        for (y in 0 until a.height) {
            for (x in 0 until a.width) soma += abs(cinza(a.getPixel(x, y)) - cinza(b.getPixel(x, y)))
        }
        return soma / (a.width * a.height)
    }

    private fun cinza(pixel: Int): Double {
        val r = (pixel shr 16) and 0xFF
        val g = (pixel shr 8) and 0xFF
        val b = pixel and 0xFF
        return LUMA_R * r + LUMA_G * g + LUMA_B * b
    }

    private companion object {
        const val LIMITE_DE_DIFERENCA = 1.0
        const val LUMA_R = 0.2126
        const val LUMA_G = 0.7152
        const val LUMA_B = 0.0722
    }
}
