package com.cdi.amigooculto

import android.os.Bundle
import android.os.Parcel
import android.os.SystemClock
import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.lifecycle.Lifecycle
import androidx.test.core.app.ActivityScenario
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

private const val ESPERA_MS = 15_000L
private const val PARADO_POR_MS = 500L

/**
 * O fluxo de saída da W1 de ponta a ponta (ADR-11, bloco D7): a `MainActivity` real, com a `AmigoOcultoTestApplication`
 * (documento em memória, hermético), cria o grupo "Família 2026", sorteia e passa o celular até "Todos revelaram!".
 * Quatro testes (o orçamento da wave: 1 fluxo + 3 telas): o fluxo, a Passagem com o aviso de revelação
 * interrompida, a Vez (a demo "tentar trapacear" e a `FLAG_SECURE`) e o Fim. Falhas e bordas ficam no tier unitário.
 * Reafirma o que o antigo `EsqueletoNavegacaoTest` provava: a `FLAG_SECURE` só na vez e a ida e volta ao início,
 * agora com as telas reais.
 */
class RevelacaoFluxoTest {
    @get:Rule(order = 0)
    val containerLimpo = ContainerLimpoRule()

    @get:Rule(order = 1)
    val compose = createEmptyComposeRule()

    private lateinit var cena: ActivityScenario<MainActivity>

    @After
    fun fechar() {
        if (::cena.isInitialized) cena.close()
    }

    // --- ajudantes ---

    private fun texto(@StringRes id: Int, vararg argumentos: Any): String =
        InstrumentationRegistry.getInstrumentation().targetContext.getString(id, *argumentos)

    private fun abrir() {
        cena = ActivityScenario.launch(MainActivity::class.java)
    }

    private fun janelaSegura(): Boolean {
        var segura = false
        cena.onActivity { segura = it.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0 }
        return segura
    }

    private fun existe(texto: String, parcial: Boolean = false): Boolean =
        compose.onAllNodes(hasText(texto, substring = parcial)).fetchSemanticsNodes().isNotEmpty()

    /** O texto existe e está na tela: o nó entra na árvore antes de a transição da tela terminar de o trazer à vista. */
    private fun exibido(texto: String): Boolean =
        existe(texto) && runCatching { compose.onNodeWithText(texto).assertIsDisplayed() }.isSuccess

    private fun esperarTexto(texto: String) {
        compose.waitUntil(ESPERA_MS) { exibido(texto) }
        compose.onNodeWithText(texto).assertIsDisplayed()
    }

    private fun esperarTexto(@StringRes id: Int, vararg argumentos: Any) = esperarTexto(texto(id, *argumentos))

    private fun esperarSumir(texto: String) = compose.waitUntil(ESPERA_MS) { !existe(texto) }

    /** O banner da tela 13 depois do 1º toque de quem pulou o PIN: o texto da W1 mais a variante sem PIN. */
    private fun avisoDepois(nome: String): String =
        texto(R.string.revelacao_aviso_depois, nome) + " " + texto(R.string.revelacao_aviso_depois_sem_pin)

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

    /** Digita no primeiro campo de texto da tela: o Nome (Novo grupo tem também Local e Valor) ou o do participante. */
    private fun digitar(nome: String) {
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(nome)
    }

    private fun voltar() = cena.onActivity { it.onBackPressedDispatcher.onBackPressed() }

    private fun irParaOSegundoPlanoEVoltar() {
        cena.moveToState(Lifecycle.State.CREATED)
        cena.moveToState(Lifecycle.State.RESUMED)
    }

    /** Primeira vez → "Família 2026" com [nomes] → sorteia (confirmando o diálogo) → chega à Passagem. */
    private fun criarGrupoSorteado(nomes: List<String>) {
        esperarTexto(R.string.grupo_inicio_criar)
        clicar(R.string.grupo_inicio_criar)
        esperarTexto(R.string.grupo_novo_motivo)
        digitar("Família 2026")
        clicar(R.string.grupo_novo_criar)
        esperarTexto(R.string.grupo_vazio_titulo)
        assertFalse("Grupo sem FLAG_SECURE", janelaSegura())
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

    /** Quem pegou o celular toca no próprio nome e confirma: a raspadinha está na tela, ainda sem nada gravado. */
    private fun entrarNaRaspadinhaComo(nome: String) {
        compose.onNodeWithText(nome).performScrollTo().performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_pular)
        clicarQuandoParado(R.string.revelacao_pin_pular)
        esperarTexto(R.string.ds_raspadinha_revelar_sem_raspar)
    }

    /** "Revelar sem raspar": grava e mostra o nome. Devolve o nome sorteado que o cartão mostrou. */
    private fun revelarSemRaspar(): String {
        clicar(R.string.ds_raspadinha_revelar_sem_raspar)
        esperarTexto(R.string.revelacao_vez_esconder)
        return nomeNoCartao()
    }

    private fun nomeNoCartao(): String {
        compose.waitUntil(ESPERA_MS) { existe(texto(R.string.revelacao_vez_voce_tirou), parcial = true) }
        val textos = compose.onNode(hasText(texto(R.string.revelacao_vez_voce_tirou), substring = true))
            .fetchSemanticsNode().config[SemanticsProperties.Text].map { it.text }
        return textos.last().also { assertTrue("o cartão mostra o nome, não só o título: $textos", it != textos.first()) }
    }

    /** T4: o estado que o Android guarda ao parar não leva o nome, em UTF-8 nem em UTF-16. Deixa a Activity em CREATED. */
    private fun assertEstadoSalvoSemONome(nome: String) {
        val estado = Bundle()
        cena.onActivity { InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(it, estado) }
        val parcel = Parcel.obtain()
        val bytes = try {
            parcel.writeBundle(estado)
            parcel.marshall()
        } finally {
            parcel.recycle()
        }
        assertTrue("o estado salvo existe", bytes.isNotEmpty())
        listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE).forEach { codificacao ->
            val procurado = nome.toByteArray(codificacao)
            val achou = (0..bytes.size - procurado.size).any { inicio ->
                procurado.indices.all { bytes[inicio + it] == procurado[it] }
            }
            assertFalse("o estado salvo guarda o nome em $codificacao", achou)
        }
    }

    private fun cartaoNaTela() = existe(texto(R.string.revelacao_vez_voce_tirou), parcial = true)

    private fun revelarEEsconderComo(nome: String) {
        entrarNaRaspadinhaComo(nome)
        revelarSemRaspar()
        clicar(R.string.revelacao_vez_esconder)
    }

    // --- o fluxo ---

    @Test
    fun percorre_do_sorteio_ao_fim_e_concluir_volta_a_meus_grupos() {
        abrir()
        val gente = listOf("Ana", "Beto", "Carla Souza", "Davi", "Elisa")
        criarGrupoSorteado(gente)
        esperarTexto(R.string.revelacao_passagem_kicker_primeira, "Família 2026")
        esperarTexto("0 de 5 revelaram")
        assertFalse("Passagem sem FLAG_SECURE", janelaSegura())

        gente.forEachIndexed { indice, nome ->
            revelarEEsconderComo(nome)
            if (indice < gente.lastIndex) {
                esperarTexto(R.string.revelacao_passagem_titulo)
                esperarTexto("${indice + 1} de 5 revelaram")
            }
        }
        esperarTexto(R.string.revelacao_fim_titulo)
        esperarTexto("5 de 5")
        clicar(R.string.revelacao_fim_concluir)
        esperarTexto(R.string.grupo_inicio_novo)
        assertFalse("de volta a Meus grupos sem FLAG_SECURE", janelaSegura())
        assertFalse("nenhum nome sobrou na tela", cartaoNaTela())
    }

    // --- Passagem: revelação interrompida (tela 13) ---

    @Test
    fun passagem_avisa_quando_a_revelacao_foi_interrompida_antes_e_depois_do_primeiro_toque() {
        abrir()
        criarGrupoSorteado(listOf("Ana", "Beto", "Carla Souza"))

        entrarNaRaspadinhaComo("Ana")
        irParaOSegundoPlanoEVoltar()
        esperarTexto(R.string.revelacao_aviso_antes, "Ana")
        compose.onNodeWithContentDescription(texto(R.string.revelacao_item_pendente, "Ana")).assertIsDisplayed()
        esperarTexto("0 de 3 revelaram")
        clicar(R.string.revelacao_aviso_entendi)
        esperarSumir(texto(R.string.revelacao_aviso_antes, "Ana"))

        entrarNaRaspadinhaComo("Beto")
        revelarSemRaspar()
        irParaOSegundoPlanoEVoltar()
        esperarTexto(avisoDepois("Beto"))
        compose.onNodeWithContentDescription(texto(R.string.revelacao_item_revelou, "Beto")).assertIsDisplayed()
        esperarTexto("1 de 3 revelaram")
        assertFalse("o nome sorteado não volta na Passagem", cartaoNaTela())

        // Reabrir do zero (S9): a Passagem é a etapa atual e o aviso, que não foi dispensado, está lá.
        cena.close()
        abrir()
        esperarTexto(R.string.revelacao_passagem_titulo)
        esperarTexto(avisoDepois("Beto"))
        clicar(R.string.revelacao_aviso_entendi)
        esperarSumir(avisoDepois("Beto"))
    }

    // --- Vez: FLAG_SECURE e a demo "tentar trapacear" ---

    @Test
    fun flag_secure_so_na_revelacao_e_o_nome_nunca_reaparece_ao_tentar_trapacear() {
        abrir()
        criarGrupoSorteado(listOf("Ana Lima", "Beto Souza", "Carla Souza", "Davi Nunes", "Elisa Prado"))
        assertFalse("Passagem sem FLAG_SECURE", janelaSegura())

        // Ana: a Confirmação ainda não tem segredo; da raspadinha em diante a janela é protegida.
        compose.onNodeWithText("Ana Lima").performScrollTo().performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        assertFalse("Confirmando sem FLAG_SECURE", janelaSegura())
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_pular)
        clicarQuandoParado(R.string.revelacao_pin_pular)
        esperarTexto(R.string.ds_raspadinha_revelar_sem_raspar)
        assertTrue("raspadinha em repouso com FLAG_SECURE", janelaSegura())
        assertFalse("antes do 1º toque o nome nem existe", cartaoNaTela())
        revelarSemRaspar()
        assertTrue("revelado com FLAG_SECURE", janelaSegura())

        // "Esconder e passar": a flag só cai depois de o nome sair da composição.
        compose.mainClock.autoAdvance = false
        clicar(R.string.revelacao_vez_esconder)
        compose.mainClock.advanceTimeByFrame()
        assertFalse("no primeiro quadro seguinte o nome já saiu da composição", cartaoNaTela())
        assertTrue("a flag ainda segura a janela enquanto a tela sai", janelaSegura())
        compose.waitUntil(ESPERA_MS) {
            compose.mainClock.advanceTimeByFrame()
            !janelaSegura()
        }
        compose.mainClock.autoAdvance = true
        esperarTexto(R.string.revelacao_passagem_titulo)
        assertFalse("o nome não voltou", cartaoNaTela())

        // Beto: Voltar do sistema com o nome à mostra esconde e volta à Passagem, nunca à Vez.
        entrarNaRaspadinhaComo("Beto Souza")
        revelarSemRaspar()
        voltar()
        esperarTexto(R.string.revelacao_passagem_titulo)
        assertFalse("Voltar não devolve o nome", cartaoNaTela())
        assertFalse("de volta à Passagem sem FLAG_SECURE", janelaSegura())

        // Carla: girar mantém o nome sem pedir novo toque; Home esconde e a Passagem avisa.
        entrarNaRaspadinhaComo("Carla Souza")
        val tirou = revelarSemRaspar()
        cena.recreate()
        // A nova Activity só compõe no primeiro quadro depois de retomada: espera o nome e a proteção juntos.
        compose.waitUntil(ESPERA_MS) { cartaoNaTela() }
        assertEquals("girar a tela mantém o mesmo nome", tirou, nomeNoCartao())
        assertTrue("girada, a janela segue protegida", janelaSegura())
        irParaOSegundoPlanoEVoltar()
        esperarTexto(avisoDepois("Carla Souza"))
        assertFalse("Home não devolve o nome", cartaoNaTela())

        // O histórico: Voltar pela pilha nunca chega a uma Vez, e reabrir do zero cai na Passagem.
        voltar()
        esperarTexto(R.string.grupo_continuar_passagem)
        assertFalse("Grupo sem FLAG_SECURE", janelaSegura())
        assertFalse("o histórico não devolve o nome", cartaoNaTela())
        cena.close()
        abrir()
        esperarTexto(R.string.revelacao_passagem_titulo)
        assertFalse("reaberto, o nome não volta", cartaoNaTela())
        assertFalse("reaberto, a Passagem sem FLAG_SECURE", janelaSegura())
        esperarTexto("3 de 5 revelaram")

        // Por último, porque guardar o estado leva a Activity a CREATED (o que o sistema faz ao parar): com o nome à
        // mostra, o que o Android salva não pode conter o nome, em UTF-8 nem em UTF-16 (T4).
        entrarNaRaspadinhaComo("Davi Nunes")
        assertEstadoSalvoSemONome(revelarSemRaspar())
    }

    // --- Fim ---

    @Test
    fun fim_diz_todos_revelaram_sem_listar_pares_e_voltar_leva_a_meus_grupos() {
        abrir()
        val gente = listOf("Ana", "Beto", "Carla Souza")
        criarGrupoSorteado(gente)
        gente.forEach { revelarEEsconderComo(it) }

        esperarTexto(R.string.revelacao_fim_titulo)
        esperarTexto("3 de 3")
        esperarTexto(R.string.revelacao_fim_apoio)
        compose.onNodeWithText(texto(R.string.revelacao_fim_concluir)).assertIsDisplayed()
        assertFalse("o Fim não lista quem tirou quem", cartaoNaTela())
        compose.waitUntil(ESPERA_MS) { !janelaSegura() }
        assertFalse("Fim sem FLAG_SECURE", janelaSegura())

        voltar()
        esperarTexto(R.string.grupo_inicio_novo)

        // Um grupo concluído abre em Meus grupos (S9), nunca na Vez.
        cena.close()
        abrir()
        esperarTexto(R.string.grupo_inicio_novo)
        assertFalse(cartaoNaTela())
    }
}
