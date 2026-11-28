package com.cdi.amigooculto.feature.revelacao.presentation

import android.os.Bundle
import android.os.Looper
import android.os.Parcel
import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.test.platform.app.InstrumentationRegistry
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.ConsultarRever
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import com.cdi.amigooculto.feature.revelacao.domain.PrepararPin
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonico
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
import com.cdi.amigooculto.feature.revelacao.domain.ReverAmigo
import com.cdi.amigooculto.feature.revelacao.presentation.rever.CasosDoRever
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverRoute
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverUiState
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.vez.CasosDaVez
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezRoute
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezUiState
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezViewModel
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

private const val ESPERA_MS = 10_000L

/**
 * `estado_salvo_nao_contem_o_pin` (THREAT-MODEL T22, bloco E5b): depois de digitar o sentinela `2468` no passo "Crie um
 * PIN" e no Rever, o que a `Activity` salva (`onSaveInstanceState` → `Parcel` → bytes) não contém o PIN em UTF-8,
 * UTF-16, como `Int` nem como `CharArray`. O campo é um `TextFieldState()` criado no ViewModel, sem `Saver`.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class EstadoSalvoDoPinTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private val gente = participantes("Ana", "Beto Souza", "Carla Souza")
    private val hasher = HasherDePinFalso()
    private val relogio = RelogioMonotonico { MarcaMonotonica(1, 10_000L) }
    private val repositorio = GrupoRepositoryFalso(
        listOf(
            grupoCompleto(
                participantes = gente,
                sorteio = sorteioDeTeste(gente, revelados = setOf("p2", "p3")).let {
                    it.copy(credenciais = mapOf("p2" to hasher.credencialDe("1357")))
                },
            ),
        ),
    )
    private val escopo = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    private var tela by mutableStateOf(0)

    private fun bytesSalvos(): ByteArray {
        val salvo = Bundle()
        compose.runOnUiThread {
            InstrumentationRegistry.getInstrumentation().callActivityOnSaveInstanceState(compose.activity, salvo)
        }
        val parcel = Parcel.obtain()
        try {
            parcel.writeBundle(salvo)
            return parcel.marshall()
        } finally {
            parcel.recycle()
        }
    }

    private fun ByteArray.contem(trecho: ByteArray): Boolean =
        (0..size - trecho.size).any { inicio -> trecho.indices.all { this[inicio + it] == trecho[it] } }

    private fun ints(valores: List<Int>, ordem: java.nio.ByteOrder): ByteArray {
        val buffer = java.nio.ByteBuffer.allocate(valores.size * Int.SIZE_BYTES).order(ordem)
        valores.forEach(buffer::putInt)
        return buffer.array()
    }

    /** O PIN não está no estado salvo em nenhuma das formas em que o Android o guardaria. */
    private fun assertSemOPin(bytes: ByteArray, onde: String) {
        assertTrue("$onde: o estado salvo existe (a prova não é vazia)", bytes.size > 100)
        assertFalse("$onde guarda o PIN em UTF-8", bytes.contem(PIN_SENTINELA.toByteArray(Charsets.UTF_8)))
        assertFalse("$onde guarda o PIN em UTF-16 (LE)", bytes.contem(PIN_SENTINELA.toByteArray(Charsets.UTF_16LE)))
        assertFalse("$onde guarda o PIN em UTF-16 (BE)", bytes.contem(PIN_SENTINELA.toByteArray(Charsets.UTF_16BE)))
        val numero = PIN_SENTINELA.toInt()
        listOf(java.nio.ByteOrder.LITTLE_ENDIAN, java.nio.ByteOrder.BIG_ENDIAN).forEach { ordem ->
            assertFalse("$onde guarda o PIN como Int", bytes.contem(ints(listOf(numero), ordem)))
            // Um `CharArray` vai ao `Parcel` com um `Int` por caractere.
            val comoChars = ints(PIN_SENTINELA.map { it.code }, ordem)
            assertFalse("$onde guarda o PIN como CharArray", bytes.contem(comoChars))
        }
    }

    private fun esperar(condicao: () -> Boolean) = compose.waitUntil(ESPERA_MS) {
        shadowOf(Looper.getMainLooper()).idle()
        condicao()
    }

    @Test
    fun estado_salvo_nao_contem_o_pin() {
        val vez = VezViewModel(
            grupoId = "g1",
            participanteId = "p1",
            casos = CasosDaVez(
                obterVez = ObterVez(repositorio),
                revelarAmigo = RevelarAmigo(repositorio, RelogioFalso()),
                iniciarVez = IniciarVez(repositorio),
                encerrarVez = EncerrarVez(repositorio),
                avisos = AvisosDaPassagem(),
                prepararPin = PrepararPin(hasher),
            ),
            escopoDaAplicacao = escopo,
        )
        // O hash do Rever nunca termina: o PIN fica no campo (conferindo) enquanto o estado é salvo.
        hasher.aoConferir = { CompletableDeferred<Unit>().await() }
        val rever = ReverViewModel(
            grupoId = "g1",
            participanteId = "p2",
            casos = CasosDoRever(
                observarGrupo = ObservarGrupo(repositorio),
                consultarRever = ConsultarRever(repositorio, relogio),
                reverAmigo = ReverAmigo(repositorio, hasher, relogio),
                relogio = relogio,
            ),
        )
        compose.setContent {
            AmigoOcultoTheme {
                if (tela == 0) {
                    VezRoute(vez, aoSair = {})
                } else {
                    ReverRoute(rever, aoSair = {})
                }
            }
        }

        // 1. O passo "Crie um PIN": o sentinela digitado está no campo do ViewModel.
        esperar { vez.estado.value is VezUiState.Confirmando }
        vez.confirmar()
        compose.waitForIdle()
        val campoDoPasso = (vez.estado.value as VezUiState.CriandoPin).pin
        campoDoPasso.setTextAndPlaceCursorAtEnd(PIN_SENTINELA)
        compose.waitForIdle()
        assertEquals(PIN_SENTINELA, campoDoPasso.text.toString())
        assertSemOPin(bytesSalvos(), "o passo Crie um PIN")

        // 2. O Rever: o 4º número foi digitado e a conferência está em andamento.
        tela = 1
        esperar { rever.estado.value is ReverUiState.DigitandoPin }
        val campoDoRever = (rever.estado.value as ReverUiState.DigitandoPin).pin
        campoDoRever.setTextAndPlaceCursorAtEnd(PIN_SENTINELA)
        esperar { rever.estado.value is ReverUiState.Verificando }
        assertEquals(PIN_SENTINELA, campoDoRever.text.toString())
        assertSemOPin(bytesSalvos(), "o Rever")
    }
}
