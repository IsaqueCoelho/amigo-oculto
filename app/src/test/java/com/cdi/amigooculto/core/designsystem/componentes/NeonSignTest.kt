package com.cdi.amigooculto.core.designsystem.componentes

import android.app.Application
import android.graphics.Bitmap
import android.os.PowerManager
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import kotlin.math.abs
import kotlin.math.max

/** Letreiro neon (DS §5.1, check 8 e 11): aceso, pintado e plano, a entrada que cintila e o limite de escala. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp-xhdpi")
class NeonSignTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    private fun removerAnimacoes(ligado: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        Settings.Global.putFloat(
            contexto.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            if (ligado) 0f else 1f,
        )
    }

    private fun economiaDeBateria(ligada: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        shadowOf(contexto.getSystemService(PowerManager::class.java)).setIsPowerSaveMode(ligada)
    }

    private var fonteDoTeste by mutableFloatStateOf(1f)

    /** O letreiro sozinho, com 40 dp de folga em volta para o brilho aparecer dentro da captura. */
    private fun montar(escuro: Boolean, animar: Boolean = false, tubo: Boolean = true, texto: String = "Sua vez") {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(
                LocalDensity provides densidadeDoTeste(base),
            ) {
                PalcoDoLetreiro(escuro) { NeonSign(text = texto, tube = tubo, animateEntry = animar) }
            }
        }
        compose.waitForIdle()
    }

    private fun densidadeDoTeste(base: Density): Density = Density(base.density, fonteDoTeste)

    @Composable
    private fun PalcoDoLetreiro(escuro: Boolean, conteudo: @Composable () -> Unit) {
        AmigoOcultoTheme(escuro = escuro) {
            Surface(color = MaterialTheme.colorScheme.surface) {
                Box(modifier = Modifier.testTag("letreiro").padding(MARGEM_DP.dp)) { conteudo() }
            }
        }
    }

    private fun bitmap(): Bitmap = compose.onNodeWithTag("letreiro").paraBitmap(temporarios.novaCaptura())

    @Test
    fun cintilar_segue_os_pontos_do_design_system() {
        val tabela = listOf(0 to 0f, 60 to 1f, 120 to 0.35f, 200 to 1f, 300 to 0.6f, 420 to 1f, 900 to 1f)
        tabela.forEach { (ms, alfa) ->
            assertEquals("alfa em $ms ms", alfa, NeonSignDefaults.alfaDoCintilar(ms / 900f), 0.001f)
        }
        // Entre os pontos a curva é linear: no meio de 60 → 120 o alfa é a média de 1 e 0,35.
        assertEquals(0.675f, NeonSignDefaults.alfaDoCintilar(90f / 900f), 0.001f)
        // Os três apagões acontecem uma vez só, nos 420 ms iniciais: depois disso o alfa fica em 1.
        (420..900 step 40).forEach { assertEquals(1f, NeonSignDefaults.alfaDoCintilar(it / 900f), 0.001f) }
    }

    @Test
    fun as_camadas_do_brilho_aceso_sao_as_do_token() {
        compose.setContent {
            AmigoOcultoTheme(escuro = true) {
                val sinal = camadasDoBrilho(AmigoTheme.glow.sign)
                val heroi = camadasDoBrilho(AmigoTheme.glow.hero)
                assertEquals(listOf(2.dp, 10.dp, 24.dp), sinal.map { it.raio })
                assertEquals(listOf(0.9f, 0.6f, 0.35f), sinal.map { it.alfa })
                assertEquals(listOf(3.dp, 16.dp, 40.dp), heroi.map { it.raio })
                assertEquals(listOf(0.95f, 0.65f, 0.4f), heroi.map { it.alfa })
            }
        }
        compose.waitForIdle()
    }

    @Test
    fun o_letreiro_e_um_titulo_e_o_texto_e_lido_uma_vez() {
        montar(escuro = true)
        compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading)).assertCountEquals(1)
        compose.onAllNodes(hasText("Sua vez")).assertCountEquals(1)
    }

    /** Pixels de [bm] longe do texto (fora da caixa dele com [folga] px de margem) que não são o [fundo]. */
    private fun brilhoForaDoTexto(bm: Bitmap, texto: Color, fundo: Color, folga: Int): Int {
        val caixa = caixaDoTexto(bm, texto)
        var achados = 0
        for (y in 0 until bm.height) {
            for (x in 0 until bm.width) {
                val dentroEmX = x >= caixa[0] - folga && x <= caixa[2] + folga
                val dentroEmY = y >= caixa[1] - folga && y <= caixa[3] + folga
                val dentro = dentroEmX && dentroEmY
                if (!dentro && distancia(bm.getPixel(x, y), fundo) > LIMIAR_DE_COR) achados++
            }
        }
        return achados
    }

    /** Caixa `[esq, topo, dir, base]` dos pixels da cor do [texto]. */
    private fun caixaDoTexto(bm: Bitmap, texto: Color): IntArray {
        val caixa = intArrayOf(bm.width, bm.height, -1, -1)
        for (y in 0 until bm.height) {
            for (x in 0 until bm.width) {
                if (distancia(bm.getPixel(x, y), texto) <= LIMIAR_DE_TEXTO) {
                    caixa[0] = minOf(caixa[0], x)
                    caixa[1] = minOf(caixa[1], y)
                    caixa[2] = max(caixa[2], x)
                    caixa[3] = max(caixa[3], y)
                }
            }
        }
        assertTrue("o texto não apareceu na captura", caixa[2] >= 0)
        return caixa
    }

    private fun contar(bm: Bitmap, cor: Color, tolerancia: Int = LIMIAR_DE_TEXTO): Int {
        var n = 0
        for (y in 0 until bm.height) {
            for (x in 0 until bm.width) {
                if (distancia(bm.getPixel(x, y), cor) <= tolerancia) n++
            }
        }
        return n
    }

    private fun distancia(argb: Int, cor: Color): Int {
        val c = cor.toArgb()
        return maxOf(
            abs(((argb shr 16) and 0xFF) - ((c shr 16) and 0xFF)),
            abs(((argb shr 8) and 0xFF) - ((c shr 8) and 0xFF)),
            abs((argb and 0xFF) - (c and 0xFF)),
        )
    }

    @Test
    fun no_escuro_o_letreiro_esta_aceso_com_brilho_que_vaza_para_fora_do_texto() {
        montar(escuro = true)
        val bm = bitmap()
        val fundo = AmigoDarkColors.surface
        val vazamento = brilhoForaDoTexto(bm, AmigoDarkExtras.letreiroPrimary, fundo, folga = 12)
        assertTrue("o brilho aceso tinge a vizinhança do texto (blur 24 dp): $vazamento px", vazamento > 400)
    }

    @Test
    fun no_claro_o_letreiro_e_pintado_com_sombra_dura_e_sem_blur() {
        montar(escuro = false, tubo = false)
        val bm = bitmap()
        val texto = AmigoLightExtras.letreiroPrimary
        val sombra = AmigoLightExtras.glowPrimary
        assertTrue("a sombra pintada tem pixels da cor exata do brilho: ${contar(bm, sombra)}", contar(bm, sombra) > 80)
        // Sem blur: nada tinge a vizinhança além do deslocamento de 2 dp (4 px no xhdpi) da sombra.
        val vazamento = brilhoForaDoTexto(bm, texto, AmigoLightColors.surface, folga = 8)
        assertEquals("sombra dura não vaza além do deslocamento", 0, vazamento)
    }

    @Test
    fun com_economia_de_bateria_o_letreiro_e_plano_com_contorno_nos_quatro_lados_e_sem_blur() {
        economiaDeBateria(true)
        montar(escuro = true)
        val bm = bitmap()
        val texto = AmigoDarkExtras.letreiroPrimary
        val contorno = AmigoDarkExtras.glowPrimary
        val caixa = caixaDoTexto(bm, texto)
        assertTrue("contorno na cor do brilho: ${contar(bm, contorno)}", contar(bm, contorno) > 200)
        // O contorno aparece acima do texto (a sombra pintada só aparece embaixo e à direita).
        val linhaAcima = (caixa[1] - 3).coerceAtLeast(0)
        val acima = (caixa[0]..caixa[2]).count { distancia(bm.getPixel(it, linhaAcima), contorno) <= LIMIAR_DE_TEXTO }
        assertTrue("contorno acima do texto: $acima px", acima > 5)
    }

    /** Brilho máximo (luminância) de todos os pixels, para medir o alfa do letreiro durante a entrada. */
    private fun luminanciaMaxima(bm: Bitmap): Int {
        var maximo = 0
        for (y in 0 until bm.height) {
            for (x in 0 until bm.width) {
                val p = bm.getPixel(x, y)
                maximo = max(maximo, ((p shr 16) and 0xFF) + ((p shr 8) and 0xFF) + (p and 0xFF))
            }
        }
        return maximo
    }

    private fun medirEntrada(escuro: Boolean, instantes: List<Long>): List<Int> {
        compose.mainClock.autoAdvance = false
        montar(escuro = escuro, animar = true)
        var passado = 0L
        return instantes.map { instante ->
            compose.mainClock.advanceTimeBy(instante - passado)
            passado = instante
            luminanciaMaxima(bitmap())
        }
    }

    @Test
    fun no_escuro_a_entrada_cintila_uma_vez_e_acende() {
        removerAnimacoes(false)
        val m = medirEntrada(escuro = true, instantes = listOf(70L, 125L, 210L, 300L, 460L, 1_000L))
        assertTrue("sobe, cai, sobe, cai e fica aceso: $m", m[0] > m[1] && m[1] < m[2] && m[2] > m[3] && m[3] < m[4])
        assertEquals("depois de 900 ms fica estável", m[4], m[5])
    }

    @Test
    fun com_remover_animacoes_o_letreiro_aparece_em_fade_sem_cintilar() {
        removerAnimacoes(true)
        val m = medirEntrada(escuro = true, instantes = listOf(30L, 60L, 90L, 130L, 400L))
        assertTrue("só sobe, nunca apaga de novo: $m", m.zipWithNext().all { (a, b) -> a <= b })
        assertEquals("fade de 120 ms termina", m[3], m[4])
    }

    @Test
    fun a_escala_nao_linear_do_android_14_ja_fica_abaixo_de_um_e_meio() {
        montar(escuro = false)
        val normal = alturaDoTexto()
        fonteDoTeste = 2f
        compose.waitForIdle()
        val razao = alturaDoTexto() / normal
        assertTrue("a 200 % não linear o letreiro cresce menos que 1,5×: $razao", razao > 1f && razao <= 1.5f)
    }

    private fun alturaDoTexto(): Float = compose.onNodeWithText("Sua vez").getUnclippedBoundsInRoot().height.value

    @Test
    fun capturas_do_letreiro_aceso_pintado_e_plano() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeLetreiros() }
        bancada.percorrer("letreiro") {
            compose.assertTextosInteiros()
            val titulos = compose.onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsProperties.Heading))
            titulos.assertCountEquals(4)
        }
    }

    @Test
    fun capturas_do_letreiro_plano() {
        economiaDeBateria(true)
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeLetreiros() }
        bancada.percorrer("letreiro-plano") { compose.assertTextosInteiros() }
    }

    private companion object {
        const val MARGEM_DP = 40
        const val LIMIAR_DE_COR = 6
        const val LIMIAR_DE_TEXTO = 16
    }
}
