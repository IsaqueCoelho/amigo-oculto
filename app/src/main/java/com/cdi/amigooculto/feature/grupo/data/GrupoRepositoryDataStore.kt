package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.core.storage.DocumentStore
import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.serialization.SerializationException
import java.io.IOException

/**
 * O [GrupoRepository] sobre o documento JSON (ADR-3, ADR-4). É o datasource: o único lugar onde `IOException` e
 * `SerializationException` viram [ErroGrupo.FalhaAoSalvar] (T15), sem embrulhar a exceção, porque a mensagem dela
 * pode citar um trecho do documento (nomes, seed, pares: T6).
 *
 * Toda escrita é um [DocumentStore.atualizar]: o armazenamento a serializa com as outras e, se a gravação falhar,
 * mantém o documento anterior. As leituras montam o [Grupo] direto do DTO e nunca instanciam um par.
 */
internal class GrupoRepositoryDataStore(private val documentos: DocumentStore<DocumentoDto>) : GrupoRepository {
    /** O que uma escrita decidiu: o documento que fica e o resultado que volta a quem chamou. */
    private class Desfecho<R>(val documento: DocumentoDto, val resultado: ResultadoGrupo<R>)

    override fun observarGrupos(): Flow<List<Grupo>> = documentos.dados
        .map { documento -> documento.grupos.map { it.paraLeitura() } }
        .distinctUntilChanged()
        .semFalhaDeLeitura(emptyList())

    override fun observar(id: String): Flow<Grupo?> = documentos.dados
        .map { documento -> documento.grupos.firstOrNull { it.id == id }?.paraLeitura() }
        .distinctUntilChanged()
        .semFalhaDeLeitura(null)

    override suspend fun criar(grupo: GrupoCompleto): ResultadoGrupo<Unit> = gravar { documento ->
        // Criar de novo o mesmo id substitui o grupo: a operação é idempotente, então repetir uma gravação é seguro.
        val grupos = documento.grupos.filterNot { it.id == grupo.id } + grupo.paraDto()
        Desfecho(documento.copy(versao = VERSAO_DO_DOCUMENTO, grupos = grupos), ResultadoGrupo.Ok(Unit))
    }

    override suspend fun <R> alterar(id: String, transformacao: (GrupoCompleto) -> Alteracao<R>): ResultadoGrupo<R> =
        gravar { documento ->
            val atual = documento.grupos.firstOrNull { it.id == id }
            if (atual == null) {
                Desfecho(documento, ResultadoGrupo.Erro(ErroGrupo.NaoEncontrado))
            } else {
                when (val alteracao = transformacao(atual.paraCompleto())) {
                    is Alteracao.Recusar -> Desfecho(documento, ResultadoGrupo.Erro(alteracao.erro))

                    is Alteracao.Aplicar -> {
                        val novo = alteracao.novo.paraDto()
                        val grupos = documento.grupos.map { if (it.id == id) novo else it }
                        Desfecho(documento.copy(grupos = grupos), ResultadoGrupo.Ok(alteracao.retorno))
                    }
                }
            }
        }

    override suspend fun excluir(id: String): ResultadoGrupo<Unit> = gravar { documento ->
        Desfecho(documento.copy(grupos = documento.grupos.filterNot { it.id == id }), ResultadoGrupo.Ok(Unit))
    }

    /**
     * Roda [decisao] dentro do `atualizar` do armazenamento (atômico) e devolve o resultado dela, a não ser que a
     * gravação falhe: aí o documento antigo fica e o resultado é [ErroGrupo.FalhaAoSalvar], nunca o da [decisao].
     */
    private suspend fun <R> gravar(decisao: (DocumentoDto) -> Desfecho<R>): ResultadoGrupo<R> {
        var resultado: ResultadoGrupo<R> = ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar)
        return try {
            documentos.atualizar { documento ->
                val desfecho = decisao(documento)
                resultado = desfecho.resultado
                desfecho.documento
            }
            resultado
        } catch (_: IOException) {
            ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar)
        } catch (_: SerializationException) {
            ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar)
        }
    }

    /** Falha de leitura do disco (rara) não derruba quem observa: lê-se como documento vazio, como o corrompido. */
    private fun <T> Flow<T>.semFalhaDeLeitura(vazio: T): Flow<T> = catch { erro ->
        if (erro is IOException) emit(vazio) else throw erro
    }
}
