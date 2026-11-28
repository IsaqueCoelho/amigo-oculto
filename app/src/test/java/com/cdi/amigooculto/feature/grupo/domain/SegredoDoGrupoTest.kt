package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.testsupport.assertToStringRedigido
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.Base64

/** T6, T21: o `toString()` de tudo que é secreto no domínio do grupo não mostra nome, id, seed, par, hash nem sal. */
class SegredoDoGrupoTest {
    private val hash = ByteArray(32) { (it * 7 + 3).toByte() }
    private val sal = ByteArray(16) { (it * 11 + 5).toByte() }
    private val credencial = CredencialPin(hash, sal, iteracoes = 600_000)
    private val marca = MarcaMonotonica(boot = 4242, ms = 777_888L)
    private val participantes = listOf(
        Participante("id-ze-segredo", "Zé Segredo"),
        Participante("id-ana", "Ana"),
        Participante("id-beto", "Beto"),
    )
    private val selado = SorteioSelado(
        seed = 123456789L,
        pares = mapOf("id-ze-segredo" to "id-ana", "id-ana" to "id-beto", "id-beto" to "id-ze-segredo"),
        realizadoEm = 900L,
        revelados = setOf("id-ana"),
        credenciais = mapOf("id-ana" to credencial),
        tentativas = mapOf("id-ana" to TentativasPin(erros = 2, ultimoErro = marca)),
    )
    private val troca = Troca(LocalDate.of(2031, 7, 19), "Praia Secreta", 98_765L)
    private val grupo = GrupoCompleto(
        id = "id-grupo-secreto",
        nome = "Zé Segredo e cia",
        criadoEm = 1L,
        atualizadoEm = 2L,
        participantes = participantes,
        restricoes = emptyList(),
        sorteio = selado,
        troca = troca,
    )

    private val segredos = arrayOf(
        "Zé Segredo",
        "ze-segredo",
        "id-ana",
        "id-beto",
        "id-grupo-secreto",
        "123456789",
        "777888",
        "4242",
        Base64.getEncoder().encodeToString(hash),
        Base64.getEncoder().encodeToString(sal),
        hash.joinToString(","),
        sal.joinToString(","),
        "600000",
        "Praia Secreta",
        "2031-07-19",
        "98765",
        "98.765",
    )

    @Test
    fun toString_nao_vaza_SorteioSelado() = assertToStringRedigido(selado, *segredos)

    @Test
    fun toString_nao_vaza_GrupoCompleto() = assertToStringRedigido(grupo, *segredos)

    @Test
    fun toString_nao_vaza_GrupoCompleto_aninhado() {
        assertToStringRedigido(listOf(grupo), *segredos)
        assertToStringRedigido(Pair(grupo, selado), *segredos)
        assertToStringRedigido(Alteracao.Aplicar(grupo, Unit), *segredos)
        assertToStringRedigido(ResultadoGrupo.Ok(grupo), *segredos)
        assertToStringRedigido(mapOf("a" to selado), *segredos)
    }

    @Test
    fun toString_nao_vaza_a_troca_nem_aninhada_no_grupo_de_leitura() {
        // TASK-017 (E2): data, local e valor nunca entram num `toString`, que vai parar em log e relatório de teste.
        assertToStringRedigido(troca, *segredos)
        assertToStringRedigido(grupo.paraLeitura(), "Praia Secreta", "2031-07-19", "98765")
        assertToStringRedigido(listOf(troca), *segredos)
        assertToStringRedigido(ResultadoGrupo.Ok(troca), *segredos)
        assertToStringRedigido(LeituraDoValor.Reais(98_765L), "98765", "98.765")
    }

    @Test
    fun toString_nao_vaza_CredencialPin() = assertToStringRedigido(credencial, *segredos)

    @Test
    fun toString_nao_vaza_TentativasPin() = assertToStringRedigido(selado.tentativas.getValue("id-ana"), *segredos)

    @Test
    fun toString_nao_vaza_MarcaMonotonica() = assertToStringRedigido(marca, *segredos)

    @Test
    fun toString_nao_vaza_o_resultado_de_refazer_o_sorteio() {
        // TASK-019: refazer devolve só Unit ou o erro; o grupo dentro da alteração segue redigido.
        assertToStringRedigido(grupo.refazerSorteio(agora = 9L), *segredos)
        assertToStringRedigido(grupo.copy(sorteio = null).refazerSorteio(agora = 9L), *segredos)
        assertToStringRedigido(ResultadoGrupo.Erro(ErroGrupo.GrupoNaoSorteado), *segredos)
    }

    @Test
    fun o_toString_do_modelo_de_leitura_nao_traz_pares_nem_seed() {
        val leitura = grupo.paraLeitura().toString()

        assertFalse(leitura.contains("123456789"))
        assertFalse(leitura.contains("pares"))
        assertFalse(leitura.contains("seed"))
    }

    @Test
    fun a_igualdade_do_grupo_completo_conta_o_sorteio() {
        assertTrue(grupo == grupo.copy())
        assertFalse(grupo == grupo.copy(sorteio = selado.copy(seed = 1L)))
    }

    @Test
    fun toString_nao_vaza_os_tipos_do_pin_para_rever() {
        val tentativas = TentativasPin(erros = 2, ultimoErro = marca)
        val avaliacao = PoliticaDeBloqueio.avaliar(tentativas, marca)

        assertToStringRedigido(avaliacao, *segredos, "4242", "777888")
        assertToStringRedigido(EstadoDoBloqueio.Bloqueado(marca), *segredos, "4242", "777888")
        assertToStringRedigido(TentativaDePin.Bloqueada(marca), *segredos, "4242", "777888")
        assertToStringRedigido(TentativaDePin.Contada(credencial, EstadoDoBloqueio.Livre(2)), *segredos)
        val contada = TentativaDePin.Contada(credencial, EstadoDoBloqueio.Livre(1))
        assertToStringRedigido(Alteracao.Aplicar(grupo, contada), *segredos)
    }
}
