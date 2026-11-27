package com.cdi.amigooculto.feature.grupo.domain

/** Cria um grupo vazio com o nome dado (S1). Devolve o id do grupo novo. */
class CriarGrupo(
    private val repositorio: GrupoRepository,
    private val geradorDeId: GeradorDeId,
    private val relogio: Relogio,
) {
    suspend operator fun invoke(nome: String): ResultadoGrupo<String> {
        val normalizado = NomeNormalizado.de(nome) ?: return ResultadoGrupo.Erro(ErroGrupo.NomeVazio)
        val agora = relogio.agora()
        val grupo = GrupoCompleto(
            id = geradorDeId.novo(),
            nome = normalizado.texto,
            criadoEm = agora,
            atualizadoEm = agora,
            participantes = emptyList(),
            restricoes = emptyList(),
            sorteio = null,
        )
        return when (val resultado = repositorio.criar(grupo)) {
            is ResultadoGrupo.Ok -> ResultadoGrupo.Ok(grupo.id)
            is ResultadoGrupo.Erro -> resultado
        }
    }
}
