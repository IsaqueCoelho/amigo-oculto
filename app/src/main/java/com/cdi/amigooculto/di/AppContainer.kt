package com.cdi.amigooculto.di

import com.cdi.amigooculto.feature.grupo.di.GrupoModule
import com.cdi.amigooculto.feature.revelacao.di.RevelacaoModule

/**
 * Única composition root do app (ADR-9): cria os módulos das features e é o único lugar que sabe como se ligam.
 * Sem regra, sem tela e sem datasource aqui. O `AppContainer` do esqueleto não cria armazenamento de produto: o
 * documento de grupos entra com a TASK-012, e os fakes de teste entram por `AmigoOcultoApplication.criarContainer`.
 */
class AppContainer {
    val grupo: GrupoModule = GrupoModule()
    val revelacao: RevelacaoModule = RevelacaoModule()
}
