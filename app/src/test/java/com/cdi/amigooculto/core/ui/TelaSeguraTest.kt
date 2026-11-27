package com.cdi.amigooculto.core.ui

import android.os.Build
import android.view.View
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.compose.material3.Text
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import com.cdi.amigooculto.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/** T1 e T11: a janela fica protegida enquanto houver uma [TelaSegura] na composição. */
@RunWith(RobolectricTestRunner::class)
class TelaSeguraTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var primeira by mutableStateOf(false)
    private var segunda by mutableStateOf(false)
    private val hospedeira: View get() = compose.activity.window.decorView

    private val janelaSegura: Boolean
        get() = compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    private fun comTelasSobrepostas() = compose.setContent {
        if (primeira) TelaSegura { Text("Primeira") }
        if (segunda) TelaSegura { Text("Segunda") }
    }

    @Test
    fun sem_tela_segura_a_janela_nao_tem_flag_secure() {
        comTelasSobrepostas()
        compose.waitForIdle()
        assertFalse(janelaSegura)
    }

    @Test
    fun compor_liga_flag_secure_e_sair_da_composicao_desliga() {
        comTelasSobrepostas()

        primeira = true
        compose.waitForIdle()
        assertTrue(janelaSegura)

        primeira = false
        compose.waitForIdle()
        assertFalse(janelaSegura)
    }

    @Test
    fun tela_segura_conta_referencias() {
        comTelasSobrepostas()

        primeira = true
        segunda = true
        compose.waitForIdle()
        assertTrue(janelaSegura)

        primeira = false
        compose.waitForIdle()
        assertTrue("a segunda ainda está na composição", janelaSegura)

        segunda = false
        compose.waitForIdle()
        assertFalse(janelaSegura)
    }

    @Test
    fun a_flag_so_cai_depois_de_o_conteudo_sair_da_composicao() {
        var janelaSeguraQuandoOConteudoSaiu: Boolean? = null
        compose.setContent {
            if (primeira) {
                TelaSegura {
                    DisposableEffect(Unit) { onDispose { janelaSeguraQuandoOConteudoSaiu = janelaSegura } }
                    Text("Conteúdo")
                }
            }
        }

        primeira = true
        compose.waitForIdle()
        primeira = false
        compose.waitForIdle()

        assertEquals("o conteúdo ainda estava protegido ao sair", true, janelaSeguraQuandoOConteudoSaiu)
        assertFalse(janelaSegura)
    }

    @Test
    fun a_hospedeira_fica_sem_autofill_nem_content_capture_e_volta_ao_original() {
        comTelasSobrepostas()
        compose.waitForIdle()
        val view = hospedeira
        val autofillOriginal = view.importantForAutofill
        val captureOriginal = view.importantForContentCapture

        primeira = true
        segunda = true
        compose.waitForIdle()
        assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS, view.importantForAutofill)
        assertEquals(View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS, view.importantForContentCapture)

        primeira = false
        compose.waitForIdle()
        assertEquals(View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS, view.importantForAutofill)

        segunda = false
        compose.waitForIdle()
        assertEquals(autofillOriginal, view.importantForAutofill)
        assertEquals(captureOriginal, view.importantForContentCapture)
    }

    @Test
    fun no_sdk_35_a_hospedeira_e_marcada_como_sensivel_e_volta_ao_original() {
        assertTrue(
            "o robolectric.properties fixa sdk=35",
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM,
        )
        comTelasSobrepostas()
        compose.waitForIdle()
        val view = hospedeira
        val original = view.contentSensitivity

        primeira = true
        compose.waitForIdle()
        assertEquals(View.CONTENT_SENSITIVITY_SENSITIVE, view.contentSensitivity)

        primeira = false
        compose.waitForIdle()
        assertEquals(original, view.contentSensitivity)
    }

    @Test
    @Config(sdk = [Build.VERSION_CODES.UPSIDE_DOWN_CAKE])
    fun antes_do_sdk_35_protege_sem_a_marca_de_sensibilidade() {
        comTelasSobrepostas()
        primeira = true
        compose.waitForIdle()
        assertTrue(janelaSegura)
        assertEquals(
            View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS,
            hospedeira.importantForContentCapture,
        )

        primeira = false
        compose.waitForIdle()
        assertFalse(janelaSegura)
    }

    @Test
    fun o_estado_da_protecao_fica_na_raiz_da_janela() {
        comTelasSobrepostas()
        primeira = true
        compose.waitForIdle()
        assertNotNull(compose.activity.window.decorView.getTag(R.id.tela_segura_protecao))
    }

    /**
     * TASK-014: ao girar a tela o sistema pode reaproveitar a `decorView` numa janela nova (preservação de janela), e
     * com ela a proteção guardada na raiz, que é da janela antiga: ligar a flag nela deixava a janela nova sem
     * `FLAG_SECURE` com o nome na tela. A proteção guardada tem de ser da janela em que a tela está.
     */
    @Test
    fun com_a_raiz_reaproveitada_de_outra_janela_a_janela_nova_fica_protegida() {
        val janelaAntiga = Robolectric.buildActivity(ComponentActivity::class.java).create().get().window
        hospedeira.setTag(R.id.tela_segura_protecao, ProtecaoDaJanela(janelaAntiga))
        comTelasSobrepostas()

        primeira = true
        compose.waitForIdle()
        assertTrue("a janela em que a tela está fica protegida", janelaSegura)
        assertEquals(
            "a janela antiga não é tocada",
            0,
            janelaAntiga.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE,
        )

        primeira = false
        compose.waitForIdle()
        assertFalse(janelaSegura)
    }
}
