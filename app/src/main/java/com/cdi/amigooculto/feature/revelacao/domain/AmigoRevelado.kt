package com.cdi.amigooculto.feature.revelacao.domain

/**
 * O amigo oculto de quem acabou de revelar (ADR-4): o único dado secreto que chega à apresentação, e só depois de a
 * revelação ter sido gravada. O [toString] é redigido: este tipo viaja dentro de `Alteracao.Aplicar` e de
 * `ResultadoGrupo.Ok`, que são `data class` genéricos e imprimiriam o nome em log, em exceção e em relatório (T6).
 * Não é `data class` de propósito: sem `copy` nem `componentN` que espalhem o nome.
 */
class AmigoRevelado(val nome: String) {
    override fun equals(other: Any?): Boolean = other is AmigoRevelado && other.nome == nome

    override fun hashCode(): Int = nome.hashCode()

    override fun toString(): String = "AmigoRevelado(redigido)"
}
