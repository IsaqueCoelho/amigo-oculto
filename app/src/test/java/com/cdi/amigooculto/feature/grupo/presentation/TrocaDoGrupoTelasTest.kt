package com.cdi.amigooculto.feature.grupo.presentation

import android.text.InputType
import android.view.inputmethod.EditorInfo
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.semantics.SemanticsProperties.EditableText
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.requestFocus
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_NORMAIS
import com.cdi.amigooculto.core.designsystem.componentes.assertAlvosTocaveis
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.CamposDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoScreen
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoUiState
import com.cdi.amigooculto.feature.grupo.presentation.participantes.EtapaDoGrupo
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
import java.time.LocalDate

private val SABADO = LocalDate.of(2025, 12, 20)
private val TROCA_COMPLETA = Troca(SABADO, "Casa da vó", 5_000L)
private const val DESCRICAO_DA_TROCA =
    "Troca: sábado, 20 de dezembro, Casa da vó, valor sugerido R$ 50. Toque para editar."

/**
 * TASK-017: as telas Novo grupo, Editar grupo e Grupo com a troca (tela 2 e itens 1–2 e ⋮ da tela 3): a copy da spec,
 * todos os estados, a ação de cada toque, os alvos de 48 dp e as capturas em claro, escuro e 200 % em 320 dp.
 */
@OptIn(ExperimentalComposeUiApi::class)
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TrocaDoGrupoTelasTest {
    @get:Rule
    val compose = createComposeRule()

    private val bancada = Bancada(compose)
    private val registro = Registro()

    private fun texto(valor: String) = compose.onNodeWithText(valor)

    /** Check 11: nenhum texto cortado, sobreposto ou para fora da tela, e nenhuma palavra quebrada no meio. */
    private fun verificarTextos() {
        compose.assertTextosInteiros { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot }
        compose.assertNenhumaPalavraQuebrada()
    }

    private fun montarFormulario(estado: NovoGrupoUiState) = bancada.montar {
        NovoGrupoScreen(estado = estado, acoes = registro.formulario())
    }

    private fun montarGrupo(estado: ParticipantesUiState) = bancada.montar {
        ParticipantesScreen(estado, AmigoSnackbarState(), registro.acoes())
    }

    private fun grupoCom(troca: Troca?, etapa: EtapaDoGrupo = EtapaDoGrupo.Montando) =
        montando().copy(troca = troca, etapa = etapa)

    // --- Novo grupo: o bloco da troca ---

    @Test
    fun novo_grupo_tem_o_bloco_da_troca_com_a_copy_da_spec_e_cada_campo_age() {
        montarFormulario(NovoGrupoUiState())

        texto("A troca").assertExists()
        texto("Opcional. Dá para combinar depois.").assertExists()
        texto("Data").assertExists()
        texto("Toque para escolher").assertExists()
        texto("Local").assertExists()
        texto("Ex.: casa da vó").assertExists()
        texto("Valor sugerido, em reais").assertDoesNotExist()
        compose.onNodeWithContentDescription("Valor sugerido, em reais").assertExists()
        texto("Por presente").assertExists()
        compose.onAllNodesWithContentDescription("Tirar a data").assertCountEquals(0)

        compose.onNodeWithText("Data").performClick()
        assertEquals(listOf("abrir-data"), registro.chamadas)
        bancada.percorrer("novo-grupo-troca-vazia") {
            verificarTextos()
        }
    }

    @Test
    fun com_data_o_campo_mostra_a_data_curta_com_o_ano_e_o_x_tira_a_data() {
        val campos = CamposDoGrupo(nome = "Família 2026", data = LocalDate.of(2026, 12, 19))
        montarFormulario(NovoGrupoUiState(campos = campos))

        texto("Sáb., 19 de dez. de 2026").assertExists()
        compose.onNodeWithContentDescription("Tirar a data").assertHasClickAction().performClick()
        assertEquals(listOf("tirar-data"), registro.chamadas)
        compose.assertAlvosTocaveis()
        bancada.percorrer("novo-grupo-com-data") {
            verificarTextos()
        }
    }

    @Test
    fun data_do_passado_troca_o_apoio_pelo_aviso_sem_bloquear_o_botao() {
        montarFormulario(
            NovoGrupoUiState(
                campos = CamposDoGrupo(nome = "Firma", data = LocalDate.of(2025, 12, 19)),
                dataPassou = true,
            ),
        )

        texto("Essa data já passou.").assertExists()
        texto("Toque para escolher").assertDoesNotExist()
        texto("Criar grupo").assertIsEnabled()
        bancada.percorrer("novo-grupo-data-passada", CAPTURAS_NORMAIS)
    }

    @Test
    fun valor_invalido_mostra_o_erro_da_spec_e_mantem_o_texto() {
        montarFormulario(
            NovoGrupoUiState(campos = CamposDoGrupo(nome = "Firma", valor = "80,999"), erroDoValor = true),
        )

        texto("Use só números, como 50 ou 49,90.").assertExists()
        val valor = compose.onAllNodes(hasSetTextAction())[2].fetchSemanticsNode().config[EditableText].text
        assertEquals("80,999", valor)
        bancada.percorrer("novo-grupo-valor-invalido") {
            verificarTextos()
        }
    }

    @Test
    fun escrever_nos_campos_chama_as_acoes_certas() {
        montarFormulario(NovoGrupoUiState())

        val campos = compose.onAllNodes(hasSetTextAction())
        campos.assertCountEquals(3)
        campos[0].performTextInput("Firma")
        campos[1].performTextInput("Bar")
        campos[2].performTextInput("50")

        assertEquals(
            "ao passar do Nome para o Local o Nome avisa que perdeu o foco",
            listOf("nome:Firma", "sair-do-nome", "local:Bar", "valor:50"),
            registro.chamadas,
        )
    }

    @Test
    fun concluir_no_teclado_do_valor_tira_o_foco_e_confere_o_campo() {
        montarFormulario(NovoGrupoUiState())
        val valor = compose.onAllNodes(hasSetTextAction())[2]
        valor.requestFocus()
        valor.assertIsFocused()
        registro.chamadas.clear()

        valor.performImeAction()

        valor.assertIsNotFocused()
        assertEquals("Concluído no Valor deixa o campo, como sair dele", listOf("sair-do-valor"), registro.chamadas)
    }

    @Test
    fun o_seletor_de_data_abre_sobre_o_formulario_e_ok_e_cancelar_chamam_as_acoes() {
        montarFormulario(NovoGrupoUiState(seletorDeData = true, campos = CamposDoGrupo(data = SABADO)))

        compose.onNode(isDialog()).assertIsDisplayed()
        texto("Ok").performClick()
        assertEquals(listOf("data:2025-12-20"), registro.chamadas)
        texto("Cancelar").performClick()
        assertEquals(listOf("data:2025-12-20", "fechar-data"), registro.chamadas)
    }

    @Test
    fun salvando_mostra_o_rotulo_do_botao_depois_dos_150_ms() {
        montarFormulario(NovoGrupoUiState(campos = CamposDoGrupo(nome = "Firma"), salvando = true))
        compose.mainClock.advanceTimeBy(400)

        texto("Salvando…").assertExists()
    }

    @Test
    fun a_falha_ao_salvar_mostra_o_banner_com_tentar_de_novo() {
        montarFormulario(NovoGrupoUiState(campos = CamposDoGrupo(nome = "Firma"), falhaAoSalvar = true))

        texto("Não deu para guardar. Tente de novo.").assertExists()
        texto("Tentar de novo").assertHasClickAction().performClick()
        assertEquals(listOf("salvar"), registro.chamadas)
    }

    // --- Editar grupo ---

    private fun editando(campos: CamposDoGrupo, original: CamposDoGrupo = campos) =
        NovoGrupoUiState(campos = campos, original = original, editando = true)

    private val camposDoGrupo = CamposDoGrupo("Família 2026", SABADO, "Casa da vó", "50")

    @Test
    fun editar_grupo_vem_preenchido_e_salvar_espera_uma_mudanca_com_o_motivo() {
        montarFormulario(editando(camposDoGrupo))

        texto("Editar grupo").assertExists()
        texto("Novo grupo").assertDoesNotExist()
        texto("Sáb., 20 de dez. de 2025").assertExists()
        texto("Salvar").assertIsNotEnabled()
        texto("Nada mudou ainda.").assertExists()
        texto("Criar grupo").assertDoesNotExist()
        bancada.percorrer("editar-grupo-sem-mudanca") {
            verificarTextos()
        }
    }

    @Test
    fun editar_grupo_com_mudanca_habilita_salvar_e_salva() {
        montarFormulario(editando(camposDoGrupo.copy(local = "Salão"), original = camposDoGrupo))

        texto("Salvar").assertIsEnabled().performClick()
        texto("Nada mudou ainda.").assertDoesNotExist()
        assertEquals(listOf("salvar"), registro.chamadas)
        bancada.percorrer("editar-grupo-com-mudanca", CAPTURAS_NORMAIS)
    }

    @Test
    fun editar_grupo_sem_nome_pede_o_nome_antes_de_dizer_que_nada_mudou() {
        montarFormulario(editando(camposDoGrupo.copy(nome = ""), original = camposDoGrupo))

        texto("Escreva o nome do grupo para continuar.").assertExists()
        texto("Nada mudou ainda.").assertDoesNotExist()
    }

    @Test
    fun descartar_ao_editar_usa_o_titulo_e_o_corpo_de_mudancas() {
        montarFormulario(
            editando(camposDoGrupo.copy(local = "Salão"), original = camposDoGrupo).copy(confirmarDescarte = true),
        )

        texto("Descartar as mudanças?").assertExists()
        texto("O grupo continua como estava.").assertExists()
        texto("Descartar o novo grupo?").assertDoesNotExist()
        texto("Continuar editando").assertHasClickAction()
        texto("Descartar").assertHasClickAction().performClick()
        assertEquals(listOf("descartar"), registro.chamadas)
        bancada.percorrer("dialogo-descartar-mudancas", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun editar_um_grupo_que_ainda_nao_chegou_nao_desenha_nada() {
        montarFormulario(NovoGrupoUiState(editando = true, carregando = true))

        texto("Editar grupo").assertDoesNotExist()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
    }

    // --- E2: o teclado do Local ---

    private class EspiaoDoTeclado : PlatformTextInputInterceptor {
        var editor: EditorInfo? = null

        override suspend fun interceptStartInputMethod(
            request: PlatformTextInputMethodRequest,
            nextHandler: PlatformTextInputSession,
        ): Nothing {
            editor = EditorInfo().also { request.createInputConnection(it) }
            nextHandler.startInputMethod(request)
        }
    }

    @Test
    fun o_campo_local_da_tela_usa_o_preset_do_teclado_dos_campos_de_nome() {
        val espiao = EspiaoDoTeclado()
        compose.setContent {
            AmigoOcultoTheme(escuro = false) {
                InterceptPlatformTextInput(espiao) {
                    NovoGrupoScreen(estado = NovoGrupoUiState(), acoes = registro.formulario())
                }
            }
        }
        compose.waitForIdle()

        compose.onAllNodes(hasSetTextAction())[1].requestFocus()
        compose.waitForIdle()

        val editor = espiao.editor ?: error("o campo Local não pediu o teclado")
        assertEquals(
            "iniciais de frase",
            InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
            editor.inputType and InputType.TYPE_TEXT_FLAG_CAP_SENTENCES,
        )
        assertEquals("sem autocorreção", 0, editor.inputType and InputType.TYPE_TEXT_FLAG_AUTO_CORRECT)
        assertTrue(
            "o teclado não aprende com o endereço",
            editor.imeOptions and EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING != 0,
        )
    }

    // --- Grupo: o resumo da troca e o menu ---

    @Test
    fun grupo_com_troca_mostra_o_resumo_tocavel_com_a_data_curta_e_leva_ao_editar() {
        montarGrupo(grupoCom(TROCA_COMPLETA))

        compose.onNodeWithText("Sáb., 20 de dez.", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("Casa da vó", useUnmergedTree = true).assertExists()
        compose.onNodeWithText("R$ 50", useUnmergedTree = true).assertExists()
        texto("Combinar data, local e valor").assertDoesNotExist()
        compose.onNodeWithContentDescription(DESCRICAO_DA_TROCA).assertHasClickAction().performClick()
        assertEquals(listOf("editar-grupo"), registro.chamadas)
        bancada.percorrer("grupo-com-troca") {
            verificarTextos()
        }
    }

    @Test
    fun grupo_sem_troca_oferece_combinar_data_local_e_valor_que_leva_ao_editar() {
        montarGrupo(grupoCom(null))

        compose.onAllNodes(hasContentDescription("Troca:", substring = true)).assertCountEquals(0)
        texto("Combinar data, local e valor").assertHasClickAction().performClick()
        assertEquals(listOf("editar-grupo"), registro.chamadas)
        bancada.percorrer("grupo-sem-troca", CAPTURAS_NORMAIS)
    }

    @Test
    fun grupo_com_troca_so_de_local_mostra_so_a_linha_do_local() {
        montarGrupo(grupoCom(Troca(local = "Salão de festas do prédio, bloco B, ao lado da piscina")))

        compose.onNodeWithContentDescription(
            "Troca: Salão de festas do prédio, bloco B, ao lado da piscina. Toque para editar.",
        ).assertHasClickAction()
        bancada.percorrer("grupo-com-troca-so-local") {
            verificarTextos()
        }
    }

    @Test
    fun grupo_sorteado_e_concluido_tambem_mostram_a_troca_tocavel() {
        montarGrupo(grupoCom(TROCA_COMPLETA, EtapaDoGrupo.Sorteado))
        compose.onNodeWithContentDescription(DESCRICAO_DA_TROCA).assertHasClickAction().performClick()
        assertEquals(listOf("editar-grupo"), registro.chamadas)
    }

    @Test
    fun grupo_concluido_com_troca_mostra_o_resumo() {
        montarGrupo(
            ParticipantesUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                troca = TROCA_COMPLETA,
                etapa = EtapaDoGrupo.Concluido,
                participantes = pessoas(revelaram = GENTE.toSet()),
                revelaram = 5,
            ),
        )

        compose.onNodeWithContentDescription(DESCRICAO_DA_TROCA).assertHasClickAction()
        texto("Todos revelaram").assertExists()
    }

    @Test
    fun o_menu_da_barra_tem_editar_grupo_e_escolher_leva_ao_editar() {
        montarGrupo(grupoCom(null))

        compose.onNodeWithContentDescription("Mais opções").assertHasClickAction().performClick()
        compose.onAllNodesWithText("Editar grupo").assertCountEquals(1)
        texto("Editar grupo").assertIsDisplayed().performClick()

        assertEquals(listOf("editar-grupo"), registro.chamadas)
        compose.onAllNodesWithText("Editar grupo").assertCountEquals(0)
    }

    @Test
    fun o_nome_do_grupo_editado_aparece_na_barra_e_a_barra_tem_o_menu() {
        montarGrupo(grupoCom(null).copy(nomeDoGrupo = "Firma 2027"))

        texto("Firma 2027").assertExists()
        compose.onNodeWithContentDescription("Mais opções").assertExists()
    }
}
