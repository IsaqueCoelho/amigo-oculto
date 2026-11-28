package com.cdi.amigooculto

import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonico
import java.util.concurrent.atomic.AtomicLong

/**
 * O [RelogioMonotonico] do e2e (TASK-023, ADR-13): anda só quando o teste manda. Assim o bloqueio de 30 s do Rever
 * acaba em [avancar], sem o teste esperar o tempo passar, e nada do relógio de parede (que o teste também mexe) o
 * alcança. O [boot] é fixo: reiniciar o aparelho é caso do tier unitário.
 */
class RelogioMonotonicoFalso(private val boot: Int = BOOT_DO_TESTE, inicioMs: Long = INICIO_MS) : RelogioMonotonico {
    private val ms = AtomicLong(inicioMs)

    override fun agora(): MarcaMonotonica = MarcaMonotonica(boot = boot, ms = ms.get())

    /** Faz passar [milissegundos] para quem consulta o relógio. */
    fun avancar(milissegundos: Long) {
        ms.addAndGet(milissegundos)
    }

    private companion object {
        const val BOOT_DO_TESTE = 7
        const val INICIO_MS = 1_000_000L
    }
}
