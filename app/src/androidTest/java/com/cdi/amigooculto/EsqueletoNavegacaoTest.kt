package com.cdi.amigooculto

import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * O único fluxo e2e do esqueleto (W0): a `MainActivity` real, com a `AmigoOcultoTestApplication`, abre em `Inicio`,
 * percorre os destinos-placeholder até `Fim` e volta; `FLAG_SECURE` fica ligado só em `Vez`.
 */
class EsqueletoNavegacaoTest {
    @get:Rule(order = 0)
    val containerLimpo = ContainerLimpoRule()

    @get:Rule(order = 1)
    val compose = createAndroidComposeRule<MainActivity>()

    private fun texto(@StringRes id: Int): String = InstrumentationRegistry.getInstrumentation().targetContext.getString(id)

    private fun janelaSegura(): Boolean {
        var segura = false
        compose.runOnUiThread {
            segura = compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0
        }
        return segura
    }

    private fun clicar(@StringRes botao: Int) {
        compose.onNodeWithText(texto(botao)).performClick()
    }

    private fun esperarTitulo(@StringRes titulo: Int) {
        compose.waitUntil { compose.onAllNodes(hasText(texto(titulo))).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(texto(titulo)).assertIsDisplayed()
    }

    @Test
    fun percorre_do_inicio_ao_fim_e_volta_com_flag_secure_so_na_vez() {
        esperarTitulo(R.string.esqueleto_inicio_titulo)
        assertFalse("Inicio sem FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_inicio_novo_grupo)
        esperarTitulo(R.string.esqueleto_novo_grupo_titulo)
        assertFalse("NovoGrupo sem FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_novo_grupo_continuar)
        esperarTitulo(R.string.esqueleto_participantes_titulo)
        assertFalse("Participantes sem FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_participantes_sortear)
        esperarTitulo(R.string.esqueleto_passagem_titulo)
        assertFalse("Passagem sem FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_passagem_vez)
        esperarTitulo(R.string.esqueleto_vez_titulo)
        assertTrue("Vez com FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_vez_concluir)
        esperarTitulo(R.string.esqueleto_fim_titulo)
        compose.waitUntil { !janelaSegura() }
        assertFalse("Fim sem FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_fim_recomecar)
        esperarTitulo(R.string.esqueleto_inicio_titulo)
        assertFalse("de volta a Inicio sem FLAG_SECURE", janelaSegura())
    }
}
