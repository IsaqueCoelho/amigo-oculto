package com.cdi.amigooculto.navigation

import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.performClick
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.rememberNavController
import androidx.navigation.toRoute
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.navigation.GrupoRotas
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import com.cdi.amigooculto.feature.revelacao.navigation.RevelacaoRotas
import com.cdi.amigooculto.testsupport.containerDeTeste
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import com.cdi.amigooculto.feature.grupo.navigation.CHAVE_DO_RECADO_DOS_PINS as CHAVE_DO_GRUPO
import com.cdi.amigooculto.feature.revelacao.navigation.CHAVE_DO_RECADO_DOS_PINS as CHAVE_DA_REVELACAO

private const val ESPERA_MS = 10_000L
private const val ANA_COM_PIN = "Ana, já revelou. Toque duas vezes para rever com PIN."
private const val RECADO = "Os PINs deixaram de valer com o novo sorteio."

/**
 * O Rever dentro do app inteiro (ADR-8, ADR-14, *Implementation notes* 13): o item com PIN da Passagem abre o destino e
 * o Voltar leva de volta à origem, sem aviso; uma rota velha (sem PIN) sai para a origem, Passagem ou Grupo, com o
 * snackbar "Os PINs deixaram de valer com o novo sorteio.". Ana (p1) revelou e tem PIN; Beto (p2) revelou sem PIN;
 * Carla (p3) está pendente.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class ReverNoAppTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navController: NavHostController
    private val container: AppContainer = containerDeTeste()

    private fun abrir() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val selado = sorteioDeTeste(gente, revelados = setOf("p1", "p2"))
            .copy(credenciais = mapOf("p1" to HasherDePinFalso().credencialDe(PIN_SENTINELA)))
        val grupo = grupoCompleto(id = "g1", participantes = gente, sorteio = selado)
        runBlocking { container.grupo.repositorio.criar(grupo) }
        compose.setContent {
            navController = rememberNavController()
            AmigoOcultoTheme { AppNavHost(container, navController = navController) }
        }
        compose.waitForIdle()
    }

    private fun esperar(condicao: () -> Boolean) = compose.waitUntil(ESPERA_MS) {
        shadowOf(Looper.getMainLooper()).idle()
        condicao()
    }

    private fun esperarTexto(texto: String) = esperar {
        compose.onAllNodesWithText(texto).fetchSemanticsNodes().isNotEmpty()
    }

    private fun naRota(condicao: (androidx.navigation.NavDestination) -> Boolean) =
        esperar { navController.currentDestination?.let(condicao) == true }

    private fun abrirOReverVelho() {
        compose.runOnUiThread { navController.navigate(RevelacaoRotas.Rever("g1", "p2")) }
    }

    @Test
    fun as_duas_features_usam_a_mesma_chave_do_recado_dos_pins() {
        assertEquals(CHAVE_DA_REVELACAO, CHAVE_DO_GRUPO)
    }

    @Test
    fun item_com_pin_da_passagem_abre_o_rever_e_voltar_leva_de_volta_a_passagem_sem_aviso() {
        abrir()
        esperarTexto("Quem revela agora?")

        compose.onNodeWithContentDescription(ANA_COM_PIN).performClick()
        naRota { it.hasRoute<RevelacaoRotas.Rever>() }
        esperarTexto("Digite seu PIN")
        val rota = navController.currentBackStackEntry!!.toRoute<RevelacaoRotas.Rever>()
        assertEquals(RevelacaoRotas.Rever("g1", "p1"), rota)

        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        naRota { it.hasRoute<RevelacaoRotas.Passagem>() }
        esperarTexto("Quem revela agora?")
        compose.onAllNodesWithText(RECADO).assertCountEquals(0)
        compose.onAllNodesWithText("Entendi").assertCountEquals(0)
    }

    @Test
    fun rever_de_rota_velha_sai_para_a_passagem_com_o_snackbar_e_sem_campo() {
        abrir()
        esperarTexto("Quem revela agora?")

        abrirOReverVelho()

        naRota { it.hasRoute<RevelacaoRotas.Passagem>() }
        esperarTexto(RECADO)
        compose.onAllNodesWithText("Digite seu PIN").assertCountEquals(0)
    }

    @Test
    fun rever_de_rota_velha_aberto_pelo_grupo_sai_para_o_grupo_com_o_snackbar() {
        abrir()
        esperarTexto("Quem revela agora?")
        compose.runOnUiThread { navController.navigate(GrupoRotas.Participantes("g1")) }
        naRota { it.hasRoute<GrupoRotas.Participantes>() }

        abrirOReverVelho()

        naRota { it.hasRoute<GrupoRotas.Participantes>() }
        esperarTexto(RECADO)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Participantes>())
    }
}
