package com.cdi.amigooculto.res

import androidx.activity.ComponentActivity
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.printToString
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.feature.grupo.presentation.participantes.EtapaDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipanteUi
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesAcoes
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesScreen
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesUiState
import com.cdi.amigooculto.feature.revelacao.domain.AvisoDeInterrupcao
import com.cdi.amigooculto.feature.revelacao.domain.Passagem
import com.cdi.amigooculto.feature.revelacao.domain.PessoaDaPassagem
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimScreen
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimUiState
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemAcoes
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemScreen
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezAcoes
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezScreen
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezUiState
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.text.Normalizer

private const val AMIGO = "Beto Souza"

/**
 * A copy do PIN nas telas de verdade (THREAT-MODEL T3, bloco E5b parte 2): a árvore de semântica inteira (a mesclada e
 * a não mesclada) de um grupo **sem** PIN, ou de quem tocou em "Pular", não tem nenhuma promessa de rever nem a palavra
 * PIN; as variantes "com PIN" só aparecem quando a pessoa ou o grupo tem PIN. Complementa `StringsTest`, que prova a
 * lista fechada pelos arquivos de texto.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class CopyDoPinNasTelasTest {
    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private var tela by mutableStateOf<@Composable () -> Unit>({})

    private fun mostrar(conteudo: @Composable () -> Unit) {
        tela = conteudo
        compose.waitForIdle()
    }

    private fun arvore(): String = compose.onRoot(useUnmergedTree = true).printToString(Int.MAX_VALUE) +
        compose.onRoot(useUnmergedTree = false).printToString(Int.MAX_VALUE)

    private fun prometeRever(texto: String): Boolean = PROMETE_REVER.containsMatchIn(semAcentos(texto))

    private fun semPromessa(onde: String) {
        val texto = arvore()
        assertFalse("$onde: a semântica promete rever", prometeRever(texto))
        assertFalse("$onde: a semântica fala em PIN", texto.contains("PIN"))
    }

    private fun passagem(comPin: Boolean, interrupcao: AvisoDeInterrupcao? = null) = Passagem(
        grupoId = "g1",
        nomeDoGrupo = "Família 2026",
        pendentes = listOf(PessoaDaPassagem("p3", "Carla Souza")),
        reveladas = listOf(PessoaDaPassagem("p1", "Ana", comPin), PessoaDaPassagem("p2", "Beto", false)),
        interrupcao = interrupcao,
    )

    private fun grupoSorteado(comPin: Boolean) = ParticipantesUiState(
        carregando = false,
        nomeDoGrupo = "Família 2026",
        etapa = EtapaDoGrupo.Sorteado,
        participantes = listOf(
            ParticipanteUi("p1", "Ana", revelou = true, comPin = comPin),
            ParticipanteUi("p2", "Beto", revelou = true),
            ParticipanteUi("p3", "Carla Souza", revelou = false),
        ),
        revelaram = 2,
    )

    private val acoesDaPassagem = PassagemAcoes(aoVoltar = {}, aoEscolher = {}, aoDispensarAviso = {})
    private val acoesDaVez = VezAcoes(aoVoltar = {}, aoConfirmar = {}, aoPrimeiroToque = {}, aoEsconder = {})

    private fun acoesDoGrupo() = ParticipantesAcoes(
        aoVoltar = {}, aoAbrirPassagem = {}, aoEditarGrupo = {}, aoMudarCampo = {}, aoAdicionar = {},
        aoEditar = {}, aoRemover = {}, aoTentarDeNovo = {}, aoPedirSorteio = {}, aoCancelarSorteio = {},
        aoConfirmarSorteio = {}, aoFecharFalhaDoSorteio = {}, aoMudarEdicao = {}, aoSalvarEdicao = {},
        aoCancelarEdicao = {}, aoAbrirRestricoes = {}, aoAjustarRestricoes = {}, aoPedirApagar = {},
        aoCancelarApagar = {}, aoConfirmarApagar = {}, aoRever = {}, aoPedirRefazer = {}, aoCancelarRefazer = {},
        aoConfirmarRefazer = {}, aoDispensarSorteioDesfeito = {},
    )

    @Test
    fun copy_sem_pin_nao_promete_rever() {
        compose.setContent { AmigoOcultoTheme { tela() } }

        mostrar { PassagemScreen(passagem(comPin = false), false, AmigoSnackbarState(), acoesDaPassagem) }
        semPromessa("Passagem sem PIN")

        mostrar {
            val aviso = AvisoDeInterrupcao("Ana", jaTocou = true, comPin = false)
            PassagemScreen(passagem(comPin = false, aviso), false, AmigoSnackbarState(), acoesDaPassagem)
        }
        semPromessa("banner de interrupção sem PIN")
        assertTrue(arvore().contains("só refazendo o sorteio"))

        mostrar { ParticipantesScreen(grupoSorteado(comPin = false), AmigoSnackbarState(), acoesDoGrupo()) }
        semPromessa("Grupo sorteado sem PIN")

        mostrar { FimScreen(FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 3), {}) }
        semPromessa("Fim sem PIN")

        mostrar { VezScreen(VezUiState.Confirmando("Ana"), acoesDaVez) }
        semPromessa("identidade")
        mostrar { VezScreen(VezUiState.Raspadinha, acoesDaVez) }
        semPromessa("raspadinha")
        // Quem tocou em "Pular": o cartão revelado diz só "Decore bem…".
        mostrar { VezScreen(VezUiState.Revelado(AMIGO, comPin = false), acoesDaVez) }
        compose.waitForIdle()
        val revelada = arvore()
        assertFalse("a revelação sem PIN promete rever", prometeRever(revelada.replace(AMIGO, "")))
        assertFalse("a revelação sem PIN fala em PIN", revelada.contains("PIN"))
    }

    @Test
    fun variantes_com_pin_so_com_pin() {
        compose.setContent { AmigoOcultoTheme { tela() } }

        // Sem PIN: nenhuma das variantes aparece, e o item não é tocável com a instrução.
        mostrar { PassagemScreen(passagem(comPin = false), false, AmigoSnackbarState(), acoesDaPassagem) }
        assertFalse(arvore().contains("rever com PIN"))
        mostrar { ParticipantesScreen(grupoSorteado(comPin = false), AmigoSnackbarState(), acoesDoGrupo()) }
        assertFalse(arvore().contains("Quem criou PIN"))
        mostrar { FimScreen(FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 3), {}) }
        assertFalse(arvore().contains("Com o PIN"))

        // Com PIN: as variantes da tela 3, 7, 10 e 13 aparecem.
        mostrar { PassagemScreen(passagem(comPin = true), false, AmigoSnackbarState(), acoesDaPassagem) }
        assertTrue(arvore().contains("Revelou · rever com PIN"))
        mostrar { ParticipantesScreen(grupoSorteado(comPin = true), AmigoSnackbarState(), acoesDoGrupo()) }
        val doGrupo = arvore()
        assertTrue(doGrupo.contains("Quem criou PIN pode rever o seu amigo: toque no nome."))
        assertTrue(doGrupo.contains("Revelou · rever com PIN"))
        mostrar {
            FimScreen(FimUiState(carregando = false, nomeDoGrupo = "Família 2026", total = 3, comPin = true), {})
        }
        assertTrue(arvore().contains("Esqueceu quem tirou? Com o PIN, dá para rever no grupo."))
        mostrar {
            val aviso = AvisoDeInterrupcao("Ana", jaTocou = true, comPin = true)
            PassagemScreen(passagem(comPin = true, aviso), false, AmigoSnackbarState(), acoesDaPassagem)
        }
        val banner = arvore()
        assertTrue(banner.contains("Para ver o nome, use o PIN em Já revelaram."))
        assertFalse(banner.contains("só refazendo o sorteio"))
        // O passo do PIN é do caminho com PIN: só ele fala em "rever depois".
        mostrar { VezScreen(VezUiState.CriandoPin("Ana", TextFieldState()), acoesDaVez) }
        assertTrue(arvore().contains("Crie um PIN para rever depois"))
    }

    private companion object {
        val PROMETE_REVER =
            Regex("\\b(rever|ver de novo|ver novamente|ver outra vez|consultar depois|voltar a ver|reve)\\b")

        fun semAcentos(texto: String): String =
            Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")
    }
}
