package com.cdi.amigooculto.feature.grupo.presentation

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.feature.grupo.domain.DesmarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.grupo.domain.VerificarViabilidade
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.CasosDeRestricoes
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesUiState
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

/**
 * A tela 5, "Quem não se tira" (S12, S13): marca e desmarca duplas, mostra só nomes de quem está proibido de se tirar,
 * pergunta a viabilidade ao domínio a cada mudança (só `Possivel | Impossivel(motivo)` chega ao estado) e, depois do
 * sorteio, vira só leitura pela `Situacao` do grupo (D9 = A, T13).
 */
@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(RobolectricTestRunner::class)
class RestricoesViewModelTest {
    private val repositorio = GrupoRepositoryFalso()
    private val relogio = RelogioFalso()
    private val sorteador = SorteadorFalso()

    @Before
    fun antes() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun depois() = Dispatchers.resetMain()

    private fun abrir(
        gente: List<Participante> = participantes("Ana", "Beto", "Carla Souza", "Davi"),
        restricoes: List<Restricao> = emptyList(),
        sorteado: Boolean = false,
    ): RestricoesViewModel {
        repositorio.substituir(
            grupoCompleto(
                id = "g1",
                participantes = gente,
                restricoes = restricoes,
                sorteio = if (sorteado) sorteioDeTeste(gente) else null,
            ),
        )
        return RestricoesViewModel(
            "g1",
            CasosDeRestricoes(
                observarGrupo = ObservarGrupo(repositorio),
                marcarDupla = MarcarDupla(repositorio, relogio),
                desmarcarDupla = DesmarcarDupla(repositorio, relogio),
                verificarViabilidade = VerificarViabilidade(repositorio, sorteador),
            ),
        )
    }

    private fun dupla(a: String, b: String) = listOf(Restricao(a, b), Restricao(b, a))

    private fun RestricoesViewModel.marcar(vararg ids: String) {
        abrirEscolha()
        ids.forEach { alternar(it) }
        salvarDupla()
    }

    private val RestricoesViewModel.agora: RestricoesUiState get() = estado.value

    // --- o estado ---

    @Test
    fun vazio_lista_as_pessoas_de_a_a_z_e_nao_pergunta_a_viabilidade() {
        val modelo = abrir(participantes("Davi", "Carla Souza", "Beto", "Ana"))
        val estado = modelo.agora
        assertFalse(estado.carregando)
        assertEquals(listOf("Ana", "Beto", "Carla Souza", "Davi"), estado.participantes.map { it.nome })
        assertTrue(estado.duplas.isEmpty())
        assertNull(estado.motivoDoImpossivel)
        assertFalse(estado.somenteLeitura)
        assertTrue(estado.podeMarcar)
        assertTrue("sem restrição não há o que perguntar", sorteador.chamadas.isEmpty())
    }

    @Test
    fun com_duplas_traz_os_nomes_de_a_a_z_e_a_mais_recente_primeiro() {
        val modelo = abrir(restricoes = dupla("p3", "p1") + dupla("p4", "p2"))
        assertEquals(
            listOf("Beto" to "Davi", "Ana" to "Carla Souza"),
            modelo.agora.duplas.map { it.primeira to it.segunda },
        )
    }

    @Test
    fun com_menos_de_3_pessoas_nao_da_para_marcar_e_nao_abre_a_sheet() {
        val modelo = abrir(participantes("Ana", "Beto"))
        assertTrue(modelo.agora.poucos)
        assertFalse(modelo.agora.podeMarcar)
        modelo.abrirEscolha()
        assertNull(modelo.agora.escolha)
    }

    @Test
    fun grupo_que_sumiu_avisa_a_tela_para_sair() {
        val modelo = RestricoesViewModel(
            "inexistente",
            CasosDeRestricoes(
                ObservarGrupo(repositorio),
                MarcarDupla(repositorio, relogio),
                DesmarcarDupla(repositorio, relogio),
                VerificarViabilidade(repositorio, sorteador),
            ),
        )
        assertTrue(modelo.agora.naoEncontrado)
    }

    // --- viabilidade ao vivo (S13) ---

    @Test
    fun conjunto_impossivel_traz_so_o_motivo_do_dominio_sem_gravar_nada() {
        val motivo = "Ana e Beto só podem tirar Carla Souza, e cada pessoa só pode ser tirada uma vez. " +
            "Desmarque uma dupla de um deles ou chame mais gente."
        sorteador.resposta = { ResultadoSorteio.Falha(motivo) }
        val modelo = abrir(restricoes = dupla("p1", "p2"))
        assertEquals(motivo, modelo.agora.motivoDoImpossivel)
        assertEquals("a verificação nunca grava", 0, repositorio.gravacoes)
        assertEquals(VerificarViabilidade.SEED_DA_VIABILIDADE, sorteador.chamadas.last().seed)
    }

    @Test
    fun a_cada_mudanca_a_tela_pergunta_de_novo_e_o_aviso_some_quando_o_conjunto_volta_a_dar() {
        sorteador.resposta = { ResultadoSorteio.Falha("Beto não tem com quem sortear.") }
        val modelo = abrir(restricoes = dupla("p1", "p2"))
        assertEquals("Beto não tem com quem sortear.", modelo.agora.motivoDoImpossivel)

        sorteador.resposta = SorteadorFalso::cadaUmTiraOSeguinte
        modelo.desmarcar(modelo.agora.duplas.single())
        assertNull(modelo.agora.motivoDoImpossivel)
    }

    @Test
    fun poucas_pessoas_nao_perguntam_o_sorteador_a_tela_ja_diz_quantas_faltam() {
        sorteador.resposta = { ResultadoSorteio.Falha("não devia ser consultado") }
        val modelo = abrir(participantes("Ana", "Beto"), restricoes = dupla("p1", "p2"))
        assertNull(modelo.agora.motivoDoImpossivel)
        assertTrue(sorteador.chamadas.isEmpty())
    }

    // --- a sheet ---

    @Test
    fun a_sheet_aceita_exatamente_duas_pessoas_e_salvar_so_habilita_com_as_duas() {
        val modelo = abrir()
        modelo.abrirEscolha()
        assertFalse(modelo.agora.escolha!!.completa)
        modelo.alternar("p1")
        assertFalse(modelo.agora.escolha!!.completa)
        modelo.alternar("p2")
        assertTrue(modelo.agora.escolha!!.completa)
        // com duas marcadas as demais desabilitam; as marcadas seguem habilitadas para desmarcar
        val opcoes = modelo.agora.opcoes().associateBy { it.pessoa.id }
        assertTrue(opcoes.getValue("p1").habilitada && opcoes.getValue("p2").habilitada)
        assertFalse(opcoes.getValue("p3").habilitada)
        assertFalse(opcoes.getValue("p4").habilitada)
        assertEquals(1, opcoes.getValue("p1").posicao)
        assertEquals(2, opcoes.getValue("p2").posicao)
        // uma terceira é ignorada
        modelo.alternar("p3")
        assertEquals(listOf("p1", "p2"), modelo.agora.escolha!!.escolhidas)
    }

    @Test
    fun marcar_a_primeira_desabilita_quem_ja_forma_dupla_com_ela_com_o_apoio_ja_nao_se_tiram() {
        val modelo = abrir(restricoes = dupla("p1", "p2"))
        modelo.abrirEscolha()
        modelo.alternar("p1")
        val opcoes = modelo.agora.opcoes().associateBy { it.pessoa.id }
        assertTrue(opcoes.getValue("p2").jaNaoSeTiram)
        assertFalse(opcoes.getValue("p2").habilitada)
        assertTrue(opcoes.getValue("p3").habilitada)
        // tocar em quem já forma dupla não escolhe ninguém
        modelo.alternar("p2")
        assertEquals(listOf("p1"), modelo.agora.escolha!!.escolhidas)
        // tirar a marca da primeira devolve todo mundo
        modelo.alternar("p1")
        assertTrue(modelo.agora.opcoes().all { it.habilitada && !it.jaNaoSeTiram })
    }

    @Test
    fun salvar_grava_as_duas_restricoes_fecha_a_sheet_e_poe_a_dupla_no_topo() {
        val modelo = abrir(restricoes = dupla("p1", "p2"))
        modelo.marcar("p4", "p3")
        assertNull(modelo.agora.escolha)
        assertEquals(
            listOf("Carla Souza" to "Davi", "Ana" to "Beto"),
            modelo.agora.duplas.map { it.primeira to it.segunda },
        )
        assertEquals(setOf("p3", "p4"), modelo.agora.recemMarcada)
        val gravadas = repositorio.completo("g1")!!.restricoes.takeLast(2).toSet()
        assertEquals(setOf(Restricao("p3", "p4"), Restricao("p4", "p3")), gravadas)
    }

    @Test
    fun cancelar_fecha_a_sheet_sem_gravar() {
        val modelo = abrir()
        modelo.abrirEscolha()
        modelo.alternar("p1")
        modelo.alternar("p2")
        modelo.cancelarEscolha()
        assertNull(modelo.agora.escolha)
        assertEquals(0, repositorio.gravacoes)
        modelo.salvarDupla()
        assertEquals("sem sheet não há o que salvar", 0, repositorio.gravacoes)
    }

    @Test
    fun falha_ao_gravar_mantem_a_sheet_com_o_aviso_e_salvar_de_novo_grava() {
        val modelo = abrir()
        repositorio.falharAoGravar = true
        modelo.marcar("p1", "p2")
        assertTrue(modelo.agora.escolha!!.falhaAoSalvar)
        assertEquals(listOf("p1", "p2"), modelo.agora.escolha!!.escolhidas)
        assertTrue(modelo.agora.duplas.isEmpty())

        repositorio.falharAoGravar = false
        modelo.salvarDupla()
        assertNull(modelo.agora.escolha)
        assertEquals(1, modelo.agora.duplas.size)
    }

    @Test
    fun uma_pessoa_que_saiu_do_grupo_com_a_sheet_aberta_nao_deixa_gravar_e_fecha_a_sheet() {
        val modelo = abrir()
        modelo.abrirEscolha()
        modelo.alternar("p1")
        modelo.alternar("p2")
        val semAna = participantes("Ana", "Beto", "Carla Souza", "Davi").filterNot { it.id == "p1" }
        repositorio.substituir(grupoCompleto(id = "g1", participantes = semAna))
        modelo.salvarDupla()
        assertNull(modelo.agora.escolha)
        assertTrue(repositorio.completo("g1")!!.restricoes.isEmpty())
    }

    // --- desmarcar e desfazer ---

    @Test
    fun desmarcar_e_direto_tira_as_duas_restricoes_e_guarda_a_dupla_para_o_desfazer() {
        val modelo = abrir(restricoes = dupla("p1", "p2") + dupla("p3", "p4"))
        val ana = modelo.agora.duplas.first { it.primeira == "Ana" }
        modelo.desmarcar(ana)
        assertEquals(listOf("Carla Souza" to "Davi"), modelo.agora.duplas.map { it.primeira to it.segunda })
        assertEquals(ana, modelo.agora.desmarcada?.dupla)
        assertEquals(dupla("p3", "p4").toSet(), repositorio.completo("g1")!!.restricoes.toSet())
    }

    @Test
    fun desfazer_marca_a_dupla_de_novo_e_o_fim_do_snackbar_limpa_o_desfazer() {
        val modelo = abrir(restricoes = dupla("p1", "p2"))
        val ana = modelo.agora.duplas.single()
        modelo.desmarcar(ana)
        modelo.desfazerDesmarcar()
        assertNull(modelo.agora.desmarcada)
        assertEquals(listOf("Ana" to "Beto"), modelo.agora.duplas.map { it.primeira to it.segunda })

        modelo.desmarcar(ana)
        val serial = modelo.agora.desmarcada!!.serial
        modelo.desmarcadaEncerrada(serial + 1)
        assertNotNull("outro snackbar não limpa este", modelo.agora.desmarcada)
        modelo.desmarcadaEncerrada(serial)
        assertNull(modelo.agora.desmarcada)
    }

    @Test
    fun falha_ao_gravar_ao_desmarcar_mostra_o_aviso_e_tentar_de_novo_repete() {
        val modelo = abrir(restricoes = dupla("p1", "p2"))
        val ana = modelo.agora.duplas.single()
        repositorio.falharAoGravar = true
        modelo.desmarcar(ana)
        assertTrue(modelo.agora.falhaAoSalvar)
        assertEquals(1, modelo.agora.duplas.size)

        repositorio.falharAoGravar = false
        modelo.tentarDeNovo()
        assertFalse(modelo.agora.falhaAoSalvar)
        assertTrue(modelo.agora.duplas.isEmpty())
    }

    // --- depois do sorteio: só leitura pela Situacao (D9 = A, T13) ---

    @Test
    fun depois_do_sorteio_a_tela_e_so_leitura_e_continua_mostrando_as_duplas() {
        sorteador.resposta = { ResultadoSorteio.Falha("não devia ser consultado") }
        val modelo = abrir(restricoes = dupla("p1", "p2"), sorteado = true)
        val estado = modelo.agora
        assertTrue(estado.somenteLeitura)
        assertFalse(estado.podeMarcar)
        assertEquals(listOf("Ana" to "Beto"), estado.duplas.map { it.primeira to it.segunda })
        assertNull("o sorteio já feito não se reverifica", estado.motivoDoImpossivel)
        assertTrue(sorteador.chamadas.isEmpty())
    }

    @Test
    fun depois_do_sorteio_nenhuma_acao_de_escrita_sai_do_modelo() {
        val modelo = abrir(restricoes = dupla("p1", "p2"), sorteado = true)
        val antes = repositorio.completo("g1")
        modelo.abrirEscolha()
        assertNull(modelo.agora.escolha)
        modelo.desmarcar(modelo.agora.duplas.single())
        modelo.salvarDupla()
        assertEquals(antes, repositorio.completo("g1"))
        assertEquals(0, repositorio.gravacoes)
        assertNull(modelo.agora.desmarcada)
    }

    @Test
    fun o_modo_vem_da_situacao_do_grupo_e_muda_com_ele() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val modelo = abrir(gente, restricoes = dupla("p1", "p2"))
        modelo.abrirEscolha()
        assertNotNull(modelo.agora.escolha)
        // o grupo é sorteado por fora (outra tela): a sheet aberta some e a tela vira só leitura
        val restricoes = dupla("p1", "p2")
        val sorteio = sorteioDeTeste(gente)
        repositorio.substituir(grupoCompleto("g1", participantes = gente, restricoes = restricoes, sorteio = sorteio))
        assertTrue(modelo.agora.somenteLeitura)
        assertNull(modelo.agora.escolha)
    }
}
