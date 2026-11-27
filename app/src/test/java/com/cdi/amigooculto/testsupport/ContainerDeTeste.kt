package com.cdi.amigooculto.testsupport

import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmMemoria
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonicoFalso

/**
 * O container dos testes de apresentação: documento em memória, um `Sorteador` falso e um relógio monotônico falso
 * (o [relogio] que o teste move), sem tocar disco nem o relógio do aparelho.
 */
fun containerDeTeste(relogio: RelogioMonotonicoFalso = RelogioMonotonicoFalso()): AppContainer =
    AppContainer(FabricaDeDocumentStoreEmMemoria(), SorteadorFalso(), relogio)
