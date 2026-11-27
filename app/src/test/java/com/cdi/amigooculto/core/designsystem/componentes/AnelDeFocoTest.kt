package com.cdi.amigooculto.core.designsystem.componentes

import android.graphics.Bitmap
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.InputMode
import androidx.compose.ui.input.InputModeManager
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.platform.LocalInputModeManager
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.rules.TemporaryFolder
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * Check 7: o foco visível de teclado/D-pad é o anel `focus-ring` de 2 dp com 2 dp de folga, nos componentes
 * interativos de toque (botão, botão de ícone, item de lista), no claro e no escuro. O pixel 3 dp à esquerda da
 * borda do componente (meio do traço de 2 dp que começa a 2 dp de folga) precisa ter a cor do token.
 */
@OptIn(ExperimentalTestApi::class, ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h640dp")
class AnelDeFocoTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    private fun confere(nome: String, escuro: Boolean, conteudo: @Composable () -> Unit) {
        var modoDeEntrada: InputModeManager? = null
        compose.setContent {
            modoDeEntrada = LocalInputModeManager.current
            AmigoOcultoTheme(escuro = escuro) {
                Box(modifier = Modifier.padding(AREA_DO_ANEL)) { conteudo() }
            }
        }
        val alvo = compose.onNode(hasClickAction())
        val antes = pixelDoAnel(alvo)
        // Foco de teclado de verdade: o toque não foca clicáveis, a tecla Tab muda o modo de entrada e foca o primeiro.
        compose.runOnUiThread { modoDeEntrada?.requestInputMode(InputMode.Keyboard) }
        compose.onRoot().performKeyInput {
            keyDown(Key.Tab)
            keyUp(Key.Tab)
        }
        compose.waitForIdle()
        alvo.assertIsFocused()
        val depois = pixelDoAnel(alvo)
        val esperado = (if (escuro) AmigoDarkExtras.focusRing else AmigoLightExtras.focusRing)
        assertTrue("sem foco não há anel ($nome): $antes", !perto(antes, esperado))
        assertTrue("o anel focus-ring aparece com foco ($nome): $depois", perto(depois, esperado))
        compose.onRoot().captureRoboImage("$PASTA_DAS_CAPTURAS/foco-$nome-${if (escuro) "escuro" else "claro"}.png")
    }

    private fun pixelDoAnel(alvo: SemanticsNodeInteraction): Int {
        val caixa = alvo.fetchSemanticsNode().boundsInRoot
        val imagem: Bitmap = compose.onRoot().paraBitmap(temporarios.novaCaptura())
        val densidade = compose.density.density
        val x = (caixa.left - MEIO_DO_ANEL_DP * densidade).toInt()
        val y = ((caixa.top + caixa.bottom) / 2f).toInt()
        return imagem.getPixel(x, y)
    }

    private fun perto(pixel: Int, esperado: Color): Boolean {
        val alvo = esperado.toArgb()
        return (0..2).all { canal ->
            val deslocamento = canal * BITS_POR_CANAL
            abs(((pixel shr deslocamento) and CANAL) - ((alvo shr deslocamento) and CANAL)) <= TOLERANCIA
        }
    }

    @Test
    fun botao_no_claro() = confere("botao", escuro = false) { AmigoButton(texto = "Sortear", onClick = {}) }

    @Test
    fun botao_no_escuro() = confere("botao", escuro = true) { AmigoButton(texto = "Sortear", onClick = {}) }

    @Test
    fun botao_de_icone_no_claro() = confere("botao-de-icone", escuro = false) {
        AmigoIconButton(icone = AmigoIcons.Close, contentDescription = "Fechar", onClick = {})
    }

    @Test
    fun botao_de_icone_no_escuro() = confere("botao-de-icone", escuro = true) {
        AmigoIconButton(icone = AmigoIcons.Close, contentDescription = "Fechar", onClick = {})
    }

    @Test
    fun item_de_lista_no_claro() = confere("item-de-lista", escuro = false) {
        AmigoListItem(titulo = "Ana Souza", aoClicar = {})
    }

    @Test
    fun item_de_lista_no_escuro() = confere("item-de-lista", escuro = true) {
        AmigoListItem(titulo = "Ana Souza", aoClicar = {})
    }

    private companion object {
        val AREA_DO_ANEL = 24.dp
        const val MEIO_DO_ANEL_DP = 3f
        const val BITS_POR_CANAL = 8
        const val CANAL = 0xFF
        const val TOLERANCIA = 10
    }
}
