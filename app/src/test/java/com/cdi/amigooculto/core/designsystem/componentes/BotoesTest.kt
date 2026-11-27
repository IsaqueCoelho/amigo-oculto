package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertTextEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Botão (DS §5.1): checks 5 e 6 na galeria, o motivo do desabilitado, o "carregando" e as cores do Perigo. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp-xhdpi")
class BotoesTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun galeria_tem_alvos_de_48dp_textos_inteiros_e_botao_que_cresce_com_a_fonte() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeBotoes() }
        val alturas = mutableMapOf<String, Float>()

        bancada.percorrer("botoes") { config ->
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
            alturas[config.nome] = compose.onAllNodesWithText("Cancelar")[0].getUnclippedBoundsInRoot().height.value
        }

        assertTrue("botão M mede ao menos 48 dp", alturas.getValue("claro") >= 48f)
        assertTrue(
            "o botão cresce em altura com fonte 200 %: ${alturas.getValue("claro-fonte2x-320dp")}",
            alturas.getValue("claro-fonte2x-320dp") > alturas.getValue("claro"),
        )
    }

    @Test
    fun desabilitado_sem_motivo_nao_compoe() {
        assertThrows(IllegalArgumentException::class.java) {
            compose.setContent {
                AmigoOcultoTheme(escuro = false) { AmigoButton(texto = "Sortear", onClick = {}, enabled = false) }
            }
        }
    }

    @Test
    fun desabilitado_mostra_o_motivo_em_texto_e_nao_clica() {
        var cliques = 0
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoButton(
                    texto = "Sortear",
                    onClick = { cliques++ },
                    enabled = false,
                    motivoDesabilitado = "Adicione ao menos 3 pessoas.",
                )
            }
        }
        compose.onNodeWithText("Adicione ao menos 3 pessoas.").assertIsDisplayed()
        compose.onNodeWithText("Sortear").assertIsNotEnabled().performClick()
        assertEquals(0, cliques)
    }

    @Test
    fun carregando_so_aparece_depois_de_150ms_e_nao_dispara_o_clique() {
        var cliques = 0
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoButton(
                    texto = "Sortear",
                    onClick = { cliques++ },
                    carregando = true,
                    rotuloCarregando = "Sorteando…",
                )
            }
        }
        compose.mainClock.advanceTimeBy(AmigoButtonDefaults.ATRASO_CARREGANDO_MS / 2)
        compose.onNodeWithText("Sortear").assertIsDisplayed()
        assertTrue(compose.onAllNodesWithText("Sorteando…").fetchSemanticsNodes().isEmpty())

        compose.mainClock.advanceTimeBy(AmigoButtonDefaults.ATRASO_CARREGANDO_MS)
        compose.onNodeWithText("Sorteando…").assertIsDisplayed().assertTextEquals("Sorteando…")
        compose.onNodeWithText("Sorteando…").performClick()
        assertEquals(0, cliques)
    }

    @Test
    fun clicar_chama_a_acao_quando_habilitado() {
        var cliques = 0
        compose.setContent {
            AmigoOcultoTheme(escuro = false) { AmigoButton(texto = "Adicionar", onClick = { cliques++ }) }
        }
        compose.onNodeWithText("Adicionar").assertIsEnabled().performClick()
        assertEquals(1, cliques)
    }

    @Composable
    private fun SondaDoPerigo(lido: MutableMap<String, Color>) {
        val cores = AmigoButtonDefaults.cores(AmigoButtonVariant.Perigo)
        val esquema = MaterialTheme.colorScheme
        SideEffect {
            lido["container"] = cores.containerColor
            lido["rotulo"] = cores.contentColor
            lido["error"] = esquema.error
            lido["onError"] = esquema.onError
        }
    }

    @Test
    fun perigo_usa_error_e_on_error_no_claro() = confereOPerigo(escuro = false)

    @Test
    fun perigo_usa_error_e_on_error_no_escuro() = confereOPerigo(escuro = true)

    private fun confereOPerigo(escuro: Boolean) {
        val lido = mutableMapOf<String, Color>()
        compose.setContent { AmigoOcultoTheme(escuro = escuro) { SondaDoPerigo(lido) } }
        compose.waitForIdle()
        assertEquals(lido.getValue("error"), lido.getValue("container"))
        assertEquals(lido.getValue("onError"), lido.getValue("rotulo"))
        assertTrue(lido.getValue("container") != Color.Unspecified)
    }

    @Test
    fun alvo_do_botao_de_icone_e_de_48dp() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoIconButton(icone = AmigoIcons.Close, contentDescription = "Limpar", onClick = {})
            }
        }
        val caixa = compose.onNodeWithContentDescription("Limpar").getUnclippedBoundsInRoot()
        assertTrue(caixa.width >= 48.dp && caixa.height >= 48.dp)
    }
}
