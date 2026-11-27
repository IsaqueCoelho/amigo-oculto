package com.cdi.amigooculto.feature.revelacao.domain

import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.EstadoDoBloqueio
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.TentativaDePin
import com.cdi.amigooculto.feature.grupo.domain.aceitarPin
import com.cdi.amigooculto.feature.grupo.domain.tentarPin

/**
 * O que rever com um PIN pode dar (ADR-13, RN13). Só [Revisto] carrega o nome, e só depois de o acerto ter sido
 * gravado. Um PIN errado tem uma resposta só, [PinIncorreto]: nada diz quais dígitos estão certos (T26).
 */
sealed interface ResultadoRever {
    /** O PIN conferiu e o acerto foi gravado: [amigo] é o único segredo que sai. O [toString] é redigido (T6). */
    class Revisto(val amigo: AmigoRevelado) : ResultadoRever {
        override fun equals(other: Any?): Boolean = other is Revisto && other.amigo == amigo

        override fun hashCode(): Int = amigo.hashCode()

        override fun toString(): String = "Revisto(redigido)"
    }

    /** O PIN não confere; o erro foi contado e faltam [restantes] tentativas até o próximo bloqueio. */
    data class PinIncorreto(val restantes: Int) : ResultadoRever

    /** Bloqueado até [ate]: não se conferiu nada (nem com o PIN certo) e nada foi contado. */
    data class Bloqueado(val ate: MarcaMonotonica) : ResultadoRever {
        /** Quanto falta, em ms, em [agora] (o mesmo relógio); nunca negativo. */
        fun restanteMs(agora: MarcaMonotonica): Long = (ate.ms - agora.ms).coerceAtLeast(0L)
    }

    /** A pessoa não criou PIN (ou o sorteio foi refeito): nada a conferir, nada contado, nada gravado. */
    data object SemPin : ResultadoRever

    /** O grupo ou a pessoa não existe (ou é de outro grupo), ou o grupo não foi sorteado. */
    data object NaoEncontrado : ResultadoRever

    /** Não deu para gravar (a contagem, ou o acerto): nenhum nome sai. Um erro já contado continua contado. */
    data object FalhaAoSalvar : ResultadoRever
}

/**
 * Rever o amigo oculto de [participanteId] com o [Pin] dele (RN13, ADR-13, T24, T25). Contagem **pessimista**:
 * (1) `alterar` conta o erro antes de conferir e devolve a credencial; (2) o hash confere **fora** do lock; (3) só um
 * acerto zera os erros, num segundo `alterar`, e só depois dessa gravação o nome é devolvido ([ResultadoRever.Revisto]).
 * Matar o app, girar a tela ou cancelar no meio do hash deixa o erro contado. Durante o bloqueio responde `Bloqueado`
 * sem chamar o hasher, nem com o PIN certo. Não toca em `revelados`, no N de M nem em `atualizadoEm`; o bloqueio é por
 * participante e só depende do [RelogioMonotonico].
 */
class ReverAmigo(
    private val repositorio: GrupoRepository,
    private val hasher: HasherDePin,
    private val relogio: RelogioMonotonico,
) {
    suspend operator fun invoke(grupoId: String, participanteId: String, pin: Pin): ResultadoRever {
        val tentativa = repositorio.alterar(grupoId) { grupo -> grupo.tentarPin(participanteId, relogio.agora()) }
        return when (tentativa) {
            is ResultadoGrupo.Erro -> tentativa.erro.paraResultado()

            is ResultadoGrupo.Ok -> when (val decisao = tentativa.valor) {
                TentativaDePin.SemPin -> ResultadoRever.SemPin

                is TentativaDePin.Bloqueada -> ResultadoRever.Bloqueado(decisao.ate)

                is TentativaDePin.Contada -> if (hasher.confere(pin, decisao.credencial)) {
                    acertar(grupoId, participanteId, decisao.credencial)
                } else {
                    decisao.seErrar.paraResultado()
                }
            }
        }
    }

    /** O PIN conferiu: grava o zero dos erros e só então entrega o nome (persistir antes de mostrar, ADR-7). */
    private suspend fun acertar(grupoId: String, participanteId: String, credencial: CredencialPin): ResultadoRever {
        val gravado = repositorio.alterar(grupoId) { grupo ->
            when (val alteracao = grupo.aceitarPin(participanteId, credencial)) {
                is Alteracao.Recusar -> alteracao
                is Alteracao.Aplicar -> Alteracao.Aplicar(alteracao.novo, AmigoRevelado(alteracao.retorno.nome))
            }
        }
        return when (gravado) {
            is ResultadoGrupo.Ok -> ResultadoRever.Revisto(gravado.valor)
            is ResultadoGrupo.Erro -> gravado.erro.paraResultado()
        }
    }
}

private fun ErroGrupo.paraResultado(): ResultadoRever =
    if (this == ErroGrupo.FalhaAoSalvar) ResultadoRever.FalhaAoSalvar else ResultadoRever.NaoEncontrado

private fun EstadoDoBloqueio.paraResultado(): ResultadoRever = when (this) {
    is EstadoDoBloqueio.Livre -> ResultadoRever.PinIncorreto(restantes)
    is EstadoDoBloqueio.Bloqueado -> ResultadoRever.Bloqueado(ate)
}
