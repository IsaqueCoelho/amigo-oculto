package com.cdi.amigooculto.architecture

import java.io.File

/** Um arquivo de `src/main/java`: [caminho] relativo a `com/cdi/amigooculto/`, com `/`. */
internal data class ArquivoFonte(val caminho: String, val conteudo: String)

/**
 * Regras de arquitetura e de sigilo que varrem o código de produção (ADR-1, ADR-7, ADR-11, ADR-12; T6, T9, T10, T18,
 * T19). Texto puro sobre as fontes, sem comentários, para valer também onde o detekt não enxerga. O verificador é
 * testado à parte (`VerificadorDeArquiteturaTest`) com amostras em memória que precisam reprovar.
 */
internal object VerificadorDeArquitetura {
    private const val PACOTE_RAIZ = "com.cdi.amigooculto"

    private class RegraDeTexto(val nome: String, val padrao: Regex, val vale: (String) -> Boolean = { true })

    private fun palavra(vararg palavras: String) = Regex("\\b(${palavras.joinToString("|")})\\b")

    private fun naFeature(nome: String): (String) -> Boolean = { it.startsWith("feature/$nome/") }

    private val nosDadosDoGrupo: (String) -> Boolean = { it.startsWith("feature/grupo/data/") }

    private val naApresentacao: (String) -> Boolean = {
        it.startsWith("feature/") && it.split('/').getOrNull(2) == "presentation"
    }

    /** Uma regra por palavra, para a violação citar a palavra achada e onde ela é proibida. */
    private fun porPalavra(onde: String, vale: (String) -> Boolean, vararg palavras: String) =
        palavras.map { RegraDeTexto("$it $onde", palavra(it), vale) }

    private val regrasDeTexto = listOf(
        RegraDeTexto("android.util.Log", Regex("\\bandroid\\.util\\.Log\\b|\\bLog\\.(v|d|i|w|e|wtf)\\(")),
        RegraDeTexto("println", palavra("println")),
        RegraDeTexto("print(", Regex("\\bprint\\(")),
        RegraDeTexto("printStackTrace", palavra("printStackTrace")),
        RegraDeTexto("System.out/err", Regex("\\bSystem\\.(out|err)\\b")),
        RegraDeTexto("java.net", Regex("\\bjava\\.net\\b")),
        RegraDeTexto("javax.net", Regex("\\bjavax\\.net\\b")),
        RegraDeTexto("android.net", Regex("\\bandroid\\.net\\b")),
        RegraDeTexto("okhttp3", Regex("\\bokhttp3\\b")),
        RegraDeTexto("android.webkit", Regex("\\bandroid\\.webkit\\b")),
        RegraDeTexto("android.speech.tts", Regex("\\bandroid\\.speech\\.tts\\b")),
        RegraDeTexto("TextToSpeech", palavra("TextToSpeech")),
        RegraDeTexto("navDeepLink", palavra("navDeepLink")),
        RegraDeTexto("deepLinks", palavra("deepLinks")),
    ) + porPalavra(
        "em feature/revelacao",
        naFeature("revelacao"),
        "SelectionContainer",
        "ClipboardManager",
        "ClipData",
        "Toast",
        "NotificationManager",
        "Intent",
    ) + porPalavra("na apresentação", naApresentacao, "GrupoCompleto", "SorteioSelado", "ResultadoSorteio") + listOf(
        // A seed do sorteio vem só de `SecureRandom` (RN9, T13): nada de gerador previsível nem de hora do sistema.
        RegraDeTexto("kotlin.random em feature/grupo/data", Regex("\\bkotlin\\.random\\b"), nosDadosDoGrupo),
        RegraDeTexto("java.util.Random em feature/grupo/data", Regex("\\bjava\\.util\\.Random\\b"), nosDadosDoGrupo),
        RegraDeTexto("Random( em feature/grupo/data", Regex("\\bRandom\\("), nosDadosDoGrupo),
        RegraDeTexto("Random.Default em feature/grupo/data", Regex("\\bRandom\\.Default\\b"), nosDadosDoGrupo),
        RegraDeTexto("Math.random em feature/grupo/data", Regex("\\bMath\\.random\\b"), nosDadosDoGrupo),
        RegraDeTexto(
            "System.currentTimeMillis em feature/grupo/data",
            Regex("\\bSystem\\.currentTimeMillis\\b"),
            nosDadosDoGrupo,
        ),
    )

    /** Todas as violações de [arquivos], uma linha cada: `caminho: regra`. Lista vazia = aprovado. */
    fun violacoes(arquivos: List<ArquivoFonte>): List<String> = arquivos.flatMap { arquivo ->
        val codigo = semComentarios(arquivo.conteudo)
        val achados = regrasDeTexto
            .filter { it.vale(arquivo.caminho) && it.padrao.containsMatchIn(codigo) }
            .map { "${arquivo.caminho}: proibido ${it.nome}" }
        achados + importsProibidos(arquivo.caminho, importsDe(codigo))
    }

    /** Lê os `.kt` e `.java` sob [raiz] (`src/main/java`); falha se não achar a pasta do app. */
    fun lerFontes(raiz: File): List<ArquivoFonte> {
        val base = raiz.resolve(PACOTE_RAIZ.replace('.', '/'))
        require(base.isDirectory) { "pacote do app não encontrado em $base" }
        return base.walkTopDown()
            .filter { it.isFile && (it.extension == "kt" || it.extension == "java") }
            .map { ArquivoFonte(it.relativeTo(base).invariantSeparatorsPath, it.readText()) }
            .toList()
    }

    private fun importsDe(codigo: String): List<String> =
        Regex("(?m)^\\s*import\\s+([\\w.]+)").findAll(codigo).map { it.groupValues[1] }.toList()

    private fun importsProibidos(caminho: String, imports: List<String>): List<String> {
        val partes = caminho.split('/')
        val achados = mutableListOf<String>()
        for (import in imports) {
            val alvo = alvoNoApp(import)
            val motivo = when {
                ehDominio(partes) -> motivoNoDominio(import, alvo)
                partes.first() == "core" -> motivoNoCore(alvo)
                partes.first() == "feature" -> motivoNaFeature(partes[1], alvo)
                else -> motivoNoApp(alvo)
            }
            if (motivo != null) achados += "$caminho: $motivo ($import)"
        }
        return achados
    }

    private fun ehDominio(partes: List<String>) =
        partes.first() == "domain" || (partes.first() == "feature" && partes.getOrNull(2) == "domain")

    /** Segmentos do pacote do app depois de `com.cdi.amigooculto.`, ou nulo para import de fora do app. */
    private fun alvoNoApp(import: String): List<String>? =
        if (import.startsWith("$PACOTE_RAIZ.")) import.removePrefix("$PACOTE_RAIZ.").split('.') else null

    private val camadasExternas = setOf("data", "presentation", "navigation", "di")

    private fun motivoNoDominio(import: String, alvo: List<String>?): String? = when {
        import.startsWith("android.") || import.startsWith("androidx.") -> "domínio importa framework Android"
        alvo != null && alvo.any { it in camadasExternas } -> "domínio importa data, presentation, navigation ou di"
        else -> null
    }

    private fun motivoNoCore(alvo: List<String>?): String? = when {
        alvo == null -> null
        alvo.first() == "core" || alvo.first() == "R" -> null
        else -> "core importa fora de core"
    }

    private fun motivoNaFeature(propria: String, alvo: List<String>?): String? {
        if (alvo == null || alvo.first() != "feature") return null
        val outra = alvo.getOrNull(1)
        val camada = alvo.getOrNull(2)
        return if (outra != null && outra != propria && camada != "domain") {
            "feature $propria importa $camada de feature $outra (só o domain é contrato público)"
        } else {
            null
        }
    }

    private fun motivoNoApp(alvo: List<String>?): String? {
        if (alvo == null || alvo.first() != "feature") return null
        val camada = alvo.getOrNull(2)
        return if (camada == "data" || camada == "presentation") "app importa data ou presentation de feature" else null
    }

    /** Troca comentários por espaços (mantendo as quebras de linha) e deixa o resto, textos inclusive, como está. */
    fun semComentarios(fonte: String): String {
        val saida = StringBuilder(fonte.length)
        var i = 0
        while (i < fonte.length) {
            val fimDoComentario = fimDoComentarioEm(fonte, i)
            val fimDoTexto = if (fimDoComentario < 0) fimDoTextoEm(fonte, i) else -1
            when {
                fimDoComentario >= 0 -> saida.append(branquear(fonte.substring(i, fimDoComentario)))
                fimDoTexto >= 0 -> saida.append(fonte, i, fimDoTexto)
                else -> saida.append(fonte[i])
            }
            i = maxOf(fimDoComentario, fimDoTexto, i + 1)
        }
        return saida.toString()
    }

    private fun branquear(trecho: String) = trecho.map { if (it == '\n') it else ' ' }.joinToString("")

    /** Se um comentário começa em [i], o índice logo depois dele; senão -1. */
    private fun fimDoComentarioEm(fonte: String, i: Int): Int = when {
        fonte.startsWith("//", i) -> fonte.indexOf('\n', i).let { if (it < 0) fonte.length else it }
        fonte.startsWith("/*", i) -> fimDoComentarioDeBloco(fonte, i)
        else -> -1
    }

    /** Se um texto ou caractere começa em [i], o índice logo depois dele; senão -1. */
    private fun fimDoTextoEm(fonte: String, i: Int): Int = when {
        fonte.startsWith("\"\"\"", i) -> fimDoTextoBruto(fonte, i)
        fonte[i] == '"' || fonte[i] == '\'' -> fimDoTexto(fonte, i)
        else -> -1
    }

    /** Comentário de bloco, que em Kotlin pode ser aninhado: índice logo depois do fecho que o encerra. */
    private fun fimDoComentarioDeBloco(fonte: String, inicio: Int): Int {
        var profundidade = 0
        var i = inicio
        while (i < fonte.length) {
            val abre = fonte.startsWith("/*", i)
            val fecha = fonte.startsWith("*/", i)
            i += if (abre || fecha) 2 else 1
            if (abre) profundidade++
            if (fecha) profundidade--
            if (fecha && profundidade == 0) return i
        }
        return fonte.length
    }

    private fun fimDoTextoBruto(fonte: String, inicio: Int): Int {
        val fim = fonte.indexOf("\"\"\"", inicio + 3)
        return if (fim < 0) fonte.length else fim + 3
    }

    /** Texto ou caractere com escapes; um texto sem fecho termina na quebra de linha. */
    private fun fimDoTexto(fonte: String, inicio: Int): Int {
        val aspas = fonte[inicio]
        var i = inicio + 1
        var fim = -1
        while (fim < 0 && i < fonte.length) {
            when {
                fonte[i] == '\\' -> i += 2
                fonte[i] == aspas -> fim = i + 1
                aspas == '"' && fonte[i] == '\n' -> fim = i
                else -> i++
            }
        }
        return if (fim >= 0) fim else fonte.length
    }
}
