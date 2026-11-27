package com.cdi.amigooculto.data

import com.cdi.amigooculto.domain.DetalhesTroca
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.PinProtegido
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.Revelacao
import com.cdi.amigooculto.domain.Sorteio
import kotlinx.serialization.Serializable
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime

/** Formato do arquivo salvo no aparelho. [versao] permite migrar o formato no futuro. */
@Serializable
internal data class ArquivoDto(val versao: Int = VERSAO_ATUAL, val grupos: List<GrupoDto> = emptyList()) {
    companion object {
        const val VERSAO_ATUAL = 1
    }
}

@Serializable
internal data class GrupoDto(
    val id: String,
    val nome: String,
    val criadoEm: Long,
    val participantes: List<ParticipanteDto> = emptyList(),
    val restricoes: List<RestricaoDto> = emptyList(),
    val data: String? = null,
    val hora: String? = null,
    val local: String = "",
    val valorSugeridoCentavos: Long? = null,
    val sorteio: SorteioDto? = null,
)

@Serializable
internal data class ParticipanteDto(val id: String, val nome: String)

@Serializable
internal data class RestricaoDto(val quem: String, val naoPodeTirar: String)

@Serializable
internal data class SorteioDto(
    val pares: Map<String, String>,
    val realizadoEm: Long,
    val revelacoes: Map<String, RevelacaoDto> = emptyMap(),
)

@Serializable
internal data class RevelacaoDto(val vistoEm: Long, val pinSal: String? = null, val pinHash: String? = null)

internal fun Grupo.paraDto() = GrupoDto(
    id = id,
    nome = nome,
    criadoEm = criadoEm.toEpochMilli(),
    participantes = participantes.map { ParticipanteDto(it.id, it.nome) },
    restricoes = restricoes.map { RestricaoDto(it.quem, it.naoPodeTirar) },
    data = detalhes.data?.toString(),
    hora = detalhes.hora?.toString(),
    local = detalhes.local,
    valorSugeridoCentavos = detalhes.valorSugeridoCentavos,
    sorteio = sorteio?.let { s ->
        SorteioDto(
            pares = s.pares,
            realizadoEm = s.realizadoEm.toEpochMilli(),
            revelacoes = s.revelacoes.mapValues { (_, r) -> RevelacaoDto(r.vistoEm.toEpochMilli(), r.pin?.sal, r.pin?.hash) },
        )
    },
)

internal fun GrupoDto.paraDominio() = Grupo(
    id = id,
    nome = nome,
    criadoEm = Instant.ofEpochMilli(criadoEm),
    participantes = participantes.map { Participante(it.id, it.nome) },
    restricoes = restricoes.map { Restricao(it.quem, it.naoPodeTirar) },
    detalhes = DetalhesTroca(
        data = data?.let(LocalDate::parse),
        hora = hora?.let(LocalTime::parse),
        local = local,
        valorSugeridoCentavos = valorSugeridoCentavos,
    ),
    sorteio = sorteio?.let { s ->
        Sorteio(
            pares = s.pares,
            realizadoEm = Instant.ofEpochMilli(s.realizadoEm),
            revelacoes = s.revelacoes.mapValues { (_, r) ->
                val pin = if (r.pinSal != null && r.pinHash != null) PinProtegido(r.pinSal, r.pinHash) else null
                Revelacao(Instant.ofEpochMilli(r.vistoEm), pin)
            },
        )
    },
)
