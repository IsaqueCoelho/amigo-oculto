package com.cdi.amigooculto.testsupport

import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmMemoria
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso

/** O container dos testes de apresentação: documento em memória e um `Sorteador` falso, sem tocar disco. */
fun containerDeTeste(): AppContainer = AppContainer(FabricaDeDocumentStoreEmMemoria(), SorteadorFalso())
