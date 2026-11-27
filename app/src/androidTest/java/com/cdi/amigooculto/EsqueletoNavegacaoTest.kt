package com.cdi.amigooculto

import android.view.WindowManager
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test

/**
 * O único fluxo e2e do W1 até a TASK-014: a `MainActivity` real, com a `AmigoOcultoTestApplication`, abre em Meus grupos
 * (primeira vez), cria o grupo "Família 2026", adiciona 3 nomes nas telas reais, sorteia (confirmando o diálogo) e segue
 * pelos placeholders da revelação (Passagem, Vez, Fim) até voltar a Meus grupos; `FLAG_SECURE` fica ligado só em `Vez`.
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

    private fun esperarTexto(@StringRes id: Int) {
        compose.waitUntil { compose.onAllNodes(hasText(texto(id))).fetchSemanticsNodes().isNotEmpty() }
        compose.onNodeWithText(texto(id)).assertIsDisplayed()
    }

    private fun digitar(nome: String) {
        compose.onNode(hasSetTextAction()).performTextInput(nome)
    }

    @Test
    fun percorre_do_inicio_ao_fim_e_volta_com_flag_secure_so_na_vez() {
        esperarTexto(R.string.grupo_inicio_criar)
        assertFalse("Meus grupos sem FLAG_SECURE", janelaSegura())

        clicar(R.string.grupo_inicio_criar)
        esperarTexto(R.string.grupo_novo_motivo)
        digitar("Família 2026")
        clicar(R.string.grupo_novo_criar)
        esperarTexto(R.string.grupo_vazio_titulo)
        assertFalse("Grupo sem FLAG_SECURE", janelaSegura())

        listOf("Ana", "Beto", "Carla Souza").forEach { nome ->
            digitar(nome)
            compose.onNodeWithContentDescription(texto(R.string.grupo_campo_adicionar)).performClick()
        }
        compose.waitUntil { compose.onAllNodes(hasText("Carla Souza")).fetchSemanticsNodes().isNotEmpty() }

        clicar(R.string.grupo_sortear)
        esperarTexto(R.string.grupo_sortear_titulo)
        compose.onNode(hasText(texto(R.string.grupo_sortear)) and hasAnyAncestor(isDialog())).performClick()
        esperarTexto(R.string.esqueleto_passagem_titulo)
        assertFalse("Passagem sem FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_passagem_vez)
        esperarTexto(R.string.esqueleto_vez_titulo)
        assertTrue("Vez com FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_vez_concluir)
        esperarTexto(R.string.esqueleto_fim_titulo)
        compose.waitUntil { !janelaSegura() }
        assertFalse("Fim sem FLAG_SECURE", janelaSegura())

        clicar(R.string.esqueleto_fim_recomecar)
        esperarTexto(R.string.grupo_inicio_comecar_outro)
        assertFalse("de volta a Meus grupos sem FLAG_SECURE", janelaSegura())
    }
}
