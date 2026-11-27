package com.cdi.amigooculto.core.designsystem

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import kotlin.math.roundToInt

/** `.factory/tokens.json` (system property `amigo.tokens`, definida no Gradle) e leitura por reflexão dos temas. */
internal object TokensJson {
    val raiz: JsonObject by lazy {
        val caminho = requireNotNull(System.getProperty("amigo.tokens")) { "amigo.tokens ausente" }
        Json.parseToJsonElement(File(caminho).readText(Charsets.UTF_8)).jsonObject
    }

    fun secao(nome: String): JsonObject = raiz.getValue(nome).jsonObject

    /** `on-primary-fixed` → `onPrimaryFixed`; `button.primary.container` → `buttonPrimaryContainer`. */
    fun camel(chave: String): String {
        val partes = chave.split('-', '.')
        return partes.first() + partes.drop(1).joinToString("") { it.replaceFirstChar(Char::uppercase) }
    }

    /** ARGB de um papel `color.<papel>` num tema (`light`/`dark`), com o alfa do JSON se houver. */
    fun argbDoPapel(papel: String, tema: String): Int {
        val cor = secao("color").getValue(papel).jsonObject
        val rgb = cor.getValue(tema).jsonPrimitive.content
        val alfa = cor["alpha"]?.jsonPrimitive?.content?.toFloat() ?: 1f
        return argb(rgb, alfa)
    }

    fun argb(hex: String, alfa: Float = 1f): Int {
        val rgb = hex.removePrefix("#").toInt(RADIX_HEX)
        return ((alfa * COR_MAXIMA).roundToInt() shl DESLOCAMENTO_ALFA) or rgb
    }

    /** Todos os getters de cor (`Color` é `long` na JVM) de [alvo], por nome de propriedade. */
    fun coresDe(alvo: Any): Map<String, Color> = alvo.javaClass.methods
        .filter { it.parameterCount == 0 && it.returnType == Long::class.javaPrimitiveType && "-" in it.name }
        .filter { it.name.startsWith("get") }
        .associate { metodo ->
            val nome = metodo.name.removePrefix("get").substringBefore('-')
            nome.replaceFirstChar(Char::lowercase) to Color((metodo.invoke(alvo) as Long).toULong())
        }

    private const val RADIX_HEX = 16
    private const val COR_MAXIMA = 255
    private const val DESLOCAMENTO_ALFA = 24
}

internal fun Color.argb(): Int = toArgb()
