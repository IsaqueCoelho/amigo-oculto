package com.cdi.amigooculto.navigation

import android.content.Intent
import android.os.Bundle
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.annotation.StringRes
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasContentDescription
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.isPopup
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTextReplacement
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavHostController
import androidx.navigation.compose.ComposeNavigator
import androidx.navigation.compose.rememberNavController
import androidx.navigation.createGraph
import androidx.navigation.toRoute
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmMemoria
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.navigation.GrupoRotas
import com.cdi.amigooculto.feature.grupo.navigation.grupoGraph
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonicoFalso
import com.cdi.amigooculto.feature.revelacao.navigation.RevelacaoRotas
import com.cdi.amigooculto.feature.revelacao.navigation.revelacaoGraph
import com.cdi.amigooculto.testsupport.containerDeTeste
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

/**
 * O app navega Meus grupos → Novo grupo → Grupo → Passagem → Vez → Fim → Meus grupos por callbacks (ADR-8), com as
 * telas reais do grupo e da revelação (a Vez abre em Confirmando e vai à raspadinha por dentro, ADR-14). A pilha depois
 * do sorteio é a da spec: Meus grupos › Grupo (Sorteado) › Passagem.
 */
@RunWith(RobolectricTestRunner::class)
@Config(qualifiers = "w360dp-h800dp-xhdpi")
@Suppress("LargeClass") // TASK-018: o fluxo do app inteiro, grupos salvos incluídos, numa classe só.
class AppNavHostTest {
    private companion object {
        /** A saída da vez e a gravação da revelação rodam fora da composição: o teste espera por elas. */
        const val ESPERA_MS = 10_000L
    }

    @get:Rule
    val compose = createAndroidComposeRule<ComponentActivity>()

    private lateinit var navController: NavHostController
    private var aberturasResolvidas = 0

    private val janelaSegura: Boolean
        get() = compose.activity.window.attributes.flags and WindowManager.LayoutParams.FLAG_SECURE != 0

    private fun abrir(container: AppContainer = containerDeTeste()) {
        compose.setContent {
            navController = rememberNavController()
            AmigoOcultoTheme {
                AppNavHost(container, navController = navController, aoResolverAbertura = { aberturasResolvidas++ })
            }
        }
        compose.waitForIdle()
    }

    private fun texto(@StringRes id: Int, vararg argumentos: Any): String = compose.activity.getString(id, *argumentos)

    private fun clicar(@StringRes botao: Int) {
        compose.onNodeWithText(texto(botao)).performClick()
        compose.waitForIdle()
    }

    private fun assertTexto(@StringRes id: Int) = compose.onNodeWithText(texto(id)).assertIsDisplayed()

    /** Destinos na pilha, do fundo ao topo, sem o grafo raiz. */
    private fun pilha() = navController.currentBackStack.value
        .mapNotNull { it.destination.route?.substringAfterLast('.')?.substringBefore('/')?.substringBefore('?') }
        .filter { it != "null" }

    private fun voltar() {
        compose.runOnUiThread { compose.activity.onBackPressedDispatcher.onBackPressed() }
        compose.waitForIdle()
    }

    /** Digita no primeiro campo de texto da tela: o Nome (Novo grupo tem também Local e Valor) ou o do participante. */
    private fun digitarNoCampo(texto: String) {
        compose.onAllNodes(hasSetTextAction())[0].performTextInput(texto)
        compose.waitForIdle()
    }

    /** Digita no campo [indice] (0 Nome, 1 Local, 2 Valor no formulário do grupo). */
    private fun digitarNoCampo(indice: Int, texto: String) {
        compose.onAllNodes(hasSetTextAction())[indice].performTextInput(texto)
        compose.waitForIdle()
    }

    private fun abrirOMenuEEscolher(item: String) {
        compose.onNodeWithContentDescription(texto(R.string.ds_mais_opcoes)).performClick()
        compose.onNodeWithText(item).performClick()
        compose.waitForIdle()
    }

    /** Primeira vez → "Criar grupo" → nome → "Criar grupo": termina no Grupo vazio. */
    private fun criarOGrupo(nome: String = "Família 2026") {
        clicar(R.string.grupo_inicio_criar)
        digitarNoCampo(nome)
        clicar(R.string.grupo_novo_criar)
    }

    private fun adicionar(vararg nomes: String) = nomes.forEach {
        digitarNoCampo(it)
        compose.onNodeWithContentDescription(texto(R.string.grupo_campo_adicionar)).performClick()
        compose.waitForIdle()
    }

    private fun sortearConfirmando() {
        clicar(R.string.grupo_sortear)
        compose.onNode(hasText(texto(R.string.grupo_sortear)) and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
    }

    private fun esperarTexto(@StringRes id: Int) = compose.waitUntil(ESPERA_MS) {
        compose.onAllNodes(hasText(texto(id))).fetchSemanticsNodes().isNotEmpty()
    }

    /** A saída da vez é assíncrona (apaga o sinal da vez antes de navegar): espera a `Vez` sair da pilha. */
    private fun esperarASaidaDaVez() {
        compose.waitUntil(ESPERA_MS) {
            // A volta da gravação (escopo da aplicação) para a thread principal só roda quando o Looper é esvaziado.
            shadowOf(Looper.getMainLooper()).idle()
            !pilha().contains("Vez")
        }
        compose.waitForIdle()
    }

    private fun semTexto(@StringRes id: Int) = compose.onAllNodes(hasText(texto(id))).fetchSemanticsNodes().isEmpty()

    /**
     * Uma pessoa pega o celular: toca no próprio nome, confirma, toca em "Revelar sem raspar" e esconde. Termina na
     * Passagem (ou no Fim, se era a última).
     */
    private fun revelarComo(nome: String) {
        compose.onNodeWithText(nome).performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_pular)
        clicar(R.string.revelacao_pin_pular)
        esperarTexto(R.string.ds_raspadinha_revelar_sem_raspar)
        clicar(R.string.ds_raspadinha_revelar_sem_raspar)
        esperarTexto(R.string.revelacao_vez_esconder)
        clicar(R.string.revelacao_vez_esconder)
        esperarASaidaDaVez()
    }

    private fun montarESortear() {
        abrir()
        criarOGrupo()
        adicionar("Ana", "Beto", "Carla Souza")
        sortearConfirmando()
    }

    private fun containerComGrupo(situacao: String): AppContainer {
        val container = containerDeTeste()
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val todos = gente.map { it.id }.toSet()
        val sorteio = when (situacao) {
            "montando" -> null
            "pendentes" -> sorteioDeTeste(gente, revelados = setOf("p1"))
            else -> sorteioDeTeste(gente, revelados = todos)
        }
        val grupo = grupoCompleto(id = "g1", participantes = gente, sorteio = sorteio)
        runBlocking { container.grupo.repositorio.criar(grupo) }
        return container
    }

    @Test
    fun abre_em_meus_grupos_na_primeira_vez_e_solta_a_abertura() {
        abrir()
        assertTexto(R.string.grupo_inicio_criar)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())
        assertEquals(1, aberturasResolvidas)
        assertFalse(janelaSegura)
    }

    @Test
    fun percorre_do_inicio_ao_fim_e_volta_a_meus_grupos_com_a_pilha_limpa() {
        montarESortear()
        val passagem = navController.currentBackStackEntry!!.toRoute<RevelacaoRotas.Passagem>()
        assertTexto(R.string.revelacao_passagem_titulo)

        compose.onNodeWithText("Ana").performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        val vez = navController.currentBackStackEntry!!.toRoute<RevelacaoRotas.Vez>()
        assertEquals(passagem.grupoId, vez.grupoId)
        assertTexto(R.string.revelacao_confirmar_revelar)
        voltar()
        assertTexto(R.string.revelacao_passagem_titulo)

        revelarComo("Ana")
        revelarComo("Beto")
        assertEquals(listOf("ListaGrupos", "Participantes", "Passagem"), pilha())
        revelarComo("Carla Souza")
        assertTrue(navController.currentDestination!!.hasRoute<RevelacaoRotas.Fim>())
        assertTexto(R.string.revelacao_fim_titulo)

        clicar(R.string.revelacao_fim_concluir)
        assertTexto(R.string.grupo_inicio_novo)
        assertEquals("só Meus grupos fica na pilha", listOf("ListaGrupos"), pilha())
    }

    @Test
    fun a_pilha_depois_do_sorteio_e_meus_grupos_grupo_passagem() {
        montarESortear()

        assertEquals(listOf("ListaGrupos", "Participantes", "Passagem"), pilha())
        val grupoId = navController.currentBackStackEntry!!.toRoute<RevelacaoRotas.Passagem>().grupoId
        val grupo = navController.getBackStackEntry<GrupoRotas.Participantes>().toRoute<GrupoRotas.Participantes>()
        assertEquals(grupoId, grupo.grupoId)
    }

    @Test
    fun voltar_da_passagem_leva_ao_grupo_sorteado_e_dele_a_meus_grupos() {
        montarESortear()

        voltar()
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Participantes>())
        assertTexto(R.string.grupo_sorteio_feito)
        assertTexto(R.string.grupo_comecar_passagem)

        voltar()
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())
        assertTexto(R.string.grupo_inicio_novo)
    }

    // --- TASK-016: Quem não se tira ---

    @Test
    fun quem_nao_se_tira_marca_uma_dupla_pela_sheet_e_voltar_leva_ao_grupo_com_o_resumo() {
        abrir(containerComGrupo("montando"))
        assertTexto(R.string.grupo_duplas_ninguem)

        clicar(R.string.grupo_restricoes_titulo)
        assertEquals(listOf("ListaGrupos", "Participantes", "Restricoes"), pilha())
        val rota = navController.currentBackStackEntry!!.toRoute<GrupoRotas.Restricoes>()
        assertEquals("só o id viaja na rota", "g1", rota.grupoId)
        assertTexto(R.string.grupo_restricoes_vazio_titulo)

        clicar(R.string.grupo_restricoes_marcar)
        compose.onNodeWithText("Ana").performClick()
        compose.onNodeWithText("Beto").performClick()
        clicar(R.string.grupo_acao_salvar)
        compose.onNodeWithText("Ana e Beto").assertIsDisplayed()
        assertTexto(R.string.grupo_restricoes_dupla_apoio)

        voltar()
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Participantes>())
        compose.onNodeWithText("Ana e Beto").assertIsDisplayed()
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
    }

    @Test
    fun conjunto_impossivel_avisa_nas_duas_telas_e_o_ajustar_restricoes_do_dialogo_leva_a_tela_5() {
        val motivo = "Ana e Beto só podem tirar Carla Souza, e cada pessoa só pode ser tirada uma vez. " +
            "Desmarque uma dupla de um deles ou chame mais gente."
        val sorteador = SorteadorFalso { ResultadoSorteio.Falha(motivo) }
        val container = AppContainer(FabricaDeDocumentStoreEmMemoria(), sorteador, RelogioMonotonicoFalso())
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val dupla = listOf(Restricao("p1", "p2"), Restricao("p2", "p1"))
        val grupo = grupoCompleto(id = "g1", participantes = gente, restricoes = dupla)
        runBlocking { container.grupo.repositorio.criar(grupo) }
        abrir(container)

        assertTexto(R.string.grupo_duplas_travam)
        assertTexto(R.string.grupo_sortear_motivo_restricoes)
        compose.onNodeWithText(texto(R.string.grupo_sortear)).assertIsNotEnabled()

        clicar(R.string.grupo_restricoes_titulo)
        compose.onNodeWithText("${texto(R.string.grupo_restricoes_aviso)} $motivo").assertIsDisplayed()
    }

    @Test
    fun depois_do_sorteio_a_linha_abre_a_tela_5_so_leitura_pela_situacao_do_grupo() {
        abrir(containerComGrupo("pendentes"))
        voltar()
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.Participantes>())
        assertTexto(R.string.grupo_sorteio_feito)

        clicar(R.string.grupo_restricoes_titulo)
        assertEquals(listOf("ListaGrupos", "Participantes", "Restricoes"), pilha())
        assertEquals("g1", navController.currentBackStackEntry!!.toRoute<GrupoRotas.Restricoes>().grupoId)
        assertTexto(R.string.grupo_restricoes_somente_leitura_vazio)
        assertTrue(semTexto(R.string.grupo_restricoes_marcar))
        assertTrue(semTexto(R.string.grupo_restricoes_vazio_corpo))
    }

    @Test
    fun novo_grupo_substitui_a_si_mesmo_pelo_grupo_na_pilha() {
        abrir()
        criarOGrupo()
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        compose.onNodeWithText(texto(R.string.grupo_vazio_titulo)).assertExists()
    }

    @Test
    fun criar_o_grupo_com_local_e_valor_mostra_a_troca_no_grupo() {
        abrir()
        clicar(R.string.grupo_inicio_criar)
        digitarNoCampo(0, "Família 2026")
        digitarNoCampo(1, "Casa da vó")
        digitarNoCampo(2, "49,90")
        clicar(R.string.grupo_novo_criar)

        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        compose.onNodeWithContentDescription("Troca: Casa da vó, valor sugerido R$ 49,90. Toque para editar.")
            .assertExists()
        assertTrue(semTexto(R.string.grupo_troca_combinar))
    }

    @Test
    fun combinar_data_local_e_valor_abre_o_editar_grupo_e_salvar_volta_ao_grupo_com_o_resumo() {
        abrir()
        criarOGrupo()
        clicar(R.string.grupo_troca_combinar)
        assertEquals(listOf("ListaGrupos", "Participantes", "Troca"), pilha())
        assertTexto(R.string.grupo_editar_grupo)

        compose.onNodeWithText(texto(R.string.grupo_editar_sem_mudanca)).assertIsDisplayed()
        digitarNoCampo(1, "Casa da vó")
        digitarNoCampo(2, "50")
        clicar(R.string.grupo_acao_salvar)

        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        compose.onNodeWithContentDescription("Troca: Casa da vó, valor sugerido R$ 50. Toque para editar.")
            .assertExists()
    }

    @Test
    fun editar_grupo_pelo_menu_renomeia_o_grupo_e_a_barra_mostra_o_nome_novo() {
        abrir()
        criarOGrupo("Família 2026")
        abrirOMenuEEscolher(texto(R.string.grupo_editar_grupo))
        assertEquals(listOf("ListaGrupos", "Participantes", "Troca"), pilha())
        compose.onNodeWithText("Família 2026").assertExists()

        compose.onAllNodes(hasSetTextAction())[0].performTextReplacement("Firma 2027")
        compose.waitForIdle()
        clicar(R.string.grupo_acao_salvar)

        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        compose.onNodeWithText("Firma 2027").assertIsDisplayed()
        voltar()
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())
        compose.onNodeWithContentDescription("Firma 2027", substring = true).assertExists()
    }

    @Test
    fun editar_grupo_sem_mudanca_fecha_direto_e_com_mudanca_pergunta_antes_de_descartar() {
        abrir()
        criarOGrupo("Família 2026")
        clicar(R.string.grupo_troca_combinar)
        voltar()
        assertEquals("sem mudança o Voltar fecha", listOf("ListaGrupos", "Participantes"), pilha())

        clicar(R.string.grupo_troca_combinar)
        digitarNoCampo(1, "Casa da vó")
        voltar()
        assertTexto(R.string.grupo_descartar_mudancas_titulo)
        assertEquals(listOf("ListaGrupos", "Participantes", "Troca"), pilha())

        clicar(R.string.grupo_descartar_continuar)
        assertEquals(listOf("ListaGrupos", "Participantes", "Troca"), pilha())
        voltar()
        clicar(R.string.grupo_descartar_confirmar)
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        assertTexto(R.string.grupo_troca_combinar)
    }

    @Test
    fun editar_grupo_depois_do_sorteio_guarda_a_troca_e_a_passagem_segue_igual() {
        montarESortear()
        voltar() // Passagem → Grupo (Sorteado)
        abrirOMenuEEscolher(texto(R.string.grupo_editar_grupo))
        digitarNoCampo(1, "Casa da vó")
        clicar(R.string.grupo_acao_salvar)

        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        compose.onNodeWithContentDescription("Troca: Casa da vó. Toque para editar.").assertExists()
        clicar(R.string.grupo_comecar_passagem)
        assertTexto(R.string.revelacao_passagem_titulo)
        compose.onNodeWithText("Ana").assertExists()
    }

    @Test
    fun novo_grupo_com_texto_pergunta_antes_de_descartar_e_sem_texto_fecha() {
        abrir()
        clicar(R.string.grupo_inicio_criar)
        voltar()
        assertTrue("sem texto o Voltar fecha", navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())

        clicar(R.string.grupo_inicio_criar)
        digitarNoCampo("Firma")
        voltar()
        assertTexto(R.string.grupo_descartar_titulo)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.NovoGrupo>())

        clicar(R.string.grupo_descartar_continuar)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.NovoGrupo>())

        voltar()
        clicar(R.string.grupo_descartar_confirmar)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())
        assertTexto(R.string.grupo_inicio_criar)
    }

    // --- TASK-018: grupos salvos (Meus grupos com vários grupos, reabrir, apagar) ---

    /** A Família (3 pessoas, a mais recente) e a Firma (3 pessoas, sorteada, 1 revelou, a mais antiga). */
    private fun containerComDoisGrupos(maisRecente: String = "concluido"): AppContainer {
        val container = containerDeTeste()
        val familia = participantes("Ana", "Beto", "Carla Souza")
        val firma = participantes("Duda", "Edu", "Fabi")
        val grupoFirma = grupoCompleto(
            id = "g-firma",
            nome = "Firma 2025",
            participantes = firma,
            sorteio = sorteioDeTeste(firma, revelados = setOf("p1")),
            atualizadoEm = 1_000L,
        )
        val grupoFamilia = grupoCompleto(
            id = "g-familia",
            participantes = familia,
            sorteio = if (maisRecente == "montando") null else sorteioDeTeste(familia, revelados = ids(familia)),
            atualizadoEm = 2_000L,
        )
        runBlocking {
            container.grupo.repositorio.criar(grupoFirma)
            container.grupo.repositorio.criar(grupoFamilia)
        }
        return container
    }

    private fun ids(gente: List<Participante>) = gente.map { it.id }.toSet()

    private fun gruposGuardados(container: AppContainer) =
        runBlocking { container.grupo.repositorio.observarGrupos().first() }

    private fun confirmarNoDialogo(@StringRes botao: Int) {
        compose.onNode(hasText(texto(botao)) and hasAnyAncestor(isDialog())).performClick()
        compose.waitForIdle()
    }

    /** O Grupo apagou de verdade e levou a Meus grupos: a saída é assíncrona (grava o documento antes de navegar). */
    private fun esperarMeusGruposSozinha() {
        compose.waitUntil(ESPERA_MS) {
            shadowOf(Looper.getMainLooper()).idle()
            pilha() == listOf("ListaGrupos")
        }
        compose.waitForIdle()
    }

    private val cartaoDaFamilia = "Família 2026, 3 pessoas, concluído"
    private val cartaoDaFirma = "Firma 2025, 3 pessoas, sorteado, 1 de 3 revelaram"

    @Test
    fun meus_grupos_lista_os_dois_grupos_do_mais_recente_ao_mais_antigo_e_o_cartao_abre_o_grupo() {
        abrir(containerComDoisGrupos())
        assertEquals(listOf("ListaGrupos"), pilha())
        val familia = compose.onNodeWithContentDescription(cartaoDaFamilia)
        val firma = compose.onNodeWithContentDescription(cartaoDaFirma)
        familia.assertIsDisplayed()
        firma.assertIsDisplayed()
        assertTrue(
            "o mais recente fica em cima",
            familia.getUnclippedBoundsInRoot().top < firma.getUnclippedBoundsInRoot().top,
        )

        firma.performClick()
        compose.waitForIdle()
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        assertEquals("g-firma", navController.currentBackStackEntry!!.toRoute<GrupoRotas.Participantes>().grupoId)
        assertTexto(R.string.grupo_sorteio_feito)

        voltar()
        assertEquals(listOf("ListaGrupos"), pilha())
        assertTexto(R.string.grupo_inicio_novo)
    }

    @Test
    fun reabrir_sorteado_cai_na_passagem() {
        abrir(containerComDoisGrupos())

        compose.onNodeWithContentDescription(cartaoDaFirma).performClick()
        compose.waitForIdle()
        assertEquals("o cartão abre o Grupo", listOf("ListaGrupos", "Participantes"), pilha())
        assertTexto(R.string.grupo_continuar_passagem)
        assertTrue("da lista não se chega à Vez", semTexto(R.string.revelacao_confirmar_revelar))

        clicar(R.string.grupo_continuar_passagem)
        assertEquals(listOf("ListaGrupos", "Participantes", "Passagem"), pilha())
        assertTexto(R.string.revelacao_passagem_titulo)
        val passagem = navController.currentBackStackEntry!!.toRoute<RevelacaoRotas.Passagem>()
        assertEquals("a Passagem é a do grupo reaberto", "g-firma", passagem.grupoId)
        // Ausente pendente: quem ainda não revelou segue na lista para pegar o celular depois.
        compose.onNodeWithText("Edu").assertExists()
        compose.onNodeWithText("Fabi").assertExists()
        assertFalse("nenhuma rota da lista chega à Vez", pilha().contains("Vez"))
        assertFalse("nenhuma rota da lista chega à Revelação", pilha().contains("Revelacao"))
        assertFalse(janelaSegura)

        // Voltar da Passagem reaberta leva ao Grupo e dele a Meus grupos, com o outro grupo intacto.
        voltar()
        voltar()
        assertEquals(listOf("ListaGrupos"), pilha())
        compose.onNodeWithContentDescription(cartaoDaFamilia).assertIsDisplayed()
    }

    @Test
    fun novo_grupo_pela_lista_cria_outro_sem_apagar_nada() {
        val container = containerComDoisGrupos()
        abrir(container)

        clicar(R.string.grupo_inicio_novo)
        assertEquals(listOf("ListaGrupos", "NovoGrupo"), pilha())
        digitarNoCampo("Amigos 2027")
        clicar(R.string.grupo_novo_criar)
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        voltar()

        assertEquals(listOf("ListaGrupos"), pilha())
        assertEquals(3, gruposGuardados(container).size)
        compose.onNodeWithContentDescription(cartaoDaFamilia).assertIsDisplayed()
        compose.onNodeWithContentDescription(cartaoDaFirma).assertIsDisplayed()
        compose.onNodeWithContentDescription("Amigos 2027", substring = true).assertIsDisplayed()
    }

    @Test
    fun apagar_grupo_pelo_menu_pergunta_primeiro_e_cancelar_nao_apaga_nada() {
        val container = containerComDoisGrupos(maisRecente = "montando")
        abrir(container) // a abertura vai ao grupo mais recente: Meus grupos › Grupo
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())

        abrirOMenuEEscolher(texto(R.string.grupo_apagar_menu))
        compose.onNodeWithText(texto(R.string.grupo_apagar_titulo, "Família 2026")).assertIsDisplayed()
        compose.onNodeWithText(texto(R.string.grupo_apagar_corpo)).assertIsDisplayed()
        confirmarNoDialogo(R.string.grupo_acao_cancelar)

        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        assertEquals(2, gruposGuardados(container).size)
    }

    @Test
    fun apagar_grupo_volta_a_meus_grupos_com_a_pilha_limpa_o_aviso_e_sem_desfazer() {
        val container = containerComDoisGrupos(maisRecente = "montando")
        abrir(container)
        voltar() // Grupo → Meus grupos
        compose.onNodeWithContentDescription("Firma 2025", substring = true).performClick() // a Firma, sorteada
        compose.waitForIdle()
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())

        abrirOMenuEEscolher(texto(R.string.grupo_apagar_menu))
        compose.onNodeWithText(texto(R.string.grupo_apagar_titulo, "Firma 2025")).assertIsDisplayed()
        compose.onNodeWithText("${texto(R.string.grupo_apagar_corpo)} Ainda tem 2 pessoas sem revelar.")
            .assertIsDisplayed()
        confirmarNoDialogo(R.string.grupo_apagar_confirmar)
        esperarMeusGruposSozinha()

        assertEquals("a pilha ficou só com Meus grupos", listOf("ListaGrupos"), pilha())
        assertTexto(R.string.grupo_inicio_novo)
        compose.onNodeWithText(texto(R.string.grupo_apagado, "Firma 2025")).assertIsDisplayed()
        assertTrue("sem Desfazer: pares e PINs foram apagados de verdade", semTexto(R.string.grupo_acao_desfazer))
        compose.onAllNodesWithContentDescription("Firma 2025", substring = true).assertCountEquals(0)
        compose.onNodeWithContentDescription("Família 2026, 3 pessoas, montando").assertIsDisplayed()
        assertEquals(listOf("g-familia"), gruposGuardados(container).map { it.id })
        val daFirma = runBlocking { container.grupo.repositorio.observar("g-firma").first() }
        assertNull("o documento não guarda mais o grupo", daFirma)
    }

    @Test
    fun apagar_o_unico_grupo_leva_a_primeira_vez_com_o_aviso() {
        val container = containerComGrupo("montando")
        abrir(container)
        abrirOMenuEEscolher(texto(R.string.grupo_apagar_menu))
        confirmarNoDialogo(R.string.grupo_apagar_confirmar)
        esperarMeusGruposSozinha()

        assertTexto(R.string.grupo_inicio_criar)
        compose.onNodeWithText(texto(R.string.grupo_apagado, "Família 2026")).assertIsDisplayed()
        assertTrue(gruposGuardados(container).isEmpty())
    }

    // --- TASK-019: refazer o sorteio (tela 11) e as rotas velhas de um grupo refeito ---

    /** Abre o ⋮, escolhe "Refazer sorteio" (o item do menu, não o Texto do bloco de status) e confirma o diálogo. */
    private fun refazerPeloMenu() {
        compose.onNodeWithContentDescription(texto(R.string.ds_mais_opcoes)).performClick()
        compose.onNode(hasText(texto(R.string.grupo_refazer_sorteio)) and hasAnyAncestor(isPopup())).performClick()
        compose.waitForIdle()
        compose.onNodeWithText(texto(R.string.grupo_refazer_titulo, "Família 2026")).assertIsDisplayed()
        confirmarNoDialogo(R.string.grupo_refazer_sorteio)
    }

    private fun esperarAPilha(vararg destinos: String) {
        compose.waitUntil(ESPERA_MS) {
            shadowOf(Looper.getMainLooper()).idle()
            pilha() == destinos.toList()
        }
        compose.waitForIdle()
    }

    private fun idDoGrupoAberto(): String = navController.getBackStackEntry<GrupoRotas.Participantes>()
        .toRoute<GrupoRotas.Participantes>().grupoId

    @Test
    fun refazer_pelo_menu_volta_a_montando_com_o_banner_destrava_a_lista_e_o_sorteio_seguinte_comeca_em_0_de_n() {
        val container = containerDeTeste()
        abrir(container)
        criarOGrupo()
        adicionar("Ana", "Beto", "Carla Souza")
        sortearConfirmando()
        revelarComo("Ana")
        voltar() // Passagem → Grupo (Sorteado, 1 de 3)
        assertTexto(R.string.grupo_lista_travada)

        refazerPeloMenu()

        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        assertTexto(R.string.grupo_sorteio_desfeito)
        assertTexto(R.string.grupo_sortear)
        assertTrue("a lista voltou a poder mudar", semTexto(R.string.grupo_lista_travada))
        val semSorteio = runBlocking { container.grupo.repositorio.observar(idDoGrupoAberto()).first() }
        assertEquals(Situacao.Montando, semSorteio?.situacao)

        adicionar("Davi")
        assertTrue("mexer na lista tira o banner", semTexto(R.string.grupo_sorteio_desfeito))
        sortearConfirmando()

        assertEquals(listOf("ListaGrupos", "Participantes", "Passagem"), pilha())
        compose.onNodeWithText("0 de 4 revelaram").assertIsDisplayed()
    }

    @Test
    fun o_texto_refazer_sorteio_do_bloco_pede_o_dialogo_com_o_numero_de_revelacoes_e_cancelar_nao_muda_nada() {
        val container = containerComGrupo("pendentes")
        abrir(container)
        voltar() // a abertura cai na Passagem; o Grupo está logo abaixo
        assertTexto(R.string.grupo_lista_travada)

        clicar(R.string.grupo_refazer_sorteio)

        compose.onNodeWithText(texto(R.string.grupo_refazer_titulo, "Família 2026")).assertIsDisplayed()
        compose.onNodeWithText(texto(R.string.grupo_refazer_corpo_com_revelacoes, 1, 3)).assertIsDisplayed()
        confirmarNoDialogo(R.string.grupo_acao_cancelar)

        assertTexto(R.string.grupo_lista_travada)
        assertTrue(semTexto(R.string.grupo_sorteio_desfeito))
        val revelados = runBlocking { container.grupo.repositorio.observar("g1").first() }?.situacao
        assertEquals(setOf("p1"), (revelados as Situacao.Sorteado).revelados)
    }

    @Test
    fun uma_passagem_velha_de_um_grupo_refeito_sai_para_o_grupo_sem_mostrar_o_n_de_m() {
        val container = containerDeTeste()
        abrir(container)
        criarOGrupo()
        adicionar("Ana", "Beto", "Carla Souza")
        sortearConfirmando()
        assertTexto(R.string.revelacao_passagem_titulo)

        runBlocking { container.grupo.refazerSorteio(idDoGrupoAberto()) }
        esperarAPilha("ListaGrupos", "Participantes")

        assertTrue("nada da Passagem velha", semTexto(R.string.revelacao_passagem_titulo))
        assertTrue(compose.onAllNodes(hasText("0 de 3 revelaram")).fetchSemanticsNodes().isEmpty())
        assertTexto(R.string.grupo_sortear)
    }

    @Test
    fun um_fim_velho_de_um_grupo_refeito_sai_para_o_grupo_sem_dizer_todos_revelaram() {
        val container = containerDeTeste()
        abrir(container)
        criarOGrupo()
        adicionar("Ana", "Beto", "Carla Souza")
        sortearConfirmando()
        revelarComo("Ana")
        revelarComo("Beto")
        revelarComo("Carla Souza")
        assertTrue(navController.currentDestination!!.hasRoute<RevelacaoRotas.Fim>())

        runBlocking { container.grupo.refazerSorteio(idDoGrupoAberto()) }
        esperarAPilha("ListaGrupos", "Participantes")

        assertTrue(semTexto(R.string.revelacao_fim_titulo))
        assertTexto(R.string.grupo_sortear)
    }

    @Test
    fun voltar_em_meus_grupos_sai_do_app() {
        abrir(containerComDoisGrupos())
        assertFalse(compose.activity.isFinishing)

        voltar()

        assertTrue("Voltar em Meus grupos fecha o app", compose.activity.isFinishing)
    }

    @Test
    fun abertura_a_frio_com_varios_grupos_vai_ao_mais_recente_e_deixa_o_outro_na_lista() {
        abrir(containerComDoisGrupos(maisRecente = "montando"))
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        assertEquals("g-familia", navController.currentBackStackEntry!!.toRoute<GrupoRotas.Participantes>().grupoId)

        voltar()
        compose.onNodeWithContentDescription("Família 2026, 3 pessoas, montando").assertIsDisplayed()
        compose.onNodeWithContentDescription(cartaoDaFirma).assertIsDisplayed()
    }

    @Test
    fun abertura_a_frio_com_grupo_montando_vai_ao_grupo() {
        abrir(containerComGrupo("montando"))
        assertEquals(listOf("ListaGrupos", "Participantes"), pilha())
        assertEquals(1, aberturasResolvidas)
    }

    @Test
    fun abertura_a_frio_com_sorteio_e_pendentes_vai_a_passagem_com_o_grupo_na_pilha() {
        abrir(containerComGrupo("pendentes"))
        assertEquals(listOf("ListaGrupos", "Participantes", "Passagem"), pilha())
        assertTexto(R.string.revelacao_passagem_titulo)
    }

    @Test
    fun abertura_a_frio_com_grupo_concluido_cai_em_meus_grupos() {
        abrir(containerComGrupo("concluido"))
        assertEquals(listOf("ListaGrupos"), pilha())
        assertTexto(R.string.grupo_inicio_novo)
        compose.onNodeWithContentDescription("Família 2026, 3 pessoas, concluído").assertExists()
    }

    @Test
    fun voltar_da_vez_concluida_nunca_reabre_a_vez() {
        montarESortear()
        revelarComo("Ana")

        assertFalse("a Vez saiu da pilha", pilha().contains("Vez"))
        revelarComo("Beto")
        revelarComo("Carla Souza")
        assertTrue(navController.currentDestination!!.hasRoute<RevelacaoRotas.Fim>())
        assertFalse("a Vez saiu da pilha", pilha().contains("Vez"))
        navController.popBackStack()
        compose.waitForIdle()
        assertFalse(navController.currentDestination!!.hasRoute<RevelacaoRotas.Vez>())
    }

    @Test
    fun voltar_da_confirmacao_e_da_raspadinha_antes_do_toque_volta_a_passagem_sem_revelar() {
        montarESortear()

        compose.onNodeWithText("Ana").performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        voltar()
        assertTexto(R.string.revelacao_passagem_titulo)
        assertEquals(listOf("ListaGrupos", "Participantes", "Passagem"), pilha())

        compose.onNodeWithText("Ana").performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_pular)
        clicar(R.string.revelacao_pin_pular)
        assertTexto(R.string.ds_raspadinha_revelar_sem_raspar)
        voltar()
        esperarASaidaDaVez()
        assertTexto(R.string.revelacao_passagem_titulo)
        assertEquals("a Vez saiu da pilha", listOf("ListaGrupos", "Participantes", "Passagem"), pilha())
        assertTexto(R.string.revelacao_passagem_instrucao)
        assertTrue("Ana segue pendente", semTexto(R.string.revelacao_ja_revelaram))
    }

    @Test
    fun so_a_vez_fica_em_tela_segura() {
        abrir()
        assertFalse("Meus grupos", janelaSegura)
        clicar(R.string.grupo_inicio_criar)
        assertFalse("NovoGrupo", janelaSegura)
        digitarNoCampo("Família 2026")
        clicar(R.string.grupo_novo_criar)
        assertFalse("Grupo", janelaSegura)
        adicionar("Ana", "Beto", "Carla Souza")
        sortearConfirmando()
        assertFalse("Passagem", janelaSegura)

        compose.onNodeWithText("Ana").performClick()
        esperarTexto(R.string.revelacao_confirmar_revelar)
        assertFalse("Vez em Confirmando (nenhum segredo existe ainda)", janelaSegura)
        clicar(R.string.revelacao_confirmar_revelar)
        esperarTexto(R.string.revelacao_pin_pular)
        assertTrue("Vez no passo do PIN", janelaSegura)
        clicar(R.string.revelacao_pin_pular)
        assertTrue("Vez na raspadinha", janelaSegura)
        clicar(R.string.ds_raspadinha_revelar_sem_raspar)
        esperarTexto(R.string.revelacao_vez_esconder)
        assertTrue("Vez revelada", janelaSegura)
        clicar(R.string.revelacao_vez_esconder)
        esperarASaidaDaVez()
        compose.waitUntil(ESPERA_MS) { !janelaSegura }
        assertFalse("de volta à Passagem", janelaSegura)

        revelarComo("Beto")
        revelarComo("Carla Souza")
        compose.waitUntil(ESPERA_MS) { !janelaSegura }
        assertFalse("Fim", janelaSegura)
    }

    @Test
    fun intent_com_extras_de_navegacao_continua_em_meus_grupos() {
        // A atividade que o Navigation reinicia para seguir o deep link recebe esta Intent (NEW_TASK + CLEAR_TASK).
        intentComExtrasDeNavegacao(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)

        abrir()

        assertTexto(R.string.grupo_inicio_criar)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())
        assertFalse("a Vez não abriu: sem FLAG_SECURE de uma tela secreta", janelaSegura)
        assertEquals(listOf("ListaGrupos"), pilha())
    }

    @Test
    fun intent_com_extras_e_new_task_nao_reinicia_a_atividade_para_seguir_o_deep_link() {
        intentComExtrasDeNavegacao(Intent.FLAG_ACTIVITY_NEW_TASK)

        abrir()

        assertNull("nenhuma atividade foi iniciada", shadowOf(compose.activity).peekNextStartedActivity())
        assertFalse(compose.activity.isFinishing)
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())
    }

    @Test
    fun o_botao_de_voltar_da_barra_do_grupo_leva_a_meus_grupos() {
        abrir(containerComGrupo("montando"))
        compose.onNodeWithContentDescription(texto(R.string.ds_voltar)).performClick()
        compose.waitForIdle()
        assertTrue(navController.currentDestination!!.hasRoute<GrupoRotas.ListaGrupos>())
        assertTrue(compose.onAllNodes(hasContentDescription(texto(R.string.ds_voltar))).fetchSemanticsNodes().isEmpty())
    }

    /**
     * A Intent com os extras de deep link do Navigation. O Navigation 2.10 só os segue quando a origem é o próprio
     * pacote; o teste põe essa origem para provar que o app não depende dessa regra da biblioteca (T18).
     */
    private fun intentComExtrasDeNavegacao(flags: Int) {
        shadowOf(compose.activity).setCallingPackage(compose.activity.packageName)
        val argumentos = Bundle().apply {
            putString("grupoId", "grupo-de-outro-app")
            putString("participanteId", "participante-de-outro-app")
        }
        compose.activity.intent
            .setFlags(flags)
            .putExtra("android-support-nav:controller:deepLinkIds", idsDoCaminhoAteAVez())
            .putExtra("android-support-nav:controller:deepLinkArgs", arrayListOf(Bundle(), argumentos))
            .putExtra("android-support-nav:controller:deepLinkExtras", argumentos)
    }

    @Test
    fun o_container_liga_o_slot_do_relogio_monotonico_e_o_modulo_de_revelacao_o_usa() {
        val relogio = RelogioMonotonicoFalso(boot = 9, ms = 123L)
        val container = containerDeTeste(relogio)

        assertEquals(relogio, container.revelacao.relogioMonotonico)
        assertEquals(MarcaMonotonica(9, 123L), container.revelacao.relogioMonotonico.agora())
    }

    /** Ids que o Navigation dá ao grafo raiz e ao destino `Vez`: o caminho que um deep link de outro app nomearia. */
    private fun idsDoCaminhoAteAVez(): IntArray {
        val apoio = NavHostController(compose.activity).apply { navigatorProvider.addNavigator(ComposeNavigator()) }
        val grafo = apoio.createGraph(startDestination = GrupoRotas.Inicio) {
            grupoGraph(
                navController = apoio,
                modulo = containerDeTeste().grupo,
                onAbrirPassagem = {},
                onRever = { _, _ -> },
            )
            revelacaoGraph(navController = apoio, modulo = containerDeTeste().revelacao, onRevelacaoConcluida = {})
        }
        return intArrayOf(grafo.id, grafo.first { it.hasRoute<RevelacaoRotas.Vez>() }.id)
    }
}
