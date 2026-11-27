package com.cdi.amigooculto.core.ui

import androidx.activity.ComponentActivity
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** T7: ON_STOP esconde o segredo; girar a tela (recriar a atividade) não é sair do primeiro plano. */
@RunWith(RobolectricTestRunner::class)
class AoSairDoPrimeiroPlanoTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var paradas = 0

    private fun comAoSair() = compose.setContent { AoSairDoPrimeiroPlano { paradas++ } }

    @Test
    fun parar_esconde() {
        comAoSair()
        assertEquals("em primeiro plano ainda não esconde", 0, paradas)

        compose.activityRule.scenario.moveToState(Lifecycle.State.CREATED)

        assertEquals(1, paradas)
    }

    @Test
    fun recreate_nao_esconde() {
        comAoSair()

        compose.activityRule.scenario.recreate()

        assertEquals("a rotação recria a atividade e não esconde", 0, paradas)
    }

    @Test
    fun voltar_ao_primeiro_plano_e_parar_de_novo_esconde_de_novo() {
        comAoSair()
        val cenario = compose.activityRule.scenario

        cenario.moveToState(Lifecycle.State.CREATED)
        cenario.moveToState(Lifecycle.State.RESUMED)
        cenario.moveToState(Lifecycle.State.CREATED)

        assertEquals(2, paradas)
    }
}
