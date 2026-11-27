package com.cdi.amigooculto.navigation

import com.cdi.amigooculto.core.designsystem.theme.AmigoMotion
import org.junit.Assert.assertEquals
import org.junit.Test

/** As regras de movimento entre telas (DS §4.8, check 12): eixo X em Orla → Orla, "a luz muda" no palco, só fade se reduzir. */
class TransicoesDeTelaTest {
    private val normal = TransicoesDeTela(AmigoMotion(reduceMotion = false))
    private val reduzido = TransicoesDeTela(AmigoMotion(reduceMotion = true))

    @Test
    fun orla_para_orla_desliza_no_eixo_x() {
        assertEquals(TipoDeTransicao.EixoX, normal.tipoDe(CenaDaTela.Orla, CenaDaTela.Orla))
    }

    @Test
    fun entrar_no_palco_e_sair_dele_e_fade_through() {
        assertEquals(TipoDeTransicao.FadeThrough, normal.tipoDe(CenaDaTela.Orla, CenaDaTela.Palco))
        assertEquals(TipoDeTransicao.FadeThrough, normal.tipoDe(CenaDaTela.Palco, CenaDaTela.Orla))
        assertEquals(TipoDeTransicao.FadeThrough, normal.tipoDe(CenaDaTela.Palco, CenaDaTela.Palco))
    }

    @Test
    fun com_remover_animacoes_so_restam_fades() {
        CenaDaTela.entries.forEach { origem ->
            CenaDaTela.entries.forEach { destino ->
                assertEquals(TipoDeTransicao.SoFade, reduzido.tipoDe(origem, destino))
            }
        }
    }

    @Test
    fun os_tempos_sao_os_do_tema() {
        val movimento = AmigoMotion()
        assertEquals(220, movimento.base)
        assertEquals(120, movimento.fast)
        val sem = AmigoMotion(reduceMotion = true)
        assertEquals(0, sem.base)
        assertEquals(120, sem.fade)
        assertEquals(0.08f, TransicoesDeTela.DESLIZE_DO_EIXO_X, 0f)
        assertEquals(0.96f, TransicoesDeTela.ESCALA_DA_LUZ, 0f)
    }
}
