package com.cdi.amigooculto.res

import com.cdi.amigooculto.feature.grupo.domain.LIMITE_DE_PARTICIPANTES
import com.cdi.amigooculto.testsupport.carregarXml
import com.cdi.amigooculto.testsupport.raizDoMain
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.w3c.dom.Element
import java.io.File
import java.text.Normalizer

/**
 * Os textos da interface (`res/values/strings*.xml`): o bloco D6 do threat model (nenhuma copy do W1 promete "rever") e
 * a igualdade com as tabelas de Copy de `docs/design/TASK-003/DESIGN.md` (check 5).
 */
class StringsTest {
    /** Nome do recurso → texto (plurais: `nome#quantidade`). Varre todos os `strings*.xml`, os futuros também. */
    private val textos: Map<String, String> by lazy {
        val pasta = File(raizDoMain(), "res/values")
        val arquivos = pasta.listFiles { arquivo -> arquivo.name.startsWith("strings") && arquivo.extension == "xml" }
        requireNotNull(arquivos) { "sem $pasta" }.sortedBy { it.name }.flatMap { lerTextos(it) }.toMap()
    }

    private fun lerTextos(arquivo: File): List<Pair<String, String>> {
        val raiz = carregarXml(arquivo).documentElement
        return filhosDe(raiz).flatMap { elemento ->
            val nome = elemento.getAttribute("name")
            when (elemento.tagName) {
                "string" -> listOf(nome to elemento.textContent)

                "plurals" -> filhosDe(elemento)
                    .map { "$nome#${it.getAttribute("quantity")}" to it.textContent }

                else -> emptyList()
            }
        }
    }

    private fun filhosDe(pai: Element): List<Element> =
        (0 until pai.childNodes.length).mapNotNull { pai.childNodes.item(it) as? Element }

    @Test
    fun a_varredura_enxerga_todos_os_arquivos_de_texto() {
        val nomes = textos.keys
        assertTrue("app_name" in nomes)
        assertTrue("ds_voltar" in nomes)
        assertTrue("ds_raspadinha_descricao" in nomes)
        assertTrue("grupo_sortear_titulo" in nomes)
    }

    // --- bloco D6: nenhuma copy do W1 promete rever ---

    @Test
    fun nenhuma_copy_do_w1_promete_rever() {
        val achados = textos.filter { (nome, texto) ->
            nome.substringBefore('#') !in COPY_COM_PIN && prometeRever(texto)
        }
        assertEquals("copy que promete rever fora de COPY_COM_PIN", emptyMap<String, String>(), achados)
    }

    @Test
    fun o_detector_pega_cada_forma_de_prometer_rever_e_so_elas() {
        listOf(
            "Dá para rever o seu amigo.",
            "Quer VER DE NOVO?",
            "Toque para ver novamente",
            "ver outra vez",
            "Dá para consultar depois",
            "Para voltar a ver o nome",
            "Revê o nome",
        ).forEach { assertTrue("devia pegar: $it", prometeRever(it)) }
        listOf(
            "Revelou",
            "Revelar sem raspar",
            "A lista ficou travada com o sorteio.",
            "Sem conta e sem internet: tudo fica só neste aparelho.",
            "Reverter",
            "Toque duas vezes para revelar",
        ).forEach { assertFalse("não devia pegar: $it", prometeRever(it)) }
    }

    // --- bloco E5b, parte 2: a copy do PIN (lista fechada) ---

    @Test
    fun copy_de_rever_so_junto_do_pin() {
        val nomesDeTexto = textos.keys.map { it.substringBefore('#') }.toSet()
        assertEquals("nome fora dos strings*.xml", emptySet<String>(), COPY_COM_PIN - nomesDeTexto)
        val comTermo = textos.filter { (_, texto) -> prometeRever(texto) }.keys.map { it.substringBefore('#') }.toSet()
        assertEquals("copy com \"rever\" fora de COPY_COM_PIN", emptySet<String>(), comTermo - COPY_COM_PIN)
        // Fora da tela 15 (já dentro do Rever), toda copy com "rever" cita o PIN junto: "dá para rever com o seu PIN".
        val semPin = textos.filter { (nome, texto) ->
            val base = nome.substringBefore('#')
            prometeRever(texto) && base !in DA_TELA_DO_REVER && !texto.contains("PIN")
        }
        assertEquals("copy com \"rever\" sem a palavra PIN", emptyMap<String, String>(), semPin)
    }

    // --- check 5: os textos das telas do grupo são os da spec ---

    @Test
    fun os_textos_das_telas_do_grupo_sao_os_das_tabelas_de_copy() {
        val diferentes = ESPERADO.filter { (nome, esperado) -> textos[nome] != esperado }
        assertEquals("textos diferentes da spec", emptyMap<String, String?>(), diferentes.mapValues { textos[it.key] })
    }

    @Test
    fun todo_texto_do_grupo_esta_na_tabela_da_spec() {
        val fora = textos.keys.filter { it.startsWith("grupo_") && it !in ESPERADO }
        assertEquals("texto do grupo sem linha na tabela de copy", emptyList<String>(), fora)
    }

    @Test
    fun os_textos_do_design_system_da_troca_sao_os_da_spec() {
        val esperado = mapOf(
            "ds_cancelar" to "Cancelar",
            "ds_ok" to "Ok",
            "ds_mais_opcoes" to "Mais opções",
            "ds_troca_descricao" to "Troca: %1\$s.",
            "ds_troca_valor_descricao" to "valor sugerido %1\$s",
            "ds_troca_toque_para_editar" to "Toque para editar.",
        )
        val diferentes = esperado.filter { (nome, texto) -> textos[nome] != texto }
        assertEquals("textos diferentes da spec", emptyMap<String, String?>(), diferentes.mapValues { textos[it.key] })
    }

    @Test
    fun o_limite_de_pessoas_do_texto_e_o_do_dominio() {
        assertEquals(50, LIMITE_DE_PARTICIPANTES)
        assertEquals("O grupo chegou a $LIMITE_DE_PARTICIPANTES pessoas, o máximo.", textos["grupo_erro_limite"])
    }

    @Test
    fun nenhum_texto_do_grupo_leva_emoji_nem_tecnicismo() {
        val proibidos = Regex(
            "[\\u2600-\\u27BF\\uD83C-\\uD83E]|\\b(usu[aá]rio|match|deletar|resultado)\\b",
            RegexOption.IGNORE_CASE,
        )
        val achados = textos.filter { (nome, texto) -> nome.startsWith("grupo_") && proibidos.containsMatchIn(texto) }
        assertEquals(emptyMap<String, String>(), achados)
    }

    // --- TASK-016: Quem não se tira ---

    @Test
    fun a_copy_das_duplas_nao_promete_rever_e_nao_leva_o_vocabulario_do_sorteio_para_a_tela() {
        val duplas = textos.filter { (nome, _) ->
            nome.startsWith("grupo_restricoes_") || nome.startsWith("grupo_duplas") || nome.startsWith("grupo_falha_")
        }
        assertTrue(duplas.isNotEmpty())
        assertEquals(emptyMap<String, String>(), duplas.filterValues { prometeRever(it) })
        // A tela de duplas só fala de quem não pode se tirar: nada de "tirou" ou "sorteado" (resultado) por par.
        val deResultado = Regex("\\b(tirou|sorteou|sorteado|sorteada)\\b")
        assertEquals(emptyMap<String, String>(), duplas.filterValues { deResultado.containsMatchIn(it) })
    }

    @Test
    fun o_texto_da_tela_so_leitura_nao_convida_a_marcar_nada() {
        val leitura = textos.filterKeys { it.startsWith("grupo_restricoes_somente_leitura") }
        assertEquals(2, leitura.size)
        leitura.forEach { (nome, texto) ->
            val convida = Regex("\\b(marque|marcar|desmarque)\\b", RegexOption.IGNORE_CASE).containsMatchIn(texto)
            assertFalse("$nome convida a marcar: $texto", convida)
        }
    }

    // --- TASK-019: Refazer o sorteio ---

    @Test
    fun a_copy_de_refazer_nao_promete_rever_nao_fala_de_par_nem_de_seed_e_os_pins_ficam_a_parte() {
        val refazer = textos.filter { (nome, _) ->
            nome.startsWith("grupo_refazer_") || nome == "grupo_sorteio_desfeito" || nome == "grupo_lista_travada"
        }
        assertEquals(8, refazer.size)
        assertEquals(emptyMap<String, String>(), refazer.filterValues { prometeRever(it) })
        val deSegredo = Regex("\\b(seed|par|pares|sorteado|sorteada)\\b", RegexOption.IGNORE_CASE)
        assertEquals(emptyMap<String, String>(), refazer.filterValues { deSegredo.containsMatchIn(it) })
        // O aviso dos PINs é um recurso só dele: nenhum corpo o traz, e a tela só o junta quando há PIN (check 5).
        val corpos = refazer.filterKeys { it.startsWith("grupo_refazer_corpo_") }
        assertEquals(3, corpos.size)
        assertEquals(emptyMap<String, String>(), corpos.filterValues { it.contains("PIN") })
        assertEquals("Os PINs criados deixam de valer.", textos["grupo_refazer_pins"])
    }

    @Test
    fun o_sortear_agora_nao_manda_mais_comecar_outro_grupo() {
        assertFalse("grupo_sortear_corpo_w1" in textos)
        assertEquals("Para mudar alguém, é preciso refazer o sorteio.", textos["grupo_sortear_corpo_refazer"])
        assertTrue(textos.values.none { it.contains("só começando outro grupo") })
    }

    private companion object {
        /** Recursos cuja copy pode falar em "rever": só a copy com PIN (W2). Lista fechada: acrescentar vai ao diff. */
        val COPY_COM_PIN: Set<String> = setOf(
            "revelacao_pin_titulo",
            "revelacao_pin_rotulo",
            "revelacao_vez_decore_com_pin",
            // Telas 3, 7 e 10: o item com PIN, a linha do status e a nota do Fim.
            "revelacao_item_revelou_com_pin",
            "revelacao_item_apoio_rever",
            "revelacao_fim_nota_pin",
            "grupo_item_revelou_com_pin",
            "grupo_item_apoio_rever",
            "grupo_status_rever",
            // Tela 15: já dentro do Rever, só o subtítulo cita "ver de novo".
            "rever_subtitulo",
        )

        /** A tela 15 já está dentro do Rever: a copy dela fala em ver de novo sem repetir a palavra PIN. */
        val DA_TELA_DO_REVER: Set<String> = setOf("rever_subtitulo", "rever_apoio")

        val PROMETE_REVER =
            Regex("\\b(rever|ver de novo|ver novamente|ver outra vez|consultar depois|voltar a ver|reve)\\b")

        fun prometeRever(texto: String): Boolean = PROMETE_REVER.containsMatchIn(semAcentos(texto))

        /** Sem acentos e em minúsculas: "Revê" e "REVER" valem o mesmo que "reve" e "rever". */
        fun semAcentos(texto: String): String =
            Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

        /**
         * As tabelas de Copy das telas 1, 2, 3, 4, 6 e 12 (W1), a tela 5 e a linha de duplas da 3, e a troca da 2, 3 e
         * 10 (W2); a tela 1 com grupos e a 12 "Apagar o grupo?" (W2, TASK-018) trocam as do "Começar outro grupo"; a 11
         * "Refazer o sorteio?", o banner e a lista travada com o caminho para destravar (W2, TASK-019) trocam as do W1.
         */
        val ESPERADO: Map<String, String> = mapOf(
            "grupo_acao_cancelar" to "Cancelar",
            "grupo_acao_salvar" to "Salvar",
            "grupo_acao_tentar_de_novo" to "Tentar de novo",
            "grupo_acao_desfazer" to "Desfazer",
            "grupo_acao_entendi" to "Entendi",
            "grupo_pessoas#one" to "%d pessoa",
            "grupo_pessoas#other" to "%d pessoas",
            "grupo_progresso#one" to "%1\$d de %2\$d revelou",
            "grupo_progresso#other" to "%1\$d de %2\$d revelaram",
            "grupo_todos_revelaram" to "Todos revelaram",
            "grupo_status_montando" to "Montando",
            "grupo_status_sorteado" to "Sorteado",
            "grupo_status_concluido" to "Concluído",
            "grupo_chip_pendente" to "Pendente",
            "grupo_chip_revelou" to "Revelou",
            // Tela 1
            "grupo_inicio_letreiro" to "Amigo Oculto",
            "grupo_inicio_apoio" to "Sorteie, passe o celular e cada um raspa o seu. Ninguém fica sabendo dos outros.",
            "grupo_inicio_criar" to "Criar grupo",
            "grupo_inicio_privacidade" to "Sem conta e sem internet: tudo fica só neste aparelho.",
            "grupo_inicio_titulo" to "Meus grupos",
            "grupo_inicio_novo" to "Novo grupo",
            "grupo_apagado" to "%1\$s foi apagado.",
            "grupo_cartao_troca" to "troca %1\$s",
            // Tela 12 · Apagar o grupo? [W2] (TASK-018)
            "grupo_apagar_menu" to "Apagar grupo",
            "grupo_apagar_titulo" to "Apagar o grupo %1\$s?",
            "grupo_apagar_corpo" to
                "Os nomes, as duplas, a troca, o sorteio e os PINs somem deste aparelho. Não dá para desfazer.",
            "grupo_apagar_pendentes#one" to "Ainda tem %d pessoa sem revelar.",
            "grupo_apagar_pendentes#other" to "Ainda tem %d pessoas sem revelar.",
            "grupo_apagar_confirmar" to "Apagar grupo",
            // Tela 2 (W1)
            "grupo_novo_titulo" to "Novo grupo",
            "grupo_novo_rotulo" to "Nome do grupo",
            "grupo_novo_apoio" to "Ex.: Família 2026, Firma",
            "grupo_novo_erro_vazio" to "Dá um nome para o grupo.",
            "grupo_novo_motivo" to "Escreva o nome do grupo para continuar.",
            "grupo_novo_criar" to "Criar grupo",
            "grupo_novo_salvando" to "Salvando…",
            "grupo_novo_falha_ao_salvar" to "Não deu para guardar. Tente de novo.",
            "grupo_descartar_titulo" to "Descartar o novo grupo?",
            "grupo_descartar_corpo" to "O que você escreveu não vai ser guardado.",
            "grupo_descartar_continuar" to "Continuar editando",
            "grupo_descartar_confirmar" to "Descartar",
            // Tela 2 · Editar grupo e a troca [W2] (TASK-017)
            "grupo_editar_grupo" to "Editar grupo",
            "grupo_troca_titulo" to "A troca",
            "grupo_troca_apoio" to "Opcional. Dá para combinar depois.",
            "grupo_data_rotulo" to "Data",
            "grupo_data_apoio" to "Toque para escolher",
            "grupo_data_passou" to "Essa data já passou.",
            "grupo_data_tirar" to "Tirar a data",
            "grupo_data_escolher" to "Escolher a data",
            "grupo_local_rotulo" to "Local",
            "grupo_local_apoio" to "Ex.: casa da vó",
            "grupo_valor_rotulo" to "Valor sugerido",
            "grupo_valor_apoio" to "Por presente",
            "grupo_valor_prefixo" to "R$",
            "grupo_valor_descricao" to "Valor sugerido, em reais",
            "grupo_valor_erro" to "Use só números, como 50 ou 49,90.",
            "grupo_descartar_mudancas_titulo" to "Descartar as mudanças?",
            "grupo_descartar_mudancas_corpo" to "O grupo continua como estava.",
            // Tela 3
            "grupo_participantes_cabecalho" to "Participantes",
            "grupo_campo_rotulo" to "Nome de quem participa",
            "grupo_campo_apoio" to "Toque em Adicionar no teclado",
            "grupo_campo_adicionar" to "Adicionar",
            "grupo_privacidade" to "Os nomes ficam só neste aparelho. Ninguém, nem quem organiza, vê quem tirou quem.",
            "grupo_erro_nome_vazio" to "Escreva um nome.",
            "grupo_erro_nome_repetido" to "“%1\$s” já está no grupo.",
            "grupo_erro_limite" to "O grupo chegou a 50 pessoas, o máximo.",
            "grupo_vazio_titulo" to "Quem vai participar?",
            "grupo_vazio_corpo" to "Adicione pelo menos 3 nomes. Você também pode entrar na lista.",
            "grupo_remover_descricao" to "Remover %1\$s",
            "grupo_saiu_do_grupo" to "%1\$s saiu do grupo.",
            "grupo_faltam_para_sortear#one" to "Falta %d pessoa para sortear.",
            "grupo_faltam_para_sortear#other" to "Faltam %d pessoas para sortear.",
            "grupo_sortear" to "Sortear",
            "grupo_sorteando" to "Sorteando…",
            "grupo_sorteio_feito" to "Sorteio feito",
            "grupo_lista_travada" to "A lista ficou travada com o sorteio. Para mudar alguém, refaça o sorteio.",
            "grupo_guardar_segredo" to "Agora é guardar segredo até a troca.",
            "grupo_comecar_passagem" to "Começar a passagem",
            "grupo_continuar_passagem" to "Continuar a passagem",
            "grupo_item_pendente" to "%1\$s, pendente",
            "grupo_item_revelou" to "%1\$s, já revelou",
            // Tela 3 [W2]: o item com PIN, a linha do status e o recado de uma rota velha do Rever.
            "grupo_item_revelou_com_pin" to "%1\$s, já revelou. Toque duas vezes para rever com PIN.",
            "grupo_item_apoio_rever" to "Revelou · rever com PIN",
            "grupo_status_rever" to "Quem criou PIN pode rever o seu amigo: toque no nome.",
            "grupo_pins_perderam_o_valor" to "Os PINs deixaram de valer com o novo sorteio.",
            "grupo_banner_falha_ao_salvar" to
                "Não deu para guardar a última mudança. Confira se o aparelho tem espaço.",
            "grupo_troca_combinar" to "Combinar data, local e valor",
            // Tela 4 (o motivo do "Salvar" desabilitado é o da tela Editar grupo, que não tem outro)
            "grupo_editar_titulo" to "Editar nome",
            "grupo_editar_sem_mudanca" to "Nada mudou ainda.",
            // Tela 6
            "grupo_sortear_titulo" to "Sortear agora?",
            "grupo_sortear_corpo#one" to "%d pessoa entra no sorteio. Depois dele, a lista fica travada.",
            "grupo_sortear_corpo#other" to "%d pessoas entram no sorteio. Depois dele, a lista fica travada.",
            "grupo_sortear_corpo_refazer" to "Para mudar alguém, é preciso refazer o sorteio.",
            "grupo_sortear_revisar" to "Revisar",
            "grupo_falha_titulo" to "Não deu para sortear",
            // [W2] Quem não se tira: telas 3 (item 7, motivo do Sortear, snackbar), 5 e 6 (TASK-016)
            "grupo_restricoes_titulo" to "Quem não se tira",
            "grupo_restricoes_intro" to
                "Casal, irmãos, quem mora junto: marque duas pessoas e uma não vai tirar a outra.",
            "grupo_restricoes_poucos" to "Adicione pelo menos 3 pessoas antes de marcar quem não se tira.",
            "grupo_restricoes_vazio_titulo" to "Ninguém marcado ainda",
            "grupo_restricoes_vazio_corpo" to
                "Casais costumam preferir não se tirar. Marque duas pessoas e o sorteio respeita.",
            "grupo_restricoes_marcar" to "Marcar duas pessoas",
            "grupo_restricoes_dupla" to "%1\$s e %2\$s",
            "grupo_restricoes_dupla_apoio" to "não se tiram",
            "grupo_restricoes_desmarcar" to "Desmarcar %1\$s e %2\$s",
            "grupo_restricoes_desmarcada" to "%1\$s e %2\$s podem se tirar de novo.",
            "grupo_restricoes_aviso" to "Do jeito que está, não dá para sortear.",
            "grupo_restricoes_sheet_titulo" to "Quem não deve se tirar?",
            "grupo_restricoes_sheet_apoio" to "Uma não vai tirar a outra.",
            "grupo_restricoes_sheet_contador" to "%1\$d de 2",
            "grupo_restricoes_sheet_marcada" to "marcada, %1\$d de 2",
            "grupo_restricoes_sheet_ja_nao_se_tiram" to "Já não se tiram",
            "grupo_restricoes_sheet_escolha_2" to "Escolha 2 pessoas.",
            "grupo_restricoes_sheet_escolha_mais_1" to "Escolha mais 1 pessoa.",
            "grupo_duplas_ninguem" to "Ninguém marcado",
            "grupo_duplas#one" to "%d dupla",
            "grupo_duplas#other" to "%d duplas",
            "grupo_duplas_travam" to "Do jeito que está, não dá para sortear",
            "grupo_sortear_motivo_restricoes" to "As restrições travam o sorteio. Ajuste em Quem não se tira.",
            "grupo_saiu_da_dupla" to "%1\$s saiu do grupo e da dupla com %2\$s.",
            "grupo_nomes_e" to "%1\$s e %2\$s",
            "grupo_nomes_e_mais#one" to "%1\$s e mais %2\$d pessoa",
            "grupo_nomes_e_mais#other" to "%1\$s e mais %2\$d pessoas",
            "grupo_falha_fechar" to "Fechar",
            "grupo_falha_ajustar" to "Ajustar restrições",
            // Tela 11 · Refazer o sorteio? [W2] e o banner da tela 3 (TASK-019)
            "grupo_refazer_sorteio" to "Refazer sorteio",
            "grupo_refazer_titulo" to "Refazer o sorteio de %1\$s?",
            "grupo_refazer_corpo_com_revelacoes" to
                "Quem já revelou (%1\$d de %2\$d) perde o que viu: todo mundo volta para pendente e quem tirou quem " +
                "vai mudar. O grupo volta para a montagem e você sorteia de novo.",
            "grupo_refazer_corpo_ninguem" to
                "Ninguém revelou ainda. O grupo volta para a montagem e você sorteia de novo.",
            "grupo_refazer_corpo_concluido" to
                "Todo mundo já revelou. Refazendo, cada um vai raspar de novo e quem tirou quem vai mudar.",
            "grupo_refazer_pins" to "Os PINs criados deixam de valer.",
            "grupo_sorteio_desfeito" to "Sorteio desfeito. Ajuste a lista se precisar e sorteie de novo.",
            // Depois do sorteio (D9 = A) a tela 5 é só leitura; a spec não traz estes dois textos: ficam à parte.
            "grupo_restricoes_somente_leitura" to "O sorteio já foi feito, então as duplas não mudam.",
            "grupo_restricoes_somente_leitura_vazio" to "Nenhuma dupla foi marcada antes do sorteio.",
        )
    }
}
