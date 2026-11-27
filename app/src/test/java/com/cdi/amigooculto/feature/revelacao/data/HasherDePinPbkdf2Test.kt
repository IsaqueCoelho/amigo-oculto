package com.cdi.amigooculto.feature.revelacao.data

import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import com.cdi.amigooculto.feature.revelacao.domain.pinDe
import kotlinx.coroutines.asCoroutineDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.nio.ByteBuffer
import java.security.SecureRandom
import java.util.concurrent.Executors
import javax.crypto.Mac
import javax.crypto.spec.SecretKeySpec

/** ADR-13, T21, T22, MASVS-CRYPTO-1: o PBKDF2 do PIN para rever: o padrão, o vetor da RFC e o sal por credencial. */
class HasherDePinPbkdf2Test {
    private val pin = pinDe(PIN_SENTINELA)

    /** Um `SecureRandom` previsível: preenche com [valor], e guarda a thread que o chamou. */
    private class AleatorioFixo(private val valor: Int) : SecureRandom() {
        var thread: String? = null
        var chamadas = 0

        override fun nextBytes(bytes: ByteArray) {
            thread = Thread.currentThread().name
            chamadas++
            bytes.fill(valor.toByte())
        }
    }

    /**
     * PBKDF2-HMAC-SHA256 escrito à mão sobre `Mac("HmacSHA256")`: o laço de reserva do ADR-13, como oráculo. Fixa o
     * provedor da JDK (`SunJCE`): o Robolectric põe o Conscrypt na frente na mesma JVM e a JDK não o verifica.
     */
    private fun pbkdf2ComMac(senha: ByteArray, sal: ByteArray, iteracoes: Int, tamanho: Int): ByteArray {
        val mac = Mac.getInstance("HmacSHA256", "SunJCE").apply { init(SecretKeySpec(senha, "HmacSHA256")) }
        val saida = ByteArray(tamanho)
        var copiados = 0
        var bloco = 1
        while (copiados < tamanho) {
            mac.update(sal)
            val indice = ByteBuffer.allocate(4).putInt(bloco).array()
            var u = mac.doFinal(indice)
            val t = u.copyOf()
            repeat(iteracoes - 1) {
                u = mac.doFinal(u)
                for (i in t.indices) t[i] = (t[i].toInt() xor u[i].toInt()).toByte()
            }
            val usados = minOf(t.size, tamanho - copiados)
            t.copyInto(saida, copiados, 0, usados)
            copiados += usados
            bloco++
        }
        return saida
    }

    private fun hex(bytes: ByteArray) = bytes.joinToString("") { "%02x".format(it) }

    @Test
    fun vetor_da_rfc_7914_secao_11_com_uma_iteracao() {
        val senha = "passwd".toCharArray()
        val derivado = HasherDePinPbkdf2.derivar(senha, "salt".toByteArray(), iteracoes = 1, bytes = 64)

        assertEquals(
            "55ac046e56e3089fec1691c22544b605f94185216dde0465e68b9d57c20dacbc49ca9cccf179b645991664b39d77ef3" +
                "17c71b845b1e30bd509112041d3a19783",
            hex(derivado),
        )
    }

    @Test
    fun o_laco_de_reserva_sobre_mac_da_o_mesmo_vetor_e_o_mesmo_hash() {
        val rfc = pbkdf2ComMac("passwd".toByteArray(), "salt".toByteArray(), iteracoes = 1, tamanho = 64)
        val sal = ByteArray(16) { (it * 3).toByte() }

        assertEquals(hex(HasherDePinPbkdf2.derivar("passwd".toCharArray(), "salt".toByteArray(), 1, 64)), hex(rfc))
        assertArrayEquals(
            pbkdf2ComMac(PIN_SENTINELA.toByteArray(), sal, iteracoes = 5_000, tamanho = 32),
            HasherDePinPbkdf2.derivar(PIN_SENTINELA.toCharArray(), sal, iteracoes = 5_000, bytes = 32),
        )
    }

    @Test
    fun o_padrao_e_600_000_iteracoes_sal_de_16_bytes_do_secure_random_e_saida_de_32() = runTest {
        val aleatorio = AleatorioFixo(valor = 7)

        val credencial = HasherDePinPbkdf2(aleatorio = aleatorio).criar(pin)

        assertEquals(600_000, HasherDePinPbkdf2.ITERACOES_PADRAO)
        assertEquals("o padrão do construtor, não só a constante", 600_000, credencial.iteracoes)
        assertEquals(16, credencial.sal.size)
        assertArrayEquals(ByteArray(16) { 7 }, credencial.sal)
        assertEquals(1, aleatorio.chamadas)
        assertEquals(32, credencial.hash.size)
        assertArrayEquals(
            "o hash é PBKDF2-HMAC-SHA256 com 600 000 iterações do sal e do PIN",
            pbkdf2ComMac(PIN_SENTINELA.toByteArray(), credencial.sal, iteracoes = 600_000, tamanho = 32),
            credencial.hash,
        )
    }

    @Test
    fun sal_unico_por_credencial() = runTest {
        val hasher = HasherDePinPbkdf2(iteracoes = 1_000)

        val a = hasher.criar(pin)
        val b = hasher.criar(pin)

        assertNotEquals("dois sais iguais para o mesmo PIN", a.sal.toList(), b.sal.toList())
        assertNotEquals("dois hashes iguais para o mesmo PIN", a.hash.toList(), b.hash.toList())
        assertNotEquals(a, b)
    }

    @Test
    fun confere_o_pin_certo_e_recusa_os_errados() = runTest {
        val hasher = HasherDePinPbkdf2(iteracoes = 1_000)
        val credencial = hasher.criar(pin)

        assertTrue(hasher.confere(pin, credencial))
        for (errado in listOf("2469", "2478", "1468", "8642", "0000")) {
            assertFalse("$errado não pode conferir", hasher.confere(pinDe(errado), credencial))
        }
    }

    @Test
    fun a_conferencia_usa_as_iteracoes_gravadas_na_credencial() = runTest {
        val antigo = HasherDePinPbkdf2(iteracoes = 2_000).criar(pin)
        val maisNovo = HasherDePinPbkdf2(iteracoes = 3_000)

        assertEquals(2_000, antigo.iteracoes)
        assertTrue("subir o padrão depois não invalida o que já foi gravado", maisNovo.confere(pin, antigo))
        val outraIteracao = CredencialPin(antigo.hash, antigo.sal, iteracoes = 2_001)
        assertFalse("a credencial que diz outro número de iterações não confere", maisNovo.confere(pin, outraIteracao))
    }

    @Test
    fun o_hash_roda_no_dispatcher_injetado_e_nao_na_thread_do_chamador() = runTest {
        val executor = Executors.newSingleThreadExecutor { Thread(it, "hasher-de-teste") }
        try {
            val aleatorio = AleatorioFixo(valor = 1)

            HasherDePinPbkdf2(aleatorio, executor.asCoroutineDispatcher(), iteracoes = 10).criar(pin)

            assertEquals("hasher-de-teste", aleatorio.thread)
        } finally {
            executor.shutdown()
        }
    }

    @Test
    fun excecao_do_provedor_nao_carrega_o_pin() = runTest {
        val hasher = HasherDePinPbkdf2(iteracoes = 0)

        val erro = runCatching { hasher.criar(pin) }.exceptionOrNull()!!

        assertFalse(erro.stackTraceToString().contains(PIN_SENTINELA))
        assertFalse(erro.message.orEmpty().contains(PIN_SENTINELA))
    }

    @Test
    fun excecao_do_provedor_por_credencial_ilegivel_nao_carrega_o_pin() = runTest {
        val hasher = HasherDePinPbkdf2(iteracoes = 1_000)
        val ilegivel = CredencialPin(ByteArray(32), ByteArray(0), iteracoes = 1_000)

        val erro = runCatching { hasher.confere(pin, ilegivel) }.exceptionOrNull()!!

        assertFalse(erro.stackTraceToString().contains(PIN_SENTINELA))
    }

    @Test
    fun a_credencial_devolvida_nao_traz_o_pin_em_claro() = runTest {
        val credencial = HasherDePinPbkdf2(iteracoes = 1_000).criar(pin)

        assertFalse(credencial.toString().contains(PIN_SENTINELA))
        assertFalse(String(credencial.hash, Charsets.ISO_8859_1).contains(PIN_SENTINELA))
        assertFalse(String(credencial.sal, Charsets.ISO_8859_1).contains(PIN_SENTINELA))
    }
}
