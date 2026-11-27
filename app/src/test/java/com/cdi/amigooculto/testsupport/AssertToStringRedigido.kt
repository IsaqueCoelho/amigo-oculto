package com.cdi.amigooculto.testsupport

import org.junit.Assert.fail

/**
 * T6: o `toString()` de um tipo secreto (nome sorteado, par, seed, hash, PIN) não pode conter o segredo, porque
 * `toString()` vai parar em log, mensagem de exceção e relatório de teste. Falha se algum dos [segredos] aparecer no
 * `toString()` de [objeto], sem diferenciar maiúsculas de minúsculas (o texto pode vir em outra caixa).
 *
 * Os [segredos] são textos sentinela fictícios, como `"Zé Segredo"` ou `"123456789"`: a pergunta que o teste faz é
 * "o sentinela que eu pus no objeto aparece na sua representação?". Chamar sem segredo, ou com um em branco, falha,
 * porque a verificação passaria sem provar nada.
 */
fun assertToStringRedigido(objeto: Any, vararg segredos: String) {
    require(segredos.isNotEmpty()) { "assertToStringRedigido sem segredo não prova nada" }
    require(segredos.none { it.isBlank() }) { "segredo em branco aparece em qualquer texto: ${segredos.toList()}" }
    val texto = objeto.toString()
    val vazados = segredos.filter { texto.contains(it, ignoreCase = true) }
    if (vazados.isNotEmpty()) {
        // A mensagem cita os sentinelas que vazaram e o tamanho do texto, nunca o texto: não repete o vazamento.
        val tipo = objeto::class.simpleName
        fail("toString() de $tipo vaza ${vazados.size} segredo(s): $vazados (texto de ${texto.length} caracteres)")
    }
}
