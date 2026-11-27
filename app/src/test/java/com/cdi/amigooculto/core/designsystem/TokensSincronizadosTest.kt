package com.cdi.amigooculto.core.designsystem

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.architecture.VerificadorDeArquitetura
import com.cdi.amigooculto.core.designsystem.TokensJson.argbDoPapel
import com.cdi.amigooculto.core.designsystem.TokensJson.camel
import com.cdi.amigooculto.core.designsystem.TokensJson.coresDe
import com.cdi.amigooculto.core.designsystem.TokensJson.secao
import com.cdi.amigooculto.core.designsystem.theme.AmigoColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoComponentColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoElevation
import com.cdi.amigooculto.core.designsystem.theme.AmigoGlow
import com.cdi.amigooculto.core.designsystem.theme.AmigoLayout
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoMotion
import com.cdi.amigooculto.core.designsystem.theme.AmigoRadius
import com.cdi.amigooculto.core.designsystem.theme.AmigoSpacing
import com.cdi.amigooculto.core.designsystem.theme.AmigoState
import com.cdi.amigooculto.core.designsystem.theme.GlowLevel
import com.cdi.amigooculto.core.designsystem.theme.Paleta
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * ADR-10: o tema é mapeado à mão, e este teste lê `.factory/tokens.json` e compara cada entrada, claro e escuro.
 * Um token novo no JSON sem binding quebra aqui, com o nome dele na mensagem.
 */
class TokensSincronizadosTest {
    private val temas = listOf(
        Tema("light", AmigoLightColors, AmigoLightExtras),
        Tema("dark", AmigoDarkColors, AmigoDarkExtras),
    )

    private class Tema(val nome: String, val esquema: ColorScheme, val extras: AmigoColors)

    private val raiz get() = TokensJson.raiz

    @Test
    fun o_json_nao_ganhou_uma_secao_sem_binding() {
        val conhecidas = setOf(
            "\$meta",
            "palette",
            "color",
            "component",
            "font",
            "type",
            "space",
            "radius",
            "elevation",
            "glow",
            "state",
            "motion",
            "breakpoint",
            "layout",
        )
        assertEquals("seção nova em tokens.json sem binding no tema", conhecidas, raiz.keys)
    }

    @Test
    fun cada_papel_de_cor_do_json_tem_binding_claro_e_escuro() {
        val papeis = secao("color").keys
        assertEquals(74, papeis.size)
        temas.forEach { tema ->
            val doEsquema = coresDe(tema.esquema)
            val dosExtras = coresDe(tema.extras)
            papeis.forEach { papel ->
                val propriedade = camel(papel)
                val cor = doEsquema[propriedade] ?: dosExtras[propriedade]
                assertTrue("papel '$papel' sem binding no tema ${tema.nome}", cor != null)
                assertEquals(
                    "papel '$papel' difere do tokens.json (${tema.nome})",
                    argbDoPapel(papel, tema.nome).toUInt().toString(RADIX_HEX),
                    cor!!.argb().toUInt().toString(RADIX_HEX),
                )
            }
        }
    }

    @Test
    fun background_e_on_background_seguem_surface_e_on_surface() {
        temas.forEach { tema ->
            assertEquals(tema.esquema.surface, tema.esquema.background)
            assertEquals(tema.esquema.onSurface, tema.esquema.onBackground)
        }
    }

    @Test
    fun nenhum_papel_do_colorscheme_fica_no_padrao_do_material() {
        val ligados = secao("color").keys.map(::camel).toSet() + setOf("background", "onBackground")
        temas.forEach { tema ->
            val doEsquema = coresDe(tema.esquema).keys
            assertEquals(
                "parâmetro do ColorScheme (${tema.nome}) sem papel no tokens.json: fica no padrão do Material",
                emptySet<String>(),
                doEsquema - ligados,
            )
        }
        // O padrão do Material é roxo (primary 0xFF6650A4 claro / 0xFFD0BCFF escuro): nenhum dos dois pode sobrar.
        assertTrue(AmigoLightColors.primary != lightColorScheme().primary)
        assertTrue(AmigoDarkColors.primary != darkColorScheme().primary)
        assertTrue(AmigoLightColors.surface != lightColorScheme().surface)
        assertTrue(AmigoDarkColors.surface != darkColorScheme().surface)
    }

    @Test
    fun cada_token_de_componente_tem_binding_e_resolve_para_o_papel_do_json() {
        val componentes = secao("component")
        assertEquals(72, componentes.size)
        temas.forEach { tema ->
            val cores = coresDe(AmigoComponentColors(tema.esquema, tema.extras))
            componentes.forEach { (token, papel) ->
                val cor = cores[camel(token)]
                assertTrue("component.$token sem binding (${tema.nome})", cor != null)
                assertEquals(
                    "component.$token difere de color.${papel.jsonPrimitive.content} (${tema.nome})",
                    argbDoPapel(papel.jsonPrimitive.content, tema.nome).toUInt().toString(RADIX_HEX),
                    cor!!.argb().toUInt().toString(RADIX_HEX),
                )
            }
        }
    }

    @Test
    fun cada_primitiva_da_paleta_tem_binding_e_so_o_tema_a_referencia() {
        val rampas = secao("palette").filterKeys { !it.startsWith("\$") }
        val esperadas = rampas.flatMap { (rampa, tons) ->
            tons.jsonObject.map { (tom, hex) -> "$rampa.$tom" to hex.jsonPrimitive.content }
        }.toMap()
        assertEquals(esperadas.keys, Paleta.todas.keys)
        esperadas.forEach { (chave, hex) ->
            assertEquals("palette.$chave", TokensJson.argb(hex), Paleta.todas.getValue(chave).argb())
        }

        val base = File(requireNotNull(System.getProperty("amigo.src.main")))
        val fontes = VerificadorDeArquitetura.lerFontes(base)
        val permitidos = setOf("core/designsystem/theme/Paleta.kt", "core/designsystem/theme/Cores.kt")
        val intrusos = fontes
            .filter { it.caminho !in permitidos }
            .filter { Regex("\\bPaleta\\b").containsMatchIn(VerificadorDeArquitetura.semComentarios(it.conteudo)) }
            .map { it.caminho }
        assertEquals("primitiva da paleta fora de Paleta.kt/Cores.kt (DS §3.6)", emptyList<String>(), intrusos)
    }

    @Test
    fun space_e_radius_batem_com_o_json() {
        val e = AmigoSpacing()
        assertDps(
            "space",
            secao("space"),
            "0" to e.s0,
            "1" to e.s1,
            "2" to e.s2,
            "3" to e.s3,
            "4" to e.s4,
            "5" to e.s5,
            "6" to e.s6,
            "8" to e.s8,
            "10" to e.s10,
            "12" to e.s12,
            "16" to e.s16,
        )

        val r = AmigoRadius()
        assertDps(
            "radius",
            secao("radius"),
            "none" to r.none,
            "xs" to r.xs,
            "sm" to r.sm,
            "md" to r.md,
            "lg" to r.lg,
            "xl" to r.xl,
            "full" to r.full,
        )
    }

    @Test
    fun elevation_tem_sombra_no_claro_e_container_por_tom_no_escuro() {
        val niveis = secao("elevation")
        assertEquals(setOf("0", "1", "2", "3", "4"), niveis.keys)
        niveis.forEach { (nivel, token) ->
            val n = nivel.toInt()
            val dp = token.jsonObject.getValue("dp").jsonPrimitive.content.toFloat()
            assertEquals("elevation.$nivel claro", dp, AmigoElevation(escuro = false).sombra(n).value, 0f)
            assertEquals("elevation.$nivel no escuro", 0f, AmigoElevation(escuro = true).sombra(n).value, 0f)
            val papel = token.jsonObject.getValue("dark").jsonPrimitive.content
            assertEquals(
                "elevation.$nivel escuro = $papel",
                coresDe(AmigoDarkColors).getValue(camel(papel)),
                AmigoElevation(escuro = true).containerEscuro(n, AmigoDarkColors),
            )
        }
    }

    @Test
    fun glow_bate_com_o_json() {
        val glow = secao("glow")
        val g = AmigoGlow()
        val niveis = mapOf("soft" to g.soft, "sign" to g.sign, "hero" to g.hero)
        assertEquals(niveis.keys, glow.keys - setOf("\$doc", "flat"))
        niveis.forEach { (nome, nivel) -> conferirNivelDeBrilho(nome, glow.getValue(nome).jsonObject, nivel) }
        val flat = glow.getValue("flat").jsonObject
        assertEquals(flat.getValue("stroke").jsonPrimitive.content.toFloat(), g.flatStroke.value, 0f)
        assertEquals(flat.getValue("haloRadius").jsonPrimitive.content.toFloat(), g.flatHaloRadius, 0f)
        val alfa = flat.getValue("haloAlpha").jsonObject
        assertEquals(alfa.getValue("dark").jsonPrimitive.content.toFloat(), g.flatHaloAlpha(escuro = true), 0f)
        assertEquals(alfa.getValue("light").jsonPrimitive.content.toFloat(), g.flatHaloAlpha(escuro = false), 0f)
    }

    private fun conferirNivelDeBrilho(nome: String, json: JsonObject, nivel: GlowLevel) {
        val escuro = json.getValue("dark").jsonObject
        assertEquals("glow.$nome blur", numeros(escuro.getValue("blur").jsonArray), nivel.blurs.map { it.value })
        assertEquals("glow.$nome alfa", numeros(escuro.getValue("alpha").jsonArray), nivel.alphas)
        val deslocamento = numeros(json.getValue("light").jsonObject.getValue("offset").jsonArray)
        assertEquals("glow.$nome deslocamento", deslocamento, listOf(nivel.offsetX.value, nivel.offsetY.value))
    }

    @Test
    fun state_bate_com_o_json() {
        val e = AmigoState()
        val estados = mapOf(
            "hover" to e.hover,
            "focus" to e.focus,
            "pressed" to e.pressed,
            "dragged" to e.dragged,
            "disabledContent" to e.disabledContent,
            "disabledContainer" to e.disabledContainer,
        )
        assertEquals(estados.keys, secao("state").keys)
        estados.forEach { (nome, valor) ->
            assertEquals("state.$nome", secao("state").getValue(nome).jsonPrimitive.content.toFloat(), valor, 0f)
        }
    }

    @Test
    fun motion_bate_com_o_json_e_reduzir_colapsa_so_o_que_o_json_manda() {
        val motion = secao("motion")
        val m = AmigoMotion()
        val duracoes = duracoesPorNome(m)
        val json = motion.getValue("duration").jsonObject
        assertEquals(duracoes.keys, json.keys)
        duracoes.forEach { (nome, ms) ->
            assertEquals("duration.$nome", json.getValue(nome).jsonPrimitive.content.toInt(), ms)
        }
        val curvas = mapOf(
            "standard" to m.standard,
            "decelerate" to m.decelerate,
            "accelerate" to m.accelerate,
            "emphasizedDecelerate" to m.emphasizedDecelerate,
            "emphasizedAccelerate" to m.emphasizedAccelerate,
        )
        val easings = motion.getValue("easing").jsonObject
        assertEquals(curvas.keys, easings.keys)
        curvas.forEach { (nome, curva) ->
            val n = Regex("-?[0-9.]+").findAll(easings.getValue(nome).jsonPrimitive.content)
                .map { it.value.toFloat() }.toList()
            assertEquals("easing.$nome", CubicBezierEasing(n[0], n[1], n[2], n[3]), curva)
        }
        val molas = motion.getValue("spring").jsonObject
        assertEquals(setOf("reveal", "press"), molas.keys)
        assertEquals(mola(molas, "reveal"), m.springReveal<Float>())
        assertEquals(mola(molas, "press"), m.springPress<Float>())

        val reduzido = duracoesPorNome(AmigoMotion(reduceMotion = true))
        val reduce = motion.getValue("reduce").jsonObject
        reduce.getValue("collapseToZero").jsonArray.map { it.jsonPrimitive.content }.forEach {
            assertEquals("reduzir: $it colapsa a 0", 0, reduzido.getValue(it))
        }
        reduce.getValue("keep").jsonArray.map { it.jsonPrimitive.content }.forEach {
            assertTrue("reduzir: $it fica, até 120 ms", reduzido.getValue(it) in 1..FADE_MAXIMO_MS)
        }
    }

    private fun duracoesPorNome(m: AmigoMotion) = mapOf(
        "instant" to m.instant,
        "fade" to m.fade,
        "fast" to m.fast,
        "base" to m.base,
        "slow" to m.slow,
        "reveal" to m.reveal,
        "flicker" to m.flicker,
        "hint" to m.hint,
    )

    private fun mola(molas: JsonObject, nome: String) = androidx.compose.animation.core.spring<Float>(
        dampingRatio = molas.getValue(nome).jsonObject.getValue("dampingRatio").jsonPrimitive.content.toFloat(),
        stiffness = molas.getValue(nome).jsonObject.getValue("stiffness").jsonPrimitive.content.toFloat(),
    )

    @Test
    fun layout_e_breakpoint_batem_com_o_json() {
        val l = AmigoLayout()
        val json = secao("layout")
        assertDps(
            "layout",
            JsonObject(json - "raspadinhaAspect"),
            "gutterNarrow" to l.gutterNarrow,
            "gutter" to l.gutter,
            "gutterMedium" to l.gutterMedium,
            "narrowBelow" to l.narrowBelow,
            "contentMax" to l.contentMax,
            "touchTarget" to l.touchTarget,
            "buttonHeight" to l.buttonHeight,
            "buttonHeightCompact" to l.buttonHeightCompact,
            "appBar" to l.appBar,
            "bottomBarPadding" to l.bottomBarPadding,
            "raspadinhaMaxWidth" to l.raspadinhaMaxWidth,
        )
        val proporcao = json.getValue("raspadinhaAspect").jsonPrimitive.content.split(':').map { it.toFloat() }
        assertEquals(proporcao[0] / proporcao[1], l.raspadinhaAspect, 0f)

        assertDps(
            "breakpoint",
            secao("breakpoint"),
            "compact" to l.breakpointCompact,
            "medium" to l.breakpointMedium,
            "expanded" to l.breakpointExpanded,
        )
    }

    @Test
    fun fonte_do_json_tem_as_duas_familias_do_design_system() {
        val fontes = secao("font")
        assertEquals(setOf("display", "body"), fontes.keys)
        assertEquals("Righteous", fontes.getValue("display").jsonObject.getValue("name").jsonPrimitive.content)
        assertEquals("Lexend", fontes.getValue("body").jsonObject.getValue("name").jsonPrimitive.content)
    }

    private fun assertDps(secao: String, json: JsonObject, vararg valores: Pair<String, Dp>) {
        assertEquals("$secao: chaves do JSON sem binding", valores.map { it.first }.toSet(), json.keys)
        valores.forEach { (nome, dp) ->
            assertEquals("$secao.$nome", json.getValue(nome).jsonPrimitive.content.toFloat().dp, dp)
        }
    }

    private fun numeros(array: JsonArray) = array.map { it.jsonPrimitive.content.toFloat() }

    private companion object {
        const val RADIX_HEX = 16
        const val FADE_MAXIMO_MS = 120
    }
}
