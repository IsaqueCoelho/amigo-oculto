package com.cdi.amigooculto

import android.view.View
import androidx.test.core.app.ActivityScenario
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/** A atividade única do app (ADR-1): sobe com o container da Application e protege a janela contra autofill. */
@RunWith(RobolectricTestRunner::class)
class MainActivityTest {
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
}
