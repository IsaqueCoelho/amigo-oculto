package com.cdi.amigooculto

import com.cdi.amigooculto.di.AppContainer

/**
 * Application dos testes instrumentados: o `AmigoOcultoTestRunner` a põe no lugar da `AmigoOcultoApplication`,
 * então o e2e roda o app de verdade com o container que esta classe monta, sem o app saber (ADR-11, hermético).
 *
 * [criarContainer] é o slot dos fakes. No W0 o `AppContainer` ainda não recebe nada, então não há o que trocar;
 * quando ele passar a receber o armazenamento (TASK-012) entra aqui um `DocumentStoreEmMemoria`, e quando ele passar
 * a receber o relógio (E5a, W2) entra aqui um `RelogioMonotonico` falso. Os testes nunca tocam o arquivo real.
 */
class AmigoOcultoTestApplication : AmigoOcultoApplication() {
    override fun criarContainer(): AppContainer = AppContainer()

    /** Devolve o container ao estado de fábrica, com os fakes vazios: o que a [ContainerLimpoRule] chama. */
    fun devolverContainerAoEstadoLimpo() {
        container = criarContainer()
    }
}
