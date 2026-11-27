package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.feature.grupo.domain.GeradorDeId
import java.util.UUID

/** Ids de grupo e de participante: UUID aleatório, sem nome nem ordem dentro (RN4: o id é gerado pelo app). */
internal class GeradorDeIdUuid : GeradorDeId {
    override fun novo(): String = UUID.randomUUID().toString()
}
