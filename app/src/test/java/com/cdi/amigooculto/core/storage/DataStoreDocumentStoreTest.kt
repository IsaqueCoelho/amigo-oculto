package com.cdi.amigooculto.core.storage

import androidx.datastore.core.CorruptionException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.Serializable
import okio.Buffer
import okio.FileHandle
import okio.FileSystem
import okio.ForwardingFileSystem
import okio.IOException
import okio.Path
import okio.Path.Companion.toPath
import okio.fakefilesystem.FakeFileSystem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/** T15: o documento antigo sobrevive à falha de escrita, o corrompido vira o padrão e nenhum temporário sobra. */
@OptIn(ExperimentalCoroutinesApi::class)
class DataStoreDocumentStoreTest {
    @Serializable
    private data class DocumentoFicticio(val itens: List<String> = emptyList(), val versao: Int = 1)

    private val caminho: Path = "/dados/datastore/documento-ficticio.json".toPath()
    private val disco = FakeFileSystem()
    private val padrao = DocumentoFicticio()

    private fun TestScope.abrir(sistema: FileSystem = disco) = DataStoreDocumentStore(
        serializador = DocumentoFicticio.serializer(),
        valorPadrao = padrao,
        caminho = caminho,
        escopo = backgroundScope,
        sistemaDeArquivos = sistema,
    )

    @Test
    fun sem_arquivo_emite_o_valor_padrao() = runTest {
        assertEquals(padrao, abrir().dados.first())
    }

    @Test
    fun sem_gravacao_nenhum_arquivo_e_criado() = runTest {
        abrir().dados.first()
        assertFalse(disco.exists(caminho))
    }

    @Test
    fun atualizar_persiste_e_uma_nova_leitura_do_arquivo_enxerga_o_mesmo_documento() = runTest {
        abrir().atualizar { it.copy(itens = it.itens + "Ana") }

        assertEquals("""{"itens":["Ana"],"versao":1}""", disco.read(caminho) { readUtf8() })
    }

    @Test
    fun atualizacoes_seguidas_enxergam_o_resultado_da_anterior() = runTest {
        val armazenamento = abrir()
        armazenamento.atualizar { it.copy(itens = it.itens + "Ana") }
        armazenamento.atualizar { it.copy(itens = it.itens + "Beto") }
        assertEquals(listOf("Ana", "Beto"), armazenamento.dados.first().itens)
    }

    @Test
    fun atualizacoes_concorrentes_nao_perdem_nenhuma() = runTest {
        val armazenamento = abrir()
        val nomes = (1..20).map { "Pessoa $it" }
        nomes.map { nome -> launch { armazenamento.atualizar { it.copy(itens = it.itens + nome) } } }.joinAll()
        val itens = armazenamento.dados.first().itens
        assertEquals(nomes.size, itens.size)
        assertEquals(nomes.toSet(), itens.toSet())
    }

    @Test
    fun campo_desconhecido_no_arquivo_e_ignorado() = runTest {
        escrever("""{"itens":["Ana"],"versao":1,"campoDeUmaVersaoFutura":true}""")
        assertEquals(listOf("Ana"), abrir().dados.first().itens)
    }

    @Test
    fun falha_ao_abrir_a_escrita_deixa_o_documento_antigo_intacto_e_nenhum_tmp_sobra() = runTest {
        val sistema = SistemaQueFalha(disco)
        val armazenamento = abrir(sistema)
        armazenamento.atualizar { it.copy(itens = listOf("Ana")) }
        val antes = disco.read(caminho) { readUtf8() }

        sistema.falharAoGravar = true
        val erro = runCatching { armazenamento.atualizar { it.copy(itens = listOf("Beto")) } }.exceptionOrNull()

        assertTrue("esperava IOException, veio $erro", erro is IOException)
        assertEquals(listOf("Ana"), armazenamento.dados.first().itens)
        assertEquals(antes, disco.read(caminho) { readUtf8() })
        assertSemTemporarios()
    }

    @Test
    fun falha_ao_substituir_o_arquivo_deixa_o_documento_antigo_intacto_e_nenhum_tmp_sobra() = runTest {
        val sistema = SistemaQueFalha(disco)
        val armazenamento = abrir(sistema)
        armazenamento.atualizar { it.copy(itens = listOf("Ana")) }
        val antes = disco.read(caminho) { readUtf8() }

        sistema.falharAoSubstituir = true
        val erro = runCatching { armazenamento.atualizar { it.copy(itens = listOf("Beto")) } }.exceptionOrNull()

        assertTrue("esperava IOException, veio $erro", erro is IOException)
        assertEquals(listOf("Ana"), armazenamento.dados.first().itens)
        assertEquals(antes, disco.read(caminho) { readUtf8() })
        assertSemTemporarios()
    }

    @Test
    fun depois_de_uma_falha_a_mesma_alteracao_e_gravada_de_novo() = runTest {
        val sistema = SistemaQueFalha(disco)
        val armazenamento = abrir(sistema)
        armazenamento.atualizar { it.copy(itens = listOf("Ana")) }
        sistema.falharAoSubstituir = true
        runCatching { armazenamento.atualizar { it.copy(itens = listOf("Beto")) } }

        sistema.falharAoSubstituir = false
        armazenamento.atualizar { it.copy(itens = listOf("Beto")) }

        assertEquals(listOf("Beto"), armazenamento.dados.first().itens)
        assertEquals("""{"itens":["Beto"],"versao":1}""", disco.read(caminho) { readUtf8() })
        assertSemTemporarios()
    }

    @Test
    fun depois_de_uma_falha_a_proxima_alteracao_parte_do_que_esta_no_disco() = runTest {
        val sistema = SistemaQueFalha(disco)
        val armazenamento = abrir(sistema)
        armazenamento.atualizar { it.copy(itens = listOf("Ana")) }
        sistema.falharAoSubstituir = true
        runCatching { armazenamento.atualizar { it.copy(itens = it.itens + "Beto") } }
        sistema.falharAoSubstituir = false

        armazenamento.atualizar { it.copy(itens = it.itens + "Carla") }

        assertEquals(listOf("Ana", "Carla"), armazenamento.dados.first().itens)
        assertEquals("""{"itens":["Ana","Carla"],"versao":1}""", disco.read(caminho) { readUtf8() })
    }

    @Test
    fun arquivo_corrompido_vira_o_documento_padrao_sem_excecao_na_abertura() = runTest {
        escrever("{\"itens\": [\"Ana\", ")
        assertEquals(padrao, abrir().dados.first())
    }

    @Test
    fun arquivo_vazio_vira_o_documento_padrao() = runTest {
        escrever("")
        assertEquals(padrao, abrir().dados.first())
    }

    @Test
    fun documento_corrompido_volta_a_aceitar_gravacao_e_nenhum_tmp_sobra() = runTest {
        escrever("não é json")
        val armazenamento = abrir()
        armazenamento.atualizar { it.copy(itens = listOf("Ana")) }
        assertEquals(listOf("Ana"), armazenamento.dados.first().itens)
        assertSemTemporarios()
    }

    @Test
    fun excecao_de_corrupcao_nao_cita_o_arquivo_nem_encadeia_a_causa() = runTest {
        val serializador = SerializadorJson(DocumentoFicticio.serializer(), padrao, DataStoreDocumentStore.JSON_PADRAO)
        val leitura = Buffer().writeUtf8("""{"itens":["Zé Segredo",""")

        val erro = runCatching { serializador.readFrom(leitura) }.exceptionOrNull()

        assertTrue("esperava CorruptionException, veio $erro", erro is CorruptionException)
        assertFalse(erro!!.stackTraceToString().contains("Zé Segredo"))
        assertNull(erro.cause)
    }

    private fun escrever(texto: String) {
        disco.createDirectories(caminho.parent!!)
        disco.write(caminho) { writeUtf8(texto) }
    }

    private fun assertSemTemporarios() {
        val irmaos = disco.list(caminho.parent!!).map { it.name }
        assertEquals("só o documento deve ficar na pasta: $irmaos", listOf(caminho.name), irmaos)
    }

    /** Falhas de disco injetadas: ao abrir o arquivo temporário e ao movê-lo sobre o documento. */
    private class SistemaQueFalha(delegado: FileSystem) : ForwardingFileSystem(delegado) {
        var falharAoGravar = false
        var falharAoSubstituir = false

        override fun openReadWrite(file: Path, mustCreate: Boolean, mustExist: Boolean): FileHandle {
            if (falharAoGravar) throw IOException("falha injetada ao gravar")
            return super.openReadWrite(file, mustCreate, mustExist)
        }

        override fun atomicMove(source: Path, target: Path) {
            if (falharAoSubstituir) throw IOException("falha injetada ao substituir")
            super.atomicMove(source, target)
        }
    }
}
