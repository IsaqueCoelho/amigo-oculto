package com.cdi.amigooculto

import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmMemoria
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.domain.Sorteador

/**
 * Application dos testes instrumentados: o `AmigoOcultoTestRunner` a põe no lugar da `AmigoOcultoApplication`,
 * então o e2e roda o app de verdade com o container que esta classe monta, sem o app saber (ADR-11, hermético).
 *
 * [criarContainer] é o slot dos fakes. O documento de grupos mora em memória ([FabricaDeDocumentStoreEmMemoria]): os
 * testes nunca tocam o arquivo real, e cada container novo começa vazio. Quando o container passar a receber o
 * relógio (E5a, W2) entra aqui um `RelogioMonotonico` falso.
 */
class AmigoOcultoTestApplication : AmigoOcultoApplication() {
    override fun criarContainer(): AppContainer = AppContainer(
        documentos = FabricaDeDocumentStoreEmMemoria(),
        sorteador = SorteadorDeTeste(),
    )

    /** Devolve o container ao estado de fábrica, com os fakes vazios: o que a [ContainerLimpoRule] chama. */
    fun devolverContainerAoEstadoLimpo() {
        container = criarContainer()
    }
}

/**
 * `Sorteador` determinístico, local ao e2e (TASK-012): cada um tira quem vem `n` posições depois na lista, com o
 * menor `n` que respeita as restrições. Não depende de `SorteadorProvider.criar()`, que a TASK-009 implementa em
 * paralelo; o e2e do fluxo de revelação (TASK-014) pode passar a usar o `Sorteador` de verdade.
 */
internal class SorteadorDeTeste : Sorteador {
    override fun sortear(participantes: List<Participante>, restricoes: List<Restricao>, seed: Long): ResultadoSorteio {
        val proibidos = restricoes.map { it.quem to it.naoPodeTirar }.toSet()
        val tamanho = participantes.size
        val deslocamento = (1 until tamanho).firstOrNull { passo ->
            participantes.indices.none { i -> participantes[i].id to participantes[(i + passo) % tamanho].id in proibidos }
        }
        return if (deslocamento == null) {
            ResultadoSorteio.Falha("Não dá para sortear este grupo.")
        } else {
            ResultadoSorteio.Sucesso(
                participantes.indices.associate { participantes[it].id to participantes[(it + deslocamento) % tamanho].id },
            )
        }
    }
}
