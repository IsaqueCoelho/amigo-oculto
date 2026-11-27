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

    @Test
    fun a_lista_fechada_de_copy_com_pin_e_vazia_no_w1() {
        assertEquals(emptySet<String>(), COPY_COM_PIN)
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

    private companion object {
        /** Recursos cuja copy pode falar em "rever" (só a copy com PIN, W2). Vazia no W1: acrescentar vai ao diff. */
        val COPY_COM_PIN: Set<String> = setOf()

        val PROMETE_REVER =
            Regex("\\b(rever|ver de novo|ver novamente|ver outra vez|consultar depois|voltar a ver|reve)\\b")

        fun prometeRever(texto: String): Boolean = PROMETE_REVER.containsMatchIn(semAcentos(texto))

        /** Sem acentos e em minúsculas: "Revê" e "REVER" valem o mesmo que "reve" e "rever". */
        fun semAcentos(texto: String): String =
            Normalizer.normalize(texto.lowercase(), Normalizer.Form.NFD).replace(Regex("\\p{Mn}+"), "")

        /** As tabelas de Copy das telas 1, 2, 3, 4, 6 e 12 (só o que é W1), uma linha por recurso. */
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
            "grupo_inicio_comecar_outro" to "Começar outro grupo",
            // Tela 12 (W1)
            "grupo_outro_titulo" to "Começar outro grupo?",
            "grupo_outro_corpo" to
                "%1\$s vai ser apagado deste aparelho, com os nomes e o sorteio. Não dá para desfazer.",
            "grupo_outro_confirmar" to "Apagar e começar",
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
            "grupo_lista_travada" to "A lista ficou travada com o sorteio.",
            "grupo_guardar_segredo" to "Agora é guardar segredo até a troca.",
            "grupo_comecar_passagem" to "Começar a passagem",
            "grupo_continuar_passagem" to "Continuar a passagem",
            "grupo_item_pendente" to "%1\$s, pendente",
            "grupo_item_revelou" to "%1\$s, já revelou",
            "grupo_banner_falha_ao_salvar" to
                "Não deu para guardar a última mudança. Confira se o aparelho tem espaço.",
            // Tela 4 (o motivo do "Salvar" desabilitado é o da tela Editar grupo, que não tem outro)
            "grupo_editar_titulo" to "Editar nome",
            "grupo_editar_sem_mudanca" to "Nada mudou ainda.",
            // Tela 6
            "grupo_sortear_titulo" to "Sortear agora?",
            "grupo_sortear_corpo#one" to "%d pessoa entra no sorteio. Depois dele, a lista fica travada.",
            "grupo_sortear_corpo#other" to "%d pessoas entram no sorteio. Depois dele, a lista fica travada.",
            "grupo_sortear_corpo_w1" to "Para mudar alguém, só começando outro grupo.",
            "grupo_sortear_revisar" to "Revisar",
            "grupo_falha_titulo" to "Não deu para sortear",
        )
    }
}
