package com.cdi.amigooculto.feature.grupo.domain

import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.domain.ResultadoSorteio
import com.cdi.amigooculto.domain.Sorteador
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Fakes dos testes de domínio e de módulo: nada de relógio, aleatoriedade nem disco reais. Só nomes fictícios. */

class RelogioFalso(var agora: Long = 1_000L) : Relogio {
    override fun agora(): Long = agora

    /** Avança o relógio e devolve o novo instante. */
    fun avancar(ms: Long = 1_000L): Long {
        agora += ms
        return agora
    }
}

/** Ids `id-1`, `id-2`…: previsíveis, para o teste saber quem é quem. */
class GeradorDeIdSequencial(private val prefixo: String = "id") : GeradorDeId {
    private var proximo = 1

    override fun novo(): String = "$prefixo-${proximo++}"
}

class GeradorDeSeedFixo(var seed: Long = 123_456_789L) : GeradorDeSeed {
    var chamadas = 0
        private set

    override fun nova(): Long {
        chamadas++
        return seed
    }
}

/** Um `Sorteador` falso: devolve [resposta] e guarda o que recebeu. O padrão é cada um tirar o seguinte da lista. */
class SorteadorFalso(var resposta: (List<Participante>) -> ResultadoSorteio = ::cadaUmTiraOSeguinte) : Sorteador {
    class Chamada(val participantes: List<Participante>, val restricoes: List<Restricao>, val seed: Long)

    val chamadas = mutableListOf<Chamada>()

    override fun sortear(participantes: List<Participante>, restricoes: List<Restricao>, seed: Long): ResultadoSorteio {
        chamadas += Chamada(participantes, restricoes, seed)
        return resposta(participantes)
    }

    companion object {
        /** p1→p2, p2→p3… e o último tira o primeiro. */
        fun paresEmRoda(participantes: List<Participante>): Map<String, String> = participantes.indices.associate {
            participantes[it].id to participantes[(it + 1) % participantes.size].id
        }

        fun cadaUmTiraOSeguinte(participantes: List<Participante>): ResultadoSorteio =
            ResultadoSorteio.Sucesso(paresEmRoda(participantes))
    }
}

/**
 * O [GrupoRepository] em memória dos testes de domínio: mesma semântica do de verdade (alterações serializadas, uma
 * transformação recusada não grava) mais contadores e uma falha de gravação sob demanda.
 */
class GrupoRepositoryFalso(grupos: List<GrupoCompleto> = emptyList()) : GrupoRepository {
    private val estado = MutableStateFlow(grupos)
    private val trava = Mutex()

    var chamadasDeAlterar = 0
        private set
    var gravacoes = 0
        private set
    var falharAoGravar = false

    /** O grupo inteiro, com pares e seed: só os testes enxergam isto. */
    fun completo(id: String): GrupoCompleto? = estado.value.firstOrNull { it.id == id }

    /** Põe [grupo] no lugar do de mesmo id, ou no fim se não havia: monta o cenário sem passar pelo contrato. */
    fun substituir(grupo: GrupoCompleto) {
        val existe = estado.value.any { it.id == grupo.id }
        estado.value = if (existe) estado.value.map { if (it.id == grupo.id) grupo else it } else estado.value + grupo
    }

    override fun observarGrupos(): Flow<List<Grupo>> = estado.map { lista -> lista.map { it.paraLeitura() } }

    override fun observar(id: String): Flow<Grupo?> =
        estado.map { lista -> lista.firstOrNull { it.id == id }?.paraLeitura() }

    override suspend fun criar(grupo: GrupoCompleto): ResultadoGrupo<Unit> = trava.withLock {
        if (falharAoGravar) return ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar)
        estado.value = estado.value + grupo
        gravacoes++
        ResultadoGrupo.Ok(Unit)
    }

    override suspend fun <R> alterar(id: String, transformacao: (GrupoCompleto) -> Alteracao<R>): ResultadoGrupo<R> =
        trava.withLock {
            chamadasDeAlterar++
            val atual = estado.value.firstOrNull { it.id == id } ?: return ResultadoGrupo.Erro(ErroGrupo.NaoEncontrado)
            when (val alteracao = transformacao(atual)) {
                is Alteracao.Recusar -> ResultadoGrupo.Erro(alteracao.erro)

                // Como o DataStore de verdade: um documento igual ao que já está gravado não é regravado (TASK-021).
                is Alteracao.Aplicar -> if (alteracao.novo == atual) {
                    ResultadoGrupo.Ok(alteracao.retorno)
                } else if (falharAoGravar) {
                    ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar)
                } else {
                    estado.value = estado.value.map { if (it.id == id) alteracao.novo else it }
                    gravacoes++
                    ResultadoGrupo.Ok(alteracao.retorno)
                }
            }
        }

    override suspend fun excluir(id: String): ResultadoGrupo<Unit> = trava.withLock {
        if (falharAoGravar) return ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar)
        estado.value = estado.value.filterNot { it.id == id }
        gravacoes++
        ResultadoGrupo.Ok(Unit)
    }
}

/** Atalhos para montar grupos de teste. */
fun participantes(vararg nomes: String): List<Participante> =
    nomes.mapIndexed { indice, nome -> Participante("p${indice + 1}", nome) }

fun grupoCompleto(
    id: String = "g1",
    nome: String = "Família 2026",
    participantes: List<Participante> = participantes("Ana", "Beto", "Carla Souza"),
    restricoes: List<Restricao> = emptyList(),
    sorteio: SorteioSelado? = null,
    atualizadoEm: Long = 1_000L,
    troca: Troca? = null,
) = GrupoCompleto(
    id = id,
    nome = nome,
    criadoEm = 500L,
    atualizadoEm = atualizadoEm,
    participantes = participantes,
    restricoes = restricoes,
    sorteio = sorteio,
    troca = troca,
)

/** Um sorteio de teste em que cada um tirou o seguinte: p1→p2, p2→p3… */
fun sorteioDeTeste(participantes: List<Participante>, seed: Long = 123_456_789L, revelados: Set<String> = emptySet()) =
    SorteioSelado(
        seed = seed,
        pares = SorteadorFalso.paresEmRoda(participantes),
        realizadoEm = 900L,
        revelados = revelados,
    )

/** O valor de um [ResultadoGrupo.Ok]; falha o teste se veio erro. */
fun <R> ResultadoGrupo<R>.valor(): R = when (this) {
    is ResultadoGrupo.Ok -> valor
    is ResultadoGrupo.Erro -> throw AssertionError("esperava Ok, veio $erro")
}

/** O erro de um [ResultadoGrupo.Erro]; falha o teste se deu certo. */
fun ResultadoGrupo<*>.erro(): ErroGrupo = when (this) {
    is ResultadoGrupo.Erro -> erro
    is ResultadoGrupo.Ok -> throw AssertionError("esperava Erro, veio Ok")
}
