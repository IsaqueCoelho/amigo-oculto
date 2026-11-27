package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Aplicar
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Recusar

/*
 * As regras do PIN para rever (RN13, ADR-13, T24, T25), como funções puras sobre o [GrupoCompleto]: o mapa de
 * credenciais e o de tentativas do [SorteioSelado] só mudam por aqui e por `revelar` (que sela a credencial junto
 * do "revelou"). O relógio entra por parâmetro, sempre o monotônico (nunca o de parede). Rodam dentro de
 * [GrupoRepository.alterar]; o hash do PIN, que é lento, fica fora, no caso de uso.
 */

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

private val SEM_TENTATIVAS = TentativasPin(erros = 0, ultimoErro = null)

private fun GrupoCompleto.temParticipante(id: String) = participantes.any { it.id == id }

/** As tentativas de [id]; quem nunca errou não tem entrada no mapa, e o domínio lê isso como zero erros. */
internal fun SorteioSelado.tentativasDe(id: String): TentativasPin = tentativas[id] ?: SEM_TENTATIVAS

/** Grava as [tentativas] de [id], ou tira a entrada se elas voltaram a zero (o documento só guarda o que há). */
private fun SorteioSelado.comTentativas(id: String, novas: TentativasPin): SorteioSelado =
    copy(tentativas = if (novas == SEM_TENTATIVAS) tentativas - id else tentativas + (id to novas))

/**
 * O estado do PIN de [participanteId] em [agora], sem contar nada: [EstadoDoBloqueio] ou `null` se a pessoa não
 * criou PIN. Grupo sem sorteio ou pessoa de fora dele é [ErroGrupo.NaoEncontrado]. Se o último erro é de outro boot,
 * o bloqueio recomeça inteiro e a marca nova vai gravada (T24); fora isso, não grava nada.
 */
internal fun GrupoCompleto.consultarPin(
    participanteId: String,
    agora: MarcaMonotonica,
): Alteracao<EstadoDoBloqueio?> {
    val selado = sorteio
    return when {
        selado == null || !temParticipante(participanteId) -> Recusar(ErroGrupo.NaoEncontrado)

        participanteId !in selado.credenciais -> Aplicar(this, null)

        else -> {
            val avaliacao = PoliticaDeBloqueio.avaliar(selado.tentativasDe(participanteId), agora)
            Aplicar(
                copy(sorteio = selado.comTentativas(participanteId, avaliacao.tentativas)),
                avaliacao.estado,
            )
        }
    }
}

/**
 * Pede uma tentativa de rever (contagem pessimista, ADR-13): livre → **conta o erro antes de conferir** e devolve
 * a credencial a conferir fora do lock ([TentativaDePin.Contada]); bloqueado → [TentativaDePin.Bloqueada] sem contar;
 * sem PIN → [TentativaDePin.SemPin] sem tocar em nada. Grupo sem sorteio ou pessoa de fora dele é
 * [ErroGrupo.NaoEncontrado]. Não mexe em `revelados`, no N de M nem em `atualizadoEm`.
 */
internal fun GrupoCompleto.tentarPin(participanteId: String, agora: MarcaMonotonica): Alteracao<TentativaDePin> {
    val selado = sorteio
    val credencial = selado?.credenciais?.get(participanteId)
    return when {
        selado == null || !temParticipante(participanteId) -> Recusar(ErroGrupo.NaoEncontrado)

        credencial == null -> Aplicar(this, TentativaDePin.SemPin)

        else -> {
            val avaliacao = PoliticaDeBloqueio.avaliar(selado.tentativasDe(participanteId), agora)
            when (val estado = avaliacao.estado) {
                is EstadoDoBloqueio.Bloqueado -> Aplicar(
                    copy(sorteio = selado.comTentativas(participanteId, avaliacao.tentativas)),
                    TentativaDePin.Bloqueada(estado.ate),
                )

                is EstadoDoBloqueio.Livre -> {
                    val contadas = PoliticaDeBloqueio.registrarErro(avaliacao.tentativas, agora)
                    Aplicar(
                        copy(sorteio = selado.comTentativas(participanteId, contadas)),
                        TentativaDePin.Contada(credencial, PoliticaDeBloqueio.avaliar(contadas, agora).estado),
                    )
                }
            }
        }
    }
}

/**
 * O PIN conferiu com a [credencial] que [tentarPin] devolveu: zera os erros de [participanteId] e devolve quem ele
 * tirou (o segredo, que só sai por [GrupoRepository.alterar] e é entregue à tela depois de gravado). Só vale se a
 * credencial ainda é a mesma: se o sorteio foi refeito no meio do hash, ou a pessoa nunca teve PIN, é
 * [ErroGrupo.NaoEncontrado] e nada é entregue. Não mexe em `revelados`, no N de M nem em `atualizadoEm`.
 */
internal fun GrupoCompleto.aceitarPin(participanteId: String, credencial: CredencialPin): Alteracao<Participante> {
    val selado = sorteio
    val amigo = participantes.firstOrNull { it.id == selado?.pares?.get(participanteId) }
    return if (selado == null || amigo == null || selado.credenciais[participanteId] != credencial) {
        Recusar(ErroGrupo.NaoEncontrado)
    } else {
        Aplicar(copy(sorteio = selado.comTentativas(participanteId, SEM_TENTATIVAS)), amigo)
    }
}
