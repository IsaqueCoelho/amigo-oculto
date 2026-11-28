package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.runtime.Immutable
import java.time.LocalDate

/** A situação do grupo como a tela a mostra (chip de status do cartão). */
enum class SituacaoDoCartao { Montando, Sorteado, Concluido }

/**
 * O que o cartão de "Meus grupos" mostra de um grupo: nome, contagem, situação, "N de M" e, se combinadas, a data e o
 * local da troca (o valor sugerido só aparece no Grupo). Nunca um par (ADR-4): o modelo de leitura `Grupo` já não tem
 * pares, e este resumo só guarda números e o que é público.
 */
@Immutable
data class GrupoResumo(
    val id: String,
    val nome: String,
    val pessoas: Int,
    val situacao: SituacaoDoCartao,
    val revelaram: Int,
    val dataDaTroca: LocalDate? = null,
    val localDaTroca: String? = null,
)

/**
 * O estado de "Meus grupos" (tela 1). [carregando] vale até o documento chegar: nenhum quadro da tela aparece antes
 * disso (o splash cobre). [grupos] vem do mais recente para o mais antigo. [grupoApagado] é o nome do grupo que acabou
 * de ser apagado no Grupo, para o aviso "Família 2026 foi apagado." (só o nome, que já aparecia no cartão).
 */
@Immutable
data class ListaGruposUiState(
    val carregando: Boolean = true,
    val grupos: List<GrupoResumo> = emptyList(),
    val grupoApagado: String? = null,
) {
    /** Primeira vez (nenhum grupo; documento corrompido também chega aqui). */
    val primeiraVez: Boolean get() = !carregando && grupos.isEmpty()
}
