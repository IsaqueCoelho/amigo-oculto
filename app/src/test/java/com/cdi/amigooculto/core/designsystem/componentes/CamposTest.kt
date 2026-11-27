package com.cdi.amigooculto.core.designsystem.componentes

import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Campo de texto (DS §5.1) e o preset de campo de nome do bloco D3 (T-privacidade do teclado, MASVS-STORAGE-2). */
@OptIn(ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp-xhdpi")
class CamposTest {
    @get:Rule
    val compose = createComposeRule()

    /** Guarda o `EditorInfo` que o teclado receberia do campo, já com o que o design system somou a ele. */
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

    @Test
    fun campo_de_nome_desliga_autocorrecao() {
        val preset = AmigoTextFieldDefaults.campoDeNome()
        assertEquals(false, preset.autoCorrectEnabled)
        assertEquals(KeyboardCapitalization.Words, preset.capitalization)
        assertEquals(KeyboardOptions(KeyboardCapitalization.Words, false, imeAction = ImeAction.Next), preset)

        val espiao = EspiaoDoTeclado()
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                InterceptPlatformTextInput(espiao) {
                    AmigoTextField(valor = "", aoMudar = {}, rotulo = "Nome")
                }
            }
        }
        compose.onNode(hasSetTextAction()).requestFocus()
        compose.waitForIdle()

        val editor = espiao.editor ?: error("o campo não pediu o teclado")
        assertEquals(
            "iniciais maiúsculas em cada palavra",
            android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS,
            editor.inputType and android.text.InputType.TYPE_TEXT_FLAG_CAP_WORDS,
        )
        assertEquals(
            "sem autocorreção",
            0,
            editor.inputType and android.text.InputType.TYPE_TEXT_FLAG_AUTO_CORRECT,
        )
        assertTrue(
            "o teclado não aprende com o nome (IME_FLAG_NO_PERSONALIZED_LEARNING)",
            editor.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0,
        )
    }

    @Test
    fun o_campo_nao_define_autofill() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) { AmigoTextField(valor = "Ana", aoMudar = {}, rotulo = "Nome") }
        }
        val config = compose.onNode(hasSetTextAction()).fetchSemanticsNode().config
        assertFalse("contentType (autofill) não pode estar definido", config.contains(SemanticsProperties.ContentType))
    }

    @Test
    fun galeria_tem_alvos_de_48dp_textos_inteiros_e_capturas() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeCampos() }
        bancada.percorrer("campos") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
        }
    }

    @Test
    fun contador_aparece_a_partir_de_30_caracteres_e_o_limpar_mede_48dp() {
        var valor by mutableStateOf("a".repeat(AmigoTextFieldDefaults.CONTADOR_A_PARTIR_DE - 1))
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoTextField(valor = valor, aoMudar = { valor = it }, rotulo = "Nome", limite = 40)
            }
        }
        assertTrue(compose.onAllNodesWithText("29/40").fetchSemanticsNodes().isEmpty())

        valor += "a"
        compose.waitForIdle()
        compose.onNodeWithText("30/40").assertIsDisplayed()

        val limpar = compose.onNodeWithContentDescription("Limpar")
        assertTrue(limpar.getUnclippedBoundsInRoot().let { it.width >= 48.dp && it.height >= 48.dp })
        limpar.performClick()
        assertEquals("", valor)
    }

    @Test
    fun erro_tem_icone_mensagem_e_mantem_o_texto() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoTextField(valor = "Ana", aoMudar = {}, rotulo = "Nome", erro = "Já existe uma Ana neste grupo.")
            }
        }
        compose.onNodeWithText("Já existe uma Ana neste grupo.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Erro").assertIsDisplayed()
        compose.onNode(hasSetTextAction()).assertTextContains("Ana")
        val config = compose.onNode(hasSetTextAction()).fetchSemanticsNode().config
        assertEquals("Já existe uma Ana neste grupo.", config[SemanticsProperties.Error])
    }
}
