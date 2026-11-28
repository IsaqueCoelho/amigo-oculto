package com.cdi.amigooculto.feature.revelacao.presentation

import android.app.Application
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.compose.ui.text.TextLayoutResult
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_NORMAIS
import com.cdi.amigooculto.core.designsystem.componentes.assertAlvosTocaveis
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.core.ui.TelaSegura
import com.cdi.amigooculto.feature.revelacao.presentation.rever.AvisoDoRever
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverAcoes
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverScreen
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverUiState
import com.cdi.amigooculto.feature.revelacao.presentation.rever.textoDaEspera
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private const val ESPERA_MS = 1_200L

/** O nome sorteado, fictício: só aparece no cartão do Rever depois do acerto. */
private const val SENTINELA = "Beto Souza"

/** O que o Rever pediu, na ordem. */
private class RegistroDoRever {
    val chamadas = mutableListOf<String>()

    fun acoes() = ReverAcoes(
        aoVoltar = { chamadas += "voltar" },
        aoConferir = { chamadas += "conferir" },
        aoEsqueci = { chamadas += "esqueci" },
        aoFecharEsqueci = { chamadas += "fechar-esqueci" },
    )
}

/**
 * A tela 15, "Digite seu PIN" (Rever): textos exatos da spec em cada estado (digitando, conferindo, errado, bloqueado,
 * fim da espera, falha, revisto), o PIN fora da árvore de semântica, o nome só no cartão revisto e as capturas em
 * claro, escuro, 200 % e 320 dp.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TelasDoReverTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bancada = Bancada(compose)
    private val reverPediu = RegistroDoRever()

    private val janelaSegura: Boolean
        get() = compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    private fun texto(valor: String) = compose.onNodeWithText(valor)

    private fun ligarOLeitorDeTela() {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(contexto.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
    }

    /** Check 11: nenhum texto cortado, sobreposto ou para fora da tela, e nenhuma palavra quebrada no meio. */
    private fun verificarTextos() {
        compose.assertTextosInteiros { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot }
        compose.assertNenhumaPalavraQuebrada()
    }

    /** O Rever dentro da `TelaSegura`, como a rota o monta: o estado vem de [estado] e pode mudar durante o teste. */
    private fun montarRever(estado: () -> ReverUiState, esqueceu: Boolean = false) = bancada.montar {
        TelaSegura { ReverScreen(estado(), esqueceu, reverPediu.acoes()) }
    }

    private fun digitando(
        digitos: String = "",
        aviso: AvisoDoRever = AvisoDoRever.Nenhum,
        tremor: Int = 0,
    ): ReverUiState.DigitandoPin {
        val campo = TextFieldState().also { it.setTextAndPlaceCursorAtEnd(digitos) }
        return ReverUiState.DigitandoPin("Ana", campo, aviso, tremor)
    }

    private fun assertEstadoDoPinDoRever(estado: String) {
        compose.onNodeWithContentDescription("PIN")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, estado))
    }

    @Test
    fun rever_digitando_mostra_o_titulo_o_apoio_e_so_esqueci_o_pin_como_acao_dentro_da_tela_segura() {
        montarRever({ digitando() })
        texto("Ana").assertExists()
        texto("Digite seu PIN").assertExists()
        texto("Para ver de novo quem você tirou.").assertExists()
        compose.onAllNodesWithText("O PIN que você criou na sua vez.").assertCountEquals(1)
        compose.onAllNodesWithText("Mostrar PIN").assertCountEquals(0)
        texto("Esqueci o PIN").assertHasClickAction().performClick()
        compose.onNodeWithContentDescription("Voltar").assertHasClickAction().performClick()
        assertEquals(listOf("esqueci", "voltar"), reverPediu.chamadas)
        assertEstadoDoPinDoRever("0 de 4 números")
        texto("O leitor de tela vai falar o nome. Use fone se tiver gente perto.").assertDoesNotExist()
        assertTrue("o Rever fica na tela segura", janelaSegura)
        compose.assertAlvosTocaveis()
        bancada.percorrer("rever-digitando") { verificarTextos() }
    }

    @Test
    fun rever_confere_sozinho_no_quarto_numero_e_nao_antes() {
        var atual by mutableStateOf<ReverUiState>(digitando("246"))
        montarRever({ atual })
        assertEquals(emptyList<String>(), reverPediu.chamadas)
        assertEstadoDoPinDoRever("3 de 4 números")

        atual = digitando("2468")
        compose.waitForIdle()
        assertEquals(listOf("conferir"), reverPediu.chamadas)
    }

    @Test
    fun rever_so_avisa_do_fone_com_o_leitor_de_tela_ligado() {
        ligarOLeitorDeTela()
        montarRever({ digitando() })
        texto("O leitor de tela vai falar o nome. Use fone se tiver gente perto.").assertExists()
        bancada.percorrer("rever-leitor-de-tela", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun rever_errado_diz_faltam_2_depois_falta_1_e_sem_texto_por_casa() {
        var atual by mutableStateOf<ReverUiState>(digitando(aviso = AvisoDoRever.Errado(2), tremor = 1))
        montarRever({ atual })
        texto("PIN incorreto. Faltam 2 tentativas.").assertExists()
        compose.onAllNodesWithText("O PIN que você criou na sua vez.").assertCountEquals(0)
        bancada.percorrer("rever-errado") { verificarTextos() }

        atual = digitando(aviso = AvisoDoRever.Errado(1), tremor = 2)
        compose.waitForIdle()
        texto("PIN incorreto. Falta 1 tentativa.").assertExists()
        assertEstadoDoPinDoRever("0 de 4 números")
    }

    @Test
    fun rever_conferindo_so_mostra_o_texto_depois_de_150_ms_com_campo_e_esqueci_desabilitados() {
        compose.mainClock.autoAdvance = false
        val campo = TextFieldState().also { it.setTextAndPlaceCursorAtEnd("2468") }
        montarRever({ ReverUiState.Verificando("Ana", campo) })
        compose.mainClock.advanceTimeBy(100L)
        texto("Conferindo…").assertDoesNotExist()
        compose.mainClock.advanceTimeBy(100L)
        texto("Conferindo…").assertExists()
        texto("Esqueci o PIN").assertIsNotEnabled()
        compose.onNodeWithContentDescription("PIN").assertIsNotEnabled()
        assertEstadoDoPinDoRever("4 de 4 números")
        bancada.percorrer("rever-conferindo", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun rever_bloqueado_desabilita_o_campo_conta_a_cada_segundo_e_anuncia_so_o_primeiro_valor() {
        var estado by mutableStateOf<ReverUiState>(ReverUiState.Bloqueado("Ana", TextFieldState(), 30_000L, 1))
        montarRever({ estado })
        texto("Muitas tentativas. Tente de novo em 0:30.").assertExists()
        compose.onNodeWithContentDescription("PIN").assertIsNotEnabled()
        texto("Esqueci o PIN").assertIsEnabled().performClick()
        assertEquals(listOf("esqueci"), reverPediu.chamadas)
        bancada.percorrer("rever-bloqueado") { verificarTextos() }

        estado = ReverUiState.Bloqueado("Ana", TextFieldState(), 29_000L, 1)
        compose.waitForIdle()
        // O texto visível conta; o leitor de tela lê só o valor do início do bloqueio (sem anunciar por segundo).
        val visivel = compose.onAllNodesWithText("Muitas tentativas. Tente de novo em 0:29.", useUnmergedTree = true)
        visivel.assertCountEquals(0)
        compose.onNodeWithContentDescription("Muitas tentativas. Tente de novo em 0:30.", useUnmergedTree = true)
            .assertExists()
        // Outro bloqueio (outra rodada) anuncia o valor dele.
        estado = ReverUiState.Bloqueado("Ana", TextFieldState(), 60_000L, 2)
        compose.waitForIdle()
        compose.onNodeWithContentDescription("Muitas tentativas. Tente de novo em 1:00.", useUnmergedTree = true)
            .assertExists()
    }

    @Test
    fun rever_fim_da_espera_diz_pode_tentar_de_novo_e_volta_ao_apoio_ao_digitar() {
        var atual by mutableStateOf<ReverUiState>(digitando(aviso = AvisoDoRever.PodeTentarDeNovo))
        montarRever({ atual })
        texto("Pode tentar de novo.").assertExists()
        compose.onNodeWithContentDescription("PIN").assertIsEnabled()
        bancada.percorrer("rever-pode-tentar", CAPTURAS_NORMAIS) { verificarTextos() }

        atual = digitando("2", aviso = AvisoDoRever.PodeTentarDeNovo)
        compose.waitForIdle()
        compose.onAllNodesWithText("O PIN que você criou na sua vez.").assertCountEquals(1)
    }

    @Test
    fun rever_falha_ao_conferir_mostra_o_banner_e_nunca_o_nome() {
        montarRever({ digitando(aviso = AvisoDoRever.FalhaAoConferir) })
        texto("Não deu para conferir agora. Tente de novo.").assertExists()
        texto("Você tirou").assertDoesNotExist()
        bancada.percorrer("rever-falha", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun rever_revisto_mostra_o_cartao_sem_pelicula_com_o_nome_e_esconder_e_passar() {
        montarRever({ ReverUiState.Revisto("Ana", SENTINELA) })
        compose.waitUntil(ESPERA_MS) { compose.onAllNodesWithText(SENTINELA).fetchSemanticsNodes().isNotEmpty() }
        texto("Você tirou").assertExists()
        texto("Esconda antes de passar o celular.").assertExists()
        texto("Digite seu PIN").assertDoesNotExist()
        compose.onAllNodesWithContentDescription(DESCRICAO_DO_CARTAO, useUnmergedTree = true).assertCountEquals(0)
        texto("Esconder e passar").assertHasClickAction().performClick()
        assertEquals(listOf("voltar"), reverPediu.chamadas)
        assertTrue("o nome revisto fica na tela segura", janelaSegura)
        bancada.percorrer("rever-revisto") { verificarTextos() }
    }

    @Test
    fun rever_revisto_nasce_sem_pelicula_e_com_o_nome_ja_no_primeiro_quadro() {
        compose.mainClock.autoAdvance = false
        montarRever({ ReverUiState.Revisto("Ana", SENTINELA) })

        // Nenhum quadro desenha a película nem diz "Raspadinha…": o cartão do Rever não é raspado, nasce revelado.
        texto(SENTINELA).assertExists()
        texto("Você tirou").assertExists()
        compose.onAllNodesWithContentDescription(DESCRICAO_DO_CARTAO, useUnmergedTree = true).assertCountEquals(0)
        compose.mainClock.advanceTimeByFrame()
        compose.onAllNodesWithContentDescription(DESCRICAO_DO_CARTAO, useUnmergedTree = true).assertCountEquals(0)
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        texto(SENTINELA).assertExists()
        compose.onAllNodesWithContentDescription(DESCRICAO_DO_CARTAO, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun rever_ao_acertar_as_casas_saem_em_fade_rapido_e_depois_so_resta_esconder_e_passar() {
        compose.mainClock.autoAdvance = false
        var atual by mutableStateOf<ReverUiState>(ReverUiState.Verificando("Ana", TextFieldState()))
        montarRever({ atual })
        compose.onNodeWithContentDescription("PIN").assertExists()

        atual = ReverUiState.Revisto("Ana", SENTINELA)
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()
        // As casas não somem de uma vez: saem em fade `fast`, e só depois o botão aparece no lugar delas.
        compose.onNodeWithContentDescription("PIN").assertExists()

        compose.mainClock.advanceTimeBy(ESPERA_MS)
        compose.onAllNodesWithContentDescription("PIN").assertCountEquals(0)
        texto("Esqueci o PIN").assertDoesNotExist()
        texto("Digite seu PIN").assertDoesNotExist()
        texto("Esconder e passar").assertHasClickAction()
        texto(SENTINELA).assertExists()
    }

    @Test
    fun rever_ao_sair_o_nome_some_no_mesmo_quadro() {
        compose.mainClock.autoAdvance = false
        var atual by mutableStateOf<ReverUiState>(ReverUiState.Revisto("Ana", SENTINELA))
        montarRever({ atual })
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        texto(SENTINELA).assertExists()

        atual = ReverUiState.Saindo
        compose.waitForIdle()
        compose.mainClock.advanceTimeByFrame()

        compose.onAllNodesWithText(SENTINELA, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithText("Você tirou", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun rever_revisto_com_nome_de_40_caracteres_cabe_em_ate_3_linhas() {
        val longo = "Maria Fernanda Albuquerque de Souza Lima"
        montarRever({ ReverUiState.Revisto("Ana", longo) })
        compose.waitUntil(ESPERA_MS) { compose.onAllNodesWithText(longo).fetchSemanticsNodes().isNotEmpty() }
        val layout = mutableListOf<TextLayoutResult>()
        texto(longo).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layout)
        assertTrue("o nome revisto ocupa no máximo 3 linhas", layout.first().lineCount <= 3)
        bancada.percorrer("rever-revisto-nome-longo", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun rever_esqueci_o_pin_abre_o_dialogo_exato_e_entendi_fecha() {
        montarRever({ digitando() }, esqueceu = true)
        texto("Esqueceu o PIN?").assertExists()
        texto(
            "O PIN não pode ser trocado nem recuperado, nem por quem organiza. " +
                "Se você não lembra quem tirou, o jeito é refazer o sorteio no grupo, e aí todo mundo revela de novo.",
        ).assertExists()
        texto("Refazer sorteio").assertDoesNotExist()
        texto("Entendi").assertHasClickAction().performClick()
        assertEquals(listOf("fechar-esqueci"), reverPediu.chamadas)
    }

    @Test
    fun rever_nunca_poe_o_pin_na_arvore_de_semantica() {
        montarRever({ digitando("2468") })
        val arvore = compose.onRoot(useUnmergedTree = true).printToString(Int.MAX_VALUE)
        assertFalse("o PIN apareceu na árvore de semântica", arvore.contains("2468"))
    }

    @Test
    fun a_espera_do_bloqueio_usa_m_ss_ate_59_59_e_h_mm_depois() {
        val recursos = compose.activity.resources
        assertEquals("0:30", textoDaEspera(recursos, 30_000L))
        assertEquals("0:30", textoDaEspera(recursos, 29_001L))
        assertEquals("0:01", textoDaEspera(recursos, 1L))
        assertEquals("1:00", textoDaEspera(recursos, 60_000L))
        assertEquals("4:00", textoDaEspera(recursos, 240_000L))
        assertEquals("59:59", textoDaEspera(recursos, 3_599_000L))
        assertEquals("1 h 00 min", textoDaEspera(recursos, 3_600_000L))
        assertEquals("1 h 04 min", textoDaEspera(recursos, 3_840_000L))
    }
}
