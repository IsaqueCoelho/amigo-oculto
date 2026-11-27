package com.cdi.amigooculto

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Test

/** Prova que `connectedDebugAndroidTest` instala o app e roda no aparelho/AVD. */
class HarnessInstrumentadoTest {
    @Test
    fun contexto_do_app_tem_o_pacote_esperado() {
        val contexto = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.cdi.amigooculto", contexto.packageName)
    }
}
