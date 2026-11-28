package com.cdi.amigooculto.feature.grupo.data

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import java.util.Base64

/**
 * O documento de grupos como vai para o disco (ADR-3, v1): um arquivo JSON, multi-grupo desde a primeira versão.
 * Campo novo e opcional não exige migração; mudança de forma é `versao + 1` com um passo em [MigracaoDoDocumento] e
 * uma fixture nova em `src/test/resources/documento/`. Todos os DTOs têm `toString` redigido: o texto deles iria
 * parar em log, mensagem de exceção e relatório de teste com nomes, seed, pares e hashes (T6).
 */
internal const val VERSAO_DO_DOCUMENTO = 1

/** Algoritmo do hash de PIN gravado em [PinDto.alg] (ADR-13). */
internal const val ALGORITMO_DO_PIN = "pbkdf2-sha256"

@Serializable
internal data class DocumentoDto(val versao: Int = VERSAO_DO_DOCUMENTO, val grupos: List<GrupoDto> = emptyList()) {
    override fun toString(): String = "DocumentoDto(redigido)"
}

@Serializable
internal data class GrupoDto(
    val id: String,
    val nome: String,
    val criadoEm: Long,
    val atualizadoEm: Long,
    val participantes: List<ParticipanteDto> = emptyList(),
    val restricoes: List<RestricaoDto> = emptyList(),
    val troca: TrocaDto? = null,
    val sorteio: SorteioDto? = null,
) {
    override fun toString(): String = "GrupoDto(redigido)"
}

/**
 * A troca do grupo (campo opcional e aditivo do grupo, sem bump de versão: ADR-3): [data] como `yyyy-MM-dd`, o
 * [local] como o domínio o limpou e o [valorCentavos] inteiro. Tudo opcional; sem nada combinado o grupo nem tem a
 * chave `troca`. Público, mas é dado pessoal: o `toString` é redigido (T6).
 */
@Serializable
internal data class TrocaDto(val data: String? = null, val local: String? = null, val valorCentavos: Long? = null) {
    override fun toString(): String = "TrocaDto(redigido)"
}

@Serializable
internal data class ParticipanteDto(val id: String, val nome: String) {
    override fun toString(): String = "ParticipanteDto(redigido)"
}

@Serializable
internal data class RestricaoDto(val quem: String, val naoPodeTirar: String) {
    override fun toString(): String = "RestricaoDto(redigido)"
}

/**
 * O sorteio selado: [seed], [pares] (quem tira → quem foi tirado) e [revelados]. [pins] e [tentativas] são os
 * campos aditivos do PIN (ADR-13) e [vezEmAndamento] o do sinal de revelação interrompida: ausentes em todo documento
 * antigo, e só presentes quando há o que guardar.
 */
@Serializable
internal data class SorteioDto(
    val seed: Long,
    val pares: Map<String, String>,
    val revelados: List<String> = emptyList(),
    val realizadoEm: Long,
    val pins: Map<String, PinDto>? = null,
    val tentativas: Map<String, TentativasDto>? = null,
    val vezEmAndamento: VezEmAndamentoDto? = null,
) {
    override fun toString(): String = "SorteioDto(redigido)"
}

/** O sinal de revelação interrompida (campo aditivo, ausente em todo documento antigo): quem tinha a vez e se tocou. */
@Serializable
internal data class VezEmAndamentoDto(val participanteId: String, val jaTocou: Boolean = false) {
    override fun toString(): String = "VezEmAndamentoDto(redigido)"
}

/** A credencial de um PIN: hash e sal em Base64, e as iterações com que foram feitos (`it`, gravado por credencial). */
@Serializable
internal data class PinDto(
    val alg: String = ALGORITMO_DO_PIN,
    @SerialName("it") val iteracoes: Int,
    val sal: String,
    val hash: String,
) {
    init {
        // Um documento com credencial ilegível é um documento corrompido: o `SerializadorJson` o trata como tal.
        require(iteracoes > 0) { "credencial inválida" }
        require(sal.ehBase64() && hash.ehBase64()) { "credencial inválida" }
    }

    override fun toString(): String = "PinDto(redigido)"

    private fun String.ehBase64() = runCatching { Base64.getDecoder().decode(this) }.isSuccess
}

/** Os erros de PIN de uma pessoa e, se houver, o instante (relógio monotônico) do último: [boot] e [ms] juntos. */
@Serializable
internal data class TentativasDto(val erros: Int, val boot: Int? = null, val ms: Long? = null) {
    override fun toString(): String = "TentativasDto(redigido)"
}
