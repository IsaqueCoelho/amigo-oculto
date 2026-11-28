package com.cdi.amigooculto.feature.grupo.domain

import java.time.LocalDate

/** Tamanho máximo do local da troca, em caracteres (tela 2: 0–60). */
const val TAMANHO_MAXIMO_DO_LOCAL = 60

/** Valor sugerido máximo, em centavos: R$ 99.999,00 (tela 2: 0 < valor ≤ 99.999). */
const val VALOR_MAXIMO_EM_CENTAVOS = 9_999_900L

/**
 * A troca do grupo (O5): quando, onde e quanto custa o presente. Tudo é opcional e **público**: não é segredo, mas
 * é dado pessoal (o local pode ser a casa de alguém), então o [toString] é redigido e nunca vai a log (T6).
 *
 * A [data] é qualquer data, passada ou não: o aviso "Essa data já passou." é só da tela. O [local] e o
 * [valorCentavos] são validados e limpos pelo domínio ao criar ou editar o grupo ([validarTroca]); aqui são só
 * o que a pessoa combinou.
 */
data class Troca(val data: LocalDate? = null, val local: String? = null, val valorCentavos: Long? = null) {
    /** Nada combinado: não vale guardar. */
    val vazia: Boolean get() = data == null && local == null && valorCentavos == null

    override fun toString(): String = "Troca(redigido)"
}

/**
 * Limpa e valida a [troca] de um grupo. O local passa pela mesma limpeza dos nomes (NFC, sem caracteres de controle
 * nem de formato, espaços colapsados, sem espaço nas pontas) e tem de caber em [TAMANHO_MAXIMO_DO_LOCAL]; o valor
 * tem de ser maior que zero e no máximo [VALOR_MAXIMO_EM_CENTAVOS]. O que ficar vazio some: uma troca sem nada vira
 * `null`. Qualquer data vale.
 */
internal fun validarTroca(troca: Troca?): ResultadoGrupo<Troca?> {
    if (troca == null) return ResultadoGrupo.Ok(null)
    val local = troca.local?.let { NomeNormalizado.textoLimpo(it) }?.takeIf { it.isNotEmpty() }
    val valor = troca.valorCentavos
    return when {
        local != null && local.codePointCount(0, local.length) > TAMANHO_MAXIMO_DO_LOCAL ->
            ResultadoGrupo.Erro(ErroGrupo.LocalInvalido)

        valor != null && (valor <= 0L || valor > VALOR_MAXIMO_EM_CENTAVOS) ->
            ResultadoGrupo.Erro(ErroGrupo.ValorInvalido)

        else -> ResultadoGrupo.Ok(Troca(troca.data, local, valor).takeUnless { it.vazia })
    }
}

/** O que o texto do campo "Valor sugerido" quer dizer. */
sealed interface LeituraDoValor {
    /** Campo vazio: sem valor combinado. */
    data object Vazio : LeituraDoValor

    /** Um valor entre R$ 0,01 e R$ 99.999,00, em [centavos]. */
    data class Reais(val centavos: Long) : LeituraDoValor {
        override fun toString(): String = "Reais(redigido)"
    }

    /** Não é um valor: fora do formato, zero ou acima de R$ 99.999. */
    data object Invalido : LeituraDoValor
}

private const val CENTAVOS_POR_REAL = 100L

private val FORMATO_DO_VALOR = Regex("""^(\d{1,2}\.?\d{3}|\d{1,5})(,(\d{1,2}))?$""")

/**
 * Lê o texto do campo de valor (tela 2): dígitos e, no máximo, uma vírgula com até 2 casas, com ponto de milhar
 * opcional ("1.200", "49,90", "50"). Sem arredondar nem aceitar o que não é número exato: "0", "100000" e "1,234" são
 * [LeituraDoValor.Invalido].
 */
fun lerValorEmReais(texto: String): LeituraDoValor {
    val limpo = texto.filterNot { it.isWhitespace() }
    val partes = FORMATO_DO_VALOR.matchEntire(limpo)?.groupValues
    return when {
        limpo.isEmpty() -> LeituraDoValor.Vazio

        partes == null -> LeituraDoValor.Invalido

        else -> {
            val reais = partes[1].replace(".", "").toLong()
            val centavos = partes[3].padEnd(2, '0').toLong()
            val total = reais * CENTAVOS_POR_REAL + centavos
            if (total in 1..VALOR_MAXIMO_EM_CENTAVOS) LeituraDoValor.Reais(total) else LeituraDoValor.Invalido
        }
    }
}
