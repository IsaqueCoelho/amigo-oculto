package com.cdi.amigooculto.testutil

import com.cdi.amigooculto.domain.FalhaArmazenamento
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.GrupoRepositorio
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.update
import java.time.Clock
import java.time.Instant
import java.time.ZoneOffset

/** Repositório em memória para testes, com falhas controláveis. */
class FakeGrupoRepositorio(vararg iniciais: Grupo) : GrupoRepositorio {
    val grupos = MutableStateFlow(iniciais.toList())
    var falharLeitura = false
    var falharEscrita = false

    override fun observarGrupos(): Flow<List<Grupo>> = flow {
        if (falharLeitura) throw FalhaArmazenamento("leitura")
        grupos.collect { lista -> emit(lista.sortedByDescending { it.criadoEm }) }
    }

    override fun observarGrupo(id: String): Flow<Grupo?> = observarGrupos().map { lista -> lista.firstOrNull { it.id == id } }

    override suspend fun salvar(grupo: Grupo) {
        if (falharEscrita) throw FalhaArmazenamento("escrita")
        grupos.update { lista -> lista.filterNot { it.id == grupo.id } + grupo }
    }

    override suspend fun atualizar(id: String, transformar: (Grupo) -> Grupo): Grupo? {
        if (falharEscrita) throw FalhaArmazenamento("escrita")
        val atual = grupos.value.firstOrNull { it.id == id } ?: return null
        val novo = transformar(atual)
        grupos.update { lista -> lista.map { if (it.id == id) novo else it } }
        return novo
    }

    override suspend fun excluir(id: String) {
        if (falharEscrita) throw FalhaArmazenamento("escrita")
        grupos.update { lista -> lista.filterNot { it.id == id } }
    }

    fun grupo(id: String): Grupo? = grupos.value.firstOrNull { it.id == id }
}

val INSTANTE_TESTE: Instant = Instant.parse("2026-12-01T12:00:00Z")

/** Relógio que só anda quando o teste manda. */
class RelogioTeste(var agora: Instant = INSTANTE_TESTE) : Clock() {
    override fun getZone() = ZoneOffset.UTC
    override fun withZone(zone: java.time.ZoneId?): Clock = this
    override fun instant(): Instant = agora
}
