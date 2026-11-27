package com.cdi.amigooculto

import android.app.Application
import com.cdi.amigooculto.di.AppContainer

/**
 * Cria o [AppContainer] uma vez por processo. `open` com [criarContainer] aberto de propósito: é o ponto de
 * extensão do e2e, onde a `AmigoOcultoTestApplication` devolve um container com os fakes (armazenamento em
 * memória e, na W2, o relógio monotônico falso) sem o app saber que está sendo testado.
 */
open class AmigoOcultoApplication : Application() {
    lateinit var container: AppContainer
        protected set

    override fun onCreate() {
        super.onCreate()
        container = criarContainer()
    }

    open fun criarContainer(): AppContainer = AppContainer()
}
