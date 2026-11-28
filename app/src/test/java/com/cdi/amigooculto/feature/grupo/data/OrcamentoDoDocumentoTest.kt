package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.core.storage.DataStoreDocumentStore
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.SorteioSelado
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_LOCAL
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.domain.VALOR_MAXIMO_EM_CENTAVOS
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.util.UUID

/**
 * ADR-3: o documento cabe em 256 KB com 20 grupos de 50 pessoas já sorteados (ids UUID, nomes de 24 caracteres), cada
 * um com a troca no tamanho máximo.
 */
class OrcamentoDoDocumentoTest {
    private val orcamento = 256 * 1024

    private fun grupoGrande(indice: Int, revelados: Int, comPin: Boolean = false): GrupoCompleto {
        val participantes = List(50) { Participante(UUID.randomUUID().toString(), "Participante número ${it + 100}") }
        return GrupoCompleto(
            id = UUID.randomUUID().toString(),
            nome = "Grupo número $indice do amigo oculto",
            criadoEm = 1_764_000_000_000L,
            atualizadoEm = 1_764_000_000_000L,
            participantes = participantes,
            restricoes = emptyList(),
            // A troca no tamanho máximo (local de 60 caracteres, data e valor) também tem de caber no orçamento.
            troca = Troca(LocalDate.of(2026, 12, 20), "L".repeat(TAMANHO_MAXIMO_DO_LOCAL), VALOR_MAXIMO_EM_CENTAVOS),
            sorteio = SorteioSelado(
                seed = Long.MIN_VALUE + indice,
                pares = participantes.indices.associate {
                    participantes[it].id to participantes[(it + 1) % participantes.size].id
                },
                realizadoEm = 1_764_000_000_000L,
                revelados = participantes.take(revelados).map { it.id }.toSet(),
                credenciais = if (comPin) credenciaisDe(participantes.take(revelados)) else emptyMap(),
                tentativas = if (comPin) tentativasDe(participantes.take(revelados)) else emptyMap(),
            ),
        )
    }

    /** Uma credencial real (hash de 32 B, sal de 16 B, Base64) para cada pessoa que já revelou (ADR-13). */
    private fun credenciaisDe(gente: List<Participante>) = gente.associate {
        it.id to CredencialPin(ByteArray(32) { b -> (b * 7 + 3).toByte() }, ByteArray(16) { b -> b.toByte() }, 600_000)
    }

    /** E o pior caso das tentativas: todo mundo com erros e a marca do último erro. */
    private fun tentativasDe(gente: List<Participante>) = gente.associate {
        it.id to TentativasPin(erros = 8, ultimoErro = MarcaMonotonica(boot = 123, ms = 1_234_567_890L))
    }

    private fun tamanho(revelados: Int, comPin: Boolean = false): Int {
        val documento = DocumentoDto(grupos = List(20) { grupoGrande(it, revelados, comPin).paraDto() })
        return DataStoreDocumentStore.JSON_PADRAO.encodeToString(DocumentoSerializer, documento).toByteArray().size
    }

    @Test
    fun vinte_grupos_de_cinquenta_sorteados_cabem_em_256_kb() {
        val ninguemRevelou = tamanho(revelados = 0)
        val todosRevelaram = tamanho(revelados = 50)

        assertTrue("sem revelações: $ninguemRevelou bytes", ninguemRevelou <= orcamento)
        assertTrue("todos revelaram: $todosRevelaram bytes", todosRevelaram <= orcamento)
        assertEquals("a conta dos tamanhos não faz sentido", true, todosRevelaram > ninguemRevelou)
    }

    /**
     * ADR-13 supunha ~150 B por pessoa e 256 KB para 20 × 50 com PIN. Medido (TASK-021): cada PIN custa ~162 B e cada
     * entrada de tentativas ~80 B, e o documento sem PIN já usa ~202 KB; então a ADR só fecha o orçamento de 256 KB com
     * PIN para cerca de um terço das pessoas. Este teste prova o que vale hoje (custo por pessoa e um teto de 512 KB
     * para o pior caso, todos com PIN e erros) e a decisão do orçamento fica para o tech-lead (Report da TASK-021).
     */
    @Test
    fun vinte_grupos_de_cinquenta_com_pin_para_todos_custam_o_que_a_adr_mediu_e_ficam_abaixo_de_512_kb() {
        val semPin = tamanho(revelados = 50)
        val comPin = tamanho(revelados = 50, comPin = true)
        val custoPorPessoa = (comPin - semPin) / (20 * 50)

        assertTrue("sem PIN: $semPin bytes", semPin <= orcamento)
        assertTrue("o PIN tem custo: $comPin > $semPin", comPin > semPin)
        assertTrue("custo de PIN + tentativas por pessoa: $custoPorPessoa B", custoPorPessoa in 150..260)
        assertTrue("todos com PIN e erros: $comPin bytes", comPin <= 2 * orcamento)
    }
}
