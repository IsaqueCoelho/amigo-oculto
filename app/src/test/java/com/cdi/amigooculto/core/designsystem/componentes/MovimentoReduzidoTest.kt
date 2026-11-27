package com.cdi.amigooculto.core.designsystem.componentes

import android.app.Application
import android.provider.Settings
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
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
 * Check 11 nos componentes: com "Remover animações" (`ANIMATOR_DURATION_SCALE = 0`) não há escala nem deslize, só
 * fade. Os limites do `boundsInRoot` incluem a transformação do layer, então a escala aparece na largura medida.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class MovimentoReduzidoTest {
    @get:Rule
    val compose = createComposeRule()

    private fun removerAnimacoes(ligado: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        val escala = if (ligado) 0f else 1f
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, escala)
    }

    private fun larguraDoBotaoPressionado(): Dp {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoButton(texto = "Adicionar", onClick = {}, modifier = Modifier.testTag("botao"))
            }
        }
        compose.mainClock.advanceTimeBy(TEMPO_DE_ASSENTAR_MS)
        // O texto é filho do botão: os limites dele já levam a escala do layer do botão.
        val normal = compose.onNodeWithText("Adicionar", useUnmergedTree = true).getBoundsInRoot().width
        compose.onNodeWithTag("botao").performTouchInput { down(center) }
        compose.mainClock.advanceTimeBy(TEMPO_DE_ASSENTAR_MS)
        val pressionado = compose.onNodeWithText("Adicionar", useUnmergedTree = true).getBoundsInRoot().width
        return pressionado - normal
    }

    @Test
    fun botao_pressionado_encolhe_para_098_com_animacoes() {
        removerAnimacoes(false)
        val diferenca = larguraDoBotaoPressionado()
        assertTrue("o botão pressionado fica menor (escala 0,98): $diferenca", diferenca.value < -1f)
    }

    @Test
    fun botao_pressionado_nao_escala_com_remover_animacoes() {
        removerAnimacoes(true)
        assertEquals(0f, larguraDoBotaoPressionado().value, 0.01f)
    }

    private fun larguraDoTituloNaEntrada(): Dp {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                CorpoDoDialogo(
                    titulo = "Apagar o grupo Família 2026?",
                    corpo = "Os nomes somem deste aparelho.",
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
        compose.mainClock.advanceTimeBy(ENTRADA_A_MEIO_MS)
        val naEntrada = compose.onNodeWithText("Apagar o grupo Família 2026?").getBoundsInRoot().width
        compose.mainClock.advanceTimeBy(TEMPO_DE_ASSENTAR_MS)
        val depois = compose.onNodeWithText("Apagar o grupo Família 2026?").getBoundsInRoot().width
        return naEntrada - depois
    }

    @Test
    fun dialogo_entra_com_escala_com_animacoes() {
        removerAnimacoes(false)
        val diferenca = larguraDoTituloNaEntrada()
        assertTrue(
            "na entrada o diálogo ainda está menor que o final (escala 0,92 → 1): $diferenca",
            diferenca.value < -1f,
        )
    }

    @Test
    fun dialogo_entra_so_com_fade_com_remover_animacoes() {
        removerAnimacoes(true)
        assertEquals(0f, larguraDoTituloNaEntrada().value, 0.01f)
    }

    private companion object {
        const val ENTRADA_A_MEIO_MS = 40L
        const val TEMPO_DE_ASSENTAR_MS = 1_000L
    }
}
