package com.cdi.amigooculto

import com.cdi.amigooculto.core.storage.DocumentStore
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStore
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmMemoria
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.domain.SorteadorProvider
import kotlinx.serialization.KSerializer

/**
 * Application dos testes instrumentados: o `AmigoOcultoTestRunner` a põe no lugar da `AmigoOcultoApplication`,
 * então o e2e roda o app de verdade com o container que esta classe monta, sem o app saber (ADR-11, hermético).
 *
 * [criarContainer] é o slot dos fakes. O documento de grupos mora em memória ([FabricaQueLembra]): os testes nunca
 * tocam o arquivo real, e cada container "limpo" começa vazio. O `Sorteador` é o de verdade
 * (`SorteadorProvider.criar()`, puro e sem rede ou disco). O relógio monotônico do PIN é o [relogio] falso (TASK-023):
 * o teste o avança sem esperar os 30 s do bloqueio. [simularProcessoMorto] monta um container novo sobre os mesmos
 * documentos e o mesmo relógio, como o processo que o sistema mata e recria.
 */
class AmigoOcultoTestApplication : AmigoOcultoApplication() {
    var relogio: RelogioMonotonicoFalso = RelogioMonotonicoFalso()
        private set

    private var documentos = FabricaQueLembra()

    override fun criarContainer(): AppContainer = AppContainer(
        documentos = documentos,
        sorteador = SorteadorProvider.criar(),
        relogioMonotonico = relogio,
    )

    /** Devolve o container ao estado de fábrica, com os fakes vazios: o que a [ContainerLimpoRule] chama. */
    fun devolverContainerAoEstadoLimpo() {
        relogio = RelogioMonotonicoFalso()
        documentos = FabricaQueLembra()
        container = criarContainer()
    }

    /**
     * O processo morreu e voltou: tudo o que vive em memória (ViewModels, container) é novo, e o que estava gravado
     * (o documento dos grupos) e o relógio monotônico (o do aparelho segue contando) continuam. Feche a Activity antes.
     */
    fun simularProcessoMorto() {
        container = criarContainer()
    }
}

/**
 * Abre cada documento uma vez e devolve o mesmo [DocumentStore] nas aberturas seguintes de um mesmo nome: é o "arquivo"
 * que sobrevive ao container novo de [AmigoOcultoTestApplication.simularProcessoMorto].
 */
class FabricaQueLembra(private val emMemoria: FabricaDeDocumentStoreEmMemoria = FabricaDeDocumentStoreEmMemoria()) :
    FabricaDeDocumentStore {
    private val abertos = mutableMapOf<String, DocumentStore<*>>()

    @Suppress("UNCHECKED_CAST") // TASK-023: o nome do documento fixa o tipo; quem abre o mesmo nome pede o mesmo T.
    override fun <T : Any> abrir(nome: String, serializador: KSerializer<T>, valorPadrao: T): DocumentStore<T> =
        synchronized(abertos) {
            abertos.getOrPut(nome) { emMemoria.abrir(nome, serializador, valorPadrao) } as DocumentStore<T>
        }
}
