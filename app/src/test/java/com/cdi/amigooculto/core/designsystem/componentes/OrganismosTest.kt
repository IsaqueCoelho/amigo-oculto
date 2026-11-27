package com.cdi.amigooculto.core.designsystem.componentes

import android.graphics.Bitmap
import androidx.compose.runtime.remember
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.click
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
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
import org.robolectric.shadows.ShadowDialog
import kotlin.math.abs

/** Diálogo e folha (DS §5.3): o destrutivo (check 15), Voltar e scrim cancelam, e as capturas de cada um. */
@OptIn(ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class OrganismosTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    private fun dialogoDestrutivo(aoCancelar: () -> Unit = {}, aoConfirmar: () -> Unit = {}) {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoDialog(
                    titulo = "Apagar o grupo Família 2026?",
                    corpo = "Os 7 nomes e o sorteio somem deste aparelho. Não dá para desfazer.",
                    rotuloConfirmar = "Apagar grupo",
                    aoConfirmar = aoConfirmar,
                    rotuloCancelar = "Cancelar",
                    aoCancelar = aoCancelar,
                    destrutivo = true,
                )
            }
        }
        compose.waitForIdle()
    }

    /** O cartão sozinho, na janela principal e com o teclado como modo de entrada (no toque, botão não recebe foco). */
    private fun corpoDestrutivo() {
        compose.setContent {
            val modoDeEntrada = LocalInputModeManager.current
            remember { modoDeEntrada.requestInputMode(InputMode.Keyboard) }
            AmigoOcultoTheme(escuro = false) {
                CorpoDoDialogo(
                    titulo = "Apagar o grupo Família 2026?",
                    corpo = "Os 7 nomes e o sorteio somem deste aparelho. Não dá para desfazer.",
                    rotuloConfirmar = "Apagar grupo",
                    aoConfirmar = {},
                    rotuloCancelar = "Cancelar",
                    aoCancelar = {},
                    modifier = Modifier,
                    destrutivo = true,
                    icone = AmigoIcons.Warning,
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun dialogo_destrutivo_nomeia_o_objeto_e_da_o_foco_inicial_a_cancelar() {
        corpoDestrutivo()
        compose.onNodeWithText("Apagar o grupo Família 2026?").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsFocused()
    }

    @Test
    fun dialogo_destrutivo_usa_error_e_on_error_no_botao_perigo() {
        corpoDestrutivo()
        val imagem = compose.onNodeWithText("Apagar grupo").paraBitmap(temporarios.novaCaptura())
        // Um pixel do container (perto da borda esquerda, longe do rótulo) tem a cor `error` do tema claro.
        val container = imagem.getPixel(imagem.width / BORDA, imagem.height / 2)
        assertTrue(
            "container do Perigo = error: ${container.toString(16)}",
            perto(container, AmigoLightColors.error.toArgb()),
        )
        // O rótulo é `on-error`: existe ao menos um pixel dessa cor no botão.
        assertTrue("rótulo em on-error", contem(imagem, AmigoLightColors.onError.toArgb()))
    }

    @Test
    fun voltar_cancela_o_dialogo() {
        var cancelou = 0
        dialogoDestrutivo(aoCancelar = { cancelou++ })
        compose.runOnUiThread { ShadowDialog.getLatestDialog().onBackPressed() }
        compose.waitForIdle()
        assertEquals(1, cancelou)
    }

    @Test
    fun toque_no_scrim_cancela_o_dialogo() {
        var cancelou = 0
        dialogoDestrutivo(aoCancelar = { cancelou++ })
        compose.onNode(isDialog()).performTouchInput { click(Offset(CANTO_DO_SCRIM, CANTO_DO_SCRIM)) }
        compose.waitForIdle()
        assertEquals(1, cancelou)
    }

    @Test
    fun cancelar_e_confirmar_chamam_cada_um_a_sua_acao() {
        var cancelou = 0
        var confirmou = 0
        dialogoDestrutivo(aoCancelar = { cancelou++ }, aoConfirmar = { confirmou++ })
        compose.onNodeWithText("Apagar grupo").performClick()
        assertEquals(1, confirmou)
        compose.onNodeWithText("Cancelar").performClick()
        assertEquals(1, cancelou)
    }

    @Test
    fun galeria_do_dialogo_destrutivo_tem_alvos_de_48dp_e_textos_inteiros() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeDialogo(destrutivo = true) }
        bancada.percorrer("dialogo-destrutivo", alvo = bancada::alvoDoDialogo) {
            compose.onNode(isDialog()).assertIsDisplayed()
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros(raiz = { compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot })
        }
    }

    @Test
    fun galeria_do_dialogo_comum_gera_capturas() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeDialogo(destrutivo = false) }
        bancada.percorrer("dialogo", alvo = bancada::alvoDoDialogo) {
            compose.onNodeWithText("Sortear agora?").assertIsDisplayed()
            assertTrue(compose.onAllNodesWithText("Sortear").fetchSemanticsNodes().isNotEmpty())
        }
    }

    @Test
    fun folha_mostra_alca_e_conteudo_e_gera_capturas() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeFolha() }
        bancada.percorrer("folha", alvo = { compose.onNodeWithText("Adicionar pessoa") }) {
            compose.onNodeWithContentDescription("Alça da folha").assertIsDisplayed()
            compose.onNodeWithText("Adicionar pessoa").assertIsDisplayed()
            compose.assertAlvosTocaveis()
        }
    }

    private fun perto(pixel: Int, esperado: Int): Boolean = (0..2).all { canal ->
        val deslocamento = canal * BITS_POR_CANAL
        abs(((pixel shr deslocamento) and CANAL) - ((esperado shr deslocamento) and CANAL)) <= TOLERANCIA
    }

    private fun contem(imagem: Bitmap, esperado: Int): Boolean {
        for (y in 0 until imagem.height) {
            for (x in 0 until imagem.width) if (perto(imagem.getPixel(x, y), esperado)) return true
        }
        return false
    }

    private companion object {
        const val BORDA = 8
        const val CANTO_DO_SCRIM = 4f
        const val BITS_POR_CANAL = 8
        const val CANAL = 0xFF
        const val TOLERANCIA = 12
    }
}
