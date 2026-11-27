package com.cdi.amigooculto.feature.grupo.domain

/**
 * Cria um grupo vazio com o nome dado (S1) e, se a pessoa já combinou, a [troca] (data, local e valor sugerido).
 * Devolve o id do grupo novo. O nome e a troca são limpos e validados aqui, no domínio, e não só no campo da tela.
 */
class CriarGrupo(
    private val repositorio: GrupoRepository,
    private val geradorDeId: GeradorDeId,
    private val relogio: Relogio,
) {
    suspend operator fun invoke(nome: String, troca: Troca? = null): ResultadoGrupo<String> {
        val normalizado = NomeNormalizado.de(nome) ?: return ResultadoGrupo.Erro(ErroGrupo.NomeVazio)
        return when (val validada = validarTroca(troca)) {
            is ResultadoGrupo.Erro -> validada
            is ResultadoGrupo.Ok -> gravar(normalizado.texto, validada.valor)
        }
    }

    private suspend fun gravar(nome: String, troca: Troca?): ResultadoGrupo<String> {
        val agora = relogio.agora()
        val grupo = GrupoCompleto(
            id = geradorDeId.novo(),
            nome = nome,
            criadoEm = agora,
            atualizadoEm = agora,
            participantes = emptyList(),
            restricoes = emptyList(),
            sorteio = null,
            troca = troca,
        )
        return when (val resultado = repositorio.criar(grupo)) {
            is ResultadoGrupo.Ok -> ResultadoGrupo.Ok(grupo.id)
            is ResultadoGrupo.Erro -> resultado
        }
    }
}
