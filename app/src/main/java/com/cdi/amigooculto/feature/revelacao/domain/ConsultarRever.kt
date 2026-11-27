package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.EstadoDoBloqueio
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.consultarPin

/**
 * Em que pé está o rever de uma pessoa, antes de ela digitar o PIN (tela 15, RN13): nunca carrega nome, PIN nem
 * número de erros, só o que a tela precisa mostrar.
 */
sealed interface EstadoDoRever {
    /** Pode tentar; [restantes] erros até o próximo bloqueio ("Faltam N tentativas"). */
    data class Livre(val restantes: Int) : EstadoDoRever

    /** Bloqueado até [ate] (relógio monotônico): abrir durante o bloqueio já entra bloqueado. */
    data class Bloqueado(val ate: MarcaMonotonica) : EstadoDoRever {
        /** Quanto falta, em ms, em [agora] (o mesmo relógio); nunca negativo. */
        fun restanteMs(agora: MarcaMonotonica): Long = (ate.ms - agora.ms).coerceAtLeast(0L)
    }

    /** A pessoa não criou PIN (ou o sorteio foi refeito): não há o que rever. Nada foi contado nem gravado. */
    data object SemPin : EstadoDoRever

    /** O grupo ou a pessoa não existe, ou o grupo não foi sorteado. */
    data object NaoEncontrado : EstadoDoRever

    /** Precisava regravar o bloqueio (outro boot) e a gravação falhou. Nenhum nome, nenhuma contagem. */
    data object FalhaAoSalvar : EstadoDoRever
}

/**
 * Consulta o estado do rever de [participanteId] sem contar tentativa (ADR-13): `Livre(restantes)`, `Bloqueado(ate)`
 * ou `SemPin`. Só depende do [RelogioMonotonico]: nenhum relógio de parede entra. Se o último erro é de outro boot, o
 * bloqueio recomeça inteiro e a marca nova é regravada aqui, dentro de `alterar`, senão a tela mostraria um tempo que
 * a próxima tentativa não honraria.
 */
class ConsultarRever(private val repositorio: GrupoRepository, private val relogio: RelogioMonotonico) {
    suspend operator fun invoke(grupoId: String, participanteId: String): EstadoDoRever =
        when (val resultado = repositorio.alterar(grupoId) { it.consultarPin(participanteId, relogio.agora()) }) {
            is ResultadoGrupo.Ok -> when (val estado = resultado.valor) {
                null -> EstadoDoRever.SemPin
                is EstadoDoBloqueio.Livre -> EstadoDoRever.Livre(estado.restantes)
                is EstadoDoBloqueio.Bloqueado -> EstadoDoRever.Bloqueado(estado.ate)
            }

            is ResultadoGrupo.Erro -> when (resultado.erro) {
                ErroGrupo.FalhaAoSalvar -> EstadoDoRever.FalhaAoSalvar
                else -> EstadoDoRever.NaoEncontrado
            }
        }
}

