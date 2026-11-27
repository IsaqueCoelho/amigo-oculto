package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.domain.Sorteador
import kotlinx.coroutines.flow.first

/** O que a tela de restrições pode saber do sorteio sem nunca ver um par (T19). */
sealed interface Viabilidade {
    data object Possivel : Viabilidade

    /** [motivo] é o texto do `Sorteador`, só com nomes. */
    data class Impossivel(val motivo: String) : Viabilidade
}

/**
 * Pergunta ao `Sorteador` se as restrições do grupo deixam sortear (S13), sem sortear: usa uma seed constante que não
 * é a do grupo, descarta o [ResultadoSorteio.Sucesso] ali mesmo e nunca grava nem usa [GrupoRepository.alterar].
 * Lê só o modelo de leitura, então nem tem acesso aos pares do grupo.
 */
class VerificarViabilidade(private val repositorio: GrupoRepository, private val sorteador: Sorteador) {
    suspend operator fun invoke(grupoId: String): ResultadoGrupo<Viabilidade> {
        val grupo = repositorio.observar(grupoId).first() ?: return ResultadoGrupo.Erro(ErroGrupo.NaoEncontrado)
        return ResultadoGrupo.Ok(paraGrupo(grupo))
    }

    /**
     * A mesma pergunta sobre um [grupo] que a tela já tem em mãos (a que ela acabou de observar): as telas verificam a
     * cada mudança do grupo, sobre a própria leitura, sem reabrir o repositório. Só `Possivel` ou `Impossivel(motivo)`
     * sai daqui.
     */
    fun paraGrupo(grupo: Grupo): Viabilidade =
        when (val resultado = sorteador.sortear(grupo.participantes, grupo.restricoes, SEED_DA_VIABILIDADE)) {
            is ResultadoSorteio.Falha -> Viabilidade.Impossivel(resultado.motivo)
            is ResultadoSorteio.Sucesso -> Viabilidade.Possivel
        }

    /**
     * A verificação das telas, a cada mudança do grupo (S13, tela 5): só pergunta ao `Sorteador` quando há o que
     * perguntar, isto é, o grupo ainda está montando, tem restrições e pessoas para sortear (RN3: com menos de
     * [MINIMO_PARA_SORTEAR] a tela já diz quantas faltam). Nos outros casos nada trava, e o sorteio já feito não se
     * reverifica (T13).
     */
    fun aoVivo(grupo: Grupo): Viabilidade {
        val temOQueVerificar = grupo.situacao == Situacao.Montando &&
            grupo.restricoes.isNotEmpty() &&
            grupo.participantes.size >= MINIMO_PARA_SORTEAR
        return if (temOQueVerificar) paraGrupo(grupo) else Viabilidade.Possivel
    }

    companion object {
        /** Seed fixa da verificação; as dos grupos vêm de `SecureRandom`, então não é a de um sorteio de verdade. */
        const val SEED_DA_VIABILIDADE = 20_001_127L
    }
}
