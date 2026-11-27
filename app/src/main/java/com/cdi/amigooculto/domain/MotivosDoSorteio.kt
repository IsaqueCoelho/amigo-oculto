package com.cdi.amigooculto.domain

import java.text.Normalizer

/**
 * Redação dos `Falha.motivo` do [Sorteador] (DESIGN.md → "Falha.motivo — voz e redação" e "Formatos e plurais").
 * O domínio monta o texto com `Participante.nome`; a tela só exibe.
 *
 * Quando há mais de um candidato a `{X}`, `{S}` ou `{N(S)}`, os nomes saem em ordem alfabética (A→Z, sem
 * diferenciar caixa nem acento, desempate pelo id), para o texto não depender da ordem da lista nem do sorteio.
 */
internal object MotivosDoSorteio {
    private const val NOMES_POR_EXTENSO = 3

    fun menosDeDuasPessoas(): String = "Precisa de pelo menos 2 pessoas para sortear."

    fun idsRepetidos(): String = "Tem alguém repetido na lista. Confira os nomes e tente de novo."

    /** Alguém sem nenhuma opção de quem tirar; [candidatos] são todos os que estão assim. */
    fun semOpcao(candidatos: List<Participante>): String {
        val x = primeiroPorNome(candidatos)
        return "Com essas restrições, $x não tem ninguém para tirar. Desmarque uma dupla de $x ou chame mais gente."
    }

    /** Alguém que ninguém pode tirar; [candidatos] são todos os que estão assim. */
    fun ninguemPodeTirar(candidatos: List<Participante>): String {
        val x = primeiroPorNome(candidatos)
        return "Com essas restrições, ninguém pode tirar $x. Desmarque uma dupla de $x ou chame mais gente."
    }

    /** Testemunha de Hall: [doadores] (S) só podem tirar [tirados] (N(S)), que são menos que eles. */
    fun grupoTravado(doadores: List<Participante>, tirados: List<Participante>): String {
        val s = listaDeNomes(nomesEmOrdem(doadores), "e")
        val ns = listaDeNomes(nomesEmOrdem(tirados), "ou")
        return "$s só podem tirar $ns, e cada pessoa só pode ser tirada uma vez. " +
            "Desmarque uma dupla de um deles ou chame mais gente."
    }

    /**
     * "Ana" · "Ana e Beto" · "Ana, Beto e Carla" · 4 ou mais: "Ana, Beto, Carla e mais 2 pessoas".
     * [conjuncao] é "e" (conjunto S) ou "ou" (conjunto N(S)).
     */
    fun listaDeNomes(nomes: List<String>, conjuncao: String): String = when {
        nomes.size == 1 -> nomes.single()
        nomes.size <= NOMES_POR_EXTENSO -> "${nomes.dropLast(1).joinToString(", ")} $conjuncao ${nomes.last()}"
        else -> {
            val restantes = nomes.size - NOMES_POR_EXTENSO
            val pessoas = if (restantes == 1) "1 pessoa" else "$restantes pessoas"
            "${nomes.take(NOMES_POR_EXTENSO).joinToString(", ")} $conjuncao mais $pessoas"
        }
    }

    private fun primeiroPorNome(candidatos: List<Participante>): String = nomesEmOrdem(candidatos).first()

    private fun nomesEmOrdem(pessoas: List<Participante>): List<String> =
        pessoas.sortedWith(compareBy<Participante> { chaveDeNome(it.nome) }.thenBy { it.id }).map { it.nome }

    /** Minúsculas e sem acento: "Álvaro" fica ao lado de "Alvaro", não depois de "Zé". */
    private fun chaveDeNome(nome: String): String = Normalizer.normalize(nome, Normalizer.Form.NFD)
        .filter { it.category != CharCategory.NON_SPACING_MARK }
        .lowercase()
}
