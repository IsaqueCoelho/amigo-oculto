package com.cdi.amigooculto.data

import com.cdi.amigooculto.domain.FalhaArmazenamento
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.GrupoRepositorio
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.nio.file.AtomicMoveNotSupportedException
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.time.DateTimeException

/**
 * Guarda todos os grupos num único arquivo JSON dentro da área privada do app.
 * A gravação é atômica (arquivo temporário + troca), então uma queda no meio não corrompe os dados.
 * Se o arquivo não puder ser lido, nada é sobrescrito: o erro sobe como [FalhaArmazenamento].
 */
class JsonGrupoRepositorio(
    private val arquivo: File,
    private val io: CoroutineDispatcher = Dispatchers.IO,
) : GrupoRepositorio {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }
    private val mutex = Mutex()
    private val cache = MutableStateFlow<List<Grupo>?>(null)

    override fun observarGrupos(): Flow<List<Grupo>> = flow {
        carregar()
        emitAll(cache.filterNotNull().map { lista -> lista.sortedByDescending { it.criadoEm } })
    }

    override fun observarGrupo(id: String): Flow<Grupo?> =
        observarGrupos().map { lista -> lista.firstOrNull { it.id == id } }.distinctUntilChanged()

    override suspend fun salvar(grupo: Grupo) {
        modificar { lista -> lista.filterNot { it.id == grupo.id } + grupo }
    }

    override suspend fun atualizar(id: String, transformar: (Grupo) -> Grupo): Grupo? {
        var resultado: Grupo? = null
        modificar { lista ->
            val atual = lista.firstOrNull { it.id == id } ?: return@modificar lista
            val novo = transformar(atual).also { resultado = it }
            lista.map { if (it.id == id) novo else it }
        }
        return resultado
    }

    override suspend fun excluir(id: String) {
        modificar { lista -> lista.filterNot { it.id == id } }
    }

    private suspend fun carregar() {
        if (cache.value != null) return
        mutex.withLock {
            if (cache.value == null) cache.value = ler()
        }
    }

    private suspend fun modificar(transformar: (List<Grupo>) -> List<Grupo>) = mutex.withLock {
        val atual = cache.value ?: ler()
        val novo = transformar(atual)
        if (novo != atual) gravar(novo)
        cache.value = novo
    }

    private suspend fun ler(): List<Grupo> = withContext(io) {
        if (!arquivo.exists()) return@withContext emptyList()
        try {
            json.decodeFromString<ArquivoDto>(arquivo.readText()).grupos.map { it.paraDominio() }
        } catch (e: IOException) {
            throw FalhaArmazenamento("Não foi possível ler os grupos salvos.", e)
        } catch (e: SerializationException) {
            throw FalhaArmazenamento("Os grupos salvos estão danificados.", e)
        } catch (e: IllegalArgumentException) {
            throw FalhaArmazenamento("Os grupos salvos estão danificados.", e)
        } catch (e: DateTimeException) {
            throw FalhaArmazenamento("Os grupos salvos estão danificados.", e)
        }
    }

    private suspend fun gravar(grupos: List<Grupo>) = withContext(io) {
        val texto = json.encodeToString(ArquivoDto.serializer(), ArquivoDto(grupos = grupos.map { it.paraDto() }))
        val temporario = File(arquivo.parentFile, "${arquivo.name}.tmp")
        try {
            arquivo.parentFile?.mkdirs()
            FileOutputStream(temporario).use { saida ->
                saida.write(texto.toByteArray(Charsets.UTF_8))
                saida.fd.sync()
            }
            try {
                Files.move(
                    temporario.toPath(),
                    arquivo.toPath(),
                    StandardCopyOption.REPLACE_EXISTING,
                    StandardCopyOption.ATOMIC_MOVE,
                )
            } catch (_: AtomicMoveNotSupportedException) {
                Files.move(temporario.toPath(), arquivo.toPath(), StandardCopyOption.REPLACE_EXISTING)
            }
        } catch (e: IOException) {
            temporario.delete()
            throw FalhaArmazenamento("Não foi possível salvar no aparelho.", e)
        }
    }
}
