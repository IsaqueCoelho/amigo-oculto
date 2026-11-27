package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** `CheckboxItem` (adição da spec de telas): a linha inteira é o alvo, o estado é anunciado e o desabilitado explica. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp-xhdpi")
class CheckboxItemTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun tocar_em_qualquer_ponto_da_linha_alterna_a_caixa() {
        compose.setContent { AmigoOcultoTheme(escuro = false) { GaleriaDeCheckbox() } }

        compose.onNodeWithText("Ana").assertIsOff().assertHasClickAction().performClick()
        compose.onNodeWithText("Ana").assertIsOn()
        compose.onNodeWithText("Ana").performClick()
        compose.onNodeWithText("Ana").assertIsOff()
    }

    @Test
    fun o_item_e_uma_caixa_de_selecao_que_anuncia_a_descricao_de_estado_dada() {
        compose.setContent { AmigoOcultoTheme(escuro = false) { GaleriaDeCheckbox() } }

        val marcado = compose.onNodeWithText("Beto").assertIsOn().fetchSemanticsNode().config
        assertEquals(Role.Checkbox, marcado[SemanticsProperties.Role])
        assertEquals("marcada, 1 de 2", marcado[SemanticsProperties.StateDescription])
        // sem descrição, vale o anúncio do sistema (nada de texto nosso)
        assertTrue(SemanticsProperties.StateDescription !in compose.onNodeWithText("Ana").fetchSemanticsNode().config)
    }

    @Test
    fun desabilitado_nao_alterna_anuncia_desativado_e_o_apoio_explica_o_porque() {
        var chamadas = 0
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                CheckboxItem(
                    titulo = "Carla Souza",
                    marcado = false,
                    aoAlternar = { chamadas++ },
                    apoio = "Já não se tiram",
                    habilitado = false,
                )
            }
        }

        val item = compose.onNodeWithText("Carla Souza").assertIsNotEnabled()
        item.performClick()
        assertEquals(0, chamadas)
        val textos = item.fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        assertEquals(listOf("Carla Souza", "Já não se tiram"), textos)
    }

    @Test
    fun medidas_e_textos_em_claro_escuro_e_fonte_grande() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeCheckbox() }

        bancada.percorrer("checkbox-item") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
        }
    }
}
