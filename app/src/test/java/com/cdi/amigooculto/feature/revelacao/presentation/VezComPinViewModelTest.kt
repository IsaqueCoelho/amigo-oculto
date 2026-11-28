package com.cdi.amigooculto.feature.revelacao.presentation

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import com.cdi.amigooculto.feature.revelacao.domain.PrepararPin
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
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
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

private const val AMIGO = "Beto Souza"

/**
 * O passo "Crie um PIN" da vez (ADR-14, tela 8, T22, T24): o PIN em claro vive só no `TextFieldState` do ViewModel; a
 * credencial é derivada enquanto a raspadinha entra, aguardada e selada no 1º toque, e tudo isso some ao sair.
 */
@OptIn(ExperimentalCoroutinesApi::class)
class VezComPinViewModelTest {
    // Ana (p1) tirou Beto Souza (p2); Beto Souza tirou Carla (p3); Carla tirou Ana.
    private val gente = participantes("Ana", AMIGO, "Carla Souza")
    private val interno = GrupoRepositoryFalso(
        listOf(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente))),
    )
    private val hasher = HasherDePinFalso()
    private val avisos = AvisosDaPassagem()
    private val escopoDaAplicacao = CoroutineScope(SupervisorJob() + UnconfinedTestDispatcher())
    private val saidas = mutableListOf<DestinoDaVez>()

    @Before
    fun preparar() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun soltar() = Dispatchers.resetMain()

    private fun casos() = CasosDaVez(
        obterVez = ObterVez(interno),
        revelarAmigo = RevelarAmigo(interno, RelogioFalso()),
        iniciarVez = IniciarVez(interno),
        encerrarVez = EncerrarVez(interno),
        avisos = avisos,
        prepararPin = PrepararPin(hasher),
    )

    private fun criar(): VezViewModel {
        val vm = VezViewModel("g1", "p1", casos(), escopoDaAplicacao)
        CoroutineScope(UnconfinedTestDispatcher()).launch { vm.saidas.collect { saidas += it } }
        return vm
    }

    private fun credenciais() = interno.completo("g1")!!.sorteio!!.credenciais

    /** O campo do passo do PIN: só existe no estado `CriandoPin`. */
    private fun VezViewModel.campo(): TextFieldState = (estado.value as VezUiState.CriandoPin).pin

    private fun VezViewModel.noPassoDoPin(digitos: String = ""): TextFieldState {
        confirmar()
        return campo().also { it.setTextAndPlaceCursorAtEnd(digitos) }
    }

    @Test
    fun sou_eu_abre_o_passo_do_pin_com_o_campo_vazio_e_sem_nada_guardado() {
        val vm = criar()

        vm.confirmar()

        val passo = vm.estado.value as VezUiState.CriandoPin
        assertEquals("Ana", passo.nome)
        assertEquals("", passo.pin.text.toString())
        assertFalse(passo.mostrar)
        assertEquals(emptyMap<String, Any>(), credenciais())
        assertEquals(0, hasher.criacoes)
    }

    @Test
    fun mostrar_pin_so_troca_o_desenho_e_mantem_o_mesmo_campo() {
        val vm = criar()
        val campo = vm.noPassoDoPin("24")

        vm.mostrarPin(true)

        val passo = vm.estado.value as VezUiState.CriandoPin
        assertTrue(passo.mostrar)
        assertTrue("o campo é o mesmo", passo.pin === campo)
        assertEquals("24", campo.text.toString())
    }

    @Test
    fun pular_segue_sem_pin_e_revela_sem_credencial() {
        val vm = criar()
        val campo = vm.noPassoDoPin("24")

        vm.pular()
        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Revelado(AMIGO, comPin = false), vm.estado.value)
        assertEquals("", campo.text.toString())
        assertEquals(0, hasher.criacoes)
        assertEquals(emptyMap<String, Any>(), credenciais())
        assertEquals(setOf("p1"), interno.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun revelar_com_pin_deriva_a_credencial_e_so_sela_no_primeiro_toque_junto_do_revelou() {
        val vm = criar()
        vm.noPassoDoPin(PIN_SENTINELA)

        vm.revelarComPin()

        assertEquals(VezUiState.Raspadinha, vm.estado.value)
        assertEquals(1, hasher.criacoes)
        assertEquals("sem 1º toque nenhum PIN é guardado", emptyMap<String, Any>(), credenciais())

        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Revelado(AMIGO, comPin = true), vm.estado.value)
        assertEquals(mapOf("p1" to hasher.credencialDe(PIN_SENTINELA)), credenciais())
        assertEquals(setOf("p1"), interno.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun pin_em_claro_some_ao_derivar_credencial() {
        val vm = criar()
        val campo = vm.noPassoDoPin(PIN_SENTINELA)
        val hashPronto = CompletableDeferred<Unit>()
        hasher.aoCriar = { hashPronto.await() }

        vm.revelarComPin()

        assertEquals("o hash ainda corre: o campo ainda tem o texto", PIN_SENTINELA, campo.text.toString())
        hashPronto.complete(Unit)
        assertEquals("o hash terminou: o texto do campo foi limpo", "", campo.text.toString())
        assertFalse(vm.estado.value.toString().contains(PIN_SENTINELA))
    }

    @Test
    fun o_primeiro_toque_espera_o_hash_e_a_pelicula_fica_em_gravando_ate_ele_terminar() {
        val vm = criar()
        vm.noPassoDoPin(PIN_SENTINELA)
        val hashPronto = CompletableDeferred<Unit>()
        hasher.aoCriar = { hashPronto.await() }
        vm.revelarComPin()

        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Gravando, vm.estado.value)
        assertEquals("nada foi chamado antes do hash", emptyMap<String, Any>(), credenciais())
        hashPronto.complete(Unit)

        assertEquals(VezUiState.Revelado(AMIGO, comPin = true), vm.estado.value)
        assertEquals(1, credenciais().size)
    }

    @Test
    fun pin_facil_ou_incompleto_nao_revela_e_nem_chama_o_hash() {
        val vm = criar()
        listOf("", "24", "246", "1111", "1234", "1212").forEach { digitos ->
            val campo = vm.noPassoDoPin(digitos)
            vm.revelarComPin()
            assertTrue("$digitos: segue no passo do PIN", vm.estado.value is VezUiState.CriandoPin)
            assertEquals(digitos, campo.text.toString())
        }
        assertEquals(0, hasher.criacoes)
    }

    @Test
    fun falha_ao_gravar_mantem_a_credencial_e_tentar_de_novo_nao_deriva_de_novo_nem_usa_o_texto() {
        val vm = criar()
        val campo = vm.noPassoDoPin(PIN_SENTINELA)
        vm.revelarComPin()
        interno.falharAoGravar = true

        vm.aoPrimeiroToque()

        assertEquals(VezUiState.FalhaAoGravar, vm.estado.value)
        assertEquals("nenhum PIN foi guardado", emptyMap<String, Any>(), credenciais())
        assertEquals("o texto já foi limpo", "", campo.text.toString())

        interno.falharAoGravar = false
        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Revelado(AMIGO, comPin = true), vm.estado.value)
        assertEquals(1, hasher.criacoes)
        assertEquals(mapOf("p1" to hasher.credencialDe(PIN_SENTINELA)), credenciais())
    }

    @Test
    fun se_o_hash_falhar_o_primeiro_toque_vira_falha_ao_gravar_e_nunca_revela_sem_o_pin() {
        val vm = criar()
        vm.noPassoDoPin(PIN_SENTINELA)
        hasher.falhaAoCriar = IllegalStateException("sem provedor")
        vm.revelarComPin()

        vm.aoPrimeiroToque()

        assertEquals(VezUiState.FalhaAoGravar, vm.estado.value)
        assertEquals(emptySet<String>(), interno.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun se_o_hash_falhou_na_raspadinha_o_primeiro_toque_recomeca_a_derivacao_com_o_pin_ainda_no_campo() {
        val vm = criar()
        val campo = vm.noPassoDoPin(PIN_SENTINELA)
        hasher.falhaAoCriar = IllegalStateException("sem provedor")
        vm.revelarComPin()
        assertEquals("o hash falhou antes de limpar: o PIN segue no campo", PIN_SENTINELA, campo.text.toString())
        assertEquals(1, hasher.criacoes)

        // Um Deferred que falhou nunca é reaproveitado: com o hash de volta, o toque deriva de novo e sela.
        hasher.falhaAoCriar = null
        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Revelado(AMIGO, comPin = true), vm.estado.value)
        assertEquals(2, hasher.criacoes)
        assertEquals(mapOf("p1" to hasher.credencialDe(PIN_SENTINELA)), credenciais())
        assertEquals("o hash terminou: o texto foi limpo", "", campo.text.toString())
    }

    @Test
    fun enquanto_o_hash_seguir_falhando_tentar_de_novo_deriva_outra_vez_sem_revelar_sem_o_pin_e_depois_sela() {
        val vm = criar()
        val campo = vm.noPassoDoPin(PIN_SENTINELA)
        hasher.falhaAoCriar = IllegalStateException("sem provedor")
        vm.revelarComPin()

        vm.aoPrimeiroToque()
        assertEquals(VezUiState.FalhaAoGravar, vm.estado.value)
        vm.aoPrimeiroToque()

        assertEquals(VezUiState.FalhaAoGravar, vm.estado.value)
        assertEquals("cada toque recomeça a derivação", 3, hasher.criacoes)
        assertEquals("o PIN segue no campo para a próxima", PIN_SENTINELA, campo.text.toString())
        assertEquals(emptySet<String>(), interno.completo("g1")!!.sorteio!!.revelados)
        assertEquals(emptyMap<String, Any>(), credenciais())

        hasher.falhaAoCriar = null
        vm.aoPrimeiroToque()

        assertEquals(VezUiState.Revelado(AMIGO, comPin = true), vm.estado.value)
        assertEquals(mapOf("p1" to hasher.credencialDe(PIN_SENTINELA)), credenciais())
        assertEquals("", campo.text.toString())
    }

    @Test
    fun voltar_no_passo_do_pin_volta_a_identidade_com_o_pin_apagado_e_sem_sinal() {
        val vm = criar()
        val campo = vm.noPassoDoPin("24")

        vm.voltar()

        assertEquals(VezUiState.Confirmando("Ana"), vm.estado.value)
        assertEquals("", campo.text.toString())
        assertEquals(emptyList<DestinoDaVez>(), saidas)
        assertNull(interno.completo("g1")!!.sorteio!!.vezEmAndamento)
    }

    @Test
    fun parar_no_passo_do_pin_apaga_o_pin_volta_a_identidade_e_nao_gera_aviso() {
        val vm = criar()
        val campo = vm.noPassoDoPin("2468")

        vm.aoParar()

        assertEquals(VezUiState.Confirmando("Ana"), vm.estado.value)
        assertEquals("", campo.text.toString())
        assertEquals(emptyList<DestinoDaVez>(), saidas)
        assertNull("nada foi guardado: nenhum aviso", interno.completo("g1")!!.sorteio!!.vezEmAndamento)
    }

    @Test
    fun pin_apagado_ao_sair_da_raspadinha_antes_do_primeiro_toque_e_o_hash_e_cancelado() {
        listOf<(VezViewModel) -> Unit>({ it.voltar() }, { it.aoParar() }).forEach { sair ->
            val hashCancelado = CompletableDeferred<Unit>()
            hasher.aoCriar = {
                try {
                    awaitCancellation()
                } finally {
                    hashCancelado.complete(Unit)
                }
            }
            val vm = criar()
            val campo = vm.noPassoDoPin(PIN_SENTINELA)
            vm.revelarComPin()

            sair(vm)

            assertEquals(VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
            assertEquals("", campo.text.toString())
            assertTrue("o Deferred do hash foi cancelado", hashCancelado.isCompleted)
            assertEquals("sair antes do 1º toque não guarda PIN", emptyMap<String, Any>(), credenciais())
        }
    }

    @Test
    fun on_cleared_cancela_o_hash_e_limpa_o_campo() {
        val hashCancelado = CompletableDeferred<Unit>()
        hasher.aoCriar = {
            try {
                awaitCancellation()
            } finally {
                hashCancelado.complete(Unit)
            }
        }
        val loja = ViewModelStore()
        val fabrica = viewModelFactory { initializer { VezViewModel("g1", "p1", casos(), escopoDaAplicacao) } }
        val vm = ViewModelProvider.create(loja, fabrica)[VezViewModel::class.java]
        val campo = vm.noPassoDoPin(PIN_SENTINELA)
        vm.revelarComPin()

        loja.clear()

        assertEquals("", campo.text.toString())
        assertTrue("onCleared cancelou o Deferred", hashCancelado.isCompleted)
        assertEquals(VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
    }

    @Test
    fun o_estado_do_passo_do_pin_nao_vaza_o_pin_no_toString() {
        val vm = criar()
        vm.noPassoDoPin(PIN_SENTINELA)

        assertToStringRedigido(vm.estado.value, PIN_SENTINELA)
        assertToStringRedigido(listOf(vm.estado.value), PIN_SENTINELA)
    }

    @Test
    fun com_pin_o_item_fica_revelado_com_pin_e_depois_de_esconder_a_pessoa_sai() {
        val vm = criar()
        vm.noPassoDoPin(PIN_SENTINELA)
        vm.revelarComPin()
        vm.aoPrimeiroToque()

        vm.esconder()

        assertEquals(listOf(DestinoDaVez.Passagem), saidas)
        assertEquals(VezUiState.Saindo(daRaspadinha = true), vm.estado.value)
        assertEquals(setOf("p1"), interno.completo("g1")!!.sorteio!!.credenciais.keys)
    }
}
