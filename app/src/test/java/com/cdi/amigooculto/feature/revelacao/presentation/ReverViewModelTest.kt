package com.cdi.amigooculto.feature.revelacao.presentation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.revelacao.domain.ConsultarRever
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonico
import com.cdi.amigooculto.feature.revelacao.domain.ReverAmigo
import com.cdi.amigooculto.feature.revelacao.presentation.rever.AvisoDoRever
import com.cdi.amigooculto.feature.revelacao.presentation.rever.CasosDoRever
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverUiState
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.rever.SaidaDoRever
import com.cdi.amigooculto.testsupport.assertToStringRedigido
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestCoroutineScheduler
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val AMIGO = "Beto Souza"
private const val ERRADO = "1357"
private const val BASE_MS = 50_000L

/**
 * O Rever (ADR-14, tela 15; T22, T24, T25, T26): o nome só depois do acerto gravado, o erro contado antes do hash, o
 * bloqueio por relógio monotônico com contagem visual por `delay`, o PIN apagado ao sair e a saída sempre para a
 * origem.
 * O relógio dos testes anda junto com o tempo virtual: a contagem visual e o bloqueio do domínio leem o mesmo.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class ReverViewModelTest {
    // Ana (p1) tirou Beto Souza (p2) e tem PIN; Beto Souza (p2) não tem PIN; Carla (p3) tem PIN.
    private val gente = participantes("Ana", AMIGO, "Carla Souza")
    private val hasher = HasherDePinFalso()
    private val agenda = TestCoroutineScheduler()
    private val relogio = RelogioMonotonico { MarcaMonotonica(3, BASE_MS + agenda.currentTime) }
    private val interno = GrupoRepositoryFalso(listOf(grupoComPins()))
    private val saidas = mutableListOf<SaidaDoRever>()
    private val lojas = mutableListOf<ViewModelStore>()

    @Before
    fun preparar() = Dispatchers.setMain(StandardTestDispatcher(agenda))

    @After
    fun soltar() {
        lojas.forEach { it.clear() }
        Dispatchers.resetMain()
    }

    private fun grupoComPins(tentativas: Map<String, TentativasPin> = emptyMap(), sorteado: Boolean = true) =
        sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3")).let { selado ->
            grupoCompleto(
                participantes = gente,
                sorteio = if (sorteado) {
                    selado.copy(
                        credenciais = mapOf(
                            "p1" to hasher.credencialDe(PIN_SENTINELA),
                            "p3" to hasher.credencialDe(ERRADO),
                        ),
                        tentativas = tentativas,
                    )
                } else {
                    null
                },
            )
        }

    private fun criar(participanteId: String = "p1"): ReverViewModel {
        val loja = ViewModelStore().also { lojas += it }
        val fabrica = viewModelFactory {
            initializer {
                ReverViewModel(
                    grupoId = "g1",
                    participanteId = participanteId,
                    casos = CasosDoRever(
                        observarGrupo = ObservarGrupo(interno),
                        consultarRever = ConsultarRever(interno, relogio),
                        reverAmigo = ReverAmigo(interno, hasher, relogio),
                        relogio = relogio,
                    ),
                )
            }
        }
        val vm = ViewModelProvider.create(loja, fabrica)[ReverViewModel::class]
        CoroutineScope(UnconfinedTestDispatcher(agenda)).launch { vm.saidas.collect { saidas += it } }
        andar()
        return vm
    }

    private fun andar(ms: Long = 0L) {
        if (ms > 0) agenda.advanceTimeBy(ms)
        agenda.runCurrent()
    }

    private fun erros(id: String = "p1") = interno.completo("g1")!!.sorteio!!.tentativas[id]?.erros ?: 0

    private fun ReverViewModel.digitando(): ReverUiState.DigitandoPin = estado.value as ReverUiState.DigitandoPin

    private fun ReverViewModel.digitar(digitos: String): TextFieldState {
        val campo = digitando().pin
        campo.setTextAndPlaceCursorAtEnd(digitos)
        conferir()
        andar()
        return campo
    }

    @Test
    fun abre_digitando_com_o_campo_vazio_o_nome_de_quem_reve_e_nada_contado() {
        val vm = criar()

        val estado = vm.digitando()
        assertEquals("Ana", estado.nome)
        assertEquals("", estado.pin.text.toString())
        assertEquals(AvisoDoRever.Nenhum, estado.aviso)
        assertEquals(0, erros())
        assertEquals(0, hasher.conferencias)
        assertTrue(saidas.isEmpty())
    }

    @Test
    fun conferir_com_menos_de_4_numeros_nao_faz_nada_e_nao_conta() {
        val vm = criar()
        vm.digitando().pin.setTextAndPlaceCursorAtEnd("246")

        vm.conferir()
        andar()

        assertTrue(vm.estado.value is ReverUiState.DigitandoPin)
        assertEquals(0, erros())
        assertEquals(0, hasher.conferencias)
    }

    @Test
    fun pin_certo_mostra_o_nome_so_depois_de_gravar_limpa_o_campo_e_nao_mexe_em_n_de_m() {
        val vm = criar()
        val antes = interno.completo("g1")!!
        val campo = vm.digitando().pin

        // O nome só chega depois da conferência e da gravação: com o hash suspenso, só `Verificando`.
        val liberar = CompletableDeferred<Unit>()
        hasher.aoConferir = { liberar.await() }
        campo.setTextAndPlaceCursorAtEnd(PIN_SENTINELA)
        vm.conferir()
        andar()
        assertTrue(vm.estado.value is ReverUiState.Verificando)
        assertEquals("o erro já está contado antes do hash", 1, erros())

        liberar.complete(Unit)
        andar()

        val revisto = vm.estado.value as ReverUiState.Revisto
        assertEquals(AMIGO, revisto.amigo)
        assertEquals("o PIN em claro some ao conferir", "", campo.text.toString())
        assertEquals("acerto zera", 0, erros())
        val depois = interno.completo("g1")!!
        assertEquals(antes.sorteio!!.revelados, depois.sorteio!!.revelados)
        assertEquals(antes.atualizadoEm, depois.atualizadoEm)
    }

    @Test
    fun pin_errado_diz_faltam_2_e_depois_falta_1_limpa_o_campo_e_treme() {
        val vm = criar()

        val campo = vm.digitar(ERRADO)

        val primeiro = vm.digitando()
        assertEquals(AvisoDoRever.Errado(2), primeiro.aviso)
        assertEquals("", campo.text.toString())
        assertEquals(1, erros())

        vm.digitar("9753")
        val segundo = vm.digitando()
        assertEquals(AvisoDoRever.Errado(1), segundo.aviso)
        assertTrue("o tremor sobe a cada erro", segundo.tremor > primeiro.tremor)
        assertEquals(2, erros())
    }

    @Test
    fun mensagem_de_pin_errado_igual_para_qualquer_pin() {
        // O PIN de outra pessoa do grupo, um quase certo e um qualquer: a resposta é a mesma, sem pista de proximidade.
        val respostas = listOf(ERRADO, "2469", "8642").map { digitado ->
            interno.substituir(grupoComPins())
            val vm = criar()
            val campo = vm.digitar(digitado)
            val estado = vm.digitando()
            assertEquals("o campo limpa a cada erro", "", campo.text.toString())
            estado.aviso to estado.tremor
        }

        assertEquals(setOf(AvisoDoRever.Errado(2) to 1), respostas.toSet())
    }

    @Test
    fun o_terceiro_erro_bloqueia_30s_com_contagem_a_cada_segundo_e_depois_pode_tentar_de_novo() {
        val vm = criar()
        vm.digitar(ERRADO)
        vm.digitar("9753")

        vm.digitar("8642")

        val bloqueado = vm.estado.value as ReverUiState.Bloqueado
        assertEquals(30_000L, bloqueado.restanteMs)
        assertEquals("", bloqueado.pin.text.toString())
        andar(1_000L)
        assertEquals(29_000L, (vm.estado.value as ReverUiState.Bloqueado).restanteMs)
        andar(14_000L)
        assertEquals(15_000L, (vm.estado.value as ReverUiState.Bloqueado).restanteMs)
        andar(15_000L)
        val livre = vm.digitando()
        assertEquals(AvisoDoRever.PodeTentarDeNovo, livre.aviso)
        assertEquals("o erro continua contado até um acerto", 3, erros())
    }

    @Test
    fun abrir_durante_o_bloqueio_ja_entra_bloqueado_com_o_tempo_que_o_dominio_calculou() {
        val bloqueio = TentativasPin(3, MarcaMonotonica(3, BASE_MS - 10_000L))
        interno.substituir(grupoComPins(tentativas = mapOf("p1" to bloqueio)))

        val vm = criar()

        val bloqueado = vm.estado.value as ReverUiState.Bloqueado
        assertEquals(20_000L, bloqueado.restanteMs)
        assertEquals("Ana", bloqueado.nome)
        assertEquals(0, hasher.conferencias)
        assertEquals("abrir não conta tentativa", 3, erros())
    }

    @Test
    fun pin_certo_durante_o_bloqueio_nao_confere_e_a_espera_acaba_sem_o_relogio_de_parede() {
        interno.substituir(grupoComPins(tentativas = mapOf("p1" to TentativasPin(3, MarcaMonotonica(3, BASE_MS)))))
        val vm = criar()

        vm.conferir()
        andar(30_000L)

        assertEquals(0, hasher.conferencias)
        assertEquals(AvisoDoRever.PodeTentarDeNovo, vm.digitando().aviso)
    }

    @Test
    fun rever_de_id_sem_pin_sai_para_a_origem_sem_campo_e_sem_contar_tentativa() {
        val vm = criar("p2")

        assertEquals(ReverUiState.Saindo, vm.estado.value)
        assertEquals(listOf(SaidaDoRever.OrigemComRecado), saidas)
        assertEquals(0, erros("p2"))
        assertEquals(0, hasher.conferencias)
    }

    @Test
    fun rever_apos_refazer_sai_com_o_recado_dos_pins_sem_campo() {
        interno.substituir(grupoComPins(sorteado = false))

        val vm = criar()

        assertEquals(ReverUiState.Saindo, vm.estado.value)
        assertEquals(listOf(SaidaDoRever.OrigemComRecado), saidas)
        assertEquals(0, hasher.conferencias)
    }

    @Test
    fun falha_ao_gravar_diz_que_nao_deu_para_conferir_sem_nome_e_com_o_campo_limpo() {
        val vm = criar()
        val campo = vm.digitando().pin
        interno.falharAoGravar = true

        campo.setTextAndPlaceCursorAtEnd(PIN_SENTINELA)
        vm.conferir()
        andar()

        val estado = vm.digitando()
        assertEquals(AvisoDoRever.FalhaAoConferir, estado.aviso)
        assertEquals("", campo.text.toString())
        assertEquals(0, hasher.conferencias)
    }

    @Test
    fun voltar_com_o_pin_digitado_apaga_o_campo_e_volta_a_origem_sem_recado() {
        val vm = criar()
        val campo = vm.digitando().pin
        campo.setTextAndPlaceCursorAtEnd("24")

        vm.voltar()
        andar()

        assertEquals("", campo.text.toString())
        assertEquals(ReverUiState.Saindo, vm.estado.value)
        assertEquals(listOf(SaidaDoRever.Origem), saidas)
        assertEquals(0, erros())
    }

    @Test
    fun esconder_voltar_e_on_stop_depois_de_rever_tiram_o_nome_e_voltam_a_origem_uma_vez() {
        listOf<(ReverViewModel) -> Unit>({ it.voltar() }, { it.aoParar() }).forEach { sair ->
            saidas.clear()
            interno.substituir(grupoComPins())
            val vm = criar()
            vm.digitar(PIN_SENTINELA)
            assertTrue(vm.estado.value is ReverUiState.Revisto)

            sair(vm)
            // Sem esperar nada: o nome já saiu do estado no mesmo quadro da chamada.
            assertEquals(ReverUiState.Saindo, vm.estado.value)
            sair(vm)
            andar()

            assertEquals(listOf(SaidaDoRever.Origem), saidas)
        }
    }

    @Test
    fun limpar_o_view_model_no_meio_do_hash_apaga_o_pin_cancela_a_conferencia_e_mantem_o_erro_contado() {
        val vm = criar()
        val campo = vm.digitando().pin
        hasher.aoConferir = { CompletableDeferred<Unit>().await() }
        campo.setTextAndPlaceCursorAtEnd(PIN_SENTINELA)
        vm.conferir()
        andar()
        assertTrue(vm.estado.value is ReverUiState.Verificando)

        lojas.forEach { it.clear() }
        andar()

        assertEquals("", campo.text.toString())
        assertEquals(ReverUiState.Saindo, vm.estado.value)
        assertEquals("matar no meio do hash conta como erro", 1, erros())
    }

    @Test
    fun esqueci_o_pin_abre_e_fecha_o_dialogo_sem_contar_tentativa_e_nao_abre_conferindo() {
        val vm = criar()

        vm.esqueci()
        assertTrue(vm.esqueceu.value)
        vm.fecharEsqueci()
        assertFalse(vm.esqueceu.value)

        hasher.aoConferir = { CompletableDeferred<Unit>().await() }
        vm.digitando().pin.setTextAndPlaceCursorAtEnd(PIN_SENTINELA)
        vm.conferir()
        andar()
        vm.esqueci()
        assertFalse("com o campo conferindo o 'Esqueci o PIN' fica desabilitado", vm.esqueceu.value)
        assertEquals(1, erros())
    }

    @Test
    fun o_estado_nunca_diz_o_pin_nem_o_nome_no_to_string() {
        val vm = criar()
        vm.digitando().pin.setTextAndPlaceCursorAtEnd(PIN_SENTINELA)
        assertToStringRedigido(vm.estado.value, PIN_SENTINELA)
        vm.conferir()
        andar()
        val revisto = vm.estado.value as ReverUiState.Revisto
        assertToStringRedigido(revisto, AMIGO, PIN_SENTINELA)
    }
}
