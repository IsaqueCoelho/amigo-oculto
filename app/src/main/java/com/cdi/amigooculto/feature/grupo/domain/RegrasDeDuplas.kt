package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Aplicar
import com.cdi.amigooculto.feature.grupo.domain.Alteracao.Recusar

/*
 * As regras das duplas que não se tiram (RN2), como funções puras sobre o [GrupoCompleto] (ADR-4). Uma dupla são duas
 * [Restricao], uma em cada sentido; as restrições novas vão sempre para o fim da lista, que é como [duplasDe] sabe
 * qual é a mais recente. Depois do sorteio nada muda (T13).
 */

/** Acrescenta as restrições de [a] e [b] que ainda faltam: marcar duas vezes a mesma dupla não duplica nada. */
internal fun GrupoCompleto.marcarDupla(a: String, b: String, agora: Long): Alteracao<Unit> {
    val faltantes = listOf(Restricao(a, b), Restricao(b, a)).filter { it !in restricoes }
    return when {
        sorteio != null -> Recusar(ErroGrupo.GrupoJaSorteado)
        a == b -> Recusar(ErroGrupo.DuplaInvalida)
        participantes.none { it.id == a } || participantes.none { it.id == b } -> Recusar(ErroGrupo.NaoEncontrado)
        faltantes.isEmpty() -> Aplicar(this, Unit)
        else -> Aplicar(copy(restricoes = restricoes + faltantes, atualizadoEm = agora), Unit)
    }
}

/** Tira as duas restrições de [a] e [b]; a lista de participantes não é consultada, para uma sobra sempre sair. */
internal fun GrupoCompleto.desmarcarDupla(a: String, b: String, agora: Long): Alteracao<Unit> {
    val sobra = restricoes.filterNot { entre(it, a, b) }
    return when {
        sorteio != null -> Recusar(ErroGrupo.GrupoJaSorteado)
        sobra.size == restricoes.size -> Aplicar(this, Unit)
        else -> Aplicar(copy(restricoes = sobra, atualizadoEm = agora), Unit)
    }
}

/** A restrição [restricao] é um dos dois sentidos da dupla [a] e [b]. */
private fun entre(restricao: Restricao, a: String, b: String): Boolean =
    (restricao.quem == a && restricao.naoPodeTirar == b) || (restricao.quem == b && restricao.naoPodeTirar == a)

/** As restrições que citam [participanteId], nos dois sentidos. */
internal fun List<Restricao>.queCitam(participanteId: String): List<Restricao> =
    filter { it.quem == participanteId || it.naoPodeTirar == participanteId }
