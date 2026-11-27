package com.cdi.amigooculto.feature.grupo.domain

/**
 * "Editar grupo" (tela 2): troca o nome e a [troca] do grupo. Vale em qualquer situação, inclusive depois do sorteio:
 * só `nome`, `troca` e `atualizadoEm` mudam; participantes, restrições, pares, seed, revelações e PINs ficam como
 * estavam. O nome segue as regras de nome de grupo (NFC, sem invisíveis, 1–40); o grupo não tem unicidade de nome
 * (dois grupos podem se chamar "Família 2026"), então o nome atual dele nunca conta como repetido.
 */
class EditarGrupo(private val repositorio: GrupoRepository, private val relogio: Relogio) {
    suspend operator fun invoke(grupoId: String, nome: String, troca: Troca?): ResultadoGrupo<Unit> {
        val agora = relogio.agora()
        return repositorio.alterar(grupoId) { it.editarGrupo(nome, troca, agora) }
    }
}

/** O grupo com o [nome] e a [troca] novos, e nada mais. Vale com o grupo sorteado. */
internal fun GrupoCompleto.editarGrupo(nome: String, troca: Troca?, agora: Long): Alteracao<Unit> {
    val normalizado = NomeNormalizado.de(nome) ?: return Alteracao.Recusar(ErroGrupo.NomeVazio)
    return when (val validada = validarTroca(troca)) {
        is ResultadoGrupo.Erro -> Alteracao.Recusar(validada.erro)

        is ResultadoGrupo.Ok -> Alteracao.Aplicar(
            copy(nome = normalizado.texto, troca = validada.valor, atualizadoEm = agora),
            Unit,
        )
    }
}
