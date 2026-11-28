package com.cdi.amigooculto.navigation

import android.os.Bundle
import android.os.Looper
import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import androidx.test.platform.app.InstrumentationRegistry
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.revelacao.navigation.RevelacaoRotas
import com.cdi.amigooculto.testsupport.containerDeTeste
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val SENTINELA = "Beto Souza"
private const val ESPERA_MS = 10_000L

/**
 * O sigilo da vez com o app inteiro (ADR-7, ADR-14; T4, T7): depois de revelar, o estado que o Android salva e os
 * argumentos de rota só têm ids, e sair do primeiro plano (`moveToState(CREATED)`) tira o nome da composição e leva à
 * Passagem com o aviso exato da tela 13. Ana (p1) tirou o sentinela "Beto Souza" (p2).
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class SigiloDaVezNoAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navController: NavHostController
    private val container: AppContainer = containerDeTeste()

    private fun texto(@StringRes id: Int, vararg argumentos: Any): String = compose.activity.getString(id, *argumentos)

    /** Quem tocou em "Pular" não tem PIN: o aviso da tela 13 termina com "só refazendo o sorteio". */
    private fun avisoDeDepoisSemPin(nome: String): String =
        texto(R.string.revelacao_aviso_depois, nome) + " " + texto(R.string.revelacao_aviso_depois_sem_pin)

    private fun semear() {
        val gente = participantes("Ana", SENTINELA, "Carla Souza")
        runBlocking {
            val grupo = grupoCompleto(id = "g1", participantes = gente, sorteio = sorteioDeTeste(gente))
            container.grupo.repositorio.criar(grupo)
        }
    }

    private fun abrir() {
        semear()
        compose.setContent {
            navController = rememberNavController()
            AmigoOcultoTheme { AppNavHost(container, navController = navController) }
        }
        compose.waitForIdle()
    }

    /** O Looper principal é esvaziado a cada tentativa: a volta das gravações do escopo da aplicação roda nele. */
    private fun esperar(condicao: () -> Boolean) = compose.waitUntil(ESPERA_MS) {
        shadowOf(Looper.getMainLooper()).idle()
        condicao()
    }

    private fun esperarTexto(texto: String) = esperar {
        compose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()
    }

    private fun clicar(texto: String) {
        compose.onNodeWithText(texto).performClick()
        compose.waitForIdle()
    }

    private fun entrarNaRaspadinha() {
        clicar("Ana")
        esperarTexto(texto(R.string.revelacao_confirmar_revelar))
        clicar(texto(R.string.revelacao_confirmar_revelar))
        esperarTexto(texto(R.string.revelacao_pin_pular))
        clicar(texto(R.string.revelacao_pin_pular))
        esperarTexto(texto(R.string.ds_raspadinha_revelar_sem_raspar))
    }

    private fun revelarComoAna() {
        entrarNaRaspadinha()
        clicar(texto(R.string.ds_raspadinha_revelar_sem_raspar))
        esperarTexto(SENTINELA)
    }

    private fun sinalDaVez() = runBlocking { container.grupo.repositorio.observar("g1").first() }
        ?.let { (it.situacao as? Situacao.Sorteado)?.vezEmAndamento }

    /**
     * O nome sorteado não está na composição. Ele é também o nome de uma pessoa do grupo, que a Passagem lista
     * (público),
     * então a prova é dupla: nenhum "Você tirou" (o cartão) e o nome no máximo uma vez (o item da lista).
     */
    private fun semONome() {
        compose.onAllNodesWithText("Você tirou", substring = true, useUnmergedTree = true).assertCountEquals(0)
        val vezes = compose.onAllNodesWithText(SENTINELA, substring = true, useUnmergedTree = true)
            .fetchSemanticsNodes().size
        assertTrue("o nome aparece $vezes vezes (só o item da lista é permitido)", vezes <= 1)
    }

    private fun bytesDe(bundle: Bundle): ByteArray {
        val parcel = Parcel.obtain()
        try {
            parcel.writeBundle(bundle)
            return parcel.marshall()
        } finally {
            parcel.recycle()
        }
    }

    private fun ByteArray.contem(trecho: ByteArray): Boolean =
        (0..size - trecho.size).any { inicio -> trecho.indices.all { this[inicio + it] == trecho[it] } }

    private fun assertSemOSentinela(bytes: ByteArray, onde: String) {
        assertFalse("$onde guarda o nome em UTF-8", bytes.contem(SENTINELA.toByteArray(Charsets.UTF_8)))
        assertFalse("$onde guarda o nome em UTF-16", bytes.contem(SENTINELA.toByteArray(Charsets.UTF_16LE)))
        assertFalse("$onde guarda o nome em UTF-16 (BE)", bytes.contem(SENTINELA.toByteArray(Charsets.UTF_16BE)))
    }

    @Test
    fun estado_salvo_nao_contem_o_nome() {
        abrir()
        revelarComoAna()

        val salvo = Bundle()
        compose.runOnUiThread {
            InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(compose.activity, salvo)
        }
        val daActivity = bytesDe(salvo)
        assertTrue(
            "o estado salvo existe e guarda a navegação (a prova não é vazia)",
            daActivity.contem("grupoId".toByteArray(Charsets.UTF_16LE)) ||
                daActivity.contem("grupoId".toByteArray(Charsets.UTF_8)),
        )
        assertSemOSentinela(daActivity, "o estado da Activity")

        val daNavegacao = checkNotNull(navController.saveState()) { "o NavController não salvou nada" }
        assertSemOSentinela(bytesDe(daNavegacao), "o estado do NavController")
    }

    @Test
    fun argumentos_de_rota_so_tem_ids() {
        abrir()
        revelarComoAna()

        val entrada = checkNotNull(navController.currentBackStackEntry)
        val rota = entrada.toRoute<RevelacaoRotas.Vez>()
        assertEquals(RevelacaoRotas.Vez("g1", "p1"), rota)
        val argumentos = checkNotNull(entrada.arguments)
        // O Navigation guarda também o molde do deep link ("{grupoId}", nunca um valor); o resto é só id.
        val chaves = argumentos.keySet().filterNot { it.startsWith("android-support-nav:") }.toSet()
        assertEquals(setOf("grupoId", "participanteId"), chaves)
        assertEquals("g1", argumentos.getString("grupoId"))
        assertEquals("p1", argumentos.getString("participanteId"))
        navController.currentBackStack.value.forEach { passo ->
            val rotaDoPasso = passo.destination.route.orEmpty()
            assertFalse("a rota $rotaDoPasso tem o nome", rotaDoPasso.contains(SENTINELA))
            assertSemOSentinela(bytesDe(passo.arguments ?: Bundle()), "os argumentos de ${passo.destination.route}")
        }
    }

    @Test
    fun home_depois_do_primeiro_toque_tira_o_nome_e_a_passagem_avisa_que_conta_como_revelado() {
        abrir()
        revelarComoAna()

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        // Parada, a janela não tem hierarquia de composição para consultar: a pilha já está sem a Vez.
        esperar { !navController.currentBackStack.value.any { it.destination.route.orEmpty().contains("Vez") } }
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        semONome()
        esperarTexto(texto(R.string.revelacao_passagem_titulo))
        esperarTexto(avisoDeDepoisSemPin("Ana"))
        compose.onAllNodesWithText("1 de 3 revelaram").assertCountEquals(1)
        assertTrue("de volta à Passagem", navController.currentDestination!!.hasRoute<RevelacaoRotas.Passagem>())
    }

    @Test
    fun home_antes_do_primeiro_toque_volta_a_passagem_sem_revelar_e_avisa_que_a_pessoa_segue_pendente() {
        abrir()
        entrarNaRaspadinha()
        esperar { sinalDaVez() != null }

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        esperar { !navController.currentBackStack.value.any { it.destination.route.orEmpty().contains("Vez") } }
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()

        semONome()
        esperarTexto(texto(R.string.revelacao_aviso_antes, "Ana"))
        compose.onAllNodesWithText("0 de 3 revelaram").assertCountEquals(1)
    }

    @Test
    fun entendi_apaga_o_aviso_para_sempre() {
        abrir()
        revelarComoAna()
        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        esperar { !navController.currentBackStack.value.any { it.destination.route.orEmpty().contains("Vez") } }
        compose.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        compose.waitForIdle()
        esperarTexto(avisoDeDepoisSemPin("Ana"))

        clicar(texto(R.string.revelacao_aviso_entendi))
        compose.onAllNodesWithText(avisoDeDepoisSemPin("Ana")).assertCountEquals(0)
        esperar { sinalDaVez() == null }
    }
}
