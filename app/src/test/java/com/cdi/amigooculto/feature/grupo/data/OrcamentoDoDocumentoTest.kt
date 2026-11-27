package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.core.storage.DataStoreDocumentStore
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.SorteioSelado
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.UUID

/** ADR-3: o documento cabe em 256 KB com 20 grupos de 50 pessoas já sorteados (ids UUID, nomes de 24 caracteres). */
class OrcamentoDoDocumentoTest {
    private val orcamento = 256 * 1024

    private fun grupoGrande(indice: Int, revelados: Int): GrupoCompleto {
        val participantes = List(50) { Participante(UUID.randomUUID().toString(), "Participante número ${it + 100}") }
        return GrupoCompleto(
            id = UUID.randomUUID().toString(),
            nome = "Grupo número $indice do amigo oculto",
            criadoEm = 1_764_000_000_000L,
            atualizadoEm = 1_764_000_000_000L,
            participantes = participantes,
            restricoes = emptyList(),
            sorteio = SorteioSelado(
                seed = Long.MIN_VALUE + indice,
                pares = participantes.indices.associate {
                    participantes[it].id to participantes[(it + 1) % participantes.size].id
                },
                realizadoEm = 1_764_000_000_000L,
                revelados = participantes.take(revelados).map { it.id }.toSet(),
            ),
        )
    }

    private fun tamanho(revelados: Int): Int {
        val documento = DocumentoDto(grupos = List(20) { grupoGrande(it, revelados).paraDto() })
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
}
