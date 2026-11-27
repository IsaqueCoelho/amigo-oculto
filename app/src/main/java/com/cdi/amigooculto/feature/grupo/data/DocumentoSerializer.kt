package com.cdi.amigooculto.feature.grupo.data

import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.JsonTransformingSerializer
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject

/**
 * O serializador do documento: antes de decodificar, leva o JSON lido até [VERSAO_DO_DOCUMENTO] pela corrente de
 * passos de [MigracaoDoDocumento]. Documento de uma versão que o app não sabe migrar é ilegível, e ilegível vira
 * documento vazio na abertura (`ReplaceFileCorruptionHandler`, T15): nenhuma exceção sobe.
 */
internal object DocumentoSerializer : JsonTransformingSerializer<DocumentoDto>(DocumentoDto.serializer()) {
    override fun transformDeserialize(element: JsonElement): JsonElement =
        MigracaoDoDocumento.migrar(element.jsonObject)
}

/**
 * Mudança de forma = `versao + 1` e um passo `migrarDeV<n>` aqui, encadeado antes de decodificar (ADR-3). Campo novo e
 * opcional não passa por aqui: o decodificador já o aceita ausente. Nada a migrar na v1: o gancho existe e é testado
 * com uma corrente de amostra.
 */
internal object MigracaoDoDocumento {
    /** Passo de uma versão para a seguinte, pelo número da versão de origem. Vazio: a v1 é a primeira. */
    val PASSOS: Map<Int, (JsonObject) -> JsonObject> = emptyMap()

    /** Documento sem `versao` é da v1. Passo que falta, ou `versao` que não é um número, é documento ilegível. */
    fun migrar(
        documento: JsonObject,
        passos: Map<Int, (JsonObject) -> JsonObject> = PASSOS,
        versaoAtual: Int = VERSAO_DO_DOCUMENTO,
    ): JsonObject {
        var corrente = documento
        var versao = documento["versao"]?.let { (it as? JsonPrimitive)?.int } ?: 1
        while (versao < versaoAtual) {
            val passo = requireNotNull(passos[versao]) { "sem migração da versão $versao" }
            versao += 1
            corrente = JsonObject(passo(corrente) + ("versao" to JsonPrimitive(versao)))
        }
        return corrente
    }
}
