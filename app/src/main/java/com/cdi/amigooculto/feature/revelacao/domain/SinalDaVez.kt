package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento

/*
 * O sinal persistente de "revelação interrompida" (tela 13, decisão do tech-lead da W1): quem estava com a vez e se já
 * tinha tocado na raspadinha. Não é segredo e não diz quem a pessoa tirou. A falha ao gravar o sinal nunca impede a
 * revelação nem mostra o nome: quem chama ignora o resultado destes casos de uso.
 */

/**
 * A pessoa [participanteId] entrou na raspadinha: grava o sinal com `jaTocou = false`. Quem já revelou, ou quem não é
 * do grupo, não tem vez a sinalizar.
 */
class IniciarVez(private val repositorio: GrupoRepository) {
    suspend operator fun invoke(grupoId: String, participanteId: String): ResultadoGrupo<Unit> =
        repositorio.alterar(grupoId) { grupo ->
            val selado = grupo.sorteio
            when {
                selado == null || participanteId !in selado.pares -> Alteracao.Recusar(ErroGrupo.NaoEncontrado)

                participanteId in selado.revelados -> Alteracao.Recusar(ErroGrupo.JaRevelado)

                else -> Alteracao.Aplicar(
                    grupo.copy(sorteio = selado.copy(vezEmAndamento = VezEmAndamento(participanteId, jaTocou = false))),
                    Unit,
                )
            }
        }
}

/**
 * A vez de [participanteId] terminou por "Esconder", Voltar ou "Sair sem revelar": apaga o sinal dele. O sinal de
 * outra pessoa fica como está.
 */
class EncerrarVez(private val repositorio: GrupoRepository) {
    suspend operator fun invoke(grupoId: String, participanteId: String): ResultadoGrupo<Unit> =
        repositorio.alterar(grupoId) { grupo ->
            val selado = grupo.sorteio
            if (selado?.vezEmAndamento?.participanteId == participanteId) {
                Alteracao.Aplicar(grupo.copy(sorteio = selado.copy(vezEmAndamento = null)), Unit)
            } else {
                Alteracao.Aplicar(grupo, Unit)
            }
        }
}

/** A pessoa dispensou o aviso de revelação interrompida ("Entendi"): apaga o sinal, de quem for. */
class DispensarAvisoDaVez(private val repositorio: GrupoRepository) {
    suspend operator fun invoke(grupoId: String): ResultadoGrupo<Unit> = repositorio.alterar(grupoId) { grupo ->
        val selado = grupo.sorteio
        if (selado?.vezEmAndamento != null) {
            Alteracao.Aplicar(grupo.copy(sorteio = selado.copy(vezEmAndamento = null)), Unit)
        } else {
            Alteracao.Aplicar(grupo, Unit)
        }
    }
}
