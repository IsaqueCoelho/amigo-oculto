package com.cdi.amigooculto

import android.os.Bundle
import android.view.View
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.lifecycleScope
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.navigation.AppNavHost
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    /**
     * `Inicio` já decidiu a etapa da abertura (S9): a splash fica até aqui, sem nenhum quadro de Meus grupos. Só vale
     * na abertura a frio; numa recriação (`savedInstanceState != null`) a pilha já voltou e nada a segura.
     */
    private lateinit var abertura: SplashDaAbertura

    internal val splashSegurando: Boolean get() = abertura.segurando

    override fun onCreate(savedInstanceState: Bundle?) {
        // A splash (fundo `surface` do tema e a frente do ícone, sem animação) cobre a abertura até a etapa resolvida.
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        abertura = SplashDaAbertura(aberturaAFrio = savedInstanceState == null)
        splash.setKeepOnScreenCondition { abertura.segurando }
        // Rede de segurança: se a leitura do documento nunca responder, o app aparece em vez de ficar na splash.
        if (abertura.segurando) {
            lifecycleScope.launch {
                delay(TETO_DA_ABERTURA_MS)
                abertura.resolver()
            }
        }
        // T11: o app não tem login nem campo de senha; nenhum serviço de autofill precisa ler esta janela.
        window.decorView.importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
        enableEdgeToEdge()
        val container = (application as AmigoOcultoApplication).container
        setContent {
            AmigoOcultoTheme { AppNavHost(container, aoResolverAbertura = abertura::resolver) }
        }
    }

    private companion object {
        const val TETO_DA_ABERTURA_MS = 3_000L
    }
}
