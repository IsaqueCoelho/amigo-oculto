package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Cores do [PinField] a partir dos papéis já auditados (`surface-container-highest` e `textfield.*`). O texto de erro
 * usa [contornoErro] (`textfield.outline-error` e `textfield.error` são o mesmo papel `error`).
 */
@Immutable
class PinFieldCores(
    val container: Color,
    val contorno: Color,
    val contornoFocado: Color,
    val contornoErro: Color,
    val conteudo: Color,
    val apoio: Color,
)

/** Medidas, tempos e cores do campo de PIN (DS §5.2, linha `PinField`; nenhum token novo). */
object PinFieldDefaults {
    /** Quantos números tem o PIN. */
    const val TAMANHO: Int = 4

    /** Casa do PIN: 52 × 56 dp, e ela encolhe até [LarguraMinimaDaCasa] quando a coluna é estreita. */
    val LarguraDaCasa: Dp = 52.dp
    val LarguraMinimaDaCasa: Dp = 44.dp
    val AlturaDaCasa: Dp = 56.dp

    /** O ponto que esconde o número: 12 dp. */
    val DiametroDoPonto: Dp = 12.dp

    /** Contorno da casa: 1 dp em repouso, 2 dp na casa atual e, no erro, nas quatro. */
    val ContornoEmRepouso: Dp = 1.dp
    val ContornoAtivo: Dp = 2.dp

    /** Cursor da casa atual. */
    val LarguraDoCursor: Dp = 2.dp

    /** A linha de apoio nunca tem menos que isto (o texto de uma linha de `bodySmall`). */
    val AlturaMinimaDoApoio: Dp = 20.dp
    val IconeDoApoio: Dp = 20.dp

    /** Marca da caixa das casas, para os testes medirem o tremor sem expor nada na semântica. */
    const val MARCA_DAS_CASAS: String = "pin-casas"

    /** O tremor vai a ±[AmplitudeDoTremor] dp e passa por três ciclos em `base` (220 ms), `standard`. */
    val AmplitudeDoTremor: Dp = 8.dp

    /**
     * O teclado do campo: numérico de senha, sem autocorreção e com a ação "Concluído". O Compose não expõe
     * `IME_FLAG_NO_PERSONALIZED_LEARNING`: ele entra no `EditorInfo` pelo mesmo interceptador do campo de nome.
     */
    val TecladoDeSenhaNumerica: KeyboardOptions = KeyboardOptions(
        keyboardType = KeyboardType.NumberPassword,
        autoCorrectEnabled = false,
        imeAction = ImeAction.Done,
    )

    /**
     * A largura da casa para a coluna de [colunaDisponivel]: 52 dp, ou o que couber até 44 dp (a linha de 288 dp da
     * coluna de 320 dp tem as quatro casas, os vãos e o botão "Mostrar PIN" de 48 dp).
     */
    fun larguraDaCasa(colunaDisponivel: Dp, tamanho: Int, comBotao: Boolean, espaco: Dp, botao: Dp): Dp {
        val reservado = if (comBotao) botao + espaco else 0.dp
        val livre = colunaDisponivel - reservado - espaco * (tamanho - 1)
        return (livre / tamanho).coerceIn(LarguraMinimaDaCasa, LarguraDaCasa)
    }

    @Composable
    fun cores(): PinFieldCores {
        val c = AmigoTheme.componentColors
        return PinFieldCores(
            container = MaterialTheme.colorScheme.surfaceContainerHighest,
            contorno = c.textfieldOutline,
            contornoFocado = c.textfieldOutlineFocused,
            contornoErro = c.textfieldOutlineError,
            conteudo = c.textfieldInput,
            apoio = c.textfieldSupporting,
        )
    }
}
