package com.cdi.amigooculto

import android.graphics.Bitmap
import android.os.Bundle
import android.os.ParcelFileDescriptor
import android.os.SystemClock
import android.util.Log
import android.view.WindowManager
import androidx.annotation.PluralsRes
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.pressKey
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import com.cdi.amigooculto.feature.revelacao.data.HasherDePinPbkdf2
import com.cdi.amigooculto.feature.revelacao.domain.Pin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val ESPERA_MS = 15_000L
private const val PARADO_POR_MS = 500L

/** Cada conferência ou derivação do PIN leva segundos no AVD (PBKDF2 de 600 000 iterações): a espera é folgada. */
private const val ESPERA_DO_HASH_MS = 90_000L

/** O limite do teste de medição: só acusa travamento. O alvo de 1,5 s é de um aparelho real (follow-up do tech-lead). */
private const val LIMITE_DA_MEDICAO_MS = 15_000L

private const val PIN = "2468"
private const val DIA_MS = 24L * 60 * 60 * 1000
private const val ESPERA_DO_BLOQUEIO_MS = 30_000L

/** Abaixo disto (soma dos canais) o pixel conta como preto: o que o sistema desenha no lugar de uma janela segura. */
private const val LIMITE_DE_PRETO = 48

private val TECLAS = listOf(
    Key.Zero, Key.One, Key.Two, Key.Three, Key.Four, Key.Five, Key.Six, Key.Seven, Key.Eight, Key.Nine,
)

/**
 * O fluxo de saída da W2 de ponta a ponta (ADR-11, bloco E5b): a `MainActivity` real com a `AmigoOcultoTestApplication`
 * (documento em memória e relógio monotônico falso), cria o grupo, sorteia, revela com PIN, revê e leva o bloqueio.
 * Quatro testes, o orçamento da wave (1 fluxo + 3 telas): o fluxo (criar PIN, revelar, rever certo, 3 erros bloqueiam e
 * o bloqueio sobrevive ao relógio de parede e ao processo morto), a `FLAG_SECURE` em cada ponto do PIN, a medição do
 * hash no aparelho e a captura de tela preta. O PIN de teste é sempre o sentinela `2468`; falhas e bordas ficam no tier
 * unitário. Sem `Thread.sleep`: tudo espera por `waitUntil`.
 */
class PinFluxoTest {
    @get:Rule(order = 0)
    val containerLimpo = ContainerLimpoRule()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private lateinit var cena: ActivityScenario<MainActivity>

    private val instrumentacao get() = InstrumentationRegistry.getInstrumentation()

    private val aplicacao get() = instrumentacao.targetContext.applicationContext as AmigoOcultoTestApplication

    @After
    fun fechar() {
        if (::cena.isInitialized) cena.close()
    }

    // --- ajudantes ---

    private fun texto(@StringRes id: Int, vararg argumentos: Any): String =
        instrumentacao.targetContext.getString(id, *argumentos)

    private fun plural(@PluralsRes id: Int, quantidade: Int): String =
        instrumentacao.targetContext.resources.getQuantityString(id, quantidade, quantidade)

    private fun abrir() {
        cena = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun janelaSegura(): Boolean {
        var segura = false
        cena.onActivity { segura = it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0 }
        return segura
    }

    private fun esperarJanela(segura: Boolean, motivo: String) {
        runCatching { compose.waitUntil(ESPERA_MS) { janelaSegura() == segura } }
        assertEquals(motivo, segura, janelaSegura())
    }

    private fun existe(texto: String, parcial: Boolean = false): Boolean =
        compose.onAllNodes(hasText(texto, substring = parcial)).fetchSemanticsNodes().isNotEmpty()

    /** O texto existe e está na tela: o nó entra na árvore antes de a transição da tela terminar de o trazer à vista. */
    private fun exibido(texto: String): Boolean =
        existe(texto) && runCatching { compose.onNodeWithText(texto).assertIsDisplayed() }.isSuccess

    private fun esperarTexto(texto: String, ate: Long = ESPERA_MS) {
        compose.waitUntil(ate) { exibido(texto) }
        compose.onNodeWithText(texto).assertIsDisplayed()
    }

    private fun esperarTexto(@StringRes id: Int, vararg argumentos: Any) = esperarTexto(texto(id, *argumentos))

    /** Espera um passo que depende do hash do PIN, que leva segundos no AVD. */
    private fun esperarTextoDoHash(texto: String) = esperarTexto(texto, ESPERA_DO_HASH_MS)

    private fun esperarTextoDoHash(@StringRes id: Int, vararg argumentos: Any) =
        esperarTextoDoHash(texto(id, *argumentos))

    /**
     * O botão parou no lugar: o teclado de números abre com uma animação de insets (`imePadding`) que o Compose não vê, e
     * um toque no meio dela cai onde o botão estava. Espera o botão ficar [PARADO_POR_MS] sem se mexer e só então toca.
     */
    private fun clicarQuandoParado(@StringRes botao: Int) {
        var anterior: Rect? = null
        var desde = SystemClock.uptimeMillis()
        compose.waitUntil(ESPERA_MS) {
            val agora = runCatching { compose.onNodeWithText(texto(botao)).fetchSemanticsNode().boundsInRoot }.getOrNull()
            if (agora == null || agora != anterior) desde = SystemClock.uptimeMillis()
            anterior = agora
            agora != null && SystemClock.uptimeMillis() - desde >= PARADO_POR_MS
        }
        clicar(botao)
    }

    private fun clicar(@StringRes botao: Int) {
        compose.onNodeWithText(texto(botao)).performClick()
    }

    private fun digitar(nome: String) {
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(nome)
    }

    private fun voltar() = cena.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    private fun cartaoNaTela() = existe(texto(R.string.revelacao_vez_voce_tirou), parcial = true)

    private fun nomeNoCartao(): String {
        compose.waitUntil(ESPERA_MS) { cartaoNaTela() }
        val textos = compose.onNode(hasText(texto(R.string.revelacao_vez_voce_tirou), substring = true))
            .fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        return textos.last().also { assertTrue("o cartão mostra o nome, não só o título: $textos", it != textos.first()) }
    }

    // --- o PIN ---

    private val campoDoPin get() = SemanticsMatcher.keyIsDefined(SemanticsProperties.Password)

    private fun pinNaComposicao() = compose.onAllNodes(campoDoPin).fetchSemanticsNodes().isNotEmpty()

    /** Digita como um teclado: dá o foco ao campo (como o toque do usuário) e manda uma tecla por número. */
    @OptIn(ExperimentalTestApi::class)
    private fun digitarPin(pin: String) {
        compose.onNode(campoDoPin).performSemanticsAction(SemanticsActions.RequestFocus)
        compose.onNode(campoDoPin).performKeyInput { pin.forEach { pressKey(TECLAS[it - '0']) } }
    }

    // --- o grupo ---

    /** Primeira vez → "Família 2026" com [nomes] → sorteia (confirmando o diálogo) → chega à Passagem. */
    private fun criarGrupoSorteado(nomes: List<String>) {
        esperarTexto(R.string.grupo_inicio_criar)
        clicar(R.string.grupo_inicio_criar)
        esperarTexto(R.string.grupo_novo_motivo)
        digitar("Família 2026")
        clicar(R.string.grupo_novo_criar)
        esperarTexto(R.string.grupo_vazio_titulo)
        nomes.forEach { nome ->
            digitar(nome)
            compose.onNodeWithContentDescription(texto(R.string.grupo_campo_adicionar)).performClick()
        }
        compose.waitUntil(ESPERA_MS) { existe(nomes.last()) }
        clicar(R.string.grupo_sortear)
        esperarTexto(R.string.grupo_sortear_titulo)
        compose.onNode(hasText(texto(R.string.grupo_sortear)) and hasAnyAncestor(isDialog())).performClick()
        esperarTexto(R.string.revelacao_passagem_titulo)
    }

    /** Quem pegou o celular toca no nome e confirma "Sou eu": o passo "Crie um PIN" está na tela. */
    private fun irAoPassoDoPin(nome: String) {
        compose.onNodeWithText(nome).performScrollTo().performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_titulo)
        // Com o teclado de números aberto (o campo toma o foco sozinho) o campo e as duas saídas seguem à vista.
        compose.waitUntil(ESPERA_MS) { runCatching { compose.onNode(campoDoPin).assertIsDisplayed() }.isSuccess }
        esperarTexto(R.string.revelacao_pin_revelar)
        esperarTexto(R.string.revelacao_pin_pular)
    }

    /** Cria o [PIN] no passo 2, revela sem raspar e devolve o nome que o cartão mostrou. */
    private fun criarPinERevelar(nome: String): String {
        irAoPassoDoPin(nome)
        digitarPin(PIN)
        esperarTexto(R.string.revelacao_pin_apoio_pronto)
        clicarQuandoParado(R.string.revelacao_pin_revelar)
        esperarTexto(R.string.ds_raspadinha_revelar_sem_raspar)
        clicar(R.string.ds_raspadinha_revelar_sem_raspar)
        esperarTextoDoHash(R.string.revelacao_vez_esconder)
        return nomeNoCartao()
    }

    /** "Pular" o PIN, revela sem raspar e devolve o nome do cartão. */
    private fun pularERevelar(nome: String): String {
        irAoPassoDoPin(nome)
        clicarQuandoParado(R.string.revelacao_pin_pular)
        esperarTexto(R.string.ds_raspadinha_revelar_sem_raspar)
        clicar(R.string.ds_raspadinha_revelar_sem_raspar)
        esperarTexto(R.string.revelacao_vez_esconder)
        return nomeNoCartao()
    }

    private fun abrirReverPelaPassagem(nome: String) {
        compose.onNodeWithContentDescription(texto(R.string.revelacao_item_revelou_com_pin, nome))
            .performScrollTo().performClick()
        esperarTexto(R.string.rever_titulo)
    }

    private fun abrirReverPeloGrupo(nome: String) {
        compose.onNodeWithContentDescription(texto(R.string.grupo_item_revelou_com_pin, nome))
            .performScrollTo().performClick()
        esperarTexto(R.string.rever_titulo)
    }

    /** Digita um PIN errado no Rever e espera o "PIN incorreto. Faltam N tentativas." (ou o bloqueio). */
    private fun errarNoRever(pin: String, restantes: Int) {
        digitarPin(pin)
        esperarTextoDoHash(plural(R.plurals.rever_incorreto, restantes))
    }

    // --- o relógio de parede e o processo ---

    private fun executarNoShell(comando: String) {
        val saida = instrumentacao.uiAutomation.executeShellCommand(comando)
        ParcelFileDescriptor.AutoCloseInputStream(saida).use { it.readBytes() }
    }

    /** Move a hora do aparelho em [deslocamentoMs]. Quem chama devolve a hora no `finally`. */
    private fun moverRelogioDeParede(deslocamentoMs: Long) {
        val antes = System.currentTimeMillis()
        executarNoShell("cmd alarm set-time ${antes + deslocamentoMs}")
        val movido = System.currentTimeMillis() - antes
        assertTrue("o relógio de parede devia ter andado $deslocamentoMs ms e andou $movido", movido * deslocamentoMs > 0)
    }

    /** Sai do Rever sem acertar, volta a ele pela Passagem e confere que o bloqueio com a mesma espera continua. */
    private fun reabrirReverBloqueado(motivo: String) {
        voltar()
        esperarTexto(R.string.revelacao_passagem_titulo)
        abrirReverPelaPassagem("Ana")
        esperarTexto(R.string.rever_bloqueado, "0:30")
        compose.onNode(campoDoPin).assertIsNotEnabled()
        assertTrue("$motivo: o Rever bloqueado segue com FLAG_SECURE", janelaSegura())
    }

    // --- o fluxo ---

    @Test
    fun criar_pin_revelar_rever_certo_e_tres_erros_bloqueiam_sem_o_relogio_nem_o_processo_desbloquearem() {
        abrir()
        criarGrupoSorteado(listOf("Ana", "Beto", "Carla Souza"))

        // Ana cria o PIN na vez e revela; Beto pula e revela sem PIN.
        val tirou = criarPinERevelar("Ana")
        esperarTexto(R.string.revelacao_vez_decore_com_pin)
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_passagem_titulo)
        esperarTexto("1 de 3 revelaram")
        pularERevelar("Beto")
        esperarTexto(R.string.revelacao_vez_decore)
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_passagem_titulo)
        esperarTexto("2 de 3 revelaram")

        // Só quem tem PIN tem item tocável na Passagem.
        esperarTexto(R.string.revelacao_item_apoio_rever)
        compose.onNodeWithContentDescription(texto(R.string.revelacao_item_revelou_com_pin, "Ana")).assertHasClickAction()
        compose.onNodeWithContentDescription(texto(R.string.revelacao_item_revelou, "Beto")).assertHasNoClickAction()

        // PIN certo: o nome volta, sem película, e a contagem não muda.
        abrirReverPelaPassagem("Ana")
        digitarPin(PIN)
        esperarTextoDoHash(R.string.revelacao_vez_esconder)
        assertEquals("o Rever mostra o mesmo nome da vez", tirou, nomeNoCartao())
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_passagem_titulo)
        esperarTexto("2 de 3 revelaram")
        assertFalse("o nome não fica na Passagem", cartaoNaTela())
        compose.onNodeWithContentDescription(texto(R.string.revelacao_item_revelou_com_pin, "Ana")).assertIsDisplayed()

        // Três erros seguidos bloqueiam por 30 s, contados na tela com o tempo do domínio.
        abrirReverPelaPassagem("Ana")
        errarNoRever("1357", restantes = 2)
        errarNoRever("8642", restantes = 1)
        digitarPin("9753")
        esperarTextoDoHash(R.string.rever_bloqueado, "0:30")
        compose.onNode(campoDoPin).assertIsNotEnabled()
        assertFalse("bloqueado, o nome não aparece", cartaoNaTela())

        // Sair e voltar, mexer na hora do aparelho (±1 dia) e matar o processo: o bloqueio continua.
        reabrirReverBloqueado("ao reabrir")
        val horaDoAparelho = System.currentTimeMillis()
        val monotonicoAntes = SystemClock.elapsedRealtime()
        try {
            moverRelogioDeParede(DIA_MS)
            reabrirReverBloqueado("com o relógio de parede um dia à frente")
            moverRelogioDeParede(-2 * DIA_MS)
            reabrirReverBloqueado("com o relógio de parede um dia atrás")
        } finally {
            executarNoShell("cmd alarm set-time ${horaDoAparelho + SystemClock.elapsedRealtime() - monotonicoAntes}")
        }
        cena.close()
        aplicacao.simularProcessoMorto()
        abrir()
        esperarTexto(R.string.revelacao_passagem_titulo)
        abrirReverPelaPassagem("Ana")
        esperarTexto(R.string.rever_bloqueado, "0:30")
        compose.onNode(campoDoPin).assertIsNotEnabled()

        // A espera acaba só quando o relógio monotônico anda: "Pode tentar de novo.".
        aplicacao.relogio.avancar(ESPERA_DO_BLOQUEIO_MS)
        esperarTexto(R.string.rever_pode_tentar)
        assertFalse("depois da espera o nome ainda não voltou", cartaoNaTela())

        // O Rever aberto pelo Grupo volta ao Grupo: Passagem → Grupo, rever certo, "Esconder e passar".
        voltar()
        esperarTexto(R.string.revelacao_passagem_titulo)
        voltar()
        esperarTexto(R.string.grupo_continuar_passagem)
        abrirReverPeloGrupo("Ana")
        digitarPin(PIN)
        esperarTextoDoHash(R.string.revelacao_vez_esconder)
        assertEquals(tirou, nomeNoCartao())
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.grupo_continuar_passagem)
        assertFalse("o Grupo não guarda o nome", cartaoNaTela())
    }

    // --- FLAG_SECURE ---

    @Test
    fun flag_secure_no_passo_do_pin_na_raspadinha_no_cartao_e_em_todo_o_rever() {
        abrir()
        criarGrupoSorteado(listOf("Ana", "Beto", "Carla Souza"))
        assertFalse("Passagem sem FLAG_SECURE", janelaSegura())

        // A identidade ainda não tem segredo; o passo do PIN já protege a janela.
        compose.onNodeWithText("Ana").performScrollTo().performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        assertFalse("identidade sem FLAG_SECURE", janelaSegura())
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_titulo)
        esperarJanela(segura = true, motivo = "o passo do PIN com FLAG_SECURE")

        // De volta à identidade com um PIN digitado: a flag só cai depois de o campo sair da composição.
        digitarPin("24")
        compose.mainClock.autoAdvance = false
        compose.onNodeWithContentDescription(texto(R.string.revelacao_pin_voltar)).performClick()
        var caiuComOPinNaTela = false
        compose.waitUntil(ESPERA_MS) {
            compose.mainClock.advanceTimeByFrame()
            val segura = janelaSegura()
            if (pinNaComposicao() && !segura) caiuComOPinNaTela = true
            !segura
        }
        compose.mainClock.autoAdvance = true
        assertFalse("a flag caiu com o PIN ainda na composição", caiuComOPinNaTela)
        assertFalse("o PIN saiu da composição", pinNaComposicao())
        esperarTexto(R.string.revelacao_confirmar_revelar)

        // Passo do PIN de novo, raspadinha e cartão: tudo protegido.
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_titulo)
        digitarPin(PIN)
        esperarTexto(R.string.revelacao_pin_apoio_pronto)
        clicarQuandoParado(R.string.revelacao_pin_revelar)
        esperarTexto(R.string.ds_raspadinha_revelar_sem_raspar)
        assertTrue("raspadinha com FLAG_SECURE", janelaSegura())
        clicar(R.string.ds_raspadinha_revelar_sem_raspar)
        esperarTextoDoHash(R.string.revelacao_vez_esconder)
        assertTrue("cartão revelado com FLAG_SECURE", janelaSegura())
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_passagem_titulo)
        esperarJanela(segura = false, motivo = "Passagem sem FLAG_SECURE")

        // O Rever inteiro: digitando, conferindo, errado, bloqueado, fim da espera e revisto.
        abrirReverPelaPassagem("Ana")
        assertTrue("Rever digitando com FLAG_SECURE", janelaSegura())
        digitarPin("1357")
        esperarTextoDoHash(R.string.rever_conferindo)
        assertTrue("Rever conferindo com FLAG_SECURE", janelaSegura())
        esperarTextoDoHash(plural(R.plurals.rever_incorreto, 2))
        assertTrue("Rever errado com FLAG_SECURE", janelaSegura())
        errarNoRever("8642", restantes = 1)
        digitarPin("9753")
        esperarTextoDoHash(R.string.rever_bloqueado, "0:30")
        assertTrue("Rever bloqueado com FLAG_SECURE", janelaSegura())
        aplicacao.relogio.avancar(ESPERA_DO_BLOQUEIO_MS)
        esperarTexto(R.string.rever_pode_tentar)
        assertTrue("Rever depois da espera com FLAG_SECURE", janelaSegura())
        digitarPin(PIN)
        esperarTextoDoHash(R.string.revelacao_vez_esconder)
        assertTrue("Rever revisto com FLAG_SECURE", janelaSegura())
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_passagem_titulo)
        esperarJanela(segura = false, motivo = "de volta à Passagem sem FLAG_SECURE")

        // Grupo e Fim: sem proteção.
        voltar()
        esperarTexto(R.string.grupo_continuar_passagem)
        esperarJanela(segura = false, motivo = "Grupo sem FLAG_SECURE")
        clicar(R.string.grupo_continuar_passagem)
        esperarTexto(R.string.revelacao_passagem_titulo)
        pularERevelar("Beto")
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_passagem_titulo)
        pularERevelar("Carla Souza")
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_fim_titulo)
        esperarTexto(R.string.revelacao_fim_nota_pin)
        esperarJanela(segura = false, motivo = "Fim sem FLAG_SECURE")
    }

    // --- o hash no aparelho ---

    @Test
    fun medicao_do_hash_do_pin_no_aparelho_registra_os_segundos_e_so_falha_acima_de_15_s() = runBlocking {
        val hasher = HasherDePinPbkdf2()
        val pin = checkNotNull(Pin.de(PIN))
        val criacoes = mutableListOf<Long>()
        val conferencias = mutableListOf<Long>()
        repeat(2) {
            val inicio = SystemClock.elapsedRealtime()
            val credencial = hasher.criar(pin)
            criacoes += SystemClock.elapsedRealtime() - inicio
            val inicioDaConferencia = SystemClock.elapsedRealtime()
            assertTrue("o PIN certo confere", hasher.confere(pin, credencial))
            conferencias += SystemClock.elapsedRealtime() - inicioDaConferencia
        }
        val relatorio = "criar_ms=$criacoes conferir_ms=$conferencias iteracoes=${HasherDePinPbkdf2.ITERACOES_PADRAO}"
        Log.i("PIN_HASH", relatorio)
        instrumentacao.sendStatus(0, Bundle().apply { putString("PIN_HASH", relatorio) })
        val maximo = (criacoes + conferencias).max()
        assertTrue("o hash do PIN travou o aparelho: $relatorio", maximo <= LIMITE_DA_MEDICAO_MS)
    }

    // --- a captura de tela ---

    /** Não sobrou nada claro no miolo da captura: o sistema pintou de preto a janela segura. */
    private fun capturaPreta(): Boolean {
        val captura: Bitmap = instrumentacao.uiAutomation.takeScreenshot() ?: return false
        try {
            val inicioY = captura.height / 5
            val fimY = captura.height * 4 / 5
            for (y in inicioY until fimY step PASSO_DA_AMOSTRA) {
                for (x in 0 until captura.width step PASSO_DA_AMOSTRA) {
                    val cor = captura.getPixel(x, y)
                    val claridade = (cor shr 16 and 0xFF) + (cor shr 8 and 0xFF) + (cor and 0xFF)
                    if (claridade > LIMITE_DE_PRETO) return false
                }
            }
            return true
        } finally {
            captura.recycle()
        }
    }

    @Test
    fun a_captura_de_tela_sai_preta_no_passo_do_pin_na_raspadinha_e_no_rever_e_nao_na_passagem() {
        abrir()
        criarGrupoSorteado(listOf("Ana", "Beto", "Carla Souza"))
        compose.waitUntil(ESPERA_MS) { !capturaPreta() }

        irAoPassoDoPin("Ana")
        compose.waitUntil(ESPERA_MS) { capturaPreta() }
        digitarPin(PIN)
        esperarTexto(R.string.revelacao_pin_apoio_pronto)
        clicarQuandoParado(R.string.revelacao_pin_revelar)
        esperarTexto(R.string.ds_raspadinha_revelar_sem_raspar)
        compose.waitUntil(ESPERA_MS) { capturaPreta() }
        clicar(R.string.ds_raspadinha_revelar_sem_raspar)
        esperarTextoDoHash(R.string.revelacao_vez_esconder)
        compose.waitUntil(ESPERA_MS) { capturaPreta() }
        clicar(R.string.revelacao_vez_esconder)
        esperarTexto(R.string.revelacao_passagem_titulo)
        compose.waitUntil(ESPERA_MS) { !capturaPreta() }

        abrirReverPelaPassagem("Ana")
        compose.waitUntil(ESPERA_MS) { capturaPreta() }
        voltar()
        esperarTexto(R.string.revelacao_passagem_titulo)
        compose.waitUntil(ESPERA_MS) { !capturaPreta() }
        voltar()
        esperarTexto(R.string.grupo_continuar_passagem)
        compose.waitUntil(ESPERA_MS) { !capturaPreta() }
    }

    private companion object {
        const val PASSO_DA_AMOSTRA = 8
    }
}
