package com.cdi.amigooculto.feature.revelacao.presentation

import android.app.Application
import android.view.WindowManager
import android.view.accessibility.AccessibilityManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.ComposeTestRule
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.printToString
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_NORMAIS
import com.cdi.amigooculto.core.designsystem.componentes.ConfigDeCaptura
import com.cdi.amigooculto.core.designsystem.componentes.PASTA_DAS_CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.assertAlvosTocaveis
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.core.ui.TelaSegura
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.revelacao.domain.AvisoDeInterrupcao
import com.cdi.amigooculto.feature.revelacao.domain.Passagem
import com.cdi.amigooculto.feature.revelacao.domain.PessoaDaPassagem
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimScreen
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimUiState
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemAcoes
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemScreen
import com.cdi.amigooculto.feature.revelacao.presentation.rever.AvisoDoRever
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverAcoes
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverScreen
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverUiState
import com.cdi.amigooculto.feature.revelacao.presentation.rever.textoDaEspera
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezAcoes
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezScreen
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezUiState
import com.github.takahirom.roborazzi.captureRoboImage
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
import java.time.LocalDate

private const val TELA = "tela-da-revelacao"
private const val ESPERA_MS = 1_200L

/** O nome sorteado, fictício: nunca pode aparecer antes de gravar nem em tela alguma fora da revelação. */
private const val SENTINELA = "Beto Souza"

private const val DESCRICAO_DO_CARTAO = "Raspadinha. Raspe com o dedo ou use Revelar sem raspar"

private fun pessoa(nome: String, comPin: Boolean = false) = PessoaDaPassagem("id-$nome", nome, comPin)

private fun passagem(
    pendentes: List<String> = listOf("Carla Souza", "Davi", "Elisa"),
    reveladas: List<String> = listOf("Ana", "Beto"),
    interrupcao: AvisoDeInterrupcao? = null,
    comPin: Set<String> = emptySet(),
) = Passagem(
    "g1",
    "Família 2026",
    pendentes.map(::pessoa),
    reveladas.map { pessoa(it, comPin = it in comPin) },
    interrupcao,
)

/** Monta uma tela e a percorre por [CAPTURAS] (claro, escuro, e os dois a 200 % em 320 dp), capturando cada passo. */
private class Bancada(private val compose: ComposeContentTestRule) {
    private var atual by mutableStateOf(CAPTURAS.first())

    fun montar(conteudo: @Composable () -> Unit) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, atual.fonte)) {
                AmigoOcultoTheme(escuro = atual.escuro) {
                    val altura = if (atual.fonteGrande) ALTURA_320 else ALTURA_360
                    Box(modifier = Modifier.width(atual.larguraDp.dp).height(altura.dp).testTag(TELA)) { conteudo() }
                }
            }
        }
        compose.waitForIdle()
    }

    fun percorrer(nome: String, configs: List<ConfigDeCaptura> = CAPTURAS, verificar: (ConfigDeCaptura) -> Unit = {}) {
        configs.forEach { config ->
            atual = config
            compose.waitForIdle()
            compose.mainClock.advanceTimeBy(ESPERA_MS)
            compose.onNodeWithTag(TELA).captureRoboImage("$PASTA_DAS_CAPTURAS/$nome-${config.nome}.png")
            try {
                verificar(config)
            } catch (falha: AssertionError) {
                throw AssertionError("[${config.nome}] ${falha.message}", falha)
            }
        }
    }

    private companion object {
        const val ALTURA_360 = 740
        const val ALTURA_320 = 640
    }
}

/** O que a Passagem pediu, na ordem. */
private class RegistroDaPassagem {
    val chamadas = mutableListOf<String>()

    fun acoes() = PassagemAcoes(
        aoVoltar = { chamadas += "voltar" },
        aoEscolher = { chamadas += "escolher:$it" },
        aoDispensarAviso = { chamadas += "dispensar" },
        aoRever = { chamadas += "rever:$it" },
    )
}

/** O que a vez pediu, na ordem. */
private class RegistroDaVez {
    val chamadas = mutableListOf<String>()
    val mostrar = mutableListOf<Boolean>()

    fun acoes() = VezAcoes(
        aoVoltar = { chamadas += "voltar" },
        aoConfirmar = { chamadas += "confirmar" },
        aoPrimeiroToque = { chamadas += "toque" },
        aoEsconder = { chamadas += "esconder" },
        aoRevelarComPin = { chamadas += "revelarComPin" },
        aoPular = { chamadas += "pular" },
        aoMostrarPin = { mostrar += it },
    )
}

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
 * As telas da revelação (7, 8, 9, 10, 13 e 15): textos exatos da spec, alvos de 48 dp, o nome ausente da composição e
 * da semântica até gravar, o aviso do fone só com o leitor de tela e as capturas em claro, escuro, 200 % e 320 dp.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TelasDaRevelacaoTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val bancada = Bancada(compose)
    private val passagemPediu = RegistroDaPassagem()
    private val vezPediu = RegistroDaVez()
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

    private fun montarPassagem(passagem: Passagem, acender: Boolean = false, snackbar: AmigoSnackbarState? = null) =
        bancada.montar {
            PassagemScreen(
                passagem = passagem,
                acenderLetreiro = acender,
                snackbar = snackbar ?: AmigoSnackbarState(),
                acoes = passagemPediu.acoes(),
            )
        }

    private fun montarVez(estado: VezUiState) = bancada.montar { VezScreen(estado, vezPediu.acoes()) }

    /** O Rever dentro da `TelaSegura`, como a rota o monta: o estado vem de [estado] e pode mudar durante o teste. */
    private fun montarRever(estado: () -> ReverUiState, esqueceu: Boolean = false) = bancada.montar {
        TelaSegura { ReverScreen(estado(), esqueceu, reverPediu.acoes()) }
    }

    private fun digitando(
        digitos: String = "",
        aviso: AvisoDoRever = AvisoDoRever.Nenhum,
        tremor: Int = 0,
    ): ReverUiState.DigitandoPin =
        ReverUiState.DigitandoPin("Ana", TextFieldState().also { it.setTextAndPlaceCursorAtEnd(digitos) }, aviso, tremor)

    private fun assertEstadoDoPinDoRever(estado: String) {
        compose.onNodeWithContentDescription("PIN")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, estado))
    }

    /** O nome sorteado não existe na composição nem na semântica (nem em descrições, nem na árvore impressa). */
    private fun assertSemOSorteado() {
        compose.onAllNodesWithText(SENTINELA, substring = true, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription(SENTINELA, substring = true, useUnmergedTree = true)
            .assertCountEquals(0)
        val arvore = compose.onRoot(useUnmergedTree = true).printToString(Int.MAX_VALUE)
        assertFalse("o nome apareceu na árvore de semântica", arvore.contains(SENTINELA))
    }

    // --- Passagem (tela 7) ---

    @Test
    fun passagem_lista_pendentes_a_z_e_depois_ja_revelaram_a_z_com_o_progresso() {
        montarPassagem(passagem())
        texto("Quem revela agora?").assertExists()
        texto("Pegou o celular? Toque no seu nome.").assertExists()
        texto("Família 2026").assertExists()
        texto("2 de 5 revelaram").assertExists()
        texto("Já revelaram").assertExists()
        texto(
            "Alguém não veio? Tudo bem: o nome fica pendente e a pessoa revela quando pegar o celular, " +
                "mesmo em outro dia.",
        ).assertExists()
        val pendente = compose.onNodeWithContentDescription("Carla Souza, pendente. Toque duas vezes para revelar.")
        pendente.assertHasClickAction().performClick()
        assertEquals(listOf("escolher:id-Carla Souza"), passagemPediu.chamadas)
        compose.onNodeWithContentDescription("Ana, já revelou").assertExists()
        compose.onNodeWithContentDescription("Ana, já revelou").assertHasNoClickAction()
        compose.onAllNodesWithText("Revelou", useUnmergedTree = true).assertCountEquals(2)
        val ordem = listOf("Carla Souza", "Davi", "Elisa", "Já revelaram", "Ana", "Beto")
            .map { compose.onNodeWithText(it, useUnmergedTree = true).fetchSemanticsNode().boundsInRoot.top }
        assertEquals("pendentes A→Z e depois Já revelaram A→Z", ordem.sorted(), ordem)
        compose.assertAlvosTocaveis()
        assertFalse("a Passagem não é tela segura", janelaSegura)
        bancada.percorrer("passagem-padrao") { verificarTextos() }
    }

    @Test
    fun item_sem_pin_nao_e_tocavel_e_com_pin_abre_o_rever_com_o_apoio_e_o_rotulo_da_spec() {
        montarPassagem(passagem(reveladas = listOf("Ana", "Beto"), comPin = setOf("Ana")))
        // Sem PIN: o chip "Revelou" e nenhuma ação.
        compose.onNodeWithContentDescription("Beto, já revelou").assertHasNoClickAction()
        // Com PIN: tocável, o apoio no lugar do chip e o rótulo com a instrução.
        texto("Revelou · rever com PIN").assertExists()
        compose.onAllNodesWithText("Revelou", useUnmergedTree = true).assertCountEquals(1)
        compose.onNodeWithContentDescription("Ana, já revelou. Toque duas vezes para rever com PIN.")
            .assertHasClickAction()
            .performClick()
        assertEquals(listOf("rever:id-Ana"), passagemPediu.chamadas)
        compose.onAllNodesWithContentDescription("Ana, já revelou", useUnmergedTree = true).assertCountEquals(0)
        compose.assertAlvosTocaveis()
        bancada.percorrer("passagem-com-pin") { verificarTextos() }
    }

    @Test
    fun passagem_sem_nenhum_pin_nao_diz_pin_nem_rever_em_lugar_nenhum() {
        montarPassagem(passagem())
        compose.onAllNodesWithText("PIN", substring = true, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodesWithContentDescription("PIN", substring = true, useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun passagem_na_primeira_vez_diz_sorteio_feito_no_kicker_e_nao_tem_ja_revelaram() {
        val ninguemRevelou = passagem(pendentes = listOf("Ana", "Beto", "Carla Souza"), reveladas = emptyList())
        montarPassagem(ninguemRevelou, acender = true)
        texto("Sorteio feito! · Família 2026").assertExists()
        texto("0 de 3 revelaram").assertExists()
        texto("Já revelaram").assertDoesNotExist()
        bancada.percorrer("passagem-primeira-vez") { verificarTextos() }
    }

    @Test
    fun passagem_com_um_pendente_mostra_o_progresso_quase_completo() {
        montarPassagem(passagem(pendentes = listOf("Elisa"), reveladas = listOf("Ana", "Beto", "Carla Souza", "Davi")))
        texto("4 de 5 revelaram").assertExists()
        compose.onNodeWithContentDescription("Elisa, pendente. Toque duas vezes para revelar.").assertHasClickAction()
        bancada.percorrer("passagem-um-pendente", CAPTURAS_NORMAIS)
    }

    @Test
    fun passagem_interrompida_antes_do_primeiro_toque_usa_o_texto_exato_e_so_o_nome_de_quem_revelava() {
        montarPassagem(passagem(interrupcao = AvisoDeInterrupcao("Carla Souza", jaTocou = false)))
        texto("Carla Souza ainda não revelou: a tela foi fechada antes de começar.").assertExists()
        texto("Entendi").assertHasClickAction().performClick()
        assertEquals(listOf("dispensar"), passagemPediu.chamadas)
        assertSemOSorteado()
        bancada.percorrer("passagem-interrompida-antes") { verificarTextos() }
    }

    @Test
    fun passagem_interrompida_depois_do_primeiro_toque_usa_o_texto_exato_e_so_o_nome_de_quem_revelava() {
        montarPassagem(
            passagem(
                pendentes = listOf("Davi", "Elisa"),
                reveladas = listOf("Ana", "Beto", "Carla Souza"),
                interrupcao = AvisoDeInterrupcao("Carla Souza", jaTocou = true),
            ),
        )
        // Sem PIN: a única saída é refazer o sorteio (variante da tela 13 [W2]).
        texto(
            "A tela de Carla Souza foi escondida porque o app saiu da frente. " +
                "Como a raspadinha já tinha sido tocada, conta como revelado. " +
                "Se não deu tempo de ver, só refazendo o sorteio.",
        ).assertExists()
        compose.onAllNodesWithText("use o PIN", substring = true).assertCountEquals(0)
        texto("Entendi").assertHasClickAction()
        assertSemOSorteado()
        bancada.percorrer("passagem-interrompida-depois") { verificarTextos() }
    }

    @Test
    fun passagem_interrompida_depois_do_toque_com_pin_manda_usar_o_pin_em_ja_revelaram_e_o_item_e_tocavel() {
        montarPassagem(
            passagem(
                pendentes = listOf("Davi"),
                reveladas = listOf("Carla Souza"),
                interrupcao = AvisoDeInterrupcao("Carla Souza", jaTocou = true, comPin = true),
                comPin = setOf("Carla Souza"),
            ),
        )
        texto(
            "A tela de Carla Souza foi escondida porque o app saiu da frente. " +
                "Como a raspadinha já tinha sido tocada, conta como revelado. " +
                "Para ver o nome, use o PIN em Já revelaram.",
        ).assertExists()
        compose.onAllNodesWithText("só refazendo", substring = true).assertCountEquals(0)
        compose.onNodeWithContentDescription("Carla Souza, já revelou. Toque duas vezes para rever com PIN.")
            .assertHasClickAction()
        assertSemOSorteado()
        bancada.percorrer("passagem-interrompida-depois-com-pin", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun passagem_mostra_o_recado_ja_revelou_no_snackbar() {
        val snackbar = AmigoSnackbarState()
        bancada.montar {
            LaunchedEffect(Unit) { snackbar.mostrar("Carla já revelou.") }
            PassagemScreen(passagem(), acenderLetreiro = false, snackbar = snackbar, acoes = passagemPediu.acoes())
        }
        texto("Carla já revelou.").assertExists()
        bancada.percorrer("passagem-ja-revelou", CAPTURAS_NORMAIS)
    }

    @Test
    fun passagem_sem_a_passagem_nao_desenha_nada() {
        bancada.montar {
            PassagemScreen(
                passagem = null,
                acenderLetreiro = false,
                snackbar = AmigoSnackbarState(),
                acoes = passagemPediu.acoes(),
            )
        }
        texto("Quem revela agora?").assertDoesNotExist()
        compose.onNodeWithTag(TELA).assertIsDisplayed()
    }

    // --- Confirmando (tela 8) ---

    @Test
    fun confirmando_mostra_o_nome_de_quem_revela_os_avisos_e_as_duas_acoes_fora_da_tela_segura() {
        montarVez(VezUiState.Confirmando("Carla Souza"))
        texto("Passe o celular para").assertExists()
        texto("Carla Souza").assertExists()
        texto("Só você pode olhar a próxima tela.").assertExists()
        texto("Tocar na raspadinha já conta como revelado.").assertExists()
        texto("O leitor de tela vai falar o nome. Use fone se tiver gente perto.").assertDoesNotExist()
        compose.onNodeWithContentDescription("Voltar à lista").assertHasClickAction().performClick()
        texto("Escolher outro nome").assertHasClickAction().performClick()
        texto("Sou eu").assertHasClickAction().performClick()
        assertEquals(listOf("voltar", "voltar", "confirmar"), vezPediu.chamadas)
        compose.assertAlvosTocaveis()
        assertFalse("nenhum segredo existe ainda: fora da tela segura", janelaSegura)
        assertSemOSorteado()
        bancada.percorrer("confirmando") { verificarTextos() }
    }

    @Test
    fun confirmando_so_avisa_do_fone_com_o_leitor_de_tela_ligado() {
        ligarOLeitorDeTela()
        montarVez(VezUiState.Confirmando("Carla Souza"))
        texto("O leitor de tela vai falar o nome. Use fone se tiver gente perto.").assertExists()
        texto("Tocar na raspadinha já conta como revelado.").assertExists()
        bancada.percorrer("confirmando-leitor-de-tela", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun confirmando_com_nome_longo_desce_de_tamanho_e_nenhuma_palavra_quebra_no_meio() {
        montarVez(VezUiState.Confirmando("Maria Aparecida dos Santos Albuquerque"))
        texto("Maria Aparecida dos Santos Albuquerque").assertExists()
        bancada.percorrer("confirmando-nome-longo") { verificarTextos() }
    }

    // --- Crie um PIN (tela 8, passo 2) ---

    private fun montarPasso(digitos: String = "", mostrar: Boolean = false): TextFieldState {
        val campo = TextFieldState()
        campo.setTextAndPlaceCursorAtEnd(digitos)
        montarVez(VezUiState.CriandoPin("Carla Souza", campo, mostrar))
        return campo
    }

    private fun assertEstadoDoCampo(estado: String) {
        compose.onNodeWithContentDescription("PIN para rever, opcional")
            .assert(SemanticsMatcher.expectValue(SemanticsProperties.StateDescription, estado))
    }

    @Test
    fun passo_do_pin_vazio_mostra_o_titulo_o_apoio_e_revelar_desabilitado_dentro_da_tela_segura() {
        montarPasso()
        texto("Carla Souza").assertExists()
        texto("Crie um PIN para rever depois").assertExists()
        texto("Opcional. Sem PIN, o nome aparece uma vez só.").assertExists()
        // A linha de apoio é também o motivo do "Revelar": aparece uma vez só.
        compose.onAllNodesWithText("4 números que só você sabe. Não dá para trocar depois.").assertCountEquals(1)
        texto("Revelar").assertIsNotEnabled()
        texto("Pular").assertHasClickAction().performClick()
        compose.onNodeWithContentDescription("Voltar").assertHasClickAction().performClick()
        assertEquals(listOf("pular", "voltar"), vezPediu.chamadas)
        assertEstadoDoCampo("0 de 4 números")
        assertTrue("o passo do PIN fica na tela segura", janelaSegura)
        compose.assertAlvosTocaveis()
        bancada.percorrer("passo-do-pin-vazio") { verificarTextos() }
    }

    @Test
    fun passo_do_pin_parcial_diz_quantos_numeros_faltam_com_o_plural_certo() {
        montarPasso("2")
        compose.onAllNodesWithText("Faltam 3 números.").assertCountEquals(1)
        assertEstadoDoCampo("1 de 4 números")
        texto("Revelar").assertIsNotEnabled()
        bancada.percorrer("passo-do-pin-parcial", CAPTURAS_NORMAIS) { verificarTextos() }

    }

    @Test
    fun passo_do_pin_com_tres_numeros_diz_falta_1_numero() {
        montarPasso("246")
        compose.onAllNodesWithText("Falta 1 número.").assertCountEquals(1)
        assertEstadoDoCampo("3 de 4 números")
    }

    @Test
    fun passo_do_pin_pronto_habilita_revelar_e_chama_a_acao() {
        montarPasso("2468")
        compose.onAllNodesWithText("Pronto. O PIN passa a valer no primeiro toque na raspadinha.").assertCountEquals(1)
        texto("Revelar").assertIsEnabled().performClick()
        assertEquals(listOf("revelarComPin"), vezPediu.chamadas)
        bancada.percorrer("passo-do-pin-pronto") { verificarTextos() }
    }

    @Test
    fun passo_do_pin_facil_de_adivinhar_mostra_o_erro_e_nao_habilita_revelar() {
        montarPasso("1234")
        compose.onAllNodesWithText("Esse PIN é fácil de adivinhar. Tente outro.").assertCountEquals(1)
        texto("Revelar").assertIsNotEnabled()
        bancada.percorrer("passo-do-pin-facil") { verificarTextos() }
    }

    @Test
    fun passo_do_pin_com_mostrar_pin_liga_o_botao_e_nunca_poe_os_numeros_na_semantica() {
        montarPasso("2468", mostrar = true)
        compose.onNodeWithContentDescription("Esconder PIN").assertHasClickAction().performClick()
        assertEquals(listOf(false), vezPediu.mostrar)
        compose.onAllNodesWithText("2468", substring = true, useUnmergedTree = true).assertCountEquals(0)
        val arvore = compose.onRoot(useUnmergedTree = true).printToString(Int.MAX_VALUE)
        assertFalse("o PIN apareceu na árvore de semântica", arvore.contains("2468"))
        bancada.percorrer("passo-do-pin-mostrar", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun a_identidade_avisa_que_tocar_na_raspadinha_ja_conta_e_sou_eu_leva_ao_passo_do_pin() {
        montarVez(VezUiState.Confirmando("Carla Souza"))
        texto("Sou eu").assertHasClickAction().performClick()
        assertEquals(listOf("confirmar"), vezPediu.chamadas)
        assertFalse("a identidade não é tela segura", janelaSegura)
    }

    @Test
    fun voltar_do_passo_do_pin_para_a_identidade_so_solta_a_tela_segura_depois_de_o_pin_sair_da_composicao() {
        val campo = TextFieldState()
        var estado: VezUiState by mutableStateOf(VezUiState.CriandoPin("Carla Souza", campo))
        bancada.montar { VezScreen(estado, vezPediu.acoes()) }
        assertTrue(janelaSegura)

        compose.mainClock.autoAdvance = false
        estado = VezUiState.Confirmando("Carla Souza")
        compose.mainClock.advanceTimeByFrame()
        // O campo ainda está saindo (fade): a flag segue ligada.
        assertTrue("a flag só cai depois de o PIN sair da composição", janelaSegura)
        compose.mainClock.autoAdvance = true
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        compose.waitForIdle()
        assertFalse("o PIN saiu da composição", janelaSegura)
    }

    // --- Raspadinha (tela 9) ---

    @Test
    fun raspadinha_em_repouso_tem_pelicula_inteira_sem_nome_e_revelar_sem_raspar_desde_o_primeiro_quadro() {
        montarVez(VezUiState.Raspadinha)
        assertTrue("a raspadinha fica dentro da tela segura", janelaSegura)
        texto("Raspe e descubra").assertExists()
        compose.onNodeWithContentDescription(DESCRICAO_DO_CARTAO).assertHasClickAction()
        compose.onNodeWithContentDescription("Sair sem revelar").assertHasClickAction()
        val revelarSemRaspar = texto("Revelar sem raspar").assertIsDisplayed()
        val area = revelarSemRaspar.getUnclippedBoundsInRoot()
        val cabe = area.right - area.left >= 48.dp && area.bottom - area.top >= 48.dp
        assertTrue("alvo de Revelar sem raspar >= 48 dp: $area", cabe)
        texto("Você tirou").assertDoesNotExist()
        assertSemOSorteado()
        compose.assertAlvosTocaveis()
        bancada.percorrer("raspadinha-repouso") { verificarTextos() }
    }

    @Test
    fun raspadinha_nao_le_o_nome_nem_com_o_leitor_de_tela_ligado() {
        ligarOLeitorDeTela()
        montarVez(VezUiState.Raspadinha)
        compose.onNodeWithText("Toque duas vezes para revelar", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription(DESCRICAO_DO_CARTAO).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(listOf("toque"), vezPediu.chamadas)
        assertSemOSorteado()
    }

    @Test
    fun revelar_sem_raspar_chama_o_primeiro_toque_uma_unica_vez() {
        montarVez(VezUiState.Raspadinha)
        texto("Revelar sem raspar").performClick()
        compose.waitForIdle()
        assertEquals(listOf("toque"), vezPediu.chamadas)
    }

    @Test
    fun raspadinha_gravando_mantem_a_pelicula_opaca_diz_so_um_instante_e_ainda_nao_tem_o_nome() {
        montarVez(VezUiState.Gravando)
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        compose.onNodeWithText("Só um instante…", useUnmergedTree = true).assertExists()
        assertSemOSorteado()
        texto("Você tirou").assertDoesNotExist()
        assertTrue(janelaSegura)
        bancada.percorrer("raspadinha-gravando") { verificarTextos() }
    }

    @Test
    fun raspadinha_so_mostra_o_nome_depois_de_gravar_e_passa_a_esconder_e_passar() {
        var estado: VezUiState by mutableStateOf(VezUiState.Raspadinha)
        bancada.montar { VezScreen(estado, vezPediu.acoes()) }
        assertSemOSorteado()

        // "Revelar sem raspar": o toque conta, a gravação começa e a película só some quando o nome chegar.
        texto("Revelar sem raspar").performClick()
        estado = VezUiState.Gravando
        compose.waitForIdle()
        assertSemOSorteado()

        estado = VezUiState.Revelado(SENTINELA)
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        texto("Você tirou").assertExists()
        texto(SENTINELA).assertExists()
        texto("Decore bem: o nome não aparece de novo.").assertExists()
        texto("Revelar sem raspar").assertDoesNotExist()
        compose.onNodeWithContentDescription("Sair sem revelar").assertDoesNotExist()
        texto("Esconder e passar").assertHasClickAction().performClick()
        assertEquals(listOf("toque", "esconder"), vezPediu.chamadas)
        assertTrue("a revelação fica na tela segura", janelaSegura)

        estado = VezUiState.Saindo(daRaspadinha = true)
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        texto(SENTINELA).assertDoesNotExist()
        assertSemOSorteado()
        assertTrue("a tela segura só solta quando a tela sair", janelaSegura)
    }

    @Test
    fun raspadinha_revelada_mostra_o_nome_com_o_calcadao_esconder_e_passar() {
        montarVez(VezUiState.Revelado(SENTINELA))
        texto(SENTINELA).assertExists()
        texto("Esconder e passar").assertExists()
        compose.assertAlvosTocaveis()
        bancada.percorrer("raspadinha-revelada") { verificarTextos() }
    }

    @Test
    fun raspadinha_revelada_com_pin_diz_que_da_para_rever_e_sem_pin_diz_decore_bem() {
        montarVez(VezUiState.Revelado(SENTINELA, comPin = true))
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        texto("Se esquecer, dá para rever com o seu PIN.").assertExists()
        texto("Decore bem: o nome não aparece de novo.").assertDoesNotExist()
        bancada.percorrer("raspadinha-revelada-com-pin") { verificarTextos() }
    }

    @Test
    fun raspadinha_com_nome_de_40_caracteres_cabe_em_ate_3_linhas() {
        val nome = "Ana Beatriz Carolina Dias Esteves Silvas"
        assertEquals(40, nome.length)
        montarVez(VezUiState.Revelado(nome))
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        val layouts = mutableListOf<TextLayoutResult>()
        texto(nome).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(layouts)
        assertTrue("o nome ocupa até 3 linhas: ${layouts.map { it.lineCount }}", layouts.all { it.lineCount <= 3 })
        bancada.percorrer("raspadinha-nome-longo", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    @Test
    fun falha_ao_gravar_mostra_o_erro_exato_mantem_a_pelicula_e_nunca_o_nome() {
        montarVez(VezUiState.FalhaAoGravar)
        texto("Não deu para guardar a revelação, então o nome continua escondido.").assertExists()
        texto("Tentar de novo").assertHasClickAction().performClick()
        texto("Voltar à lista").assertHasClickAction().performClick()
        compose.onNodeWithContentDescription("Sair sem revelar").assertHasClickAction()
        assertEquals(listOf("toque", "voltar"), vezPediu.chamadas)
        texto("Você tirou").assertDoesNotExist()
        assertSemOSorteado()
        compose.assertAlvosTocaveis()
        bancada.percorrer("raspadinha-falha") { verificarTextos() }
    }

    @Test
    fun a_vez_so_fica_em_tela_segura_a_partir_da_raspadinha() {
        var estado: VezUiState by mutableStateOf(VezUiState.Confirmando("Carla Souza"))
        bancada.montar { VezScreen(estado, vezPediu.acoes()) }
        assertFalse("Confirmando", janelaSegura)
        estado = VezUiState.Raspadinha
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        assertTrue("Raspadinha", janelaSegura)
        estado = VezUiState.Gravando
        compose.waitForIdle()
        assertTrue("Gravando", janelaSegura)
        estado = VezUiState.Revelado(SENTINELA)
        compose.waitForIdle()
        assertTrue("Revelado", janelaSegura)
    }

    // --- Rever (tela 15) ---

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
        montarRever({ ReverUiState.Verificando("Ana", TextFieldState().also { it.setTextAndPlaceCursorAtEnd("2468") }) })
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
        // O texto visível conta; o que o leitor de tela lê é só o valor do início do bloqueio (sem anunciar por segundo).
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

    // --- Fim (tela 10) ---

    @Test
    fun fim_diz_todos_revelaram_com_n_de_n_e_concluir_e_nunca_lista_pares() {
        var concluiu = 0
        bancada.montar {
            FimScreen(FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 7), { concluiu++ })
        }
        texto("Todos revelaram!").assertExists()
        texto("Família 2026").assertExists()
        texto("7 de 7").assertExists()
        texto("Agora é guardar segredo até a troca.").assertExists()
        texto("Concluir").assertHasClickAction().performClick()
        assertEquals(1, concluiu)
        texto("Você tirou").assertDoesNotExist()
        compose.assertAlvosTocaveis()
        assertFalse("o Fim não é tela segura", janelaSegura)
        bancada.percorrer("fim") { verificarTextos() }
    }

    @Test
    fun fim_com_pin_mostra_a_nota_lock_e_sem_pin_nao_diz_rever() {
        bancada.montar {
            FimScreen(
                FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 7, comPin = true),
                {},
            )
        }
        texto("Esqueceu quem tirou? Com o PIN, dá para rever no grupo.").assertExists()
        texto("Você tirou").assertDoesNotExist()
        compose.assertAlvosTocaveis()
        bancada.percorrer("fim-com-pin") { verificarTextos() }
    }

    @Test
    fun fim_sem_pin_nao_tem_a_nota_do_pin() {
        bancada.montar { FimScreen(FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 7), {}) }
        compose.onAllNodesWithText("PIN", substring = true).assertCountEquals(0)
    }

    @Test
    fun fim_sem_troca_nao_desenha_o_resumo() {
        bancada.montar { FimScreen(FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 7), {}) }

        compose.onAllNodes(hasContentDescription("Troca", substring = true)).assertCountEquals(0)
        compose.onAllNodesWithText("Casa da vó", useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun fim_com_troca_mostra_o_resumo_de_leitura_com_a_data_por_extenso_e_so_a_troca() {
        val troca = Troca(LocalDate.of(2025, 12, 20), "Casa da vó", 5_000L)
        var concluiu = 0
        bancada.montar {
            FimScreen(
                FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 7, troca = troca),
                { concluiu++ },
            )
        }

        compose.onNodeWithText("Sábado, 20 de dezembro", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Casa da vó", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("R$ 50", useUnmergedTree = true).assertExists()
        val resumo = compose.onNodeWithContentDescription(
            "Troca: sábado, 20 de dezembro, Casa da vó, valor sugerido R$ 50.",
        )
        resumo.assertHasNoClickAction()
        // Só a troca: nenhum participante, nenhum par (E2).
        texto("Você tirou").assertDoesNotExist()
        compose.onAllNodes(hasContentDescription("Toque para editar", substring = true)).assertCountEquals(0)
        texto("Concluir").assertHasClickAction().performClick()
        assertEquals(1, concluiu)
        compose.assertAlvosTocaveis()
        bancada.percorrer("fim-com-troca") { verificarTextos() }
    }

    @Test
    fun fim_com_troca_so_de_valor_mostra_so_a_linha_do_valor() {
        bancada.montar {
            val estado = FimUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                total = 7,
                troca = Troca(valorCentavos = 4_990L),
            )
            FimScreen(estado, {})
        }

        compose.onNodeWithText("R$ 49,90", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription("Troca: valor sugerido R$ 49,90.").assertExists()
    }

    @Test
    fun fim_ainda_carregando_nao_desenha_nada() {
        bancada.montar { FimScreen(FimUiState(), {}) }
        texto("Todos revelaram!").assertDoesNotExist()
    }
}

/** Nenhuma linha termina no meio de uma palavra: ao quebrar, o texto quebra entre palavras (spec, check 11). */
private fun ComposeTestRule.assertNenhumaPalavraQuebrada() {
    val nos = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
    nos.forEach { no ->
        val resultados = mutableListOf<TextLayoutResult>()
        no.config[SemanticsActions.GetTextLayoutResult].action?.invoke(resultados)
        resultados.forEach { layout ->
            val texto = layout.layoutInput.text.text
            for (linha in 0 until layout.lineCount - 1) {
                val fim = layout.getLineEnd(linha)
                val noMeioDaPalavra = fim in 1 until texto.length &&
                    texto[fim - 1].isLetterOrDigit() &&
                    texto[fim].isLetterOrDigit()
                assertTrue("palavra quebrada no meio em \"$texto\" (linha ${linha + 1})", !noMeioDaPalavra)
            }
        }
    }
}
