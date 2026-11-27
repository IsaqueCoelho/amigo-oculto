package com.cdi.amigooculto.architecture

import org.junit.Assert.assertEquals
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
            "core/storage/DocumentStore.kt",
            "feature/grupo/domain/GrupoRepository.kt",
            "feature/grupo/data/GeradorDeSeedSeguro.kt",
            "feature/grupo/di/GrupoModule.kt",
            "feature/grupo/navigation/GrupoGraph.kt",
            "feature/grupo/presentation/inicio/InicioViewModel.kt",
            "feature/grupo/presentation/novogrupo/NovoGrupoViewModel.kt",
            "feature/grupo/presentation/participantes/ParticipantesViewModel.kt",
            "feature/grupo/presentation/participantes/ParticipantesScreen.kt",
            "feature/revelacao/navigation/RevelacaoGraph.kt",
        ).forEach { assertTrue("a varredura não leu $it", it in caminhos) }
    }

    @Test
    fun producao_respeita_as_fronteiras_de_camada_e_as_proibicoes_de_sigilo() {
        assertEquals(emptyList<String>(), VerificadorDeArquitetura.violacoes(fontes))
    }
}
