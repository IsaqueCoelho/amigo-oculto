package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.PoliticaDeBloqueio
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.testsupport.assertToStringRedigido
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SENTINELA = "Beto Souza"
private val CERTO = pinDe(PIN_SENTINELA)
private val ERRADO = pinDe("1357")

/** O repositório falso por baixo, mais um diário do que foi gravado e quando o caso de uso devolveu. */
private class RepositorioComDiarioDoRever(private val interno: GrupoRepositoryFalso, val diario: MutableList<String>) :
    GrupoRepository by interno {
    override suspend fun <R> alterar(id: String, transformacao: (GrupoCompleto) -> Alteracao<R>): ResultadoGrupo<R> {
        val antes = interno.completo(id)?.sorteio?.tentativas?.get("p1")?.erros ?: 0
        val resultado = interno.alterar(id, transformacao)
        val depois = interno.completo(id)?.sorteio?.tentativas?.get("p1")?.erros ?: 0
        diario += when {
            resultado !is ResultadoGrupo.Ok -> "nao-gravou"
            depois > antes -> "contou:$depois"
            depois == 0 && antes > 0 -> "zerou erros"
            else -> "sem mudanca"
        }
        return resultado
    }
}

/** ADR-13, RN13, T24, T25, T26, T28: rever com PIN, contagem pessimista, bloqueio monotônico e nome só depois de gravado. */
class ReverAmigoTest {
    // Ana (p1) tirou Beto Souza (p2) e tem PIN; Beto Souza tirou Carla (p3) e não tem PIN; Carla tirou Ana e tem PIN.
    private val gente = participantes("Ana", SENTINELA, "Carla Souza")
    private val hasher = HasherDePinFalso()
    private val relogio = RelogioMonotonicoFalso(boot = 3, ms = 50_000L)
    private val repositorio = GrupoRepositoryFalso(listOf(grupoComPins()))
    private val reverAmigo = ReverAmigo(repositorio, hasher, relogio)
    private val consultarRever = ConsultarRever(repositorio, relogio)

    private fun grupoComPins(id: String = "g1", tentativas: Map<String, TentativasPin> = emptyMap()): GrupoCompleto {
        val selado = sorteioDeTeste(gente, revelados = setOf("p1", "p2", "p3"))
        return grupoCompleto(
            id = id,
            participantes = gente,
            sorteio = selado.copy(
                credenciais = mapOf("p1" to hasher.credencialDe(PIN_SENTINELA), "p3" to hasher.credencialDe("1357")),
                tentativas = tentativas,
            ),
        )
    }

    private fun erros(id: String = "p1") = repositorio.completo("g1")!!.sorteio!!.tentativas[id]?.erros ?: 0

    private fun marca(ms: Long, boot: Int = 3) = MarcaMonotonica(boot, ms)

    @Test
    fun rever_acerto_devolve_o_nome_do_amigo_e_zera_os_erros() = runTest {
        repeat(2) { reverAmigo("g1", "p1", ERRADO) }
        assertEquals(2, erros())

        val resultado = reverAmigo("g1", "p1", CERTO)

        assertEquals(ResultadoRever.Revisto(AmigoRevelado(SENTINELA)), resultado)
        assertEquals(0, erros())
        assertNull("sem entrada de tentativas", repositorio.completo("g1")!!.sorteio!!.tentativas["p1"])
    }

    @Test
    fun rever_conta_antes_de_conferir() = runTest {
        val errosVistosPeloHasher = mutableListOf<Int>()
        hasher.aoConferir = { errosVistosPeloHasher += erros() }

        reverAmigo("g1", "p1", ERRADO)
        reverAmigo("g1", "p1", CERTO)

        // Na 1ª conferência já havia 1 erro persistido; na 2ª, 2 (o acerto só zera depois de conferir).
        assertEquals(listOf(1, 2), errosVistosPeloHasher)
        assertEquals(0, erros())
    }

    @Test
    fun rever_acerto_grava_antes_de_devolver() = runTest {
        val diario = mutableListOf<String>()
        val comDiario = ReverAmigo(RepositorioComDiarioDoRever(repositorio, diario), hasher, relogio)

        val resultado = comDiario("g1", "p1", CERTO)
        diario += "devolveu ${resultado::class.simpleName}"

        assertEquals(listOf("contou:1", "zerou erros", "devolveu Revisto"), diario)
    }

    @Test
    fun rever_falha_ao_gravar_o_acerto_nao_devolve_o_nome_e_o_erro_ja_contado_fica() = runTest {
        hasher.aoConferir = { repositorio.falharAoGravar = true }

        val resultado = reverAmigo("g1", "p1", CERTO)

        assertEquals(ResultadoRever.FalhaAoSalvar, resultado)
        assertFalse("o resultado não pode carregar o nome", resultado.toString().contains(SENTINELA))
        assertEquals("o erro contado antes de conferir não some", 1, erros())
    }

    @Test
    fun rever_falha_ao_contar_nao_confere_nada() = runTest {
        repositorio.falharAoGravar = true

        val resultado = reverAmigo("g1", "p1", CERTO)

        assertEquals(ResultadoRever.FalhaAoSalvar, resultado)
        assertEquals(0, hasher.conferencias)
    }

    @Test
    fun rever_nao_muda_revelados_nem_n_de_m_nem_atualizadoEm() = runTest {
        val antes = repositorio.completo("g1")!!
        val situacaoAntes = antes.paraLeitura().situacao

        reverAmigo("g1", "p1", ERRADO)
        reverAmigo("g1", "p1", CERTO)
        reverAmigo("g1", "p3", ERRADO)

        val depois = repositorio.completo("g1")!!
        assertEquals(antes.sorteio!!.revelados, depois.sorteio!!.revelados)
        assertEquals(antes.atualizadoEm, depois.atualizadoEm)
        assertEquals(situacaoAntes, depois.paraLeitura().situacao)
        assertEquals(antes.sorteio!!.pares, depois.sorteio!!.pares)
        assertEquals(antes.sorteio!!.credenciais, depois.sorteio!!.credenciais)
        assertEquals(setOf("p1", "p3"), (depois.paraLeitura().situacao as Situacao.Concluido).comPin)
    }

    @Test
    fun pin_errado_resposta_unica_mesmo_acertando_3_digitos() = runTest {
        // 2469, 2478, 2168, 9468 e 2460 acertam 3 dígitos; 1357 não acerta nenhum. Todos respondem igual.
        val respostas = listOf("2469", "2478", "2168", "9468", "2460", "1357", "8642").map { texto ->
            val repositorioNovo = GrupoRepositoryFalso(listOf(grupoComPins()))
            ReverAmigo(repositorioNovo, hasher, relogio)("g1", "p1", pinDe(texto))
        }

        assertEquals(List(respostas.size) { ResultadoRever.PinIncorreto(2) }, respostas)
        assertEquals("a resposta não diz nada além de quantas restam", "PinIncorreto(restantes=2)", respostas[0].toString())
    }

    @Test
    fun os_erros_seguidos_bloqueiam_no_terceiro_e_dobram_a_cada_tres() = runTest {
        assertEquals(ResultadoRever.PinIncorreto(2), reverAmigo("g1", "p1", ERRADO))
        assertEquals(ResultadoRever.PinIncorreto(1), reverAmigo("g1", "p1", ERRADO))
        assertEquals(ResultadoRever.Bloqueado(marca(80_000L)), reverAmigo("g1", "p1", ERRADO))

        relogio.avancar(30_000L)
        assertEquals(ResultadoRever.PinIncorreto(2), reverAmigo("g1", "p1", ERRADO))
        assertEquals(ResultadoRever.PinIncorreto(1), reverAmigo("g1", "p1", ERRADO))
        // 6 erros: 60 s a partir do último erro.
        assertEquals(ResultadoRever.Bloqueado(marca(80_000L + 60_000L)), reverAmigo("g1", "p1", ERRADO))
        assertEquals(6, erros())
    }

    @Test
    fun pin_certo_durante_bloqueio_continua_bloqueado() = runTest {
        repeat(3) { reverAmigo("g1", "p1", ERRADO) }
        val conferenciasAntes = hasher.conferencias
        val antes = repositorio.completo("g1")

        relogio.avancar(29_999L)
        val resultado = reverAmigo("g1", "p1", CERTO)

        assertEquals(ResultadoRever.Bloqueado(marca(80_000L)), resultado)
        assertFalse(resultado.toString().contains(SENTINELA))
        assertEquals("o hasher não é chamado durante o bloqueio", conferenciasAntes, hasher.conferencias)
        assertEquals("tentativa durante o bloqueio não conta", 3, erros())
        assertEquals(antes, repositorio.completo("g1"))
    }

    @Test
    fun terminado_o_bloqueio_o_pin_certo_revela_e_zera() = runTest {
        repeat(3) { reverAmigo("g1", "p1", ERRADO) }

        relogio.avancar(30_000L)
        val resultado = reverAmigo("g1", "p1", CERTO)

        assertEquals(ResultadoRever.Revisto(AmigoRevelado(SENTINELA)), resultado)
        assertEquals(0, erros())
        assertEquals(ResultadoRever.PinIncorreto(2), reverAmigo("g1", "p1", ERRADO))
    }

    @Test
    fun rever_concorrente_conta_cada_tentativa() = runTest {
        hasher.aoConferir = { yield() }

        val resultados = coroutineScope {
            List(5) { async { reverAmigo("g1", "p1", ERRADO) } }.awaitAll()
        }

        assertTrue("no máximo 3 chegam a conferir: ${hasher.conferencias}", hasher.conferencias <= 3)
        assertEquals(3, hasher.conferencias)
        // As duas primeiras erram com restantes; a 3ª fecha o bloqueio e as outras duas já o encontram fechado.
        assertEquals(3, resultados.count { it is ResultadoRever.Bloqueado })
        assertEquals(2, resultados.count { it is ResultadoRever.PinIncorreto })
        assertEquals(3, erros())
    }

    @Test
    fun rever_morto_no_hash_conta_erro() = runTest {
        hasher.aoConferir = { awaitCancellation() }

        val tentativa = launch(start = CoroutineStart.UNDISPATCHED) { reverAmigo("g1", "p1", CERTO) }
        assertEquals("o erro já está contado enquanto o hash roda", 1, erros())
        tentativa.cancel()
        tentativa.join()

        assertEquals("matar o processo no hash deixa o erro contado", 1, erros())
        hasher.aoConferir = {}
        assertEquals(ResultadoRever.PinIncorreto(1), reverAmigo("g1", "p1", ERRADO))
    }

    @Test
    fun rever_sem_pin_nao_conta_nem_grava() = runTest {
        val antes = repositorio.completo("g1")
        val gravacoesAntes = repositorio.gravacoes

        val resultado = reverAmigo("g1", "p2", CERTO)

        assertEquals(ResultadoRever.SemPin, resultado)
        assertEquals(0, hasher.conferencias)
        assertEquals(0, hasher.criacoes)
        assertEquals(emptyMap<String, TentativasPin>(), repositorio.completo("g1")!!.sorteio!!.tentativas)
        assertEquals(antes, repositorio.completo("g1"))
        assertEquals(gravacoesAntes, repositorio.gravacoes)
    }

    @Test
    fun rever_de_outro_grupo_nao_encontrado() = runTest {
        val outros = listOf(Participante("q1", "Duda"), Participante("q2", "Edu"), Participante("q3", "Fabi"))
        repositorio.substituir(
            grupoCompleto(id = "g2", participantes = outros).let {
                it.copy(sorteio = sorteioDeTeste(outros).copy(credenciais = mapOf("q1" to hasher.credencialDe("1357"))))
            },
        )

        assertEquals(ResultadoRever.NaoEncontrado, reverAmigo("g1", "q1", CERTO))
        assertEquals(ResultadoRever.NaoEncontrado, reverAmigo("g2", "p1", CERTO))
        assertEquals(ResultadoRever.NaoEncontrado, reverAmigo("nao-existe", "p1", CERTO))
        assertEquals(0, hasher.conferencias)
        assertEquals(0, erros())
    }

    @Test
    fun rever_de_grupo_sem_sorteio_e_nao_encontrado() = runTest {
        repositorio.substituir(grupoCompleto(id = "g1", participantes = gente, sorteio = null))

        assertEquals(ResultadoRever.NaoEncontrado, reverAmigo("g1", "p1", CERTO))
        assertEquals(0, hasher.conferencias)
    }

    @Test
    fun sorteio_refeito_durante_o_hash_nao_entrega_o_nome() = runTest {
        hasher.aoConferir = { repositorio.substituir(grupoCompleto(id = "g1", participantes = gente, sorteio = null)) }

        val resultado = reverAmigo("g1", "p1", CERTO)

        assertEquals(ResultadoRever.NaoEncontrado, resultado)
        assertFalse(resultado.toString().contains(SENTINELA))
    }

    @Test
    fun bloqueio_e_por_participante() = runTest {
        repeat(3) { reverAmigo("g1", "p1", ERRADO) }
        assertEquals(ResultadoRever.Bloqueado(marca(50_000L + 30_000L)), reverAmigo("g1", "p1", CERTO))

        // Carla (p3) tem PIN próprio e erros próprios: o bloqueio de Ana não a alcança.
        assertEquals(ResultadoRever.PinIncorreto(2), reverAmigo("g1", "p3", pinDe("2468")))
        assertEquals(ResultadoRever.Revisto(AmigoRevelado("Ana")), reverAmigo("g1", "p3", pinDe("1357")))
        assertEquals(3, erros("p1"))
        assertEquals(0, erros("p3"))
    }

    @Test
    fun boot_diferente_recomeca_o_bloqueio_inteiro_e_regrava_a_marca() = runTest {
        repeat(3) { reverAmigo("g1", "p1", ERRADO) }
        relogio.reiniciar(novoBoot = 4, msDesdeOBoot = 2_000L)

        val resultado = reverAmigo("g1", "p1", CERTO)

        assertEquals(ResultadoRever.Bloqueado(MarcaMonotonica(4, 32_000L)), resultado)
        assertEquals(
            "a marca nova do boot foi regravada",
            TentativasPin(3, MarcaMonotonica(4, 2_000L)),
            repositorio.completo("g1")!!.sorteio!!.tentativas["p1"],
        )
        assertEquals(3, hasher.conferencias)
    }

    @Test
    fun boot_diferente_com_contagem_que_nao_bloqueia_nao_bloqueia() = runTest {
        for (errosAntes in listOf(1, 2, 4, 5)) {
            repositorio.substituir(grupoComPins(tentativas = mapOf("p1" to TentativasPin(errosAntes, marca(40_000L)))))
            relogio.reiniciar(novoBoot = errosAntes + 10, msDesdeOBoot = 100L)

            val resultado = reverAmigo("g1", "p1", ERRADO)

            val esperado = if (PoliticaDeBloqueio.bloqueia(errosAntes + 1)) "Bloqueado" else "PinIncorreto"
            assertEquals("com $errosAntes erros", esperado, resultado::class.simpleName)
        }
    }

    @Test
    fun bloqueio_nao_depende_do_relogio_de_parede() = runTest {
        val parede = RelogioFalso(agora = 1_700_000_000_000L)
        repeat(3) { reverAmigo("g1", "p1", ERRADO) }
        val antes = consultarRever("g1", "p1") as EstadoDoRever.Bloqueado
        val restanteAntes = antes.restanteMs(relogio.agora())

        parede.avancar(24 * 60 * 60 * 1000L)
        val mais1Dia = consultarRever("g1", "p1") as EstadoDoRever.Bloqueado
        parede.avancar(-2 * 24 * 60 * 60 * 1000L)
        val menos1Dia = consultarRever("g1", "p1") as EstadoDoRever.Bloqueado

        assertEquals(30_000L, restanteAntes)
        assertEquals(restanteAntes, mais1Dia.restanteMs(relogio.agora()))
        assertEquals(restanteAntes, menos1Dia.restanteMs(relogio.agora()))
    }

    @Test
    fun rever_e_consultar_so_dependem_do_relogio_monotonico() {
        for (tipo in listOf(ReverAmigo::class.java, ConsultarRever::class.java)) {
            val parametros = tipo.declaredConstructors.single().parameterTypes.map { it.simpleName }

            assertTrue("$tipo: $parametros", "Relogio" !in parametros)
            assertTrue("$tipo: $parametros", "RelogioMonotonico" in parametros)
        }
    }

    @Test
    fun resultados_e_amigo_revelado_tem_toString_redigido() = runTest {
        val resultado = reverAmigo("g1", "p1", CERTO)

        assertToStringRedigido(resultado, SENTINELA)
        assertToStringRedigido(AmigoRevelado(SENTINELA), SENTINELA)
        assertToStringRedigido(ResultadoGrupo.Ok(resultado), SENTINELA)
        assertToStringRedigido(listOf(resultado), SENTINELA)
        assertEquals(ResultadoRever.Revisto(AmigoRevelado(SENTINELA)).hashCode(), resultado.hashCode())
    }

    @Test
    fun nenhum_resultado_expoe_posicao_ou_quantidade_de_digitos_certos() {
        val campos = ResultadoRever::class.java.declaredClasses
            .flatMap { classe -> classe.declaredFields.map { it.name } }
            .filter { !it.startsWith("$") }

        assertEquals(setOf("amigo", "restantes", "ate", "INSTANCE"), campos.toSet())
    }

    @Test
    fun excecao_do_hasher_ao_conferir_nao_leva_o_pin_e_o_erro_ja_estava_contado() = runTest {
        hasher.falhaAoConferir = IllegalStateException("Não foi possível derivar o PIN.")

        val erro = runCatching { reverAmigo("g1", "p1", CERTO) }.exceptionOrNull()

        assertFalse(erro!!.stackTraceToString().contains(PIN_SENTINELA))
        assertEquals(1, erros())
    }

    @Test
    fun a_credencial_continua_a_mesma_depois_de_rever() = runTest {
        val antes: CredencialPin = repositorio.completo("g1")!!.sorteio!!.credenciais.getValue("p1")

        reverAmigo("g1", "p1", ERRADO)
        reverAmigo("g1", "p1", CERTO)

        assertEquals(antes, repositorio.completo("g1")!!.sorteio!!.credenciais.getValue("p1"))
    }
}
