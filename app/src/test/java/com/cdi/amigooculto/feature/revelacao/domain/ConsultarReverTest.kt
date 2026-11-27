package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

/** ADR-13, RN13, T24, T25, T26: a consulta do rever (tela 15) diz livre, bloqueado ou sem PIN sem contar nada. */
class ConsultarReverTest {
    private val gente = participantes("Ana", "Beto", "Carla Souza")
    private val hasher = HasherDePinFalso()
    private val relogio = RelogioMonotonicoFalso(boot = 3, ms = 50_000L)
    private val repositorio = GrupoRepositoryFalso(listOf(grupo()))
    private val consultarRever = ConsultarRever(repositorio, relogio)
    private val reverAmigo = ReverAmigo(repositorio, hasher, relogio)

    private fun grupo(tentativas: Map<String, TentativasPin> = emptyMap()): GrupoCompleto = grupoCompleto(
        participantes = gente,
        sorteio = sorteioDeTeste(gente, revelados = setOf("p1", "p2")).copy(
            credenciais = mapOf("p1" to hasher.credencialDe(PIN_SENTINELA)),
            tentativas = tentativas,
        ),
    )

    @Test
    fun quem_tem_pin_e_nunca_errou_esta_livre_com_3_restantes_e_nada_e_gravado() = runTest {
        val antes = repositorio.completo("g1")

        assertEquals(EstadoDoRever.Livre(3), consultarRever("g1", "p1"))
        assertEquals(EstadoDoRever.Livre(3), consultarRever("g1", "p1"))

        assertEquals(antes, repositorio.completo("g1"))
        assertEquals(0, repositorio.gravacoes)
        assertEquals(emptyMap<String, TentativasPin>(), repositorio.completo("g1")!!.sorteio!!.tentativas)
    }

    @Test
    fun consultar_nao_conta_tentativa() = runTest {
        reverAmigo("g1", "p1", pinDe("1357"))

        repeat(5) { consultarRever("g1", "p1") }

        assertEquals(EstadoDoRever.Livre(2), consultarRever("g1", "p1"))
        assertEquals(1, repositorio.completo("g1")!!.sorteio!!.tentativas.getValue("p1").erros)
    }

    @Test
    fun quem_nao_tem_pin_e_sem_pin_e_nada_e_gravado() = runTest {
        val antes = repositorio.completo("g1")

        assertEquals(EstadoDoRever.SemPin, consultarRever("g1", "p3"))
        assertEquals(EstadoDoRever.SemPin, consultarRever("g1", "p2"))

        assertEquals(antes, repositorio.completo("g1"))
        assertEquals(0, repositorio.gravacoes)
    }

    @Test
    fun grupo_ou_pessoa_que_nao_existe_e_nao_encontrado() = runTest {
        assertEquals(EstadoDoRever.NaoEncontrado, consultarRever("nao-existe", "p1"))
        assertEquals(EstadoDoRever.NaoEncontrado, consultarRever("g1", "ninguem"))
        repositorio.substituir(grupoCompleto(participantes = gente, sorteio = null))
        assertEquals(EstadoDoRever.NaoEncontrado, consultarRever("g1", "p1"))
    }

    @Test
    fun abrir_durante_o_bloqueio_ja_entra_bloqueado_com_o_tempo_que_falta() = runTest {
        repeat(3) { reverAmigo("g1", "p1", pinDe("1357")) }

        relogio.avancar(12_000L)
        val estado = consultarRever("g1", "p1") as EstadoDoRever.Bloqueado

        assertEquals(MarcaMonotonica(3, 80_000L), estado.ate)
        assertEquals(18_000L, estado.restanteMs(relogio.agora()))
        assertEquals("depois do fim o restante nunca fica negativo", 0L, estado.restanteMs(MarcaMonotonica(3, 99_000L)))
    }

    @Test
    fun passado_o_bloqueio_esta_livre_de_novo_com_3_restantes() = runTest {
        repeat(3) { reverAmigo("g1", "p1", pinDe("1357")) }

        relogio.avancar(30_000L)

        assertEquals(EstadoDoRever.Livre(3), consultarRever("g1", "p1"))
    }

    @Test
    fun com_4_e_5_erros_esta_livre_com_2_e_1_restantes() = runTest {
        repositorio.substituir(grupo(tentativas = mapOf("p1" to TentativasPin(4, MarcaMonotonica(3, 49_000L)))))
        assertEquals(EstadoDoRever.Livre(2), consultarRever("g1", "p1"))

        repositorio.substituir(grupo(tentativas = mapOf("p1" to TentativasPin(5, MarcaMonotonica(3, 49_000L)))))
        assertEquals(EstadoDoRever.Livre(1), consultarRever("g1", "p1"))
    }

    @Test
    fun boot_diferente_recomeca_o_bloqueio_inteiro_e_a_marca_nova_e_regravada_pela_consulta() = runTest {
        repositorio.substituir(grupo(tentativas = mapOf("p1" to TentativasPin(6, MarcaMonotonica(2, 9_000_000L)))))
        relogio.reiniciar(novoBoot = 3, msDesdeOBoot = 1_000L)

        val estado = consultarRever("g1", "p1")

        assertEquals(EstadoDoRever.Bloqueado(MarcaMonotonica(3, 61_000L)), estado)
        assertEquals(
            TentativasPin(6, MarcaMonotonica(3, 1_000L)),
            repositorio.completo("g1")!!.sorteio!!.tentativas["p1"],
        )
        assertEquals(1, repositorio.gravacoes)
        // Consultar de novo, segundos depois, só conta o tempo: não estende o bloqueio nem grava outra vez.
        relogio.avancar(10_000L)
        assertEquals(EstadoDoRever.Bloqueado(MarcaMonotonica(3, 61_000L)), consultarRever("g1", "p1"))
        assertEquals(1, repositorio.gravacoes)
    }

    @Test
    fun boot_diferente_com_contagem_que_nao_bloqueia_nao_grava_e_nao_bloqueia() = runTest {
        for (erros in listOf(1, 2, 4, 5)) {
            repositorio.substituir(grupo(tentativas = mapOf("p1" to TentativasPin(erros, MarcaMonotonica(2, 8_000L)))))
            val gravacoesAntes = repositorio.gravacoes

            val estado = consultarRever("g1", "p1")

            assertEquals(EstadoDoRever.Livre(if (erros < 3) 3 - erros else 6 - erros), estado)
            assertEquals(gravacoesAntes, repositorio.gravacoes)
        }
    }

    @Test
    fun se_a_marca_do_novo_boot_nao_puder_ser_gravada_a_consulta_diz_falha_e_nenhum_tempo() = runTest {
        repositorio.substituir(grupo(tentativas = mapOf("p1" to TentativasPin(3, MarcaMonotonica(2, 8_000L)))))
        repositorio.falharAoGravar = true

        assertEquals(EstadoDoRever.FalhaAoSalvar, consultarRever("g1", "p1"))
    }

    @Test
    fun a_consulta_nunca_carrega_nome_nem_pin() {
        val campos = EstadoDoRever::class.java.declaredClasses
            .flatMap { classe -> classe.declaredFields.map { it.name } }
            .filter { !it.startsWith("$") }

        assertEquals(setOf("restantes", "ate", "INSTANCE"), campos.toSet())
    }
}
