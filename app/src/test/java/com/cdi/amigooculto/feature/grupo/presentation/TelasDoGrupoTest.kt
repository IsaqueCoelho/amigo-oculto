package com.cdi.amigooculto.feature.grupo.presentation

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.semantics.SemanticsProperties.EditableText
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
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
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_FONTE_GRANDE
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_NORMAIS
import com.cdi.amigooculto.core.designsystem.componentes.ConfigDeCaptura
import com.cdi.amigooculto.core.designsystem.componentes.PASTA_DAS_CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.assertAlvosTocaveis
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.feature.grupo.presentation.inicio.GrupoResumo
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposAcoes
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposScreen
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposUiState
import com.cdi.amigooculto.feature.grupo.presentation.inicio.SituacaoDoCartao
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.CamposDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoAcoes
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoScreen
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoUiState
import com.cdi.amigooculto.feature.grupo.presentation.participantes.DestaqueDoItem
import com.cdi.amigooculto.feature.grupo.presentation.participantes.DialogoDeApagar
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
import java.time.LocalDate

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

internal fun pessoas(
    revelaram: Set<String> = emptySet(),
    ordem: List<String> = GENTE,
    comPin: Set<String> = emptySet(),
) = ordem.map { ParticipanteUi("id-$it", it, revelou = it in revelaram, comPin = it in comPin) }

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
        aoPedirApagar = { chamadas += "pedir-apagar" },
        aoCancelarApagar = { chamadas += "cancelar-apagar" },
        aoConfirmarApagar = { chamadas += "confirmar-apagar" },
        aoRever = { chamadas += "rever:$it" },
        aoPedirRefazer = { chamadas += "pedir-refazer" },
        aoCancelarRefazer = { chamadas += "cancelar-refazer" },
        aoConfirmarRefazer = { chamadas += "confirmar-refazer" },
        aoDispensarSorteioDesfeito = { chamadas += "dispensar-desfeito" },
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

private val SABADO = LocalDate.of(2025, 12, 20)
private val CARTAO_SORTEADO = GrupoResumo(
    "g1",
    "Família 2026",
    7,
    SituacaoDoCartao.Sorteado,
    2,
    dataDaTroca = SABADO,
    localDaTroca = "Casa da vó",
)
private val CARTAO_MONTANDO = GrupoResumo("g2", "Firma", 1, SituacaoDoCartao.Montando, 0)
private val CARTAO_CONCLUIDO = GrupoResumo("g3", "Amigos", 4, SituacaoDoCartao.Concluido, 4, localDaTroca = "Bar do Zé")
private val CARTAO_SO_DATA = GrupoResumo("g4", "Sem local", 2, SituacaoDoCartao.Montando, 0, dataDaTroca = SABADO)
private const val DESCRICAO_DO_SORTEADO =
    "Família 2026, 7 pessoas, sorteado, 2 de 7 revelaram, troca sábado 20 de dezembro, Casa da vó"
private const val DESCRICAO_DO_CONCLUIDO = "Amigos, 4 pessoas, concluído, troca Bar do Zé"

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

    /** Os textos do cartão ficam sob a descrição única dele (um alvo só): só a árvore sem fusão os enxerga. */
    private fun noDoCartao(valor: String) = compose.onNodeWithText(valor, useUnmergedTree = true)

    /** Check 11: nenhum texto cortado, sobreposto ou para fora da tela, e nenhuma palavra quebrada no meio. */
    private fun verificarTextos() {
        compose.assertTextosInteiros { compose.onNodeWithTag(TELA).fetchSemanticsNode().boundsInRoot }
        compose.assertNenhumaPalavraQuebrada()
    }

    private fun montarGrupo(estado: ParticipantesUiState) = bancada.montar {
        ParticipantesScreen(estado, AmigoSnackbarState(), registro.acoes())
    }

    // --- Meus grupos ---

    private fun listaDe(vararg grupos: GrupoResumo) = ListaGruposUiState(carregando = false, grupos = grupos.toList())

    private fun montarLista(
        estado: ListaGruposUiState,
        snackbar: AmigoSnackbarState = AmigoSnackbarState(),
        abertos: MutableList<String> = mutableListOf(),
        aoCriarGrupo: () -> Unit = {},
    ) = bancada.montar {
        ListaGruposScreen(
            estado = estado,
            snackbar = snackbar,
            acoes = ListaGruposAcoes(aoAbrirGrupo = { abertos += it }, aoCriarGrupo = aoCriarGrupo),
        )
    }

    @Test
    fun meus_grupos_na_primeira_vez_e_o_palco_com_o_letreiro_o_botao_e_a_nota() {
        var criou = 0
        montarLista(ListaGruposUiState(carregando = false), aoCriarGrupo = { criou++ })
        texto("Amigo Oculto").assertExists()
        texto("Sorteie, passe o celular e cada um raspa o seu. Ninguém fica sabendo dos outros.").assertExists()
        texto("Sem conta e sem internet: tudo fica só neste aparelho.").assertExists()
        texto("Criar grupo").assertHasClickAction().performClick()
        assertEquals(1, criou)
        bancada.percorrer("inicio-primeira-vez")
    }

    @Test
    fun meus_grupos_com_grupos_e_a_orla_com_os_cartoes_e_o_novo_grupo_no_rodape() {
        val abertos = mutableListOf<String>()
        var criou = 0
        montarLista(
            listaDe(CARTAO_SORTEADO, CARTAO_MONTANDO, CARTAO_CONCLUIDO),
            abertos = abertos,
            aoCriarGrupo = { criou++ },
        )
        texto("Meus grupos").assertExists()
        compose.onNodeWithContentDescription(DESCRICAO_DO_SORTEADO).assertHasClickAction().performClick()
        compose.onNodeWithContentDescription("Firma, 1 pessoa, montando").performClick()
        compose.onNodeWithContentDescription(DESCRICAO_DO_CONCLUIDO).performClick()
        assertEquals(listOf("g1", "g2", "g3"), abertos)
        texto("Novo grupo").assertHasClickAction().performClick()
        assertEquals(1, criou)
        compose.onAllNodesWithText("Começar outro grupo").assertCountEquals(0)
        compose.assertAlvosTocaveis()
        bancada.percorrer("inicio-com-grupos") {
            verificarTextos()
        }
    }

    @Test
    fun meus_grupos_lista_20_grupos_e_o_novo_grupo_segue_no_rodape() {
        val muitos = (1..20).map { GrupoResumo("g$it", "Grupo $it", 4, SituacaoDoCartao.Montando, 0) }
        montarLista(ListaGruposUiState(carregando = false, grupos = muitos))
        noDoCartao("Grupo 1").assertExists()
        texto("Novo grupo").assertHasClickAction()
        compose.onNodeWithContentDescription("Grupo 20, 4 pessoas, montando").performScrollTo().assertExists()
        texto("Novo grupo").assertHasClickAction()
    }

    @Test
    fun cada_cartao_diz_o_estado_com_icone_texto_e_a_linha_da_troca_so_quando_ha() {
        montarLista(listaDe(CARTAO_SORTEADO, CARTAO_MONTANDO, CARTAO_CONCLUIDO))

        noDoCartao("Sorteado").assertExists()
        noDoCartao("Montando").assertExists()
        noDoCartao("Concluído").assertExists()
        noDoCartao("7 pessoas").assertExists()
        noDoCartao("2 de 7 revelaram").assertExists()
        noDoCartao("Sáb., 20 de dez. · Casa da vó").assertExists()
        noDoCartao("Bar do Zé").assertExists()
        // Só o cartão com data e local junta os dois com "·"; os outros mostram o que há (ou nada).
        compose.onAllNodes(hasText("·", substring = true), useUnmergedTree = true).assertCountEquals(1)
    }

    @Test
    fun a_descricao_do_cartao_diz_a_troca_e_nunca_um_par() {
        montarLista(listaDe(CARTAO_SORTEADO, CARTAO_CONCLUIDO, CARTAO_SO_DATA))

        compose.onNodeWithContentDescription(
            "Família 2026, 7 pessoas, sorteado, 2 de 7 revelaram, troca sábado 20 de dezembro, Casa da vó",
        ).assertExists()
        compose.onNodeWithContentDescription("Amigos, 4 pessoas, concluído, troca Bar do Zé").assertExists()
        compose.onNodeWithContentDescription("Sem local, 2 pessoas, montando, troca sábado 20 de dezembro")
            .assertExists()
        listOf(DESCRICAO_DO_SORTEADO, DESCRICAO_DO_CONCLUIDO).forEach { descricao ->
            listOf("tirou", "→", "amigo oculto de").forEach { par ->
                assertTrue("a descrição «$descricao» fala de par", !descricao.contains(par))
            }
        }
    }

    @Test
    fun o_nome_do_grupo_de_40_caracteres_quebra_em_2_linhas_sem_cortar_o_cartao() {
        val nome = "Confraternização da Família Souza e Lima"
        montarLista(listaDe(GrupoResumo("g1", nome, 12, SituacaoDoCartao.Montando, 0)))
        noDoCartao(nome).assertExists()
        // Com a fonte a 200 % em 320 dp o nome passa de 2 linhas e a spec manda reticências ("até 2 linhas"): só as
        // capturas normais exigem o nome inteiro.
        bancada.percorrer("inicio-nome-de-40-caracteres", CAPTURAS_NORMAIS) { verificarTextos() }
    }

    /** O Grupo apagou e voltou: o snackbar "Família 2026 foi apagado." aparece sobre [estado], sem "Desfazer". */
    private fun assertAvisoDeGrupoApagadoSobre(estado: ListaGruposUiState) {
        val snackbar = AmigoSnackbarState()
        bancada.montar {
            val recursos = LocalResources.current
            LaunchedEffect(Unit) { snackbar.mostrar(recursos.getString(R.string.grupo_apagado, "Família 2026")) }
            ListaGruposScreen(estado, snackbar, ListaGruposAcoes(aoAbrirGrupo = {}, aoCriarGrupo = {}))
        }
        compose.mainClock.advanceTimeBy(ESPERA_MS)
        texto("Família 2026 foi apagado.").assertExists()
        compose.onAllNodesWithText("Desfazer").assertCountEquals(0)
    }

    @Test
    fun o_snackbar_do_grupo_apagado_aparece_na_lista_sem_desfazer() =
        assertAvisoDeGrupoApagadoSobre(listaDe(CARTAO_MONTANDO))

    @Test
    fun o_snackbar_do_grupo_apagado_aparece_na_primeira_vez_quando_era_o_ultimo_grupo() =
        assertAvisoDeGrupoApagadoSobre(ListaGruposUiState(carregando = false))

    @Test
    fun meus_grupos_carregando_nao_desenha_nada() {
        montarLista(ListaGruposUiState())
        compose.onAllNodesWithText("Criar grupo").assertCountEquals(0)
        compose.onAllNodesWithText("Novo grupo").assertCountEquals(0)
        compose.onAllNodesWithText("Meus grupos").assertCountEquals(0)
    }

    // --- Apagar grupo (tela 12) ---

    private fun sorteadoCom(revelaram: Int) = ParticipantesUiState(
        carregando = false,
        nomeDoGrupo = "Família 2026",
        etapa = EtapaDoGrupo.Sorteado,
        participantes = pessoas(revelaram = GENTE.take(revelaram).toSet()),
        revelaram = revelaram,
    )

    @Test
    fun o_menu_do_grupo_tem_apagar_grupo_em_erro_depois_de_editar_grupo() {
        montarGrupo(montando())
        compose.onNodeWithContentDescription("Mais opções").performClick()
        val editar = texto("Editar grupo").fetchSemanticsNode().boundsInRoot.top
        val apagar = texto("Apagar grupo").fetchSemanticsNode().boundsInRoot.top
        assertTrue("\"Apagar grupo\" vem depois de \"Editar grupo\"", apagar > editar)
        texto("Apagar grupo").assertHasClickAction().performClick()
        assertEquals(listOf("pedir-apagar"), registro.chamadas)
    }

    @Test
    fun o_menu_do_grupo_sorteado_e_do_concluido_tambem_tem_apagar_grupo() {
        montarGrupo(sorteadoCom(revelaram = 2))
        compose.onNodeWithContentDescription("Mais opções").performClick()
        texto("Apagar grupo").assertHasClickAction()
    }

    @Test
    fun apagar_o_grupo_montando_diz_o_que_some_sem_falar_de_pendentes() {
        montarGrupo(montando().copy(confirmarApagar = true))
        texto("Apagar o grupo Família 2026?").assertExists()
        texto(
            "Os nomes, as duplas, a troca, o sorteio e os PINs somem deste aparelho. Não dá para desfazer.",
        ).assertExists()
        compose.onAllNodes(hasText("sem revelar", substring = true)).assertCountEquals(0)
        compose.onAllNodesWithText("Desfazer").assertCountEquals(0)
        bancada.percorrer("dialogo-apagar-grupo-montando", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
    }

    @Test
    fun apagar_o_grupo_sorteado_diz_quantos_ainda_nao_revelaram_e_cancelar_e_o_foco_inicial() {
        montarGrupo(sorteadoCom(revelaram = 1).copy(confirmarApagar = true, participantes = pessoas().take(5)))
        texto("Apagar o grupo Família 2026?").assertExists()
        texto(
            "Os nomes, as duplas, a troca, o sorteio e os PINs somem deste aparelho. Não dá para desfazer. " +
                "Ainda tem 4 pessoas sem revelar.",
        ).assertExists()
        // O foco inicial em "Cancelar" e o botão Perigo são do `AmigoDialog(destrutivo = true)` e estão provados em
        // `OrganismosTest` (a janela do diálogo, no toque, não dá foco a botão): aqui a tela só precisa pedir
        // `destrutivo`, e a ordem Cancelar → Apagar grupo é a do componente.
        val cancelar = compose.onNode(hasText("Cancelar") and hasAnyAncestor(isDialog())).fetchSemanticsNode()
        val apagar = compose.onNode(hasText("Apagar grupo") and hasAnyAncestor(isDialog())).fetchSemanticsNode()
        assertTrue("Cancelar vem antes de Apagar grupo", cancelar.boundsInRoot.left < apagar.boundsInRoot.left)
        compose.onNode(hasText("Apagar grupo") and hasAnyAncestor(isDialog())).assertHasClickAction()
        bancada.percorrer("dialogo-apagar-grupo-sorteado", CAPTURAS_NORMAIS, alvo = { compose.onNode(isDialog()) })
        texto("Cancelar").performClick()
        compose.onNode(hasText("Apagar grupo") and hasAnyAncestor(isDialog())).performClick()
        assertEquals(listOf("cancelar-apagar", "confirmar-apagar"), registro.chamadas)
    }

    @Test
    fun apagar_o_grupo_com_uma_pessoa_pendente_fala_no_singular() {
        val quase = sorteadoCom(revelaram = 4).copy(confirmarApagar = true)
        montarGrupo(quase)
        compose.onNode(hasText("Ainda tem 1 pessoa sem revelar.", substring = true)).assertExists()
    }

    @Test
    @Config(qualifiers = "w320dp-h800dp-xhdpi", fontScale = 2f)
    fun dialogo_de_apagar_a_200_por_cento_em_320_dp_nao_corta_nada() {
        // O diálogo sozinho, como no `OrganismosTest`: o título do Grupo atrás dele não entra na conta das
        // sobreposições.
        bancada.montar { DialogoDeApagar(sorteadoCom(revelaram = 1).copy(confirmarApagar = true), registro.acoes()) }
        compose.onNodeWithText("Apagar o grupo Família 2026?").assertExists()
        bancada.percorrer(
            "dialogo-apagar-grupo",
            CAPTURAS_FONTE_GRANDE,
            alvo = { compose.onNode(isDialog()) },
        ) {
            assertAlvosDoDialogo()
            compose.assertTextosInteiros(raiz = { compose.onNode(isDialog()).fetchSemanticsNode().boundsInRoot })
        }
    }

    /** Check 5 só nos botões do diálogo: a tela atrás dele fica fora da janela de 320 dp e mede 0 x 0. */
    private fun assertAlvosDoDialogo(minimo: Float = 48f) {
        val botoes = compose.onAllNodes(hasClickAction() and hasAnyAncestor(isDialog())).fetchSemanticsNodes()
        assertTrue("o diálogo precisa ter botões", botoes.isNotEmpty())
        botoes.forEach { botao ->
            // O tamanho do próprio botão: o diálogo rola e o alvo pode estar parcialmente fora da janela.
            val largura = botao.size.width / compose.density.density
            val altura = botao.size.height / compose.density.density
            assertTrue("botão de ${largura}x$altura dp (< $minimo): ${botao.config}", largura >= minimo - 0.5f)
            assertTrue("botão de ${largura}x$altura dp (< $minimo): ${botao.config}", altura >= minimo - 0.5f)
        }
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
        texto(LISTA_TRAVADA).assertExists()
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
    fun grupo_sorteado_com_pin_mostra_o_item_tocavel_e_a_linha_lock_e_sem_pin_nao_e_tocavel() {
        montarGrupo(
            ParticipantesUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                etapa = EtapaDoGrupo.Sorteado,
                participantes = pessoas(revelaram = setOf("Ana", "Beto"), comPin = setOf("Ana")),
                revelaram = 2,
            ),
        )
        texto("Quem criou PIN pode rever o seu amigo: toque no nome.").assertExists()
        texto("Revelou · rever com PIN").assertExists()
        // Sem PIN (Beto): o chip "Revelou" e nenhuma ação, como no W1.
        compose.onNodeWithContentDescription("Beto, já revelou").assertHasNoClickAction()
        // Com PIN (Ana): o item todo abre o Rever, e a pessoa pendente segue sem ação.
        compose.onNodeWithContentDescription("Ana, já revelou. Toque duas vezes para rever com PIN.")
            .assertHasClickAction()
            .performClick()
        compose.onNodeWithContentDescription("Carla Souza, pendente").assertHasNoClickAction()
        assertEquals(listOf("rever:id-Ana"), registro.chamadas)
        compose.assertAlvosTocaveis()
        bancada.percorrer("grupo-sorteado-com-pin") { verificarTextos() }
    }

    @Test
    fun grupo_sem_nenhum_pin_nao_diz_pin_nem_rever() {
        montarGrupo(
            ParticipantesUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                etapa = EtapaDoGrupo.Sorteado,
                participantes = pessoas(revelaram = setOf("Ana")),
                revelaram = 1,
            ),
        )
        compose.onAllNodesWithText("PIN", substring = true, useUnmergedTree = true).assertCountEquals(0)
        compose.onAllNodes(hasContentDescription("PIN", substring = true), useUnmergedTree = true)
            .assertCountEquals(0)
    }

    @Test
    fun grupo_concluido_com_pin_tem_os_mesmos_itens_tocaveis_e_a_mesma_linha() {
        montarGrupo(
            ParticipantesUiState(
                carregando = false,
                nomeDoGrupo = "Família 2026",
                etapa = EtapaDoGrupo.Concluido,
                participantes = pessoas(revelaram = GENTE.toSet(), comPin = setOf("Carla Souza", "Davi")),
                revelaram = 5,
            ),
        )
        texto("Quem criou PIN pode rever o seu amigo: toque no nome.").assertExists()
        compose.onAllNodesWithText("Revelou · rever com PIN").assertCountEquals(2)
        compose.onNodeWithContentDescription("Davi, já revelou. Toque duas vezes para rever com PIN.")
            .assertHasClickAction()
            .performClick()
        assertEquals(listOf("rever:id-Davi"), registro.chamadas)
        bancada.percorrer("grupo-concluido-com-pin") { verificarTextos() }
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
        texto(LISTA_TRAVADA).assertExists()
        compose.onNode(hasText("Refazer sorteio") and hasClickAction()).assertHasClickAction()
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
                "Para mudar alguém, é preciso refazer o sorteio.",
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
