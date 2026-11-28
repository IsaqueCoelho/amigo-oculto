package com.cdi.amigooculto.architecture

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

/**
 * O sigilo da revelação (ADR-14, ADR-7; T4, T6, T22), conferido no código de produção de `feature/revelacao`: nada do
 * que o Android salva (`rememberSaveable`, `SavedStateHandle`, `@Parcelize`, `Saver`) pode carregar o nome; as rotas só
 * têm ids; só o ViewModel da vez recebe o `AmigoRevelado`; todo estado de UI tem `toString` redigido; e a chamada a
 * `RevelarAmigo` do W1 não leva credencial. Texto puro, sem comentários, como o `ArquiteturaTest`. As regras são
 * testadas à parte contra amostras que precisam reprovar.
 */
class SigiloDaRevelacaoTest {
    private val fontes: List<ArquivoFonte> by lazy {
        val raiz = File(requireNotNull(System.getProperty("amigo.src.main")) { "amigo.src.main ausente" })
        VerificadorDeArquitetura.lerFontes(raiz)
    }

    private val daRevelacao get() = fontes.filter { it.caminho.startsWith("feature/revelacao/") }

    private val daApresentacao get() = fontes.filter { it.caminho.startsWith("feature/revelacao/presentation/") }

    @Test
    fun a_varredura_enxerga_a_revelacao() {
        val caminhos = daRevelacao.map { it.caminho }.toSet()
        listOf(
            "feature/revelacao/domain/RevelarAmigo.kt",
            "feature/revelacao/domain/AmigoRevelado.kt",
            "feature/revelacao/presentation/vez/VezViewModel.kt",
            "feature/revelacao/presentation/vez/VezUiState.kt",
            "feature/revelacao/presentation/rever/ReverViewModel.kt",
            "feature/revelacao/presentation/rever/ReverUiState.kt",
            "feature/revelacao/presentation/rever/ReverScreen.kt",
            "feature/revelacao/presentation/passagem/PassagemViewModel.kt",
            "feature/revelacao/presentation/fim/FimViewModel.kt",
            "feature/revelacao/navigation/RevelacaoRotas.kt",
            "feature/revelacao/di/RevelacaoModule.kt",
        ).forEach { assertTrue("a varredura não leu $it", it in caminhos) }
        assertTrue("não deve sobrar placeholder", caminhos.none { "/placeholder/" in it })
    }

    @Test
    fun a_apresentacao_da_revelacao_nao_usa_nada_que_o_android_salve() {
        assertEquals(emptyList<String>(), violacoesDeEstadoSalvo(daApresentacao))
    }

    @Test
    fun nenhuma_parte_da_revelacao_usa_saved_state_handle_nem_parcelable() {
        val proibidas = Regex(
            "\\b(SavedStateHandle|createSavedStateHandle|Parcelable|Parcelize|onSaveInstanceState)\\b",
        )
        val achados = daRevelacao.filter { proibidas.containsMatchIn(codigoDe(it)) }
        assertEquals(emptyList<String>(), achados.map { it.caminho })
    }

    @Test
    fun as_rotas_so_tem_passagem_vez_rever_e_fim_cada_uma_so_com_ids() {
        val rotas = fontes.single { it.caminho == "feature/revelacao/navigation/RevelacaoRotas.kt" }
        assertEquals(emptyList<String>(), violacoesDasRotas(rotas))
    }

    @Test
    fun so_o_view_model_da_vez_recebe_o_amigo_revelado() {
        assertEquals(emptyList<String>(), violacoesDoPortadorDoNome(daRevelacao))
    }

    @Test
    fun todo_estado_de_tela_da_revelacao_tem_to_string_redigido() {
        assertEquals(emptyList<String>(), violacoesDeToString(daApresentacao))
    }

    @Test
    fun so_o_view_model_da_vez_guarda_a_credencial_e_so_as_telas_do_pin_citam_o_pin() {
        assertEquals(emptyList<String>(), violacoesDaCredencial(fontes))
    }

    // --- as regras reprovam o que deveriam (amostras em memória) ---

    @Test
    fun a_regra_de_estado_salvo_reprova_as_amostras_proibidas() {
        val amostras = mapOf(
            "rememberSaveable" to "var nome by rememberSaveable { mutableStateOf(\"\") }",
            "SavedStateHandle" to "class Vm(private val salvo: SavedStateHandle)",
            "rememberTextFieldState" to "val campo = rememberTextFieldState()",
            "TextFieldState.Saver" to "val s = TextFieldState.Saver",
            "Saver" to "val s = mutableStateOf(1, saver = autoSaver())",
            "Parcelize" to "@Parcelize\ndata class Estado(val nome: String) : Parcelable",
        )
        amostras.forEach { (palavra, codigo) ->
            val fonte = ArquivoFonte("feature/revelacao/presentation/vez/X.kt", codigo)
            val achados = violacoesDeEstadoSalvo(listOf(fonte))
            assertTrue("a regra deveria reprovar $palavra", achados.isNotEmpty())
        }
        val comentario = "// rememberSaveable não, jamais\nval x = 1"
        assertEquals(
            emptyList<String>(),
            violacoesDeEstadoSalvo(listOf(ArquivoFonte("feature/revelacao/presentation/vez/X.kt", comentario))),
        )
    }

    @Test
    fun a_regra_das_rotas_reprova_rota_extra_e_argumento_que_nao_e_id() {
        val extra = "sealed interface RevelacaoRotas {\n data class Passagem(val grupoId: String) : RevelacaoRotas\n" +
            " data class Vez(val grupoId: String, val participanteId: String) : RevelacaoRotas\n" +
            " data class Fim(val grupoId: String) : RevelacaoRotas\n" +
            " data class Revelacao(val grupoId: String) : RevelacaoRotas\n}"
        val nome = "sealed interface RevelacaoRotas {\n data class Passagem(val grupoId: String) : RevelacaoRotas\n" +
            " data class Vez(val grupoId: String, val amigo: String) : RevelacaoRotas\n" +
            " data class Fim(val grupoId: String) : RevelacaoRotas\n}"
        val faltando = "sealed interface RevelacaoRotas {\n" +
            " data class Passagem(val grupoId: String) : RevelacaoRotas\n}"
        listOf(extra, nome, faltando).forEach {
            val achados = violacoesDasRotas(ArquivoFonte("feature/revelacao/navigation/RevelacaoRotas.kt", it))
            assertTrue("a regra deveria reprovar:\n$it", achados.isNotEmpty())
        }
    }

    @Test
    fun a_regra_do_portador_reprova_amigo_revelado_fora_do_view_model_da_vez() {
        val fora = ArquivoFonte(
            "feature/revelacao/presentation/passagem/PassagemScreen.kt",
            "import com.cdi.amigooculto.feature.revelacao.domain.AmigoRevelado\nfun f(a: AmigoRevelado) {}",
        )
        assertTrue(violacoesDoPortadorDoNome(listOf(fora)).isNotEmpty())
        val dentro = ArquivoFonte(
            "feature/revelacao/presentation/vez/VezViewModel.kt",
            "import com.cdi.amigooculto.feature.revelacao.domain.AmigoRevelado\nfun f(a: AmigoRevelado) {}",
        )
        assertEquals(emptyList<String>(), violacoesDoPortadorDoNome(listOf(dentro)))
    }

    @Test
    fun a_regra_do_to_string_reprova_estado_sem_to_string() {
        val sem = ArquivoFonte(
            "feature/revelacao/presentation/vez/VezUiState.kt",
            "data class A(val nome: String)\ndata object B",
        )
        assertTrue(violacoesDeToString(listOf(sem)).isNotEmpty())
    }

    @Test
    fun a_regra_da_credencial_reprova_pin_fora_das_telas_do_pin_e_credencial_fora_do_view_model_da_vez() {
        val chamadaComPin = ArquivoFonte(
            "feature/revelacao/presentation/passagem/PassagemViewModel.kt",
            "val r = casos.revelarAmigo(grupoId, participanteId, credencial)",
        )
        assertTrue(violacoesDaCredencial(listOf(chamadaComPin)).isNotEmpty())
        val importaCredencial = ArquivoFonte(
            "feature/revelacao/presentation/vez/VezScreen.kt",
            "import com.cdi.amigooculto.feature.grupo.domain.CredencialPin",
        )
        assertTrue(violacoesDaCredencial(listOf(importaCredencial)).isNotEmpty())
        val tela = ArquivoFonte("feature/revelacao/presentation/passagem/PassagemScreen.kt", "val p: Pin? = null")
        assertTrue(violacoesDaCredencial(listOf(tela)).isNotEmpty())
        val semPin = ArquivoFonte(
            "feature/revelacao/presentation/passagem/PassagemViewModel.kt",
            "val r = casos.revelarAmigo(grupoId, participanteId)",
        )
        assertEquals(emptyList<String>(), violacoesDaCredencial(listOf(semPin)))
        // O destino da vez e o do rever, e o núcleo do PIN (domínio e dados), citam; o módulo de DI e a navegação não.
        val daVez = ArquivoFonte(
            "feature/revelacao/presentation/vez/VezViewModel.kt",
            "val r = casos.revelarAmigo(grupoId, participanteId, credencial); val c: CredencialPin? = null",
        )
        assertEquals(emptyList<String>(), violacoesDaCredencial(listOf(daVez)))
        val nucleo = ArquivoFonte("feature/revelacao/domain/Pin.kt", "value class Pin(private val d: String)")
        assertEquals(emptyList<String>(), violacoesDaCredencial(listOf(nucleo)))
        val fora = listOf("feature/revelacao/di/RevelacaoModule.kt", "feature/revelacao/navigation/RevelacaoGraph.kt")
        for (caminho in fora) {
            val cita = ArquivoFonte(caminho, "val h: HasherDePin? = null; val p: Pin? = null")
            assertTrue("$caminho não pode citar o PIN", violacoesDaCredencial(listOf(cita)).isNotEmpty())
        }
    }
}

private fun codigoDe(fonte: ArquivoFonte): String = VerificadorDeArquitetura.semComentarios(fonte.conteudo)

private val PROIBIDAS_NO_ESTADO_SALVO = listOf(
    "rememberSaveable",
    "SavedStateHandle",
    "rememberTextFieldState",
    "TextFieldState.Saver",
    "Parcelize",
    "Parcelable",
    "autoSaver",
    "listSaver",
    "mapSaver",
    "Saver",
).map { it to Regex("\\b${Regex.escape(it)}\\b") }

/** ADR-14: nada em `feature/revelacao/presentation` entra em estado que o Android salva. */
private fun violacoesDeEstadoSalvo(fontes: List<ArquivoFonte>): List<String> = fontes.flatMap { fonte ->
    val codigo = codigoDe(fonte)
    PROIBIDAS_NO_ESTADO_SALVO.filter { (_, regra) -> regra.containsMatchIn(codigo) }
        .map { (palavra, _) -> "${fonte.caminho}: usa $palavra" }
}

private val ARGUMENTO_DE_ID = Regex("val\\s+\\w+Id\\s*:\\s*String")

private val ROTA = Regex(
    "(data class|data object|class|object)\\s+(\\w+)\\s*(\\(([^)]*)\\))?\\s*:\\s*RevelacaoRotas",
)

/** ADR-8, ADR-14: só `Passagem`, `Vez`, `Rever` e `Fim`, cada uma só com ids (`String` com nome terminado em `Id`). */
private fun violacoesDasRotas(fonte: ArquivoFonte): List<String> {
    val achados = mutableListOf<String>()
    val rotas = ROTA.findAll(codigoDe(fonte)).associate { it.groupValues[2] to it.groupValues[4] }
    if (rotas.keys != setOf("Passagem", "Vez", "Rever", "Fim")) {
        achados += "rotas: ${rotas.keys}, esperado Passagem, Vez, Rever e Fim"
    }
    rotas.forEach { (rota, argumentos) ->
        argumentos.split(',').map { it.trim() }.filter { it.isNotEmpty() }.forEach { argumento ->
            if (!ARGUMENTO_DE_ID.matches(argumento)) achados += "$rota: argumento que não é id ($argumento)"
        }
    }
    return achados
}

/** ADR-4: `AmigoRevelado` só chega ao ViewModel da vez; nenhuma tela, estado ou outro ViewModel o recebe. */
private fun violacoesDoPortadorDoNome(fontes: List<ArquivoFonte>): List<String> = fontes
    .filter { it.caminho.startsWith("feature/revelacao/presentation/") }
    .filter { Regex("\\bAmigoRevelado\\b").containsMatchIn(codigoDe(it)) }
    .filterNot { it.caminho == "feature/revelacao/presentation/vez/VezViewModel.kt" }
    .map { "${it.caminho}: recebe AmigoRevelado" }

/** T6: todo estado de UI da revelação (`data class`/`data object`) tem o seu `toString` redigido. */
private fun violacoesDeToString(fontes: List<ArquivoFonte>): List<String> = fontes
    .filter { it.caminho.endsWith("UiState.kt") }
    .mapNotNull { fonte ->
        val codigo = codigoDe(fonte)
        val tipos = Regex("\\bdata\\s+(class|object)\\b").findAll(codigo).count()
        val redigidos = Regex("override\\s+fun\\s+toString\\s*\\(").findAll(codigo).count()
        if (tipos != redigidos) "${fonte.caminho}: $tipos estados e $redigidos toString" else null
    }

private val DE_CREDENCIAL = Regex("\\b(CredencialPin|credencial)\\b")

private val DE_PIN = Regex("\\b(Pin|PinField|PinApoio|PinApoioTom)\\b")

/**
 * Quem pode citar a credencial ou o PIN na revelação (ADR-13, ADR-14): o domínio e os dados do PIN (TASK-021), e na
 * apresentação só o destino da vez (o ViewModel que guarda a `CredencialPin` e o passo "Crie um PIN") e o destino do
 * rever. Nenhuma outra tela, nenhum outro ViewModel, rota nem módulo de DI cita.
 */
private val QUE_PODEM_CITAR_O_PIN = setOf(
    "feature/revelacao/domain/RevelarAmigo.kt",
    "feature/revelacao/domain/Pin.kt",
    "feature/revelacao/domain/PrepararPin.kt",
    "feature/revelacao/domain/HasherDePin.kt",
    "feature/revelacao/domain/ReverAmigo.kt",
    "feature/revelacao/domain/ConsultarRever.kt",
    "feature/revelacao/data/HasherDePinPbkdf2.kt",
    "feature/revelacao/presentation/vez/VezViewModel.kt",
    "feature/revelacao/presentation/vez/CriandoPinScreen.kt",
    "feature/revelacao/presentation/vez/VereditoDoPin.kt",
    "feature/revelacao/presentation/rever/ReverViewModel.kt",
    "feature/revelacao/presentation/rever/ReverScreen.kt",
)

/** Só o ViewModel da vez guarda a `CredencialPin` e a entrega a `RevelarAmigo` (o 3º argumento). */
private const val GUARDA_A_CREDENCIAL = "feature/revelacao/presentation/vez/VezViewModel.kt"

/**
 * ADR-13/14: só os arquivos de [QUE_PODEM_CITAR_O_PIN] citam PIN ou credencial; só o [GUARDA_A_CREDENCIAL] cita a
 * `CredencialPin` na apresentação, e só ele chama `revelarAmigo` com a credencial (3 argumentos); o resto leva o
 * grupo e o participante (a credencial é `null` por padrão).
 */
private fun violacoesDaCredencial(fontes: List<ArquivoFonte>): List<String> {
    val achados = mutableListOf<String>()
    fontes.filter { it.caminho.startsWith("feature/revelacao/") }
        .filterNot { it.caminho in QUE_PODEM_CITAR_O_PIN }
        .forEach { fonte ->
            val codigo = codigoDe(fonte)
            if (DE_CREDENCIAL.containsMatchIn(codigo) || DE_PIN.containsMatchIn(codigo)) {
                achados += "${fonte.caminho}: cita PIN ou credencial"
            }
            Regex("\\brevelarAmigo\\s*\\(([^)]*)\\)").findAll(codigo).forEach { chamada ->
                val argumentos = chamada.groupValues[1].split(',').count { it.isNotBlank() }
                if (argumentos != 2) achados += "${fonte.caminho}: revelarAmigo com $argumentos argumentos"
            }
        }
    fontes.filter { it.caminho.startsWith("feature/revelacao/presentation/") }
        .filterNot { it.caminho == GUARDA_A_CREDENCIAL }
        .filter { DE_CREDENCIAL.containsMatchIn(codigoDe(it)) }
        .forEach { achados += "${it.caminho}: guarda a credencial fora do ViewModel da vez" }
    return achados
}
