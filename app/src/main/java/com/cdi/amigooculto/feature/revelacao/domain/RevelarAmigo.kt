package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.Relogio
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento
import com.cdi.amigooculto.feature.grupo.domain.revelar

/**
 * Revela o amigo oculto de [participanteId] (ADR-7, RN5, RN6): marca "revelou" **dentro** de
 * [GrupoRepository.alterar], grava, e só então devolve o [AmigoRevelado]. Com a gravação falhando devolve
 * [com.cdi.amigooculto.feature.grupo.domain.ErroGrupo.FalhaAoSalvar] e nenhum nome; uma segunda chamada é
 * `JaRevelado` (sem nome) e uma pessoa que não é deste grupo, `NaoEncontrado`. A mesma gravação deixa o sinal de vez em
 * andamento com `jaTocou = true` (tela 13): a pessoa já contou como revelada.
 *
 * [credencial] é o gancho do PIN da W2 (ADR-13): no W1 é **sempre** `null` e nenhuma tela, campo ou hash existe. Quem
 * tirou quem nunca sai daqui como outra coisa que não o [AmigoRevelado]: a transformação devolve o `retorno` já no
 * tipo redigido, nunca o `Participante` cru.
 */
class RevelarAmigo(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(
        grupoId: String,
        participanteId: String,
        credencial: CredencialPin? = null,
    ): ResultadoGrupo<AmigoRevelado> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { grupo -> grupo.revelarAmigo(participanteId, credencial, agora) }
    }
}

private fun GrupoCompleto.revelarAmigo(
    participanteId: String,
    credencial: CredencialPin?,
    agora: Long,
): Alteracao<AmigoRevelado> = when (val alteracao = revelar(participanteId, credencial, agora)) {
    is Alteracao.Recusar -> alteracao

    is Alteracao.Aplicar -> {
        val selado = checkNotNull(alteracao.novo.sorteio) { "revelar só aplica com sorteio" }
        Alteracao.Aplicar(
            novo = alteracao.novo.copy(
                sorteio = selado.copy(vezEmAndamento = VezEmAndamento(participanteId, jaTocou = true)),
            ),
            retorno = AmigoRevelado(alteracao.retorno.nome),
        )
    }
}
