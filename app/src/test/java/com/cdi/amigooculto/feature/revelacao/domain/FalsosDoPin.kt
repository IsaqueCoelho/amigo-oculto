package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica

/** Fakes do PIN para os testes de domínio e de módulo: sem hash lento, sem relógio de verdade. Só PINs fictícios. */

/** O PIN sentinela dos testes: `2468` não é um dos 114 óbvios, e nenhum documento pode conter esses dígitos. */
const val PIN_SENTINELA = "2468"

fun pinDe(texto: String): Pin = requireNotNull(Pin.de(texto)) { "PIN de teste inválido" }

/**
 * O relógio monotônico dos testes: o teste decide o [boot] e os [ms], e o relógio nunca anda sozinho. Reiniciar o
 * aparelho é [reiniciar]. Contar as leituras mostra quem o consultou.
 */
class RelogioMonotonicoFalso(var boot: Int = 1, var ms: Long = 10_000L) : RelogioMonotonico {
    var leituras = 0
        private set

    override fun agora(): MarcaMonotonica {
        leituras++
        return MarcaMonotonica(boot, ms)
    }

    /** Passam [ms] milissegundos no mesmo boot. */
    fun avancar(ms: Long) {
        this.ms += ms
    }

    /** O aparelho reiniciou: outro boot, e o relógio recomeça perto de zero. */
    fun reiniciar(novoBoot: Int = boot + 1, msDesdeOBoot: Long = 500L) {
        boot = novoBoot
        ms = msDesdeOBoot
    }
}

/**
 * Um [HasherDePin] sem custo: a credencial é uma função reversível dos dígitos que **não contém** os dígitos em
 * UTF-8 nem em UTF-16 (cada dígito vira um byte fora do ASCII). Conta as chamadas e deixa o teste observar o momento
 * da conferência ([aoConferir], que pode suspender) ou fazê-la falhar ([falhaAoCriar], [falhaAoConferir]).
 */
class HasherDePinFalso : HasherDePin {
    var criacoes = 0
        private set
    var conferencias = 0
        private set
    var aoCriar: suspend () -> Unit = {}
    var aoConferir: suspend () -> Unit = {}
    var falhaAoCriar: Throwable? = null
    var falhaAoConferir: Throwable? = null

    override suspend fun criar(pin: Pin): CredencialPin {
        criacoes++
        aoCriar()
        falhaAoCriar?.let { throw it }
        return CredencialPin(hash = hashDe(pin), sal = SAL_FIXO.copyOf(), iteracoes = ITERACOES_FALSAS)
    }

    override suspend fun confere(pin: Pin, credencial: CredencialPin): Boolean {
        conferencias++
        aoConferir()
        falhaAoConferir?.let { throw it }
        return credencial.hash.contentEquals(hashDe(pin))
    }

    /** A credencial que este hasher criaria para [texto], sem contar uma criação. */
    fun credencialDe(texto: String): CredencialPin =
        CredencialPin(hash = hashDe(pinDe(texto)), sal = SAL_FIXO.copyOf(), iteracoes = ITERACOES_FALSAS)

    private fun hashDe(pin: Pin): ByteArray {
        val digitos = pin.paraChars()
        return ByteArray(TAMANHO) { indice -> (DESLOCAMENTO + digitos[indice % digitos.size].code - '0'.code).toByte() }
    }

    private companion object {
        const val TAMANHO = 32
        const val DESLOCAMENTO = 0xC8 // bytes 0xC8..0xD1: negativos, nunca um dígito ASCII
        const val ITERACOES_FALSAS = 1
        val SAL_FIXO = ByteArray(16) { (0xA0 + it).toByte() }
    }
}
