package com.cdi.amigooculto.domain

import java.time.Clock

/** Sorteia (ou ressorteia) um grupo e grava o resultado. Apagar o sorteio anterior zera as revelações. */
class RealizarSorteio(
    private val repositorio: GrupoRepositorio,
    private val sorteador: Sorteador,
    private val relogio: Clock,
    private val gerarSeed: () -> Long,
) {
    suspend operator fun invoke(grupoId: String): ResultadoSorteio {
        var resultado: ResultadoSorteio = ResultadoSorteio.Falha(GRUPO_INEXISTENTE)
        repositorio.atualizar(grupoId) { grupo ->
            val sorteado = sorteador.sortear(grupo.participantes, grupo.restricoes, gerarSeed())
            resultado = sorteado
            when (sorteado) {
                is ResultadoSorteio.Sucesso -> grupo.copy(sorteio = Sorteio(sorteado.pares, relogio.instant()))
                is ResultadoSorteio.Falha -> grupo
            }
        }
        return resultado
    }

    private companion object {
        const val GRUPO_INEXISTENTE = "Este grupo não existe mais."
    }
}

/** Grava que alguém viu o resultado e, se a pessoa quiser, o PIN para rever. */
class RegistrarRevelacao(
    private val repositorio: GrupoRepositorio,
    private val relogio: Clock,
) {
    suspend fun marcarVisto(grupoId: String, participanteId: String) {
        repositorio.atualizar(grupoId) { grupo ->
            val sorteio = grupo.sorteio ?: return@atualizar grupo
            grupo.copy(sorteio = sorteio.comRevelacao(participanteId, relogio.instant()))
        }
    }

    suspend fun definirPin(grupoId: String, participanteId: String, pin: String) {
        val protegido = ProtetorPin.proteger(pin)
        repositorio.atualizar(grupoId) { grupo ->
            val sorteio = grupo.sorteio ?: return@atualizar grupo
            grupo.copy(sorteio = sorteio.comPin(participanteId, protegido))
        }
    }
}
