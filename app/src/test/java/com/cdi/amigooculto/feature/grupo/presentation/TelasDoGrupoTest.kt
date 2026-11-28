package com.cdi.amigooculto.feature.grupo.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsProperties.EditableText
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.ComposeContentTestRule
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.text.TextLayoutResult
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_NORMAIS
import com.cdi.amigooculto.core.designsystem.componentes.ConfigDeCaptura
import com.cdi.amigooculto.core.designsystem.componentes.PASTA_DAS_CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.assertAlvosTocaveis
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.feature.grupo.presentation.inicio.GrupoResumo
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioScreen
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioUiState
import com.cdi.amigooculto.feature.grupo.presentation.inicio.SituacaoDoCartao
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.CamposDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoAcoes
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoScreen
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoUiState
import com.cdi.amigooculto.feature.grupo.presentation.participantes.DestaqueDoItem
import com.cdi.amigooculto.feature.grupo.presentation.participantes.EdicaoDeNome
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ErroDoCampo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.EtapaDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipanteUi
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesAcoes
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesScreen
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesUiState
import com.github.takahirom.roborazzi.captureRoboImage
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

internal const val TELA = "tela-do-grupo"
private const val ESPERA_MS = 1_200L

/** Monta uma tela e a percorre por [CAPTURAS] (claro, escuro, e os dois a 200 % em 320 dp), capturando cada passo. */
internal class Bancada(private val compose: ComposeContentTestRule) {
    private var atual by mutableStateOf(CAPTURAS.first())

    fun montar(conteudo: @Composable () -> Unit) {
        compose.setContent {
            val base = LocalDensity.current
            CompositionLocalProvider(LocalDensity provides Density(base.density, atual.fonte)) {
                AmigoOcultoTheme(escuro = atual.escuro) {
                    val altura = if (atual.fonteGrande) ALTURA_320 else ALTURA_360
                    Box(modifier = Modifier.width(atual.larguraDp.dp).height(altura.dp).testTag(TELA)) { conteudo() }
                }
            }
        }
        compose.waitForIdle()
    }

    fun percorrer(
        nome: String,
        configs: List<ConfigDeCaptura> = CAPTURAS,
        alvo: () -> SemanticsNodeInteraction = { compose.onNodeWithTag(TELA) },
        verificar: (ConfigDeCaptura) -> Unit = {},
    ) = configs.forEach { config ->
        atual = config
        compose.waitForIdle()
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        alvo().captureRoboImage("$PASTA_DAS_CAPTURAS/$nome-${config.nome}.png")
        verificar(config)
    }

    private companion object {
        // TASK-016: com a linha "Quem não se tira" depois da lista, 5 pessoas já passam de 740 dp e o alvo fora da
        // janela mede 0 x 0. TASK-017: o "Combinar data, local e valor" no topo soma 56 dp com o espaço, e a janela do
        // Robolectric (h1000dp, na classe) limita o Box: 1000 dp mantém tudo à vista para o check dos 48 dp (a coluna
        // real rola).
        const val ALTURA_360 = 1_000
        const val ALTURA_320 = 640
    }
}

internal val GENTE = listOf("Ana", "Beto", "Carla Souza", "Davi", "Elisa")

internal fun pessoas(revelaram: Set<String> = emptySet(), ordem: List<String> = GENTE) =
    ordem.map { ParticipanteUi("id-$it", it, revelou = it in revelaram) }

internal fun montando(gente: List<ParticipanteUi> = pessoas().reversed()) = ParticipantesUiState(
    carregando = false,
    nomeDoGrupo = "Família 2026",
    etapa = EtapaDoGrupo.Montando,
    participantes = gente,
)

private fun montandoCom(ajuste: (ParticipantesUiState) -> ParticipantesUiState) = ajuste(montando())

internal class Registro {
    val chamadas = mutableListOf<String>()

    fun acoes() = ParticipantesAcoes(
        aoVoltar = { chamadas += "voltar" },
        aoAbrirPassagem = { chamadas += "passagem" },
        aoEditarGrupo = { chamadas += "editar-grupo" },
        aoMudarCampo = { chamadas += "campo:$it" },
        aoAdicionar = { chamadas += "adicionar" },
        aoEditar = { chamadas += "editar:$it" },
        aoRemover = { chamadas += "remover:$it" },
        aoTentarDeNovo = { chamadas += "tentar" },
        aoPedirSorteio = { chamadas += "pedir-sorteio" },
        aoCancelarSorteio = { chamadas += "cancelar-sorteio" },
        aoConfirmarSorteio = { chamadas += "confirmar-sorteio" },
        aoFecharFalhaDoSorteio = { chamadas += "fechar-falha" },
        aoMudarEdicao = { chamadas += "edicao:$it" },
        aoSalvarEdicao = { chamadas += "salvar-edicao" },
        aoCancelarEdicao = { chamadas += "cancelar-edicao" },
        aoAbrirRestricoes = { chamadas += "restricoes" },
        aoAjustarRestricoes = { chamadas += "ajustar-restricoes" },
    )

    fun formulario() = NovoGrupoAcoes(
        aoMudarNome = { chamadas += "nome:$it" },
        aoSairDoNome = { chamadas += "sair-do-nome" },
        aoAbrirSeletorDeData = { chamadas += "abrir-data" },
        aoEscolherData = { chamadas += "data:$it" },
        aoFecharSeletorDeData = { chamadas += "fechar-data" },
        aoTirarData = { chamadas += "tirar-data" },
        aoMudarLocal = { chamadas += "local:$it" },
        aoMudarValor = { chamadas += "valor:$it" },
        aoSairDoValor = { chamadas += "sair-do-valor" },
        aoSalvar = { chamadas += "salvar" },
        aoFechar = { chamadas += "fechar" },
        aoContinuarEditando = { chamadas += "continuar-editando" },
        aoDescartar = { chamadas += "descartar" },
    )
}

private val CARTAO_SORTEADO = GrupoResumo("g1", "Família 2026", 6, SituacaoDoCartao.Sorteado, 2)

/** As telas Meus grupos, Novo grupo e Grupo, os diálogos e o sheet: textos da spec, alvos de 48 dp e capturas. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h1000dp-xhdpi")
class TelasDoGrupoTest {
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

    private fun montarGrupo(estado: ParticipantesUiState) = bancada.montar {
        ParticipantesScreen(estado, AmigoSnackbarState(), registro.acoes())
    }

    // --- Meus grupos ---

    @Test
    fun meus_grupos_na_primeira_vez_e_o_palco_com_o_letreiro_o_botao_e_a_nota() {
        var criou = 0
        bancada.montar {
            InicioScreen(
                estado = InicioUiState(carregando = false),
                aoCriarGrupo = { criou++ },
                aoAbrirGrupo = {},
                aoPedirComecarOutro = {},
                aoCancelarComecarOutro = {},
                aoConfirmarComecarOutro = {},
            )
        }
        texto("Amigo Oculto").assertExists()
        texto("Sorteie, passe o celular e cada um raspa o seu. Ninguém fica sabendo dos outros.").assertExists()
        texto("Sem conta e sem internet: tudo fica só neste aparelho.").assertExists()
        texto("Criar grupo").assertHasClickAction().performClick()
        assertEquals(1, criou)
        bancada.percorrer("inicio-primeira-vez")
    }

    @Test
    fun meus_grupos_com_um_grupo_e_a_orla_com_o_cartao_e_comecar_outro() {
        val abertos = mutableListOf<String>()
        var pediu = 0
        bancada.montar {
            InicioScreen(
                estado = InicioUiState(carregando = false, grupos = listOf(CARTAO_SORTEADO)),
                aoCriarGrupo = {},
                aoAbrirGrupo = { abertos += it },
                aoPedirComecarOutro = { pediu++ },
                aoCancelarComecarOutro = {},
                aoConfirmarComecarOutro = {},
            )
        }
        compose.onNodeWithContentDescription("Família 2026, 6 pessoas, sorteado, 2 de 6 revelaram")
            .assertHasClickAction().performClick()
        assertEquals(listOf("g1"), abertos)
        texto("Começar outro grupo").performClick()
        assertEquals(1, pediu)
        compose.assertAlvosTocaveis()
        bancada.percorrer("inicio-um-grupo") {
            verificarTextos()
        }
    }

    @Test
    fun cartao_de_grupo_montando_e_concluido_dizem_o_estado_com_icone_e_texto() {
        val montando = GrupoResumo("g2", "Firma", 1, SituacaoDoCartao.Montando, 0)
        val concluido = GrupoResumo("g3", "Amigos", 4, SituacaoDoCartao.Concluido, 4)
        bancada.montar {
            InicioScreen(
                estado = InicioUiState(carregando = false, grupos = listOf(montando, concluido)),
                aoCriarGrupo = {},
                aoAbrirGrupo = {},
                aoPedirComecarOutro = {},
                aoCancelarComecarOutro = {},
                aoConfirmarComecarOutro = {},
            )
        }
        compose.onNodeWithContentDescription("Firma, 1 pessoa, montando").assertExists()
        compose.onNodeWithContentDescription("Amigos, 4 pessoas, concluído").assertExists()
        bancada.percorrer("inicio-montando-e-concluido")
    }

    @Test
    fun comecar_outro_grupo_e_um_dialogo_destrutivo_com_o_nome_do_grupo() {
        bancada.montar {
            InicioScreen(
                estado = InicioUiState(
                    carregando = false,
                    grupos = listOf(CARTAO_SORTEADO),
                    confirmarComecarOutro = true,
                ),
                aoCriarGrupo = {},
                aoAbrirGrupo = {},
                aoPedirComecarOutro = {},
                aoCancelarComecarOutro = {},
                aoConfirmarComecarOutro = {},
            )
        }
        texto("Começar outro grupo?").assertExists()
        texto("Família 2026 vai ser apagado deste aparelho, com os nomes e o sorteio. Não dá para desfazer.")
            .assertExists()
        texto("Cancelar").assertHasClickAction()
        texto("Apagar e começar").assertHasClickAction()
        bancada.percorrer("dialogo-comecar-outro", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    // --- Novo grupo ---

    @Test
    fun novo_grupo_vazio_desabilita_criar_com_o_motivo_e_preenchido_habilita() {
        var estado by mutableStateOf(NovoGrupoUiState())
        bancada.montar { NovoGrupoScreen(estado = estado, acoes = registro.formulario()) }
        texto("Novo grupo").assertExists()
        texto("Escreva o nome do grupo para continuar.").assertExists()
        texto("Criar grupo").assertIsNotEnabled()
        texto("Ex.: Família 2026, Firma").assertExists()
        bancada.percorrer("novo-grupo-vazio", CAPTURAS_NORMAIS)

        estado = NovoGrupoUiState(campos = CamposDoGrupo(nome = "Família 2026"))
        compose.waitForIdle()
        texto("Criar grupo").assertIsEnabled()
        compose.onNodeWithText("Escreva o nome do grupo para continuar.").assertDoesNotExist()
        bancada.percorrer("novo-grupo-preenchido")
    }

    @Test
    fun novo_grupo_mostra_o_erro_do_nome_a_falha_ao_salvar_e_o_dialogo_de_descartar() {
        bancada.montar {
            NovoGrupoScreen(
                estado = NovoGrupoUiState(
                    campos = CamposDoGrupo(nome = "   "),
                    erroDoNome = true,
                    confirmarDescarte = true,
                ),
                acoes = registro.formulario(),
            )
        }
        texto("Descartar o novo grupo?").assertExists()
        texto("O que você escreveu não vai ser guardado.").assertExists()
        texto("Continuar editando").assertHasClickAction().performClick()
        texto("Descartar").assertHasClickAction().performClick()
        assertEquals(listOf("continuar-editando", "descartar"), registro.chamadas)
        bancada.percorrer("dialogo-descartar-novo-grupo", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun novo_grupo_com_erro_e_falha_ao_salvar_mostra_as_mensagens_da_spec() {
        bancada.montar {
            NovoGrupoScreen(
                estado = NovoGrupoUiState(
                    campos = CamposDoGrupo(nome = "   "),
                    erroDoNome = true,
                    falhaAoSalvar = true,
                ),
                acoes = registro.formulario(),
            )
        }
        texto("Dá um nome para o grupo.").assertExists()
        texto("Não deu para guardar. Tente de novo.").assertExists()
        texto("Tentar de novo").assertHasClickAction().performClick()
        assertEquals(listOf("salvar"), registro.chamadas)
        bancada.percorrer("novo-grupo-erro") {
            verificarTextos()
        }
    }

    // --- Grupo ---

    @Test
    fun grupo_vazio_ensina_o_proximo_passo_e_o_sortear_diz_quantos_faltam() {
        montarGrupo(montando(gente = emptyList()))
        texto("Quem vai participar?").assertExists()
        texto("Adicione pelo menos 3 nomes. Você também pode entrar na lista.").assertExists()
        texto("Faltam 3 pessoas para sortear.").assertExists()
        texto("Sortear").assertIsNotEnabled()
        texto("0 pessoas").assertExists()
        bancada.percorrer("grupo-vazio") {
            verificarTextos()
        }
    }

    @Test
    fun grupo_montando_tem_campo_nota_itens_acessiveis_e_sortear_habilitado() {
        montarGrupo(montando())
        texto("Participantes").assertExists()
        texto("5 pessoas").assertExists()
        texto("Os nomes ficam só neste aparelho. Ninguém, nem quem organiza, vê quem tirou quem.").assertExists()
        compose.onNodeWithContentDescription("Adicionar").assertHasClickAction()
        compose.onNodeWithContentDescription("Remover Ana").assertHasClickAction().performClick()
        texto("Ana").performClick()
        texto("Sortear").assertIsEnabled().performClick()
        assertEquals(listOf("remover:id-Ana", "editar:id-Ana", "pedir-sorteio"), registro.chamadas)
        compose.onNode(hasSetTextAction()).assertExists()
        compose.assertAlvosTocaveis()
        bancada.percorrer("grupo-montando") {
            verificarTextos()
        }
    }

    @Test
    fun grupo_com_nome_repetido_mantem_o_texto_e_mostra_a_mensagem_da_spec() {
        montarGrupo(
            montandoCom {
                it.copy(
                    campo = " ana ",
                    erroDoCampo = ErroDoCampo.Repetido("Ana"),
                    destaque = DestaqueDoItem("id-Ana", 1),
                )
            },
        )
        texto("“Ana” já está no grupo.").assertExists()
        assertEquals(" ana ", compose.onNode(hasSetTextAction()).fetchSemanticsNode().config[EditableText].text)
        bancada.percorrer("grupo-nome-repetido", CAPTURAS_NORMAIS)
    }

    @Test
    fun grupo_no_limite_de_50_desabilita_o_campo_e_diz_o_maximo() {
        val cheio = (1..50).map { ParticipanteUi("id-$it", "Pessoa $it", false) }
        montarGrupo(montando(gente = cheio))
        texto("O grupo chegou a 50 pessoas, o máximo.").assertExists()
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        compose.onNodeWithContentDescription("Adicionar").assertIsNotEnabled()
        texto("50 pessoas").assertExists()
    }

    @Test
    fun grupo_com_falha_ao_salvar_mostra_o_aviso_com_tentar_de_novo() {
        montarGrupo(montandoCom { it.copy(falhaAoSalvar = true) })
        val frase = "Não deu para guardar a última mudança. Confira se o aparelho tem espaço."
        texto(frase).assertExists()
        // Protótipo (`falha-salvar`): a frase usa a largura toda do banner (3 linhas) e "Tentar de novo" fica embaixo,
        // à direita; ao lado do botão ela era espremida numa coluna de ~100 dp e quebrava em 7 linhas.
        assertTrue("a frase do banner ocupa até 3 linhas", linhasDoTexto(frase) <= 3)
        val bounds = texto(frase).getUnclippedBoundsInRoot()
        val acao = texto("Tentar de novo").getUnclippedBoundsInRoot()
        assertTrue("a ação fica embaixo da frase", acao.top >= bounds.bottom)
        // A captura vem antes do clique: o clique deixa o ripple no quadro, que não é o estado em repouso.
        bancada.percorrer("grupo-falha-ao-salvar", CAPTURAS_NORMAIS)
        texto("Tentar de novo").performClick()
        assertEquals(listOf("tentar"), registro.chamadas)
    }

    private fun linhasDoTexto(valor: String): Int {
        val resultados = mutableListOf<TextLayoutResult>()
        texto(valor).fetchSemanticsNode().config[SemanticsActions.GetTextLayoutResult].action?.invoke(resultados)
        return resultados.first().lineCount
    }

    @Test
    fun grupo_sorteado_trava_a_lista_sem_campo_nem_remover_e_nao_mostra_par() {
        val estado = ParticipantesUiState(
            carregando = false,
            nomeDoGrupo = "Família 2026",
            etapa = EtapaDoGrupo.Sorteado,
            participantes = pessoas(revelaram = setOf("Beto")),
            revelaram = 1,
        )
        montarGrupo(estado)
        texto("Sorteio feito").assertExists()
        texto("1 de 5 revelaram").assertExists()
        texto("A lista ficou travada com o sorteio.").assertExists()
        compose.onNodeWithContentDescription("Ana, pendente").assertExists()
        compose.onNodeWithContentDescription("Beto, já revelou").assertExists()
        compose.onAllNodesWithRemover().assertCountEquals(0)
        compose.onAllNodes(hasSetTextAction()).assertCountEquals(0)
        texto("Continuar a passagem").performClick()
        assertEquals(listOf("passagem"), registro.chamadas)
        bancada.percorrer("grupo-sorteado") {
            verificarTextos()
        }
    }

    @Test
    fun grupo_sorteado_sem_ninguem_revelado_comeca_a_passagem() {
        montarGrupo(
            ParticipantesUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                etapa = EtapaDoGrupo.Sorteado,
                participantes = pessoas(),
            ),
        )
        texto("Começar a passagem").assertExists()
        texto("0 de 5 revelaram").assertExists()
    }

    @Test
    fun grupo_concluido_diz_todos_revelaram_e_nao_tem_acao_no_rodape() {
        montarGrupo(
            ParticipantesUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                etapa = EtapaDoGrupo.Concluido,
                participantes = pessoas(revelaram = GENTE.toSet()),
                revelaram = 5,
            ),
        )
        texto("Todos revelaram").assertExists()
        texto("Agora é guardar segredo até a troca.").assertExists()
        compose.onNodeWithText("Começar a passagem").assertDoesNotExist()
        compose.onNodeWithText("Continuar a passagem").assertDoesNotExist()
        bancada.percorrer("grupo-concluido") {
            verificarTextos()
        }
    }

    // --- TASK-016: a linha "Quem não se tira", o motivo do Sortear e o diálogo com "Ajustar restrições" ---

    private val anaEBeto = DuplaUi("p1", "Ana", "p2", "Beto")
    private val carlaEDavi = DuplaUi("p3", "Carla Souza", "p4", "Davi")
    private val elisaEAna = DuplaUi("p5", "Elisa", "p1", "Ana")

    private fun linhaDeDuplas() = compose.onNode(hasText("Quem não se tira").and(hasClickAction()))

    @Test
    fun a_linha_quem_nao_se_tira_sem_duplas_diz_ninguem_marcado() {
        montarGrupo(montandoCom { it.copy(duplas = emptyList()) })
        texto("Ninguém marcado").assertExists()
        linhaDeDuplas().assertHasClickAction()
    }

    @Test
    fun a_linha_com_uma_dupla_lista_os_nomes() {
        montarGrupo(montandoCom { it.copy(duplas = listOf(anaEBeto)) })
        texto("Ana e Beto").assertExists()
    }

    @Test
    fun a_linha_com_duas_duplas_separa_por_virgula() {
        montarGrupo(montandoCom { it.copy(duplas = listOf(anaEBeto, carlaEDavi)) })
        texto("Ana e Beto, Carla Souza e Davi").assertExists()
    }

    @Test
    fun a_linha_com_tres_duplas_diz_quantas() {
        montarGrupo(montandoCom { it.copy(duplas = listOf(anaEBeto, carlaEDavi, elisaEAna)) })
        texto("3 duplas").assertExists()
    }

    @Test
    fun a_linha_vem_depois_da_lista_e_antes_do_sortear_e_leva_a_tela_5() {
        montarGrupo(montandoCom { it.copy(duplas = listOf(anaEBeto)) })
        val linha = linhaDeDuplas()
        linha.assertHasClickAction().performClick()
        assertEquals(listOf("restricoes"), registro.chamadas)
        val ultimoParticipante = texto("Ana").getUnclippedBoundsInRoot()
        assertTrue("a linha fica abaixo da lista", linha.getUnclippedBoundsInRoot().top >= ultimoParticipante.bottom)
        texto("Sortear").assertIsEnabled()
        bancada.percorrer("grupo-quem-nao-se-tira") {
            verificarTextos()
        }
    }

    @Test
    fun com_restricao_impossivel_a_linha_avisa_e_o_sortear_desabilita_com_o_motivo_da_spec() {
        montarGrupo(montandoCom { it.copy(duplas = listOf(anaEBeto), restricoesTravam = true) })
        texto("Do jeito que está, não dá para sortear").assertExists()
        texto("As restrições travam o sorteio. Ajuste em Quem não se tira.").assertExists()
        texto("Sortear").assertIsNotEnabled()
        compose.onAllNodesWithText("Ana e Beto").assertCountEquals(0)
        linhaDeDuplas().performScrollTo().performClick()
        assertEquals(listOf("restricoes"), registro.chamadas)
        bancada.percorrer("grupo-restricao-impossivel") {
            verificarTextos()
        }
    }

    @Test
    fun poucas_pessoas_ainda_dizem_quantas_faltam_e_nao_falam_das_restricoes() {
        montarGrupo(montando(gente = pessoas().take(2).reversed()))
        texto("Falta 1 pessoa para sortear.").assertExists()
        compose.onAllNodesWithText("As restrições travam o sorteio. Ajuste em Quem não se tira.").assertCountEquals(0)
    }

    @Test
    fun depois_do_sorteio_a_linha_continua_tocavel_e_leva_a_tela_so_leitura() {
        montarGrupo(
            ParticipantesUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                etapa = EtapaDoGrupo.Sorteado,
                participantes = pessoas(),
                duplas = listOf(anaEBeto),
            ),
        )
        texto("Ana e Beto").assertExists()
        compose.onNode(hasText("Quem não se tira").and(hasClickAction())).performClick()
        assertEquals(listOf("restricoes"), registro.chamadas)
        bancada.percorrer("grupo-sorteado-quem-nao-se-tira") {
            verificarTextos()
        }
    }

    @Test
    fun dialogo_nao_deu_para_sortear_com_restricoes_oferece_fechar_e_ajustar_restricoes() {
        val motivo = "Ana e Beto só podem tirar Carla Souza, e cada pessoa só pode ser tirada uma vez. " +
            "Desmarque uma dupla de um deles ou chame mais gente."
        montarGrupo(montandoCom { it.copy(duplas = listOf(anaEBeto), motivoDaFalhaDoSorteio = motivo) })
        texto("Não deu para sortear").assertExists()
        texto(motivo).assertExists()
        compose.onAllNodesWithText("Entendi").assertCountEquals(0)
        val dialogo = { compose.onNode(isDialog()) }
        bancada.percorrer("dialogo-nao-deu-para-sortear-com-restricoes", CAPTURAS_NORMAIS, alvo = dialogo)
        texto("Fechar").performClick()
        texto("Ajustar restrições").performClick()
        assertEquals(listOf("fechar-falha", "ajustar-restricoes"), registro.chamadas)
    }

    // --- diálogos e sheet ---

    @Test
    fun dialogo_sortear_agora_mostra_quantos_entram_e_nunca_um_par() {
        montarGrupo(montandoCom { it.copy(confirmarSorteio = true) })
        texto("Sortear agora?").assertExists()
        texto(
            "5 pessoas entram no sorteio. Depois dele, a lista fica travada. " +
                "Para mudar alguém, só começando outro grupo.",
        ).assertExists()
        // A captura vem antes dos cliques: o clique deixa o ripple do botão no quadro (a "nuvem" rosa no escuro).
        bancada.percorrer("dialogo-sortear-agora", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
        texto("Revisar").performClick()
        compose.onNode(hasText("Sortear") and hasAnyAncestor(isDialog()))
            .performClick()
        assertEquals(listOf("cancelar-sorteio", "confirmar-sorteio"), registro.chamadas)
    }

    @Test
    fun dialogo_nao_deu_para_sortear_mostra_o_motivo_e_so_entendi() {
        val motivo = "Ana e Beto só podem tirar Carla Souza, e cada pessoa só pode ser tirada uma vez. " +
            "Desmarque uma dupla de um deles ou chame mais gente."
        montarGrupo(montandoCom { it.copy(motivoDaFalhaDoSorteio = motivo) })
        texto("Não deu para sortear").assertExists()
        texto(motivo).assertExists()
        compose.onNodeWithText("Cancelar").assertDoesNotExist()
        bancada.percorrer("dialogo-nao-deu-para-sortear", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
        texto("Entendi").performClick()
        assertEquals(listOf("fechar-falha"), registro.chamadas)
    }

    @Test
    fun sheet_editar_nome_vem_preenchido_e_salvar_so_habilita_com_mudanca() {
        val estado = montandoCom {
            it.copy(edicao = EdicaoDeNome("id-Ana", original = "Ana", texto = "Ana"))
        }
        montarGrupo(estado)
        texto("Editar nome").assertExists()
        texto("Nada mudou ainda.").assertExists()
        // Spec, tela 4: o campo vem pré-preenchido com o texto selecionado (digitar já troca o nome).
        val campo = compose.onNode(hasSetTextAction() and hasAnyAncestor(isDialog())).fetchSemanticsNode().config
        assertEquals("Ana", campo[EditableText].text)
        assertEquals(TextRange(0, "Ana".length), campo[SemanticsProperties.TextSelectionRange])
        // "Salvar" desabilitado e "Cancelar" ficam juntos à direita, como no protótipo: o motivo não empurra o
        // "Cancelar" para a esquerda nem centraliza o "Salvar" sob ele.
        val cancelar = texto("Cancelar").getUnclippedBoundsInRoot()
        val salvar = compose.onNode(hasText("Salvar")).getUnclippedBoundsInRoot()
        val motivo = texto("Nada mudou ainda.").getUnclippedBoundsInRoot()
        assertTrue("Cancelar colado no Salvar: $cancelar $salvar", salvar.left - cancelar.right <= 12.dp)
        assertTrue("o motivo fica sobre o Salvar, não ao lado: $motivo $salvar", motivo.right <= salvar.right + 1.dp)
        assertTrue("o motivo fica acima do Salvar", motivo.bottom <= salvar.top)
        bancada.percorrer("sheet-editar-nome", CAPTURAS_NORMAIS, alvo = { compose.onNodeWithTag(TELA) })
    }

    @Test
    fun sheet_editar_nome_com_mudanca_habilita_salvar() {
        val estado = montandoCom {
            it.copy(edicao = EdicaoDeNome("id-Ana", original = "Ana", texto = "Ana Paula"))
        }
        montarGrupo(estado)
        texto("Salvar").assertIsEnabled().performClick()
        assertTrue(registro.chamadas.contains("salvar-edicao"))
    }
}

private fun ComposeContentTestRule.onAllNodesWithRemover() =
    onAllNodes(hasContentDescription("Remover", substring = true))

/** Nenhuma linha termina no meio de uma palavra: ao quebrar, o texto quebra entre palavras (spec, check 11). */
internal fun ComposeContentTestRule.assertNenhumaPalavraQuebrada() {
    val nos = onAllNodes(SemanticsMatcher.keyIsDefined(SemanticsActions.GetTextLayoutResult), useUnmergedTree = true)
        .fetchSemanticsNodes()
    nos.forEach { no ->
        val resultados = mutableListOf<TextLayoutResult>()
        no.config[SemanticsActions.GetTextLayoutResult].action?.invoke(resultados)
        resultados.forEach { layout ->
            val texto = layout.layoutInput.text.text
            for (linha in 0 until layout.lineCount - 1) {
                val fim = layout.getLineEnd(linha)
                val noMeioDaPalavra = fim in 1 until texto.length &&
                    texto[fim - 1].isLetterOrDigit() &&
                    texto[fim].isLetterOrDigit()
                assertTrue("palavra quebrada no meio em \"$texto\" (linha ${linha + 1})", !noMeioDaPalavra)
            }
        }
    }
}
