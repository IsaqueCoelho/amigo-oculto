package com.cdi.amigooculto

import androidx.test.platform.app.InstrumentationRegistry
import org.junit.rules.TestWatcher
import org.junit.runner.Description

/**
 * Devolve o container da [AmigoOcultoTestApplication] ao estado limpo antes de cada teste, para que um teste nunca
 * herde o que o anterior deixou nos fakes. Precisa rodar antes de a atividade abrir: declare-a com `order` menor que
 * o da regra do Compose (`@get:Rule(order = 0)` e `@get:Rule(order = 1)`).
 */
class ContainerLimpoRule : TestWatcher() {
    override fun starting(description: Description) {
        val aplicacao = InstrumentationRegistry.getInstrumentation().targetContext.applicationContext
        check(aplicacao is AmigoOcultoTestApplication) {
            "o runner devia ter subido a AmigoOcultoTestApplication, subiu ${aplicacao::class.java.name}"
        }
        aplicacao.devolverContainerAoEstadoLimpo()
    }
}
