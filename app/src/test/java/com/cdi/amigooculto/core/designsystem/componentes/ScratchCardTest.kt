package com.cdi.amigooculto.core.designsystem.componentes

import android.app.Application
import android.graphics.Bitmap
import android.provider.Settings
import android.view.accessibility.AccessibilityManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.isFocused
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.printToString
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.architecture.VerificadorDeArquitetura
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.abs

/**
 * Raspadinha (DS §5.3, tela 9, ADR-7, bloco D4 do threat model): arma no 1º toque, nunca expõe o conteúdo antes da
 * hora e chama `onFirstTouch` exatamente uma vez. O conteúdo-sentinela é um nome fictício.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp-xhdpi")
class ScratchCardTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    private var primeirosToques = 0
    private var fimsDeAnimacao = 0
    private var pronto by mutableStateOf(false)
    private var corDoConteudo by mutableStateOf(Color.Unspecified)
    private lateinit var estado: ScratchCardState

    private fun removerAnimacoes(ligado: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        val escala = if (ligado) 0f else 1f
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, escala)
    }

    private fun montar(
        escuro: Boolean = false,
        armado: Boolean = false,
        conteudoPronto: Boolean = false,
        jaRevelado: Boolean = false,
    ) {
        pronto = conteudoPronto
        compose.setContent {
            AmigoOcultoTheme(escuro = escuro) {
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        estado = rememberScratchCardState(jaRevelado)
                        ScratchCard(
                            content = if (pronto) {
                                { ConteudoFicticio() }
                            } else {
                                null
                            },
                            onFirstTouch = { primeirosToques++ },
                            modifier = Modifier.testTag(CARTAO),
                            state = estado,
                            armed = armado,
                            onRevealAnimationEnd = { fimsDeAnimacao++ },
                        )
                        ScratchCardRevealButton(estado)
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    @Composable
    private fun ConteudoFicticio() {
        Column {
            Text("Você tirou")
            val cor = if (corDoConteudo == Color.Unspecified) MaterialTheme.colorScheme.onSurface else corDoConteudo
            NomeRevelado(text = SENTINELA, color = cor)
        }
    }

    private fun tocarNaPelicula() = compose.onNodeWithTag(CARTAO).performTouchInput {
        down(center)
        up()
    }

    private fun acaoRevelar() = compose.onNodeWithContentDescription(DESCRICAO)
        .fetchSemanticsNode().config[SemanticsActions.CustomActions].first { it.label == "Revelar" }

    /** Um zigue-zague de [linhas] faixas sobre a película, de ponta a ponta, num único gesto. */
    private fun raspar(linhas: Int = 8) = compose.onNodeWithTag(CARTAO).performTouchInput {
        down(Offset(MARGEM_PX, height / (2f * linhas)))
        for (linha in 0 until linhas) {
            val y = height * (linha + 0.5f) / linhas
            moveTo(Offset(if (linha % 2 == 0) width - MARGEM_PX else MARGEM_PX, y))
            moveTo(Offset(if (linha % 2 == 0) width - MARGEM_PX else MARGEM_PX, y + height / (2f * linhas)))
        }
        up()
    }

    @Test
    fun primeiro_toque_dispara_uma_vez() {
        montar()
        // N pointerDown na película.
        repeat(TOQUES) { tocarNaPelicula() }
        assertEquals("N pointerDown", 1, primeirosToques)
        // N toques em "Revelar sem raspar" e N vezes a ação de acessibilidade, depois do 1º toque: continua 1.
        repeat(TOQUES) { compose.onNodeWithText("Revelar sem raspar").performClick() }
        repeat(TOQUES) { compose.runOnUiThread { acaoRevelar().action?.invoke() } }
        compose.onNodeWithContentDescription(DESCRICAO).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals("em qualquer combinação", 1, primeirosToques)
    }

    @Test
    fun primeiro_toque_dispara_uma_vez_comecando_pelo_botao_ou_pela_acao() {
        montar()
        repeat(TOQUES) { compose.onNodeWithText("Revelar sem raspar").performClick() }
        tocarNaPelicula()
        compose.runOnUiThread { acaoRevelar().action?.invoke() }
        assertEquals("começando pelo botão", 1, primeirosToques)
    }

    @Test
    fun primeiro_toque_dispara_uma_vez_comecando_pela_acao_de_acessibilidade() {
        montar()
        compose.runOnUiThread { acaoRevelar().action?.invoke() }
        compose.runOnUiThread { acaoRevelar().action?.invoke() }
        tocarNaPelicula()
        compose.onNodeWithText("Revelar sem raspar").performClick()
        assertEquals("começando pela ação", 1, primeirosToques)
    }

    @Test
    fun cartao_armado_pelo_chamador_nao_chama_o_primeiro_toque_de_novo() {
        montar(armado = true)
        tocarNaPelicula()
        compose.onNodeWithText("Revelar sem raspar").performClick()
        assertEquals(0, primeirosToques)
    }

    @Test
    fun raspadinha_sem_conteudo_nao_expoe_nada() {
        montar()
        raspar()
        compose.onAllNodesWithText(SENTINELA).assertCountEquals(0)
        compose.onAllNodesWithText(SENTINELA, useUnmergedTree = true).assertCountEquals(0)
        val arvore = compose.onRoot().printToString() + compose.onRoot(useUnmergedTree = true).printToString()
        assertFalse("a árvore impressa não pode ter o conteúdo", arvore.contains(SENTINELA))
        // O estado também não carrega nada: nem depois de tocar.
        assertFalse(estado.toString().contains(SENTINELA))
    }

    @Test
    fun com_conteudo_pronto_mas_antes_da_revelacao_o_conteudo_fica_fora_da_semantica() {
        montar(conteudoPronto = true)
        compose.onAllNodesWithText(SENTINELA).assertCountEquals(0)
        compose.onAllNodesWithText("Você tirou").assertCountEquals(0)
        val arvore = compose.onRoot().printToString()
        assertFalse("a árvore impressa não pode ter o conteúdo antes de revelar", arvore.contains(SENTINELA))
        // O cartão é um botão com a descrição e a ação personalizada "Revelar".
        compose.onNodeWithContentDescription(DESCRICAO).assertExists()
        val no = compose.onNodeWithContentDescription(DESCRICAO).fetchSemanticsNode()
        assertEquals(Role.Button, no.config[SemanticsProperties.Role])
        assertTrue(no.config[SemanticsActions.CustomActions].any { it.label == "Revelar" })
    }

    @Test
    fun depois_de_revelar_o_conteudo_entra_na_semantica_e_recebe_o_foco() {
        montar(conteudoPronto = true)
        compose.onNodeWithText("Revelar sem raspar").performClick()
        compose.mainClock.advanceTimeBy(ANIMACAO_MS)
        compose.waitForIdle()
        compose.onNodeWithText(SENTINELA).assertExists()
        compose.onNodeWithContentDescription(DESCRICAO).assertDoesNotExist()
        val focado = compose.onNode(isFocused()).fetchSemanticsNode()
        val textos = focado.config[SemanticsProperties.Text].map { it.text }
        assertEquals("o foco vai para \"Você tirou {nome}\"", listOf("Você tirou", SENTINELA), textos)
        assertEquals("a animação termina uma vez", 1, fimsDeAnimacao)
        // "Revelar sem raspar" some depois de revelar.
        compose.onAllNodesWithText("Revelar sem raspar").assertCountEquals(0)
    }

    @Test
    fun cartao_ja_revelado_nasce_sem_pelicula_com_o_conteudo_na_semantica_no_primeiro_quadro() {
        compose.mainClock.autoAdvance = false
        montar(conteudoPronto = true, jaRevelado = true)

        // No primeiro quadro: sem a descrição de botão da película, com o conteúdo na semântica e o brilho aceso.
        compose.onNodeWithText(SENTINELA).assertExists()
        compose.onAllNodesWithContentDescription(DESCRICAO).assertCountEquals(0)
        assertTrue(estado.touched)
        assertTrue(estado.revealing)
        assertTrue(estado.revealed)
        compose.mainClock.advanceTimeBy(ANIMACAO_MS)
        compose.onNodeWithText(SENTINELA).assertExists()
        compose.onAllNodesWithContentDescription(DESCRICAO).assertCountEquals(0)
        // Não há película a raspar: nada é pedido ao chamador e nenhuma animação de revelação termina.
        assertEquals(0, primeirosToques)
        assertEquals(0, fimsDeAnimacao)
        assertFalse("o estado não mostra o conteúdo", estado.toString().contains(SENTINELA))
    }

    @Test
    fun pelicula_nao_apaga_sem_conteudo_e_passa_a_apagar_quando_ele_chega() {
        corDoConteudo = Color.Green
        montar()
        val repouso = bitmap()
        raspar()
        val raspadoSemConteudo = bitmap()
        listOf(repouso, raspadoSemConteudo).forEach { bm ->
            assertEquals("nenhum pixel do conteúdo-sentinela", 0, contarVerdes(bm))
            assertEquals("película opaca: nenhum ponto interno mostra o fundo", 0, pontosDeFundo(bm))
        }
        // O conteúdo chega: o mesmo traço passa a apagar, e o sentinela aparece nas faixas raspadas.
        pronto = true
        compose.waitForIdle()
        assertEquals("película intacta com o conteúdo pronto", 0, contarVerdes(bitmap()))
        raspar(linhas = 3)
        assertTrue("o traço apagou a película: ${contarVerdes(bitmap())}", contarVerdes(bitmap()) > 0)
    }

    @Test
    fun passar_de_55_por_cento_revela_chama_o_fim_da_animacao_uma_vez_e_some_o_botao() {
        montar(conteudoPronto = true)
        raspar()
        assertTrue("passou de 55 %", estado.revealing)
        compose.mainClock.advanceTimeBy(ANIMACAO_MS)
        compose.waitForIdle()
        assertTrue(estado.revealed)
        assertEquals(1, fimsDeAnimacao)
        assertEquals(1, primeirosToques)
        compose.onNodeWithText(SENTINELA).assertExists()
        compose.onAllNodesWithText("Revelar sem raspar").assertCountEquals(0)
    }

    @Test
    fun revelar_sem_raspar_antes_do_conteudo_espera_ele_chegar_para_a_pelicula_sumir() {
        montar()
        compose.onNodeWithText("Revelar sem raspar").performClick()
        compose.mainClock.advanceTimeBy(ANIMACAO_MS)
        assertFalse("a película não some sem conteúdo", estado.revealing)
        pronto = true
        compose.mainClock.advanceTimeBy(ANIMACAO_MS)
        compose.waitForIdle()
        assertTrue(estado.revealed)
        assertEquals(1, primeirosToques)
    }

    @Test
    fun enquanto_grava_a_pelicula_mostra_so_um_instante_depois_de_150_ms() {
        montar(armado = true)
        compose.mainClock.advanceTimeBy(100)
        compose.onAllNodesWithText("Só um instante…", useUnmergedTree = true).assertCountEquals(0)
        compose.mainClock.advanceTimeBy(100)
        compose.onNodeWithText("Só um instante…", useUnmergedTree = true).assertExists()
        compose.onAllNodesWithText("Raspe aqui", useUnmergedTree = true).assertCountEquals(0)
        val no = compose.onNodeWithContentDescription(DESCRICAO).fetchSemanticsNode()
        assertEquals("Só um instante…", no.config[SemanticsProperties.StateDescription])
    }

    @Test
    fun com_o_leitor_de_tela_ligado_a_pelicula_pede_toque_duplo() {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(contexto.getSystemService(AccessibilityManager::class.java)).setTouchExplorationEnabled(true)
        montar()
        compose.onNodeWithText("Toque duas vezes para revelar", useUnmergedTree = true).assertExists()
        compose.onNodeWithContentDescription(DESCRICAO).performSemanticsAction(SemanticsActions.OnClick)
        assertEquals(1, primeirosToques)
    }

    @Test
    fun com_remover_animacoes_a_pelicula_some_num_fade_de_120_ms_sem_salto() {
        removerAnimacoes(true)
        montar(conteudoPronto = true)
        compose.onNodeWithText("Revelar sem raspar").performClick()
        compose.mainClock.advanceTimeBy(FADE_MS)
        compose.waitForIdle()
        assertTrue("fade de 120 ms termina", estado.revealed)
        assertEquals(1, fimsDeAnimacao)
    }

    @Test
    fun com_animacoes_a_pelicula_leva_480_ms_para_sumir() {
        removerAnimacoes(false)
        compose.mainClock.autoAdvance = false
        montar(conteudoPronto = true)
        compose.onNodeWithText("Revelar sem raspar").performClick()
        compose.mainClock.advanceTimeBy(FADE_MS + 40)
        assertFalse("aos 160 ms a película ainda está sumindo", estado.revealed)
        compose.mainClock.advanceTimeBy(ANIMACAO_MS)
        assertTrue(estado.revealed)
    }

    @Test
    fun o_componente_nao_guarda_segredo_nem_usa_rememberSaveable() {
        val raiz = File(requireNotNull(System.getProperty("amigo.src.main")))
        val arquivos = VerificadorDeArquitetura.lerFontes(raiz).filter {
            it.caminho.startsWith("core/designsystem/componentes/ScratchCard") ||
                it.caminho.endsWith("/NomeRevelado.kt") || it.caminho.endsWith("/BilheteShape.kt")
        }
        assertTrue("achou os arquivos da raspadinha: ${arquivos.map { it.caminho }}", arquivos.size >= 4)
        val proibido = Regex(
            """rememberSaveable|SavedStateHandle|Parcelize|\bSaver\b|\bLog\.|Toast|SelectionContainer|Clipboard""",
        )
        arquivos.forEach {
            val codigo = VerificadorDeArquitetura.semComentarios(it.conteudo)
            assertFalse("${it.caminho} usa ${proibido.find(codigo)?.value}", proibido.containsMatchIn(codigo))
        }
        // Só `content: @Composable`: nenhum parâmetro de texto na raspadinha além dos textos de copy do chamador.
        val metodo = Class.forName("com.cdi.amigooculto.core.designsystem.componentes.ScratchCardKt")
            .declaredMethods.single { it.name == "ScratchCard" }
        assertTrue(metodo.parameterTypes.none { it == String::class.java || it == CharSequence::class.java })
        val campos = ScratchCardState::class.java.declaredFields.map { it.type }
        assertTrue(campos.none { it == String::class.java || it == CharSequence::class.java })
    }

    @Test
    fun capturas_da_pelicula_em_repouso() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeRaspadinha() }
        bancada.percorrer("raspadinha-repouso") {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
        }
    }

    @Test
    fun capturas_da_pelicula_gravando() {
        val bancada = BancadaDeGaleria(compose)
        // Com o relógio manual o indicador gira de verdade; no automático a captura o pega parado no quadro 0.
        compose.mainClock.autoAdvance = false
        bancada.montar { GaleriaDeRaspadinha(gravando = true) }
        bancada.percorrer("raspadinha-gravando", avancarAntesDeCapturarMs = QUADRO_COM_O_ARCO_ABERTO_MS) {
            compose.assertAlvosTocaveis()
            compose.assertTextosInteiros()
        }
    }

    @Test
    fun capturas_da_raspadinha_revelada() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeRaspadinha(revelada = true) }
        compose.mainClock.advanceTimeBy(ANIMACAO_MS * 2)
        bancada.percorrer("raspadinha-revelada") {
            compose.assertTextosInteiros()
            compose.onNodeWithText(NOME_FICTICIO_DA_GALERIA).assertExists()
        }
    }

    private fun bitmap(): Bitmap = compose.onNodeWithTag(CARTAO).paraBitmap(temporarios.novaCaptura())

    private fun distancia(argb: Int, cor: Color): Int {
        val c = cor.toArgb()
        return maxOf(
            abs(((argb shr 16) and 0xFF) - ((c shr 16) and 0xFF)),
            abs(((argb shr 8) and 0xFF) - ((c shr 8) and 0xFF)),
            abs((argb and 0xFF) - (c and 0xFF)),
        )
    }

    private fun contarVerdes(bm: Bitmap): Int {
        var n = 0
        for (y in 0 until bm.height) {
            for (x in 0 until bm.width) {
                if (distancia(bm.getPixel(x, y), Color.Green) <= LIMIAR) n++
            }
        }
        return n
    }

    /** Pontos de uma grade interna do cartão que têm a cor do fundo do bilhete ou da tela (película furada). */
    private fun pontosDeFundo(bm: Bitmap): Int {
        var n = 0
        for (i in 1..GRADE) {
            for (j in 1..GRADE) {
                val p = bm.getPixel(bm.width * i / (GRADE + 1), bm.height * j / (GRADE + 1))
                val fundos = listOf(
                    AmigoLightColors.surface,
                    AmigoLightColors.surfaceContainerHighest,
                    AmigoDarkColors.surface,
                )
                if (fundos.any { distancia(p, it) <= LIMIAR }) n++
            }
        }
        return n
    }

    private companion object {
        const val CARTAO = "cartao"
        const val SENTINELA = "Beto Souza"
        const val DESCRICAO = "Raspadinha. Raspe com o dedo ou use Revelar sem raspar"
        const val TOQUES = 4
        const val MARGEM_PX = 8f
        const val ANIMACAO_MS = 700L
        const val FADE_MS = 120L

        /** O indicador gira sem fim: este avanço o pega com o arco aberto, legível na captura. */
        const val QUADRO_COM_O_ARCO_ABERTO_MS = 600L
        const val LIMIAR = 6
        const val GRADE = 4
    }
}
