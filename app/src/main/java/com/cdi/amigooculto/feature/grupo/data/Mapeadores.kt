package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.SorteioSelado
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento
import com.cdi.amigooculto.feature.grupo.domain.situacaoDe
import java.time.LocalDate
import java.util.Base64

/*
 * DTO ↔ domínio. Só aqui o documento vira `GrupoCompleto`; a leitura (`paraLeitura`) nunca instancia os pares: monta o
 * `Grupo` direto do DTO, dizendo só quem revelou e quem tem PIN (ADR-4, ADR-13).
 */

private val codificador = Base64.getEncoder()
private val decodificador = Base64.getDecoder()

/** O grupo como o modelo de leitura o vê: sem pares, seed nem credenciais. */
internal fun GrupoDto.paraLeitura(): Grupo {
    val participantesDoGrupo = participantes.map { Participante(it.id, it.nome) }
    return Grupo(
        id = id,
        nome = nome,
        participantes = participantesDoGrupo,
        restricoes = restricoes.map { Restricao(it.quem, it.naoPodeTirar) },
        situacao = situacaoDe(
            participantes = participantesDoGrupo,
            sorteado = sorteio != null,
            revelados = sorteio?.revelados?.toSet().orEmpty(),
            comPin = sorteio?.pins?.keys.orEmpty(),
            vezEmAndamento = sorteio?.vezEmAndamento?.let { VezEmAndamento(it.participanteId, it.jaTocou) },
        ),
        atualizadoEm = atualizadoEm,
        troca = troca?.paraDominio(),
    )
}

internal fun GrupoDto.paraCompleto(): GrupoCompleto = GrupoCompleto(
    id = id,
    nome = nome,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    participantes = participantes.map { Participante(it.id, it.nome) },
    restricoes = restricoes.map { Restricao(it.quem, it.naoPodeTirar) },
    sorteio = sorteio?.paraDominio(),
    troca = troca?.paraDominio(),
)

internal fun GrupoCompleto.paraDto(): GrupoDto = GrupoDto(
    id = id,
    nome = nome,
    criadoEm = criadoEm,
    atualizadoEm = atualizadoEm,
    participantes = participantes.map { ParticipanteDto(it.id, it.nome) },
    restricoes = restricoes.map { RestricaoDto(it.quem, it.naoPodeTirar) },
    troca = troca?.paraDto(),
    sorteio = sorteio?.paraDto(),
)

/**
 * Uma data ilegível (documento editado à mão) some em vez de derrubar o documento inteiro: a troca é opcional e a
 * pessoa combina de novo; já o texto do local e o valor chegam como foram gravados.
 */
private fun TrocaDto.paraDominio(): Troca? = Troca(
    data = data?.let { runCatching { LocalDate.parse(it) }.getOrNull() },
    local = local,
    valorCentavos = valorCentavos,
).takeUnless { it.vazia }

private fun Troca.paraDto(): TrocaDto = TrocaDto(data = data?.toString(), local = local, valorCentavos = valorCentavos)

private fun SorteioDto.paraDominio(): SorteioSelado = SorteioSelado(
    seed = seed,
    pares = pares,
    realizadoEm = realizadoEm,
    revelados = revelados.toSet(),
    credenciais = pins.orEmpty().mapValues { (_, pin) ->
        CredencialPin(
            hash = decodificador.decode(pin.hash),
            sal = decodificador.decode(pin.sal),
            iteracoes = pin.iteracoes,
        )
    },
    tentativas = tentativas.orEmpty().mapValues { (_, tentativa) ->
        val boot = tentativa.boot
        val ms = tentativa.ms
        TentativasPin(tentativa.erros, if (boot != null && ms != null) MarcaMonotonica(boot, ms) else null)
    },
    vezEmAndamento = vezEmAndamento?.let { VezEmAndamento(it.participanteId, it.jaTocou) },
)

private fun SorteioSelado.paraDto(): SorteioDto = SorteioDto(
    seed = seed,
    pares = pares,
    revelados = revelados.toList(),
    realizadoEm = realizadoEm,
    pins = credenciais.takeIf { it.isNotEmpty() }?.mapValues { (_, credencial) ->
        PinDto(
            iteracoes = credencial.iteracoes,
            sal = codificador.encodeToString(credencial.sal),
            hash = codificador.encodeToString(credencial.hash),
        )
    },
    tentativas = tentativas.takeIf { it.isNotEmpty() }?.mapValues { (_, tentativa) ->
        TentativasDto(tentativa.erros, tentativa.ultimoErro?.boot, tentativa.ultimoErro?.ms)
    },
    vezEmAndamento = vezEmAndamento?.let { VezEmAndamentoDto(it.participanteId, it.jaTocou) },
)
