package com.cdi.amigooculto.feature.revelacao.presentation.passagem

import androidx.compose.runtime.Immutable
import com.cdi.amigooculto.feature.revelacao.domain.Passagem

/** Para onde a Passagem manda quem chegou a ela sem ter o que mostrar. */
enum class DestinoDaPassagem {
    /** N = M: a rodada acabou, o destino é o Fim. */
    Fim,

    /** O grupo não existe (mais), não foi sorteado ou teve o sorteio refeito (RN10): volta ao Grupo. */
    Grupo,
}

/** O recado "Carla já revelou." (tela 9): só o nome de quem já tinha revelado; [serial] o distingue de outro igual. */
@Immutable
data class RecadoJaRevelou(val nome: String, val serial: Int) {
    override fun toString(): String = "RecadoJaRevelou(redigido)"
}

/**
 * O estado da Passagem (tela 7). Só tem o que o modelo de leitura do grupo já mostra: nomes, quem revelou e o N de M;
 * nenhum campo é par ou "quem tirou quem" (ADR-4). [acenderLetreiro] diz que é a primeira vez (ninguém revelou) e o
 * letreiro ainda não acendeu; [recado] e [destino] são eventos de uma vez, consumidos pela tela. O [toString] é
 * redigido como o de todo estado da revelação.
 */
@Immutable
data class PassagemUiState(
    val carregando: Boolean = true,
    val passagem: Passagem? = null,
    val acenderLetreiro: Boolean = false,
    val recado: RecadoJaRevelou? = null,
    val destino: DestinoDaPassagem? = null,
) {
    override fun toString(): String = "PassagemUiState(redigido)"
}
