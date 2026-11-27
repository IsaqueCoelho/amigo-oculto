package com.cdi.amigooculto.domain

/**
 * Contrato do sorteio. Não mude assinaturas, nomes nem o pacote deste arquivo:
 * ele é o ponto de contato usado para avaliar o app.
 */

/** Uma pessoa do grupo. [id] é único dentro do grupo; [nome] é o texto digitado pelo usuário. */
data class Participante(val id: String, val nome: String)

/** "[quem] não pode tirar [naoPodeTirar]". Os dois campos são ids de [Participante]. */
data class Restricao(val quem: String, val naoPodeTirar: String)

sealed interface ResultadoSorteio {
    /** [pares] liga o id de quem tira ao id de quem foi tirado. */
    data class Sucesso(val pares: Map<String, String>) : ResultadoSorteio

    /** O sorteio não pôde ser feito. [motivo] é uma mensagem para o usuário, em português. */
    data class Falha(val motivo: String) : ResultadoSorteio
}

/**
 * Recebe os participantes e as restrições de um grupo e devolve o sorteio.
 * É a única fonte das regras do sorteio: o app não sorteia por nenhum outro caminho.
 * O mesmo [seed] com a mesma entrada produz o mesmo resultado.
 */
interface Sorteador {
    fun sortear(
        participantes: List<Participante>,
        restricoes: List<Restricao>,
        seed: Long,
    ): ResultadoSorteio
}

/** Ponto de criação usado pelo app e pelos testes. */
object SorteadorProvider {
    fun criar(): Sorteador = TODO("Implementar o Sorteador")
}
