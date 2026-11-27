package com.cdi.amigooculto.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * Varre o `src/main` de verdade (ADR-11): fronteiras de camada (ADR-1) e as proibições de sigilo, rede e
 * privacidade do threat model (T6, T9, T10, T18, T19). A lógica das regras está em [VerificadorDeArquitetura], que
 * tem teste próprio com violações em memória.
 */
class ArquiteturaTest {
    private val fontes: List<ArquivoFonte> by lazy {
        val raiz = File(requireNotNull(System.getProperty("amigo.src.main")) { "amigo.src.main ausente" })
        VerificadorDeArquitetura.lerFontes(raiz)
    }

    @Test
    fun a_varredura_enxerga_o_codigo_de_producao() {
        val caminhos = fontes.map { it.caminho }.toSet()
        listOf(
            "domain/Sorteador.kt",
            "MainActivity.kt",
            "di/AppContainer.kt",
            "navigation/AppNavHost.kt",
            "core/ui/TelaSegura.kt",
            "core/designsystem/componentes/PinField.kt",
            "core/designsystem/componentes/PinFieldDefaults.kt",
            "core/storage/DocumentStore.kt",
            "feature/grupo/domain/GrupoRepository.kt",
            "feature/grupo/data/GeradorDeSeedSeguro.kt",
            "feature/grupo/di/GrupoModule.kt",
            "feature/grupo/navigation/GrupoGraph.kt",
            "feature/grupo/presentation/inicio/InicioViewModel.kt",
            "feature/grupo/presentation/novogrupo/NovoGrupoViewModel.kt",
            "feature/grupo/presentation/participantes/ParticipantesViewModel.kt",
            "feature/grupo/presentation/participantes/ParticipantesScreen.kt",
            "feature/grupo/domain/MarcarDupla.kt",
            "feature/grupo/presentation/restricoes/RestricoesViewModel.kt",
            "feature/grupo/presentation/restricoes/RestricoesScreen.kt",
            "feature/revelacao/navigation/RevelacaoGraph.kt",
        ).forEach { assertTrue("a varredura não leu $it", it in caminhos) }
    }

    @Test
    fun producao_respeita_as_fronteiras_de_camada_e_as_proibicoes_de_sigilo() {
        assertEquals(emptyList<String>(), VerificadorDeArquitetura.violacoes(fontes))
    }

    /**
     * O hash do PIN é o `SecretKeyFactory` da plataforma (T21, T20): nenhuma biblioteca de criptografia entra no
     * que vai no APK. O lockfile do módulo é o que o Gradle trava (versões estritas), então ele é a fonte do que o
     * `releaseRuntimeClasspath` resolve; as ferramentas de build e de teste (Tink, BC, Conscrypt nos testes) ficam
     * de fora porque não estão nessa configuração.
     */
    @Test
    fun release_nao_traz_biblioteca_de_criptografia_nem_de_hash_de_senha() {
        val modulo = File(requireNotNull(System.getProperty("amigo.src.main"))).resolve("../../../").canonicalFile
        val travadas = modulo.resolve("gradle.lockfile").readLines()
            .filter { it.isNotBlank() && !it.startsWith("#") && it.contains('=') }
        val doRelease = travadas
            .filter { linha -> "releaseRuntimeClasspath" in linha.substringAfter('=').split(',') }
            .map { it.substringBefore('=') }

        assertTrue("o lockfile do release veio vazio: ${modulo.path}", doRelease.size > 20)
        val proibidas = listOf(
            "org.bouncycastle:", "org.conscrypt:", "com.google.crypto.tink:", "androidx.security:",
            "com.lambdapioneer.argon2kt:", "de.mkammerer:", "org.signal:", "com.password4j:", "at.favre.lib:",
            "org.mindrot:", "net.i2p.crypto:", "com.goterl:", "dev.whyoleg.cryptography:",
            "com.ionspin.kotlin:multiplatform-crypto", "org.jasypt:", "org.apache.commons:commons-crypto",
        )
        val achadas = doRelease.filter { coordenada -> proibidas.any { coordenada.startsWith(it) } }
        assertEquals("criptografia nova no releaseRuntimeClasspath", emptyList<String>(), achadas)
    }

    @Test
    fun o_pinfield_recebe_o_estado_do_chamador_e_nao_o_salva_nem_copia() {
        val doPinField = fontes.filter { it.caminho.startsWith("core/designsystem/componentes/PinField") }
        assertEquals(
            listOf("PinField.kt", "PinFieldDefaults.kt"),
            doPinField.map { it.caminho.substringAfterLast('/') }.sorted(),
        )
        assertEquals(emptyList<String>(), VerificadorDeArquitetura.violacoes(doPinField))
        val codigo = doPinField.joinToString(separator = " ") { VerificadorDeArquitetura.semComentarios(it.conteudo) }
        assertTrue("o PinField recebe o TextFieldState", "estado: TextFieldState" in codigo)
        assertFalse("o PinField não cria o estado", Regex("""\bTextFieldState\(""").containsMatchIn(codigo))
    }
}
