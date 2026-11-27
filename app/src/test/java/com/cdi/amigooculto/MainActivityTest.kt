package com.cdi.amigooculto

import android.app.Activity
import android.app.Application
import android.os.Bundle
import android.view.View
import androidx.compose.ui.test.junit4.createEmptyComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.test.core.app.ActivityScenario
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A atividade única do app (ADR-1): sobe com o container da Application e protege a janela contra autofill. */
@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
    @get:Rule
    val compose = createEmptyComposeRule()

    @Test
    fun a_janela_nao_oferece_autofill_a_nenhum_servico() {
        ActivityScenario.launch(MainActivity::class.java).use { cenario ->
            cenario.onActivity { atividade ->
                assertEquals(
                    View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS,
                    atividade.window.decorView.importantForAutofill,
                )
            }
        }
    }

    @Test
    fun a_application_do_manifesto_e_a_do_app_e_tem_container() {
        ActivityScenario.launch(MainActivity::class.java).use { cenario ->
            cenario.onActivity { atividade ->
                assertTrue(atividade.application is AmigoOcultoApplication)
                (atividade.application as AmigoOcultoApplication).container
            }
        }
    }

    /**
     * A splash só segura a abertura a frio. Recriar a atividade com o Grupo no topo (girar, claro/escuro, fonte) não
     * compõe `Inicio`, então ninguém solta a splash: ela não pode esperar o teto de segurança de 3 s. O estado é lido
     * no fim do `onCreate` de cada criação (antes de qualquer quadro e do teto), então o teste não depende de relógio.
     */
    @Test
    fun recriar_a_atividade_com_o_grupo_no_topo_nao_segura_a_splash() {
        val aplicacao = ApplicationProvider.getApplicationContext<AmigoOcultoApplication>()
        val seguradaAoCriar = mutableListOf<Boolean>()
        aplicacao.registerActivityLifecycleCallbacks(
            object : Application.ActivityLifecycleCallbacks {
                override fun onActivityPostCreated(activity: Activity, savedInstanceState: Bundle?) {
                    seguradaAoCriar += (activity as MainActivity).splashSegurando
                }

                override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit
                override fun onActivityStarted(activity: Activity) = Unit
                override fun onActivityResumed(activity: Activity) = Unit
                override fun onActivityPaused(activity: Activity) = Unit
                override fun onActivityStopped(activity: Activity) = Unit
                override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit
                override fun onActivityDestroyed(activity: Activity) = Unit
            },
        )
        runBlocking { aplicacao.container.grupo.criarGrupo("Família 2026") }
        ActivityScenario.launch(MainActivity::class.java).use { cenario ->
            val cabecalho = aplicacao.getString(R.string.grupo_participantes_cabecalho)
            compose.waitUntil(timeoutMillis = 10_000) {
                compose.onAllNodesWithText(cabecalho).fetchSemanticsNodes().isNotEmpty()
            }
            cenario.recreate()
        }
        assertEquals(listOf(true, false), seguradaAoCriar)
    }
}
