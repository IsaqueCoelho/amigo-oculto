package com.cdi.amigooculto

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Path
import android.graphics.RectF
import android.graphics.drawable.AdaptiveIconDrawable
import android.graphics.drawable.Drawable
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.GraphicsMode
import java.io.File
import kotlin.math.hypot

/**
 * O ícone adaptativo (tela 14, check 15): as três camadas ligadas ao manifesto, a frente inteira dentro da zona
 * segura de 66 dp e a camada monocromática com a mesma silhueta. As máscaras círculo e squircle de
 * `prototype/icone.html` (janela de 72 dp no centro da camada de 108 dp) são gravadas em `build/outputs/roborazzi/`.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class IconeAdaptativoTest {
    private val contexto: Context = ApplicationProvider.getApplicationContext()

    private fun camada(id: Int): Drawable = requireNotNull(contexto.getDrawable(id)).mutate()

    private fun pintar(camada: Drawable): Bitmap {
        val bitmap = Bitmap.createBitmap(LADO_PX, LADO_PX, Bitmap.Config.ARGB_8888)
        camada.setBounds(0, 0, LADO_PX, LADO_PX)
        camada.draw(Canvas(bitmap))
        return bitmap
    }

    /** Pixels com alguma tinta que ficam fora do círculo de [diametroDp] centrado na camada de 108 dp. */
    private fun foraDoCirculo(bitmap: Bitmap, diametroDp: Int): List<String> {
        val pixels = IntArray(LADO_PX * LADO_PX)
        bitmap.getPixels(pixels, 0, LADO_PX, 0, 0, LADO_PX, LADO_PX)
        val centro = LADO_PX / 2f
        val raio = diametroDp / 2f * ESCALA
        return pixels.withIndex()
            .filter { (_, cor) -> (cor ushr ALPHA_SHIFT) != 0 }
            .filter { (indice, _) ->
                hypot((indice % LADO_PX) + 0.5f - centro, (indice / LADO_PX) + 0.5f - centro) > raio + TOLERANCIA_PX
            }
            .map { (indice, _) -> "(${indice % LADO_PX}, ${indice / LADO_PX})" }
    }

    private fun comTinta(bitmap: Bitmap): Int {
        val pixels = IntArray(LADO_PX * LADO_PX)
        bitmap.getPixels(pixels, 0, LADO_PX, 0, 0, LADO_PX, LADO_PX)
        return pixels.count { (it ushr ALPHA_SHIFT) != 0 }
    }

    @Test
    fun o_launcher_usa_o_adaptativo_com_fundo_frente_e_monocromatico() {
        val icone = contexto.getDrawable(R.mipmap.ic_launcher)
        assertTrue("ic_launcher é adaptativo", icone is AdaptiveIconDrawable)
        val adaptativo = icone as AdaptiveIconDrawable
        assertNotNull("fundo", adaptativo.background)
        assertNotNull("frente", adaptativo.foreground)
        assertNotNull("camada monocromática (ícone temático)", adaptativo.monochrome)
        val redondo = contexto.getDrawable(R.mipmap.ic_launcher_round)
        assertTrue("o ícone redondo também é adaptativo", redondo is AdaptiveIconDrawable)
    }

    @Test
    fun a_frente_inteira_cabe_na_zona_segura_de_66_dp() {
        val frente = pintar(camada(R.drawable.ic_launcher_foreground))
        assertTrue("a frente tem desenho", comTinta(frente) > 0)
        val fora = foraDoCirculo(frente, ZONA_SEGURA_DP)
        assertEquals("pixels da frente fora do círculo de 66 dp", emptyList<String>(), fora)
    }

    @Test
    fun o_monocromatico_tem_a_silhueta_da_frente_dentro_da_zona_segura() {
        val mono = pintar(camada(R.drawable.ic_launcher_monochrome))
        val frente = pintar(camada(R.drawable.ic_launcher_foreground))
        assertTrue("o monocromático tem desenho", comTinta(mono) > 0)
        val fora = foraDoCirculo(mono, ZONA_SEGURA_DP)
        assertEquals("pixels do monocromático fora de 66 dp", emptyList<String>(), fora)
        val razao = comTinta(mono).toFloat() / comTinta(frente)
        assertTrue("a silhueta tem a área da frente (razão $razao)", razao in 0.9f..1.1f)
    }

    @Test
    fun o_fundo_cobre_a_camada_inteira_sem_transparencia() {
        val fundo = pintar(camada(R.drawable.ic_launcher_background))
        assertEquals("pixels do fundo com tinta", LADO_PX * LADO_PX, comTinta(fundo))
    }

    @Test
    fun grava_as_mascaras_circulo_e_squircle_do_prototipo() {
        val fundo = pintar(camada(R.drawable.ic_launcher_background))
        val frente = pintar(camada(R.drawable.ic_launcher_foreground))
        val camadas = Bitmap.createBitmap(LADO_PX, LADO_PX, Bitmap.Config.ARGB_8888).also {
            Canvas(it).apply {
                drawBitmap(fundo, 0f, 0f, null)
                drawBitmap(frente, 0f, 0f, null)
            }
        }
        val pasta = File("build/outputs/roborazzi").apply { mkdirs() }
        // A janela visível é a de 72 dp no centro, como o `.mask` do protótipo (camada em 133,3 %).
        val lado = JANELA_DP * ESCALA
        val canto = (LADO_PX - lado) / 2
        listOf(
            "circulo" to Path().apply { addOval(RectF(0f, 0f, lado.toFloat(), lado.toFloat()), Path.Direction.CW) },
            "squircle" to Path().apply {
                val raio = lado * RAIO_SQUIRCLE
                addRoundRect(RectF(0f, 0f, lado.toFloat(), lado.toFloat()), raio, raio, Path.Direction.CW)
            },
        ).forEach { (nome, mascara) ->
            val saida = Bitmap.createBitmap(lado, lado, Bitmap.Config.ARGB_8888)
            Canvas(saida).apply {
                clipPath(mascara)
                drawBitmap(camadas, -canto.toFloat(), -canto.toFloat(), null)
            }
            File(pasta, "icone-$nome.png").outputStream().use { saida.compress(Bitmap.CompressFormat.PNG, 100, it) }
            assertEquals("o canto da máscara $nome fica transparente", 0, saida.getPixel(0, 0) ushr ALPHA_SHIFT)
            val alfaDoCentro = saida.getPixel(lado / 2, lado / 2) ushr ALPHA_SHIFT
            assertEquals("o centro da máscara $nome é opaco", OPACO, alfaDoCentro)
        }
    }

    private companion object {
        const val ESCALA = 4
        const val LADO_PX = 108 * ESCALA
        const val ZONA_SEGURA_DP = 66
        const val JANELA_DP = 72
        const val RAIO_SQUIRCLE = 0.3f
        const val TOLERANCIA_PX = 1f
        const val ALPHA_SHIFT = 24
        const val OPACO = 255
    }
}
