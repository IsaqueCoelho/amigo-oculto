package com.cdi.amigooculto.core.designsystem.componentes

import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * TASK-017: os campos do formulário da troca. O "Local" usa o preset de teclado dos campos de nome (E2 do threat model:
 * o local pode ser um endereço), o "Valor" tem teclado numérico e o rótulo acessível com a unidade, e o "Data" é um
 * campo de escolha que abre o seletor sem teclado.
 */
@OptIn(ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp-xhdpi")
class CamposDaTrocaTest {
    @get:Rule
    val compose = createComposeRule()

    private class EspiaoDoTeclado : PlatformTextInputInterceptor {
        var editor: EditorInfo? = null

        override suspend fun interceptStartInputMethod(
            request: PlatformTextInputMethodRequest,
            nextHandler: PlatformTextInputSession,
        ): Nothing {
            editor = EditorInfo().also { request.createInputConnection(it) }
            nextHandler.startInputMethod(request)
        }
    }

    private fun editorDo(teclado: KeyboardOptions, rotulo: String = "Local"): EditorInfo {
        val espiao = EspiaoDoTeclado()
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                InterceptPlatformTextInput(espiao) {
                    AmigoTextField(valor = "", aoMudar = {}, rotulo = rotulo, teclado = teclado)
                }
            }
        }
        compose.onNode(hasSetTextAction()).requestFocus()
        compose.waitForIdle()
        return espiao.editor ?: error("o campo não pediu o teclado")
    }

    // --- Local e Valor: presets de teclado ---

    @Test
    fun o_local_tem_iniciais_de_frase_sem_autocorrecao_e_sem_aprendizado_do_teclado() {
        val preset = AmigoTextFieldDefaults.campoDeLocal()
        assertEquals(KeyboardCapitalization.Sentences, preset.capitalization)
        assertEquals(false, preset.autoCorrectEnabled)
        assertEquals(KeyboardOptions(KeyboardCapitalization.Sentences, false, imeAction = ImeAction.Next), preset)

        val editor = editorDo(preset)

        assertEquals(
            "maiúscula só no começo da frase",
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
            editor.inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
        )
        assertEquals("sem autocorreção", 0, editor.inputType and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT)
        assertTrue(
            "o teclado não aprende com o endereço (IME_FLAG_NO_PERSONALIZED_LEARNING)",
            editor.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0,
        )
    }

    @Test
    fun o_valor_pede_o_teclado_numerico_com_virgula_sem_autocorrecao_e_sem_aprendizado() {
        val preset = AmigoTextFieldDefaults.campoDeValor()
        assertEquals(KeyboardType.Decimal, preset.keyboardType)
        assertEquals(false, preset.autoCorrectEnabled)
        assertEquals(ImeAction.Done, preset.imeAction)

        val editor = editorDo(preset, rotulo = "Valor sugerido")

        assertEquals(InputType.TYPE_CLASS_NUMBER, editor.inputType and InputType.TYPE_MASK_CLASS)
        assertEquals(
            "aceita a vírgula do decimal",
            InputType.TYPE_NUMBER_FLAG_DECIMAL,
            editor.inputType and InputType.TYPE_NUMBER_FLAG_DECIMAL,
        )
        assertTrue(editor.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0)
    }

    @Test
    fun o_valor_le_o_rotulo_com_a_unidade_e_o_prefixo_so_se_ve() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoTextField(
                    valor = "50",
                    aoMudar = {},
                    rotulo = "Valor sugerido",
                    prefixo = "R$",
                    descricaoDoRotulo = "Valor sugerido, em reais",
                )
            }
        }

        compose.onNodeWithContentDescription("Valor sugerido, em reais", useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithContentDescription("em reais").assertCountEquals(0)
        // O texto digitado é o do campo; o "R$" é só desenho e o leitor de tela não o lê solto.
        compose.onNode(hasSetTextAction()).assertIsDisplayed()
    }

    // --- AmigoPickerField ---

    private fun campoDeData(
        valor: String,
        aoAbrir: () -> Unit = {},
        aoLimpar: (() -> Unit)? = {},
    ) {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoPickerField(
                    valor = valor,
                    rotulo = "Data",
                    aoAbrir = aoAbrir,
                    descricaoDoAbrir = "Escolher a data",
                    apoio = "Toque para escolher",
                    aoLimpar = aoLimpar,
                    descricaoDoLimpar = "Tirar a data",
                )
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun o_campo_de_escolha_vazio_mostra_rotulo_e_apoio_e_tocar_abre_o_seletor() {
        var aberturas = 0
        campoDeData(valor = "", aoAbrir = { aberturas++ })

        compose.onNodeWithText("Data", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithText("Toque para escolher", useUnmergedTree = true).assertIsDisplayed()
        compose.onAllNodesWithContentDescription("Tirar a data").assertCountEquals(0)

        compose.onNode(hasClickLabelEscolher()).assertHasClickAction().assertHeightIsAtLeast(56.dp).performClick()

        assertEquals(1, aberturas)
    }

    @Test
    fun com_data_o_x_tira_a_data_sem_abrir_o_seletor() {
        var aberturas = 0
        var limpezas = 0
        campoDeData(valor = "Sáb., 20 de dez. de 2026", aoAbrir = { aberturas++ }, aoLimpar = { limpezas++ })

        compose.onNodeWithText("Sáb., 20 de dez. de 2026", useUnmergedTree = true).assertIsDisplayed()
        compose.onNodeWithContentDescription("Tirar a data").assertHeightIsAtLeast(48.dp).performClick()

        assertEquals(1, limpezas)
        assertEquals(0, aberturas)
    }

    @Test
    fun sem_aoLimpar_o_campo_com_valor_nao_tem_o_x() {
        campoDeData(valor = "Sáb., 20 de dez. de 2026", aoLimpar = null)

        compose.onAllNodesWithContentDescription("Tirar a data").assertCountEquals(0)
    }

    private fun hasClickLabelEscolher() = SemanticsMatcher("clique \"Escolher a data\"") {
        it.config.contains(SemanticsActions.OnClick) &&
            it.config[SemanticsActions.OnClick].label == "Escolher a data"
    }

    private fun galeria(configs: List<ConfigDeCaptura>) {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeCamposDaTroca() }
        bancada.percorrer("campos-da-troca", configs) {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
            compose.onAllNodes(hasContentDescription("Tirar a data"))[0].assertIsDisplayed()
        }
    }

    @Test
    fun galeria_dos_campos_da_troca_tem_alvos_de_48dp_textos_inteiros_no_claro_e_no_escuro() {
        galeria(CAPTURAS_NORMAIS)
    }

    @Test
    @Config(qualifiers = "w320dp-h1400dp-xhdpi", fontScale = 2f) // 320 dp de largura; alta, para os cinco campos caberem
    fun campos_da_troca_a_200_por_cento_em_320dp_nao_cortam_texto() {
        galeria(CAPTURAS_FONTE_GRANDE)
    }
}
