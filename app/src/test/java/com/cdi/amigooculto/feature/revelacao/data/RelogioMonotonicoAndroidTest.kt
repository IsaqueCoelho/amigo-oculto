package com.cdi.amigooculto.feature.revelacao.data

import android.app.Application
import android.os.SystemClock
import android.provider.Settings
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.revelacao.domain.ConsultarRever
import com.cdi.amigooculto.feature.revelacao.domain.EstadoDoRever
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.shadows.ShadowSystemClock
import java.time.Duration

/** ADR-13, T24: o relógio do aparelho é `elapsedRealtime` + `BOOT_COUNT`, sem relógio de parede nem permissão. */
@RunWith(RobolectricTestRunner::class)
class RelogioMonotonicoAndroidTest {
    private val contexto = ApplicationProvider.getApplicationContext<Application>()
    private val relogio = RelogioMonotonicoAndroid(contexto)

    private fun gravarBoot(valor: Int) {
        Settings.Global.putInt(contexto.contentResolver, Settings.Global.BOOT_COUNT, valor)
    }

    @Test
    fun a_marca_traz_o_boot_do_settings_e_os_ms_do_elapsed_realtime() {
        gravarBoot(7)

        val marca = relogio.agora()

        assertEquals(7, marca.boot)
        assertEquals(SystemClock.elapsedRealtime(), marca.ms)
    }

    @Test
    fun os_ms_andam_com_o_elapsed_realtime() {
        gravarBoot(7)
        val antes = relogio.agora()

        ShadowSystemClock.advanceBy(Duration.ofSeconds(5))
        val depois = relogio.agora()

        assertEquals(5_000L, depois.ms - antes.ms)
        assertEquals(antes.boot, depois.boot)
    }

    @Test
    fun mudar_a_hora_do_sistema_nao_mexe_na_marca() {
        gravarBoot(7)
        val antes = relogio.agora()

        SystemClock.setCurrentTimeMillis(System.currentTimeMillis() + 24 * 60 * 60 * 1000L)
        val adiante = relogio.agora()
        SystemClock.setCurrentTimeMillis(System.currentTimeMillis() - 2 * 24 * 60 * 60 * 1000L)
        val atras = relogio.agora()

        assertEquals(antes.boot, adiante.boot)
        assertEquals(antes.boot, atras.boot)
        val naoAndouParaTras = atras.ms >= antes.ms
        assertTrue("o relógio monotônico nunca anda para trás: ${antes.ms} ${adiante.ms} ${atras.ms}", naoAndouParaTras)
    }

    @Test
    fun boot_count_ilegivel_vira_o_boot_ilegivel() {
        val marca = RelogioMonotonicoAndroid(contexto).agora()

        assertEquals(RelogioMonotonicoAndroid.BOOT_ILEGIVEL, marca.boot)
        assertTrue(RelogioMonotonicoAndroid.BOOT_ILEGIVEL < 0)
    }

    @Test
    fun boot_count_que_nao_e_numero_vira_o_boot_ilegivel() {
        Settings.Global.putString(contexto.contentResolver, Settings.Global.BOOT_COUNT, "não é um número")

        assertEquals(RelogioMonotonicoAndroid.BOOT_ILEGIVEL, relogio.agora().boot)
    }

    @Test
    fun cada_boot_novo_traz_um_numero_maior_e_a_marca_acompanha() {
        gravarBoot(7)
        val a = relogio.agora()
        gravarBoot(8)
        val b = relogio.agora()

        assertEquals(listOf(7, 8), listOf(a.boot, b.boot))
    }

    /** O mesmo teste do domínio (`boot_diferente_recomeca_o_bloqueio_inteiro`), agora com o relógio de verdade. */
    @Test
    fun boot_diferente_recomeca_o_bloqueio_inteiro() = runTest {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val hasher = HasherDePinFalso()
        gravarBoot(9)
        val agora = relogio.agora()
        val gravado = TentativasPin(erros = 3, ultimoErro = MarcaMonotonica(boot = 8, ms = agora.ms + 5L))
        val repositorio = GrupoRepositoryFalso(
            listOf(
                grupoCompleto(
                    participantes = gente,
                    sorteio = sorteioDeTeste(gente, revelados = setOf("p1")).copy(
                        credenciais = mapOf("p1" to hasher.credencialDe(PIN_SENTINELA)),
                        tentativas = mapOf("p1" to gravado),
                    ),
                ),
            ),
        )

        val estado = ConsultarRever(repositorio, relogio)("g1", "p1")

        assertEquals(EstadoDoRever.Bloqueado(MarcaMonotonica(9, agora.ms + 30_000L)), estado)
        assertEquals(
            MarcaMonotonica(9, agora.ms),
            repositorio.completo("g1")!!.sorteio!!.tentativas.getValue("p1").ultimoErro,
        )
    }
}
