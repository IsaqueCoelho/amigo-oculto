package com.cdi.amigooculto

import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmMemoria
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.domain.SorteadorProvider
import com.cdi.amigooculto.feature.revelacao.di.relogioMonotonicoDoAparelho

/**
 * Application dos testes instrumentados: o `AmigoOcultoTestRunner` a põe no lugar da `AmigoOcultoApplication`,
 * então o e2e roda o app de verdade com o container que esta classe monta, sem o app saber (ADR-11, hermético).
 *
 * [criarContainer] é o slot dos fakes. O documento de grupos mora em memória ([FabricaDeDocumentStoreEmMemoria]): os
 * testes nunca tocam o arquivo real, e cada container novo começa vazio. O `Sorteador` é o de verdade
 * (`SorteadorProvider.criar()`, puro e sem rede ou disco), então o e2e continua hermético. O relógio monotônico do
 * PIN é o do aparelho por enquanto (TASK-021); a TASK-023 (`PinFluxoTest`) entrega aqui um `RelogioMonotonico` falso,
 * que o teste avança sem esperar os 30 s do bloqueio.
 */
class AmigoOcultoTestApplication : AmigoOcultoApplication() {
    override fun criarContainer(): AppContainer = AppContainer(
        documentos = FabricaDeDocumentStoreEmMemoria(),
        sorteador = SorteadorProvider.criar(),
        relogioMonotonico = relogioMonotonicoDoAparelho(this),
    )

    /** Devolve o container ao estado de fábrica, com os fakes vazios: o que a [ContainerLimpoRule] chama. */
    fun devolverContainerAoEstadoLimpo() {
        container = criarContainer()
    }
}
