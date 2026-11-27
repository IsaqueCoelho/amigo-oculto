package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.domain.Sorteador
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Aplicar
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Recusar

/*
 * As regras do sorteio e da revelação, como funções puras sobre o [GrupoCompleto] (ADR-4). O `Sorteador` e a seed
 * entram por parâmetro: a seed vem da porta [GeradorDeSeed] (RN9), nunca é escolhida aqui.
 */

/**
 * Sorteia o grupo com a [seed] dada (RN9) e sela o resultado. Depois do sorteio não se sorteia de novo (T13) e o
 * sorteio anterior fica intacto; com menos de [MINIMO_PARA_SORTEAR] pessoas não se sorteia (RN3). O
 * [ResultadoSorteio.Sucesso] do `Sorteador` não sai daqui: só os pares selados dentro do novo [GrupoCompleto].
 */
internal fun GrupoCompleto.sortear(sorteador: Sorteador, seed: Long, agora: Long): Alteracao<Unit> = when {
    sorteio != null -> Recusar(ErroGrupo.GrupoJaSorteado)

    participantes.size < MINIMO_PARA_SORTEAR -> Recusar(ErroGrupo.ParticipantesInsuficientes)

    else -> when (val resultado = sorteador.sortear(participantes, restricoes, seed)) {
        is ResultadoSorteio.Falha -> Recusar(ErroGrupo.SorteioImpossivel(resultado.motivo))

        is ResultadoSorteio.Sucesso -> Aplicar(
            copy(sorteio = SorteioSelado(seed, resultado.pares.toMap(), realizadoEm = agora), atualizadoEm = agora),
            Unit,
        )
    }
}

/**
 * Marca [participanteId] como revelado, junto da [credencial] de PIN dele se houver (RN12, T23), e devolve quem ele
 * tirou. Esse participante é o segredo: só sai por [GrupoRepository.alterar], e quem o recebe (o caso de uso
 * `RevelarAmigo`) o entrega à tela depois de a gravação ter dado certo. Grupo sem sorteio ou pessoa fora dele é
 * [ErroGrupo.NaoEncontrado]; quem já revelou, [ErroGrupo.JaRevelado].
 */
internal fun GrupoCompleto.revelar(
    participanteId: String,
    credencial: CredencialPin?,
    agora: Long,
): Alteracao<Participante> {
    val selado = sorteio
    val amigo = participantes.firstOrNull { it.id == selado?.pares?.get(participanteId) }
    return if (selado == null || amigo == null) {
        Recusar(ErroGrupo.NaoEncontrado)
    } else {
        when (val revelado = selado.revelar(participanteId, credencial)) {
            is ResultadoGrupo.Erro -> Recusar(revelado.erro)
            is ResultadoGrupo.Ok -> Aplicar(copy(sorteio = revelado.valor, atualizadoEm = agora), amigo)
        }
    }
}
