package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Restricao
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.time.LocalDate

/**
 * Tela 2 (S14, O5): a troca do grupo no domínio. Local de 0 a 60 caracteres, valor de R$ 0,01 a R$ 99.999,00 e qualquer
 * data; criar com troca, editar depois (inclusive com o grupo sorteado, sem mexer em pares, revelações nem pessoas).
 */
class TrocaDoGrupoTest {
    private val repositorio = GrupoRepositoryFalso()
    private val relogio = RelogioFalso(agora = 3_000L)
    private val criar = CriarGrupo(repositorio, GeradorDeIdSequencial("grupo"), relogio)
    private val editar = EditarGrupo(repositorio, relogio)
    private val natal = LocalDate.of(2026, 12, 20)
    private val larguraZero = "​"

    private suspend fun criarComTroca(troca: Troca?): ResultadoGrupo<String> = criar("Família 2026", troca)

    private fun trocaGravada(id: String): Troca? = repositorio.completo(id)!!.troca

    // --- local ---

    @Test
    fun local_de_sessenta_caracteres_cabe_e_de_sessenta_e_um_e_recusado() = runTest {
        assertEquals(ErroGrupo.LocalInvalido, criarComTroca(Troca(local = "a".repeat(61))).erro())
        assertEquals(0, repositorio.gravacoes)

        val id = criarComTroca(Troca(local = "a".repeat(60))).valor()

        assertEquals("a".repeat(60), trocaGravada(id)!!.local)
    }

    @Test
    fun o_local_e_limpo_como_um_nome_e_so_depois_medido() = runTest {
        val id = criarComTroca(Troca(local = "  Casa$larguraZero   da\tvó ‮")).valor()
        assertEquals("Casa da vó", trocaGravada(id)!!.local)

        // 59 letras com invisíveis e espaços de sobra: depois de limpo cabe.
        val folgado = "$larguraZero " + "b".repeat(59) + "  "
        assertEquals("b".repeat(59), trocaGravada(criarComTroca(Troca(local = folgado)).valor())!!.local)
    }

    @Test
    fun local_vazio_ou_so_com_invisiveis_some_e_sem_mais_nada_nao_ha_troca() = runTest {
        val soComEspacos = criarComTroca(Troca(local = "   $larguraZero ")).valor()
        val comData = criarComTroca(Troca(data = natal, local = "")).valor()

        assertNull(trocaGravada(soComEspacos))
        assertEquals(Troca(data = natal), trocaGravada(comData))
    }

    @Test
    fun o_limite_do_local_conta_caracteres_e_nao_unidades_de_utf16() = runTest {
        val sessentaEmojis = "😀".repeat(60)

        assertEquals(sessentaEmojis, trocaGravada(criarComTroca(Troca(local = sessentaEmojis)).valor())!!.local)
        assertEquals(ErroGrupo.LocalInvalido, criarComTroca(Troca(local = "😀".repeat(61))).erro())
    }

    // --- valor ---

    @Test
    fun valor_zero_e_cem_mil_reais_sao_recusados_e_o_limite_de_cada_lado_cabe() = runTest {
        assertEquals(ErroGrupo.ValorInvalido, criarComTroca(Troca(valorCentavos = 0L)).erro())
        assertEquals(ErroGrupo.ValorInvalido, criarComTroca(Troca(valorCentavos = -1L)).erro())
        assertEquals(ErroGrupo.ValorInvalido, criarComTroca(Troca(valorCentavos = 10_000_000L)).erro())
        assertEquals(
            ErroGrupo.ValorInvalido,
            criarComTroca(Troca(valorCentavos = VALOR_MAXIMO_EM_CENTAVOS + 1)).erro(),
        )
        assertEquals(0, repositorio.gravacoes)

        val minimo = criarComTroca(Troca(valorCentavos = 1L)).valor()
        val maximo = criarComTroca(Troca(valorCentavos = VALOR_MAXIMO_EM_CENTAVOS)).valor()
        assertEquals(1L, trocaGravada(minimo)!!.valorCentavos)
        assertEquals(9_999_900L, trocaGravada(maximo)!!.valorCentavos)
    }

    @Test
    fun o_texto_do_valor_49_virgula_90_e_50_sao_aceitos() {
        assertEquals(LeituraDoValor.Reais(4_990L), lerValorEmReais("49,90"))
        assertEquals(LeituraDoValor.Reais(5_000L), lerValorEmReais("50"))
        assertEquals(LeituraDoValor.Reais(5_050L), lerValorEmReais("50,5"))
        assertEquals(LeituraDoValor.Reais(120_000L), lerValorEmReais("1.200"))
        assertEquals(LeituraDoValor.Reais(120_050L), lerValorEmReais(" 1200,50 "))
        assertEquals(LeituraDoValor.Reais(50L), lerValorEmReais("0,50"))
        assertEquals(LeituraDoValor.Reais(9_999_900L), lerValorEmReais("99.999"))
        assertEquals(LeituraDoValor.Reais(9_999_900L), lerValorEmReais("99999,00"))
    }

    @Test
    fun o_texto_do_valor_vazio_e_sem_valor_e_o_resto_e_invalido() {
        assertEquals(LeituraDoValor.Vazio, lerValorEmReais(""))
        assertEquals(LeituraDoValor.Vazio, lerValorEmReais("   "))
        val invalidos = listOf(
            "0", "0,00", "100000", "100.000", "99.999,01", "1,234", "abc", "49,", ",90", "49.90", "R$ 50", "-5", "1e3",
            "1,2,3", "12.34", "٥٠",
        )
        for (invalido in invalidos) {
            assertEquals("«$invalido»", LeituraDoValor.Invalido, lerValorEmReais(invalido))
        }
    }

    // --- data ---

    @Test
    fun qualquer_data_vale_inclusive_a_que_ja_passou() = runTest {
        val passada = LocalDate.of(1999, 1, 1)
        val futura = LocalDate.of(2999, 12, 31)

        assertEquals(passada, trocaGravada(criarComTroca(Troca(data = passada)).valor())!!.data)
        assertEquals(futura, trocaGravada(criarComTroca(Troca(data = futura)).valor())!!.data)
    }

    // --- criar ---

    @Test
    fun criar_com_troca_guarda_tudo_e_o_modelo_de_leitura_a_mostra() = runTest {
        val troca = Troca(natal, "Casa da vó", 4_990L)

        val id = criarComTroca(troca).valor()

        assertEquals(troca, trocaGravada(id))
        assertEquals(troca, repositorio.completo(id)!!.paraLeitura().troca)
    }

    @Test
    fun criar_sem_troca_ou_com_troca_vazia_deixa_o_grupo_sem_troca() = runTest {
        assertNull(trocaGravada(criar("Firma").valor()))
        assertNull(trocaGravada(criarComTroca(Troca()).valor()))
    }

    @Test
    fun troca_invalida_nao_cria_nada_e_nome_vazio_vem_antes() = runTest {
        assertEquals(ErroGrupo.NomeVazio, criar("  ", Troca(valorCentavos = 0L)).erro())
        assertEquals(ErroGrupo.ValorInvalido, criar("Firma", Troca(valorCentavos = 0L)).erro())
        assertEquals(0, repositorio.gravacoes)
    }

    // --- editar ---

    @Test
    fun editar_troca_o_nome_e_a_troca_e_mexe_so_no_atualizadoEm() = runTest {
        val lista = participantes("Ana", "Beto", "Carla Souza")
        repositorio.substituir(grupoCompleto(id = "g1", participantes = lista, troca = Troca(local = "Salão")))
        relogio.agora = 8_000L

        assertEquals(ResultadoGrupo.Ok(Unit), editar("g1", "  Firma   2027 ", Troca(natal, " Casa  da vó ", 5_000L)))

        val grupo = repositorio.completo("g1")!!
        assertEquals("Firma 2027", grupo.nome)
        assertEquals(Troca(natal, "Casa da vó", 5_000L), grupo.troca)
        assertEquals(8_000L, grupo.atualizadoEm)
        assertEquals(500L, grupo.criadoEm)
        assertEquals(lista, grupo.participantes)
    }

    @Test
    fun editar_com_troca_nula_ou_vazia_tira_a_troca() = runTest {
        repositorio.substituir(grupoCompleto(id = "g1", troca = Troca(natal, "Salão", 100L)))

        editar("g1", "Família 2026", null).valor()
        assertNull(trocaGravada("g1"))

        repositorio.substituir(grupoCompleto(id = "g1", troca = Troca(natal, "Salão", 100L)))
        editar("g1", "Família 2026", Troca(local = "  ")).valor()
        assertNull(trocaGravada("g1"))
    }

    @Test
    fun editar_valida_nome_local_e_valor_sem_gravar_nada() = runTest {
        val original = grupoCompleto(id = "g1", troca = Troca(local = "Salão"))
        repositorio.substituir(original)

        assertEquals(ErroGrupo.NomeVazio, editar("g1", "$larguraZero ", Troca(local = "Salão")).erro())
        assertEquals(ErroGrupo.LocalInvalido, editar("g1", "Firma", Troca(local = "a".repeat(61))).erro())
        assertEquals(ErroGrupo.ValorInvalido, editar("g1", "Firma", Troca(valorCentavos = 10_000_000L)).erro())
        assertEquals(ErroGrupo.NaoEncontrado, editar("nao-existe", "Firma", null).erro())

        assertEquals(original, repositorio.completo("g1"))
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun o_nome_atual_do_grupo_nunca_conta_como_repetido_nem_o_de_outro_grupo() = runTest {
        repositorio.substituir(grupoCompleto(id = "g1", nome = "Família 2026"))
        repositorio.substituir(grupoCompleto(id = "g2", nome = "Firma"))

        assertEquals(ResultadoGrupo.Ok(Unit), editar("g1", "família 2026", Troca(local = "Salão")))
        assertEquals(ResultadoGrupo.Ok(Unit), editar("g2", "Família 2026", null))
        assertEquals("família 2026", repositorio.completo("g1")!!.nome)
        assertEquals("Família 2026", repositorio.completo("g2")!!.nome)
    }

    @Test
    fun editar_no_grupo_sorteado_nao_muda_pares_seed_revelacoes_pins_nem_pessoas() = runTest {
        val lista = participantes("Ana", "Beto", "Carla Souza")
        val credencial = CredencialPin(ByteArray(32) { 1 }, ByteArray(16) { 2 }, iteracoes = 600_000)
        val sorteio = sorteioDeTeste(lista, revelados = setOf("p1")).copy(
            credenciais = mapOf("p1" to credencial),
            vezEmAndamento = VezEmAndamento("p2", jaTocou = false),
        )
        val restricoes = listOf(Restricao("p1", "p2"))
        repositorio.substituir(
            grupoCompleto(id = "g1", participantes = lista, restricoes = restricoes, sorteio = sorteio),
        )

        assertEquals(ResultadoGrupo.Ok(Unit), editar("g1", "Firma 2027", Troca(natal, "Casa da vó", 5_000L)))

        val depois = repositorio.completo("g1")!!
        assertEquals(sorteio, depois.sorteio)
        assertEquals(sorteio.pares, depois.sorteio!!.pares)
        assertEquals(sorteio.seed, depois.sorteio!!.seed)
        assertEquals(setOf("p1"), depois.sorteio!!.revelados)
        assertEquals(mapOf("p1" to credencial), depois.sorteio!!.credenciais)
        assertEquals(lista, depois.participantes)
        assertEquals(restricoes, depois.restricoes)
        assertEquals("Firma 2027", depois.nome)
        assertEquals(Troca(natal, "Casa da vó", 5_000L), depois.troca)
        assertEquals(
            Situacao.Sorteado(setOf("p1"), setOf("p1"), VezEmAndamento("p2", jaTocou = false)),
            depois.paraLeitura().situacao,
        )
    }

    @Test
    fun editar_com_o_grupo_concluido_tambem_vale() = runTest {
        val lista = participantes("Ana", "Beto", "Carla Souza")
        val revelados = lista.map { it.id }.toSet()
        repositorio.substituir(
            grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista, revelados = revelados)),
        )

        editar("g1", "Família 2026", Troca(natal)).valor()

        assertEquals(Situacao.Concluido(emptySet()), repositorio.completo("g1")!!.paraLeitura().situacao)
        assertEquals(Troca(natal), trocaGravada("g1"))
    }

    @Test
    fun falha_ao_gravar_devolve_FalhaAoSalvar_e_o_grupo_fica_como_estava() = runTest {
        val original = grupoCompleto(id = "g1", troca = Troca(local = "Salão"))
        repositorio.substituir(original)
        repositorio.falharAoGravar = true

        assertEquals(ErroGrupo.FalhaAoSalvar, editar("g1", "Firma", Troca(natal)).erro())

        assertEquals(original, repositorio.completo("g1"))
    }
}
