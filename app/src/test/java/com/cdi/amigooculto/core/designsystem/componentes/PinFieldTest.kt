package com.cdi.amigooculto.core.designsystem.componentes

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.provider.Settings
import android.text.InputType
import android.view.View
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.getOrNull
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.printToString
import androidx.compose.ui.test.requestFocus
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.compose.ui.unit.width
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs

/**
 * `PinField` (TASK-022, E5c do threat model T11/T12/T22): teclado de senha, só 4 dígitos, nada de colar, semântica sem
 * os números (nem com "Mostrar"), fora do autofill e do content capture, tremor e a galeria. O PIN de teste é o
 * sentinela `2468`. A janela é alta porque a galeria do campo, com a fonte a 200 %, passa de 1000 dp.
 */
@OptIn(ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2400dp-xhdpi")
class PinFieldTest {
    @get:Rule
    val compose = createComposeRule()

    private val eNoPassword = SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)

    private fun campo(): SemanticsNodeInteraction = compose.onNode(eNoPassword)

    /** O teclado de mentira: guarda o `EditorInfo` e a conexão que o teclado de verdade receberia do campo. */
    private class TecladoDeTeste : PlatformTextInputInterceptor {
        var editor: EditorInfo? = null
        var conexao: InputConnection? = null

        override suspend fun interceptStartInputMethod(
            request: PlatformTextInputMethodRequest,
            nextHandler: PlatformTextInputSession,
        ): Nothing {
            val info = EditorInfo()
            conexao = request.createInputConnection(info)
            editor = info
            nextHandler.startInputMethod(request)
        }
    }

    private val teclado = TecladoDeTeste()
    private var vista: View? = null

    private fun montar(
        estado: TextFieldState = TextFieldState(),
        mostrar: Boolean = false,
        erro: Boolean = false,
        habilitado: Boolean = true,
        apoio: PinApoio? = null,
    ) {
        compose.setContent {
            vista = LocalView.current
            AmigoOcultoTheme(escuro = false) {
                InterceptPlatformTextInput(teclado) {
                    PinField(
                        estado = estado,
                        rotulo = ROTULO,
                        mostrar = mostrar,
                        onMostrarChange = {},
                        erro = erro,
                        habilitado = habilitado,
                        apoio = apoio,
                    )
                }
            }
        }
    }

    /** Digita como o teclado: foca o campo e entrega o texto pela conexão de entrada (`commitText`). */
    private fun digitar(texto: String) {
        campo().requestFocus()
        compose.waitForIdle()
        val conexao = teclado.conexao ?: error("o campo não abriu a conexão com o teclado")
        compose.runOnUiThread { conexao.commitText(texto, 1) }
        compose.waitForIdle()
    }

    @Test
    fun pinfield_pede_teclado_de_senha() {
        assertEquals(
            KeyboardOptions(
                keyboardType = KeyboardType.NumberPassword,
                autoCorrectEnabled = false,
                imeAction = ImeAction.Done,
            ),
            PinFieldDefaults.TecladoDeSenhaNumerica,
        )
        montar()
        campo().requestFocus()
        compose.waitForIdle()

        val editor = teclado.editor ?: error("o campo não pediu o teclado")
        assertEquals(InputType.TYPE_CLASS_NUMBER, editor.inputType and InputType.TYPE_MASK_CLASS)
        assertEquals(
            "variação de senha numérica",
            InputType.TYPE_NUMBER_VARIATION_PASSWORD,
            editor.inputType and InputType.TYPE_MASK_VARIATION,
        )
        assertEquals("ação Concluído", EditorInfo.IME_ACTION_DONE, editor.imeOptions and EditorInfo.IME_MASK_ACTION)
        assertTrue(
            "o teclado não aprende com o PIN (IME_FLAG_NO_PERSONALIZED_LEARNING)",
            editor.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0,
        )
    }

    @Test
    fun pinfield_so_4_digitos() {
        val estado = TextFieldState()
        montar(estado)

        digitar("2468")
        assertEquals("2468", estado.text.toString())

        digitar("9")
        assertEquals("o 5º número é ignorado", "2468", estado.text.toString())

        estado.edit { replace(0, length, "") }
        digitar("a1b2-3 4c5.6")
        assertEquals("só dígitos ASCII, no máximo 4", "1234", estado.text.toString())

        estado.edit { replace(0, length, "") }
        digitar("٢٤٦٨x")
        assertEquals("dígitos de outro alfabeto não entram", "", estado.text.toString())
    }

    @Test
    fun o_cursor_fica_sempre_no_fim() {
        val estado = TextFieldState("24")
        montar(estado)
        compose.waitForIdle()
        assertEquals(2, estado.selection.start)
        assertTrue(estado.selection.collapsed)

        estado.edit { selection = TextRange(0) }
        compose.waitForIdle()
        assertEquals("tocar numa casa não move o cursor", 2, estado.selection.start)
    }

    private fun areaDeTransferencia(): ClipboardManager =
        ApplicationProvider.getApplicationContext<Application>().getSystemService(ClipboardManager::class.java)

    /** Cola pela ação de semântica `PasteText`, o mesmo caminho do "Colar" do menu e do Ctrl + V. */
    private fun colar(campo: SemanticsNodeInteraction) {
        campo.requestFocus()
        compose.runOnUiThread { campo.fetchSemanticsNode().config[SemanticsActions.PasteText].action?.invoke() }
        compose.waitForIdle()
    }

    @Test
    fun a_colagem_de_teste_funciona_no_campo_comum() {
        // Controle: o mesmo gesto, num campo seguro sem a proteção, cola; sem isto os testes de baixo não provam nada.
        areaDeTransferencia().setPrimaryClip(ClipData.newPlainText("teste", "1357"))
        val estado = TextFieldState()
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                BasicSecureTextField(state = estado, modifier = Modifier.testTag("comum"))
            }
        }
        colar(compose.onNodeWithTag("comum"))
        assertEquals("1357", estado.text.toString())
    }

    @Test
    fun a_protecao_do_pinfield_impede_a_colagem_e_a_copia() {
        areaDeTransferencia().setPrimaryClip(ClipData.newPlainText("teste", "1357"))
        val estado = TextFieldState()
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                SemColarNemMenu { BasicSecureTextField(state = estado, modifier = Modifier.testTag("protegido")) }
            }
        }
        colar(compose.onNodeWithTag("protegido"))
        assertEquals("colar não altera o campo", "", estado.text.toString())
        assertEquals("1357", areaDeTransferencia().primaryClip?.getItemAt(0)?.text?.toString())
    }

    @Test
    fun a_area_de_transferencia_e_o_menu_do_pinfield_nao_fazem_nada() {
        runBlocking {
            val real = ClipEntry(ClipData.newPlainText("teste", "1357"))
            val base = AreaDeTransferenciaFalsa(real, areaDeTransferencia())
            val semColar = SemColar(base)
            assertNull("não lê", semColar.getClipEntry())
            semColar.setClipEntry(ClipEntry(ClipData.newPlainText("pin", SENTINELA)))
            assertEquals("não grava", real, base.entrada)
        }
        var chamado = false
        val pedir: () -> Unit = { chamado = true }
        SemMenuDeTexto.showMenu(Rect.Zero, pedir, pedir, pedir, pedir)
        assertEquals(TextToolbarStatus.Hidden, SemMenuDeTexto.status)
        assertFalse("o menu não oferece nada", chamado)
    }

    @Test
    fun pinfield_ignora_colar() {
        areaDeTransferencia().setPrimaryClip(ClipData.newPlainText("teste", "1357"))
        val estado = TextFieldState()
        montar(estado)
        campo().requestFocus()
        assertFalse(
            "sem ação de colar na semântica do campo",
            campo().fetchSemanticsNode().config.contains(SemanticsActions.PasteText),
        )
        assertFalse(
            "sem ação de texto na semântica do campo (nem voz nem leitor de tela escrevem o PIN)",
            campo().fetchSemanticsNode().config.contains(SemanticsActions.SetText),
        )
        digitar("24")
        assertEquals("24", estado.text.toString())
    }

    /** Todas as propriedades de todos os nós, com e sem a fusão, como texto (o que `printToString` mostra). */
    private fun arvoreImpressa(): String =
        compose.onRoot().printToString() + compose.onRoot(useUnmergedTree = true).printToString()

    private fun assertSemanticaSemOsNumeros(estado: String) {
        val arvore = arvoreImpressa()
        assertFalse("o PIN apareceu na árvore de semântica:\n$arvore", SENTINELA in arvore)
        compose.onAllNodes(eNoPassword, useUnmergedTree = true).assertCountEquals(1)
        val config = campo().fetchSemanticsNode().config
        assertEquals(listOf(ROTULO), config[SemanticsProperties.ContentDescription])
        assertEquals(estado, config[SemanticsProperties.StateDescription])
        val textos = listOfNotNull(
            config.getOrNull(SemanticsProperties.EditableText)?.text,
            config.getOrNull(SemanticsProperties.Text)?.joinToString { it.text },
        )
        textos.forEach { assertTrue("texto do leitor de tela sem número: $it", it.none(Char::isDigit)) }
        assertNull("o texto digitado não é publicado", config.getOrNull(SemanticsProperties.InputText))
        assertTrue("marcado como sensível", config[SemanticsProperties.IsSensitiveData])
    }

    @Test
    fun pinfield_semantica_sem_digitos() {
        val estado = TextFieldState()
        val mostrar = mutableStateOf(false)
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                InterceptPlatformTextInput(teclado) {
                    PinField(
                        estado = estado,
                        rotulo = ROTULO,
                        mostrar = mostrar.value,
                        onMostrarChange = { mostrar.value = it },
                    )
                }
            }
        }
        digitar("24")
        assertSemanticaSemOsNumeros("2 de 4 números")

        digitar("68")
        assertEquals(SENTINELA, estado.text.toString())
        assertSemanticaSemOsNumeros("4 de 4 números")

        // "Mostrar PIN": o número aparece no lugar do ponto, e a semântica continua sem ele.
        compose.onNodeWithContentDescription("Mostrar PIN").performClick()
        compose.waitForIdle()
        assertTrue(mostrar.value)
        assertSemanticaSemOsNumeros("4 de 4 números")
        compose.onNodeWithContentDescription("Esconder PIN").assertIsEnabled()
    }

    @Test
    fun erro_nao_muda_a_semantica_nem_diz_os_numeros() {
        val erro = PinApoio("Esse PIN é fácil de adivinhar. Tente outro.", PinApoioTom.Erro)
        montar(TextFieldState(SENTINELA), mostrar = true, erro = true, apoio = erro)
        compose.waitForIdle()
        assertSemanticaSemOsNumeros("4 de 4 números")
        assertNull(campo().fetchSemanticsNode().config.getOrNull(SemanticsProperties.Error))
    }

    @Test
    fun desabilitado_segue_com_a_mesma_semantica_e_se_declara_desabilitado() {
        montar(TextFieldState(SENTINELA), mostrar = true, habilitado = false)
        compose.waitForIdle()
        assertSemanticaSemOsNumeros("4 de 4 números")
        campo().assertIsNotEnabled()
        compose.onNodeWithContentDescription("Esconder PIN").assertIsNotEnabled()
    }

    @Test
    fun pinfield_fora_do_autofill() {
        var noArvore by mutableStateOf(true)
        compose.setContent {
            vista = LocalView.current
            AmigoOcultoTheme(escuro = false) {
                if (noArvore) PinField(estado = TextFieldState(SENTINELA), rotulo = ROTULO, onMostrarChange = {})
            }
        }
        compose.waitForIdle()
        val raiz = requireNotNull(vista).rootView
        val config = campo().fetchSemanticsNode().config
        listOf(
            SemanticsProperties.ContentType,
            SemanticsProperties.ContentDataType,
            SemanticsProperties.FillableData,
        ).forEach { assertFalse("$it (autofill) não pode estar definido", config.contains(it)) }
        assertFalse("sem ação de preenchimento", config.contains(SemanticsActions.OnFillData))

        assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS, raiz.importantForAutofill)
        assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS, raiz.importantForContentCapture)

        noArvore = false
        compose.waitForIdle()
        assertEquals("a proteção sai com o campo", View.IMPORTANT_FOR_AUTOFILL_AUTO, raiz.importantForAutofill)
        assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_AUTO, raiz.importantForContentCapture)
    }

    @Test
    fun mostrar_pin_alterna_o_texto_e_o_icone_e_mede_48dp() {
        var mostrar by mutableStateOf(false)
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                PinField(
                    estado = TextFieldState(),
                    rotulo = ROTULO,
                    mostrar = mostrar,
                    onMostrarChange = { mostrar = it },
                )
            }
        }
        val botao = compose.onNodeWithContentDescription("Mostrar PIN")
        assertTrue(botao.getUnclippedBoundsInRoot().let { it.width >= 48.dp && it.height >= 48.dp })
        botao.performClick()
        compose.waitForIdle()
        assertTrue(mostrar)
        compose.onNodeWithContentDescription("Esconder PIN").performClick()
        compose.waitForIdle()
        assertFalse(mostrar)
        compose.onAllNodesWithContentDescription("Mostrar PIN").assertCountEquals(1)
    }

    @Test
    fun sem_onMostrarChange_nao_ha_botao_mostrar() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) { PinField(estado = TextFieldState(), rotulo = ROTULO) }
        }
        compose.onAllNodesWithContentDescription("Mostrar PIN").assertCountEquals(0)
        compose.onAllNodesWithContentDescription("Esconder PIN").assertCountEquals(0)
    }

    @Test
    fun as_casas_medem_52_por_56_dp_e_o_apoio_e_regiao_viva() {
        montar(TextFieldState("24"), apoio = PinApoio("Faltam 2 números."))
        val casas = compose.onNodeWithTag(PinFieldDefaults.MARCA_DAS_CASAS, useUnmergedTree = true)
        val medidas = casas.getUnclippedBoundsInRoot()
        assertEquals(4 * 52f + 3 * 8f, medidas.width.value, 0.5f)
        assertEquals(56f, medidas.height.value, 0.5f)
        val apoio = compose.onNode(hasText("Faltam 2 números."))
        assertEquals(LiveRegionMode.Polite, apoio.fetchSemanticsNode().config[SemanticsProperties.LiveRegion])
    }

    @Test
    fun a_largura_da_casa_encolhe_ate_44dp_quando_a_coluna_e_menor_que_288dp() {
        val espaco = 8.dp
        val botao = 48.dp

        fun casa(coluna: Int, comBotao: Boolean) =
            PinFieldDefaults.larguraDaCasa(coluna.dp, PinFieldDefaults.TAMANHO, comBotao, espaco, botao).value
        assertEquals(52f, casa(288, comBotao = true), 0f)
        assertEquals(52f, casa(360, comBotao = true), 0f)
        assertEquals(46f, casa(264, comBotao = true), 0f)
        assertEquals(44f, casa(256, comBotao = true), 0f)
        assertEquals("nunca menos que 44 dp", 44f, casa(200, comBotao = true), 0f)
        assertEquals(52f, casa(232, comBotao = false), 0f)
        assertEquals(44f, casa(200, comBotao = false), 0f)
    }

    private fun removerAnimacoes(ligado: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        val escala = if (ligado) 0f else 1f
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, escala)
    }

    private fun esquerdaDasCasas(): Float = compose
        .onNodeWithTag(PinFieldDefaults.MARCA_DAS_CASAS, useUnmergedTree = true)
        .fetchSemanticsNode().boundsInRoot.left

    /** Quanto as casas se afastam do lugar (px) em cada instante depois do gatilho. */
    private fun deslocamentosDoTremor(): List<Float> {
        var gatilho by mutableIntStateOf(0)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                PinField(
                    estado = TextFieldState(SENTINELA),
                    rotulo = ROTULO,
                    erro = true,
                    gatilhoDoTremor = gatilho,
                )
            }
        }
        compose.mainClock.advanceTimeBy(TEMPO_DE_ASSENTAR_MS)
        val repouso = esquerdaDasCasas()
        gatilho = 1
        compose.mainClock.advanceTimeByFrame()
        val medidas = mutableListOf<Float>()
        repeat(AMOSTRAS_DO_TREMOR) {
            compose.mainClock.advanceTimeBy(PASSO_DA_AMOSTRA_MS)
            medidas += esquerdaDasCasas() - repouso
        }
        compose.mainClock.advanceTimeBy(TEMPO_DE_ASSENTAR_MS)
        assertEquals("as casas voltam ao lugar", 0f, esquerdaDasCasas() - repouso, 0.01f)
        return medidas
    }

    private fun trocasDeSentido(medidas: List<Float>): Int =
        medidas.zipWithNext().count { (a, b) -> a != 0f && b != 0f && (a < 0f) != (b < 0f) }

    @Test
    fun tremor_de_8dp_nos_dois_lados_em_tres_ciclos_com_animacoes() {
        removerAnimacoes(false)
        val medidas = deslocamentosDoTremor()
        val densidade = compose.density.density
        assertTrue("treme para a direita (até 8 dp): $medidas", medidas.max() / densidade in 4f..8.5f)
        assertTrue("treme para a esquerda (até 8 dp): $medidas", medidas.min() / densidade in -8.5f..-4f)
        assertTrue("três ciclos: troca de lado várias vezes: $medidas", trocasDeSentido(medidas) >= 3)
    }

    @Test
    fun tremor_desligado_com_remover_animacoes() {
        removerAnimacoes(true)
        val medidas = deslocamentosDoTremor()
        assertTrue("nenhum tremor: $medidas", medidas.all { abs(it) < 0.01f })
    }

    @Test
    fun a_primeira_composicao_nao_treme() {
        removerAnimacoes(false)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                PinField(estado = TextFieldState(), rotulo = ROTULO, erro = true, gatilhoDoTremor = 3)
            }
        }
        compose.mainClock.advanceTimeBy(TEMPO_DE_ASSENTAR_MS)
        val repouso = esquerdaDasCasas()
        repeat(AMOSTRAS_DO_TREMOR) {
            compose.mainClock.advanceTimeBy(PASSO_DA_AMOSTRA_MS)
            assertEquals(repouso, esquerdaDasCasas(), 0.01f)
        }
    }

    @Test
    fun galeria_do_pin_tem_alvos_de_48dp_textos_inteiros_casas_na_coluna_e_capturas() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDePin() }
        // A primeira amostra (vazia) com o foco: a captura mostra o contorno da casa atual e o cursor.
        compose.onAllNodes(eNoPassword)[0].requestFocus()
        bancada.percorrer("pin-field") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
            assertCasasNaColuna()
        }
    }

    private fun assertCasasNaColuna() {
        val galeria = compose.onNodeWithTag(TAG_DA_GALERIA).fetchSemanticsNode().boundsInRoot
        val marca = SemanticsMatcher.expectValue(SemanticsProperties.TestTag, PinFieldDefaults.MARCA_DAS_CASAS)
        val casas = compose.onAllNodes(marca, useUnmergedTree = true).fetchSemanticsNodes()
        assertEquals("as sete amostras", 7, casas.size)
        val botoes = compose.onAllNodesWithContentDescription("Mostrar PIN").fetchSemanticsNodes() +
            compose.onAllNodesWithContentDescription("Esconder PIN").fetchSemanticsNodes()
        assertEquals("seis amostras têm o botão", 6, botoes.size)
        casas.forEach { casa ->
            val caixa = casa.boundsInRoot
            assertTrue("casas dentro da coluna: $caixa em $galeria", caixa.left >= galeria.left - 1f)
            assertTrue("casas dentro da coluna: $caixa em $galeria", caixa.right <= galeria.right + 1f)
        }
        botoes.forEach { botao ->
            assertTrue("botão dentro da coluna", botao.boundsInRoot.right <= galeria.right + 1f)
            val altura = botao.boundsInRoot.center.y
            val casaDaLinha = casas.first { it.boundsInRoot.top <= altura && altura <= it.boundsInRoot.bottom }
            assertTrue("o botão não encosta nas casas", botao.boundsInRoot.left >= casaDaLinha.boundsInRoot.right)
        }
    }

    private companion object {
        const val SENTINELA = "2468"
        const val ROTULO = "PIN para rever, opcional"
        const val TEMPO_DE_ASSENTAR_MS = 1_000L
        const val PASSO_DA_AMOSTRA_MS = 10L
        const val AMOSTRAS_DO_TREMOR = 24
    }
}

/** Uma área de transferência que guarda a última entrada: o que o campo lê e o que ele tentaria gravar. */
private class AreaDeTransferenciaFalsa(var entrada: ClipEntry?, override val nativeClipboard: ClipboardManager) :
    Clipboard {
    override suspend fun getClipEntry(): ClipEntry? = entrada

    override suspend fun setClipEntry(clipEntry: ClipEntry?) {
        entrada = clipEntry
    }
}
