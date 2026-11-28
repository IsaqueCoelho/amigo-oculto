package com.cdi.amigooculto.feature.grupo.presentation

import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_FONTE_GRANDE
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_NORMAIS
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.feature.grupo.presentation.participantes.DialogoDeRefazer
import com.cdi.amigooculto.feature.grupo.presentation.participantes.EtapaDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesScreen
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

internal const val LISTA_TRAVADA = "A lista ficou travada com o sorteio. Para mudar alguém, refaça o sorteio."
private const val BANNER_DESFEITO = "Sorteio desfeito. Ajuste a lista se precisar e sorteie de novo."
private const val TITULO = "Refazer o sorteio de Família 2026?"
private const val CORPO_COM_REVELACOES = "Quem já revelou (3 de 7) perde o que viu: todo mundo volta para pendente e " +
    "quem tirou quem vai mudar. O grupo volta para a montagem e você sorteia de novo."
private const val CORPO_NINGUEM = "Ninguém revelou ainda. O grupo volta para a montagem e você sorteia de novo."
private const val CORPO_CONCLUIDO =
    "Todo mundo já revelou. Refazendo, cada um vai raspar de novo e quem tirou quem vai mudar."
private const val AVISO_DOS_PINS = "Os PINs criados deixam de valer."

private val SETE = listOf("Ana", "Beto", "Carla Souza", "Davi", "Elisa", "Fábio", "Gil")

/** Sorteado ou concluído, com [revelaram] já reveladas e [comPin] com PIN (só quem revelou pode ter PIN, RN12). */
private fun sorteado(
    etapa: EtapaDoGrupo = EtapaDoGrupo.Sorteado,
    revelaram: Set<String> = emptySet(),
    comPin: Set<String> = emptySet(),
    ordem: List<String> = SETE,
) = ParticipantesUiState(
    carregando = false,
    nomeDoGrupo = "Família 2026",
    etapa = etapa,
    participantes = pessoas(revelaram, ordem).map { it.copy(comPin = it.nome in comPin) },
    revelaram = revelaram.size,
)

private fun concluido(comPin: Set<String> = emptySet()) =
    sorteado(EtapaDoGrupo.Concluido, revelaram = SETE.toSet(), comPin = comPin)

/**
 * TASK-019 (tela 11, tela 3, F6, S16, S18, checks 5, 6 e 11): "Refazer sorteio" no ⋮ e no Texto do bloco de status, o
 * diálogo nas três variantes (com e sem PIN), o banner "Sorteio desfeito…" e o aviso de lista travada. A copy é a da
 * spec, caractere por caractere; nada aqui fala de par, seed ou nome sorteado.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp-xhdpi")
class TelasDoRefazerSorteioTest {
    @get:Rule
    val compose = createComposeRule()

    private val bancada = Bancada(compose)
    private val registro = Registro()

    private fun montarGrupo(estado: ParticipantesUiState) = bancada.montar {
        ParticipantesScreen(estado, AmigoSnackbarState(), registro.acoes())
    }

    private fun naTela(valor: String) = compose.onNodeWithText(valor)

    private fun noDialogo(valor: String) = compose.onNode(hasText(valor) and hasAnyAncestor(isDialog()))

    /** O Texto "Refazer sorteio" do bloco de status: o do menu e o botão do diálogo ficam em outras janelas. */
    private fun textoDoBloco() = compose.onNode(
        hasText("Refazer sorteio") and hasClickAction() and !hasAnyAncestor(isDialog()) and !hasAnyAncestor(isPopup()),
    )

    private fun itemDoMenu() = compose.onNode(hasText("Refazer sorteio") and hasAnyAncestor(isPopup()))

    private fun verificarTextos() {
        compose.assertTextosInteiros { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot }
        compose.assertNenhumaPalavraQuebrada()
    }

    private fun assertAlvoDe48(no: SemanticsNodeInteraction) {
        val alvo = no.fetchSemanticsNode().touchBoundsInRoot
        val altura = alvo.height / compose.density.density
        assertTrue("o Texto \"Refazer sorteio\" mede $altura dp de altura (< 48)", altura >= 47.5f)
    }

    // --- Tela 3: a lista travada, o Texto e o menu ---

    @Test
    fun sorteado_trava_a_lista_diz_como_destravar_e_o_texto_refazer_sorteio_pede_o_dialogo() {
        montarGrupo(sorteado(revelaram = setOf("Ana")))

        naTela(LISTA_TRAVADA).assertExists()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onAllNodes(hasContentDescription("Remover", substring = true)).assertCountEquals(0)
        compose.onAllNodesWithText("Refazer sorteio").assertCountEquals(1)
        textoDoBloco().assertHasClickAction()
        assertAlvoDe48(textoDoBloco())

        textoDoBloco().performClick()

        assertEquals(listOf("pedir-refazer"), registro.chamadas)
    }

    @Test
    fun sorteado_e_concluido_mostram_a_lista_travada_e_o_texto_nas_capturas_claro_escuro_e_200_por_cento() {
        montarGrupo(sorteado(revelaram = setOf("Ana", "Beto"), comPin = setOf("Ana")))
        textoDoBloco().assertExists()
        bancada.percorrer("grupo-sorteado-lista-travada") { verificarTextos() }
    }

    @Test
    fun concluido_tambem_diz_como_destravar() {
        montarGrupo(concluido())

        naTela("Agora é guardar segredo até a troca.").assertExists()
        naTela(LISTA_TRAVADA).assertExists()
        textoDoBloco().assertHasClickAction()
        bancada.percorrer("grupo-concluido-lista-travada") { verificarTextos() }
    }

    @Test
    fun em_montagem_nao_ha_aviso_de_lista_travada_nem_refazer_sorteio() {
        montarGrupo(montando())

        compose.onAllNodesWithText(LISTA_TRAVADA).assertCountEquals(0)
        compose.onAllNodesWithText("Refazer sorteio").assertCountEquals(0)
        compose.onNodeWithContentDescription("Mais opções").performClick()
        compose.onAllNodesWithText("Refazer sorteio").assertCountEquals(0)
        naTela("Editar grupo").assertExists()
        naTela("Apagar grupo").assertExists()
    }

    @Test
    fun o_menu_do_sorteado_tem_refazer_sorteio_entre_editar_grupo_e_apagar_grupo() {
        montarGrupo(sorteado())
        compose.onNodeWithContentDescription("Mais opções").performClick()

        val editar = naTela("Editar grupo").fetchSemanticsNode().boundsInRoot.top
        val refazer = itemDoMenu().fetchSemanticsNode().boundsInRoot.top
        val apagar = naTela("Apagar grupo").fetchSemanticsNode().boundsInRoot.top
        assertTrue("\"Refazer sorteio\" vem depois de \"Editar grupo\"", refazer > editar)
        assertTrue("\"Apagar grupo\" vem depois de \"Refazer sorteio\"", apagar > refazer)

        itemDoMenu().assertHasClickAction().performClick()

        assertEquals(listOf("pedir-refazer"), registro.chamadas)
    }

    @Test
    fun o_menu_do_concluido_tambem_tem_refazer_sorteio() {
        montarGrupo(concluido())
        compose.onNodeWithContentDescription("Mais opções").performClick()
        itemDoMenu().assertHasClickAction()
    }

    // --- Tela 3: o banner "Sorteio desfeito…" ---

    @Test
    fun depois_de_refazer_o_grupo_volta_a_montagem_com_o_banner_e_entendi_o_dispensa() {
        montarGrupo(montando().copy(sorteioDesfeito = true))

        naTela(BANNER_DESFEITO).assertExists()
        naTela("Sortear").assertExists()
        compose.onAllNodesWithText(LISTA_TRAVADA).assertCountEquals(0)
        naTela("Entendi").performClick()
        assertEquals(listOf("dispensar-desfeito"), registro.chamadas)
        bancada.percorrer("grupo-sorteio-desfeito") { verificarTextos() }
    }

    @Test
    fun sem_o_evento_nao_ha_banner() {
        montarGrupo(montando())

        compose.onAllNodesWithText(BANNER_DESFEITO).assertCountEquals(0)
    }

    @Test
    fun o_banner_e_da_montagem_depois_de_sortear_de_novo_ele_nao_volta() {
        // O evento ainda pode estar no estado, mas sorteado o banner nunca aparece.
        montarGrupo(sorteado().copy(sorteioDesfeito = true))

        compose.onAllNodesWithText(BANNER_DESFEITO).assertCountEquals(0)
    }

    // --- Tela 11: o diálogo nas três variantes, com e sem PIN ---

    private fun montarDialogo(estado: ParticipantesUiState) = montarGrupo(estado.copy(confirmarRefazer = true))

    private fun assertDialogoSemOCorpoDosPins(corpo: String) {
        naTela(TITULO).assertExists()
        naTela(corpo).assertExists()
        compose.onAllNodes(hasText(AVISO_DOS_PINS, substring = true)).assertCountEquals(0)
    }

    @Test
    fun dialogo_com_revelacoes_diz_quem_perde_o_que_viu_e_sem_pin_nao_fala_de_pin() {
        montarDialogo(sorteado(revelaram = setOf("Ana", "Beto", "Carla Souza")))

        assertDialogoSemOCorpoDosPins(CORPO_COM_REVELACOES)
        bancada.percorrer("dialogo-refazer-com-revelacoes", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun dialogo_com_revelacoes_e_pin_termina_com_os_pins_deixam_de_valer() {
        montarDialogo(sorteado(revelaram = setOf("Ana", "Beto", "Carla Souza"), comPin = setOf("Beto")))

        naTela(TITULO).assertExists()
        naTela("$CORPO_COM_REVELACOES $AVISO_DOS_PINS").assertExists()
        bancada.percorrer("dialogo-refazer-com-pin", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun dialogo_ninguem_revelou_tem_o_texto_curto_e_nunca_o_aviso_dos_pins() {
        montarDialogo(sorteado())

        assertDialogoSemOCorpoDosPins(CORPO_NINGUEM)
        bancada.percorrer("dialogo-refazer-ninguem-revelou", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun dialogo_ninguem_revelou_ignora_um_pin_que_nao_deveria_existir() {
        // Sem revelação não há PIN (RN12): se o dado vier assim, o aviso não aparece e o texto segue o da spec.
        montarDialogo(sorteado(comPin = setOf("Ana")))

        assertDialogoSemOCorpoDosPins(CORPO_NINGUEM)
    }

    @Test
    fun dialogo_concluido_diz_que_cada_um_vai_raspar_de_novo_e_sem_pin_nao_fala_de_pin() {
        montarDialogo(concluido())

        assertDialogoSemOCorpoDosPins(CORPO_CONCLUIDO)
        bancada.percorrer("dialogo-refazer-concluido", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun dialogo_concluido_com_pin_termina_com_os_pins_deixam_de_valer() {
        montarDialogo(concluido(comPin = setOf("Ana", "Gil")))

        naTela("$CORPO_CONCLUIDO $AVISO_DOS_PINS").assertExists()
        bancada.percorrer("dialogo-refazer-concluido-com-pin", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun dialogo_fechado_nao_aparece() {
        montarGrupo(sorteado(revelaram = setOf("Ana")))

        compose.onAllNodesWithText(TITULO).assertCountEquals(0)
    }

    @Test
    fun cancelar_e_o_primeiro_botao_e_refazer_sorteio_o_perigo_que_confirma() {
        montarDialogo(sorteado(revelaram = setOf("Ana")))

        // O foco inicial em "Cancelar" e o botão Perigo são do `AmigoDialog(destrutivo = true)` e estão provados em
        // `OrganismosTest` (a janela do diálogo, no toque, não dá foco a botão): aqui a tela só precisa pedir
        // `destrutivo`, e a ordem Cancelar → Refazer sorteio é a do componente.
        val cancelar = noDialogo("Cancelar").fetchSemanticsNode().boundsInRoot
        val refazer = noDialogo("Refazer sorteio").fetchSemanticsNode().boundsInRoot
        // Os botões quebram de linha quando não cabem lado a lado (o FlowRow do diálogo): Cancelar vem primeiro.
        val antes = cancelar.top < refazer.top || (cancelar.top == refazer.top && cancelar.left < refazer.left)
        assertTrue("Cancelar vem antes de Refazer sorteio", antes)
        noDialogo("Refazer sorteio").assertHasClickAction()

        noDialogo("Cancelar").performClick()
        noDialogo("Refazer sorteio").performClick()

        assertEquals(listOf("cancelar-refazer", "confirmar-refazer"), registro.chamadas)
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-xhdpi", fontScale = 2f)
    fun dialogo_de_refazer_a_200_por_cento_em_320_dp_nao_corta_nada_na_variante_mais_longa() {
        val estado = sorteado(revelaram = setOf("Ana", "Beto", "Carla Souza"), comPin = setOf("Beto"))
            .copy(confirmarRefazer = true)
        bancada.montar { DialogoDeRefazer(estado, registro.acoes()) }
        naTela(TITULO).assertExists()
        naTela("$CORPO_COM_REVELACOES $AVISO_DOS_PINS").assertExists()

        bancada.percorrer(
            "dialogo-refazer-200",
            CAPTURAS_FONTE_GRANDE,
            alvo = { compose.onNode(isDialog()) },
        ) {
            val botoes = compose.onAllNodes(hasClickAction() and hasAnyAncestor(isDialog())).fetchSemanticsNodes()
            assertTrue("o diálogo precisa ter botões", botoes.isNotEmpty())
            botoes.forEach { botao ->
                // O diálogo rola: mede o botão, não o que cabe na janela.
                assertTrue(botao.size.width / compose.density.density >= 47.5f)
                assertTrue(botao.size.height / compose.density.density >= 47.5f)
            }
            compose.assertTextosInteiros(raiz = { compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot })
        }
    }
}
