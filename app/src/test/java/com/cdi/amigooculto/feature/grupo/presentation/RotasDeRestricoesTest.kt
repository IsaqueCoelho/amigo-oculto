package com.cdi.amigooculto.feature.grupo.presentation

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.feature.grupo.domain.AdicionarParticipante
import com.cdi.amigooculto.feature.grupo.domain.DesmarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.EditarParticipante
import com.cdi.amigooculto.feature.grupo.domain.ExcluirGrupo
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeIdSequencial
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeSeedFixo
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.RefazerSorteio
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.RemoverParticipante
import com.cdi.amigooculto.feature.grupo.domain.RestaurarParticipante
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.grupo.domain.SortearGrupo
import com.cdi.amigooculto.feature.grupo.domain.VerificarViabilidade
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.presentation.participantes.CasosDeUsoDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesRoute
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesViewModel
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.CasosDeRestricoes
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesRoute
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesViewModel
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * As telas 3 e 5 ligadas aos ViewModels de verdade (repositório em memória): os avisos com "Desfazer" que a spec pede
 * ao tirar alguém que tem dupla e ao desmarcar uma dupla. O relógio do teste é manual: o snackbar fica na tela até o
 * teste andar o tempo.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h900dp-xhdpi")
class RotasDeRestricoesTest {
    @get:Rule
    val compose = createComposeRule()

    private val repositorio = GrupoRepositoryFalso()
    private val relogio = RelogioFalso()
    private val sorteador = SorteadorFalso()

    private fun grupoComUmaDupla() = repositorio.substituir(
        grupoCompleto(
            id = "g1",
            participantes = participantes("Ana", "Beto", "Carla Souza", "Davi"),
            restricoes = listOf(Restricao("p1", "p2"), Restricao("p2", "p1")),
        ),
    )

    private fun restricoes() = repositorio.completo("g1")!!.restricoes.toSet()

    private fun andar() = compose.mainClock.advanceTimeBy(ESPERA_MS)

    @Test
    fun desmarcar_mostra_o_aviso_da_spec_e_desfazer_marca_a_dupla_de_novo() {
        grupoComUmaDupla()
        val modelo = RestricoesViewModel(
            "g1",
            CasosDeRestricoes(
                ObservarGrupo(repositorio),
                MarcarDupla(repositorio, relogio),
                DesmarcarDupla(repositorio, relogio),
                VerificarViabilidade(repositorio, sorteador),
            ),
        )
        compose.setContent { AmigoOcultoTheme { RestricoesRoute(modelo, aoVoltar = {}) } }
        compose.mainClock.autoAdvance = false
        andar()

        compose.onNodeWithContentDescription("Desmarcar Ana e Beto").performClick()
        andar()
        compose.onNodeWithText("Ana e Beto podem se tirar de novo.").assertExists()
        assertEquals(emptySet<Restricao>(), restricoes())

        compose.onNodeWithText("Desfazer").performClick()
        andar()
        assertEquals(setOf(Restricao("p1", "p2"), Restricao("p2", "p1")), restricoes())
        compose.onNodeWithText("Ana e Beto").assertExists()
    }

    @Test
    fun remover_quem_tem_dupla_avisa_da_dupla_e_desfazer_devolve_a_pessoa_e_a_dupla() {
        grupoComUmaDupla()
        val modelo = ParticipantesViewModel(
            "g1",
            CasosDeUsoDoGrupo(
                ObservarGrupo(repositorio),
                AdicionarParticipante(repositorio, GeradorDeIdSequencial("n"), relogio),
                EditarParticipante(repositorio, relogio),
                RemoverParticipante(repositorio, relogio),
                RestaurarParticipante(repositorio, relogio),
                SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
                VerificarViabilidade(repositorio, sorteador),
                ExcluirGrupo(repositorio),
                RefazerSorteio(repositorio, relogio),
            ),
        )
        compose.setContent {
            AmigoOcultoTheme {
                ParticipantesRoute(
                    modelo,
                    aoVoltar = {},
                    aoAbrirPassagem = {},
                    aoAbrirRestricoes = {},
                    aoEditarGrupo = {},
                    aoApagado = {},
                    aoRever = {},
                )
            }
        }
        compose.mainClock.autoAdvance = false
        andar()

        compose.onNodeWithContentDescription("Remover Ana").performClick()
        andar()
        compose.onNodeWithText("Ana saiu do grupo e da dupla com Beto.").assertExists()
        assertEquals(emptySet<Restricao>(), restricoes())
        compose.onAllNodesWithText("Ana saiu do grupo.").assertCountEquals(0)

        compose.onNodeWithText("Desfazer").performClick()
        andar()
        assertEquals(setOf(Restricao("p1", "p2"), Restricao("p2", "p1")), restricoes())
        assertEquals("p1", repositorio.completo("g1")!!.participantes.first().id)
    }

    @Test
    fun remover_quem_nao_tem_dupla_segue_com_o_aviso_simples() {
        grupoComUmaDupla()
        val modelo = ParticipantesViewModel(
            "g1",
            CasosDeUsoDoGrupo(
                ObservarGrupo(repositorio),
                AdicionarParticipante(repositorio, GeradorDeIdSequencial("n"), relogio),
                EditarParticipante(repositorio, relogio),
                RemoverParticipante(repositorio, relogio),
                RestaurarParticipante(repositorio, relogio),
                SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
                VerificarViabilidade(repositorio, sorteador),
                ExcluirGrupo(repositorio),
                RefazerSorteio(repositorio, relogio),
            ),
        )
        compose.setContent {
            AmigoOcultoTheme {
                ParticipantesRoute(
                    modelo,
                    aoVoltar = {},
                    aoAbrirPassagem = {},
                    aoAbrirRestricoes = {},
                    aoEditarGrupo = {},
                    aoApagado = {},
                    aoRever = {},
                )
            }
        }
        compose.mainClock.autoAdvance = false
        andar()

        compose.onNodeWithContentDescription("Remover Davi").performClick()
        andar()
        compose.onNodeWithText("Davi saiu do grupo.").assertExists()
        assertEquals(2, restricoes().size)
    }

    private companion object {
        const val ESPERA_MS = 600L
    }
}
