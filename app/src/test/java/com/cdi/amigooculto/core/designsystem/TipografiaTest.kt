package com.cdi.amigooculto.core.designsystem

import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.ResourceFont
import com.cdi.amigooculto.R
import com.cdi.amigooculto.architecture.VerificadorDeArquitetura
import com.cdi.amigooculto.core.designsystem.TokensJson.secao
import com.cdi.amigooculto.core.designsystem.theme.AmigoFontes
import com.cdi.amigooculto.core.designsystem.theme.AmigoType
import com.cdi.amigooculto.core.designsystem.theme.AmigoTypography
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.security.MessageDigest

/** DS §4.1 e check 3: cada estilo bate com a tabela do `tokens.json`; as fontes são as de `res/font/`, sem download. */
@OptIn(ExperimentalTextApi::class)
class TipografiaTest {
    private val estilos: Map<String, TextStyle> = AmigoTypography.let { t: Typography ->
        mapOf(
            "displayLarge" to t.displayLarge,
            "displayMedium" to t.displayMedium,
            "displaySmall" to t.displaySmall,
            "headlineLarge" to t.headlineLarge,
            "headlineMedium" to t.headlineMedium,
            "headlineSmall" to t.headlineSmall,
            "titleLarge" to t.titleLarge,
            "titleMedium" to t.titleMedium,
            "titleSmall" to t.titleSmall,
            "bodyLarge" to t.bodyLarge,
            "bodyMedium" to t.bodyMedium,
            "bodySmall" to t.bodySmall,
            "labelLarge" to t.labelLarge,
            "labelMedium" to t.labelMedium,
            "labelSmall" to t.labelSmall,
            "revealName" to AmigoType().revealName,
        )
    }

    private val familias = mapOf("display" to AmigoFontes.Righteous, "body" to AmigoFontes.Lexend)

    @Test
    fun os_16_estilos_do_json_tem_binding_e_batem_com_a_tabela() {
        val json = secao("type")
        assertEquals("estilo novo no tokens.json sem binding", estilos.keys, json.keys)
        json.forEach { (nome, token) ->
            val estilo = estilos.getValue(nome)
            fun campo(chave: String) = token.jsonObject.getValue(chave).jsonPrimitive.content
            assertEquals("$nome família", familias.getValue(campo("family")), estilo.fontFamily)
            assertEquals("$nome sp", campo("size").toFloat(), estilo.fontSize.value, 0f)
            assertEquals("$nome linha", campo("lineHeight").toFloat(), estilo.lineHeight.value, 0f)
            assertEquals("$nome peso", FontWeight(campo("weight").toInt()), estilo.fontWeight)
            assertEquals("$nome tracking", campo("tracking").toFloat(), estilo.letterSpacing.value, 0f)
        }
    }

    @Test
    fun righteous_so_nos_tres_displays_e_lexend_no_resto() {
        val display = setOf("displayLarge", "displayMedium", "displaySmall")
        estilos.forEach { (nome, estilo) ->
            val esperada = if (nome in display) AmigoFontes.Righteous else AmigoFontes.Lexend
            assertEquals(nome, esperada, estilo.fontFamily)
        }
    }

    @Test
    fun as_familias_vem_de_res_font_com_o_eixo_wght_nos_cinco_pesos() {
        assertEquals(listOf(R.font.righteous_regular), recursos(AmigoFontes.Righteous))
        assertEquals(List(PESOS.size) { R.font.lexend_variable }, recursos(AmigoFontes.Lexend))

        val fontes = (AmigoFontes.Lexend as List<*>).filterIsInstance<ResourceFont>()
        assertEquals(PESOS.map { FontWeight(it) }, fontes.map { it.weight })
        fontes.forEach { fonte ->
            val eixos = fonte.variationSettings.settings
            assertEquals("um eixo por fonte", 1, eixos.size)
            assertEquals("wght", eixos.single().axisName)
            assertEquals(fonte.weight.weight.toFloat(), eixos.single().toVariationValue(null), 0f)
        }
        val pesosDoJson = secao("font").getValue("body").jsonObject.getValue("weights").jsonArray
        assertEquals(PESOS, pesosDoJson.map { it.jsonPrimitive.content.toInt() })
    }

    @Test
    fun as_fontes_embutidas_sao_as_originais_do_design_system_e_as_licencas_vao_junto() {
        val raiz = File(requireNotNull(System.getProperty("amigo.tokens"))).parentFile.parentFile
        val originais = File(raiz, "docs/design/TASK-002/fonts")
        val res = File(raiz, "app/src/main/res/font")
        mapOf(
            "Righteous-Regular.ttf" to "righteous_regular.ttf",
            "Lexend-Variable.ttf" to "lexend_variable.ttf",
        ).forEach { (original, copia) ->
            assertEquals(copia, sha256(File(originais, original)), sha256(File(res, copia)))
        }
        listOf("OFL-Righteous.txt", "OFL-Lexend.txt").forEach {
            val licenca = File(raiz, "app/src/main/assets/licenses/$it")
            assertTrue("$it ausente em assets/licenses", licenca.isFile && licenca.length() > 0L)
        }
    }

    @Test
    fun nenhuma_fonte_e_baixada() {
        val raiz = File(requireNotNull(System.getProperty("amigo.tokens"))).parentFile.parentFile
        val fontes = VerificadorDeArquitetura.lerFontes(File(requireNotNull(System.getProperty("amigo.src.main"))))
        val proibido = Regex("fontProviderAuthority|GoogleFont|ui-text-google-fonts|FontProvider|downloadable")
        val achados = fontes.filter { proibido.containsMatchIn(VerificadorDeArquitetura.semComentarios(it.conteudo)) }
        assertEquals(emptyList<String>(), achados.map { it.caminho })
        listOf("app/build.gradle.kts", "gradle/libs.versions.toml", "app/src/main/AndroidManifest.xml").forEach {
            val texto = File(raiz, it).readText()
            assertTrue("$it referencia fonte baixável", !proibido.containsMatchIn(texto))
        }
        assertTrue(
            "res/font não pode ter XML de fonte baixável",
            File(raiz, "app/src/main/res/font").listFiles().orEmpty().none { it.extension == "xml" },
        )
    }

    private fun recursos(familia: FontFamily): List<Int> =
        (familia as List<*>).filterIsInstance<Font>().map { (it as ResourceFont).resId }

    private fun sha256(arquivo: File): String =
        MessageDigest.getInstance("SHA-256").digest(arquivo.readBytes()).joinToString("") { "%02x".format(it) }

    private companion object {
        val PESOS = listOf(400, 500, 600, 700, 800)
    }
}
