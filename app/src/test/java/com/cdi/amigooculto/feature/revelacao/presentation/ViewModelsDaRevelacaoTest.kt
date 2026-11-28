package com.cdi.amigooculto.feature.revelacao.presentation

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeSeedFixo
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.RefazerSorteio
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.grupo.domain.SortearGrupo
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.domain.valor
import com.cdi.amigooculto.feature.revelacao.domain.AmigoRevelado
import com.cdi.amigooculto.feature.revelacao.domain.AvisoDeInterrupcao
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.DispensarAvisoDaVez
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterPassagem
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import com.cdi.amigooculto.feature.revelacao.domain.PrepararPin
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.CasosDaPassagem
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.DestinoDaPassagem
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemUiState
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.vez.CasosDaVez
import com.cdi.amigooculto.feature.revelacao.presentation.vez.DestinoDaVez
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezUiState
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezViewModel
import com.cdi.amigooculto.testsupport.assertToStringRedigido
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate

private const val SENTINELA = "Beto Souza"

/** O repositório falso por baixo, mas com uma porta que segura as alterações até o teste abri-la. */
private class RepositorioComPorta(private val interno: GrupoRepositoryFalso) : GrupoRepository by interno {
    var porta: CompletableDeferred<Unit>? = null

    override suspend fun <R> alterar(id: String, transformacao: (GrupoCompleto) -> Alteracao<R>): ResultadoGrupo<R> {
        porta?.await()
        return interno.alterar(id, transformacao)
    }
}

/** "Sou eu" e "Pular": da identidade à raspadinha, sem PIN. */
private fun VezViewModel.irParaARaspadinha() {
    confirmar()
    pular()
}

/** Põe o `Dispatchers.Main` a rodar na hora: o `viewModelScope` dos testes não espera ninguém. */
@OptIn(ExperimentalCoroutinesApi::class)
private fun usarMainImediato() = Dispatchers.setMain(UnconfinedTestDispatcher())

@OptIn(ExperimentalCoroutinesApi::class)
private fun soltarMain() = Dispatchers.resetMain()

/**
 * A vez (ADR-14, ADR-7, T4, T7, T16): o ViewModel é o único portador do nome; "Esconder", Voltar, ON_STOP e `onCleared`
 * o tiram **antes** de qualquer navegação, e o 1º toque chama `RevelarAmigo` uma única vez.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VezViewModelTest {
    // Ana (p1) tirou Beto Souza (p2); Beto Souza tirou Carla (p3); Carla tirou Ana.
    private val gente = participantes("Ana", SENTINELA, "Carla Souza")
    private val interno = GrupoRepositoryFalso(
        listOf(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente))),
    )
    private val repositorio = RepositorioComPorta(interno)
    private val avisos = AvisosDaPassagem()
    private val escopoDaAplicacao = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private val saidas = mutableListOf<DestinoDaVez>()

    @Before
    fun preparar() = usarMainImediato()

    @After
    fun soltar() = soltarMain()

    private fun casos() = CasosDaVez(
        obterVez = ObterVez(repositorio),
        revelarAmigo = RevelarAmigo(repositorio, RelogioFalso()),
        iniciarVez = IniciarVez(repositorio),
        encerrarVez = EncerrarVez(repositorio),
        avisos = avisos,
        prepararPin = PrepararPin(HasherDePinFalso()),
    )

    private fun criar(participanteId: String = "p1"): VezViewModel {
        val vm = VezViewModel("g1", participanteId, casos(), escopoDaAplicacao)
        CoroutineScope(UnconfinedTestDispatcher()).launch { vm.saidas.collect { saidas += it } }
        return vm
    }

    private fun sinal() = interno.completo("g1")!!.sorteio!!.vezEmAndamento

    private fun VezViewModel.revelado(): VezViewModel {
        irParaARaspadinha()
        aoPrimeiroToque()
        assertEquals(VezUiState.Revelado(SENTINELA), estado.value)
        return this
    }

    @Test
    fun comeca_na_confirmacao_com_o_nome_de_quem_revela_e_sem_nenhum_segredo() {
        val vm = criar()

        assertEquals(VezUiState.Confirmando("Ana"), vm.estado.value)
        assertEquals(emptySet<String>(), interno.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun confirmar_abre_o_passo_do_pin_sem_sinal_e_pular_entra_na_raspadinha_com_o_sinal_da_vez() {
        val vm = criar()

        vm.confirmar()

        assertTrue(vm.estado.value is VezUiState.CriandoPin)
        assertNull("nada foi guardado no passo do PIN", sinal())

        vm.pular()

        assertEquals(VezUiState.Raspadinha, vm.estado.value)
        assertEquals(VezEmAndamento("p1", jaTocou = false), sinal())
    }

    @Test
    fun toque_duplo_chama_uma_vez() {
        val vm = criar().also { it.irParaARaspadinha() }
        val antes = interno.chamadasDeAlterar

        vm.aoPrimeiroToque()
        vm.aoPrimeiroToque()

        assertEquals("RevelarAmigo uma única vez", 1, interno.chamadasDeAlterar - antes)
        assertEquals(VezUiState.Revelado(SENTINELA), vm.estado.value)
        assertEquals(setOf("p1"), interno.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun toque_duplo_enquanto_grava_tambem_chama_uma_vez() {
        val vm = criar().also { it.irParaARaspadinha() }
        val antes = interno.chamadasDeAlterar
        repositorio.porta = CompletableDeferred()

        vm.aoPrimeiroToque()
        vm.aoPrimeiroToque()
        assertEquals(VezUiState.Gravando, vm.estado.value)
        repositorio.porta!!.complete(Unit)

        assertEquals(1, interno.chamadasDeAlterar - antes)
        assertEquals(VezUiState.Revelado(SENTINELA), vm.estado.value)
    }

    @Test
    fun ate_a_resposta_o_estado_nao_tem_o_nome() {
        val vm = criar().also { it.irParaARaspadinha() }
        repositorio.porta = CompletableDeferred()

        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Gravando, vm.estado.value)
        assertFalse(vm.estado.value.toString().contains(SENTINELA))
        repositorio.porta!!.complete(Unit)
    }

    @Test
    fun ja_revelado_tardio_nao_apaga_o_nome_ja_mostrado() {
        val vm = criar().revelado()

        vm.aoReceber(ResultadoGrupo.Erro(ErroGrupo.JaRevelado))
        vm.aoReceber(ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar))

        assertEquals(VezUiState.Revelado(SENTINELA), vm.estado.value)
        assertEquals("nenhuma saída", emptyList<DestinoDaVez>(), saidas)
        assertNull("nenhum recado", avisos.jaRevelou.value)
    }

    @Test
    fun falha_ao_gravar_nunca_mostra_o_nome_e_tentar_de_novo_revela() {
        val vm = criar().also { it.irParaARaspadinha() }
        interno.falharAoGravar = true

        vm.aoPrimeiroToque()

        assertEquals(VezUiState.FalhaAoGravar, vm.estado.value)
        assertEquals("a pessoa segue pendente", emptySet<String>(), interno.completo("g1")!!.sorteio!!.revelados)

        interno.falharAoGravar = false
        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Revelado(SENTINELA), vm.estado.value)
    }

    @Test
    fun esconder_voltar_e_parar_removem_nome() {
        val acoes = mapOf<String, (VezViewModel) -> Unit>(
            "esconder" to { it.esconder() },
            "voltar" to { it.voltar() },
            "parar" to { it.aoParar() },
        )
        acoes.forEach { (nome, acao) ->
            saidas.clear()
            val vm = criar().revelado()

            acao(vm)

            // O nome já saiu do estado quando a chamada volta: nenhum quadro da saída o tem.
            assertEquals("$nome: sem nome", VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
            assertFalse("$nome: estado sem o nome", vm.estado.value.toString().contains(SENTINELA))
            assertEquals("$nome: volta à Passagem", listOf(DestinoDaVez.Passagem), saidas)
            interno.substituir(
                grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente)),
            )
        }
    }

    @Test
    fun esconder_e_voltar_apagam_o_sinal_e_parar_o_deixa_para_a_passagem_avisar() {
        criar().revelado().esconder()
        assertNull(sinal())

        interno.substituir(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente)))
        criar().revelado().voltar()
        assertNull(sinal())

        interno.substituir(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente)))
        criar().revelado().aoParar()
        assertEquals(VezEmAndamento("p1", jaTocou = true), sinal())
    }

    @Test
    fun voltar_antes_do_toque_sai_sem_revelar_e_a_pessoa_segue_pendente() {
        val vm = criar().also { it.irParaARaspadinha() }

        vm.voltar()

        assertEquals(VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertEquals(emptySet<String>(), interno.completo("g1")!!.sorteio!!.revelados)
        assertNull("sair sem revelar apaga o sinal", sinal())
    }

    @Test
    fun voltar_na_confirmacao_volta_a_passagem_e_nao_deixa_sinal() {
        val vm = criar()

        vm.voltar()

        assertEquals(VezUiState.Saindo(daRaspadinha = false), vm.estado.value)
        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertNull(sinal())
    }

    @Test
    fun parar_na_confirmacao_volta_a_passagem_sem_sinal_e_na_raspadinha_deixa_o_sinal() {
        criar().aoParar()
        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertNull("nada foi guardado na confirmação", sinal())

        saidas.clear()
        val vm = criar().also { it.irParaARaspadinha() }
        vm.aoParar()
        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertEquals(VezEmAndamento("p1", jaTocou = false), sinal())
        assertEquals(emptySet<String>(), interno.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun voltar_enquanto_grava_nao_faz_nada_e_parar_descarta_o_nome_que_chegar_depois() {
        val vm = criar().also { it.irParaARaspadinha() }
        repositorio.porta = CompletableDeferred()
        vm.aoPrimeiroToque()

        vm.voltar()
        assertEquals(VezUiState.Gravando, vm.estado.value)
        assertEquals(emptyList<DestinoDaVez>(), saidas)

        vm.aoParar()
        repositorio.porta!!.complete(Unit)

        assertEquals(VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
        assertEquals("o nome que chegou tarde não entra", listOf(DestinoDaVez.Passagem), saidas)
    }

    @Test
    fun a_ultima_pessoa_vai_ao_fim_e_as_outras_a_passagem() {
        interno.substituir(
            grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente, revelados = setOf("p2", "p3"))),
        )

        criar().revelado().esconder()

        assertEquals(listOf(DestinoDaVez.Fim), saidas)
    }

    @Test
    fun quem_ja_revelou_sai_na_hora_com_o_recado_e_sem_nome() {
        interno.substituir(
            grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente, revelados = setOf("p1"))),
        )

        val vm = criar()

        assertEquals(VezUiState.Saindo(daRaspadinha = false), vm.estado.value)
        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertEquals("p1", avisos.jaRevelou.value)
    }

    @Test
    fun pessoa_ou_grupo_inexistente_sai_para_a_passagem_sem_recado() {
        criar("ninguem")

        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertNull(avisos.jaRevelou.value)
    }

    @Test
    fun o_primeiro_toque_de_quem_ja_revelou_em_outra_janela_sai_com_o_recado() {
        val vm = criar().also { it.irParaARaspadinha() }
        // Outra janela revelou antes: a nossa recebe JaRevelado ao gravar.
        interno.substituir(
            grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente, revelados = setOf("p1"))),
        )

        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertEquals("p1", avisos.jaRevelou.value)
    }

    @Test
    fun on_cleared_limpa_o_nome() {
        val loja = ViewModelStore()
        val fabrica = viewModelFactory {
            initializer { VezViewModel("g1", "p1", casos(), escopoDaAplicacao) }
        }
        val vm = ViewModelProvider.create(loja, fabrica)[VezViewModel::class.java]
        vm.revelado()

        loja.clear()

        assertEquals(VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
    }

    @Test
    fun o_estado_nao_vaza_o_nome_no_toString() {
        val vm = criar().revelado()

        assertToStringRedigido(vm.estado.value, SENTINELA)
        assertToStringRedigido(listOf(vm.estado.value), SENTINELA)
        assertToStringRedigido(VezUiState.Revelado(SENTINELA), SENTINELA)
        assertToStringRedigido(VezUiState.Confirmando(SENTINELA), SENTINELA)
        assertNotNull(AmigoRevelado(SENTINELA))
    }

    @Test
    fun repetir_voltar_ou_parar_depois_de_sair_nao_manda_a_saida_de_novo() {
        val vm = criar().revelado()

        vm.esconder()
        vm.voltar()
        vm.aoParar()
        vm.esconder()

        assertEquals(1, saidas.size)
    }
}

/** A Passagem (tela 7): lista do modelo de leitura, aviso de interrupção, recado "já revelou" e destinos. */
@OptIn(ExperimentalCoroutinesApi::class)
class PassagemViewModelTest {
    private val gente = participantes("Ana", "Beto", "Carla Souza")
    private val repositorio = GrupoRepositoryFalso(
        listOf(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente))),
    )
    private val avisos = AvisosDaPassagem()

    @Before
    fun preparar() = usarMainImediato()

    @After
    fun soltar() = soltarMain()

    private fun criar() = PassagemViewModel(
        "g1",
        CasosDaPassagem(ObservarGrupo(repositorio), ObterPassagem(), DispensarAvisoDaVez(repositorio), avisos),
    )

    private fun semear(revelados: Set<String> = emptySet(), vez: VezEmAndamento? = null) = repositorio.substituir(
        grupoCompleto(
            participantes = gente,
            sorteio = sorteioDeTeste(gente, revelados = revelados).copy(vezEmAndamento = vez),
        ),
    )

    @Test
    fun mostra_a_passagem_do_grupo_na_primeira_vez() {
        val vm = criar()

        val estado = vm.estado.value
        assertFalse(estado.carregando)
        assertEquals(listOf("Ana", "Beto", "Carla Souza"), estado.passagem!!.pendentes.map { it.nome })
        assertTrue(estado.acenderLetreiro)
        assertNull(estado.destino)
    }

    @Test
    fun o_letreiro_acende_uma_vez_so() {
        val vm = criar()
        assertTrue(vm.estado.value.acenderLetreiro)

        vm.letreiroAceso()

        assertFalse(vm.estado.value.acenderLetreiro)
        semear(revelados = emptySet())
        assertFalse("não acende de novo ao voltar", vm.estado.value.acenderLetreiro)
    }

    @Test
    fun atualiza_quando_alguem_revela() {
        val vm = criar()

        semear(revelados = setOf("p2"))

        val passagem = vm.estado.value.passagem!!
        assertEquals(listOf("Ana", "Carla Souza"), passagem.pendentes.map { it.nome })
        assertEquals(listOf("Beto"), passagem.reveladas.map { it.nome })
        assertFalse(vm.estado.value.acenderLetreiro)
    }

    @Test
    fun com_todos_revelados_o_destino_e_o_fim() {
        val vm = criar()

        semear(revelados = setOf("p1", "p2", "p3"))

        assertEquals(DestinoDaPassagem.Fim, vm.estado.value.destino)
        vm.destinoAtendido()
        assertNull(vm.estado.value.destino)
    }

    @Test
    fun sem_grupo_o_destino_e_o_grupo() {
        val vm = PassagemViewModel(
            "nenhum",
            CasosDaPassagem(ObservarGrupo(repositorio), ObterPassagem(), DispensarAvisoDaVez(repositorio), avisos),
        )

        assertEquals(DestinoDaPassagem.Grupo, vm.estado.value.destino)
    }

    // --- TASK-019: o sorteio foi refeito com a Passagem velha aberta (RN10, T13) ---

    @Test
    fun grupo_refeito_manda_a_passagem_velha_para_o_grupo_sem_deixar_o_n_de_m_nem_o_nome() = runTest {
        semear(revelados = setOf("p1"), vez = VezEmAndamento("p3", jaTocou = false))
        val vm = criar()
        val velha = vm.estado.value.passagem!!
        vm.passagemMostrada(velha)
        assertEquals(1, velha.revelaram)

        RefazerSorteio(repositorio, RelogioFalso())("g1").valor()

        val estado = vm.estado.value
        assertEquals(DestinoDaPassagem.Grupo, estado.destino)
        assertNull("nada do sorteio velho fica no estado", estado.passagem)
        assertNull("a volta de uma vez não reexibe a passagem velha", vm.passagemExibida)
        assertNull(estado.recado)
        assertToStringRedigido(estado, "Ana", "Beto", "Carla Souza", "Família 2026")
    }

    @Test
    fun depois_de_sortear_de_novo_a_passagem_comeca_em_0_de_n_e_sem_aviso_da_vez_velha() = runTest {
        semear(revelados = setOf("p1", "p2"), vez = VezEmAndamento("p3", jaTocou = true))
        RefazerSorteio(repositorio, RelogioFalso())("g1").valor()
        SortearGrupo(repositorio, SorteadorFalso(), GeradorDeSeedFixo(seed = 42L), RelogioFalso())("g1").valor()

        val passagem = criar().estado.value.passagem!!

        assertEquals(0, passagem.revelaram)
        assertEquals(3, passagem.total)
        assertTrue(passagem.primeiraVez)
        assertEquals(listOf("Ana", "Beto", "Carla Souza"), passagem.pendentes.map { it.nome })
        assertNull("o sinal da vez interrompida morreu com o sorteio velho", passagem.interrupcao)
    }

    @Test
    fun o_aviso_de_interrupcao_vem_do_sinal_e_dispensar_apaga_o_sinal() = runTest {
        semear(revelados = setOf("p3"), vez = VezEmAndamento("p3", jaTocou = true))
        val vm = criar()

        assertEquals(AvisoDeInterrupcao("Carla Souza", jaTocou = true), vm.estado.value.passagem!!.interrupcao)

        vm.dispensarAviso()

        assertNull(vm.estado.value.passagem!!.interrupcao)
        assertNull(repositorio.completo("g1")!!.sorteio!!.vezEmAndamento)
    }

    @Test
    fun o_aviso_dispensado_nao_volta_mesmo_que_a_gravacao_falhe() {
        semear(vez = VezEmAndamento("p1", jaTocou = false))
        repositorio.falharAoGravar = true
        val vm = criar()

        vm.dispensarAviso()
        semear(revelados = emptySet(), vez = VezEmAndamento("p1", jaTocou = false))

        assertNull(vm.estado.value.passagem!!.interrupcao)
    }

    @Test
    fun o_recado_ja_revelou_aparece_uma_vez_com_o_nome_de_quem_ja_tinha_revelado() {
        semear(revelados = setOf("p3"))
        val vm = criar()

        avisos.avisarQueJaRevelou("p3")

        val recado = vm.estado.value.recado
        assertEquals("Carla Souza", recado!!.nome)

        vm.recadoMostrado(recado.serial)

        assertNull(vm.estado.value.recado)
        assertNull("o recado foi consumido", avisos.jaRevelou.value)
        assertNull(vm.estado.value.recado)
    }

    @Test
    fun recado_de_quem_nao_e_do_grupo_e_ignorado() {
        val vm = criar()

        avisos.avisarQueJaRevelou("de-outro-grupo")

        assertNull(vm.estado.value.recado)
    }

    @Test
    fun guarda_a_ultima_passagem_mostrada_para_a_volta_de_uma_vez() {
        val vm = criar()
        assertNull(vm.passagemExibida)

        val passagem = vm.estado.value.passagem!!
        vm.passagemMostrada(passagem)

        assertEquals(passagem, vm.passagemExibida)
    }

    @Test
    fun o_estado_tem_toString_redigido() {
        semear(revelados = setOf("p3"), vez = VezEmAndamento("p3", jaTocou = true))
        val vm = criar()
        avisos.avisarQueJaRevelou("p3")

        assertToStringRedigido(vm.estado.value, "Ana", "Beto", "Carla Souza", "Família 2026")
        assertEquals(PassagemUiState(), PassagemUiState())
    }
}

/** O Fim (tela 10): só o nome do grupo e quantas pessoas. */
@OptIn(ExperimentalCoroutinesApi::class)
class FimViewModelTest {
    private val gente = participantes("Ana", "Beto", "Carla Souza")
    private val repositorio = GrupoRepositoryFalso(
        listOf(
            grupoCompleto(
                participantes = gente,
                sorteio = sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3")),
            ),
        ),
    )

    @Before
    fun preparar() = usarMainImediato()

    @After
    fun soltar() = soltarMain()

    @Test
    fun mostra_o_nome_do_grupo_e_o_total() {
        val vm = FimViewModel("g1", ObservarGrupo(repositorio))

        val estado = vm.estado.value
        assertFalse(estado.carregando)
        assertEquals("Família 2026", estado.nomeDoGrupo)
        assertEquals(3, estado.total)
        assertFalse(estado.naoEncontrado)
    }

    @Test
    fun com_pelo_menos_um_pin_no_grupo_o_fim_lembra_que_da_para_rever() {
        assertFalse("sem PIN, sem nota", FimViewModel("g1", ObservarGrupo(repositorio)).estado.value.comPin)
        val comPin = GrupoRepositoryFalso(
            listOf(
                grupoCompleto(
                    participantes = gente,
                    sorteio = sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3")).copy(
                        credenciais = mapOf("p2" to HasherDePinFalso().credencialDe(PIN_SENTINELA)),
                    ),
                ),
            ),
        )

        assertTrue(FimViewModel("g1", ObservarGrupo(comPin)).estado.value.comPin)
    }

    @Test
    fun sem_troca_combinada_o_estado_nao_tem_troca() {
        val vm = FimViewModel("g1", ObservarGrupo(repositorio))

        assertNull(vm.estado.value.troca)
    }

    @Test
    fun leva_a_troca_do_grupo_e_so_ela() {
        val troca = Troca(LocalDate.of(2025, 12, 20), "Casa da vó", 5_000L)
        val comTroca = GrupoRepositoryFalso(
            listOf(
                grupoCompleto(
                    participantes = gente,
                    sorteio = sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3")),
                    troca = troca,
                ),
            ),
        )
        val vm = FimViewModel("g1", ObservarGrupo(comTroca))

        assertEquals(troca, vm.estado.value.troca)
        assertEquals("o resto do estado segue sendo só o nome e o total", 3, vm.estado.value.total)
    }

    @Test
    fun o_toString_do_estado_nao_leva_data_local_nem_valor() {
        val comTroca = GrupoRepositoryFalso(
            listOf(
                grupoCompleto(
                    participantes = gente,
                    sorteio = sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3")),
                    troca = Troca(LocalDate.of(2025, 12, 20), "Casa da vó", 5_000L),
                ),
            ),
        )
        val vm = FimViewModel("g1", ObservarGrupo(comTroca))

        assertToStringRedigido(vm.estado.value, "Casa da vó", "2025", "5000", "R$ 50")
    }

    @Test
    fun grupo_que_nao_existe_e_nao_encontrado() {
        val vm = FimViewModel("nenhum", ObservarGrupo(repositorio))

        assertTrue(vm.estado.value.naoEncontrado)
    }

    // --- TASK-019: o sorteio foi refeito com o Fim velho aberto (RN10, T13) ---

    @Test
    fun grupo_refeito_manda_o_fim_velho_para_o_grupo_sem_nome_total_nem_troca() = runTest {
        val troca = Troca(LocalDate.of(2025, 12, 20), "Casa da vó", 5_000L)
        val comTroca = GrupoRepositoryFalso(
            listOf(
                grupoCompleto(
                    participantes = gente,
                    sorteio = sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3")),
                    troca = troca,
                ),
            ),
        )
        val vm = FimViewModel("g1", ObservarGrupo(comTroca))
        assertEquals(3, vm.estado.value.total)
        assertFalse(vm.estado.value.sorteioRefeito)

        RefazerSorteio(comTroca, RelogioFalso())("g1").valor()

        val estado = vm.estado.value
        assertTrue(estado.sorteioRefeito)
        assertFalse(estado.carregando)
        assertFalse(estado.naoEncontrado)
        assertEquals("", estado.nomeDoGrupo)
        assertEquals(0, estado.total)
        assertNull(estado.troca)
    }

    @Test
    fun o_fim_de_um_grupo_que_ainda_nao_concluiu_tambem_e_rota_velha() {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        val parcial = GrupoRepositoryFalso(
            listOf(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente, revelados = setOf("p1")))),
        )

        assertTrue(FimViewModel("g1", ObservarGrupo(parcial)).estado.value.sorteioRefeito)
    }

    @Test
    fun o_estado_tem_toString_redigido() = runTest {
        val vm = FimViewModel("g1", ObservarGrupo(repositorio))

        assertToStringRedigido(vm.estado.value, "Família 2026")
    }
}
