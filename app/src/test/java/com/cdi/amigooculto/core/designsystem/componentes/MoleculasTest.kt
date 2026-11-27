package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Moléculas (DS §5.2): app bar, item de lista, snackbar, nota de privacidade, estado vazio e banner. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp-xhdpi")
class MoleculasTest {
    @get:Rule
    val compose = createComposeRule()

    @Test
    fun app_bar_tem_64dp_icone_de_48dp_e_titulo_inteiro_com_fonte_grande() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeBarras() }
        bancada.percorrer("app-bar") { config ->
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
            val altura = compose.onNodeWithText("Novo grupo").getUnclippedBoundsInRoot().height
            assertTrue("o título cabe na barra: $altura", altura <= 64.dp * config.fonte)
        }
        compose.onAllNodesWithContentDescription("Voltar")[0].assertIsDisplayed()
    }

    @Test
    fun app_bar_isolada_mede_64dp_com_fonte_normal() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoTopBar(titulo = "Novo grupo", modifier = Modifier.testTag("barra"), aoNavegar = {})
            }
        }
        assertEquals(64.dp, compose.onNodeWithTag("barra").getUnclippedBoundsInRoot().height)
    }

    @Test
    fun itens_de_lista_medem_ao_menos_64dp_e_cabem_com_fonte_grande() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeItens() }
        bancada.percorrer("item-de-lista") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
            val clicaveis = compose.onAllNodes(hasClickAction()).fetchSemanticsNodes()
            val densidade = compose.density.density
            clicaveis.forEach { assertTrue(it.boundsInRoot.height / densidade >= 64f - 0.5f) }
        }
    }

    @Test
    fun item_de_lista_desabilitado_nao_clica_e_mantem_o_titulo_legivel() {
        var cliques = 0
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                AmigoListItem(titulo = "Carla Souza", aoClicar = { cliques++ }, habilitado = false)
            }
        }
        compose.onNodeWithText("Carla Souza").assertIsDisplayed().performClick()
        assertEquals(0, cliques)
    }

    @Test
    fun duracao_do_snackbar_segue_o_design_system() {
        assertEquals(androidx.compose.material3.SnackbarDuration.Short, duracaoDoSnackbar(false, false))
        assertEquals(androidx.compose.material3.SnackbarDuration.Short, duracaoDoSnackbar(false, true))
        assertEquals(androidx.compose.material3.SnackbarDuration.Long, duracaoDoSnackbar(true, false))
        assertEquals(androidx.compose.material3.SnackbarDuration.Indefinite, duracaoDoSnackbar(true, true))
    }

    private class Palco(val estado: AmigoSnackbarState, var escopo: CoroutineScope? = null)

    @Composable
    private fun AnfitriaoDeSnackbar(palco: Palco) {
        palco.escopo = rememberCoroutineScope()
        AmigoSnackbarHost(estado = palco.estado)
    }

    private fun mostrar(palco: Palco, acao: String?, resultado: (SnackbarResult) -> Unit = {}) {
        compose.runOnIdle {
            palco.escopo!!.launch { resultado(palco.estado.mostrar("Beto removido", acao)) }
        }
        compose.waitForIdle()
    }

    @Test
    fun snackbar_com_acao_desfazer_devolve_o_clique() {
        val palco = Palco(AmigoSnackbarState())
        var resultado: SnackbarResult? = null
        compose.setContent { AmigoOcultoTheme(escuro = false) { AnfitriaoDeSnackbar(palco) } }
        mostrar(palco, "Desfazer") { resultado = it }

        compose.onNodeWithText("Beto removido").assertIsDisplayed()
        compose.onNodeWithText("Desfazer").assertIsDisplayed().performClick()
        compose.waitForIdle()
        assertEquals(SnackbarResult.ActionPerformed, resultado)
    }

    @Test
    fun snackbar_some_em_4s_sem_acao_e_em_10s_com_acao() {
        val palco = Palco(AmigoSnackbarState())
        compose.mainClock.autoAdvance = false
        compose.setContent { AmigoOcultoTheme(escuro = false) { AnfitriaoDeSnackbar(palco) } }
        compose.mainClock.advanceTimeByFrame()

        compose.runOnIdle { palco.escopo!!.launch { palco.estado.mostrar("Sem ação") } }
        compose.mainClock.advanceTimeBy(500)
        compose.onNodeWithText("Sem ação").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(4_000)
        assertTrue(compose.onAllNodesWithText("Sem ação").fetchSemanticsNodes().isEmpty())

        compose.runOnIdle { palco.escopo!!.launch { palco.estado.mostrar("Com ação", "Desfazer") } }
        compose.mainClock.advanceTimeBy(5_000)
        compose.onNodeWithText("Com ação").assertIsDisplayed()
        compose.mainClock.advanceTimeBy(6_000)
        assertTrue(compose.onAllNodesWithText("Com ação").fetchSemanticsNodes().isEmpty())
    }

    @Test
    fun snackbar_com_leitor_de_tela_e_acao_nao_some_sozinho() {
        val palco = Palco(AmigoSnackbarState(leitorDeTelaLigado = { true }))
        compose.mainClock.autoAdvance = false
        compose.setContent { AmigoOcultoTheme(escuro = false) { AnfitriaoDeSnackbar(palco) } }
        compose.mainClock.advanceTimeByFrame()

        compose.runOnIdle { palco.escopo!!.launch { palco.estado.mostrar("Com leitor", "Desfazer") } }
        compose.mainClock.advanceTimeBy(60_000)
        compose.onNodeWithText("Com leitor").assertIsDisplayed()
        compose.onNodeWithContentDescription("Fechar").assertIsDisplayed()
    }

    @Test
    fun galeria_do_snackbar_tem_alvos_de_48dp_e_capturas() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeSnackbar() }
        bancada.percorrer("snackbar") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
        }
    }

    @Test
    fun nota_de_privacidade_mostra_o_texto_do_chamador_inteiro() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDePrivacidade() }
        bancada.percorrer("nota-de-privacidade") {
            compose.onNodeWithText("Os nomes ficam só neste aparelho.").assertIsDisplayed()
            compose.assertTextosInteiros()
        }
    }

    @Test
    fun estado_vazio_tem_arte_de_120dp_e_a_variante_compacta_72dp() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                androidx.compose.foundation.layout.Column {
                    EmptyState(
                        arte = { Box(Modifier.size(it).testTag("arte-cheia")) },
                        titulo = "Nenhum grupo ainda",
                        corpo = "Crie um grupo.",
                    )
                    EmptyState(
                        arte = { Box(Modifier.size(it).testTag("arte-compacta")) },
                        titulo = "Ninguém por aqui",
                        corpo = "Adicione pessoas.",
                        compacto = true,
                    )
                }
            }
        }
        assertEquals(120.dp, compose.onNodeWithTag("arte-cheia").getUnclippedBoundsInRoot().width)
        assertEquals(72.dp, compose.onNodeWithTag("arte-compacta").getUnclippedBoundsInRoot().width)
        compose.onNodeWithText("Nenhum grupo ainda").assertIsDisplayed()
    }

    @Test
    fun galeria_de_estados_vazios_tem_alvos_de_48dp_e_textos_inteiros() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeEstadosVazios() }
        bancada.percorrer("estado-vazio") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
        }
    }

    @Test
    fun galeria_de_banners_tem_alvos_de_48dp_e_textos_inteiros() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeBanners() }
        bancada.percorrer("banner") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
        }
    }

    @Test
    fun banner_anuncia_por_evento_e_a_acao_dispara() {
        var cliques = 0
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                InlineBanner(
                    tom = AmigoBannerTom.Erro,
                    texto = "Não deu para sortear.",
                    acao = AmigoBannerAcao("Tentar de novo") { cliques++ },
                    anunciar = true,
                    modifier = Modifier.testTag("banner"),
                )
            }
        }
        val config = compose.onNodeWithTag("banner").fetchSemanticsNode().config
        assertEquals(LiveRegionMode.Polite, config[SemanticsProperties.LiveRegion])
        compose.onNodeWithText("Tentar de novo").performClick()
        assertEquals(1, cliques)
        assertTrue(compose.onAllNodes(hasText("Não deu para sortear.")).fetchSemanticsNodes().isNotEmpty())
    }

    @Test
    fun banner_com_acao_poe_a_acao_embaixo_do_texto_e_o_texto_na_largura_toda() {
        val frase = "Não deu para guardar a última mudança. Confira se o aparelho tem espaço."
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                InlineBanner(
                    tom = AmigoBannerTom.Erro,
                    texto = frase,
                    acao = AmigoBannerAcao("Tentar de novo") {},
                    modifier = Modifier.testTag("banner"),
                )
            }
        }
        val banner = compose.onNodeWithTag("banner").getUnclippedBoundsInRoot()
        val texto = compose.onNodeWithText(frase).getUnclippedBoundsInRoot()
        val acao = compose.onNodeWithText("Tentar de novo").getUnclippedBoundsInRoot()
        // Protótipo (`banner__act`): a ação vai embaixo do texto, à direita; o texto usa a largura toda do banner.
        assertTrue("a ação fica embaixo do texto: ${acao.top} contra ${texto.bottom}", acao.top >= texto.bottom)
        assertTrue("a ação fica à direita do banner", acao.right > banner.right - 32.dp)
        assertTrue("o texto não é espremido ao lado do botão: ${texto.width}", texto.width > banner.width * 0.75f)
    }
}
