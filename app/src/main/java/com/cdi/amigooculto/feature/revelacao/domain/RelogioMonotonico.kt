package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica

/**
 * O relógio do bloqueio do PIN (RN13, ADR-13): monotônico, que não anda para trás e não obedece à hora do sistema
 * nem ao fuso, ao contrário do `Relogio` de parede (só de `atualizadoEm`). Fechar o app não o reinicia; reiniciar o
 * aparelho muda o `boot` da [MarcaMonotonica]. A implementação de produção é `RelogioMonotonicoAndroid`.
 */
fun interface RelogioMonotonico {
    fun agora(): MarcaMonotonica
}
