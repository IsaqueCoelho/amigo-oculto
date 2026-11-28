package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento
import com.cdi.amigooculto.feature.grupo.domain.erro
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.domain.valor
import com.cdi.amigooculto.testsupport.assertToStringRedigido
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

private const val SENTINELA = "Beto Souza"

/** O repositório falso por baixo, mais um diário de quando a transformação rodou e quando a gravação terminou. */
private class RepositorioComDiario(private val interno: GrupoRepositoryFalso, val diario: MutableList<String>) :
    GrupoRepository by interno {
    override suspend fun <R> alterar(id: String, transformacao: (GrupoCompleto) -> Alteracao<R>): ResultadoGrupo<R> {
        val resultado = interno.alterar(id) { grupo ->
            diario += "transformou"
            transformacao(grupo)
        }
        // Quando a gravação já terminou, mas antes de o caso de uso devolver o valor a quem chamou.
        diario += if (resultado is ResultadoGrupo.Ok) {
            "gravou:" + interno.completo(id)!!.sorteio!!.revelados.sorted().joinToString(",")
        } else {
            "nao-gravou"
        }
        return resultado
    }
}

/** ADR-7, RN5, RN6, T2, T3, T15, T16: `RevelarAmigo` grava antes de devolver e só devolve o `AmigoRevelado`. */
class RevelarAmigoTest {
    // Ana (p1) tirou Beto Souza (p2); Beto Souza tirou Carla (p3); Carla tirou Ana.
    private val gente = participantes("Ana", SENTINELA, "Carla Souza")
    private val repositorio = GrupoRepositoryFalso(
        listOf(grupoCompleto(participantes = gente, sorteio = sorteioDeTeste(gente))),
    )
    private val relogio = RelogioFalso(agora = 7_000L)
    private val revelarAmigo = RevelarAmigo(repositorio, relogio)

    @Test
    fun revela_o_amigo_de_quem_chamou_e_marca_como_revelado() = runTest {
        val amigo = revelarAmigo("g1", "p1").valor()

        assertEquals(AmigoRevelado(SENTINELA), amigo)
        assertEquals(setOf("p1"), repositorio.completo("g1")!!.sorteio!!.revelados)
        assertEquals(7_000L, repositorio.completo("g1")!!.atualizadoEm)
    }

    @Test
    fun revelar_grava_antes_de_devolver() = runTest {
        val diario = mutableListOf<String>()
        val comDiario = RepositorioComDiario(repositorio, diario)

        val resultado = RevelarAmigo(comDiario, relogio)("g1", "p1")
        diario += "devolveu"

        assertEquals(AmigoRevelado(SENTINELA), resultado.valor())
        assertEquals(listOf("transformou", "gravou:p1", "devolveu"), diario)
    }

    @Test
    fun falha_ao_gravar_nao_devolve_nome() = runTest {
        repositorio.falharAoGravar = true

        val resultado = revelarAmigo("g1", "p1")

        assertEquals(ErroGrupo.FalhaAoSalvar, resultado.erro())
        assertFalse("o resultado não pode carregar o nome", resultado.toString().contains(SENTINELA))
        assertEquals("a pessoa segue pendente", emptySet<String>(), repositorio.completo("g1")!!.sorteio!!.revelados)
        assertNull("nenhum sinal fica gravado", repositorio.completo("g1")!!.sorteio!!.vezEmAndamento)
    }

    @Test
    fun revelar_duas_vezes_devolve_ja_revelado() = runTest {
        revelarAmigo("g1", "p1").valor()

        val segunda = revelarAmigo("g1", "p1")

        assertEquals(ErroGrupo.JaRevelado, segunda.erro())
        assertFalse(segunda.toString().contains(SENTINELA))
        assertEquals(setOf("p1"), repositorio.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun revelar_participante_de_outro_grupo_nao_encontrado() = runTest {
        val outros = participantes("Duda", "Edu", "Fabi").map { Participante("q-${it.id}", it.nome) }
        repositorio.substituir(
            grupoCompleto(id = "g2", participantes = outros).let {
                it.copy(sorteio = sorteioDeTeste(it.participantes))
            },
        )

        assertEquals(ErroGrupo.NaoEncontrado, revelarAmigo("g1", "q-p1").erro())
        assertEquals(ErroGrupo.NaoEncontrado, revelarAmigo("g2", "p1").erro())
        assertEquals(emptySet<String>(), repositorio.completo("g1")!!.sorteio!!.revelados)
    }

    /**
     * TASK-018, E3 (T3): com dois grupos guardados e reabertos pela lista, `RevelarAmigo(grupoA, participanteDeB)` é
     * `NaoEncontrado` nos dois sentidos, sem revelar ninguém nem gravar nada em nenhum dos dois.
     */
    @Test
    fun com_dois_grupos_revelar_participante_do_outro_e_nao_encontrado_e_nada_muda() = runTest {
        val dosOutros = participantes("Duda", "Edu", "Fabi").map { Participante("b-${it.id}", it.nome) }
        repositorio.substituir(
            grupoCompleto(id = "grupo-b", participantes = dosOutros, sorteio = sorteioDeTeste(dosOutros)),
        )
        val gravacoesAntes = repositorio.gravacoes

        assertEquals(ErroGrupo.NaoEncontrado, revelarAmigo("g1", "b-p1").erro())
        assertEquals(ErroGrupo.NaoEncontrado, revelarAmigo("grupo-b", "p2").erro())

        assertEquals(emptySet<String>(), repositorio.completo("g1")!!.sorteio!!.revelados)
        assertEquals(emptySet<String>(), repositorio.completo("grupo-b")!!.sorteio!!.revelados)
        assertEquals(gravacoesAntes, repositorio.gravacoes)
        // Cada um revela no seu próprio grupo, e o outro segue pendente.
        revelarAmigo("grupo-b", "b-p1").valor()
        assertEquals(setOf("b-p1"), repositorio.completo("grupo-b")!!.sorteio!!.revelados)
        assertEquals(emptySet<String>(), repositorio.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun participante_inexistente_ou_grupo_inexistente_ou_sem_sorteio_nao_encontrado() = runTest {
        assertEquals(ErroGrupo.NaoEncontrado, revelarAmigo("g1", "ninguem").erro())
        assertEquals(ErroGrupo.NaoEncontrado, revelarAmigo("g-que-nao-existe", "p1").erro())
        repositorio.substituir(grupoCompleto(id = "g3", participantes = gente, sorteio = null))
        assertEquals(ErroGrupo.NaoEncontrado, revelarAmigo("g3", "p1").erro())
    }

    @Test
    fun a_mesma_gravacao_deixa_o_sinal_de_vez_com_ja_tocou() = runTest {
        revelarAmigo("g1", "p2").valor()

        assertEquals(VezEmAndamento("p2", jaTocou = true), repositorio.completo("g1")!!.sorteio!!.vezEmAndamento)
        assertEquals("uma gravação só", 1, repositorio.gravacoes)
    }

    @Test
    fun no_w1_a_credencial_e_sempre_nula_e_nenhum_pin_fica_guardado() = runTest {
        revelarAmigo("g1", "p1").valor()

        assertEquals(emptyMap<String, CredencialPin>(), repositorio.completo("g1")!!.sorteio!!.credenciais)
    }

    @Test
    fun o_gancho_do_pin_sela_a_credencial_na_mesma_gravacao() = runTest {
        val credencial = CredencialPin(ByteArray(32) { 1 }, ByteArray(16) { 2 }, iteracoes = 600_000)

        revelarAmigo("g1", "p1", credencial).valor()

        assertEquals(mapOf("p1" to credencial), repositorio.completo("g1")!!.sorteio!!.credenciais)
        assertEquals(1, repositorio.gravacoes)
    }

    @Test
    fun duas_chamadas_ao_mesmo_tempo_revelam_uma_vez_so() = runTest {
        val resultados = coroutineScope {
            listOf(async { revelarAmigo("g1", "p1") }, async { revelarAmigo("g1", "p1") }).awaitAll()
        }

        assertEquals(1, resultados.count { it is ResultadoGrupo.Ok })
        assertEquals(listOf(ErroGrupo.JaRevelado), resultados.filterIsInstance<ResultadoGrupo.Erro>().map { it.erro })
    }

    @Test
    fun toString_do_amigo_revelado_e_do_que_o_carrega_nao_tem_o_nome() = runTest {
        val amigo = revelarAmigo("g1", "p1").valor()
        val grupo = repositorio.completo("g1")!!

        assertToStringRedigido(amigo, SENTINELA)
        assertToStringRedigido(Alteracao.Aplicar(grupo, amigo), SENTINELA)
        assertToStringRedigido(ResultadoGrupo.Ok(amigo), SENTINELA)
        assertToStringRedigido(listOf(amigo), SENTINELA)
        assertToStringRedigido(Pair(amigo, grupo), SENTINELA)
    }

    @Test
    fun o_amigo_revelado_tem_igualdade_por_nome_e_nao_vira_data_class() {
        assertEquals(AmigoRevelado("Ana"), AmigoRevelado("Ana"))
        assertEquals(AmigoRevelado("Ana").hashCode(), AmigoRevelado("Ana").hashCode())
        assertFalse(AmigoRevelado("Ana") == AmigoRevelado("Beto"))
        assertTrue(
            AmigoRevelado::class.java.declaredMethods.none { it.name == "copy" || it.name.startsWith("component") },
        )
    }

    @Test
    fun pin_nao_e_exigido_na_primeira_revelacao() = runTest {
        val resultado = revelarAmigo("g1", "p1", credencial = null)

        assertEquals(AmigoRevelado(SENTINELA), resultado.valor())
        assertEquals(emptyMap<String, CredencialPin>(), repositorio.completo("g1")!!.sorteio!!.credenciais)
        assertEquals(setOf("p1"), repositorio.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun revelar_sela_credencial_na_mesma_gravacao() = runTest {
        val credencial = HasherDePinFalso().credencialDe(PIN_SENTINELA)

        revelarAmigo("g1", "p1", credencial).valor()

        val selado = repositorio.completo("g1")!!.sorteio!!
        assertEquals("um só alterar, uma só gravação", 1, repositorio.chamadasDeAlterar)
        assertEquals(1, repositorio.gravacoes)
        assertEquals(setOf("p1"), selado.revelados)
        assertEquals(mapOf("p1" to credencial), selado.credenciais)
        assertEquals(emptyMap<String, Any>(), selado.tentativas)
    }

    @Test
    fun sem_primeiro_toque_nenhum_pin() = runTest {
        val hasher = HasherDePinFalso()
        val deferido = async(start = CoroutineStart.LAZY) { PrepararPin(hasher)(pinDe(PIN_SENTINELA)) }

        // A pessoa cria o PIN, a credencial é derivada (ou nem isso), mas sai antes do 1º toque: ninguém grava.
        deferido.start()
        deferido.await()
        deferido.cancel()

        assertEquals(1, hasher.criacoes)
        assertEquals(0, repositorio.gravacoes)
        assertEquals(0, repositorio.chamadasDeAlterar)
        assertEquals(emptyMap<String, CredencialPin>(), repositorio.completo("g1")!!.sorteio!!.credenciais)
        assertEquals(emptySet<String>(), repositorio.completo("g1")!!.sorteio!!.revelados)
    }

    @Test
    fun cancelar_o_deferred_antes_do_hash_acabar_deixa_o_documento_sem_pins() = runTest {
        val hasher = HasherDePinFalso()
        hasher.aoCriar = { awaitCancellation() }
        val deferido = async(start = CoroutineStart.UNDISPATCHED) { PrepararPin(hasher)(pinDe(PIN_SENTINELA)) }

        deferido.cancelAndJoin()

        assertEquals(0, repositorio.gravacoes)
        assertEquals(emptyMap<String, CredencialPin>(), repositorio.completo("g1")!!.sorteio!!.credenciais)
    }

    @Test
    fun revelar_ja_revelado_nao_troca_credencial() = runTest {
        val hasher = HasherDePinFalso()
        val primeira = hasher.credencialDe(PIN_SENTINELA)
        val outra = hasher.credencialDe("1357")
        revelarAmigo("g1", "p1", primeira).valor()

        val segunda = revelarAmigo("g1", "p1", outra)

        assertEquals(ErroGrupo.JaRevelado, segunda.erro())
        val guardada = repositorio.completo("g1")!!.sorteio!!.credenciais.getValue("p1")
        assertEquals(primeira, guardada)
        assertArrayEquals(primeira.hash, guardada.hash)
        assertArrayEquals(primeira.sal, guardada.sal)
        assertFalse(segunda.toString().contains(SENTINELA))
    }

    @Test
    fun falha_ao_gravar_nao_deixa_credencial_orfa() = runTest {
        repositorio.falharAoGravar = true

        val resultado = revelarAmigo("g1", "p1", HasherDePinFalso().credencialDe(PIN_SENTINELA))

        assertEquals(ErroGrupo.FalhaAoSalvar, resultado.erro())
        assertEquals(emptyMap<String, CredencialPin>(), repositorio.completo("g1")!!.sorteio!!.credenciais)
        assertEquals(emptySet<String>(), repositorio.completo("g1")!!.sorteio!!.revelados)
    }
}
