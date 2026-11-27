package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.core.storage.DocumentStore
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmArquivo
import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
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

/** O datasource do grupo sobre o documento JSON: atômico, sem rastro depois de excluir, sem exceção para cima. */
@OptIn(ExperimentalCoroutinesApi::class)
class GrupoRepositoryDataStoreTest {
    private val diretorio: Path = "/dados/datastore".toPath()
    private val arquivo: Path = diretorio / "${DocumentoDoGrupo.NOME}.json"
    private val disco = FakeFileSystem()

    private fun TestScope.repositorio(sistema: FileSystem = disco): GrupoRepositoryDataStore {
        val fabrica = FabricaDeDocumentStoreEmArquivo(diretorio, backgroundScope, sistema)
        return GrupoRepositoryDataStore(DocumentoDoGrupo.abrir(fabrica))
    }

    private fun conteudoDoArquivo() = disco.read(arquivo) { readUtf8() }

    private fun assertSoODocumentoNaPasta() {
        val irmaos = disco.list(diretorio).map { it.name }
        assertEquals("só o documento deve ficar na pasta: $irmaos", listOf(arquivo.name), irmaos)
    }

    private val lista = participantes("Ana", "Beto", "Carla Souza")

    // Leitura e escrita

    @Test
    fun sem_arquivo_nao_ha_grupos() = runTest {
        val repositorio = repositorio()

        assertEquals(emptyList<Grupo>(), repositorio.observarGrupos().first())
        assertNull(repositorio.observar("g1").first())
        assertFalse(disco.exists(arquivo))
    }

    @Test
    fun criar_grava_e_as_leituras_enxergam_so_o_modelo_de_leitura() = runTest {
        val repositorio = repositorio()
        val grupo = grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista))

        assertEquals(ResultadoGrupo.Ok(Unit), repositorio.criar(grupo))

        assertEquals(listOf(grupo.paraLeitura()), repositorio.observarGrupos().first())
        assertEquals(grupo.paraLeitura(), repositorio.observar("g1").first())
        assertEquals(Situacao.Sorteado(emptySet(), emptySet()), repositorio.observar("g1").first()!!.situacao)
        assertSoODocumentoNaPasta()
    }

    @Test
    fun criar_duas_vezes_o_mesmo_id_substitui_em_vez_de_duplicar() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1", nome = "Antes"))

        repositorio.criar(grupoCompleto(id = "g1", nome = "Depois"))

        assertEquals(listOf("Depois"), repositorio.observarGrupos().first().map { it.nome })
    }

    @Test
    fun os_grupos_voltam_na_ordem_em_que_foram_criados() = runTest {
        val repositorio = repositorio()
        listOf("g1", "g2", "g3").forEach { repositorio.criar(grupoCompleto(id = it)) }

        assertEquals(listOf("g1", "g2", "g3"), repositorio.observarGrupos().first().map { it.id })
    }

    @Test
    fun alterar_aplica_grava_e_devolve_o_retorno() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista)))

        val resultado = repositorio.alterar("g1") { grupo ->
            Alteracao.Aplicar(grupo.copy(nome = "Novo nome"), retorno = grupo.participantes.size)
        }

        assertEquals(ResultadoGrupo.Ok(3), resultado)
        assertEquals("Novo nome", repositorio.observar("g1").first()!!.nome)
        assertTrue(conteudoDoArquivo().contains("Novo nome"))
    }

    @Test
    fun alterar_recusado_devolve_o_erro_e_nao_grava() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1"))
        val antes = conteudoDoArquivo()

        val resultado = repositorio.alterar<Unit>("g1") { Alteracao.Recusar(ErroGrupo.GrupoJaSorteado) }

        assertEquals(ResultadoGrupo.Erro(ErroGrupo.GrupoJaSorteado), resultado)
        assertEquals(antes, conteudoDoArquivo())
    }

    @Test
    fun alterar_grupo_inexistente_e_nao_encontrado_sem_chamar_a_transformacao() = runTest {
        val repositorio = repositorio()
        var chamou = false

        val resultado = repositorio.alterar("nao-existe") {
            chamou = true
            Alteracao.Recusar(ErroGrupo.NomeVazio)
        }

        assertEquals(ResultadoGrupo.Erro(ErroGrupo.NaoEncontrado), resultado)
        assertFalse(chamou)
    }

    @Test
    fun alterar_so_mexe_no_grupo_pedido() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1", nome = "Um"))
        repositorio.criar(grupoCompleto(id = "g2", nome = "Dois"))

        repositorio.alterar("g2") { Alteracao.Aplicar(it.copy(nome = "Dois alterado"), Unit) }

        assertEquals(listOf("Um", "Dois alterado"), repositorio.observarGrupos().first().map { it.nome })
    }

    @Test
    fun as_alteracoes_chegam_a_quem_esta_observando() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista)))

        repositorio.alterar("g1") { it.revelar("p1") }

        assertEquals(
            Situacao.Sorteado(revelados = setOf("p1"), comPin = emptySet()),
            repositorio.observar("g1").first()!!.situacao,
        )
    }

    // Concorrência (T16)

    @Test
    fun alterar_concorrente_revela_uma_vez() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista)))

        val resultados = (1..2).map { async { repositorio.alterar("g1") { it.revelar("p1") } } }.awaitAll()

        assertEquals(1, resultados.count { it is ResultadoGrupo.Ok })
        val recusadas = resultados.filterIsInstance<ResultadoGrupo.Erro>()
        assertEquals(listOf(ResultadoGrupo.Erro(ErroGrupo.JaRevelado)), recusadas)
        assertEquals(setOf("p1"), conteudoRevelados(repositorio))
    }

    @Test
    fun muitas_revelacoes_em_paralelo_nao_perdem_nenhuma_nem_repetem() = runTest {
        val repositorio = repositorio()
        val todos = participantes(*Array(20) { "Pessoa $it" })
        repositorio.criar(grupoCompleto(id = "g1", participantes = todos, sorteio = sorteioDeTeste(todos)))

        val pedidos = todos.flatMap { p -> List(2) { p.id } }
        val resultados = pedidos.map { id -> async { repositorio.alterar("g1") { it.revelar(id) } } }.awaitAll()

        assertEquals(20, resultados.count { it is ResultadoGrupo.Ok })
        assertEquals(20, resultados.count { it == ResultadoGrupo.Erro(ErroGrupo.JaRevelado) })
        assertEquals(todos.map { it.id }.toSet(), conteudoRevelados(repositorio))
    }

    // Falhas (T15, T6)

    @Test
    fun falha_de_gravacao_vira_FalhaAoSalvar_e_deixa_revelados_inalterado() = runTest {
        val sistema = SistemaQueFalha(disco)
        val repositorio = repositorio(sistema)
        repositorio.criar(grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista)))
        val antes = conteudoDoArquivo()

        sistema.falharAoGravar = true
        val resultado = repositorio.alterar("g1") { it.revelar("p1") }

        assertEquals(ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar), resultado)
        assertEquals(emptySet<String>(), conteudoRevelados(repositorio))
        assertEquals(antes, conteudoDoArquivo())
        assertSoODocumentoNaPasta()
    }

    @Test
    fun falha_ao_substituir_o_arquivo_deixa_o_documento_antigo_intacto_e_nenhum_tmp_sobra() = runTest {
        val sistema = SistemaQueFalha(disco)
        val repositorio = repositorio(sistema)
        repositorio.criar(grupoCompleto(id = "g1"))
        val antes = conteudoDoArquivo()

        sistema.falharAoSubstituir = true

        assertEquals(ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar), repositorio.criar(grupoCompleto(id = "g2")))
        assertEquals(ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar), repositorio.excluir("g1"))
        assertEquals(antes, conteudoDoArquivo())
        assertEquals(listOf("g1"), repositorio.observarGrupos().first().map { it.id })
        assertSoODocumentoNaPasta()
    }

    @Test
    fun depois_de_uma_falha_a_mesma_alteracao_funciona() = runTest {
        val sistema = SistemaQueFalha(disco)
        val repositorio = repositorio(sistema)
        repositorio.criar(grupoCompleto(id = "g1", participantes = lista, sorteio = sorteioDeTeste(lista)))
        sistema.falharAoSubstituir = true
        repositorio.alterar("g1") { it.revelar("p1") }

        sistema.falharAoSubstituir = false

        assertEquals(ResultadoGrupo.Ok(Unit), repositorio.alterar("g1") { it.revelar("p1") })
        assertEquals(setOf("p1"), conteudoRevelados(repositorio))
    }

    @Test
    fun o_erro_de_gravacao_nao_carrega_nome_seed_nem_par_mesmo_com_excecao_cheia_de_segredo() = runTest {
        val sistema = SistemaQueFalha(disco, mensagem = "${Sentinelas.NOME_SECRETO} ${Sentinelas.SEED} id-ana->id-beto")
        val repositorio = repositorio(sistema)
        repositorio.criar(grupoSecretoCompleto())
        sistema.falharAoGravar = true

        val resultado = repositorio.alterar(Sentinelas.ID_DO_GRUPO) { Alteracao.Aplicar(it.copy(nome = "outro"), Unit) }

        assertEquals(ResultadoGrupo.Erro(ErroGrupo.FalhaAoSalvar), resultado)
        val textos = listOf(resultado.toString(), ErroGrupo.FalhaAoSalvar.toString())
        for (texto in textos) {
            assertFalse(texto, texto.contains(Sentinelas.NOME_SECRETO))
            assertFalse(texto, texto.contains(Sentinelas.SEED.toString()))
            assertFalse(texto, texto.contains("id-ana"))
        }
        // O erro do domínio não é uma exceção: não há pilha nem causa encadeada que possa carregar a mensagem.
        assertFalse(Throwable::class.java.isAssignableFrom(ErroGrupo::class.java))
    }

    @Test
    fun excecao_inesperada_da_transformacao_nao_vira_FalhaAoSalvar_e_o_documento_fica() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1"))
        val antes = conteudoDoArquivo()

        val erro = runCatching { repositorio.alterar<Unit>("g1") { error("bug") } }.exceptionOrNull()

        assertTrue(erro is IllegalStateException)
        assertEquals(antes, conteudoDoArquivo())
    }

    @Test
    fun arquivo_corrompido_vira_documento_vazio_sem_excecao_e_aceita_gravar_de_novo() = runTest {
        disco.createDirectories(diretorio)
        disco.write(arquivo) { writeUtf8("{\"versao\":1,\"grupos\":[{\"id\":\"g1\",\"nome\":\"Zé Segredo") }
        val repositorio = repositorio()

        assertEquals(emptyList<Grupo>(), repositorio.observarGrupos().first())
        assertEquals(ResultadoGrupo.Ok(Unit), repositorio.criar(grupoCompleto(id = "g2")))

        assertEquals(listOf("g2"), repositorio.observarGrupos().first().map { it.id })
        assertSoODocumentoNaPasta()
    }

    @Test
    fun falha_de_leitura_do_disco_nao_derruba_quem_observa() = runTest {
        val documentos = object : DocumentStore<DocumentoDto> {
            override val dados: Flow<DocumentoDto> = flow { throw IOException("disco ilegível") }

            override suspend fun atualizar(transformacao: (DocumentoDto) -> DocumentoDto) = Unit
        }
        val repositorio = GrupoRepositoryDataStore(documentos)

        assertEquals(emptyList<Grupo>(), repositorio.observarGrupos().first())
        assertNull(repositorio.observar("g1").first())
    }

    // Exclusão (RN11, T17)

    @Test
    fun arquivo_sem_rastro_apos_excluir() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoSecretoCompleto())
        assertTrue("o cenário devia ter gravado o segredo", conteudoDoArquivo().contains(Sentinelas.NOME_SECRETO))
        assertTrue(conteudoDoArquivo().contains(Sentinelas.hashEmBase64))

        assertEquals(ResultadoGrupo.Ok(Unit), repositorio.excluir(Sentinelas.ID_DO_GRUPO))

        assertSemRastro()
        assertEquals(emptyList<Grupo>(), repositorio.observarGrupos().first())
        assertSoODocumentoNaPasta()
    }

    @Test
    fun arquivo_sem_rastro_apos_comecar_outro_grupo() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoSecretoCompleto())
        // "Começar outro grupo" (S10): apaga o grupo e cria um novo, sem nada em comum.
        repositorio.excluir(Sentinelas.ID_DO_GRUPO)
        val novos = participantes("Carla Souza", "Davi", "Eva")
        val novo = grupoCompleto(id = "g-novo", nome = "Firma", participantes = novos)

        repositorio.criar(novo)

        assertSemRastro()
        assertTrue(conteudoDoArquivo().contains("Firma"))
        assertEquals(listOf("g-novo"), repositorio.observarGrupos().first().map { it.id })
        assertSoODocumentoNaPasta()
    }

    @Test
    fun excluir_apaga_so_o_grupo_pedido_e_o_que_nao_existe_tambem_da_certo() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoSecretoCompleto())
        repositorio.criar(grupoCompleto(id = "g-fica", nome = "Fica", participantes = participantes("Carla Souza")))

        assertEquals(ResultadoGrupo.Ok(Unit), repositorio.excluir("nao-existe"))
        assertEquals(ResultadoGrupo.Ok(Unit), repositorio.excluir(Sentinelas.ID_DO_GRUPO))

        assertEquals(listOf("g-fica"), repositorio.observarGrupos().first().map { it.id })
    }

    private fun assertSemRastro() {
        val bytes = disco.read(arquivo) { readByteArray() }
        val texto = bytes.toString(Charsets.UTF_8)
        for (rastro in Sentinelas.rastros) {
            assertFalse("o arquivo ainda tem «$rastro»", texto.contains(rastro))
            assertFalse(
                "o arquivo ainda tem «$rastro» em UTF-16",
                bytes.indexOf(rastro.toByteArray(Charsets.UTF_16LE)) >= 0,
            )
        }
    }

    private fun ByteArray.indexOf(trecho: ByteArray): Int =
        (0..size - trecho.size).firstOrNull { inicio -> trecho.indices.all { this[inicio + it] == trecho[it] } } ?: -1

    // Documento bruto

    /** Os revelados que o documento tem agora, lidos do `GrupoCompleto` de verdade. */
    private suspend fun conteudoRevelados(repositorio: GrupoRepositoryDataStore): Set<String> {
        var revelados: Set<String> = emptySet()
        repositorio.alterar("g1") {
            revelados = it.sorteio!!.revelados
            Alteracao.Recusar(ErroGrupo.GrupoJaSorteado)
        }
        return revelados
    }

    private fun GrupoCompleto.revelar(id: String): Alteracao<Unit> {
        val selado = sorteio!!
        return when (val depois = selado.revelar(id)) {
            is ResultadoGrupo.Ok -> Alteracao.Aplicar(copy(sorteio = depois.valor), Unit)
            is ResultadoGrupo.Erro -> Alteracao.Recusar(depois.erro)
        }
    }

    /** Falhas de disco injetadas: ao abrir o temporário e ao movê-lo sobre o documento, com a [mensagem] dada. */
    private class SistemaQueFalha(delegado: FileSystem, private val mensagem: String = "falha injetada") :
        ForwardingFileSystem(delegado) {
        var falharAoGravar = false
        var falharAoSubstituir = false

        override fun openReadWrite(file: Path, mustCreate: Boolean, mustExist: Boolean): FileHandle {
            if (falharAoGravar) throw IOException(mensagem)
            return super.openReadWrite(file, mustCreate, mustExist)
        }

        override fun atomicMove(source: Path, target: Path) {
            if (falharAoSubstituir) throw IOException(mensagem)
            super.atomicMove(source, target)
        }
    }
}
