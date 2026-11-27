package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.SorteioSelado
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.Troca
import java.time.LocalDate

/**
 * Um grupo sorteado com tudo preenchido, inclusive as credenciais e as tentativas de PIN que só o W2 vai gravar:
 * "Zé Segredo" tirou Ana, Ana tirou Beto, Beto tirou Zé Segredo; Ana já revelou, com PIN e dois erros. A troca
 * também vem preenchida, com sentinelas: o que é dela não pode vazar em `toString` nem sobreviver ao grupo.
 */
fun grupoSecretoCompleto(id: String = Sentinelas.ID_DO_GRUPO, atualizadoEm: Long = 2_000L) = GrupoCompleto(
    id = id,
    nome = "Grupo do ${Sentinelas.NOME_SECRETO}",
    criadoEm = 1_000L,
    atualizadoEm = atualizadoEm,
    participantes = listOf(
        Participante(Sentinelas.ID_SECRETO, Sentinelas.NOME_SECRETO),
        Participante("id-ana", "Ana"),
        Participante("id-beto", "Beto"),
    ),
    restricoes = listOf(Restricao("id-ana", "id-beto")),
    troca = Troca(
        data = LocalDate.parse(Sentinelas.DATA_DA_TROCA),
        local = Sentinelas.LOCAL_DA_TROCA,
        valorCentavos = Sentinelas.VALOR_DA_TROCA,
    ),
    sorteio = SorteioSelado(
        seed = Sentinelas.SEED,
        pares = mapOf(
            Sentinelas.ID_SECRETO to "id-ana",
            "id-ana" to "id-beto",
            "id-beto" to Sentinelas.ID_SECRETO,
        ),
        realizadoEm = 1_500L,
        revelados = setOf("id-ana"),
        credenciais = mapOf("id-ana" to CredencialPin(Sentinelas.hash, Sentinelas.sal, iteracoes = 600_000)),
        tentativas = mapOf("id-ana" to TentativasPin(erros = 2, ultimoErro = MarcaMonotonica(boot = 7, ms = 123_456L))),
    ),
)
