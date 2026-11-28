package com.cdi.amigooculto.core.designsystem.componentes

import android.graphics.Bitmap
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertHeightIsAtLeast
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.time.LocalDate
import kotlin.math.abs

/**
 * TASK-017: as três peças novas do design system, [TrocaResumo], [OverflowMenu] e [AmigoDatePicker]: o desenho, o
 * que é tocável, as cores do tema (claro e escuro), os alvos de 48 dp e o texto inteiro a 200 % em 320 dp.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TrocaMenuEDataTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    private val sabado = LocalDate.of(2025, 12, 20)

    private fun noTema(escuro: Boolean = false, conteudo: @Composable () -> Unit) {
        compose.setContent { AmigoOcultoTheme(escuro = escuro) { conteudo() } }
        compose.waitForIdle()
    }

    // --- TrocaResumo ---

    @Test
    fun so_o_resumo_que_recebe_aoClicar_e_tocavel() {
        noTema { GaleriaDeTroca() }

        val tocaveis = compose.onAllNodes(hasContentDescription("Toque para editar.", substring = true))
        tocaveis.assertCountEquals(2)
        tocaveis[0].assertHasClickAction()
        tocaveis[1].assertHasClickAction()
        val leitura = compose.onNode(
            hasContentDescription("Troca: sábado, 20 de dezembro, Casa da vó, valor sugerido R$ 1.200."),
        )
        leitura.assertHasNoClickAction()
    }

    @Test
    fun o_resumo_desenha_so_as_linhas_que_tem_e_nenhuma_sem_dados() {
        noTema {
            TrocaResumo(data = null, local = "Casa da vó", valor = null, descricao = "uma linha")
            TrocaResumo(data = null, local = null, valor = null, descricao = "nada")
        }

        compose.onNodeWithContentDescription("uma linha").assertIsDisplayed()
        compose.onAllNodesWithContentDescription("nada").assertCountEquals(0)
        compose.onAllNodesWithText("Casa da vó", useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun clicar_no_resumo_chama_aoClicar_uma_vez() {
        var cliques = 0
        noTema {
            TrocaResumo(
                data = "Sáb., 20 de dez.",
                local = null,
                valor = null,
                descricao = "troca",
                aoClicar = { cliques++ },
            )
        }

        compose.onNodeWithContentDescription("troca").performClick()

        assertEquals(1, cliques)
    }

    @Test
    fun a_frase_do_leitor_de_tela_junta_o_que_existe_e_so_convida_a_editar_quando_da() {
        var completa: String? = null
        var soLocal: String? = null
        var semEdicao: String? = null
        noTema {
            completa = descricaoDaTroca("sábado, 20 de dezembro", "Casa da vó", "R$ 50", editavel = true)
            soLocal = descricaoDaTroca(null, "Casa da vó", null, editavel = true)
            semEdicao = descricaoDaTroca("sábado, 20 de dezembro", null, "R$ 49,90", editavel = false)
        }

        assertEquals(
            "Troca: sábado, 20 de dezembro, Casa da vó, valor sugerido R$ 50. Toque para editar.",
            completa,
        )
        assertEquals("Troca: Casa da vó. Toque para editar.", soLocal)
        assertEquals("Troca: sábado, 20 de dezembro, valor sugerido R$ 49,90.", semEdicao)
    }

    private fun containerDoResumo(escuro: Boolean, esperado: Int) {
        compose.setContent {
            AmigoOcultoTheme(escuro = escuro) {
                TrocaResumo(
                    data = "Sáb., 20 de dez.",
                    local = null,
                    valor = null,
                    descricao = "troca",
                    modifier = Modifier.testTag("resumo"),
                )
            }
        }
        compose.waitForIdle()
        val imagem = compose.onNodeWithTag("resumo").paraBitmap(temporarios.novaCaptura())
        // Perto da borda esquerda, no meio da altura e longe de ícone e texto: só há o container.
        val pixel = imagem.getPixel(BORDA, imagem.height / 2)
        assertTrue("escuro=$escuro: ${pixel.toString(16)}", perto(pixel, esperado))
    }

    @Test
    fun o_container_do_resumo_e_surface_container_low_no_claro() {
        containerDoResumo(escuro = false, esperado = AmigoLightColors.surfaceContainerLow.toArgb())
    }

    @Test
    fun o_container_do_resumo_e_surface_container_low_no_escuro() {
        containerDoResumo(escuro = true, esperado = AmigoDarkColors.surfaceContainerLow.toArgb())
    }

    private fun galeriaDaTroca(configs: List<ConfigDeCaptura>) {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeTroca() }
        bancada.percorrer("troca-resumo", configs) {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
            compose.onAllNodes(hasContentDescription("Toque para editar.", substring = true))[0].assertIsDisplayed()
        }
    }

    @Test
    fun galeria_da_troca_tem_alvos_de_48dp_e_textos_inteiros_no_claro_e_no_escuro() {
        galeriaDaTroca(CAPTURAS_NORMAIS)
    }

    @Test
    @Config(qualifiers = TELA_320_DP, fontScale = 2f)
    fun troca_com_fonte_a_200_por_cento_em_320dp_nao_corta_texto() {
        galeriaDaTroca(CAPTURAS_FONTE_GRANDE)
    }

    // --- OverflowMenu ---

    private fun menu(acoes: MutableList<String> = mutableListOf()) {
        noTema {
            OverflowMenu(
                itens = listOf(
                    ItemDoMenu("Editar grupo", AmigoIcons.Edit, aoClicar = { acoes += "editar" }),
                    ItemDoMenu("Apagar grupo", AmigoIcons.Delete, aoClicar = { acoes += "apagar" }, destrutivo = true),
                ),
            )
        }
    }

    @Test
    fun o_botao_do_menu_tem_48dp_e_descricao_e_os_itens_so_aparecem_depois_de_tocar() {
        menu()

        compose.onNodeWithContentDescription("Mais opções").assertHeightIsAtLeast(48.dp).assertIsDisplayed()
        compose.onAllNodesWithText("Editar grupo").assertCountEquals(0)

        compose.onNodeWithContentDescription("Mais opções").performClick()

        compose.onNodeWithText("Editar grupo").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        compose.onNodeWithText("Apagar grupo").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
    }

    @Test
    fun escolher_um_item_fecha_o_menu_e_chama_so_a_acao_dele() {
        val acoes = mutableListOf<String>()
        menu(acoes)
        compose.onNodeWithContentDescription("Mais opções").performClick()

        compose.onNodeWithText("Editar grupo").performClick()
        compose.waitForIdle()

        assertEquals(listOf("editar"), acoes)
        compose.onAllNodesWithText("Editar grupo").assertCountEquals(0)
        compose.onAllNodesWithText("Apagar grupo").assertCountEquals(0)
    }

    @Test
    fun a_ordem_dos_itens_e_a_da_lista() {
        menu()
        compose.onNodeWithContentDescription("Mais opções").performClick()

        val editar = compose.onNodeWithText("Editar grupo").getBoundsInRoot()
        val apagar = compose.onNodeWithText("Apagar grupo").getBoundsInRoot()

        assertTrue("Editar grupo vem antes de Apagar grupo", editar.top < apagar.top)
    }

    private fun menuComUmItem(destrutivo: Boolean) {
        noTema {
            val apagar = ItemDoMenu("Apagar grupo", AmigoIcons.Delete, aoClicar = {}, destrutivo = destrutivo)
            OverflowMenu(itens = listOf(apagar))
        }
        compose.onNodeWithContentDescription("Mais opções").performClick()
        compose.onNodeWithText("Apagar grupo").assertIsDisplayed()
    }

    @Test
    fun o_item_destrutivo_usa_error_no_icone_e_no_texto() {
        menuComUmItem(destrutivo = true)

        // O menu é outra janela: só a captura da tela inteira o enxerga.
        val captura = telaParaBitmap(temporarios.novaCaptura())
        assertTrue("texto e ícone em error", contem(captura, AmigoLightColors.error.toArgb()))
    }

    @Test
    fun o_item_comum_nao_usa_error() {
        menuComUmItem(destrutivo = false)

        assertTrue("nada em error", !contem(telaParaBitmap(temporarios.novaCaptura()), AmigoLightColors.error.toArgb()))
    }

    @Test
    fun menu_sem_itens_nao_desenha_nada() {
        noTema { OverflowMenu(itens = emptyList()) }

        compose.onAllNodesWithContentDescription("Mais opções").assertCountEquals(0)
    }

    private fun galeriaDoMenu(configs: List<ConfigDeCaptura>) {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDoMenuDeOpcoes() }
        compose.onNodeWithContentDescription("Mais opções").performClick()
        bancada.percorrer("menu-de-opcoes", configs, alvo = { compose.onNodeWithText("Editar grupo") }) {
            compose.onNodeWithText("Editar grupo").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            compose.onNodeWithText("Refazer sorteio").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            compose.onNodeWithText("Apagar grupo").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun galeria_do_menu_mostra_os_tres_itens_e_gera_capturas() {
        galeriaDoMenu(CAPTURAS_NORMAIS)
    }

    @Test
    @Config(qualifiers = TELA_320_DP, fontScale = 2f)
    fun menu_com_fonte_a_200_por_cento_em_320dp_mostra_os_itens() {
        galeriaDoMenu(CAPTURAS_FONTE_GRANDE)
    }

    // --- AmigoDatePicker ---

    private fun seletor(
        dataInicial: LocalDate? = sabado,
        aoConfirmar: (LocalDate) -> Unit = {},
        aoCancelar: () -> Unit = {},
    ) {
        noTema { AmigoDatePicker(dataInicial = dataInicial, aoConfirmar = aoConfirmar, aoCancelar = aoCancelar) }
    }

    @Test
    fun o_seletor_fala_portugues_e_a_semana_comeca_no_domingo() {
        seletor()

        compose.onNode(isDialog()).assertIsDisplayed()
        compose.onNodeWithText("Selecionar data").assertIsDisplayed()
        compose.onNodeWithText("Cancelar").assertIsDisplayed()
        compose.onNodeWithText("Ok").assertIsDisplayed()
        compose.onNodeWithText("dezembro de 2025").assertIsDisplayed()
        val dias = listOf(
            "domingo",
            "segunda-feira",
            "terça-feira",
            "quarta-feira",
            "quinta-feira",
            "sexta-feira",
            "sábado",
        )
        val esquerda = dias.map { dia ->
            compose.onNode(hasContentDescription(dia), useUnmergedTree = true).getBoundsInRoot().left
        }
        assertEquals("a semana começa no domingo, da esquerda para a direita", esquerda.sorted(), esquerda)
    }

    @Test
    fun ok_entrega_a_data_marcada_e_cancelar_nao_muda_nada() {
        var confirmada: LocalDate? = null
        var cancelou = 0
        seletor(aoConfirmar = { confirmada = it }, aoCancelar = { cancelou++ })

        compose.onNodeWithText("Ok").performClick()
        assertEquals(sabado, confirmada)
        assertEquals(0, cancelou)

        compose.onNodeWithText("Cancelar").performClick()
        assertEquals(1, cancelou)
    }

    @Test
    fun marcar_outro_dia_e_confirmar_entrega_o_dia_marcado() {
        var confirmada: LocalDate? = null
        seletor(aoConfirmar = { confirmada = it })

        compose.onNodeWithText("Sábado, 27 de dezembro de 2025").performClick()
        compose.onNodeWithText("Ok").performClick()

        assertEquals(LocalDate.of(2025, 12, 27), confirmada)
    }

    @Test
    fun ok_sem_nenhuma_data_marcada_e_o_mesmo_que_cancelar() {
        var confirmada: LocalDate? = null
        var cancelou = 0
        seletor(dataInicial = null, aoConfirmar = { confirmada = it }, aoCancelar = { cancelou++ })

        compose.onNodeWithText("Ok").performClick()

        assertNull(confirmada)
        assertEquals(1, cancelou)
    }

    private fun galeriaDoSeletor(configs: List<ConfigDeCaptura>) {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDoSeletorDeData() }
        bancada.percorrer("seletor-de-data", configs, alvo = bancada::alvoDoDialogo) {
            compose.onNodeWithText("Selecionar data").assertIsDisplayed()
            compose.onNodeWithText("Ok").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
            compose.onNodeWithText("Cancelar").assertIsDisplayed().assertHeightIsAtLeast(48.dp)
        }
    }

    @Test
    fun galeria_do_seletor_gera_capturas_no_claro_e_no_escuro() {
        galeriaDoSeletor(CAPTURAS_NORMAIS)
    }

    @Test
    @Config(qualifiers = TELA_320_DP, fontScale = 2f)
    fun seletor_com_fonte_a_200_por_cento_em_320dp_mostra_os_botoes() {
        galeriaDoSeletor(CAPTURAS_FONTE_GRANDE)
    }

    /**
     * TASK-017 (rework do design-reviewer, BLOCKER 1): a 200 % em 320 dp a linha "dezembro de 2025 ▾" do Material
     * espremia o "mês seguinte" até sumir e o "mês anterior" até virar um glifo. O seletor encolhe inteiro para caber
     * em 320 dp, então o alvo mede 48 dp (e o desenho do botão do Material, 40 dp) vezes essa escala; abaixo disso, o
     * botão foi espremido.
     */
    @Test
    @Config(qualifiers = TELA_320_DP, fontScale = 2f)
    fun a_200_por_cento_em_320dp_os_dois_botoes_de_mes_ficam_inteiros_e_dentro_do_seletor() {
        botoesDeMesInteirosEm(sabado)
    }

    /** "fevereiro de 2025" é o rótulo mais comprido da linha de navegação. */
    @Test
    @Config(qualifiers = TELA_320_DP, fontScale = 2f)
    fun o_mes_de_nome_mais_comprido_tambem_deixa_os_dois_botoes_inteiros() {
        botoesDeMesInteirosEm(LocalDate.of(2025, 2, 20))
    }

    private fun botoesDeMesInteirosEm(dataInicial: LocalDate) {
        seletor(dataInicial)

        val disponivel = 320f - 2 * AmigoDatePickerDefaults.FOLGA_DA_TELA_DP
        val escala = disponivel / AmigoDatePickerDefaults.LARGURA_DO_SELETOR_DP
        val minimo = 48f * escala - 0.5f
        val minimoDoDesenho = 40f * escala - 0.5f
        val densidade = compose.density.density
        val seletor = compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot
        listOf("mês anterior", "próximo mês").forEach { sentido ->
            val botao = compose.onNode(hasContentDescription(sentido, substring = true) and hasClickAction())
            botao.assertIsDisplayed()
            val no = botao.fetchSemanticsNode()
            val alvo = no.touchBoundsInRoot
            val desenho = no.boundsInRoot
            val medida = "$sentido: alvo ${alvo.width / densidade} x ${alvo.height / densidade} dp (< $minimo), " +
                "desenho ${desenho.width / densidade} x ${desenho.height / densidade} dp (< $minimoDoDesenho)"
            assertTrue(medida, desenho.width / densidade >= minimoDoDesenho)
            assertTrue(medida, desenho.height / densidade >= minimoDoDesenho)
            assertTrue(medida, alvo.width / densidade >= minimo)
            assertTrue(medida, alvo.height / densidade >= minimo)
            assertTrue("$sentido sai do seletor: $alvo fora de $seletor", alvo.right <= seletor.right)
        }
    }

    // --- pixels ---

    private fun perto(pixel: Int, esperado: Int): Boolean = (0..2).all { canal ->
        val deslocamento = canal * BITS_POR_CANAL
        abs(((pixel shr deslocamento) and CANAL) - ((esperado shr deslocamento) and CANAL)) <= TOLERANCIA
    }

    private fun contem(imagem: Bitmap, esperado: Int): Boolean {
        for (y in 0 until imagem.height) {
            for (x in 0 until imagem.width) if (perto(imagem.getPixel(x, y), esperado)) return true
        }
        return false
    }

    private companion object {
        const val BORDA = 4
        const val BITS_POR_CANAL = 8
        const val CANAL = 0xFF
        const val TOLERANCIA = 6
    }
}
