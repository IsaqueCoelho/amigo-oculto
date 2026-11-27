package com.cdi.amigooculto.feature.revelacao.data

import android.content.ContentResolver
import android.content.Context
import android.os.SystemClock
import android.provider.Settings
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonico

/**
 * O [RelogioMonotonico] do aparelho (ADR-13, T24): os milissegundos de [SystemClock.elapsedRealtime] (contam o sono,
 * não andam para trás e não obedecem à hora do sistema nem ao fuso) mais o `BOOT_COUNT` de [Settings.Global] (quantas
 * vezes o aparelho ligou), que diz se duas marcas são do mesmo boot. Nenhuma das duas leituras pede permissão.
 * Relógio de parede nunca entra aqui. Se o `BOOT_COUNT` não puder ser lido, o boot da marca é [BOOT_ILEGIVEL].
 */
internal class RelogioMonotonicoAndroid(private val resolver: ContentResolver) : RelogioMonotonico {
    constructor(contexto: Context) : this(contexto.contentResolver)

    override fun agora(): MarcaMonotonica = MarcaMonotonica(boot = lerBoot(), ms = SystemClock.elapsedRealtime())

    private fun lerBoot(): Int = try {
        Settings.Global.getInt(resolver, Settings.Global.BOOT_COUNT, BOOT_ILEGIVEL)
    } catch (_: SecurityException) {
        BOOT_ILEGIVEL
    }

    companion object {
        /** O boot de uma marca cujo `BOOT_COUNT` não deu para ler: nenhum boot real é negativo. */
        const val BOOT_ILEGIVEL = -1
    }
}
