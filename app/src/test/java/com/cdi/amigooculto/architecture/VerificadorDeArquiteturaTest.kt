package com.cdi.amigooculto.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

/** O verificador reprova cada violação em amostras de código em memória e aprova o código correto. */
class VerificadorDeArquiteturaTest {
    private fun reprovou(caminho: String, conteudo: String, trecho: String) {
        val achados = VerificadorDeArquitetura.violacoes(listOf(ArquivoFonte(caminho, conteudo)))
        assertTrue("esperava violação com «$trecho» em $caminho, veio $achados", achados.any { trecho in it })
    }

    private fun aprovou(caminho: String, conteudo: String) {
        assertEquals(emptyList<String>(), VerificadorDeArquitetura.violacoes(listOf(ArquivoFonte(caminho, conteudo))))
    }

    @Test
    fun reprova_log_do_android() {
        reprovou("core/Um.kt", "import android.util.Log\nfun f() { Log.d(\"x\", \"y\") }", "android.util.Log")
        reprovou("core/Um.kt", "fun f() { android.util.Log.i(\"x\", \"y\") }", "android.util.Log")
    }

    @Test
    fun reprova_saida_padrao_e_pilha_de_excecao() {
        reprovou("core/Um.kt", "fun f() { println(\"x\") }", "println")
        reprovou("core/Um.kt", "fun f() { print(\"x\") }", "print(")
        reprovou("core/Um.kt", "fun f(e: Exception) { e.printStackTrace() }", "printStackTrace")
        reprovou("core/Um.kt", "fun f() { System.out.println(\"x\") }", "System.out/err")
        reprovou("core/Um.kt", "fun f() { System.err.flush() }", "System.out/err")
    }

    @Test
    fun reprova_rede_webview_e_voz() {
        reprovou("core/Um.kt", "import java.net.URL", "java.net")
        reprovou("core/Um.kt", "import javax.net.ssl.SSLContext", "javax.net")
        reprovou("core/Um.kt", "import android.net.Uri", "android.net")
        reprovou("core/Um.kt", "import okhttp3.OkHttpClient", "okhttp3")
        reprovou("core/Um.kt", "import android.webkit.WebView", "android.webkit")
        reprovou("core/Um.kt", "import android.speech.tts.TextToSpeech", "android.speech.tts")
        reprovou("core/Um.kt", "fun f(voz: TextToSpeech) = Unit", "TextToSpeech")
    }

    @Test
    fun reprova_deep_link() {
        reprovou("navigation/Um.kt", "composable<Rota>(deepLinks = listOf())", "deepLinks")
        reprovou("navigation/Um.kt", "val l = navDeepLink<Rota>(basePath = \"x\")", "navDeepLink")
    }

    @Test
    fun reprova_selecao_copia_aviso_notificacao_e_intent_na_revelacao() {
        val proibidos = listOf(
            "SelectionContainer",
            "ClipboardManager",
            "ClipData",
            "Toast",
            "NotificationManager",
            "Intent",
        )
        for (proibido in proibidos) {
            reprovou("feature/revelacao/presentation/Tela.kt", "fun f() { val x = $proibido }", proibido)
        }
    }

    @Test
    fun aceita_selecao_e_aviso_fora_da_revelacao() {
        aprovou("feature/grupo/presentation/Tela.kt", "fun f() { SelectionContainer {} ; Toast.makeText() }")
        aprovou("navigation/AppNavHost.kt", "fun f(i: Intent) = Unit")
    }

    @Test
    fun reprova_estado_salvo_e_area_de_transferencia_no_pinfield() {
        val proibidos = listOf(
            "rememberSaveable",
            "rememberTextFieldState",
            "Saver",
            "SavedStateHandle",
            "Parcelize",
            "ClipboardManager",
            "ClipData",
            "SelectionContainer",
        )
        for (proibido in proibidos) {
            reprovou("core/designsystem/componentes/PinField.kt", "fun f() { val x = $proibido }", proibido)
            reprovou("core/designsystem/componentes/PinFieldDefaults.kt", "fun f() { val x = $proibido }", proibido)
        }
    }

    @Test
    fun aceita_o_estado_do_chamador_no_pinfield_e_aceita_o_resto_do_design_system() {
        aprovou("core/designsystem/componentes/PinField.kt", "fun f(estado: TextFieldState) = estado.text.length")
        aprovou("core/designsystem/componentes/AmigoTextField.kt", "fun f() { val x = rememberSaveable { 1 } }")
        aprovou("core/designsystem/componentes/PinField.kt", "// rememberTextFieldState, ClipboardManager: comentário")
    }

    @Test
    fun reprova_tipo_secreto_do_dominio_na_apresentacao() {
        for (secreto in listOf("GrupoCompleto", "SorteioSelado", "ResultadoSorteio")) {
            reprovou("feature/grupo/presentation/Estado.kt", "data class Estado(val s: $secreto)", secreto)
            reprovou("feature/revelacao/presentation/Estado.kt", "import x.y.$secreto", secreto)
        }
    }

    @Test
    fun aceita_tipo_secreto_do_dominio_fora_da_apresentacao() {
        aprovou("feature/grupo/data/Mapeador.kt", "fun f(s: SorteioSelado) = s")
        aprovou("feature/grupo/domain/Caso.kt", "fun f(g: GrupoCompleto) = g")
    }

    @Test
    fun reprova_gerador_previsivel_e_hora_do_sistema_na_data_do_grupo() {
        val amostras = mapOf(
            "import kotlin.random.Random" to "kotlin.random",
            "import java.util.Random" to "java.util.Random",
            "fun f() = Random(42).nextLong()" to "Random(",
            "fun f() = Random.Default.nextLong()" to "Random.Default",
            "fun f() = Math.random()" to "Math.random",
            "fun f() = System.currentTimeMillis()" to "System.currentTimeMillis",
        )
        for ((codigo, trecho) in amostras) {
            reprovou("feature/grupo/data/GeradorDeSeed.kt", codigo, trecho)
        }
    }

    @Test
    fun aceita_secure_random_e_aceita_o_gerador_fora_da_data_do_grupo() {
        aprovou(
            "feature/grupo/data/GeradorDeSeedSeguro.kt",
            "import java.security.SecureRandom\nclass G(private val a: SecureRandom = SecureRandom())",
        )
        aprovou("feature/grupo/domain/Regra.kt", "import kotlin.random.Random\nfun f() = Random(1).nextLong()")
        aprovou("feature/grupo/presentation/Algo.kt", "fun f() = System.currentTimeMillis()")
    }

    @Test
    fun reprova_dominio_que_importa_android_ou_camadas_de_fora() {
        reprovou("domain/Regra.kt", "import android.content.Context", "domínio importa framework Android")
        reprovou(
            "feature/grupo/domain/Regra.kt",
            "import androidx.compose.runtime.Composable",
            "domínio importa framework Android",
        )
        reprovou(
            "feature/grupo/domain/Regra.kt",
            "import com.cdi.amigooculto.feature.grupo.data.Repo",
            "domínio importa data",
        )
        reprovou(
            "feature/grupo/domain/Regra.kt",
            "import com.cdi.amigooculto.feature.grupo.presentation.Tela",
            "domínio importa data",
        )
        reprovou(
            "domain/Regra.kt",
            "import com.cdi.amigooculto.feature.grupo.navigation.GrupoRotas",
            "domínio importa data",
        )
    }

    @Test
    fun aceita_dominio_que_importa_so_dominio_e_kotlin() {
        aprovou(
            "feature/grupo/domain/Regra.kt",
            "import com.cdi.amigooculto.domain.Sorteador\n" +
                "import kotlin.random.Random\n" +
                "import kotlinx.coroutines.flow.Flow",
        )
    }

    @Test
    fun reprova_core_que_importa_feature_ou_dominio() {
        reprovou(
            "core/ui/Algo.kt",
            "import com.cdi.amigooculto.feature.grupo.domain.Grupo",
            "core importa fora de core",
        )
        reprovou("core/ui/Algo.kt", "import com.cdi.amigooculto.domain.Sorteador", "core importa fora de core")
    }

    @Test
    fun aceita_core_que_importa_core_e_recursos() {
        aprovou(
            "core/ui/Algo.kt",
            "import com.cdi.amigooculto.core.storage.DocumentStore\nimport com.cdi.amigooculto.R",
        )
    }

    @Test
    fun reprova_feature_que_importa_data_presentation_navigation_ou_di_de_outra_feature() {
        for (camada in listOf("data", "presentation", "navigation", "di")) {
            reprovou(
                "feature/revelacao/presentation/Tela.kt",
                "import com.cdi.amigooculto.feature.grupo.$camada.Algo",
                "feature revelacao importa $camada de feature grupo",
            )
        }
    }

    @Test
    fun aceita_feature_que_importa_o_dominio_de_outra_e_a_propria_camada() {
        aprovou(
            "feature/revelacao/data/Repo.kt",
            "import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository\n" +
                "import com.cdi.amigooculto.feature.revelacao.domain.Caso\n" +
                "import com.cdi.amigooculto.core.storage.DocumentStore",
        )
    }

    @Test
    fun reprova_app_que_importa_data_ou_presentation_de_feature() {
        reprovou(
            "di/AppContainer.kt",
            "import com.cdi.amigooculto.feature.grupo.data.Repo",
            "app importa data ou presentation",
        )
        reprovou(
            "navigation/AppNavHost.kt",
            "import com.cdi.amigooculto.feature.grupo.presentation.Tela",
            "app importa data ou presentation",
        )
    }

    @Test
    fun aceita_app_que_importa_navigation_e_di_de_feature() {
        aprovou(
            "di/AppContainer.kt",
            "import com.cdi.amigooculto.feature.grupo.di.GrupoModule\n" +
                "import com.cdi.amigooculto.feature.grupo.navigation.grupoGraph",
        )
    }

    @Test
    fun ignora_comentarios_mas_enxerga_codigo_depois_deles() {
        aprovou(
            "core/Um.kt",
            "// println(\"x\")\n/* import java.net.URL\n/* aninhado */ println */\n/** android.util.Log */ val a = 1",
        )
        reprovou("core/Um.kt", "/* ok */ fun f() { println(\"x\") }", "println")
        reprovou("core/Um.kt", "// uma linha\nimport java.net.URL", "java.net")
        reprovou("core/Um.kt", "val a = \"//\"\nfun f() { println(a) }", "println")
    }

    // PIN para rever (TASK-021, E5a): relógio monotônico no bloqueio, hasher sem comparação fraca, PIN fora de texto

    @Test
    fun reprova_relogio_de_parede_na_revelacao_e_nos_arquivos_do_bloqueio() {
        val parede = listOf(
            "val a = System.currentTimeMillis()" to "System.currentTimeMillis",
            "val a = java.time.Instant.now()" to "Instant.now",
            "val a = Clock.systemUTC()" to "Clock.",
            "val a: LocalDateTime? = null" to "LocalDateTime",
            "val a: ZonedDateTime? = null" to "ZonedDateTime",
            "val a = java.util.Date(0L)" to "Date(",
        )
        val lugares = listOf(
            "feature/revelacao/domain/ReverAmigo.kt",
            "feature/revelacao/data/RelogioMonotonicoAndroid.kt",
            "feature/revelacao/di/RevelacaoModule.kt",
            "feature/grupo/domain/PoliticaDeBloqueio.kt",
            "feature/grupo/domain/TentativasDePin.kt",
        )
        for (lugar in lugares) {
            for ((codigo, trecho) in parede) reprovou(lugar, codigo, trecho)
        }
        // Fora do PIN o relógio de parede é permitido (`atualizadoEm`), e `SystemClock` não é `Clock.`.
        aprovou("feature/grupo/domain/CriarGrupo.kt", "val a = System.currentTimeMillis()")
        val monotonico = "val a = android.os.SystemClock.elapsedRealtime()"
        aprovou("feature/revelacao/data/RelogioMonotonicoAndroid.kt", monotonico)
    }

    @Test
    fun reprova_a_porta_relogio_de_parede_so_onde_se_decide_o_bloqueio() {
        for (caminho in listOf(
            "feature/revelacao/domain/ReverAmigo.kt",
            "feature/revelacao/domain/ConsultarRever.kt",
            "feature/revelacao/data/Qualquer.kt",
            "feature/grupo/domain/PoliticaDeBloqueio.kt",
            "feature/grupo/domain/TentativasDePin.kt",
        )) {
            reprovou(caminho, "class A(private val relogio: Relogio)", "a porta Relogio")
        }
        // `RevelarAmigo` carimba `atualizadoEm` com o relógio de parede: é o uso legítimo da porta.
        aprovou("feature/revelacao/domain/RevelarAmigo.kt", "class A(private val relogio: Relogio)")
        aprovou("feature/revelacao/domain/ReverAmigo.kt", "class A(private val relogio: RelogioMonotonico)")
    }

    @Test
    fun hasher_do_pin_exige_message_digest_is_equal_e_reprova_comparacao_fraca_e_aleatorio_previsivel() {
        val hasher = "feature/revelacao/data/HasherDePinPbkdf2.kt"
        reprovou(hasher, "fun f() = 1", "exigido MessageDigest.isEqual")
        aprovou(hasher, "fun f(a: ByteArray, b: ByteArray) = MessageDigest.isEqual(a, b)")
        val ruins = listOf(
            "a.contentEquals(b)" to "contentEquals",
            "a == b" to "== ou !=",
            "a != b" to "== ou !=",
            "val r = kotlin.random.Random.Default" to "kotlin.random",
            "val r = java.util.Random()" to "java.util.Random",
            "val r = Random(1)" to "Random(",
        )
        for ((codigo, trecho) in ruins) {
            reprovou(hasher, "fun f() = MessageDigest.isEqual(a, b)\n$codigo", trecho)
        }
        aprovou(hasher, "val r = SecureRandom()\nval ok = MessageDigest.isEqual(a, b) && x >= y")
        // Em outro arquivo a comparação não é regra do hasher.
        aprovou("feature/revelacao/data/Outro.kt", "val ok = a == b")
    }

    @Test
    fun reprova_pin_e_credencial_em_template_ou_format_no_dominio_e_nos_dados_da_revelacao() {
        for (caminho in listOf("feature/revelacao/domain/Um.kt", "feature/revelacao/data/Um.kt")) {
            reprovou(caminho, "fun f(pin: Pin) = \"o pin é ${'$'}pin\"", "template com pin")
            reprovou(caminho, "fun f(pin: Pin) = \"o pin é ${'$'}{pin}\"", "template com pin")
            reprovou(caminho, "fun f(credencial: Int) = \"${'$'}credencial\"", "template com credencial")
            reprovou(caminho, "fun f(c: Int) = String.format(\"%d\", c)", "String.format")
            reprovou(caminho, "fun f(c: Int) = \"%d\".format(c)", "String.format")
        }
        aprovou("feature/revelacao/domain/Um.kt", "fun f(pinField: Int) = \"campo ${'$'}pinField\"")
        aprovou("feature/revelacao/domain/Um.kt", "fun f(pin: Pin) = pin.toString()")
    }

    @Test
    fun a_violacao_nomeia_arquivo_e_regra() {
        val fonte = ArquivoFonte("core/ui/Um.kt", "fun f() { println(1) }")
        val achados = VerificadorDeArquitetura.violacoes(listOf(fonte))
        assertEquals(listOf("core/ui/Um.kt: proibido println"), achados)
    }
}
