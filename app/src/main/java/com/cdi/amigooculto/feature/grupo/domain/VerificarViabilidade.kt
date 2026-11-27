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
        val resultado = sorteador.sortear(grupo.participantes, grupo.restricoes, SEED_DA_VIABILIDADE)
        return ResultadoGrupo.Ok(
            when (resultado) {
                is ResultadoSorteio.Falha -> Viabilidade.Impossivel(resultado.motivo)
                is ResultadoSorteio.Sucesso -> Viabilidade.Possivel
            },
        )
    }

    companion object {
        /** Seed fixa da verificação; as dos grupos vêm de `SecureRandom`, então não é a de um sorteio de verdade. */
        const val SEED_DA_VIABILIDADE = 20_001_127L
    }
}
