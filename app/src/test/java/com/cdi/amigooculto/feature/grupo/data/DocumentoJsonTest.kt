package com.cdi.amigooculto.feature.grupo.data

import com.cdi.amigooculto.core.storage.DataStoreDocumentStore
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.domain.CredencialPin
import com.cdi.amigooculto.feature.grupo.domain.MarcaMonotonica
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.TentativasPin
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.domain.VezEmAndamento
import com.cdi.amigooculto.testsupport.assertToStringRedigido
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.int
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.put
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

/** ADR-3, ADR-13: o documento v1, a ida e volta do DTO, os campos aditivos do PIN e a corrente de migração. */
class DocumentoJsonTest {
    private val json: Json = DataStoreDocumentStore.JSON_PADRAO

    private fun fixture(nome: String): String = requireNotNull(javaClass.classLoader?.getResource("documento/$nome")) {
        "fixture $nome ausente"
    }.readText(Charsets.UTF_8).trim()

    private fun decodificar(texto: String): DocumentoDto = json.decodeFromString(DocumentoSerializer, texto)

    private fun codificar(documento: DocumentoDto): String = json.encodeToString(DocumentoSerializer, documento)

    /** A fixture v1 com a [credencial] (JSON) de PIN de Ana acrescentada ao sorteio do primeiro grupo. */
    private fun comPin(credencial: String): String = fixture("v1.json").replace(
        "\"revelados\":[\"p-ana\"]",
        "\"revelados\":[\"p-ana\"],\"pins\":{\"p-ana\":$credencial}",
    )

    @Test
    fun v1_json_decodifica() {
        val documento = decodificar(fixture("v1.json"))

        assertEquals(1, documento.versao)
        assertEquals(listOf("Família 2026", "Firma"), documento.grupos.map { it.nome })
        val familia = documento.grupos.first().paraCompleto()
        assertEquals(
            listOf("Ana", "Beto", "Carla Souza", "Davi"),
            familia.participantes.map { it.nome },
        )
        assertEquals(2, familia.restricoes.size)
        assertEquals(123456789L, familia.sorteio!!.seed)
        assertEquals("p-carla", familia.sorteio!!.pares["p-ana"])
        assertEquals(setOf("p-ana"), familia.sorteio!!.revelados)
        assertNull(documento.grupos.last().sorteio)
    }

    @Test
    fun v1_json_nao_tem_pins_nem_tentativas_e_o_dominio_os_le_vazios() {
        val familia = decodificar(fixture("v1.json")).grupos.first()

        assertNull(familia.sorteio!!.pins)
        assertNull(familia.sorteio!!.tentativas)
        assertEquals(emptyMap<String, CredencialPin>(), familia.paraCompleto().sorteio!!.credenciais)
        assertEquals(emptyMap<String, Any>(), familia.paraCompleto().sorteio!!.tentativas)
    }

    @Test
    fun v1_json_decodificado_e_codificado_de_novo_da_o_mesmo_texto() {
        val original = fixture("v1.json")

        assertEquals(original, codificar(decodificar(original)))
    }

    @Test
    fun v1_json_vira_o_modelo_de_leitura_sem_pares() {
        val grupos = decodificar(fixture("v1.json")).grupos.map { it.paraLeitura() }

        assertEquals(Situacao.Sorteado(revelados = setOf("p-ana"), comPin = emptySet()), grupos[0].situacao)
        assertEquals(Situacao.Montando, grupos[1].situacao)
        assertEquals(Participante("p-carla", "Carla Souza"), grupos[0].participantes[2])
        assertEquals(1764000300000L, grupos[0].atualizadoEm)
    }

    @Test
    fun ida_e_volta_do_dto_com_pins_e_tentativas_preenchidos_com_sentinelas() {
        val original = grupoSecretoCompleto()

        val texto = codificar(DocumentoDto(grupos = listOf(original.paraDto())))
        val volta = decodificar(texto).grupos.single().paraCompleto()

        assertEquals(original, volta)
        assertEquals(original.sorteio!!.credenciais, volta.sorteio!!.credenciais)
        assertEquals(original.sorteio!!.tentativas, volta.sorteio!!.tentativas)
        assertTrue(texto.contains("\"pins\":{\"id-ana\":{\"alg\":\"pbkdf2-sha256\",\"it\":600000,"))
        assertTrue(texto.contains("\"tentativas\":{\"id-ana\":{\"erros\":2,\"boot\":7,\"ms\":123456}}"))
        assertTrue(texto.contains(Sentinelas.hashEmBase64))
        assertTrue(texto.contains(Sentinelas.salEmBase64))
    }

    @Test
    fun tentativas_sem_ultimo_erro_fazem_ida_e_volta() {
        val original = grupoSecretoCompleto()
        val semMarca = original.copy(
            sorteio = original.sorteio!!.copy(
                tentativas = mapOf("id-ana" to com.cdi.amigooculto.feature.grupo.domain.TentativasPin(0, null)),
            ),
        )

        val volta = decodificar(codificar(DocumentoDto(grupos = listOf(semMarca.paraDto())))).grupos.single()

        assertEquals(semMarca, volta.paraCompleto())
    }

    @Test
    fun o_modelo_de_leitura_diz_quem_tem_pin_e_nunca_a_credencial() {
        val leitura = grupoSecretoCompleto().paraDto().paraLeitura()

        assertEquals(Situacao.Sorteado(revelados = setOf("id-ana"), comPin = setOf("id-ana")), leitura.situacao)
        assertEquals(grupoSecretoCompleto().paraLeitura(), leitura)
    }

    @Test
    fun sem_credenciais_o_documento_nao_tem_as_chaves_pins_nem_tentativas() {
        val completo = grupoSecretoCompleto()
        val semPin = completo.copy(sorteio = completo.sorteio!!.copy(credenciais = emptyMap(), tentativas = emptyMap()))

        val texto = codificar(DocumentoDto(grupos = listOf(semPin.paraDto())))

        assertFalse(texto.contains("pins"))
        assertFalse(texto.contains("tentativas"))
    }

    @Test
    fun v1_json_nao_tem_o_sinal_de_vez_e_o_dominio_o_le_nulo() {
        val familia = decodificar(fixture("v1.json")).grupos.first()

        assertNull(familia.sorteio!!.vezEmAndamento)
        assertNull(familia.paraCompleto().sorteio!!.vezEmAndamento)
        assertFalse(codificar(decodificar(fixture("v1.json"))).contains("vezEmAndamento"))
    }

    @Test
    fun o_sinal_de_vez_em_andamento_faz_ida_e_volta_e_o_modelo_de_leitura_o_mostra() {
        val original = grupoSecretoCompleto()
        val comSinal = original.copy(
            sorteio = original.sorteio!!.copy(vezEmAndamento = VezEmAndamento("id-beto", jaTocou = true)),
        )

        val texto = codificar(DocumentoDto(grupos = listOf(comSinal.paraDto())))
        val volta = decodificar(texto).grupos.single()

        assertEquals(comSinal, volta.paraCompleto())
        assertTrue(texto.contains("\"vezEmAndamento\":{\"participanteId\":\"id-beto\",\"jaTocou\":true}"))
        val leitura = volta.paraLeitura()
        assertEquals(
            Situacao.Sorteado(
                revelados = setOf("id-ana"),
                comPin = setOf("id-ana"),
                vezEmAndamento = VezEmAndamento("id-beto", jaTocou = true),
            ),
            leitura.situacao,
        )
        assertEquals(comSinal.paraLeitura(), leitura)
    }

    @Test
    fun sem_sinal_o_documento_nao_tem_a_chave() {
        val texto = codificar(DocumentoDto(grupos = listOf(grupoSecretoCompleto().paraDto())))

        assertFalse(texto.contains("vezEmAndamento"))
    }

    @Test
    fun toString_do_dto_do_sinal_e_redigido() {
        assertToStringRedigido(VezEmAndamentoDto("id-ze-segredo", jaTocou = true), "id-ze-segredo")
        assertToStringRedigido(VezEmAndamento("id-ze-segredo", jaTocou = true), "id-ze-segredo")
    }

    @Test
    fun v1_json_nao_tem_troca_e_o_dominio_a_le_nula() {
        val documento = decodificar(fixture("v1.json"))

        assertTrue(documento.grupos.all { it.troca == null })
        assertTrue(documento.grupos.all { it.paraCompleto().troca == null && it.paraLeitura().troca == null })
        assertFalse(codificar(documento).contains("troca"))
    }

    @Test
    fun v1_com_troca_json_decodifica_e_faz_ida_e_volta_no_mesmo_texto() {
        val original = fixture("v1-com-troca.json")

        val documento = decodificar(original)

        assertEquals(1, documento.versao)
        val (familia, firma, vizinhos) = documento.grupos.map { it.paraCompleto() }
        assertEquals(Troca(LocalDate.of(2026, 12, 20), "Casa da vó", 5_000L), familia.troca)
        assertEquals(Troca(data = null, local = "Sala de reuniões", valorCentavos = 4_990L), firma.troca)
        assertEquals(Troca(data = LocalDate.of(2025, 1, 5)), vizinhos.troca)
        assertEquals(original, codificar(documento))
        // O resto do grupo sorteado continua como na v1.
        assertEquals(123456789L, familia.sorteio!!.seed)
        assertEquals(setOf("p-ana"), familia.sorteio!!.revelados)
    }

    @Test
    fun a_troca_chega_ao_modelo_de_leitura_e_o_dominio_faz_ida_e_volta_pelo_dto() {
        val grupo = grupoSecretoCompleto()

        val volta = decodificar(codificar(DocumentoDto(grupos = listOf(grupo.paraDto())))).grupos.single()

        assertEquals(grupo.troca, volta.paraCompleto().troca)
        assertEquals(grupo.troca, volta.paraLeitura().troca)
        assertEquals(grupo, volta.paraCompleto())
    }

    @Test
    fun sem_troca_o_documento_nao_tem_a_chave_e_so_o_combinado_e_gravado() {
        val semTroca = grupoSecretoCompleto().copy(troca = null)
        val soLocal = grupoSecretoCompleto().copy(troca = Troca(local = "Salão"))

        assertFalse(codificar(DocumentoDto(grupos = listOf(semTroca.paraDto()))).contains("troca"))
        val texto = codificar(DocumentoDto(grupos = listOf(soLocal.paraDto())))
        assertTrue(texto.contains("\"troca\":{\"local\":\"Salão\"}"))
    }

    @Test
    fun data_ilegivel_na_troca_some_sem_derrubar_o_documento() {
        val texto = fixture("v1-com-troca.json").replace("2026-12-20", "20/12/2026")

        val grupos = decodificar(texto).grupos.map { it.paraCompleto() }

        assertEquals(3, grupos.size)
        assertEquals(Troca(local = "Casa da vó", valorCentavos = 5_000L), grupos.first().troca)
    }

    @Test
    fun troca_sem_nada_e_lida_como_sem_troca() {
        val texto = fixture("v1.json").replace("\"restricoes\":[]}]}", "\"restricoes\":[],\"troca\":{}}]}")

        assertNull(decodificar(texto).grupos.last().paraCompleto().troca)
    }

    @Test
    fun campo_desconhecido_de_uma_versao_futura_e_ignorado() {
        val texto = fixture("v1.json").replace("\"versao\":1", "\"versao\":1,\"troca\":{\"local\":\"casa\"}")

        assertEquals(2, decodificar(texto).grupos.size)
    }

    @Test
    fun documento_vazio_ou_so_com_versao_decodifica_como_sem_grupos() {
        assertEquals(DocumentoDto(), decodificar("{}"))
        assertEquals(emptyList<GrupoDto>(), decodificar("""{"versao":1}""").grupos)
    }

    @Test
    fun json_invalido_ou_credencial_ilegivel_nao_decodifica_e_o_erro_nao_cita_o_conteudo() {
        val invalidos = listOf(
            "não é json",
            """{"versao":1,"grupos":[{"id":"x"}]}""",
            """{"versao":"um"}""",
            """[]""",
            comPin("""{"it":600000,"sal":"???","hash":"AAAA"}"""),
            comPin("""{"it":0,"sal":"AAAA","hash":"AAAA"}"""),
        )

        for (texto in invalidos) {
            val erro = assertThrows(IllegalArgumentException::class.java) { decodificar(texto) }
            assertFalse(
                "a mensagem do erro cita o documento: ${erro.message}",
                erro.message.orEmpty().contains("Família"),
            )
        }
    }

    @Test
    fun serialization_exception_e_um_illegal_argument_para_o_serializador_do_core_trata_como_corrupcao() {
        assertTrue(IllegalArgumentException::class.java.isAssignableFrom(SerializationException::class.java))
    }

    // Migração encadeada (ADR-3): nada a migrar na v1, mas o gancho funciona.

    private val v1ParaV2: (JsonObject) -> JsonObject = { documento ->
        JsonObject(documento + ("passoV1" to JsonPrimitive(true)))
    }
    private val v2ParaV3: (JsonObject) -> JsonObject = { documento ->
        check(documento["passoV1"] != null) { "o passo da v2 tem de rodar depois do da v1" }
        JsonObject(documento + ("passoV2" to JsonPrimitive(true)))
    }

    private val v2ParaV3Simples: (JsonObject) -> JsonObject = { documento ->
        JsonObject(documento + ("passoV2" to JsonPrimitive(true)))
    }

    @Test
    fun a_migracao_da_v1_nao_faz_nada_porque_nao_ha_versao_anterior() {
        val documento = buildJsonObject { put("versao", 1) }

        assertEquals(documento, MigracaoDoDocumento.migrar(documento))
        assertEquals(emptyMap<Int, Any>(), MigracaoDoDocumento.PASSOS)
    }

    @Test
    fun a_migracao_encadeia_os_passos_em_ordem_e_atualiza_a_versao() {
        val v1 = buildJsonObject { put("versao", 1) }

        val v3 = MigracaoDoDocumento.migrar(v1, mapOf(1 to v1ParaV2, 2 to v2ParaV3), versaoAtual = 3)

        assertEquals(3, v3["versao"]!!.jsonPrimitive.int)
        assertNotNull(v3["passoV1"])
        assertNotNull(v3["passoV2"])
    }

    @Test
    fun a_migracao_comeca_na_versao_do_documento() {
        val v2 = buildJsonObject { put("versao", 2) }

        val v3 = MigracaoDoDocumento.migrar(v2, mapOf(2 to v2ParaV3Simples), versaoAtual = 3)

        assertEquals(3, v3["versao"]!!.jsonPrimitive.int)
        assertNull(v3["passoV1"])
    }

    @Test
    fun documento_sem_versao_e_tratado_como_v1() {
        val semVersao = buildJsonObject { put("grupos", "x") }

        val migrado = MigracaoDoDocumento.migrar(semVersao, mapOf(1 to v1ParaV2), versaoAtual = 2)

        assertEquals(2, migrado["versao"]!!.jsonPrimitive.int)
        assertNotNull(migrado["passoV1"])
    }

    @Test
    fun passo_que_falta_e_documento_ilegivel_e_nao_cita_o_conteudo() {
        val v1 = buildJsonObject {
            put("versao", 1)
            put("nome", "Zé Segredo")
        }

        val erro = assertThrows(IllegalArgumentException::class.java) {
            MigracaoDoDocumento.migrar(v1, emptyMap(), versaoAtual = 2)
        }

        assertFalse(erro.message.orEmpty().contains("Zé Segredo"))
    }

    @Test
    fun a_corrente_de_migracao_roda_ao_decodificar_o_documento() {
        // O serializador de produção usa MigracaoDoDocumento.PASSOS (vazio): a v1 decodifica sem passo nenhum.
        assertEquals(1, json.parseToJsonElement(fixture("v1.json")).jsonObject["versao"]!!.jsonPrimitive.int)
        assertEquals(1, decodificar(fixture("v1.json")).versao)
    }

    @Test
    fun toString_nao_vaza_o_dto_do_documento() {
        val documento = DocumentoDto(grupos = listOf(grupoSecretoCompleto().paraDto()))
        val segredos = arrayOf(
            Sentinelas.NOME_SECRETO,
            Sentinelas.ID_SECRETO,
            Sentinelas.ID_DO_GRUPO,
            "id-ana",
            Sentinelas.SEED.toString(),
            Sentinelas.LOCAL_DA_TROCA,
            Sentinelas.DATA_DA_TROCA,
            Sentinelas.VALOR_DA_TROCA.toString(),
            Sentinelas.hashEmBase64,
            Sentinelas.salEmBase64,
            "600000",
        )

        assertToStringRedigido(documento, *segredos)
        val grupo = documento.grupos.single()
        assertToStringRedigido(grupo, *segredos)
        assertToStringRedigido(grupo.participantes.first(), *segredos)
        assertToStringRedigido(grupo.restricoes.first(), *segredos)
        assertToStringRedigido(grupo.troca!!, *segredos)
        assertToStringRedigido(grupo.paraCompleto().troca!!, *segredos)
        assertToStringRedigido(grupo.paraLeitura(), Sentinelas.LOCAL_DA_TROCA, Sentinelas.DATA_DA_TROCA)
        val sorteio = grupo.sorteio!!
        assertToStringRedigido(sorteio, *segredos)
        assertToStringRedigido(sorteio.pins!!.getValue("id-ana"), *segredos)
        assertToStringRedigido(sorteio.tentativas!!.getValue("id-ana"), *segredos)
        assertToStringRedigido(listOf(documento), *segredos)
    }

    // v1-com-pin.json (TASK-021): imutável, como v1.json; o documento com PINs reais da ADR-13.

    @Test
    fun v1_com_pin_decodifica_e_o_dominio_le_as_credenciais_e_as_tentativas() {
        val familia = decodificar(fixture("v1-com-pin.json")).grupos.first().paraCompleto()

        assertEquals(setOf("p-ana", "p-beto"), familia.sorteio!!.credenciais.keys)
        val credencialDeAna = familia.sorteio!!.credenciais.getValue("p-ana")
        assertEquals(600_000, credencialDeAna.iteracoes)
        assertEquals(32, credencialDeAna.hash.size)
        assertEquals(16, credencialDeAna.sal.size)
        assertEquals(
            mapOf(
                "p-ana" to TentativasPin(erros = 3, ultimoErro = null),
                "p-beto" to TentativasPin(erros = 4, ultimoErro = MarcaMonotonica(boot = 12, ms = 987_654L)),
            ),
            familia.sorteio!!.tentativas,
        )
    }

    @Test
    fun v1_com_pin_faz_ida_e_volta_com_o_mesmo_texto() {
        val original = fixture("v1-com-pin.json")

        assertEquals(original, codificar(decodificar(original)))
        assertEquals(
            decodificar(original).grupos.map { it.paraCompleto() },
            decodificar(codificar(decodificar(original))).grupos.map { it.paraCompleto() },
        )
    }

    @Test
    fun v1_com_pin_no_modelo_de_leitura_so_diz_quem_tem_pin() {
        val leitura = decodificar(fixture("v1-com-pin.json")).grupos.first().paraLeitura()

        assertEquals(
            Situacao.Sorteado(revelados = setOf("p-ana", "p-beto"), comPin = setOf("p-ana", "p-beto")),
            leitura.situacao,
        )
    }

    @Test
    fun v1_json_e_v1_com_pin_json_decodificam_os_dois_com_o_mesmo_codigo() {
        assertEquals(2, decodificar(fixture("v1.json")).grupos.size)
        assertEquals(2, decodificar(fixture("v1-com-pin.json")).grupos.size)
        assertNull(decodificar(fixture("v1.json")).grupos.first().sorteio!!.pins)
        assertNotNull(decodificar(fixture("v1-com-pin.json")).grupos.first().sorteio!!.pins)
    }

    @Test
    fun credencial_gravada_com_menos_iteracoes_decodifica_como_esta_porque_o_it_e_por_credencial() {
        // `it` é gravado por credencial: subir o padrão depois não migra nada, e a conferência usa o gravado.
        val texto = comPin("""{"alg":"pbkdf2-sha256","it":1000,"sal":"AAAA","hash":"AAAA"}""")

        val credencial = decodificar(texto).grupos.first().paraCompleto().sorteio!!.credenciais.getValue("p-ana")

        assertEquals(1000, credencial.iteracoes)
    }
}
