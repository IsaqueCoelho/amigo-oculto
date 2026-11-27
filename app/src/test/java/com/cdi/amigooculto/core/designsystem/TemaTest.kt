package com.cdi.amigooculto.core.designsystem

import android.app.Application
import android.provider.Settings
import android.view.ContextThemeWrapper
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.R
import com.cdi.amigooculto.architecture.VerificadorDeArquitetura
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoFontes
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.designsystem.theme.GlowMode
import com.cdi.amigooculto.core.designsystem.theme.calcularModoDeBrilho
import com.cdi.amigooculto.core.designsystem.theme.lerReduzirMovimento
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import java.io.File

/** Checks 2 e a parte de tema do 11 e do 14: sem cor dinâmica, claro/escuro pelo sistema, brilho e movimento. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class TemaTest {
    @get:Rule
    val compose = createComposeRule()

    private class Lido(var primaria: Color = Color.Unspecified, var sucesso: Color = Color.Unspecified)

    private fun ler(conteudo: @Composable (Lido) -> Unit): Lido {
        val lido = Lido()
        compose.setContent { conteudo(lido) }
        compose.waitForIdle()
        return lido
    }

    @Composable
    private fun Sonda(lido: Lido) {
        val primaria = MaterialTheme.colorScheme.primary
        val sucesso = AmigoTheme.colors.success
        SideEffect {
            lido.primaria = primaria
            lido.sucesso = sucesso
        }
    }

    @Test
    fun claro_e_escuro_vem_dos_papeis_do_json() {
        val claro = ler { lido -> AmigoOcultoTheme(escuro = false) { Sonda(lido) } }
        assertEquals(AmigoLightColors.primary, claro.primaria)
        assertEquals(AmigoLightExtras.success, claro.sucesso)
    }

    @Test
    fun escuro_vem_dos_papeis_do_json() {
        val escuro = ler { lido -> AmigoOcultoTheme(escuro = true) { Sonda(lido) } }
        assertEquals(AmigoDarkColors.primary, escuro.primaria)
        assertEquals(AmigoDarkExtras.success, escuro.sucesso)
    }

    @Test
    @Config(qualifiers = "night")
    fun o_padrao_segue_o_sistema_no_escuro() {
        val lido = ler { l -> AmigoOcultoTheme { Sonda(l) } }
        assertEquals(AmigoDarkColors.primary, lido.primaria)
    }

    @Test
    @Config(qualifiers = "notnight")
    fun o_padrao_segue_o_sistema_no_claro() {
        val lido = ler { l -> AmigoOcultoTheme { Sonda(l) } }
        assertEquals(AmigoLightColors.primary, lido.primaria)
    }

    @Test
    fun o_tema_nao_usa_cor_dinamica_e_escolhe_por_isSystemInDarkTheme() {
        val fontes = VerificadorDeArquitetura.lerFontes(File(requireNotNull(System.getProperty("amigo.src.main"))))
        fontes.forEach {
            val codigo = VerificadorDeArquitetura.semComentarios(it.conteudo)
            val dinamica = Regex("dynamic(Light|Dark)ColorScheme").containsMatchIn(codigo)
            assertFalse("${it.caminho} usa cor dinâmica", dinamica)
        }
        val tema = fontes.single { it.caminho == "core/designsystem/theme/AmigoOcultoTheme.kt" }.conteudo
        val assinatura = "fun AmigoOcultoTheme(escuro: Boolean = isSystemInDarkTheme(), " +
            "conteudo: @Composable () -> Unit)"
        assertTrue(tema.contains(assinatura))
    }

    @Test
    fun o_material_recebe_a_tipografia_e_as_formas_do_design_system() {
        var familia: Any? = null
        var familiaDoNome: Any? = null
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                familia = MaterialTheme.typography.displayLarge.fontFamily
                familiaDoNome = AmigoTheme.type.revealName.fontFamily
            }
        }
        compose.waitForIdle()
        assertEquals(AmigoFontes.Righteous, familia)
        assertEquals(AmigoFontes.Lexend, familiaDoNome)
    }

    @Test
    fun remover_animacoes_liga_reduceMotion_no_tema() {
        val contexto = RuntimeEnvironment.getApplication()
        assertFalse(lerReduzirMovimento(contexto))
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 0f)
        assertTrue(lerReduzirMovimento(contexto))

        var reduzido = false
        var fast = -1
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                reduzido = AmigoTheme.motion.reduceMotion
                fast = AmigoTheme.motion.fast
            }
        }
        compose.waitForIdle()
        assertTrue(reduzido)
        assertEquals(0, fast)
    }

    @Test
    fun o_brilho_e_aceso_no_escuro_pintado_no_claro_e_plano_em_aparelho_modesto() {
        val contexto = RuntimeEnvironment.getApplication()
        assertEquals(GlowMode.Lit, calcularModoDeBrilho(contexto, escuro = true))
        assertEquals(GlowMode.Painted, calcularModoDeBrilho(contexto, escuro = false))

        shadowOf(contexto.getSystemService(android.os.PowerManager::class.java)).setIsPowerSaveMode(true)
        assertEquals(GlowMode.Flat, calcularModoDeBrilho(contexto, escuro = true))
        assertEquals(GlowMode.Flat, calcularModoDeBrilho(contexto, escuro = false))
    }

    @Test
    fun o_brilho_e_plano_em_aparelho_de_pouca_memoria() {
        val contexto = RuntimeEnvironment.getApplication()
        shadowOf(contexto.getSystemService(android.app.ActivityManager::class.java)).setIsLowRamDevice(true)
        assertEquals(GlowMode.Flat, calcularModoDeBrilho(contexto, escuro = true))
    }

    @Test
    fun a_janela_nasce_com_o_fundo_surface_do_tema_claro() {
        assertEquals(AmigoLightColors.surface.toArgb(), fundoDaJanela())
    }

    @Test
    @Config(qualifiers = "night")
    fun a_janela_nasce_com_o_fundo_surface_do_tema_escuro() {
        assertEquals(AmigoDarkColors.surface.toArgb(), fundoDaJanela())
    }

    private fun fundoDaJanela(): Int {
        val aplicacao = ApplicationProvider.getApplicationContext<Application>()
        val contexto = ContextThemeWrapper(aplicacao, R.style.Theme_AmigoOculto)
        val atributos = contexto.theme.obtainStyledAttributes(intArrayOf(android.R.attr.windowBackground))
        return try {
            atributos.getColor(0, 0)
        } finally {
            atributos.recycle()
        }
    }
}
