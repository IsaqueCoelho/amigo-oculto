package com.cdi.amigooculto.harness

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RoborazziOptions
import com.github.takahirom.roborazzi.RoborazziTaskType
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode

/**
 * Prova de que a pilha compoe: Robolectric + Compose ui-test + Roborazzi. Grava o screenshot de um
 * composable minimo, verifica a mesma tela contra a gravacao e confirma que uma tela diferente
 * reprova. A gravacao fica numa pasta temporaria: nenhum golden depende do ambiente.
 */
@OptIn(ExperimentalRoborazziApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class ComposeRoborazziHarnessTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val pasta = TemporaryFolder()

    private var texto by mutableStateOf("Harness de teste")

    @Test
    fun compoe_grava_e_verifica_screenshot() {
        compose.setContent { MaterialTheme { Text(texto) } }
        compose.onNodeWithText("Harness de teste").assertIsDisplayed()
        val gravacao = pasta.newFile("harness.png")

        compose.onRoot().captureRoboImage(gravacao, roborazziOptions = opcoes(RoborazziTaskType.Record))
        assertTrue(gravacao.length() > 0L)

        compose.onRoot().captureRoboImage(gravacao, roborazziOptions = opcoes(RoborazziTaskType.Verify))
    }

    @Test
    fun verificacao_reprova_quando_a_tela_muda() {
        compose.setContent { MaterialTheme { Text(texto) } }
        val gravacao = pasta.newFile("harness.png")
        compose.onRoot().captureRoboImage(gravacao, roborazziOptions = opcoes(RoborazziTaskType.Record))

        texto = "Outra tela completamente diferente"
        compose.waitForIdle()

        assertThrows(AssertionError::class.java) {
            compose.onRoot().captureRoboImage(gravacao, roborazziOptions = opcoes(RoborazziTaskType.Verify))
        }
    }

    private fun opcoes(tipo: RoborazziTaskType) = RoborazziOptions(taskType = tipo)
}
