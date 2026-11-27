package com.cdi.amigooculto.feature.grupo.presentation

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.test.core.app.ApplicationProvider
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.BancadaDeGaleria
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_FONTE_GRANDE
import com.cdi.amigooculto.core.designsystem.componentes.CAPTURAS_NORMAIS
import com.cdi.amigooculto.core.designsystem.componentes.ConfigDeCaptura
import com.cdi.amigooculto.core.designsystem.componentes.PASTA_DAS_CAPTURAS
import com.cdi.amigooculto.core.designsystem.componentes.TELA_320_DP
import com.cdi.amigooculto.core.designsystem.componentes.assertAlvosTocaveis
import com.cdi.amigooculto.core.designsystem.componentes.assertTextosInteiros
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.EscolhaDeDupla
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.EscolherDuplaSheet
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesAcoes
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesScreen
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesUiState
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.captureScreenRoboImage
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

private val PESSOAS = listOf("Ana", "Beto", "Carla Souza", "Davi")
    .mapIndexed { i, nome -> Participante("p${i + 1}", nome) }

private val ANA_E_BETO = DuplaUi("p1", "Ana", "p2", "Beto")
private val CARLA_E_DAVI = DuplaUi("p3", "Carla Souza", "p4", "Davi")

// As telas percorridas a 200 % em 320 dp passam de 800 dp e a coluna real rola, mas o nó que rola para fora da área
// visível mede 0 x 0 e o check de texto inteiro precisa vê-lo: elas rodam numa janela mais alta (TASK-016). As sheets
// ficam na janela do celular, para a captura mostrar a folha como o usuário a vê.
private const val JANELA_ALTA = "w360dp-h1600dp-xhdpi"

private const val MOTIVO = "Ana e Beto só podem tirar Carla Souza, e cada pessoa só pode ser tirada uma vez. " +
    "Desmarque uma dupla de um deles ou chame mais gente."

private fun estado(
    duplas: List<DuplaUi> = emptyList(),
    gente: List<Participante> = PESSOAS,
    ajuste: (RestricoesUiState) -> RestricoesUiState = { it },
) = ajuste(RestricoesUiState(carregando = false, participantes = gente, duplas = duplas))

private class RegistroDasRestricoes {
    val chamadas = mutableListOf<String>()

    fun acoes() = RestricoesAcoes(
        aoVoltar = { chamadas += "voltar" },
        aoMarcar = { chamadas += "marcar" },
        aoDesmarcar = { chamadas += "desmarcar:${it.chave}" },
        aoAlternarPessoa = { chamadas += "alternar:$it" },
        aoSalvarDupla = { chamadas += "salvar" },
        aoCancelarEscolha = { chamadas += "cancelar" },
        aoTentarDeNovo = { chamadas += "tentar" },
    )
}

/**
 * A tela 5, "Quem não se tira": vazio, com duplas, impossível, poucos participantes, a sheet (0, 1 e 2 escolhidas) e o
 * modo só leitura de depois do sorteio, com os textos da spec, alvos de 48 dp e capturas (claro, escuro e 200 % em
 * 320 dp). Só mostra nomes de quem está proibido de se tirar.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
class TelasDeRestricoesTest {
    @get:Rule
    val compose = createComposeRule()

    private val bancada = BancadaDeGaleria(compose)
    private val registro = RegistroDasRestricoes()

    private fun texto(valor: String) = compose.onNodeWithText(valor)

    private fun montar(estado: RestricoesUiState) = bancada.montar {
        val altura = if (bancada.configuracao.fonteGrande) ALTURA_320 else ALTURA_360
        Box(modifier = Modifier.fillMaxWidth().height(altura.dp)) {
            RestricoesScreen(estado, AmigoSnackbarState(), registro.acoes())
        }
    }

    /** A sheet é outra janela: montada sozinha, nenhum texto da tela atrás dela entra na conta de sobreposição. */
    private fun montarSheet(estado: RestricoesUiState) = bancada.montar {
        EscolherDuplaSheet(estado, checkNotNull(estado.escolha), registro.acoes())
    }

    private fun verificarTextos() = compose.assertTextosInteiros()

    // --- vazio, com duplas, impossível, poucos ---

    @Test
    @Config(qualifiers = JANELA_ALTA)
    fun vazio_ensina_e_o_rodape_marca_duas_pessoas() {
        montar(estado())
        texto("Quem não se tira").assertExists()
        texto("Casal, irmãos, quem mora junto: marque duas pessoas e uma não vai tirar a outra.").assertExists()
        texto("Ninguém marcado ainda").assertExists()
        texto("Casais costumam preferir não se tirar. Marque duas pessoas e o sorteio respeita.").assertExists()
        compose.onAllNodesWithText("Do jeito que está, não dá para sortear.", substring = true).assertCountEquals(0)
        texto("Marcar duas pessoas").assertIsEnabled().assertHasClickAction().performClick()
        compose.onNodeWithContentDescription("Voltar").performClick()
        assertEquals(listOf("marcar", "voltar"), registro.chamadas)
        compose.assertAlvosTocaveis()
        bancada.percorrer("restricoes-vazio") { verificarTextos() }
    }

    @Test
    @Config(qualifiers = JANELA_ALTA)
    fun com_duplas_lista_cada_uma_com_apoio_e_o_close_que_desmarca_direto() {
        montar(estado(duplas = listOf(CARLA_E_DAVI, ANA_E_BETO)))
        compose.onAllNodesWithText("não se tiram").assertCountEquals(2)
        texto("Ana e Beto").assertExists()
        texto("Carla Souza e Davi").assertExists()
        compose.onAllNodesWithText("Ninguém marcado ainda").assertCountEquals(0)
        compose.onNodeWithContentDescription("Desmarcar Ana e Beto").assertHasClickAction().performClick()
        compose.onNodeWithContentDescription("Desmarcar Carla Souza e Davi").performClick()
        assertEquals(listOf("desmarcar:p1/p2", "desmarcar:p3/p4"), registro.chamadas)
        compose.assertAlvosTocaveis()
        bancada.percorrer("restricoes-com-duplas") { verificarTextos() }
    }

    @Test
    @Config(qualifiers = JANELA_ALTA)
    fun impossivel_mostra_o_aviso_com_o_motivo_do_dominio_como_regiao_viva_educada() {
        montar(estado(duplas = listOf(ANA_E_BETO)) { it.copy(motivoDoImpossivel = MOTIVO) })
        texto("Do jeito que está, não dá para sortear. $MOTIVO").assertExists()
        // o banner de aviso é uma região viva educada: o leitor de tela lê o aviso e o motivo como um texto só
        val aviso = hasText("Do jeito que está, não dá para sortear.", substring = true)
        val regiaoViva = hasAnyAncestor(SemanticsMatcher.keyIsDefined(SemanticsProperties.LiveRegion))
        compose.onNode(aviso and regiaoViva).assertExists()
        texto("Ana e Beto").assertExists()
        bancada.percorrer("restricoes-impossivel") { verificarTextos() }
    }

    @Test
    @Config(qualifiers = JANELA_ALTA)
    fun com_menos_de_3_pessoas_o_corpo_e_o_motivo_do_botao_dizem_o_que_fazer_e_o_botao_desabilita() {
        montar(estado(gente = PESSOAS.take(2)))
        compose.onAllNodesWithText("Adicione pelo menos 3 pessoas antes de marcar quem não se tira.")
            .assertCountEquals(2)
        texto("Marcar duas pessoas").assertIsNotEnabled()
        compose.onAllNodesWithText("Casal, irmãos, quem mora junto: marque duas pessoas e uma não vai tirar a outra.")
            .assertCountEquals(0)
        bancada.percorrer("restricoes-poucos") { verificarTextos() }
    }

    @Test
    fun falha_ao_salvar_mostra_o_banner_com_tentar_de_novo() {
        montar(estado(duplas = listOf(ANA_E_BETO)) { it.copy(falhaAoSalvar = true) })
        texto("Não deu para guardar a última mudança. Confira se o aparelho tem espaço.").assertExists()
        texto("Tentar de novo").performClick()
        assertEquals(listOf("tentar"), registro.chamadas)
    }

    // --- depois do sorteio: só leitura (D9 = A, T13) ---

    @Test
    @Config(qualifiers = JANELA_ALTA)
    fun so_leitura_lista_as_duplas_sem_close_sem_marcar_e_sem_sheet() {
        // mesmo com uma escolha pendente no estado, a sheet não abre: o modo é da situação do grupo
        val leitura = estado(duplas = listOf(ANA_E_BETO, CARLA_E_DAVI)) {
            it.copy(somenteLeitura = true, escolha = EscolhaDeDupla(listOf("p1")))
        }
        montar(leitura)
        texto("Ana e Beto").assertExists()
        texto("Carla Souza e Davi").assertExists()
        compose.onAllNodesWithText("não se tiram").assertCountEquals(2)
        compose.onAllNodes(hasContentDescription("Desmarcar", substring = true)).assertCountEquals(0)
        compose.onAllNodesWithText("Marcar duas pessoas").assertCountEquals(0)
        compose.onAllNodesWithText("Quem não deve se tirar?").assertCountEquals(0)
        compose.onAllNodes(isDialog()).assertCountEquals(0)
        texto("O sorteio já foi feito, então as duplas não mudam.").assertExists()
        bancada.percorrer("restricoes-so-leitura") { verificarTextos() }
    }

    @Test
    fun so_leitura_sem_duplas_nao_convida_a_marcar() {
        montar(estado { it.copy(somenteLeitura = true) })
        texto("Ninguém marcado ainda").assertExists()
        texto("Nenhuma dupla foi marcada antes do sorteio.").assertExists()
        compose.onAllNodesWithText("Marcar duas pessoas").assertCountEquals(0)
        compose.onAllNodesWithText("Casais costumam preferir não se tirar. Marque duas pessoas e o sorteio respeita.")
            .assertCountEquals(0)
    }

    // --- a sheet "Quem não deve se tirar?" ---

    private fun comSheet(escolhidas: List<String>, duplas: List<DuplaUi> = emptyList()) =
        estado(duplas = duplas) { it.copy(escolha = EscolhaDeDupla(escolhidas)) }

    private fun conferirSheetSemEscolha() {
        texto("Quem não deve se tirar?").assertExists()
        texto("Uma não vai tirar a outra.").assertExists()
        texto("0 de 2").assertExists()
        PESSOAS.forEach { texto(it.nome).assertIsOff().assertIsEnabled() }
        texto("Escolha 2 pessoas.").assertExists()
        texto("Salvar").assertIsNotEnabled()
        texto("Cancelar").assertIsEnabled()
    }

    @Test
    fun sheet_sem_ninguem_escolhido_lista_todos_de_a_a_z_e_salvar_diz_escolha_2_pessoas() {
        montarSheet(comSheet(emptyList()))
        conferirSheetSemEscolha()
        compose.onNodeWithText("Ana").performClick()
        assertEquals(listOf("alternar:p1"), registro.chamadas)
        sheetCaptura("restricoes-sheet-0", CAPTURAS_NORMAIS) { conferirSheetSemEscolha() }
    }

    @Test
    fun sheet_com_uma_escolhida_desabilita_quem_ja_forma_dupla_com_ela_e_diz_escolha_mais_1() {
        montarSheet(comSheet(listOf("p1"), duplas = listOf(ANA_E_BETO)))
        conferirSheetComUma()
        // quem já forma dupla não responde ao toque; quem não forma, sim
        compose.onNodeWithText("Beto").performClick()
        compose.onNodeWithText("Carla Souza").performClick()
        assertEquals(listOf("alternar:p3"), registro.chamadas)
        sheetCaptura("restricoes-sheet-1", CAPTURAS_NORMAIS) { conferirSheetComUma() }
    }

    private fun conferirSheetComUma() {
        texto("1 de 2").assertExists()
        texto("Ana").assertIsOn().assertIsEnabled()
        val ana = compose.onNodeWithText("Ana").fetchSemanticsNode().config
        assertEquals("marcada, 1 de 2", ana[SemanticsProperties.StateDescription])
        val beto = compose.onNodeWithText("Beto").assertIsNotEnabled().assertIsOff().fetchSemanticsNode().config
        assertEquals(listOf("Beto", "Já não se tiram"), beto[SemanticsProperties.Text].map { it.text })
        compose.onAllNodesWithText("Já não se tiram").assertCountEquals(1)
        texto("Carla Souza").assertIsEnabled().assertIsOff()
        texto("Davi").assertIsEnabled()
        texto("Escolha mais 1 pessoa.").assertExists()
        texto("Salvar").assertIsNotEnabled()
    }

    @Test
    fun sheet_com_duas_escolhidas_habilita_salvar_e_desabilita_as_demais() {
        montarSheet(comSheet(listOf("p3", "p4")))
        conferirSheetComDuas()
        texto("Salvar").performClick()
        texto("Cancelar").performClick()
        compose.onNodeWithText("Ana").performClick()
        assertEquals(listOf("salvar", "cancelar"), registro.chamadas)
        sheetCaptura("restricoes-sheet-2", CAPTURAS_NORMAIS) { conferirSheetComDuas() }
    }

    private fun conferirSheetComDuas() {
        texto("2 de 2").assertExists()
        val davi = compose.onNodeWithText("Davi").assertIsOn().assertIsEnabled().fetchSemanticsNode().config
        assertEquals("marcada, 2 de 2", davi[SemanticsProperties.StateDescription])
        texto("Carla Souza").assertIsOn().assertIsEnabled()
        texto("Ana").assertIsNotEnabled().assertIsOff()
        texto("Beto").assertIsNotEnabled().assertIsOff()
        compose.onAllNodesWithText("Escolha 2 pessoas.").assertCountEquals(0)
        compose.onAllNodesWithText("Escolha mais 1 pessoa.").assertCountEquals(0)
        texto("Salvar").assertIsEnabled()
    }

    @Test
    fun sheet_com_falha_ao_gravar_mostra_o_aviso_dentro_dela() {
        montar(estado { it.copy(escolha = EscolhaDeDupla(listOf("p1", "p2"), falhaAoSalvar = true)) })
        texto("Não deu para guardar a última mudança. Confira se o aparelho tem espaço.").assertExists()
        texto("Tentar de novo").performClick()
        assertEquals(listOf("salvar"), registro.chamadas)
    }

    @Test
    fun sheet_com_50_pessoas_rola_e_mantem_as_acoes_a_vista() {
        val cinquenta = List(50) { Participante("p$it", "Pessoa ${it.toString().padStart(2, '0')}") }
        montar(estado(gente = cinquenta) { it.copy(escolha = EscolhaDeDupla(listOf("p0"))) })
        texto("Quem não deve se tirar?").assertExists()
        texto("Salvar").assertExists()
        texto("Cancelar").assertExists()
        texto("1 de 2").assertExists()
        // a lista é preguiçosa: só as primeiras linhas estão compostas, as ações continuam à vista
        compose.onAllNodesWithText("Pessoa 49").assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = TELA_320_DP, fontScale = 2f)
    fun sheet_com_fonte_a_200_por_cento_em_320dp_nao_corta_texto() {
        montarSheet(comSheet(listOf("p1"), duplas = listOf(ANA_E_BETO)))
        sheetCaptura("restricoes-sheet-1", CAPTURAS_FONTE_GRANDE) {
            compose.onNodeWithText("Quem não deve se tirar?").assertExists()
            texto("Já não se tiram").assertExists()
            texto("Escolha mais 1 pessoa.").assertExists()
        }
    }

    @OptIn(ExperimentalRoborazziApi::class)
    private fun sheetCaptura(nome: String, configs: List<ConfigDeCaptura>, conferir: () -> Unit) {
        configs.forEach { config ->
            bancada.usar(config)
            captureScreenRoboImage("$PASTA_DAS_CAPTURAS/$nome-${config.nome}.png")
            conferir()
            compose.assertTextosInteiros(raiz = ::telaInteira)
        }
    }

    /** A janela da sheet ocupa a tela: é dentro dela que nenhum texto pode sair. */
    private fun telaInteira(): Rect {
        val medidas = ApplicationProvider.getApplicationContext<Application>().resources.displayMetrics
        return Rect(0f, 0f, medidas.widthPixels.toFloat(), medidas.heightPixels.toFloat())
    }

    private companion object {
        const val ALTURA_360 = 800
        const val ALTURA_320 = 1500
    }
}

