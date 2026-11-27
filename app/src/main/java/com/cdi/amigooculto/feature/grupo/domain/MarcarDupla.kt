package com.cdi.amigooculto.feature.grupo.domain

/**
 * Marca que [a] e [b] não se tiram (RN2, tela 5): grava as duas restrições, A→B e B→A, numa só `alterar`. Marcar de
 * novo uma dupla que já existe não muda nada. Recusa a mesma pessoa duas vezes ([ErroGrupo.DuplaInvalida]), um id
 * que não está no grupo ([ErroGrupo.NaoEncontrado]) e grupo já sorteado ([ErroGrupo.GrupoJaSorteado]).
 */
class MarcarDupla(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(grupoId: String, a: String, b: String): ResultadoGrupo<Unit> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.marcarDupla(a, b, agora) }
    }
}

/**
 * Tira a dupla [a] e [b] (as duas restrições): as duas pessoas voltam a poder se tirar. Desmarcar o que não está
 * marcado também dá certo. Depois do sorteio a lista de duplas não muda ([ErroGrupo.GrupoJaSorteado], T13).
 */
class DesmarcarDupla(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(grupoId: String, a: String, b: String): ResultadoGrupo<Unit> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.desmarcarDupla(a, b, agora) }
    }
}
