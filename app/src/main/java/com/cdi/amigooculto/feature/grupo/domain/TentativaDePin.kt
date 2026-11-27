package com.cdi.amigooculto.feature.grupo.domain

/** O que uma tentativa de rever encontrou, decidido dentro de `alterar` (ver [GrupoCompleto.tentarPin]). */
internal sealed interface TentativaDePin {
    /** A pessoa não criou PIN: nada a conferir, nada contado, nada gravado. */
    data object SemPin : TentativaDePin

    /** Bloqueada até [ate]: nada a conferir (nem com o PIN certo) e nada contado. */
    data class Bloqueada(val ate: MarcaMonotonica) : TentativaDePin

    /**
     * Livre: o erro **já foi contado** (e vai gravado) e [credencial] é o que o PIN digitado precisa conferir.
     * [seErrar] é a resposta a um PIN errado, já com esta contagem: livre com os erros que restam ou bloqueado.
     */
    class Contada(val credencial: CredencialPin, val seErrar: EstadoDoBloqueio) : TentativaDePin {
        override fun toString(): String = "Contada(redigido)"
    }
}
