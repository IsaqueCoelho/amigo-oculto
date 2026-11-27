package com.cdi.amigooculto.di

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.domain.Sorteador

/**
 * Entrega o [Sorteador] só na primeira vez que alguém sorteia: abrir o app e montar o container não criam nem
 * dependem dele. É um adaptador de composição, sem regra: toda chamada vai direto ao `Sorteador` de verdade.
 */
internal class SorteadorSobDemanda(criar: () -> Sorteador) : Sorteador {
    private val real: Sorteador by lazy(criar)

    override fun sortear(participantes: List<Participante>, restricoes: List<Restricao>, seed: Long): ResultadoSorteio =
        real.sortear(participantes, restricoes, seed)
}
