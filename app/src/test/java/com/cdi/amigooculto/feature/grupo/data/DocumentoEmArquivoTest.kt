package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.AmigoOcultoApplication
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmArquivo
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.di.GrupoModule
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.EtapaInicial
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.SorteadorFalso
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.domain.valor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import okio.FileSystem
import okio.Path
import okio.Path.Companion.toOkioPath
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.time.LocalDate

/**
 * O documento em arquivo de verdade: onde ele mora (`noBackupFilesDir/datastore/amigo-oculto.json`, T5), que
 * sobrevive a fechar o app e que o módulo o liga de ponta a ponta. A fábrica é a mesma do `AmigoOcultoApplication`.
 */
class DocumentoEmArquivoTest {
    @get:Rule
    val pasta = TemporaryFolder()

    private fun abrirModulo(escopo: CoroutineScope, diretorio: Path, sistema: FileSystem = FileSystem.SYSTEM) =
        GrupoModule(
            documentos = FabricaDeDocumentStoreEmArquivo(diretorio, escopo, sistema),
            sorteador = SorteadorFalso(),
        )

    @Test
    fun o_diretorio_de_producao_e_datastore_dentro_de_noBackupFilesDir() {
        val noBackup = File("/dados/no_backup")

        assertEquals(File(noBackup, "datastore").toOkioPath(), AmigoOcultoApplication.diretorioDosDocumentos(noBackup))
    }

    @Test
    fun o_documento_fica_em_noBackupFilesDir_datastore_amigo_oculto_json() = runBlocking {
        val noBackup = pasta.newFolder("no_backup")
        val escopo = CoroutineScope(Job() + Dispatchers.IO)
        try {
            val modulo = abrirModulo(escopo, AmigoOcultoApplication.diretorioDosDocumentos(noBackup))

            modulo.criarGrupo("Família 2026").valor()

            val arquivo = File(noBackup, "datastore/amigo-oculto.json")
            assertTrue("esperava ${arquivo.path}", arquivo.isFile)
            assertTrue(arquivo.readText().contains("Família 2026"))
            assertEquals(listOf("amigo-oculto.json"), arquivo.parentFile!!.list()!!.toList())
        } finally {
            escopo.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun a_troca_combinada_ao_criar_e_editada_depois_do_sorteio_sobrevive_a_fechar_o_app() = runBlocking {
        val diretorio = "/dados/datastore".toPath()
        val disco = FakeFileSystem()
        val primeiro = Job()
        val modulo = abrirModulo(CoroutineScope(primeiro + Dispatchers.IO), diretorio, disco)
        val troca = Troca(LocalDate.of(2026, 12, 20), "Casa da vó", 5_000L)
        val grupoId = modulo.criarGrupo("Família 2026", troca).valor()
        listOf("Ana", "Beto", "Carla Souza").forEach { modulo.adicionarParticipante(grupoId, it).valor() }
        modulo.sortearGrupo(grupoId).valor()
        val depois = Troca(local = "Salão da firma", valorCentavos = 4_990L)
        modulo.editarGrupo(grupoId, "Firma 2026", depois).valor()
        primeiro.cancelAndJoin()

        val segundoEscopo = CoroutineScope(Job() + Dispatchers.IO)
        try {
            val grupo = abrirModulo(segundoEscopo, diretorio, disco).observarGrupos().first().single()

            assertEquals("Firma 2026", grupo.nome)
            assertEquals(depois, grupo.troca)
            assertEquals(listOf("Ana", "Beto", "Carla Souza"), grupo.participantes.map(Participante::nome))
            assertEquals(Situacao.Sorteado(emptySet(), emptySet()), grupo.situacao)
        } finally {
            segundoEscopo.coroutineContext[Job]!!.cancelAndJoin()
        }
    }

    @Test
    fun o_grupo_sobrevive_a_fechar_o_app_e_retoma_onde_parou() = runBlocking {
        val diretorio = "/dados/datastore".toPath()
        val disco = FakeFileSystem()
        val primeiro = Job()
        val escopo = CoroutineScope(primeiro + Dispatchers.IO)
        val modulo = abrirModulo(escopo, diretorio, disco)
        val grupoId = modulo.criarGrupo("Família 2026").valor()
        listOf("Ana", "Beto", "Carla Souza").forEach { modulo.adicionarParticipante(grupoId, it).valor() }
        modulo.sortearGrupo(grupoId).valor()
        // O app é fechado: o escopo do DataStore morre e o arquivo é tudo o que resta.
        primeiro.cancelAndJoin()

        val segundoEscopo = CoroutineScope(Job() + Dispatchers.IO)
        try {
            val reaberto = abrirModulo(segundoEscopo, diretorio, disco)

            val grupos = reaberto.observarGrupos().first()
            assertEquals(listOf("Família 2026"), grupos.map { it.nome })
            assertEquals(
                listOf("Ana", "Beto", "Carla Souza"),
                grupos.single().participantes.map(Participante::nome),
            )
            assertEquals(Situacao.Sorteado(emptySet(), emptySet()), grupos.single().situacao)
            assertEquals(
                EtapaInicial.Passagem(grupoId),
                reaberto.obterEtapaInicial(grupos),
            )
            // e o sorteio guardado continua selado: sortear de novo é recusado
            assertEquals(ResultadoGrupo.Erro(ErroGrupo.GrupoJaSorteado), reaberto.sortearGrupo(grupoId))
        } finally {
            segundoEscopo.coroutineContext[Job]!!.cancelAndJoin()
        }
    }
}
