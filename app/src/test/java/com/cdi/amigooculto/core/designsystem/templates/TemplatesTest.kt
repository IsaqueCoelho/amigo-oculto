package com.cdi.amigooculto.core.designsystem.templates

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToIndex
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpRect
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.ConfigDeCaptura
import com.cdi.amigooculto.core.designsystem.componentes.PASTA_DAS_CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.SkyBackdropDefaults
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.core.designsystem.componentes.distanciaDeCor
import com.cdi.amigooculto.core.designsystem.componentes.misturar
import com.cdi.amigooculto.core.designsystem.componentes.novaCaptura
import com.cdi.amigooculto.core.designsystem.componentes.paraBitmap
import com.cdi.amigooculto.core.designsystem.componentes.pixelEm
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Uma tela inteira nos tamanhos da galeria: 360 x 740 dp, ou 320 x 640 dp com a fonte a 200 %. */
private fun ConfigDeCaptura.alturaDaTela(): Dp = if (fonteGrande) 640.dp else 740.dp

private const val TELA = "tela"
private const val ESPERA_DA_TELA_MS = 1_200L
private const val TOLERANCIA_DE_COR = 6

/**
 * Monta uma tela inteira uma vez e a percorre pelas quatro configurações da galeria (claro, escuro, e os dois com a
 * fonte a 200 % em 320 dp): a captura Roborazzi de cada passo vem antes das verificações.
 */
private class BancadaDeTela(private val compose: ComposeContentTestRule) {
    private var atual by mutableStateOf(CAPTURAS.first())

    fun montar(conteudo: @Composable () -> Unit) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, atual.fonte)) {
                AmigoOcultoTheme(escuro = atual.escuro) {
                    Box(modifier = Modifier.width(atual.larguraDp.dp).height(atual.alturaDaTela()).testTag(TELA)) {
                        conteudo()
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    fun percorrer(nome: String, verificar: (ConfigDeCaptura) -> Unit) {
        CAPTURAS.forEach { config ->
            atual = config
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(ESPERA_DA_TELA_MS)
            compose.onNodeWithTag(TELA).captureRoboImage("$PASTA_DAS_CAPTURAS/$nome-${config.nome}.png")
            verificar(config)
        }
    }
}

/**
 * Os templates do design system (DS §5.4, check 13 e checks 5 e 6): Orla, Palco, Palco compacto e Palco + lista.
 * Cada um é conferido em claro e escuro, em 360 dp e em 320 dp com a fonte a 200 %: o texto só na zona de texto do
 * céu, as ações só no calçadão ou no rodapé, nenhum alvo menor que 48 dp, nenhum texto cortado.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TemplatesTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    private fun limites(marca: String): DpRect = compose.onNodeWithTag(marca).getUnclippedBoundsInRoot()

    /** O topo do calçadão: é o que sobra do céu, a 24 dp acima do botão principal. */
    private fun alturaDoCeu(): Float =
        limites(MARCA_DA_ACAO_DO_PALCO).top.value - limites(TELA).top.value - ESPACO_DO_CALCADAO_DP

    private fun tela(): DpRect = limites(TELA)

    @Test
    fun palco_texto_so_na_zona_de_texto_e_acoes_so_no_calcadao() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDePalcoDeExemplo(aoFechar = {}) }
        bancada.percorrer("template-palco") { config ->
            val ceu = alturaDoCeu()
            val titulo = limites(MARCA_DO_TITULO_DO_PALCO)
            val instrucao = limites(MARCA_DA_INSTRUCAO_DO_PALCO)
            listOf(titulo, instrucao).forEach { texto ->
                val ate = texto.bottom.value - tela().top.value
                if (config.fonteGrande) {
                    assertTrue(
                        "${config.nome}: o piso decorativo mantém 48 dp (texto até $ate de $ceu)",
                        ate <= ceu - SkyBackdropDefaults.MinFloor.value + 0.6f,
                    )
                } else {
                    assertTrue(
                        "${config.nome}: o texto termina nos 58 % de cima do céu ($ate de $ceu)",
                        ate <= ceu * 0.58f + 0.6f,
                    )
                }
            }
            // Os botões do calçadão ficam abaixo do céu; o único alvo dentro do céu é o `close`.
            val alvos = compose.alvosDeToque()
            alvos.forEach { alvo ->
                val no = alvo.touchBoundsInRoot
                val topo = no.top / compose.density.density
                val naZonaDoCeu = topo < ceu
                val ehOFechar = no.width / compose.density.density <= FECHAR_MAX_DP
                val motivo = "${config.nome}: um botão (${alvo.config}) no céu que não é o fechar"
                assertTrue(motivo, ehOFechar || !naZonaDoCeu)
            }
            assertAlvosDaTela()
            compose.assertTextosInteiros(raiz = { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot })
        }
    }

    @Test
    fun palco_no_claro_e_no_escuro_tem_ceu_em_cima_e_calcadao_embaixo() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDePalcoDeExemplo(aoFechar = {}) }
        bancada.percorrer("template-palco-pixels") { config ->
            if (config.fonteGrande) return@percorrer
            val bm = compose.onNodeWithTag(TELA).paraBitmap(temporarios.novaCaptura())
            val d = compose.density.density
            val extras = if (config.escuro) AmigoDarkExtras else AmigoLightExtras
            val superficie = if (config.escuro) AmigoDarkColors.surface else AmigoLightColors.surface
            val ceu = alturaDoCeu()
            assertTrue(
                "${config.nome}: topo é o zênite",
                distanciaDeCor(bm.pixelEm(300f, 0.25f, d), extras.skyZenith) <= TOLERANCIA_DE_COR,
            )
            assertTrue(
                "${config.nome}: o calçadão é superfície",
                distanciaDeCor(bm.pixelEm(2f, ceu + 6f, d), superficie) <= TOLERANCIA_DE_COR,
            )
            assertTrue(
                "${config.nome}: o rodapé da tela é superfície",
                distanciaDeCor(bm.pixelEm(2f, tela().height.value - 2f, d), superficie) <= TOLERANCIA_DE_COR,
            )
            // A borda de ondas: o semicírculo de x = 10 dp sobe sobre o mar; o vale de x = 1 dp deixa o mar aparecer.
            assertTrue(
                "${config.nome}: a onda sobe 5 dp acima do calçadão",
                distanciaDeCor(bm.pixelEm(10f, ceu - 5f, d), superficie) <= TOLERANCIA_DE_COR,
            )
            assertTrue(
                "${config.nome}: o vale entre ondas mostra o mar",
                distanciaDeCor(bm.pixelEm(0.5f, ceu - 5f, d), superficie) > TOLERANCIA_DE_COR,
            )
        }
    }

    @Test
    fun palco_com_fonte_grande_rola_inteiro_e_a_acao_principal_continua_ao_alcance() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDePalcoDeExemplo(aoFechar = {}) }
        bancada.percorrer("template-palco-rolagem") { config ->
            compose.onNodeWithTag(MARCA_DA_ACAO_DO_PALCO).performScrollTo().assertIsDisplayed()
            val acao = limites(MARCA_DA_ACAO_DO_PALCO)
            assertTrue(
                "${config.nome}: a ação principal cabe na tela depois de rolar",
                acao.bottom.value <= tela().bottom.value + 0.6f,
            )
        }
    }

    @Test
    fun palco_compacto_tem_texto_e_raspadinha_nos_80_por_cento_e_o_botao_no_calcadao() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDePalcoCompactoDeExemplo() }
        bancada.percorrer("template-palco-compacto") { config ->
            val botao = compose.onNodeWithText("Revelar sem raspar").getUnclippedBoundsInRoot()
            val letreiro = limites(MARCA_DO_LETREIRO_DO_PALCO)
            val raspadinha = limites(MARCA_DA_RASPADINHA_DO_PALCO)
            // O céu termina onde o calçadão começa: 24 dp (o padding do calçadão) acima do botão.
            val ceu = botao.top.value - tela().top.value - ESPACO_DO_CALCADAO_DP
            val ate = raspadinha.bottom.value - tela().top.value
            val letreiroAntes = letreiro.bottom.value <= raspadinha.top.value + 0.6f
            val botaoDepois = botao.top.value >= raspadinha.bottom.value - 0.6f
            assertTrue("${config.nome}: o letreiro vem antes da raspadinha", letreiroAntes)
            assertTrue("${config.nome}: o botão está abaixo da raspadinha", botaoDepois)
            if (config.fonteGrande) {
                assertTrue(
                    "${config.nome}: o piso decorativo mantém 48 dp (raspadinha até $ate de $ceu)",
                    ate <= ceu - SkyBackdropDefaults.MinFloor.value + 0.6f,
                )
            } else {
                assertTrue(
                    "${config.nome}: a raspadinha termina nos 80 % de cima do céu ($ate de $ceu)",
                    ate <= ceu * 0.80f + 0.6f,
                )
            }
            assertAlvosDaTela()
        }
    }

    @Test
    fun palco_compacto_depois_de_revelar_o_botao_some_e_o_letreiro_apaga_o_brilho() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDePalcoCompactoDeExemplo(revelada = true) }
        bancada.percorrer("template-palco-compacto-revelado") { config ->
            compose.onNodeWithText("Revelar sem raspar").assertDoesNotExist()
            compose.onNodeWithText("Beto Souza").assertIsDisplayed()
            compose.assertTextosInteiros(raiz = { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot })
            assertTrue("${config.nome}: nenhum alvo de toque além da raspadinha", compose.alvosDeToque().size <= 2)
        }
    }

    @Test
    fun orla_tem_barra_coluna_com_gutter_e_rodape_fixo() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDeOrlaDeExemplo() }
        bancada.percorrer("template-orla") { config ->
            val gutter = if (config.larguraDp < 360) 16f else 20f
            val item = limites(MARCA_DO_ITEM_DA_ORLA)
            assertEquals("${config.nome}: o item começa no gutter", gutter, item.left.value, 0.6f)
            assertEquals("${config.nome}: e termina no gutter", config.larguraDp - gutter, item.right.value, 0.6f)
            val rodape = limites(MARCA_DO_RODAPE_DA_ORLA)
            assertEquals(
                "${config.nome}: o rodapé de ação fica a 16 dp do pé da tela",
                tela().bottom.value - 16f,
                rodape.bottom.value,
                0.6f,
            )
            val larguraDaColuna = config.larguraDp - 2 * gutter
            val larguraDoBotao = rodape.width.value
            val cabeNaColuna = larguraDoBotao >= larguraDaColuna - 0.6f
            assertTrue("${config.nome}: o botão do rodapé tem a largura da coluna", cabeNaColuna)
            assertAlvosDaTela()
            compose.assertTextosInteiros(raiz = { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot })
            compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertCountEquals(1)
        }
    }

    @Test
    fun orla_com_acao_desabilitada_poe_o_motivo_logo_acima_do_botao() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDeOrlaDeExemplo(desabilitado = true) }
        bancada.percorrer("template-orla-desabilitada") { config ->
            val motivo = compose.onNodeWithText("Adicione pelo menos 3 pessoas.").getUnclippedBoundsInRoot()
            val botao = compose.onNodeWithText("Sortear").getUnclippedBoundsInRoot()
            assertTrue("${config.nome}: o motivo fica acima do botão", motivo.bottom.value <= botao.top.value + 0.6f)
            assertTrue("${config.nome}: e colado nele (8 dp)", botao.top.value - motivo.bottom.value <= 12f)
        }
    }

    @Test
    @Config(qualifiers = "w800dp-h700dp-xhdpi")
    fun orla_em_tela_larga_limita_a_coluna_a_560_dp_centralizada() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Box(modifier = Modifier.width(800.dp).height(700.dp).testTag(TELA)) { TelaDeOrlaDeExemplo() }
            }
        }
        compose.waitForIdle()
        val item = limites(MARCA_DO_ITEM_DA_ORLA)
        assertEquals(560f, item.width.value, 0.6f)
        assertEquals("centralizada em 800 dp", 120f, item.left.value, 0.6f)
    }

    @Test
    fun orla_a_barra_vira_surface_container_quando_a_coluna_rola() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Box(modifier = Modifier.width(360.dp).height(400.dp).testTag(TELA)) { TelaDeOrlaDeExemplo() }
            }
        }
        compose.waitForIdle()
        val d = compose.density.density
        val antes = compose.onNodeWithTag(TELA).paraBitmap(temporarios.novaCaptura())
        val ceuNaBarra = misturar(AmigoLightExtras.skyZenith, AmigoLightColors.surface, 20f / 200f)
        assertTrue(
            "antes de rolar a barra é transparente sobre o céu",
            distanciaDeCor(antes.pixelEm(300f, 20f, d), ceuNaBarra) <= TOLERANCIA_DE_COR,
        )
        compose.onNode(hasScrollAction()).performTouchInput { swipeUp() }
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(400)
        val depois = compose.onNodeWithTag(TELA).paraBitmap(temporarios.novaCaptura())
        assertTrue(
            "depois de rolar a barra é surface-container",
            distanciaDeCor(depois.pixelEm(300f, 20f, d), AmigoLightColors.surfaceContainer) <= TOLERANCIA_DE_COR,
        )
        compose.onNodeWithTag(MARCA_DO_RODAPE_DA_ORLA).assertIsDisplayed()
    }

    @Test
    fun palco_lista_tem_cabecalho_de_ceu_compacto_e_a_lista_no_calcadao() {
        val bancada = BancadaDeTela(compose)
        bancada.montar { TelaDePalcoListaDeExemplo() }
        bancada.percorrer("template-palco-lista") { config ->
            val letreiro = limites(MARCA_DO_LETREIRO_DO_PALCO)
            val instrucao = limites(MARCA_DA_INSTRUCAO_DO_PALCO)
            val primeiro = compose.onNodeWithText("Ana").getUnclippedBoundsInRoot()
            // O cabeçalho termina 32 dp acima do item: 8 dp de gap, 16 dp da folga e mais 8 dp de gap.
            val cabecalho = primeiro.top.value - tela().top.value - ESPACO_ENTRE_CEU_E_LISTA_DP
            assertTrue("${config.nome}: o cabeçalho tem no mínimo 280 dp ($cabecalho)", cabecalho >= 280f)
            val textoAcimaDaLista = instrucao.bottom.value <= primeiro.top.value
            val letreiroAntes = letreiro.bottom.value <= instrucao.top.value + 0.6f
            assertTrue("${config.nome}: o texto do cabeçalho fica acima da lista", textoAcimaDaLista)
            assertTrue("${config.nome}: o letreiro vem antes da instrução", letreiroAntes)
            val ateOTexto = instrucao.bottom.value - tela().top.value
            val limite = if (config.fonteGrande) cabecalho - SkyBackdropDefaults.MinFloor.value else cabecalho * 0.80f
            assertTrue(
                "${config.nome}: o texto termina antes do piso decorativo do cabeçalho ($ateOTexto de $cabecalho)",
                ateOTexto <= limite + 0.6f,
            )
            assertAlvosDaTela()
            compose.assertTextosInteiros(raiz = { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot })
        }
    }

    @Test
    fun palco_lista_a_tela_inteira_rola_e_o_cabecalho_e_o_primeiro_item() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Box(modifier = Modifier.width(360.dp).height(740.dp).testTag(TELA)) { TelaDePalcoListaDeExemplo() }
            }
        }
        compose.waitForIdle()
        val antes = limites(MARCA_DO_LETREIRO_DO_PALCO).top.value
        assertTrue("o letreiro começa visível ($antes)", antes >= 0f)
        compose.onNode(hasScrollAction()).performScrollToIndex(LISTA_DE_EXEMPLO_ITENS)
        compose.waitForIdle()
        compose.onNodeWithText("Hugo").assertIsDisplayed()
        val depois = limites(MARCA_DO_LETREIRO_DO_PALCO).top.value
        assertTrue("o cabeçalho rolou junto com a lista ($antes -> $depois)", depois < antes - 100f)
    }

    private fun ComposeContentTestRule.alvosDeToque() = onAllNodes(hasClickAction()).fetchSemanticsNodes()

    /**
     * Check 5: todo alvo de toque mede ao menos 48 x 48 dp. Mede o tamanho do layout (`size`) e não os limites de
     * toque, que o pai recorta: numa tela que rola, o item que está fora da janela não perde o tamanho.
     */
    private fun assertAlvosDaTela() {
        val alvos = compose.alvosDeToque()
        assertTrue("a tela precisa ter alvos de toque", alvos.isNotEmpty())
        val d = compose.density.density
        alvos.forEach { no ->
            val largura = no.size.width / d
            val altura = no.size.height / d
            val cabe = largura >= ALVO_MINIMO_DP && altura >= ALVO_MINIMO_DP
            assertTrue("alvo de ${largura}x$altura dp (< 48): ${no.config}", cabe)
        }
    }

    private companion object {
        const val ESPACO_DO_CALCADAO_DP = 24f
        const val FECHAR_MAX_DP = 49f
        const val ALVO_MINIMO_DP = 47.5f
        const val LISTA_DE_EXEMPLO_ITENS = 10
        const val ESPACO_ENTRE_CEU_E_LISTA_DP = 32f
    }
}
