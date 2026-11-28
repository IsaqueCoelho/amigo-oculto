package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.core.storage.DataStoreDocumentStore
import com.cdi.amigooculto.core.storage.DocumentStore
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmArquivo
import com.cdi.amigooculto.domain.SorteadorProvider
import com.cdi.amigooculto.feature.grupo.domain.Alteracao
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.ExcluirGrupo
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeSeedFixo
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.GrupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepositoryFalso
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.RefazerSorteio
import com.cdi.amigooculto.feature.grupo.domain.RelogioFalso
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.SortearGrupo
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento
import com.cdi.amigooculto.feature.grupo.domain.grupoCompleto
import com.cdi.amigooculto.feature.grupo.domain.participantes
import com.cdi.amigooculto.feature.grupo.domain.sorteioDeTeste
import com.cdi.amigooculto.feature.grupo.domain.valor
import com.cdi.amigooculto.feature.revelacao.domain.AmigoRevelado
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePinFalso
import com.cdi.amigooculto.feature.revelacao.domain.PIN_SENTINELA
import com.cdi.amigooculto.feature.revelacao.domain.PinPreparado
import com.cdi.amigooculto.feature.revelacao.domain.PrepararPin
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonicoFalso
import com.cdi.amigooculto.feature.revelacao.domain.ResultadoRever
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
import com.cdi.amigooculto.feature.revelacao.domain.ReverAmigo
import com.cdi.amigooculto.feature.revelacao.domain.pinDe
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
import java.util.Base64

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

    /**
     * TASK-018, E3 (T14, T17, RN11): "Apagar grupo" pelo caso de uso `ExcluirGrupo`, com um grupo cujo `SorteioSelado`
     * já traz as credenciais de PIN e as tentativas montadas aqui (hash, sal, dois erros): depois de apagar, o arquivo
     * não tem nome, id, seed, pares, o Base64 do hash e do sal nem as chaves `pins` e `tentativas`.
     */
    @Test
    fun arquivo_sem_rastro_apos_excluir() = runTest {
        val repositorio = repositorio()
        val excluirGrupo = ExcluirGrupo(repositorio)
        repositorio.criar(grupoSecretoCompleto())
        val antes = conteudoDoArquivo()
        assertTrue("o cenário devia ter gravado o segredo", antes.contains(Sentinelas.NOME_SECRETO))
        assertTrue(antes.contains(Sentinelas.hashEmBase64) && antes.contains(Sentinelas.salEmBase64))
        assertTrue("o cenário devia ter as credenciais e as tentativas", antes.contains("\"pins\""))
        assertTrue(antes.contains("\"tentativas\""))

        assertEquals(ResultadoGrupo.Ok(Unit), excluirGrupo(Sentinelas.ID_DO_GRUPO))

        assertSemRastro()
        assertEquals(emptyList<Grupo>(), repositorio.observarGrupos().first())
        assertSoODocumentoNaPasta()
    }

    @Test
    fun arquivo_sem_rastro_apos_apagar_e_criar_outro_grupo() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoSecretoCompleto())
        // Apagar o grupo e criar outro ("Novo grupo" nunca apaga): o que foi apagado não pode voltar.
        ExcluirGrupo(repositorio)(Sentinelas.ID_DO_GRUPO)
        val novos = participantes("Carla Souza", "Davi", "Eva")
        val novo = grupoCompleto(id = "g-novo", nome = "Firma", participantes = novos)

        repositorio.criar(novo)

        assertSemRastro()
        assertTrue(conteudoDoArquivo().contains("Firma"))
        assertEquals(listOf("g-novo"), repositorio.observarGrupos().first().map { it.id })
        assertSoODocumentoNaPasta()
    }

    @Test
    fun apagar_um_de_dois_grupos_deixa_o_outro_inteiro_e_o_arquivo_sem_rastro_do_apagado() = runTest {
        val repositorio = repositorio()
        val gente = participantes("Carla Souza", "Davi", "Eva")
        // Outra seed: a sentinela do apagado (123456789) não pode estar no grupo que fica.
        val fica = grupoCompleto(
            id = "g-fica",
            nome = "Fica",
            participantes = gente,
            sorteio = sorteioDeTeste(gente, seed = 555_000_111L),
        )
        repositorio.criar(grupoSecretoCompleto())
        repositorio.criar(fica)

        ExcluirGrupo(repositorio)(Sentinelas.ID_DO_GRUPO)

        assertSemRastro()
        assertEquals(listOf(fica.paraLeitura()), repositorio.observarGrupos().first())
        assertTrue(conteudoDoArquivo().contains("Fica"))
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

    // PIN para rever com o arquivo de verdade (TASK-021, ADR-13, RN11, RN12, T17, T21, T22, T24)

    private val hasherFalso = HasherDePinFalso()
    private val relogioMonotonico = RelogioMonotonicoFalso(boot = 5, ms = 40_000L)

    private suspend fun GrupoRepositoryDataStore.comUmGrupoRevelandoComPin(): List<String> {
        val gente = participantes("Ana", "Beto", "Carla Souza")
        criar(grupoCompleto(id = "g1", participantes = gente, sorteio = sorteioDeTeste(gente)))
        val pronto = PrepararPin(hasherFalso)(pinDe(PIN_SENTINELA)) as PinPreparado.Pronto
        RevelarAmigo(this, RelogioFalso()).invoke("g1", "p1", pronto.credencial)
        return listOf(
            Base64.getEncoder().encodeToString(pronto.credencial.hash),
            Base64.getEncoder().encodeToString(pronto.credencial.sal),
        )
    }

    @Test
    fun documento_nao_contem_o_pin() = runTest {
        val repositorio = repositorio()
        val (hash, sal) = repositorio.comUmGrupoRevelandoComPin()

        val bytes = disco.read(arquivo) { readByteArray() }
        for (codificacao in listOf(Charsets.UTF_8, Charsets.UTF_16LE, Charsets.UTF_16BE)) {
            val achado = bytes.indexOf(PIN_SENTINELA.toByteArray(codificacao))
            assertFalse("o PIN está no arquivo em $codificacao", achado >= 0)
        }
        val texto = bytes.toString(Charsets.UTF_8)
        val persistiuACredencial = texto.contains(hash) && texto.contains(sal) && texto.contains("\"pins\"")
        assertTrue("só a credencial persiste", persistiuACredencial)
    }

    @Test
    fun a_contagem_de_erros_vai_para_o_arquivo_e_sobrevive_ao_processo_morto() = runTest {
        val repositorio = repositorio()
        repositorio.comUmGrupoRevelandoComPin()
        val rever = ReverAmigo(repositorio, hasherFalso, relogioMonotonico)
        repeat(3) { rever("g1", "p1", pinDe("1357")) }

        val texto = conteudoDoArquivo()
        assertTrue(texto, texto.contains("\"tentativas\":{\"p1\":{\"erros\":3,\"boot\":5,\"ms\":40000}}"))
        // "Processo morto": um repositório novo, montado só do que está no arquivo, continua bloqueado.
        val doArquivo = DataStoreDocumentStore.JSON_PADRAO.decodeFromString(DocumentoSerializer, texto)
        val novo = GrupoRepositoryFalso(doArquivo.grupos.map { it.paraCompleto() })
        val depois = ReverAmigo(novo, hasherFalso, relogioMonotonico)("g1", "p1", pinDe(PIN_SENTINELA))
        assertEquals(ResultadoRever.Bloqueado(MarcaMonotonica(5, 70_000L)), depois)
    }

    @Test
    fun rever_de_verdade_no_arquivo_acerta_zera_e_nao_mexe_em_revelados_nem_atualizadoEm() = runTest {
        val repositorio = repositorio()
        repositorio.comUmGrupoRevelandoComPin()
        val antes = repositorio.observar("g1").first()!!
        val rever = ReverAmigo(repositorio, hasherFalso, relogioMonotonico)

        assertEquals(ResultadoRever.PinIncorreto(2), rever("g1", "p1", pinDe("1357")))
        assertEquals(ResultadoRever.Revisto(AmigoRevelado("Beto")), rever("g1", "p1", pinDe(PIN_SENTINELA)))

        assertEquals(antes, repositorio.observar("g1").first())
        assertFalse(conteudoDoArquivo().contains("\"tentativas\""))
    }

    @Test
    fun refazer_e_excluir_apagam_pins() = runTest {
        val repositorio = repositorio()
        val (hash, sal) = repositorio.comUmGrupoRevelandoComPin()
        ReverAmigo(repositorio, hasherFalso, relogioMonotonico)("g1", "p1", pinDe("1357"))
        assertTrue(conteudoDoArquivo().contains("\"pins\"") && conteudoDoArquivo().contains("\"tentativas\""))

        // Refazer o sorteio (D8, TASK-019): o sorteio volta a nulo e leva credenciais e tentativas junto.
        RefazerSorteio(repositorio, RelogioFalso())("g1").valor()
        for (rastro in listOf("pins", "tentativas", hash, sal, "pbkdf2")) {
            assertFalse("depois de refazer o arquivo ainda tem «$rastro»", conteudoDoArquivo().contains(rastro))
        }
        val rever = ReverAmigo(repositorio, hasherFalso, relogioMonotonico)
        assertEquals(ResultadoRever.NaoEncontrado, rever("g1", "p1", pinDe("1357")))

        // Excluir o grupo (RN11) leva tudo, inclusive um sorteio novo com credenciais e tentativas montadas.
        repositorio.excluir("g1")
        repositorio.criar(grupoSecretoCompleto())
        repositorio.excluir(Sentinelas.ID_DO_GRUPO)
        assertSemRastro()
    }

    // Refazer o sorteio com o arquivo de verdade (TASK-019, E4: T13, T17, RN9, RN10)

    /** O que só existe por causa do sorteio: seed, pares, revelações, PIN, tentativas e a vez interrompida. */
    private val rastrosDoSorteio = listOf(
        Sentinelas.SEED.toString(),
        Sentinelas.hashEmBase64,
        Sentinelas.salEmBase64,
        "\"sorteio\"",
        "\"seed\"",
        "\"pares\"",
        "\"revelados\"",
        "\"pins\"",
        "\"tentativas\"",
        "\"vezEmAndamento\"",
        "pbkdf2",
    )

    private fun grupoSecretoComVezInterrompida() = grupoSecretoCompleto().let {
        it.copy(sorteio = it.sorteio!!.copy(vezEmAndamento = VezEmAndamento("id-ana", jaTocou = true)))
    }

    /**
     * T13, T17, RN10: "Refazer sorteio" pelo caso de uso, com um `SorteioSelado` que já traz credenciais, tentativas
     * e a vez interrompida montadas aqui: depois, o arquivo não tem a seed, os pares, os revelados, o Base64 do hash e
     * do sal
     * nem as chaves `pins`, `tentativas` e `vezEmAndamento`; o grupo, a lista e a troca ficam.
     */
    @Test
    fun arquivo_sem_rastro_apos_refazer() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoSecretoComVezInterrompida())
        val antes = conteudoDoArquivo()
        for (rastro in rastrosDoSorteio) {
            assertTrue("o cenário devia ter gravado «$rastro»", antes.contains(rastro))
        }

        assertEquals(ResultadoGrupo.Ok(Unit), RefazerSorteio(repositorio, RelogioFalso())(Sentinelas.ID_DO_GRUPO))

        val bytes = disco.read(arquivo) { readByteArray() }
        val texto = bytes.toString(Charsets.UTF_8)
        for (rastro in rastrosDoSorteio) {
            assertFalse("depois de refazer o arquivo ainda tem «$rastro»", texto.contains(rastro))
            assertFalse("«$rastro» em UTF-16", bytes.indexOf(rastro.toByteArray(Charsets.UTF_16LE)) >= 0)
        }
        // O que não é do sorteio fica: o grupo, a lista, as duplas e a troca.
        val queFica = listOf(
            Sentinelas.NOME_SECRETO,
            "Ana",
            "Beto",
            Sentinelas.LOCAL_DA_TROCA,
            Sentinelas.DATA_DA_TROCA,
        )
        for (fica in queFica) {
            assertTrue("«$fica» devia ter ficado", texto.contains(fica))
        }
        assertEquals(Situacao.Montando, repositorio.observar(Sentinelas.ID_DO_GRUPO).first()!!.situacao)
        assertSoODocumentoNaPasta()
    }

    @Test
    fun sortear_de_novo_depois_de_refazer_grava_so_o_sorteio_novo() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoSecretoComVezInterrompida())
        RefazerSorteio(repositorio, RelogioFalso())(Sentinelas.ID_DO_GRUPO).valor()
        val seedNova = 987_654_321L
        val sortear = SortearGrupo(repositorio, SorteadorProvider.criar(), GeradorDeSeedFixo(seedNova), RelogioFalso())

        sortear(Sentinelas.ID_DO_GRUPO).valor()

        val texto = conteudoDoArquivo()
        assertTrue(texto.contains(seedNova.toString()))
        for (antigo in listOf(Sentinelas.SEED.toString(), Sentinelas.hashEmBase64, Sentinelas.salEmBase64)) {
            assertFalse("o sorteio novo herdou «$antigo»", texto.contains(antigo))
        }
        for (vazio in listOf("\"pins\"", "\"tentativas\"", "\"vezEmAndamento\"")) {
            assertFalse("o sorteio novo já nasce com $vazio", texto.contains(vazio))
        }
        val grupo = repositorio.observar(Sentinelas.ID_DO_GRUPO).first()!!
        assertEquals(Situacao.Sorteado(revelados = emptySet(), comPin = emptySet()), grupo.situacao)
    }

    @Test
    fun refazer_um_grupo_em_montagem_e_recusado_e_nao_regrava_o_arquivo() = runTest {
        val repositorio = repositorio()
        repositorio.criar(grupoCompleto(id = "g1", participantes = lista))
        val antes = conteudoDoArquivo()

        assertEquals(
            ResultadoGrupo.Erro(ErroGrupo.GrupoNaoSorteado),
            RefazerSorteio(repositorio, RelogioFalso())("g1"),
        )

        assertEquals(antes, conteudoDoArquivo())
    }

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
