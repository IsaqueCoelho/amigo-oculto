package com.cdi.amigooculto.core.designsystem.componentes

import com.cdi.amigooculto.architecture.VerificadorDeArquitetura
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/** Varredura do código do design system: o que não pode existir em nenhum componente (T10, camada, domínio). */
class VarreduraDosComponentesTest {
    private val fontes by lazy {
        VerificadorDeArquitetura.lerFontes(File(requireNotNull(System.getProperty("amigo.src.main"))))
            .filter { it.caminho.startsWith("core/designsystem/") }
            .map { it.caminho to VerificadorDeArquitetura.semComentarios(it.conteudo) }
    }

    @Test
    fun a_varredura_enxerga_os_componentes() {
        val componentes = fontes.count { it.first.startsWith("core/designsystem/componentes/") }
        assertTrue("achou $componentes arquivos de componentes", componentes >= 13)
    }

    @Test
    fun nenhum_componente_usa_SelectionContainer() {
        val achados = fontes.filter { it.second.contains("SelectionContainer") }.map { it.first }
        assertEquals("SelectionContainer em componente (T10): $achados", emptyList<String>(), achados)
    }

    @Test
    fun nenhum_componente_define_autofill_nem_content_type() {
        val autofill = Regex("""\bcontentType\b|\bautofill\b|AutofillType""", RegexOption.IGNORE_CASE)
        val achados = fontes.filter { autofill.containsMatchIn(it.second) }.map { it.first }
        assertEquals("autofill em componente (D3): $achados", emptyList<String>(), achados)
    }

    @Test
    fun tipos_e_funcoes_dos_componentes_nao_conhecem_o_dominio() {
        val declaracao = Regex("""\b(?:class|object|interface|fun)\s+(\w+)""")
        val proibido = Regex("grupo|participante|revelou|sorteio", RegexOption.IGNORE_CASE)
        val achados = fontes
            .filter { it.first.startsWith("core/designsystem/componentes/") }
            .flatMap { (caminho, codigo) ->
                declaracao.findAll(codigo).map { it.groupValues[1] }
                    .filter { nome -> proibido.containsMatchIn(nome) }
                    .map { "$caminho: $it" }
            }
        assertEquals("nomes de domínio no design system: $achados", emptyList<String>(), achados)
    }

    @Test
    fun o_design_system_nao_importa_feature_nem_o_app() {
        val achados = fontes.filter { (_, codigo) ->
            Regex("""import com\.cdi\.amigooculto\.(feature|domain|di|navigation)\b""").containsMatchIn(codigo)
        }.map { it.first }
        assertEquals("import proibido no design system: $achados", emptyList<String>(), achados)
    }
}
