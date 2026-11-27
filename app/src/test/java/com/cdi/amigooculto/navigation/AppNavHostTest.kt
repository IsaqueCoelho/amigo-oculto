package com.cdi.amigooculto.navigation

import android.content.Intent
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.rememberNavController
import androidx.navigation.createGraph
import androidx.navigation.toRoute
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.feature.grupo.navigation.GrupoRotas
import com.cdi.amigooculto.feature.grupo.navigation.grupoGraph
import com.cdi.amigooculto.feature.revelacao.navigation.RevelacaoRotas
import com.cdi.amigooculto.feature.revelacao.navigation.revelacaoGraph
import com.cdi.amigooculto.testsupport.containerDeTeste
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf

/** O esqueleto navega Inicio → NovoGrupo → Participantes → Passagem → Vez → Fim → Inicio por callbacks (ADR-8). */
@RunWith(RobolectricTestRunner::class)
class AppNavHostTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navController: NavHostController

    private val janelaSegura: Boolean
        get() = compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    private fun abrir() {
        compose.setContent {
            navController = rememberNavController()
            AmigoOcultoTheme { AppNavHost(containerDeTeste(), navController = navController) }
        }
        compose.waitForIdle()
    }

    private fun clicar(@StringRes botao: Int) {
        compose.onNodeWithText(compose.activity.getString(botao)).performClick()
        compose.waitForIdle()
    }

    private fun assertTitulo(@StringRes titulo: Int) {
        compose.onNodeWithText(compose.activity.getString(titulo)).assertIsDisplayed()
    }

    /** Destinos na pilha, do fundo ao topo, sem o grafo raiz. */
    private fun pilha() = navController.currentBackStack.value
        .mapNotNull { it.destination.route?.substringAfterLast('.')?.substringBefore('/')?.substringBefore('?') }
        .filter { it != "null" }

    @Test
    fun abre_em_inicio() {
        abrir()
        assertTitulo(R.string.esqueleto_inicio_titulo)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Inicio>())
    }

    @Test
    fun percorre_do_inicio_ao_fim_e_volta_ao_inicio_com_a_pilha_limpa() {
        abrir()

        clicar(R.string.esqueleto_inicio_novo_grupo)
        assertTitulo(R.string.esqueleto_novo_grupo_titulo)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.NovoGrupo>())

        clicar(R.string.esqueleto_novo_grupo_continuar)
        assertTitulo(R.string.esqueleto_participantes_titulo)
        val participantes = navController.currentBackStackEntry!!.toRoute<GrupoRotas.Participantes>()

        clicar(R.string.esqueleto_participantes_sortear)
        assertTitulo(R.string.esqueleto_passagem_titulo)
        val passagem = navController.currentBackStackEntry!!.toRoute<RevelacaoRotas.Passagem>()
        assertEquals("o id do grupo segue do sorteio para a passagem", participantes.grupoId, passagem.grupoId)

        clicar(R.string.esqueleto_passagem_vez)
        assertTitulo(R.string.esqueleto_vez_titulo)
        assertEquals(passagem.grupoId, navController.currentBackStackEntry!!.toRoute<RevelacaoRotas.Vez>().grupoId)

        clicar(R.string.esqueleto_vez_concluir)
        assertTitulo(R.string.esqueleto_fim_titulo)
        assertTrue(navController.currentDestination!!.hasRoute<RevelacaoRotas.Fim>())

        clicar(R.string.esqueleto_fim_recomecar)
        assertTitulo(R.string.esqueleto_inicio_titulo)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Inicio>())
        assertEquals("só o início fica na pilha", 1, pilha().size)
    }

    @Test
    fun a_pilha_depois_do_sorteio_nao_guarda_a_montagem_do_grupo() {
        abrir()
        clicar(R.string.esqueleto_inicio_novo_grupo)
        clicar(R.string.esqueleto_novo_grupo_continuar)
        clicar(R.string.esqueleto_participantes_sortear)

        assertEquals(listOf("Inicio", "Passagem"), pilha())
    }

    @Test
    fun voltar_da_vez_concluida_nunca_reabre_a_vez() {
        abrir()
        clicar(R.string.esqueleto_inicio_novo_grupo)
        clicar(R.string.esqueleto_novo_grupo_continuar)
        clicar(R.string.esqueleto_participantes_sortear)
        clicar(R.string.esqueleto_passagem_vez)
        clicar(R.string.esqueleto_vez_concluir)

        assertFalse("a Vez saiu da pilha", pilha().contains("Vez"))
        navController.popBackStack()
        compose.waitForIdle()
        assertFalse(navController.currentDestination!!.hasRoute<RevelacaoRotas.Vez>())
    }

    @Test
    fun so_a_vez_fica_em_tela_segura() {
        abrir()
        assertFalse("Inicio", janelaSegura)
        clicar(R.string.esqueleto_inicio_novo_grupo)
        assertFalse("NovoGrupo", janelaSegura)
        clicar(R.string.esqueleto_novo_grupo_continuar)
        assertFalse("Participantes", janelaSegura)
        clicar(R.string.esqueleto_participantes_sortear)
        assertFalse("Passagem", janelaSegura)

        clicar(R.string.esqueleto_passagem_vez)
        assertTrue("Vez", janelaSegura)

        clicar(R.string.esqueleto_vez_concluir)
        compose.waitUntil { !janelaSegura }
        assertFalse("Fim", janelaSegura)
    }

    @Test
    fun intent_com_extras_de_navegacao_continua_em_inicio() {
        // A atividade que o Navigation reinicia para seguir o deep link recebe esta Intent (NEW_TASK + CLEAR_TASK).
        intentComExtrasDeNavegacao(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

        abrir()

        assertTitulo(R.string.esqueleto_inicio_titulo)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Inicio>())
        assertFalse("a Vez não abriu: sem FLAG_SECURE de uma tela secreta", janelaSegura)
        assertEquals(listOf("Inicio"), pilha())
    }

    @Test
    fun intent_com_extras_e_new_task_nao_reinicia_a_atividade_para_seguir_o_deep_link() {
        intentComExtrasDeNavegacao(Intent.FLAG_ACTIVITY_NEW_TASK)

        abrir()

        assertNull("nenhuma atividade foi iniciada", shadowOf(compose.activity).peekNextStartedActivity())
        assertFalse(compose.activity.isFinishing)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Inicio>())
    }

    /**
     * A Intent com os extras de deep link do Navigation. O Navigation 2.10 só os segue quando a origem é o próprio
     * pacote; o teste põe essa origem para provar que o app não depende dessa regra da biblioteca (T18).
     */
    private fun intentComExtrasDeNavegacao(flags: Int) {
        shadowOf(compose.activity).setCallingPackage(compose.activity.packageName)
        val argumentos = Bundle().apply {
            putString("grupoId", "grupo-de-outro-app")
            putString("participanteId", "participante-de-outro-app")
        }
        compose.activity.intent
            .setFlags(flags)
            .putExtra("android-support-nav:controller:deepLinkIds", idsDoCaminhoAteAVez())
            .putExtra("android-support-nav:controller:deepLinkArgs", arrayListOf(Bundle(), argumentos))
            .putExtra("android-support-nav:controller:deepLinkExtras", argumentos)
    }

    /** Ids que o Navigation dá ao grafo raiz e ao destino `Vez`: o caminho que um deep link de outro app nomearia. */
    private fun idsDoCaminhoAteAVez(): IntArray {
        val apoio = NavHostController(compose.activity).apply { navigatorProvider.addNavigator(ComposeNavigator()) }
        val grafo = apoio.createGraph(startDestination = GrupoRotas.Inicio) {
            grupoGraph(navController = apoio, onSorteado = {})
            revelacaoGraph(navController = apoio, onRevelacaoConcluida = {})
        }
        return intArrayOf(grafo.id, grafo.first { it.hasRoute<RevelacaoRotas.Vez>() }.id)
    }
}
