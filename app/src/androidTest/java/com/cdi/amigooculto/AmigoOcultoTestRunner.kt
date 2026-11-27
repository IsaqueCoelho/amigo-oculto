package com.cdi.amigooculto

import android.app.Application
import android.content.Context
import androidx.test.runner.AndroidJUnitRunner

/** Runner dos testes instrumentados: sobe a [AmigoOcultoTestApplication] no lugar da Application do app (ADR-11). */
class AmigoOcultoTestRunner : AndroidJUnitRunner() {
    override fun newApplication(cl: ClassLoader?, className: String?, context: Context?): Application =
        super.newApplication(cl, AmigoOcultoTestApplication::class.java.name, context)
}
