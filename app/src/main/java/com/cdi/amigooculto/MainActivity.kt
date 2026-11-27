package com.cdi.amigooculto

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.cdi.amigooculto.ui.Navegacao
import com.cdi.amigooculto.ui.tema.AmigoOcultoTheme
import java.util.Locale

private val PT_BR: Locale = Locale.forLanguageTag("pt-BR")

class MainActivity : ComponentActivity() {
    /** O app só tem textos em pt-BR; os componentes do sistema (calendário, relógio) seguem o mesmo idioma. */
    override fun attachBaseContext(novoContexto: Context) {
        val configuracao = Configuration(novoContexto.resources.configuration).apply { setLocale(PT_BR) }
        super.attachBaseContext(novoContexto.createConfigurationContext(configuracao))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // O topo de todas as telas é um céu escuro: ícones da barra de status sempre claros.
        enableEdgeToEdge(statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT))
        val container = (application as AmigoOcultoApp).container
        setContent {
            AmigoOcultoTheme {
                Navegacao(container)
            }
        }
    }
}
