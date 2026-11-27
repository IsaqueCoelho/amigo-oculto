package com.cdi.amigooculto.ui

import com.cdi.amigooculto.domain.DetalhesTroca
import com.cdi.amigooculto.domain.ErroEdicao
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.ProtetorPin
import com.cdi.amigooculto.domain.RealizarSorteio
import com.cdi.amigooculto.domain.RegistrarRevelacao
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.RestricaoExibida
import com.cdi.amigooculto.domain.Revelacao
import com.cdi.amigooculto.domain.SituacaoRevelacao
import com.cdi.amigooculto.domain.Sorteio
import com.cdi.amigooculto.domain.SorteadorProvider
import com.cdi.amigooculto.testutil.FakeGrupoRepositorio
import com.cdi.amigooculto.testutil.INSTANTE_TESTE
import com.cdi.amigooculto.testutil.MainDispatcherRule
import com.cdi.amigooculto.testutil.RelogioTeste
import com.cdi.amigooculto.ui.edicao.DialogoRestricao
import com.cdi.amigooculto.ui.edicao.EditarGrupoViewModel
import com.cdi.amigooculto.ui.edicao.ErroNomeGrupo
import com.cdi.amigooculto.ui.grupo.AvisoGrupo
import com.cdi.amigooculto.ui.grupo.GrupoUiState
import com.cdi.amigooculto.ui.grupo.GrupoViewModel
import com.cdi.amigooculto.ui.lista.ListaGruposUiState
import com.cdi.amigooculto.ui.lista.ListaGruposViewModel
import com.cdi.amigooculto.ui.lista.SituacaoGrupo
import com.cdi.amigooculto.ui.revelacao.AvisoRevelacao
import com.cdi.amigooculto.ui.revelacao.ErroPin
import com.cdi.amigooculto.ui.revelacao.MotivoIndisponivel
import com.cdi.amigooculto.ui.revelacao.RevelacaoUiState
import com.cdi.amigooculto.ui.revelacao.RevelacaoViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

private val PESSOAS = listOf(Participante("a", "Ana"), Participante("b", "Bia"), Participante("c", "Caio"))
private val PARES = mapOf("a" to "b", "b" to "c", "c" to "a")
private val GRUPO = Grupo("g", "Família", INSTANTE_TESTE, participantes = PESSOAS)
private val SORTEADO = GRUPO.copy(sorteio = Sorteio(PARES, INSTANTE_TESTE))

class ListaGruposViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    @Test
    fun `lista vazia e grupos com situacao`() {
        val repo = FakeGrupoRepositorio()
        val vm = ListaGruposViewModel(repo)
        assertEquals(ListaGruposUiState.Pronto(emptyList()), vm.estado.value)

        repo.grupos.value = listOf(
            GRUPO,
            SORTEADO.copy(id = "s", criadoEm = INSTANTE_TESTE.plusSeconds(1), sorteio = SORTEADO.sorteio!!.comRevelacao("a", INSTANTE_TESTE)),
        )
        val pronto = vm.estado.value as ListaGruposUiState.Pronto
        assertEquals(listOf("s", "g"), pronto.grupos.map { it.id })
        assertEquals(SituacaoGrupo.Sorteado(vistos = 1, total = 3), pronto.grupos[0].situacao)
        assertEquals(SituacaoGrupo.Rascunho, pronto.grupos[1].situacao)
    }

    @Test
    fun `erro de leitura e tentar de novo`() {
        val repo = FakeGrupoRepositorio(GRUPO).apply { falharLeitura = true }
        val vm = ListaGruposViewModel(repo)
        assertEquals(ListaGruposUiState.Erro, vm.estado.value)
        repo.falharLeitura = false
        vm.tentarDeNovo()
        assertEquals(1, (vm.estado.value as ListaGruposUiState.Pronto).grupos.size)
    }
}

class GrupoViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private fun vm(repo: FakeGrupoRepositorio) =
        GrupoViewModel("g", repo, RealizarSorteio(repo, SorteadorProvider.criar(), RelogioTeste()) { 7L })

    @Test
    fun `mostra detalhes sem expor pares`() {
        val repo = FakeGrupoRepositorio(SORTEADO.copy(restricoes = listOf(Restricao("a", "b"), Restricao("b", "a"))))
        val estado = vm(repo).estado.value as GrupoUiState.Pronto
        assertTrue(estado.grupo.sorteado)
        assertEquals(listOf("Ana", "Bia", "Caio"), estado.grupo.participantes.map { it.nome })
        assertEquals(1, estado.grupo.restricoes.size)
        assertTrue(estado.grupo.restricoes[0].mutua)
    }

    @Test
    fun `sortear com sucesso avisa e atualiza`() {
        val repo = FakeGrupoRepositorio(GRUPO)
        val vm = vm(repo)
        vm.sortear()
        val estado = vm.estado.value as GrupoUiState.Pronto
        assertEquals(AvisoGrupo.SORTEIO_FEITO, estado.aviso)
        assertTrue(estado.grupo.sorteado)
        assertNotNull(repo.grupo("g")!!.sorteio)
        vm.avisoExibido()
        assertNull((vm.estado.value as GrupoUiState.Pronto).aviso)
    }

    @Test
    fun `sorteio impossivel mostra o motivo`() {
        val repo = FakeGrupoRepositorio(GRUPO.copy(restricoes = listOf(Restricao("a", "b"), Restricao("b", "a"))))
        val vm = vm(repo)
        vm.sortear()
        val estado = vm.estado.value as GrupoUiState.Pronto
        assertTrue(estado.falhaSorteio!!.startsWith("Não dá para sortear"))
        assertFalse(estado.grupo.sorteado)
        vm.fecharFalha()
        assertNull((vm.estado.value as GrupoUiState.Pronto).falhaSorteio)
    }

    @Test
    fun `erro ao gravar sorteio avisa`() {
        val repo = FakeGrupoRepositorio(GRUPO)
        val vm = vm(repo)
        repo.falharEscrita = true
        vm.sortear()
        assertEquals(AvisoGrupo.ERRO_SALVAR, (vm.estado.value as GrupoUiState.Pronto).aviso)
    }

    @Test
    fun `excluir leva ao estado excluido`() {
        val repo = FakeGrupoRepositorio(GRUPO)
        val vm = vm(repo)
        vm.excluir()
        assertEquals(GrupoUiState.Excluido, vm.estado.value)
        assertNull(repo.grupo("g"))
    }

    @Test
    fun `grupo inexistente e erro de leitura`() {
        assertEquals(GrupoUiState.NaoEncontrado, vm(FakeGrupoRepositorio()).estado.value)
        val falho = FakeGrupoRepositorio(GRUPO).apply { falharLeitura = true }
        assertEquals(GrupoUiState.ErroLeitura, vm(falho).estado.value)
    }
}

class EditarGrupoViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private var contador = 0
    private fun novoVm(repo: FakeGrupoRepositorio, id: String? = null) =
        EditarGrupoViewModel(id, repo, RelogioTeste()) { "id${contador++}" }

    private fun EditarGrupoViewModel.adicionar(vararg nomes: String) = nomes.forEach {
        alterarNovoParticipante(it)
        assertTrue(adicionarParticipante())
    }

    @Test
    fun `cria grupo completo`() {
        val repo = FakeGrupoRepositorio()
        val vm = novoVm(repo)
        vm.alterarNome("  Firma ")
        vm.alterarData(LocalDate.of(2026, 12, 19))
        vm.alterarHora(LocalTime.of(19, 0))
        vm.alterarLocal("Quiosque da praia")
        vm.alterarValor("R$ 80,00")
        vm.adicionar("Ana", "Bia", "Caio")
        vm.abrirRestricao()
        vm.alterarRestricao(DialogoRestricao(quem = "id0", naoPodeTirar = "id1", nosDoisSentidos = true))
        vm.confirmarRestricao()
        assertNull(vm.estado.value.dialogoRestricao)
        vm.salvar()

        val salvoId = vm.estado.value.salvoId!!
        val salvo = repo.grupo(salvoId)!!
        assertEquals("Firma", salvo.nome)
        assertEquals(DetalhesTroca(LocalDate.of(2026, 12, 19), LocalTime.of(19, 0), "Quiosque da praia", 8000), salvo.detalhes)
        assertEquals(listOf("Ana", "Bia", "Caio"), salvo.participantes.map { it.nome })
        assertEquals(setOf(Restricao("id0", "id1"), Restricao("id1", "id0")), salvo.restricoes.toSet())
        assertEquals(INSTANTE_TESTE, salvo.criadoEm)
    }

    @Test
    fun `valida nome do grupo e valor`() {
        val repo = FakeGrupoRepositorio()
        val vm = novoVm(repo)
        vm.alterarValor("12,345")
        vm.salvar()
        assertEquals(ErroNomeGrupo.OBRIGATORIO, vm.estado.value.erroNome)
        assertTrue(vm.estado.value.erroValor)
        assertTrue(repo.grupos.value.isEmpty())
    }

    @Test
    fun `nome repetido e mostrado no campo`() {
        val vm = novoVm(FakeGrupoRepositorio())
        vm.adicionar("Ana")
        vm.alterarNovoParticipante("ANA")
        assertFalse(vm.adicionarParticipante())
        assertEquals(ErroEdicao.NOME_REPETIDO, vm.estado.value.erroNovoParticipante)
        assertEquals(1, vm.estado.value.participantes.size)
    }

    @Test
    fun `nome digitado e nao adicionado entra ao salvar`() {
        val repo = FakeGrupoRepositorio()
        val vm = novoVm(repo)
        vm.alterarNome("Família")
        vm.alterarNovoParticipante("Ana")
        vm.salvar()
        assertEquals(listOf("Ana"), repo.grupo(vm.estado.value.salvoId!!)!!.participantes.map { it.nome })
    }

    @Test
    fun `renomear participante`() {
        val vm = novoVm(FakeGrupoRepositorio())
        vm.adicionar("Ana", "Bia")
        vm.abrirRenomear("id0")
        vm.alterarTextoRenomear("bia")
        vm.confirmarRenomear()
        assertEquals(ErroEdicao.NOME_REPETIDO, vm.estado.value.dialogoRenomear?.erro)
        vm.alterarTextoRenomear("Ana Paula")
        vm.confirmarRenomear()
        assertNull(vm.estado.value.dialogoRenomear)
        assertEquals("Ana Paula", vm.estado.value.nomeDe("id0"))
    }

    @Test
    fun `restricao repetida mostra erro no dialogo`() {
        val vm = novoVm(FakeGrupoRepositorio())
        vm.adicionar("Ana", "Bia", "Caio")
        repeat(2) {
            vm.abrirRestricao()
            vm.alterarRestricao(DialogoRestricao("id0", "id1", nosDoisSentidos = false))
            vm.confirmarRestricao()
        }
        assertEquals(ErroEdicao.RESTRICAO_REPETIDA, vm.estado.value.dialogoRestricao?.erro)
        vm.fecharRestricao()
        vm.removerRestricao(RestricaoExibida("id0", "id1", mutua = false))
        assertTrue(vm.estado.value.restricoes.isEmpty())
    }

    @Test
    fun `edicao que muda participantes pede confirmacao e apaga sorteio`() {
        val repo = FakeGrupoRepositorio(SORTEADO)
        val vm = novoVm(repo, "g")
        assertEquals("Família", vm.estado.value.nome)
        vm.removerParticipante("c")
        vm.salvar()
        assertTrue(vm.estado.value.confirmarApagarSorteio)
        assertNotNull("ainda não salvou", repo.grupo("g")!!.sorteio)
        vm.confirmarApagarSorteio()
        assertEquals("g", vm.estado.value.salvoId)
        assertNull(repo.grupo("g")!!.sorteio)
        assertEquals(2, repo.grupo("g")!!.participantes.size)
    }

    @Test
    fun `edicao so de detalhes mantem sorteio sem perguntar`() {
        val repo = FakeGrupoRepositorio(SORTEADO)
        val vm = novoVm(repo, "g")
        vm.alterarLocal("Clube")
        vm.salvar()
        assertFalse(vm.estado.value.confirmarApagarSorteio)
        assertEquals(SORTEADO.sorteio, repo.grupo("g")!!.sorteio)
        assertEquals("Clube", repo.grupo("g")!!.detalhes.local)
    }

    @Test
    fun `voltar sem alteracoes sai, com alteracoes pergunta`() {
        val vm = novoVm(FakeGrupoRepositorio(SORTEADO), "g")
        vm.voltar()
        assertTrue(vm.estado.value.saiu)

        val outro = novoVm(FakeGrupoRepositorio(SORTEADO), "g")
        outro.alterarNome("Outro nome")
        outro.voltar()
        assertTrue(outro.estado.value.confirmarDescarte)
        assertFalse(outro.estado.value.saiu)
        outro.descartar()
        assertTrue(outro.estado.value.saiu)
    }

    @Test
    fun `erro ao salvar e grupo inexistente`() {
        val repo = FakeGrupoRepositorio().apply { falharEscrita = true }
        val vm = novoVm(repo)
        vm.alterarNome("Família")
        vm.salvar()
        assertTrue(vm.estado.value.erroSalvar)
        assertFalse(vm.estado.value.salvando)

        assertTrue(novoVm(FakeGrupoRepositorio(), "nao-existe").estado.value.indisponivel)
    }

    @Test
    fun `limpar a data limpa a hora`() {
        val vm = novoVm(FakeGrupoRepositorio())
        vm.alterarData(LocalDate.of(2026, 12, 24))
        vm.alterarHora(LocalTime.NOON)
        vm.alterarData(null)
        assertNull(vm.estado.value.hora)
    }
}

class RevelacaoViewModelTest {
    @get:Rule
    val main = MainDispatcherRule()

    private val relogio = RelogioTeste()

    private fun vm(repo: FakeGrupoRepositorio) = RevelacaoViewModel("g", repo, RegistrarRevelacao(repo, relogio), relogio)

    @Test
    fun `fluxo completo da primeira revelacao com pin`() {
        val repo = FakeGrupoRepositorio(SORTEADO)
        val vm = vm(repo)
        val escolha = vm.estado.value as RevelacaoUiState.Escolha
        assertEquals(3, escolha.pessoas.size)
        assertEquals(0, escolha.vistos)

        vm.escolher("a")
        assertEquals("Ana", (vm.estado.value as RevelacaoUiState.Confirmacao).pessoa.nome)
        vm.confirmarIdentidade()
        val raspadinha = vm.estado.value as RevelacaoUiState.Raspadinha
        assertEquals("Bia", raspadinha.tirado)
        assertFalse(raspadinha.revelado)
        assertEquals("já marcado como visto", SituacaoRevelacao.VIU_SEM_PIN, repo.grupo("g")!!.sorteio!!.situacao("a"))

        vm.revelar()
        vm.abrirCriacaoPin()
        vm.alterarCriacaoPin("1234", "1235")
        vm.salvarPin()
        assertEquals(ErroPin.NAO_CONFERE, (vm.estado.value as RevelacaoUiState.Raspadinha).criacaoPin?.erro)
        vm.alterarCriacaoPin("1234", "1234")
        vm.salvarPin()
        val comPin = vm.estado.value as RevelacaoUiState.Raspadinha
        assertNull(comPin.criacaoPin)
        assertEquals(AvisoRevelacao.PIN_SALVO, comPin.aviso)
        assertTrue(comPin.temPin)

        vm.esconder()
        val depois = vm.estado.value as RevelacaoUiState.Escolha
        assertEquals(1, depois.vistos)
    }

    @Test
    fun `nenhum estado antes da raspadinha contem o nome sorteado`() {
        // Ana tirou Bia. Até a raspadinha, "Bia" só pode aparecer como pessoa da lista, nunca como resultado.
        val pin = ProtetorPin.proteger("1111")
        val sorteio = SORTEADO.sorteio!!.copy(revelacoes = mapOf("c" to Revelacao(INSTANTE_TESTE, pin)))
        val vm = vm(FakeGrupoRepositorio(SORTEADO.copy(sorteio = sorteio)))
        vm.escolher("a")
        assertFalse(vm.estado.value.toString().contains("Bia"))
        vm.esconder()
        vm.escolher("c")
        vm.confirmarIdentidade()
        assertTrue(vm.estado.value is RevelacaoUiState.PedirPin)
        assertFalse("Caio tirou Ana", vm.estado.value.toString().contains("Ana"))
    }

    @Test
    fun `bloqueio de pin sobrevive a sair e voltar da tela`() {
        val pin = ProtetorPin.proteger("2468")
        val sorteio = SORTEADO.sorteio!!.copy(revelacoes = mapOf("a" to Revelacao(INSTANTE_TESTE, pin)))
        val repo = FakeGrupoRepositorio(SORTEADO.copy(sorteio = sorteio))
        val compartilhado = mutableMapOf<String, com.cdi.amigooculto.domain.ControleTentativas>()
        fun novaTela() = RevelacaoViewModel("g", repo, RegistrarRevelacao(repo, relogio), relogio, compartilhado)
        val primeira = novaTela()
        primeira.escolher("a")
        primeira.confirmarIdentidade()
        repeat(5) {
            primeira.alterarPin("0000")
            primeira.verificarPin()
        }
        val segunda = novaTela()
        segunda.escolher("a")
        segunda.confirmarIdentidade()
        segunda.alterarPin("2468")
        segunda.verificarPin()
        assertEquals(ErroPin.BLOQUEADO, (segunda.estado.value as RevelacaoUiState.PedirPin).erro)
    }

    @Test
    fun `quem ja viu sem pin fica bloqueado`() {
        val repo = FakeGrupoRepositorio(SORTEADO.copy(sorteio = SORTEADO.sorteio!!.comRevelacao("a", INSTANTE_TESTE)))
        val vm = vm(repo)
        vm.escolher("a")
        vm.confirmarIdentidade()
        assertEquals("Ana", (vm.estado.value as RevelacaoUiState.JaViu).pessoa.nome)
    }

    @Test
    fun `rever com pin certo, errado e bloqueio`() {
        val pin = ProtetorPin.proteger("2468")
        val sorteio = SORTEADO.sorteio!!.copy(revelacoes = mapOf("a" to Revelacao(INSTANTE_TESTE, pin)))
        val vm = vm(FakeGrupoRepositorio(SORTEADO.copy(sorteio = sorteio)))
        vm.escolher("a")
        vm.confirmarIdentidade()
        assertTrue(vm.estado.value is RevelacaoUiState.PedirPin)

        vm.alterarPin("12")
        vm.verificarPin()
        assertEquals(ErroPin.INCOMPLETO, (vm.estado.value as RevelacaoUiState.PedirPin).erro)

        repeat(4) {
            vm.alterarPin("0000")
            vm.verificarPin()
        }
        val quaseBloqueado = vm.estado.value as RevelacaoUiState.PedirPin
        assertEquals(ErroPin.INCORRETO, quaseBloqueado.erro)
        assertEquals(1, quaseBloqueado.tentativasRestantes)

        vm.alterarPin("0000")
        vm.verificarPin()
        val bloqueado = vm.estado.value as RevelacaoUiState.PedirPin
        assertEquals(ErroPin.BLOQUEADO, bloqueado.erro)
        assertEquals(30, bloqueado.segundosBloqueio)

        vm.alterarPin("2468")
        vm.verificarPin()
        assertEquals("nem o PIN certo passa durante o bloqueio", ErroPin.BLOQUEADO, (vm.estado.value as RevelacaoUiState.PedirPin).erro)

        relogio.agora = relogio.agora.plusSeconds(31)
        vm.alterarPin("2468")
        vm.verificarPin()
        assertEquals("Bia", (vm.estado.value as RevelacaoUiState.Raspadinha).tirado)
    }

    @Test
    fun `erro ao registrar nao revela nada`() {
        val repo = FakeGrupoRepositorio(SORTEADO)
        val vm = vm(repo)
        repo.falharEscrita = true
        vm.escolher("a")
        vm.confirmarIdentidade()
        assertEquals(AvisoRevelacao.ERRO_SALVAR, (vm.estado.value as RevelacaoUiState.Escolha).aviso)
    }

    @Test
    fun `sorteio refeito enquanto a tela esta aberta volta para a escolha`() {
        val repo = FakeGrupoRepositorio(SORTEADO)
        val vm = vm(repo)
        vm.escolher("a")
        vm.confirmarIdentidade()
        repo.grupos.value = listOf(SORTEADO.copy(sorteio = Sorteio(mapOf("a" to "c", "b" to "a", "c" to "b"), INSTANTE_TESTE)))
        assertEquals("Caio", (vm.estado.value as RevelacaoUiState.Raspadinha).tirado)
        repo.grupos.value = listOf(GRUPO)
        assertEquals(RevelacaoUiState.Indisponivel(MotivoIndisponivel.SEM_SORTEIO), vm.estado.value)
    }

    @Test
    fun `todos viram`() {
        val sorteio = SORTEADO.sorteio!!.let { s -> PESSOAS.fold(s) { acc, p -> acc.comRevelacao(p.id, INSTANTE_TESTE) } }
        val vm = vm(FakeGrupoRepositorio(SORTEADO.copy(sorteio = sorteio)))
        assertTrue((vm.estado.value as RevelacaoUiState.Escolha).todosViram)
    }

    @Test
    fun `erro de leitura e grupo inexistente`() {
        assertEquals(
            RevelacaoUiState.Indisponivel(MotivoIndisponivel.ERRO_LEITURA),
            vm(FakeGrupoRepositorio(SORTEADO).apply { falharLeitura = true }).estado.value,
        )
        assertEquals(RevelacaoUiState.Indisponivel(MotivoIndisponivel.GRUPO_INEXISTENTE), vm(FakeGrupoRepositorio()).estado.value)
    }
}
