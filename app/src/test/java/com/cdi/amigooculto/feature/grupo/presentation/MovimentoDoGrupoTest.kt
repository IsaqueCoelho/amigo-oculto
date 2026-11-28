package com.cdi.amigooculto.feature.grupo.presentation

import android.app.Application
import android.provider.Settings
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.feature.grupo.presentation.inicio.GrupoResumo
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposAcoes
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposScreen
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposUiState
import com.cdi.amigooculto.feature.grupo.presentation.inicio.SituacaoDoCartao
import com.cdi.amigooculto.feature.grupo.presentation.participantes.EtapaDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipanteUi
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesAcoes
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesScreen
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesUiState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val ACOES_VAZIAS = ParticipantesAcoes(
    aoVoltar = {},
    aoAbrirPassagem = {},
    aoEditarGrupo = {},
    aoMudarCampo = {},
    aoAdicionar = {},
    aoEditar = {},
    aoRemover = {},
    aoTentarDeNovo = {},
    aoPedirSorteio = {},
    aoCancelarSorteio = {},
    aoConfirmarSorteio = {},
    aoFecharFalhaDoSorteio = {},
    aoMudarEdicao = {},
    aoSalvarEdicao = {},
    aoCancelarEdicao = {},
    aoAbrirRestricoes = {},
    aoAjustarRestricoes = {},
    aoPedirApagar = {},
    aoCancelarApagar = {},
    aoConfirmarApagar = {},
    aoRever = {},
    aoPedirRefazer = {},
    aoCancelarRefazer = {},
    aoConfirmarRefazer = {},
    aoDispensarSorteioDesfeito = {},
)

private fun ParticipantesUiState.semBeto() = copy(participantes = participantes.filterNot { it.nome == "Beto" })

private val NOMES = listOf("Ana", "Beto", "Carla Souza", "Davi", "Elisa")

private fun gente(ordem: List<String> = NOMES) = ordem.map { ParticipanteUi("id-$it", it, revelou = false) }

/**
 * O movimento das telas do grupo (spec, telas 1 e 3, "Movimento"): remover = fade + recolhe; troca Montando →
 * Sorteado = o campo sai em fade `fast` e os itens deslizam para A→Z; os cartões de Meus grupos entram em cascata.
 * Com "Remover animações" só sobra o fade, sem deslocamento. O relógio do teste é manual: cada passo avança um tempo
 * conhecido.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1400dp-xhdpi")
class MovimentoDoGrupoTest {
    @get:Rule
    val compose = createComposeRule()

    private var estado by mutableStateOf(ParticipantesUiState())
    private var inicio by mutableStateOf(ListaGruposUiState())

    private fun removerAnimacoes(ligado: Boolean) {
        val contexto = ApplicationProvider.getApplicationContext<Application>()
        val escala = if (ligado) 0f else 1f
        Settings.Global.putFloat(contexto.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, escala)
    }

    private fun montando(ordem: List<String> = NOMES.reversed()) = ParticipantesUiState(
        carregando = false,
        nomeDoGrupo = "Família 2026",
        etapa = EtapaDoGrupo.Montando,
        participantes = gente(ordem),
    )

    private fun sorteado() = ParticipantesUiState(
        carregando = false,
        nomeDoGrupo = "Família 2026",
        etapa = EtapaDoGrupo.Sorteado,
        participantes = gente(NOMES),
    )

    private fun montarGrupo(inicial: ParticipantesUiState) {
        estado = inicial
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) { ParticipantesScreen(estado, AmigoSnackbarState(), ACOES_VAZIAS) }
        }
        compose.mainClock.advanceTimeBy(ASSENTAR_MS)
    }

    /** Muda o estado com o relógio parado: a recomposição acontece, mas nenhuma animação anda. */
    private fun mudarEstado(mudanca: () -> Unit) {
        compose.runOnUiThread(mudanca)
        compose.waitForIdle()
    }

    private fun avancar(ms: Long) {
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(ms)
    }

    private fun topoDoItem(nome: String): Dp =
        compose.onNodeWithContentDescription(nome, substring = true).getUnclippedBoundsInRoot().top

    private fun topoDoTexto(nome: String): Dp = compose.onNodeWithText(nome).getUnclippedBoundsInRoot().top

    // --- remover: fade + recolhe ---

    @Test
    fun remover_faz_o_item_sair_com_fade_e_recolhe_e_so_depois_some() {
        removerAnimacoes(false)
        montarGrupo(montando())
        val antes = topoDoTexto("Ana")
        mudarEstado { estado = estado.semBeto() }
        avancar(PASSO_MS)
        compose.onNodeWithText("Beto").assertExists()
        val meio = topoDoTexto("Ana")
        assertTrue("o item de baixo sobe enquanto o removido recolhe: $meio", meio < antes)

        avancar(ASSENTAR_MS)
        compose.onAllNodesWithTexto("Beto").assertCountEquals(0)
        assertTrue("o item de baixo terminou acima de onde estava: ${topoDoTexto("Ana")}", topoDoTexto("Ana") < meio)
    }

    @Test
    fun remover_com_remover_animacoes_so_esmaece_sem_recolher() {
        removerAnimacoes(true)
        montarGrupo(montando())
        val antes = topoDoTexto("Ana")
        mudarEstado { estado = estado.semBeto() }
        avancar(PASSO_MS)
        compose.onNodeWithText("Beto").assertExists()
        assertEquals("sem recolher durante o fade", antes, topoDoTexto("Ana"))

        avancar(ASSENTAR_MS)
        compose.onAllNodesWithTexto("Beto").assertCountEquals(0)
    }

    @Test
    fun desfazer_traz_o_item_de_volta_no_mesmo_lugar() {
        removerAnimacoes(false)
        val lista = montando()
        montarGrupo(lista)
        val antes = topoDoTexto("Beto")
        mudarEstado { estado = lista.semBeto() }
        avancar(ASSENTAR_MS)
        compose.onAllNodesWithTexto("Beto").assertCountEquals(0)
        mudarEstado { estado = lista }
        avancar(ASSENTAR_MS)
        assertEquals(antes, topoDoTexto("Beto"))
    }

    // --- montando → sorteado ---

    @Test
    fun sortear_faz_o_campo_sair_o_status_entrar_e_os_itens_irem_para_a_ordem_de_a_a_z() {
        removerAnimacoes(false)
        montarGrupo(montando())
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
        compose.onNodeWithContentDescription("Remover Ana").assertExists()
        val inicioDaAna = topoDoTexto("Ana")

        mudarEstado { estado = sorteado() }
        avancar(PASSO_MS)
        // No meio da troca o campo ainda está lá, saindo, e a Ana a caminho do topo da lista.
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)
        val meioDaAna = topoDoTexto("Ana")
        assertTrue("a Ana desliza para o topo: $meioDaAna contra $inicioDaAna", meioDaAna < inicioDaAna)

        avancar(ASSENTAR_MS)
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onAllNodes(hasContentDescription("Remover", substring = true)).assertCountEquals(0)
        compose.onNodeWithText("Sorteio feito").assertExists()
        compose.onNodeWithContentDescription("Ana, pendente").assertExists()
        val fimDaAna = topoDoItem("Ana, pendente")
        assertTrue("a Ana é o primeiro item da lista A→Z: $fimDaAna", fimDaAna < meioDaAna)
        assertTrue("Beto vem depois da Ana", topoDoItem("Beto, pendente") > fimDaAna)
    }

    @Test
    fun sortear_com_remover_animacoes_so_esmaece_e_os_itens_vao_direto_para_o_lugar() {
        removerAnimacoes(true)
        montarGrupo(montando())
        mudarEstado { estado = sorteado() }
        avancar(PASSO_MS)
        // Só fade de 120 ms: o campo ainda existe no meio do fade...
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(1)

        // ...e logo que o fade acaba a lista já está no lugar: nada desliza (com o deslize seriam mais 220 ms).
        avancar(DEPOIS_DO_FADE_MS)
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        val logoDepois = topoDoItem("Ana, pendente")
        avancar(ASSENTAR_MS)
        assertEquals(logoDepois, topoDoItem("Ana, pendente"))
    }

    // --- Meus grupos: cartões em cascata ---

    private fun resumo(nome: String) = GrupoResumo(nome, nome, 4, SituacaoDoCartao.Montando, 0)

    private fun montarInicio() {
        val grupos = listOf(resumo("Grupo A"), resumo("Grupo B"), resumo("Grupo C"))
        inicio = ListaGruposUiState(carregando = false, grupos = grupos)
        compose.mainClock.autoAdvance = false
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                ListaGruposScreen(inicio, AmigoSnackbarState(), ListaGruposAcoes(aoAbrirGrupo = {}, aoCriarGrupo = {}))
            }
        }
    }

    @Test
    fun os_cartoes_entram_subindo_8dp_em_cascata_de_30ms() {
        removerAnimacoes(false)
        montarInicio()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(NO_COMECO_MS)
        val inicioA = topoDoItem("Grupo A")
        val inicioC = topoDoItem("Grupo C")
        compose.mainClock.advanceTimeBy(ASSENTAR_MS)
        val fimA = topoDoItem("Grupo A")
        val fimC = topoDoItem("Grupo C")
        assertTrue("o 1º cartão começa abaixo do lugar: $inicioA contra $fimA", inicioA > fimA)
        assertTrue("o 3º cartão começa abaixo do lugar: $inicioC contra $fimC", inicioC > fimC)
        assertTrue("a subida é de até 8 dp: ${inicioC - fimC}", inicioC - fimC <= 8.dp + 0.5.dp)
        // O 3º cartão espera 60 ms: aos 40 ms ele ainda não saiu do lugar de partida e o 1º já subiu um pouco.
        assertTrue("o 3º cartão atrasa em relação ao 1º", inicioC - fimC > inicioA - fimA)
    }

    @Test
    fun com_remover_animacoes_os_cartoes_so_esmaecem_sem_subir() {
        removerAnimacoes(true)
        montarInicio()
        compose.mainClock.advanceTimeByFrame()
        compose.mainClock.advanceTimeBy(NO_COMECO_MS)
        val inicioA = topoDoItem("Grupo A")
        val inicioC = topoDoItem("Grupo C")
        compose.mainClock.advanceTimeBy(ASSENTAR_MS)
        assertEquals(topoDoItem("Grupo A"), inicioA)
        assertEquals(topoDoItem("Grupo C"), inicioC)
    }

    private companion object {
        const val PASSO_MS = 60L
        const val ASSENTAR_MS = 1_000L
        const val DEPOIS_DO_FADE_MS = 160L
        const val NO_COMECO_MS = 40L
    }
}

private fun ComposeContentTestRule.onAllNodesWithTexto(texto: String) = onAllNodes(hasText(texto))
