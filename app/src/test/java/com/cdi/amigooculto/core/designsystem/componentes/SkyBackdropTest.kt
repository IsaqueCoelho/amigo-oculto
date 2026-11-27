package com.cdi.amigooculto.core.designsystem.componentes

import android.app.Application
import android.graphics.Bitmap
import android.provider.Settings
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.height
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.core.designsystem.theme.AmigoColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoDarkExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightColors
import com.cdi.amigooculto.core.designsystem.theme.AmigoLightExtras
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Fundo de céu (DS §5.3, check 13): o degradê, o sol retrô com cortes, o mar, a borda do calçadão, as zonas de texto e
 * decorativa, a altura que acompanha o conteúdo e o sol que sobe uma vez. Os pixels vêm de capturas Roborazzi.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h2400dp-xhdpi")
class SkyBackdropTest {
    @get:Rule
    val compose = createComposeRule()

    @get:Rule
    val temporarios = TemporaryFolder()

    private val densidade: Float get() = compose.density.density

    private fun removerAnimacoes(ligado: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        Settings.Global.putFloat(
            contexto.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            if (ligado) 0f else 1f,
        )
    }

    private var configuracao by mutableStateOf(ConfigDoCeu())
    private var montado = false

    /**
     * Um céu de [altura] dp de altura e 360 dp de largura, sem texto, marcado como `ceu`. Pode ser chamado de novo no
     * mesmo teste: o conteúdo é montado uma vez e só a configuração troca.
     */
    private fun montar(
        variant: SkyVariant,
        escuro: Boolean = false,
        altura: Dp = ALTURA_DP.dp,
        animar: Boolean = false,
        palmeiras: Boolean = false,
        borda: Boolean = false,
    ) {
        configuracao = ConfigDoCeu(variant, escuro, altura, animar, palmeiras, borda)
        if (!montado) {
            montado = true
            compose.setContent {
                val c = configuracao
                AmigoOcultoTheme(escuro = c.escuro) {
                    Box(modifier = Modifier.width(360.dp).height(c.altura).testTag(CEU)) {
                        SkyBackdrop(
                            variant = c.variant,
                            modifier = Modifier.fillMaxSize(),
                            palmeiras = c.palmeiras,
                            bordaDeCalcadao = c.borda,
                            animateSun = c.animar,
                        )
                    }
                }
            }
        }
        compose.waitForIdle()
    }

    private fun bitmap(): Bitmap = compose.onNodeWithTag(CEU).paraBitmap(temporarios.novaCaptura())

    private fun cores(escuro: Boolean): AmigoColors = if (escuro) AmigoDarkExtras else AmigoLightExtras

    private fun superficie(escuro: Boolean): Color = if (escuro) AmigoDarkColors.surface else AmigoLightColors.surface

    @Test
    fun as_variantes_dizem_onde_o_texto_pode_ficar() {
        assertEquals(0.58f, SkyVariant.Palco.textFraction, 0.0001f)
        assertEquals(0.42f, SkyVariant.Palco.decorativeFraction, 0.0001f)
        assertEquals(0.80f, SkyVariant.PalcoCompacto.textFraction, 0.0001f)
        assertEquals(0.20f, SkyVariant.PalcoCompacto.decorativeFraction, 0.0001f)
        listOf(SkyVariant.Orla, SkyVariant.Nenhum).forEach {
            assertEquals("${it.name} é só fundo", 0f, it.decorativeFraction, 0f)
        }
        assertEquals("o céu de palco tem 4 paradas do degradê", 0.80f, SkyVariant.Palco.horizon, 0f)
        assertEquals(0.90f, SkyVariant.PalcoCompacto.horizon, 0f)
    }

    @Test
    fun o_degrade_do_palco_vai_do_zenite_ao_alto_ao_baixo_e_ao_horizonte() {
        listOf(false, true).forEach { escuro ->
            montar(SkyVariant.Palco, escuro)
            val bm = bitmap()
            val c = cores(escuro)
            val quando = if (escuro) "escuro" else "claro"
            val paradas = listOf(0f to c.skyZenith, 0.45f to c.skyHigh, 0.70f to c.skyLow)
            paradas.forEach { (fracao, esperada) ->
                val real = bm.pixelEm(4f, ALTURA_DP * fracao + 0.25f, densidade)
                assertTrue("$quando a ${fracao * 100} %: $real", distanciaDeCor(real, esperada) <= TOLERANCIA_DE_COR)
            }
            // A 79 % o degradê já está quase no horizonte: mais perto dele que do baixo.
            val perto = bm.pixelEm(4f, ALTURA_DP * 0.79f, densidade)
            assertTrue(
                "$quando a 79 %: mais perto do horizonte que do baixo",
                distanciaDeCor(perto, c.skyHorizon) < distanciaDeCor(perto, c.skyLow),
            )
        }
    }

    @Test
    fun o_sol_do_palco_tem_cortes_horizontais_e_metade_dele_some_no_mar() {
        listOf(false, true).forEach { escuro ->
            montar(SkyVariant.Palco, escuro)
            val bm = bitmap()
            val diametro = ALTURA_DP * 0.40f
            val topo = ALTURA_DP * 0.80f - diametro / 2f
            val ceuDeFundo = { yDp: Float -> bm.pixelEm(4f, yDp, densidade) }
            val meio = 180f
            // Faixa opaca (0 a 28 %): é sol, não céu.
            listOf(0.10f, 0.31f, 0.38f, 0.44f, 0.49f).forEach { fracao ->
                val y = topo + fracao * diametro
                assertTrue(
                    "escuro=$escuro faixa a ${fracao * 100} % é sol: ${bm.pixelEm(meio, y, densidade)}",
                    distanciaEntre(bm.pixelEm(meio, y, densidade), ceuDeFundo(y)) > DIFERENCA_DO_SOL,
                )
            }
            // Cortes (28 a 29,5 %, 34 a 36 %, 40 a 42,5 %, 45,5 a 48 %): mostram o céu de fundo.
            listOf(0.2875f, 0.35f, 0.4125f, 0.4675f).forEach { fracao ->
                val y = topo + fracao * diametro
                assertTrue(
                    "escuro=$escuro corte a ${fracao * 100} % mostra o céu",
                    distanciaEntre(bm.pixelEm(meio, y, densidade), ceuDeFundo(y)) <= TOLERANCIA_DE_COR,
                )
            }
        }
    }

    @Test
    fun a_metade_de_baixo_do_sol_nao_aparece_abaixo_do_horizonte() {
        montar(SkyVariant.Palco)
        val bm = bitmap()
        val horizonte = ALTURA_DP * 0.80f
        // No vão entre duas linhas do mar (a 6 dp do horizonte) o centro e a lateral têm a mesma cor: sem sol.
        val y = horizonte + 6f
        assertTrue(
            "abaixo do horizonte não há sol",
            distanciaEntre(bm.pixelEm(180f, y, densidade), bm.pixelEm(4f, y, densidade)) <= TOLERANCIA_DE_COR,
        )
    }

    @Test
    fun o_mar_tem_uma_linha_a_cada_11_dp() {
        listOf(false, true).forEach { escuro ->
            montar(SkyVariant.Palco, escuro)
            val bm = bitmap()
            val horizonte = ALTURA_DP * 0.80f
            repeat(4) { i ->
                val linha = bm.pixelEm(4f, horizonte + 11f * i + 1f, densidade)
                val vao = bm.pixelEm(4f, horizonte + 11f * i + 6f, densidade)
                assertTrue(
                    "escuro=$escuro linha $i do mar difere do vão: $linha x $vao",
                    distanciaEntre(linha, vao) > DIFERENCA_DO_MAR,
                )
            }
        }
    }

    @Test
    fun o_palco_compacto_tem_horizonte_a_90_por_cento_e_sol_de_20_por_cento() {
        montar(SkyVariant.PalcoCompacto)
        val bm = bitmap()
        val c = cores(false)
        val diametro = ALTURA_DP * 0.20f
        val topo = ALTURA_DP * 0.90f - diametro / 2f
        assertTrue(
            "degradê: alto a 50 %",
            distanciaDeCor(bm.pixelEm(4f, ALTURA_DP * 0.50f + 0.25f, densidade), c.skyHigh) <= TOLERANCIA_DE_COR,
        )
        assertTrue(
            "degradê: baixo a 80 %",
            distanciaDeCor(bm.pixelEm(4f, ALTURA_DP * 0.80f + 0.25f, densidade), c.skyLow) <= TOLERANCIA_DE_COR,
        )
        val yDoSol = topo + 0.10f * diametro
        assertTrue(
            "o sol menor está no horizonte de 90 %",
            distanciaEntre(bm.pixelEm(180f, yDoSol, densidade), bm.pixelEm(4f, yDoSol, densidade)) > DIFERENCA_DO_SOL,
        )
        // Onde o sol de 40 % começaria (a 60 %) ainda é céu: o compacto não tem o sol grande.
        val yDoSolGrande = ALTURA_DP * 0.62f
        assertTrue(
            "sem sol de palco inteiro",
            distanciaEntre(bm.pixelEm(180f, yDoSolGrande, densidade), bm.pixelEm(4f, yDoSolGrande, densidade)) <=
                TOLERANCIA_DE_COR,
        )
    }

    @Test
    fun o_sol_nunca_passa_de_240_dp_no_palco() {
        montar(SkyVariant.Palco, altura = 1_200.dp)
        val bm = bitmap()
        val diametro = 240f
        val topo = 1_200f * 0.80f - diametro / 2f
        val y = topo + 0.27f * diametro
        val fundo = bm.pixelEm(4f, y, densidade)
        val linha = (y * densidade).toInt()
        val colunas = (0 until bm.width).count { distanciaEntre(bm.getPixel(it, linha), fundo) > DIFERENCA_DO_SOL }
        val esperado = 2f * 0.4438f * diametro * densidade
        assertTrue(
            "largura do sol a 27 %: $colunas px, esperado ~$esperado",
            colunas > esperado * 0.9f && colunas < esperado * 1.1f,
        )
    }

    @Test
    fun orla_tem_faixa_de_200_dp_do_zenite_a_superficie_e_o_resto_e_superficie() {
        listOf(false, true).forEach { escuro ->
            montar(SkyVariant.Orla, escuro)
            val bm = bitmap()
            val c = cores(escuro)
            assertTrue(
                "topo é o zênite",
                distanciaDeCor(bm.pixelEm(4f, 0.25f, densidade), c.skyZenith) <= TOLERANCIA_DE_COR,
            )
            val meio = bm.pixelEm(4f, 100f, densidade)
            val esperado = misturar(c.skyZenith, superficie(escuro), 0.5f)
            assertTrue(
                "escuro=$escuro: a 100 dp o degradê está a meio caminho do zênite à superfície: $meio x $esperado",
                distanciaDeCor(meio, esperado) <= TOLERANCIA_DE_COR,
            )
            listOf(205f, 300f, ALTURA_DP - 2f).forEach { y ->
                assertTrue(
                    "escuro=$escuro a $y dp é a superfície",
                    distanciaDeCor(bm.pixelEm(4f, y, densidade), superficie(escuro)) <= TOLERANCIA_DE_COR,
                )
            }
        }
    }

    @Test
    fun sem_ceu_so_ha_superficie() {
        listOf(false, true).forEach { escuro ->
            montar(SkyVariant.Nenhum, escuro)
            val bm = bitmap()
            listOf(0.25f to 0.25f, 180f to 180f, 356f to 356f).forEach { (x, y) ->
                assertTrue(
                    "escuro=$escuro em ($x, $y)",
                    distanciaDeCor(bm.pixelEm(x, y, densidade), superficie(escuro)) <= TOLERANCIA_DE_COR,
                )
            }
        }
    }

    @Test
    fun a_borda_de_ondas_do_calcadao_sobe_10_dp_com_semicirculos_de_20_dp() {
        listOf(false, true).forEach { escuro ->
            montar(SkyVariant.Palco, escuro, borda = true)
            val bm = bitmap()
            val s = superficie(escuro)
            val base = ALTURA_DP
            // No centro de cada semicírculo (x = 10, 30, 50 dp) a onda sobe até 10 dp: 5 dp acima do pé é superfície.
            listOf(10f, 30f, 170f).forEach { x ->
                assertTrue(
                    "escuro=$escuro: centro da onda em x=$x",
                    distanciaDeCor(bm.pixelEm(x, base - 5f, densidade), s) <= TOLERANCIA_DE_COR,
                )
                assertTrue(
                    "escuro=$escuro: o topo da onda em x=$x passa de 8 dp",
                    distanciaDeCor(bm.pixelEm(x, base - 9f, densidade), s) <= TOLERANCIA_DE_COR,
                )
            }
            // No encontro de dois semicírculos (x = 0, 20, 40 dp) a onda tem altura zero: 5 dp acima ainda é mar.
            listOf(1f, 20f, 40f).forEach { x ->
                assertTrue(
                    "escuro=$escuro: vale entre ondas em x=$x",
                    distanciaDeCor(bm.pixelEm(x, base - 5f, densidade), s) > TOLERANCIA_DE_COR,
                )
            }
            // Acima das ondas (11 dp do pé) é só mar.
            assertTrue(
                "escuro=$escuro: acima da onda",
                distanciaDeCor(bm.pixelEm(10f, base - 12f, densidade), s) > TOLERANCIA_DE_COR,
            )
        }
    }

    @Test
    fun sem_a_borda_do_calcadao_o_pe_do_ceu_continua_mar() {
        montar(SkyVariant.Palco, borda = false)
        val bm = bitmap()
        assertTrue(
            "sem borda de ondas",
            distanciaDeCor(bm.pixelEm(10f, ALTURA_DP - 5f, densidade), superficie(false)) > TOLERANCIA_DE_COR,
        )
    }

    @Test
    fun as_palmeiras_so_ocupam_o_piso_decorativo_e_as_laterais() {
        listOf(SkyVariant.Palco, SkyVariant.PalcoCompacto).forEach { variante ->
            montar(variante, palmeiras = false)
            val sem = bitmap()
            montar(variante, palmeiras = true)
            val com = bitmap()
            val zonaDeTexto = (ALTURA_DP * variante.textFraction * densidade).toInt()
            var acimaDoPiso = 0
            var noPiso = 0
            for (y in 0 until com.height) {
                for (x in 0 until com.width) {
                    if (com.getPixel(x, y) != sem.getPixel(x, y)) if (y < zonaDeTexto) acimaDoPiso++ else noPiso++
                }
            }
            assertEquals("${variante.name}: nenhuma palmeira na zona de texto", 0, acimaDoPiso)
            assertTrue("${variante.name}: as palmeiras aparecem no piso ($noPiso px)", noPiso > PIXELS_DE_PALMEIRA)
            val centro = (com.width * 0.3f).toInt()..(com.width * 0.7f).toInt()
            val noMeio = (0 until com.height).sumOf { y ->
                centro.count { x -> com.getPixel(x, y) != sem.getPixel(x, y) }
            }
            assertEquals("${variante.name}: palmeiras ficam nas laterais", 0, noMeio)
        }
    }

    @Test
    fun o_sol_sobe_12_dp_uma_vez_em_360_ms_e_para() {
        removerAnimacoes(false)
        compose.mainClock.autoAdvance = false
        montar(SkyVariant.Palco, animar = true)
        compose.mainClock.advanceTimeBy(32)
        val diametro = ALTURA_DP * 0.40f
        val topoNoLugar = ALTURA_DP * 0.80f - diametro / 2f
        // 6 dp abaixo do topo do sol: no começo (12 dp mais baixo) ainda é céu; no fim é sol.
        val y = topoNoLugar + 6f
        val comeco = bitmap()
        assertTrue(
            "no começo o sol está 12 dp abaixo: ainda é céu em y=$y",
            distanciaEntre(comeco.pixelEm(180f, y, densidade), comeco.pixelEm(4f, y, densidade)) <= TOLERANCIA_DE_COR,
        )
        compose.mainClock.advanceTimeBy(600)
        val fim = bitmap()
        assertTrue(
            "depois da subida o sol está no lugar",
            distanciaEntre(fim.pixelEm(180f, y, densidade), fim.pixelEm(4f, y, densidade)) > DIFERENCA_DO_SOL,
        )
        compose.mainClock.advanceTimeBy(1_000)
        val depois = bitmap()
        assertEquals(
            "o sol não volta a mexer",
            fim.getPixel((180 * densidade).toInt(), (y * densidade).toInt()),
            depois.getPixel((180 * densidade).toInt(), (y * densidade).toInt()),
        )
    }

    @Test
    fun com_remover_animacoes_o_sol_ja_nasce_no_lugar() {
        removerAnimacoes(true)
        compose.mainClock.autoAdvance = false
        montar(SkyVariant.Palco, animar = true)
        compose.mainClock.advanceTimeBy(16)
        val diametro = ALTURA_DP * 0.40f
        val y = ALTURA_DP * 0.80f - diametro / 2f + 6f
        val bm = bitmap()
        assertTrue(
            "estático: o sol já está no lugar no primeiro quadro",
            distanciaEntre(bm.pixelEm(180f, y, densidade), bm.pixelEm(4f, y, densidade)) > DIFERENCA_DO_SOL,
        )
    }

    @Test
    fun o_ceu_e_arte_decorativa_sem_semantica() {
        montar(SkyVariant.Palco, palmeiras = true, borda = true)
        val comDescricao = SemanticsMatcher.keyIsDefined(SemanticsProperties.ContentDescription)
        val comPapel = SemanticsMatcher.keyIsDefined(SemanticsProperties.Role)
        compose.onAllNodes(comDescricao, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodes(comPapel, useUnmergedTree = true).assertCountEquals(0)
    }

    @Test
    fun o_ceu_cresce_com_o_conteudo_e_guarda_48_dp_de_piso() {
        // Num pai que não limita a altura (a tela que rola), o céu é conteúdo + 48 dp.
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Box(modifier = Modifier.width(360.dp)) {
                    SkyBackdrop(variant = SkyVariant.Palco, modifier = Modifier.testTag(CEU).fillMaxWidth()) {
                        Box(modifier = Modifier.height(300.dp).fillMaxWidth().testTag(CONTEUDO))
                    }
                }
            }
        }
        compose.waitForIdle()
        val ceu = compose.onNodeWithTag(CEU).getUnclippedBoundsInRoot()
        val conteudo = compose.onNodeWithTag(CONTEUDO).getUnclippedBoundsInRoot()
        assertEquals("altura = conteúdo + piso mínimo", 348f, ceu.height.value, 0.6f)
        assertEquals(300f, conteudo.height.value, 0.6f)
        assertTrue("o conteúdo fica acima do piso de 48 dp", conteudo.bottom.value <= ceu.bottom.value - 47.4f)
    }

    @Test
    fun com_altura_minima_do_pai_o_conteudo_fica_centrado_na_zona_de_texto() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Box(modifier = Modifier.width(360.dp)) {
                    SkyBackdrop(
                        variant = SkyVariant.Palco,
                        modifier = Modifier.testTag(CEU).fillMaxWidth().heightIn(min = 500.dp),
                    ) {
                        Box(modifier = Modifier.height(100.dp).fillMaxWidth().testTag(CONTEUDO))
                    }
                }
            }
        }
        compose.waitForIdle()
        val ceu = compose.onNodeWithTag(CEU).getUnclippedBoundsInRoot()
        val conteudo = compose.onNodeWithTag(CONTEUDO).getUnclippedBoundsInRoot()
        assertEquals(500f, ceu.height.value, 0.6f)
        // Zona de texto = 58 % de 500 = 290 dp; o conteúdo de 100 dp fica no meio dela: de 95 a 195.
        assertEquals(95f, conteudo.top.value, 1f)
        assertTrue("o conteúdo termina antes dos 58 %", conteudo.bottom.value <= 500f * 0.58f + 0.6f)
    }

    @Test
    fun o_topo_fica_encostado_no_alto_e_o_corpo_abaixo_dele() {
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Box(modifier = Modifier.width(360.dp)) {
                    SkyBackdrop(
                        variant = SkyVariant.Palco,
                        modifier = Modifier.testTag(CEU).fillMaxWidth().heightIn(min = 600.dp),
                        top = { Box(modifier = Modifier.height(48.dp).fillMaxWidth().testTag(TOPO)) },
                    ) {
                        Box(modifier = Modifier.height(100.dp).fillMaxWidth().testTag(CONTEUDO))
                    }
                }
            }
        }
        compose.waitForIdle()
        val topo = compose.onNodeWithTag(TOPO).getUnclippedBoundsInRoot()
        val conteudo = compose.onNodeWithTag(CONTEUDO).getUnclippedBoundsInRoot()
        assertEquals(0f, topo.top.value, 0.6f)
        assertTrue("o corpo começa depois do topo", conteudo.top.value >= topo.bottom.value - 0.6f)
        assertTrue("o corpo fica nos 58 % de cima", conteudo.bottom.value <= 600f * 0.58f + 0.6f)
    }

    @Test
    fun o_texto_nunca_cai_no_horizonte_nem_com_o_conteudo_maior_que_a_zona_de_texto() {
        // Pai de 200 dp fixos e conteúdo de 160 dp: a zona de texto de 58 % só tem 116 dp. O degradê é medido pela
        // altura que o texto exige (160 ÷ 0,58 ≈ 276 dp), então no pé do conteúdo a cor ainda é a de 58 %.
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                Box(modifier = Modifier.width(360.dp).height(200.dp).testTag(CEU)) {
                    SkyBackdrop(variant = SkyVariant.Palco, modifier = Modifier.fillMaxSize(), animateSun = false) {
                        Box(modifier = Modifier.height(160.dp).fillMaxWidth().testTag(CONTEUDO))
                    }
                }
            }
        }
        compose.waitForIdle()
        val bm = bitmap()
        val c = AmigoLightExtras
        val referencia = 160f / 0.58f
        val esperada = misturar(c.skyHigh, c.skyLow, (0.58f - 0.45f) / (0.70f - 0.45f))
        val real = bm.pixelEm(4f, 159f, densidade)
        assertTrue(
            "o pé do conteúdo (a ${159f / referencia}) está na zona auditada: $real x $esperada",
            distanciaDeCor(real, esperada) <= TOLERANCIA_DO_DEGRADE,
        )
        // O pé visível do céu (200 dp = 72 % da referência) ainda não chegou ao mar.
        val pe = bm.pixelEm(4f, 199f, densidade)
        assertTrue("o pé do céu ainda é céu", distanciaDeCor(pe, c.sea) > TOLERANCIA_DE_COR * 3)
    }

    @Test
    fun capturas_dos_ceus_com_o_texto_so_na_zona_de_texto() {
        val bancada = BancadaDeGaleria(compose)
        bancada.montar { GaleriaDeCeus() }
        bancada.percorrer("ceu") { config ->
            compose.assertTextosInteiros()
            listOf("ceu-palco", "ceu-palco-palmeiras", "ceu-palcocompacto").forEach { marca ->
                val amostra = compose.onNodeWithTag(marca).getUnclippedBoundsInRoot()
                val texto = compose.onNodeWithTag("$marca-texto").getUnclippedBoundsInRoot()
                val fracao = if (marca == "ceu-palcocompacto") 0.80f else 0.58f
                val ate = texto.bottom.value - amostra.top.value
                if (config.fonteGrande) {
                    assertTrue(
                        "${config.nome} $marca: o piso decorativo mantém 48 dp (texto até $ate de ${amostra.height})",
                        ate <= amostra.height.value - SkyBackdropDefaults.MinFloor.value + 0.6f,
                    )
                } else {
                    assertTrue(
                        "${config.nome} $marca: texto até ${fracao * 100} % do céu ($ate de ${amostra.height})",
                        ate <= amostra.height.value * fracao + 0.6f,
                    )
                }
            }
        }
    }

    private companion object {
        const val CEU = "ceu"
        const val CONTEUDO = "conteudo-do-ceu"
        const val TOPO = "topo-do-ceu"
        const val ALTURA_DP = 360f
        const val TOLERANCIA_DE_COR = 6
        const val TOLERANCIA_DO_DEGRADE = 14
        const val DIFERENCA_DO_SOL = 40
        const val DIFERENCA_DO_MAR = 30
        const val PIXELS_DE_PALMEIRA = 200
    }
}

private data class ConfigDoCeu(
    val variant: SkyVariant = SkyVariant.Palco,
    val escuro: Boolean = false,
    val altura: Dp = 360.dp,
    val animar: Boolean = false,
    val palmeiras: Boolean = false,
    val borda: Boolean = false,
)
