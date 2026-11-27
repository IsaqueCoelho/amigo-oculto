package com.cdi.amigooculto.core.designsystem.componentes

import android.app.Application
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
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
 * `Modifier.animarPosicao` (DS §4.8, `base standard`): quando a ordem da coluna muda, cada item desliza do lugar
 * antigo para o novo; a primeira posição nunca anima; desabilitado ou com "Remover animações" a troca é direta.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class AnimarPosicaoTest {
    @get:Rule
    val compose = createComposeRule()

    private var ordem by mutableStateOf(listOf("a", "b"))
    private var habilitado by mutableStateOf(true)

    private fun removerAnimacoes(ligado: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        val escala = if (ligado) 0f else 1f
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, escala)
    }

    private fun montar() {
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Column {
                    ordem.forEach { id ->
                        key(id) {
                            Box(Modifier.animarPosicao(habilitado).size(100.dp, ALTURA).testTag(id))
                        }
                    }
                }
            }
        }
        compose.mainClock.advanceTimeBy(ASSENTAR_MS)
    }

    private fun topo(id: String): Dp = compose.onNodeWithTag(id).getUnclippedBoundsInRoot().top

    @Test
    fun a_primeira_posicao_nao_anima() {
        removerAnimacoes(false)
        montar()
        assertEquals(0.dp, topo("a"))
        assertEquals(ALTURA, topo("b"))
    }

    @Test
    fun ao_trocar_a_ordem_o_item_desliza_do_lugar_antigo_ate_o_novo() {
        removerAnimacoes(false)
        montar()
        compose.runOnUiThread { ordem = listOf("b", "a") }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(PASSO_MS)
        val meio = topo("b")
        assertTrue("b está a meio caminho de 40 dp até 0: $meio", meio > 0.dp && meio < ALTURA)
        val outro = topo("a")
        assertTrue("a está a meio caminho de 0 até 40 dp: $outro", outro > 0.dp && outro < ALTURA)

        compose.mainClock.advanceTimeBy(ASSENTAR_MS)
        assertEquals(0.dp, topo("b"))
        assertEquals(ALTURA, topo("a"))
    }

    @Test
    fun desabilitado_a_troca_e_direta() {
        removerAnimacoes(false)
        habilitado = false
        montar()
        compose.runOnUiThread { ordem = listOf("b", "a") }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(PASSO_MS)
        assertEquals(0.dp, topo("b"))
        assertEquals(ALTURA, topo("a"))
    }

    @Test
    fun com_remover_animacoes_a_troca_e_direta() {
        removerAnimacoes(true)
        montar()
        compose.runOnUiThread { ordem = listOf("b", "a") }
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(PASSO_MS)
        assertEquals(0.dp, topo("b"))
        assertEquals(ALTURA, topo("a"))
    }

    private companion object {
        val ALTURA = 40.dp
        const val PASSO_MS = 60L
        const val ASSENTAR_MS = 1_000L
    }
}
