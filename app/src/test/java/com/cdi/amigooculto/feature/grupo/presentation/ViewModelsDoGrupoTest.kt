package com.cdi.amigooculto.feature.grupo.presentation

import androidx.lifecycle.SavedStateHandle
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.feature.grupo.domain.AdicionarParticipante
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.CriarGrupo
import com.cdi.amigooculto.feature.grupo.domain.EditarGrupo
import com.cdi.amigooculto.feature.grupo.domain.EditarParticipante
import com.cdi.amigooculto.feature.grupo.domain.ExcluirGrupo
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeIdSequencial
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeSeedFixo
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupos
import com.cdi.amigooculto.feature.grupo.domain.ObterEtapaInicial
import com.cdi.amigooculto.feature.grupo.domain.RefazerSorteio
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.RemoverParticipante
import com.cdi.amigooculto.feature.grupo.domain.RestaurarParticipante
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.grupo.domain.SortearGrupo
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.domain.VerificarViabilidade
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.presentation.inicio.AberturaDoApp
import com.cdi.amigooculto.feature.grupo.presentation.inicio.GrupoResumo
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioUiState
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioViewModel
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposUiState
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposViewModel
import com.cdi.amigooculto.feature.grupo.presentation.inicio.SituacaoDoCartao
import com.cdi.amigooculto.feature.grupo.presentation.inicio.avisarGrupoApagado
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.CasosDoFormularioDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.MotivoDoBotao
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoViewModel
import com.cdi.amigooculto.feature.grupo.presentation.participantes.CasoDoRefazer
import com.cdi.amigooculto.feature.grupo.presentation.participantes.CasosDeUsoDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.DestaqueDoItem
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ErroDoCampo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.EtapaDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesViewModel
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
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
import java.time.LocalDate

/** Põe o `Dispatchers.Main` a rodar na hora: o `viewModelScope` dos testes não espera ninguém. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun usarMainImediato() = Dispatchers.setMain(UnconfinedTestDispatcher())

@OptIn(ExperimentalCoroutinesApi::class)
private fun soltarMain() = Dispatchers.resetMain()

/** A abertura (S9): sem UI, só decide a etapa do grupo mais recente; quem lista é o `ListaGruposViewModel`. */
@RunWith(RobolectricTestRunner::class)
class InicioViewModelTest {
    private val repositorio = GrupoRepositoryFalso()

    @Before
    fun antes() = usarMainImediato()

    @After
    fun depois() = soltarMain()

    private fun criar() = InicioViewModel(ObservarGrupos(repositorio), ObterEtapaInicial())

    private fun sorteado(id: String, atualizadoEm: Long, revelados: Set<String> = emptySet()) =
        participantes("Ana", "Beto", "Carla Souza").let { gente ->
            grupoCompleto(
                id = id,
                participantes = gente,
                sorteio = sorteioDeTeste(gente, revelados = revelados),
                atualizadoEm = atualizadoEm,
            )
        }

    @Test
    fun enquanto_o_documento_nao_chega_nada_foi_decidido() {
        val estado = InicioUiState()
        assertTrue(estado.carregando)
        assertNull(estado.abrir)
    }

    @Test
    fun sem_grupo_a_abertura_fica_em_meus_grupos() {
        val estado = criar().estado.value
        assertFalse(estado.carregando)
        assertEquals(AberturaDoApp.MeusGrupos, estado.abrir)
    }

    @Test
    fun grupo_montando_abre_o_grupo() {
        repositorio.substituir(grupoCompleto(id = "g1"))
        assertEquals(AberturaDoApp.Grupo("g1"), criar().estado.value.abrir)
    }

    @Test
    fun grupo_sorteado_com_pendentes_abre_a_passagem() {
        repositorio.substituir(sorteado("g1", atualizadoEm = 1_000L))
        assertEquals(AberturaDoApp.Passagem("g1"), criar().estado.value.abrir)
    }

    @Test
    fun grupo_concluido_cai_em_meus_grupos() {
        repositorio.substituir(sorteado("g1", atualizadoEm = 1_000L, revelados = setOf("p1", "p2", "p3")))
        assertEquals(AberturaDoApp.MeusGrupos, criar().estado.value.abrir)
    }

    @Test
    fun com_varios_grupos_vale_o_de_atualizadoEm_mais_recente() {
        repositorio.substituir(sorteado("velho", atualizadoEm = 1_000L))
        repositorio.substituir(grupoCompleto(id = "novo", atualizadoEm = 9_000L))
        repositorio.substituir(sorteado("meio", atualizadoEm = 5_000L, revelados = setOf("p1", "p2", "p3")))
        assertEquals(AberturaDoApp.Grupo("novo"), criar().estado.value.abrir)
    }

    @Test
    fun a_etapa_e_decidida_uma_vez_e_o_documento_que_muda_depois_nao_decide_de_novo() {
        repositorio.substituir(grupoCompleto(id = "g1"))
        val modelo = criar()
        assertEquals(AberturaDoApp.Grupo("g1"), modelo.estado.value.abrir)

        repositorio.substituir(sorteado("g2", atualizadoEm = 9_000L))
        assertEquals(AberturaDoApp.Grupo("g1"), modelo.estado.value.abrir)
    }
}

/**
 * "Meus grupos" (tela 1): todos os grupos guardados, o mais recente em cima, só com o que o cartão mostra, e o aviso
 * "Família 2026 foi apagado." que o Grupo deixa na entrada ao apagar.
 */
@RunWith(RobolectricTestRunner::class)
class ListaGruposViewModelTest {
    private val repositorio = GrupoRepositoryFalso()
    private val gente = participantes("Ana", "Beto", "Carla Souza")

    @Before
    fun antes() = usarMainImediato()

    @After
    fun depois() = soltarMain()

    private fun criar(entrada: SavedStateHandle = SavedStateHandle()) =
        ListaGruposViewModel(entrada, ObservarGrupos(repositorio))

    private fun sorteado(id: String, nome: String, atualizadoEm: Long, revelados: Set<String> = emptySet()) =
        grupoCompleto(
            id = id,
            nome = nome,
            participantes = gente,
            sorteio = sorteioDeTeste(gente, revelados = revelados),
            atualizadoEm = atualizadoEm,
        )

    @Test
    fun sem_grupo_e_primeira_vez() {
        val estado = criar().estado.value
        assertFalse(estado.carregando)
        assertTrue(estado.primeiraVez)
        assertEquals(emptyList<GrupoResumo>(), estado.grupos)
    }

    @Test
    fun antes_de_o_documento_chegar_nao_e_primeira_vez() {
        assertTrue(ListaGruposUiState().carregando)
        assertFalse(ListaGruposUiState().primeiraVez)
    }

    @Test
    fun os_cartoes_vem_do_mais_recente_para_o_mais_antigo() {
        repositorio.substituir(grupoCompleto(id = "velho", nome = "Velho", atualizadoEm = 1_000L))
        repositorio.substituir(grupoCompleto(id = "novo", nome = "Novo", atualizadoEm = 9_000L))
        repositorio.substituir(grupoCompleto(id = "meio", nome = "Meio", atualizadoEm = 5_000L))
        assertEquals(listOf("Novo", "Meio", "Velho"), criar().estado.value.grupos.map { it.nome })
    }

    @Test
    fun cada_cartao_diz_a_contagem_a_situacao_e_quantos_revelaram() {
        repositorio.substituir(grupoCompleto(id = "a", nome = "Montando", participantes = gente, atualizadoEm = 3_000L))
        repositorio.substituir(sorteado("b", "Sorteado", atualizadoEm = 2_000L, revelados = setOf("p1", "p3")))
        repositorio.substituir(sorteado("c", "Concluído", atualizadoEm = 1_000L, revelados = setOf("p1", "p2", "p3")))

        val grupos = criar().estado.value.grupos

        assertEquals(
            listOf(
                GrupoResumo("a", "Montando", 3, SituacaoDoCartao.Montando, 0),
                GrupoResumo("b", "Sorteado", 3, SituacaoDoCartao.Sorteado, 2),
                GrupoResumo("c", "Concluído", 3, SituacaoDoCartao.Concluido, 3),
            ),
            grupos,
        )
    }

    @Test
    fun o_cartao_traz_a_data_e_o_local_da_troca_mas_nao_o_valor() {
        val troca = Troca(LocalDate.of(2026, 12, 20), "Casa da vó", valorCentavos = 5_000L)
        repositorio.substituir(grupoCompleto(id = "g1", troca = troca))

        val resumo = criar().estado.value.grupos.single()

        assertEquals(LocalDate.of(2026, 12, 20), resumo.dataDaTroca)
        assertEquals("Casa da vó", resumo.localDaTroca)
        assertFalse(resumo.toString().contains("5000"))
    }

    @Test
    fun o_cartao_nunca_carrega_par_nem_nome_de_participante() {
        repositorio.substituir(sorteado("g1", "Família 2026", atualizadoEm = 1_000L, revelados = setOf("p1")))

        val texto = criar().estado.value.toString()

        listOf("Ana", "Beto", "Carla Souza").forEach { assertFalse("o estado mostra «$it»", texto.contains(it)) }
        assertFalse(texto.contains("123456789"))
    }

    @Test
    fun grupo_novo_entra_na_lista_e_nenhum_dos_que_ja_existiam_some() {
        repositorio.substituir(sorteado("g1", "Família 2026", atualizadoEm = 1_000L))
        val modelo = criar()

        repositorio.substituir(grupoCompleto(id = "g2", nome = "Firma", atualizadoEm = 2_000L))

        assertEquals(listOf("Firma", "Família 2026"), modelo.estado.value.grupos.map { it.nome })
        assertNotNull(repositorio.completo("g1")?.sorteio)
    }

    @Test
    fun o_aviso_do_grupo_apagado_chega_pela_entrada_e_some_ao_ser_encerrado() {
        val entrada = SavedStateHandle()
        val modelo = criar(entrada)
        assertNull(modelo.estado.value.grupoApagado)

        entrada.avisarGrupoApagado("Família 2026")
        assertEquals("Família 2026", modelo.estado.value.grupoApagado)

        modelo.avisoDeApagadoEncerrado()
        assertNull(modelo.estado.value.grupoApagado)
        assertNull("encerrado, o aviso não volta ao girar a tela", criar(entrada).estado.value.grupoApagado)
    }

    @Test
    fun o_aviso_deixado_antes_de_a_lista_abrir_aparece_na_primeira_leitura() {
        val entrada = SavedStateHandle()
        entrada.avisarGrupoApagado("Firma")

        val estado = criar(entrada).estado.value

        assertEquals("Firma", estado.grupoApagado)
        assertTrue("apagar o único grupo leva à primeira vez, ainda com o aviso", estado.primeiraVez)
    }
}

/** "Novo grupo" e "Editar grupo" (tela 2): o nome e a troca (data, local e valor sugerido). */
@RunWith(RobolectricTestRunner::class)
class NovoGrupoViewModelTest {
    private val repositorio = GrupoRepositoryFalso()
    private val relogio = RelogioFalso()
    private val hoje = LocalDate.of(2026, 11, 27)

    @Before
    fun antes() = usarMainImediato()

    @After
    fun depois() = soltarMain()

    private fun casos() = CasosDoFormularioDoGrupo(
        criarGrupo = CriarGrupo(repositorio, GeradorDeIdSequencial("g"), relogio),
        editarGrupo = EditarGrupo(repositorio, relogio),
        observarGrupo = ObservarGrupo(repositorio),
    )

    private fun criar() = NovoGrupoViewModel(casos(), hoje = { hoje })

    private fun editar(troca: Troca? = null, nome: String = "Família 2026"): NovoGrupoViewModel {
        repositorio.substituir(grupoCompleto(id = "g1", nome = nome, troca = troca))
        return NovoGrupoViewModel(casos(), grupoId = "g1", hoje = { hoje })
    }

    @Test
    fun cria_o_grupo_com_o_nome_limpo_e_avisa_o_id() {
        val modelo = criar()
        modelo.mudarNome("  Família   2026 ")
        assertTrue(modelo.estado.value.podeSalvar)
        modelo.salvar()
        assertEquals("g-1", modelo.estado.value.grupoSalvo)
        assertEquals("Família 2026", repositorio.completo("g-1")?.nome)
        assertNull("sem troca combinada o grupo nasce sem troca", repositorio.completo("g-1")?.troca)
        modelo.grupoAberto()
        assertNull(modelo.estado.value.grupoSalvo)
    }

    @Test
    fun cria_o_grupo_com_data_local_e_valor() {
        val modelo = criar()
        modelo.mudarNome("Família 2026")
        modelo.escolherData(LocalDate.of(2026, 12, 20))
        modelo.mudarLocal("  Casa   da vó ")
        modelo.mudarValor("49,90")
        modelo.salvar()

        val troca = repositorio.completo("g-1")?.troca
        assertEquals(LocalDate.of(2026, 12, 20), troca?.data)
        assertEquals("Casa da vó", troca?.local)
        assertEquals(4_990L, troca?.valorCentavos)
        assertFalse("a data de hoje em diante não avisa", modelo.estado.value.dataPassou)
    }

    @Test
    fun so_com_espacos_nao_cria_e_o_erro_aparece_ao_sair_do_campo() {
        val modelo = criar()
        modelo.mudarNome("   ")
        assertFalse(modelo.estado.value.podeSalvar)
        assertEquals(MotivoDoBotao.NomeVazio, modelo.estado.value.motivoDoBotao)
        assertFalse("o erro só aparece ao sair do campo", modelo.estado.value.erroDoNome)
        modelo.aoSairDoCampo()
        assertTrue(modelo.estado.value.erroDoNome)
        modelo.salvar()
        assertNull(repositorio.completo("g-1"))
        modelo.mudarNome("Firma")
        assertFalse("o erro some assim que o valor fica válido", modelo.estado.value.erroDoNome)
    }

    @Test
    fun os_campos_nao_passam_dos_maximos_do_dominio() {
        val modelo = criar()
        modelo.mudarNome("a".repeat(45))
        modelo.mudarLocal("b".repeat(70))
        assertEquals(40, modelo.estado.value.campos.nome.length)
        assertEquals(60, modelo.estado.value.campos.local.length)
    }

    @Test
    fun o_valor_so_aceita_digitos_virgula_e_ponto() {
        val modelo = criar()
        modelo.mudarValor("R$ 49,90 abc")
        assertEquals("49,90", modelo.estado.value.campos.valor)
    }

    @Test
    fun valor_que_nao_e_numero_pede_o_foco_nao_grava_e_o_erro_some_ao_digitar() {
        val modelo = criar()
        modelo.mudarNome("Firma")
        modelo.mudarValor("80,999")
        modelo.salvar()

        assertTrue(modelo.estado.value.erroDoValor)
        assertEquals("o foco vai para o campo Valor", 1, modelo.estado.value.pedidosDeFocoNoValor)
        assertNull("nada foi gravado", repositorio.completo("g-1"))
        assertEquals("o que se digitou continua no campo", "80,999", modelo.estado.value.campos.valor)

        modelo.mudarValor("80,99")
        assertFalse(modelo.estado.value.erroDoValor)
    }

    @Test
    fun ao_sair_do_valor_o_erro_aparece_so_para_o_que_nao_e_valor() {
        val modelo = criar()
        modelo.mudarValor("0")
        modelo.aoSairDoValor()
        assertTrue("zero não é valor", modelo.estado.value.erroDoValor)
        modelo.mudarValor("")
        modelo.aoSairDoValor()
        assertFalse("vazio é sem valor", modelo.estado.value.erroDoValor)
        modelo.mudarValor("1.200")
        modelo.aoSairDoValor()
        assertFalse(modelo.estado.value.erroDoValor)
    }

    @Test
    fun data_do_passado_avisa_mas_nao_bloqueia_e_tirar_a_data_apaga_o_aviso() {
        val modelo = criar()
        modelo.mudarNome("Firma")
        modelo.escolherData(LocalDate.of(2025, 12, 19))
        assertTrue(modelo.estado.value.dataPassou)
        assertTrue(modelo.estado.value.podeSalvar)

        modelo.tirarData()
        assertNull(modelo.estado.value.campos.data)
        assertFalse(modelo.estado.value.dataPassou)

        modelo.escolherData(LocalDate.of(2025, 12, 19))
        modelo.salvar()
        assertEquals("a data passada é aceita", LocalDate.of(2025, 12, 19), repositorio.completo("g-1")?.troca?.data)
    }

    @Test
    fun o_seletor_de_data_abre_e_fecha_sem_mudar_a_data() {
        val modelo = criar()
        modelo.abrirSeletorDeData()
        assertTrue(modelo.estado.value.seletorDeData)
        modelo.fecharSeletorDeData()
        assertFalse(modelo.estado.value.seletorDeData)
        assertNull(modelo.estado.value.campos.data)
        modelo.abrirSeletorDeData()
        modelo.escolherData(LocalDate.of(2026, 12, 20))
        assertFalse("Ok fecha o seletor", modelo.estado.value.seletorDeData)
        assertEquals(LocalDate.of(2026, 12, 20), modelo.estado.value.campos.data)
    }

    @Test
    fun falha_ao_salvar_mantem_o_texto_e_permite_tentar_de_novo() {
        val modelo = criar()
        modelo.mudarNome("Família 2026")
        modelo.mudarLocal("Casa da vó")
        repositorio.falharAoGravar = true
        modelo.salvar()
        assertTrue(modelo.estado.value.falhaAoSalvar)
        assertFalse(modelo.estado.value.salvando)
        assertEquals("Família 2026", modelo.estado.value.campos.nome)
        assertEquals("Casa da vó", modelo.estado.value.campos.local)
        repositorio.falharAoGravar = false
        modelo.salvar()
        assertEquals("g-2", modelo.estado.value.grupoSalvo)
        assertFalse(modelo.estado.value.falhaAoSalvar)
    }

    @Test
    fun voltar_sem_nada_sai_e_com_algo_escrito_pergunta() {
        val modelo = criar()
        assertTrue(modelo.pedirSaida())
        modelo.mudarNome("   ")
        assertTrue("só espaços não vale guardar", modelo.pedirSaida())
        modelo.mudarNome("Firma")
        assertFalse(modelo.pedirSaida())
        assertTrue(modelo.estado.value.confirmarDescarte)
        modelo.continuarEditando()
        assertFalse(modelo.estado.value.confirmarDescarte)
        assertEquals("Firma", modelo.estado.value.campos.nome)
    }

    @Test
    fun so_a_troca_escrita_tambem_pergunta_antes_de_descartar() {
        val modelo = criar()
        modelo.mudarLocal("Casa da vó")
        assertFalse(modelo.pedirSaida())
        modelo.continuarEditando()
        modelo.mudarLocal("")
        modelo.mudarValor("50")
        assertFalse(modelo.pedirSaida())
        modelo.continuarEditando()
        modelo.mudarValor("")
        modelo.escolherData(LocalDate.of(2026, 12, 20))
        assertFalse(modelo.pedirSaida())
    }

    @Test
    fun o_estado_nao_vai_ao_log_com_data_local_nem_valor() {
        val modelo = criar()
        modelo.mudarNome("Família 2026")
        modelo.escolherData(LocalDate.of(2026, 12, 20))
        modelo.mudarLocal("Casa da vó")
        modelo.mudarValor("49,90")

        val texto = modelo.estado.value.toString() + modelo.estado.value.campos
        listOf("Família", "2026", "Casa", "vó", "49", "12-20").forEach {
            assertFalse("$it não pode aparecer em toString", texto.contains(it))
        }
    }

    // --- Editar grupo ---

    @Test
    fun editar_abre_preenchido_com_o_salvar_desabilitado_ate_mudar_algo() {
        val troca = Troca(LocalDate.of(2026, 12, 20), "Casa da vó", 4_990L)
        val modelo = editar(troca)

        val estado = modelo.estado.value
        assertTrue(estado.editando)
        assertFalse(estado.carregando)
        assertEquals("Família 2026", estado.campos.nome)
        assertEquals(LocalDate.of(2026, 12, 20), estado.campos.data)
        assertEquals("Casa da vó", estado.campos.local)
        assertEquals("o valor volta como o campo o mostra", "49,90", estado.campos.valor)
        assertFalse(estado.podeSalvar)
        assertEquals(MotivoDoBotao.SemMudanca, estado.motivoDoBotao)
        assertTrue("sem mudança, fechar não pergunta nada", modelo.pedirSaida())

        modelo.mudarLocal("Salão")
        assertTrue(modelo.estado.value.podeSalvar)
        assertNull(modelo.estado.value.motivoDoBotao)
        modelo.mudarLocal("Casa da vó")
        assertFalse("voltar ao que era também é nada mudou", modelo.estado.value.podeSalvar)
    }

    @Test
    fun editar_com_mudanca_pergunta_antes_de_descartar() {
        val modelo = editar()
        modelo.mudarNome("Firma")
        assertFalse(modelo.pedirSaida())
        assertTrue(modelo.estado.value.confirmarDescarte)
    }

    @Test
    fun editar_guarda_nome_e_troca_e_avisa_o_id() {
        val modelo = editar(Troca(LocalDate.of(2026, 12, 20), "Casa da vó", 4_990L))
        modelo.mudarNome("Firma")
        modelo.tirarData()
        modelo.mudarValor("")
        modelo.salvar()

        assertEquals("g1", modelo.estado.value.grupoSalvo)
        val guardado = repositorio.completo("g1")
        assertEquals("Firma", guardado?.nome)
        assertEquals(Troca(data = null, local = "Casa da vó", valorCentavos = null), guardado?.troca)
    }

    @Test
    fun editar_tirando_tudo_deixa_o_grupo_sem_troca() {
        val modelo = editar(Troca(LocalDate.of(2026, 12, 20), "Casa da vó", 4_990L))
        modelo.tirarData()
        modelo.mudarLocal("")
        modelo.mudarValor("")
        modelo.salvar()

        assertNull(repositorio.completo("g1")?.troca)
    }

    @Test
    fun editar_um_grupo_que_nao_existe_avisa_para_fechar() {
        val modelo = NovoGrupoViewModel(casos(), grupoId = "nao-existe", hoje = { hoje })

        assertTrue(modelo.estado.value.naoEncontrado)
        assertFalse(modelo.estado.value.carregando)
    }

    @Test
    fun editar_a_data_do_passado_avisa_ja_ao_abrir() {
        val modelo = editar(Troca(data = LocalDate.of(2025, 12, 19)))

        assertTrue(modelo.estado.value.dataPassou)
    }

    @Test
    fun falha_ao_salvar_a_edicao_mantem_o_que_foi_digitado() {
        val modelo = editar()
        modelo.mudarNome("Firma")
        repositorio.falharAoGravar = true
        modelo.salvar()

        assertTrue(modelo.estado.value.falhaAoSalvar)
        assertEquals("Firma", modelo.estado.value.campos.nome)
        assertEquals("Família 2026", repositorio.completo("g1")?.nome)
        repositorio.falharAoGravar = false
        modelo.salvar()
        assertEquals("g1", modelo.estado.value.grupoSalvo)
        assertEquals("Firma", repositorio.completo("g1")?.nome)
    }

    @Test
    fun editar_um_grupo_sorteado_nao_mexe_nos_pares_nem_nas_revelacoes() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val sorteio = sorteioDeTeste(gente, revelados = setOf(gente[0].id))
        repositorio.substituir(grupoCompleto(id = "g1", participantes = gente, sorteio = sorteio))
        val modelo = NovoGrupoViewModel(casos(), grupoId = "g1", hoje = { hoje })
        modelo.mudarNome("Firma")
        modelo.mudarLocal("Casa da vó")
        modelo.salvar()

        val guardado = repositorio.completo("g1")
        assertEquals("Firma", guardado?.nome)
        assertEquals("Casa da vó", guardado?.troca?.local)
        assertEquals(sorteio, guardado?.sorteio)
        assertEquals(gente, guardado?.participantes)
    }
}

/** A tela Grupo: campo, erros, remover e desfazer, editar nome, sortear (com o motivo da falha) e falha ao salvar. */
@RunWith(RobolectricTestRunner::class)
class ParticipantesViewModelTest {
    private val repositorio = GrupoRepositoryFalso()
    private val relogio = RelogioFalso()
    private val ids = GeradorDeIdSequencial("n")
    private val sorteador = SorteadorFalso()

    @Before
    fun antes() = usarMainImediato()

    @After
    fun depois() = soltarMain()

    private fun abrir(gente: List<Participante> = emptyList()): ParticipantesViewModel {
        repositorio.substituir(grupoCompleto(id = "g1", nome = "Família 2026", participantes = gente))
        return ParticipantesViewModel(
            "g1",
            CasosDeUsoDoGrupo(
                observarGrupo = ObservarGrupo(repositorio),
                adicionarParticipante = AdicionarParticipante(repositorio, ids, relogio),
                editarParticipante = EditarParticipante(repositorio, relogio),
                removerParticipante = RemoverParticipante(repositorio, relogio),
                restaurarParticipante = RestaurarParticipante(repositorio, relogio),
                sortearGrupo = SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
                verificarViabilidade = VerificarViabilidade(repositorio, sorteador),
                excluirGrupo = ExcluirGrupo(repositorio),
                refazerSorteio = RefazerSorteio(repositorio, relogio),
            ),
        )
    }

    private fun ParticipantesViewModel.digitarEAdicionar(nome: String) {
        mudarCampo(nome)
        adicionar()
    }

    @Test
    fun depois_do_sorteio_a_lista_diz_quem_tem_pin_e_a_tela_sabe_se_o_grupo_tem_algum() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val selado = sorteioDeTeste(gente, revelados = setOf("p1", "p2")).copy(
            credenciais = mapOf("p2" to HasherDePinFalso().credencialDe(PIN_SENTINELA)),
        )
        val modelo = abrir(gente)
        repositorio.substituir(grupoCompleto(id = "g1", participantes = gente, sorteio = selado))

        val estado = modelo.estado.value
        assertEquals(
            listOf("Ana" to false, "Beto" to true, "Carla Souza" to false),
            estado.participantes.map { it.nome to it.comPin },
        )
        assertTrue(estado.temAlguemComPin)
    }

    @Test
    fun na_montagem_ninguem_tem_pin() {
        val modelo = abrir(participantes("Ana", "Beto", "Carla Souza"))

        assertFalse(modelo.estado.value.temAlguemComPin)
    }

    @Test
    fun adicionar_poe_o_item_novo_no_topo_limpa_o_campo_e_conta() {
        val modelo = abrir()
        modelo.digitarEAdicionar("Ana")
        modelo.digitarEAdicionar("  beto ")
        val estado = modelo.estado.value
        assertEquals(listOf("beto", "Ana"), estado.participantes.map { it.nome })
        assertEquals("", estado.campo)
        assertNull(estado.erroDoCampo)
        assertEquals(2, estado.total)
        assertEquals("n-2", estado.recemAdicionado)
    }

    @Test
    fun nome_vazio_diz_escreva_um_nome_e_nao_apaga_o_campo() {
        val modelo = abrir()
        modelo.digitarEAdicionar("   ")
        assertEquals(ErroDoCampo.Vazio, modelo.estado.value.erroDoCampo)
        assertEquals("   ", modelo.estado.value.campo)
    }

    @Test
    fun nome_repetido_ignora_caixa_e_espacos_mantem_o_texto_e_destaca_o_existente() {
        val modelo = abrir(participantes("Ana", "Beto"))
        modelo.digitarEAdicionar(" ana ")
        val estado = modelo.estado.value
        assertEquals(ErroDoCampo.Repetido("Ana"), estado.erroDoCampo)
        assertEquals(" ana ", estado.campo)
        assertEquals(DestaqueDoItem("p1", 1), estado.destaque)
        assertEquals(2, estado.total)
        modelo.adicionar()
        assertEquals("cada tentativa pisca de novo", DestaqueDoItem("p1", 2), modelo.estado.value.destaque)
    }

    @Test
    fun lucia_e_lucia_sem_acento_sao_nomes_diferentes() {
        val modelo = abrir(participantes("Lúcia"))
        modelo.digitarEAdicionar("Lucia")
        assertEquals(2, modelo.estado.value.total)
    }

    @Test
    fun no_limite_de_50_o_campo_trava_e_a_tentativa_diz_o_maximo() {
        val modelo = abrir(participantes(*Array(50) { "Pessoa $it" }))
        assertTrue(modelo.estado.value.limiteAtingido)
        modelo.digitarEAdicionar("Extra")
        assertEquals(ErroDoCampo.Limite, modelo.estado.value.erroDoCampo)
        assertEquals(50, modelo.estado.value.total)
    }

    @Test
    fun sortear_so_com_3_pessoas_e_o_motivo_conta_as_que_faltam() {
        val modelo = abrir(participantes("Ana"))
        assertEquals(2, modelo.estado.value.faltam)
        modelo.pedirSorteio()
        assertFalse(modelo.estado.value.confirmarSorteio)
        modelo.digitarEAdicionar("Beto")
        assertEquals(1, modelo.estado.value.faltam)
        modelo.digitarEAdicionar("Carla Souza")
        assertEquals(0, modelo.estado.value.faltam)
        modelo.pedirSorteio()
        assertTrue(modelo.estado.value.confirmarSorteio)
    }

    @Test
    fun remover_e_desfazer_devolvem_a_pessoa_com_o_mesmo_id_e_a_mesma_posicao() {
        val modelo = abrir(participantes("Ana", "Beto", "Carla Souza"))
        modelo.remover("p2")
        val remocao = modelo.estado.value.remocao
        assertEquals("Beto", remocao?.participante?.nome)
        assertEquals(listOf("Carla Souza", "Ana"), modelo.estado.value.participantes.map { it.nome })
        modelo.desfazerRemocao()
        assertEquals(listOf("Carla Souza", "Beto", "Ana"), modelo.estado.value.participantes.map { it.nome })
        assertEquals("p2", repositorio.completo("g1")?.participantes?.get(1)?.id)
        assertNull(modelo.estado.value.remocao)
    }

    @Test
    fun editar_nome_mantem_o_id_e_recusa_repetido_e_vazio() {
        val modelo = abrir(participantes("Ana", "Beto", "Carla Souza"))
        modelo.editar("p1")
        assertFalse("sem mudança não salva", modelo.estado.value.edicao!!.mudou)
        modelo.mudarEdicao("beto")
        modelo.salvarEdicao()
        assertEquals(ErroDoCampo.Repetido("Beto"), modelo.estado.value.edicao?.erro)
        modelo.mudarEdicao("   ")
        modelo.salvarEdicao()
        assertEquals(ErroDoCampo.Vazio, modelo.estado.value.edicao?.erro)
        modelo.mudarEdicao("Ana Paula")
        modelo.salvarEdicao()
        assertNull(modelo.estado.value.edicao)
        assertEquals("Ana Paula", repositorio.completo("g1")?.participantes?.first { it.id == "p1" }?.nome)
    }

    @Test
    fun sortear_com_sucesso_pede_a_passagem_e_trava_a_lista_de_a_a_z() {
        val modelo = abrir(participantes("Carla Souza", "Ana", "Beto"))
        modelo.pedirSorteio()
        modelo.confirmarSorteio()
        val estado = modelo.estado.value
        assertTrue(estado.abrirPassagem)
        assertEquals(EtapaDoGrupo.Sorteado, estado.etapa)
        assertEquals(listOf("Ana", "Beto", "Carla Souza"), estado.participantes.map { it.nome })
        assertTrue(estado.participantes.none { it.revelou })
        assertEquals(0, estado.revelaram)
        modelo.passagemAberta()
        assertFalse(modelo.estado.value.abrirPassagem)
    }

    @Test
    fun sorteio_impossivel_mostra_o_motivo_do_dominio_sem_nenhum_par() {
        sorteador.resposta = { ResultadoSorteio.Falha("Ana e Beto só podem tirar Carla Souza.") }
        val modelo = abrir(participantes("Ana", "Beto", "Carla Souza"))
        modelo.pedirSorteio()
        modelo.confirmarSorteio()
        val estado = modelo.estado.value
        assertEquals("Ana e Beto só podem tirar Carla Souza.", estado.motivoDaFalhaDoSorteio)
        assertEquals(EtapaDoGrupo.Montando, estado.etapa)
        assertFalse(estado.abrirPassagem)
        modelo.fecharFalhaDoSorteio()
        assertNull(modelo.estado.value.motivoDaFalhaDoSorteio)
    }

    @Test
    fun falha_ao_salvar_mostra_o_aviso_mantem_o_texto_e_tentar_de_novo_repete() {
        val modelo = abrir(participantes("Ana"))
        repositorio.falharAoGravar = true
        modelo.digitarEAdicionar("Beto")
        assertTrue(modelo.estado.value.falhaAoSalvar)
        assertEquals("Beto", modelo.estado.value.campo)
        repositorio.falharAoGravar = false
        modelo.tentarDeNovo()
        assertFalse(modelo.estado.value.falhaAoSalvar)
        assertEquals("", modelo.estado.value.campo)
        assertEquals(2, modelo.estado.value.total)
    }

    @Test
    fun falha_ao_salvar_o_sorteio_avisa_e_tentar_de_novo_sorteia() {
        val modelo = abrir(participantes("Ana", "Beto", "Carla Souza"))
        repositorio.falharAoGravar = true
        modelo.pedirSorteio()
        modelo.confirmarSorteio()
        assertTrue(modelo.estado.value.falhaAoSalvar)
        assertEquals(EtapaDoGrupo.Montando, modelo.estado.value.etapa)
        repositorio.falharAoGravar = false
        modelo.tentarDeNovo()
        assertEquals(EtapaDoGrupo.Sorteado, modelo.estado.value.etapa)
    }

    @Test
    fun concluido_mostra_todos_como_revelaram_sem_pares() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        repositorio.substituir(
            grupoCompleto(
                id = "g1",
                participantes = gente,
                sorteio = sorteioDeTeste(gente, revelados = gente.map { it.id }.toSet()),
            ),
        )
        val modelo = ParticipantesViewModel(
            "g1",
            CasosDeUsoDoGrupo(
                ObservarGrupo(repositorio),
                AdicionarParticipante(repositorio, ids, relogio),
                EditarParticipante(repositorio, relogio),
                RemoverParticipante(repositorio, relogio),
                RestaurarParticipante(repositorio, relogio),
                SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
                VerificarViabilidade(repositorio, sorteador),
                ExcluirGrupo(repositorio),
                RefazerSorteio(repositorio, relogio),
            ),
        )
        val estado = modelo.estado.value
        assertEquals(EtapaDoGrupo.Concluido, estado.etapa)
        assertEquals(3, estado.revelaram)
        assertTrue(estado.participantes.all { it.revelou })
        modelo.editar("p1")
        assertNull("depois do sorteio não há edição", modelo.estado.value.edicao)
    }

    // --- TASK-016: a linha "Quem não se tira" e o motivo do Sortear ---

    private fun abrirComDuplas(vararg duplas: Pair<String, String>, sorteio: Boolean = false): ParticipantesViewModel {
        val gente = participantes("Ana", "Beto", "Carla Souza", "Davi")
        val restricoes = duplas.flatMap { (a, b) -> listOf(Restricao(a, b), Restricao(b, a)) }
        repositorio.substituir(
            grupoCompleto(
                id = "g1",
                participantes = gente,
                restricoes = restricoes,
                sorteio = if (sorteio) sorteioDeTeste(gente) else null,
            ),
        )
        return ParticipantesViewModel(
            "g1",
            CasosDeUsoDoGrupo(
                ObservarGrupo(repositorio),
                AdicionarParticipante(repositorio, ids, relogio),
                EditarParticipante(repositorio, relogio),
                RemoverParticipante(repositorio, relogio),
                RestaurarParticipante(repositorio, relogio),
                SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
                VerificarViabilidade(repositorio, sorteador),
                ExcluirGrupo(repositorio),
                RefazerSorteio(repositorio, relogio),
            ),
        )
    }

    @Test
    fun sem_duplas_a_linha_diz_ninguem_marcado_e_o_sorteador_nem_e_consultado() {
        val estado = abrirComDuplas().estado.value
        assertEquals(emptyList<DuplaUi>(), estado.duplas)
        assertFalse(estado.restricoesTravam)
        assertTrue("sem restrição não há o que perguntar", sorteador.chamadas.isEmpty())
    }

    @Test
    fun as_duplas_chegam_com_os_nomes_de_a_a_z_e_a_mais_recente_primeiro() {
        val estado = abrirComDuplas("p3" to "p1", "p4" to "p2").estado.value
        assertEquals(
            listOf("Beto" to "Davi", "Ana" to "Carla Souza"),
            estado.duplas.map { it.primeira to it.segunda },
        )
        assertFalse(estado.restricoesTravam)
    }

    @Test
    fun duplas_que_travam_o_sorteio_desabilitam_o_sortear_e_nao_deixam_pedir_a_confirmacao() {
        sorteador.resposta = { ResultadoSorteio.Falha("Ana e Beto só podem tirar Carla Souza.") }
        val modelo = abrirComDuplas("p1" to "p2")
        val estado = modelo.estado.value
        assertTrue(estado.restricoesTravam)
        assertFalse(estado.podeSortear)
        modelo.pedirSorteio()
        assertFalse(modelo.estado.value.confirmarSorteio)
        // só o veredito do domínio chega ao estado: nenhum par, nem o texto do motivo, fica na linha do Grupo
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun depois_do_sorteio_a_linha_continua_mostrando_as_duplas_e_nao_pergunta_a_viabilidade_de_novo() {
        sorteador.resposta = { ResultadoSorteio.Falha("não deveria ser consultado") }
        val estado = abrirComDuplas("p1" to "p2", sorteio = true).estado.value
        assertEquals(EtapaDoGrupo.Sorteado, estado.etapa)
        assertEquals(listOf("Ana" to "Beto"), estado.duplas.map { it.primeira to it.segunda })
        assertFalse(estado.restricoesTravam)
        assertTrue(sorteador.chamadas.isEmpty())
    }

    @Test
    fun remover_quem_tem_dupla_guarda_com_quem_e_o_desfazer_devolve_a_pessoa_e_a_dupla() {
        val modelo = abrirComDuplas("p1" to "p2", "p1" to "p3")
        modelo.remover("p1")
        val remocao = modelo.estado.value.remocao
        assertEquals(listOf("Beto", "Carla Souza"), remocao?.duplasCom)
        assertEquals(4, remocao?.restricoes?.size)
        assertEquals(emptyList<DuplaUi>(), modelo.estado.value.duplas)
        assertEquals(emptyList<Restricao>(), repositorio.completo("g1")?.restricoes)

        modelo.desfazerRemocao()
        val devolvidas = modelo.estado.value.duplas.map { it.primeira to it.segunda }.toSet()
        assertEquals(setOf("Ana" to "Beto", "Ana" to "Carla Souza"), devolvidas)
        assertEquals("p1", repositorio.completo("g1")?.participantes?.first()?.id)
    }

    @Test
    fun remover_quem_nao_tem_dupla_nao_fala_de_dupla() {
        val modelo = abrirComDuplas("p1" to "p2")
        modelo.remover("p4")
        assertEquals(emptyList<String>(), modelo.estado.value.remocao?.duplasCom)
        assertEquals(1, modelo.estado.value.duplas.size)
    }

    @Test
    fun grupo_que_sumiu_avisa_a_tela_para_sair() {
        val modelo = abrir(participantes("Ana"))
        repositorio.substituir(grupoCompleto(id = "outro"))
        assertFalse(modelo.estado.value.naoEncontrado)
        val sem = ParticipantesViewModel(
            "inexistente",
            CasosDeUsoDoGrupo(
                ObservarGrupo(repositorio),
                AdicionarParticipante(repositorio, ids, relogio),
                EditarParticipante(repositorio, relogio),
                RemoverParticipante(repositorio, relogio),
                RestaurarParticipante(repositorio, relogio),
                SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
                VerificarViabilidade(repositorio, sorteador),
                ExcluirGrupo(repositorio),
                RefazerSorteio(repositorio, relogio),
            ),
        )
        assertTrue(sem.estado.value.naoEncontrado)
    }

    // --- TASK-018: Apagar grupo (tela 12) ---

    private fun abrirSorteado(revelados: Set<String> = emptySet()): ParticipantesViewModel {
        val gente = participantes("Ana", "Beto", "Carla Souza", "Davi")
        repositorio.substituir(
            grupoCompleto(
                id = "g1",
                nome = "Família 2026",
                participantes = gente,
                sorteio = sorteioDeTeste(gente, revelados = revelados),
            ),
        )
        return ParticipantesViewModel(
            "g1",
            CasosDeUsoDoGrupo(
                ObservarGrupo(repositorio),
                AdicionarParticipante(repositorio, ids, relogio),
                EditarParticipante(repositorio, relogio),
                RemoverParticipante(repositorio, relogio),
                RestaurarParticipante(repositorio, relogio),
                SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
                VerificarViabilidade(repositorio, sorteador),
                ExcluirGrupo(repositorio),
                RefazerSorteio(repositorio, relogio),
            ),
        )
    }

    @Test
    fun pedir_apagar_abre_o_dialogo_e_cancelar_nao_apaga_nada() {
        val modelo = abrir(participantes("Ana", "Beto", "Carla Souza"))

        modelo.pedirApagar()
        assertTrue(modelo.estado.value.confirmarApagar)

        modelo.cancelarApagar()
        assertFalse(modelo.estado.value.confirmarApagar)
        assertNotNull(repositorio.completo("g1"))
        assertNull(modelo.estado.value.grupoApagado)
    }

    @Test
    fun confirmar_apaga_o_grupo_de_verdade_e_avisa_o_nome_sem_dizer_que_nao_foi_encontrado() {
        val modelo = abrirSorteado(revelados = setOf("p1"))

        modelo.pedirApagar()
        modelo.confirmarApagar()

        assertNull("o grupo, os pares e a seed sumiram do documento (RN11)", repositorio.completo("g1"))
        val estado = modelo.estado.value
        assertEquals("Família 2026", estado.grupoApagado)
        assertFalse(estado.confirmarApagar)
        assertFalse(estado.apagando)
        assertFalse("apagar por aqui não é \"grupo não encontrado\"", estado.naoEncontrado)

        modelo.apagadoAvisado()
        assertNull(modelo.estado.value.grupoApagado)
    }

    @Test
    fun montando_nao_tem_pendentes_e_sorteado_conta_quem_ainda_nao_revelou() {
        assertEquals(0, abrir(participantes("Ana", "Beto", "Carla Souza")).estado.value.pendentes)
        assertEquals(4, abrirSorteado().estado.value.pendentes)
        assertEquals(2, abrirSorteado(revelados = setOf("p1", "p2")).estado.value.pendentes)
    }

    @Test
    fun concluido_nao_tem_pendentes_mas_tambem_pode_ser_apagado() {
        val modelo = abrirSorteado(revelados = setOf("p1", "p2", "p3", "p4"))
        assertEquals(EtapaDoGrupo.Concluido, modelo.estado.value.etapa)
        assertEquals(0, modelo.estado.value.pendentes)

        modelo.confirmarApagar()

        assertNull(repositorio.completo("g1"))
        assertEquals("Família 2026", modelo.estado.value.grupoApagado)
    }

    @Test
    fun falha_ao_gravar_mantem_o_grupo_oferece_tentar_de_novo_e_apaga_na_segunda_vez() {
        val modelo = abrirSorteado()
        repositorio.falharAoGravar = true

        modelo.pedirApagar()
        modelo.confirmarApagar()

        assertNotNull("o grupo continua como estava", repositorio.completo("g1"))
        val falhou = modelo.estado.value
        assertTrue(falhou.falhaAoSalvar)
        assertFalse(falhou.apagando)
        assertNull(falhou.grupoApagado)
        assertFalse(falhou.naoEncontrado)

        repositorio.falharAoGravar = false
        modelo.tentarDeNovo()

        assertNull(repositorio.completo("g1"))
        assertEquals("Família 2026", modelo.estado.value.grupoApagado)
        assertFalse(modelo.estado.value.falhaAoSalvar)
    }

    @Test
    fun apagar_um_grupo_nao_toca_nos_outros() {
        val modelo = abrirSorteado()
        repositorio.substituir(grupoCompleto(id = "g2", nome = "Firma"))

        modelo.confirmarApagar()

        assertNull(repositorio.completo("g1"))
        assertNotNull(repositorio.completo("g2"))
    }

    // --- TASK-019: Refazer o sorteio (tela 11, E4) ---

    private val credencial = CredencialPin(hash = byteArrayOf(1, 2, 3), sal = byteArrayOf(9, 8, 7), iteracoes = 600_000)

    private fun casosDoGrupo(grupoId: String = "g1") = ParticipantesViewModel(
        grupoId,
        CasosDeUsoDoGrupo(
            ObservarGrupo(repositorio),
            AdicionarParticipante(repositorio, ids, relogio),
            EditarParticipante(repositorio, relogio),
            RemoverParticipante(repositorio, relogio),
            RestaurarParticipante(repositorio, relogio),
            SortearGrupo(repositorio, sorteador, GeradorDeSeedFixo(), relogio),
            VerificarViabilidade(repositorio, sorteador),
            ExcluirGrupo(repositorio),
            RefazerSorteio(repositorio, relogio),
        ),
    )

    /** Um grupo sorteado de 4 pessoas; [comPin] são as que já criaram PIN (só revelou quem tem PIN, RN12). */
    private fun abrirSorteadoComPin(revelados: Set<String>, comPin: Set<String>): ParticipantesViewModel {
        val gente = participantes("Ana", "Beto", "Carla Souza", "Davi")
        repositorio.substituir(
            grupoCompleto(
                id = "g1",
                nome = "Família 2026",
                participantes = gente,
                sorteio = sorteioDeTeste(gente, revelados = revelados).copy(
                    credenciais = comPin.associateWith { credencial },
                    tentativas = comPin.associateWith { TentativasPin(1, MarcaMonotonica(2, 30L)) },
                ),
            ),
        )
        return casosDoGrupo()
    }

    @Test
    fun refazer_so_abre_o_dialogo_com_o_sorteio_feito() {
        val montando = abrir(participantes("Ana", "Beto", "Carla Souza"))
        montando.pedirRefazer()
        assertFalse("em Montando não há o que refazer", montando.estado.value.confirmarRefazer)
        assertFalse(montando.estado.value.podeRefazer)

        val sorteado = abrirSorteado()
        assertTrue(sorteado.estado.value.podeRefazer)
        sorteado.pedirRefazer()
        assertTrue(sorteado.estado.value.confirmarRefazer)
    }

    @Test
    fun cancelar_o_dialogo_mantem_o_sorteio_as_revelacoes_e_os_pins() {
        val modelo = abrirSorteadoComPin(revelados = setOf("p1", "p3"), comPin = setOf("p1"))
        val antes = repositorio.completo("g1")

        modelo.pedirRefazer()
        modelo.cancelarRefazer()

        val estado = modelo.estado.value
        assertFalse(estado.confirmarRefazer)
        assertEquals(EtapaDoGrupo.Sorteado, estado.etapa)
        assertEquals(2, estado.revelaram)
        assertFalse(estado.mostrarSorteioDesfeito)
        assertEquals(antes, repositorio.completo("g1"))
    }

    @Test
    fun os_tres_casos_do_dialogo_saem_das_revelacoes() {
        assertEquals(CasoDoRefazer.NinguemRevelou, abrirSorteado().estado.value.casoDoRefazer)
        assertEquals(CasoDoRefazer.ComRevelacoes, abrirSorteado(setOf("p1")).estado.value.casoDoRefazer)
        assertEquals(
            CasoDoRefazer.Concluido,
            abrirSorteado(setOf("p1", "p2", "p3", "p4")).estado.value.casoDoRefazer,
        )
    }

    @Test
    fun o_aviso_dos_pins_so_aparece_com_pin_e_com_revelacoes() {
        assertFalse(abrirSorteado(setOf("p1")).estado.value.avisarQueOsPinsSomem)
        assertFalse("sem revelar ninguém não há PIN (RN12)", abrirSorteado().estado.value.avisarQueOsPinsSomem)
        assertTrue(abrirSorteadoComPin(setOf("p1"), setOf("p1")).estado.value.avisarQueOsPinsSomem)
        assertTrue(
            abrirSorteadoComPin(setOf("p1", "p2", "p3", "p4"), setOf("p2", "p3")).estado.value.avisarQueOsPinsSomem,
        )
        assertFalse(
            "concluído sem nenhum PIN",
            abrirSorteadoComPin(setOf("p1", "p2", "p3", "p4"), emptySet()).estado.value.avisarQueOsPinsSomem,
        )
    }

    @Test
    fun a_lista_sabe_quem_tem_pin_sem_dizer_o_pin() {
        val estado = abrirSorteadoComPin(revelados = setOf("p1", "p3"), comPin = setOf("p1")).estado.value

        assertEquals(listOf("Ana"), estado.participantes.filter { it.comPin }.map { it.nome })
        assertTrue(estado.temAlguemComPin)
    }

    @Test
    fun confirmar_volta_a_montando_zera_revelacoes_e_pins_e_mostra_o_banner() {
        val modelo = abrirSorteadoComPin(revelados = setOf("p1", "p3"), comPin = setOf("p1", "p3"))
        assertTrue(modelo.estado.value.temAlguemComPin)

        modelo.pedirRefazer()
        modelo.confirmarRefazer()

        val estado = modelo.estado.value
        assertEquals(EtapaDoGrupo.Montando, estado.etapa)
        assertEquals(0, estado.revelaram)
        assertFalse(estado.temAlguemComPin)
        assertTrue(estado.participantes.none { it.revelou || it.comPin })
        assertEquals(4, estado.total)
        assertTrue(estado.mostrarSorteioDesfeito)
        assertFalse(estado.confirmarRefazer)
        assertFalse(estado.refazendo)
        assertFalse(estado.falhaAoSalvar)
        assertNull("sem sorteio nenhum no documento", repositorio.completo("g1")?.sorteio)
    }

    @Test
    fun o_banner_e_so_um_evento_dispensa_com_entendi_e_nao_vai_para_outro_modelo() {
        val modelo = abrirSorteado(setOf("p1"))
        modelo.confirmarRefazer()
        assertTrue(modelo.estado.value.mostrarSorteioDesfeito)

        modelo.dispensarSorteioDesfeito()
        assertFalse(modelo.estado.value.mostrarSorteioDesfeito)

        modelo.confirmarRefazer()
        assertFalse("já está em montagem: nada a refazer", modelo.estado.value.sorteioDesfeito)

        assertFalse("o banner não é persistido", casosDoGrupo().estado.value.sorteioDesfeito)
    }

    @Test
    fun o_banner_sai_quando_a_pessoa_adiciona_alguem_ou_sorteia_de_novo() {
        val adicionando = abrirSorteado()
        adicionando.confirmarRefazer()
        assertTrue(adicionando.estado.value.mostrarSorteioDesfeito)
        adicionando.digitarEAdicionar("Eva")
        assertFalse(adicionando.estado.value.sorteioDesfeito)

        val sorteando = abrirSorteado()
        sorteando.confirmarRefazer()
        sorteando.pedirSorteio()
        sorteando.confirmarSorteio()
        assertEquals(EtapaDoGrupo.Sorteado, sorteando.estado.value.etapa)
        assertFalse("depois de sortear de novo o banner não volta", sorteando.estado.value.mostrarSorteioDesfeito)
        assertFalse(sorteando.estado.value.sorteioDesfeito)
    }

    @Test
    fun depois_de_refazer_a_lista_volta_a_aceitar_gente_e_sorteia_de_novo_sem_revelados() {
        val modelo = abrirSorteadoComPin(revelados = setOf("p1"), comPin = setOf("p1"))
        modelo.confirmarRefazer()

        modelo.remover("p4")
        modelo.digitarEAdicionar("Eva")
        assertEquals(listOf("Eva", "Carla Souza", "Beto", "Ana"), modelo.estado.value.participantes.map { it.nome })
        modelo.pedirSorteio()
        modelo.confirmarSorteio()

        val estado = modelo.estado.value
        assertEquals(EtapaDoGrupo.Sorteado, estado.etapa)
        assertEquals(0, estado.revelaram)
        assertTrue(estado.participantes.none { it.comPin || it.revelou })
        assertTrue(estado.abrirPassagem)
    }

    @Test
    fun falha_ao_gravar_deixa_o_sorteio_como_estava_e_tentar_de_novo_refaz() {
        val modelo = abrirSorteadoComPin(revelados = setOf("p1"), comPin = setOf("p1"))
        val antes = repositorio.completo("g1")
        repositorio.falharAoGravar = true

        modelo.pedirRefazer()
        modelo.confirmarRefazer()

        val falhou = modelo.estado.value
        assertTrue(falhou.falhaAoSalvar)
        assertFalse(falhou.refazendo)
        assertFalse(falhou.sorteioDesfeito)
        assertEquals(EtapaDoGrupo.Sorteado, falhou.etapa)
        assertEquals(antes, repositorio.completo("g1"))

        repositorio.falharAoGravar = false
        modelo.tentarDeNovo()

        assertFalse(modelo.estado.value.falhaAoSalvar)
        assertEquals(EtapaDoGrupo.Montando, modelo.estado.value.etapa)
        assertTrue(modelo.estado.value.mostrarSorteioDesfeito)
        assertNull(repositorio.completo("g1")?.sorteio)
    }

    @Test
    fun concluido_tambem_refaz_e_apagar_continua_valendo_depois() {
        val modelo = abrirSorteado(revelados = setOf("p1", "p2", "p3", "p4"))
        assertEquals(EtapaDoGrupo.Concluido, modelo.estado.value.etapa)

        modelo.pedirRefazer()
        modelo.confirmarRefazer()

        assertEquals(EtapaDoGrupo.Montando, modelo.estado.value.etapa)
        modelo.pedirApagar()
        assertTrue(modelo.estado.value.confirmarApagar)
    }

    @Test
    fun grupo_que_nao_existe_nao_abre_o_dialogo_de_refazer() {
        val sem = casosDoGrupo("inexistente")

        sem.pedirRefazer()
        sem.confirmarRefazer()

        assertFalse(sem.estado.value.confirmarRefazer)
        assertFalse(sem.estado.value.sorteioDesfeito)
        assertTrue(sem.estado.value.naoEncontrado)
    }
}
