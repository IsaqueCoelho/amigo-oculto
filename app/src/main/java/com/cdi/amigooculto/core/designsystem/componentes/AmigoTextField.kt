package com.cdi.amigooculto.core.designsystem.componentes

import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputConnection
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextFieldColors
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.PlatformTextInputInterceptor
import androidx.compose.ui.platform.PlatformTextInputMethodRequest
import androidx.compose.ui.platform.PlatformTextInputSession
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.error
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Valores e presets do campo de texto (DS §5.1 e bloco D3 do threat model). */
object AmigoTextFieldDefaults {
    /** O contador "32/40" aparece a partir deste número de caracteres. */
    const val CONTADOR_A_PARTIR_DE: Int = 30

    /**
     * Preset de **campo de nome** (grupo, participante, editar nome; T-privacidade do teclado, MASVS-STORAGE-2): sem
     * autocorreção, iniciais maiúsculas em cada palavra. [acao] é a ação do IME da tela ("Adicionar", "Próximo").
     * O campo também não define `contentType`/autofill e pede ao teclado que não aprenda com o texto
     * (`IME_FLAG_NO_PERSONALIZED_LEARNING`).
     */
    fun campoDeNome(acao: ImeAction = ImeAction.Next): KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.Words,
        autoCorrectEnabled = false,
        imeAction = acao,
    )

    /**
     * Preset do campo **"Local"** da troca (E2 do threat model): o local pode ser um endereço, então vale o mesmo
     * recato do campo de nome (sem autocorreção e sem aprendizado do teclado), mas com maiúscula só no começo de cada
     * frase, como se escreve "casa da vó".
     */
    fun campoDeLocal(acao: ImeAction = ImeAction.Next): KeyboardOptions =
        campoDeNome(acao).copy(capitalization = KeyboardCapitalization.Sentences)

    /** Preset do campo **"Valor"** da troca: teclado numérico com vírgula, sem autocorreção. */
    fun campoDeValor(acao: ImeAction = ImeAction.Done): KeyboardOptions = KeyboardOptions(
        capitalization = KeyboardCapitalization.None,
        autoCorrectEnabled = false,
        keyboardType = KeyboardType.Decimal,
        imeAction = acao,
    )

    /** Cores do campo a partir dos tokens `component.textfield.*` (claro e escuro). */
    @Composable
    fun cores(): TextFieldColors {
        val c = AmigoTheme.componentColors
        val desabilitado = AmigoTheme.colors
        return OutlinedTextFieldDefaults.colors(
            focusedTextColor = c.textfieldInput,
            unfocusedTextColor = c.textfieldInput,
            errorTextColor = c.textfieldInput,
            disabledTextColor = desabilitado.disabledContent,
            cursorColor = c.textfieldOutlineFocused,
            errorCursorColor = c.textfieldOutlineError,
            focusedBorderColor = c.textfieldOutlineFocused,
            unfocusedBorderColor = c.textfieldOutline,
            errorBorderColor = c.textfieldOutlineError,
            disabledBorderColor = desabilitado.disabledContainer,
            focusedLabelColor = c.textfieldOutlineFocused,
            unfocusedLabelColor = c.textfieldLabel,
            errorLabelColor = c.textfieldError,
            disabledLabelColor = desabilitado.disabledContent,
            focusedSupportingTextColor = c.textfieldSupporting,
            unfocusedSupportingTextColor = c.textfieldSupporting,
            errorSupportingTextColor = c.textfieldError,
            disabledSupportingTextColor = desabilitado.disabledContent,
            focusedPrefixColor = c.textfieldInput,
            unfocusedPrefixColor = c.textfieldInput,
            errorPrefixColor = c.textfieldInput,
            disabledPrefixColor = desabilitado.disabledContent,
        )
    }
}

/**
 * Campo de texto do sistema (DS §5.1): `OutlinedTextField` do Material com raio `md`, altura mínima de 56 dp, rótulo
 * flutuante, apoio `bodySmall`, botão limpar de 48 dp quando há texto e contador "32/40" a partir de 30 caracteres.
 *
 * - **Erro**: contorno de 2 dp, ícone `error` à direita e [erro] no lugar do apoio, anunciado como erro; o texto
 *   digitado é mantido. Validar no envio e ao sair do campo é com o chamador (nunca a cada tecla).
 * - **Teclado**: o padrão é o preset de campo de nome ([AmigoTextFieldDefaults.campoDeNome]); campos de outro tipo
 *   passam o próprio [teclado]. Nenhum campo define autofill.
 * - [limite] só alimenta o contador; quem valida o tamanho é o domínio.
 * - [prefixo] (como o "R$" do valor) aparece à esquerda do texto quando o rótulo sobe e é só visual; o leitor de tela
 *   lê o rótulo, ou a [descricaoDoRotulo] quando ela existe ("Valor sugerido, em reais": o prefixo faz parte do rótulo
 *   acessível).
 * - [selecionarTudoNaEntrada] abre o campo com o texto inteiro selecionado (o "Editar nome" da spec: digitar já
 *   substitui o nome); vale só na primeira composição, depois a seleção é da pessoa.
 * - Ocupa a largura da coluna (o campo nunca encolhe ao tamanho do texto); a altura mínima é 56 dp e cresce com a
 *   escala da fonte.
 * - O rótulo flutuante sobe até a borda do contorno e passa dela pela metade da própria altura: o campo reserva essa
 *   metade acima (10 dp com a fonte normal, o dobro a 200 %), então o que vem antes dele na coluna nunca é coberto.
 */
@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun AmigoTextField(
    valor: String,
    aoMudar: (String) -> Unit,
    rotulo: String,
    modifier: Modifier = Modifier,
    apoio: String? = null,
    erro: String? = null,
    limite: Int? = null,
    enabled: Boolean = true,
    teclado: KeyboardOptions = AmigoTextFieldDefaults.campoDeNome(),
    acoesDoTeclado: KeyboardActions = KeyboardActions.Default,
    selecionarTudoNaEntrada: Boolean = false,
    prefixo: String? = null,
    descricaoDoRotulo: String? = null,
) {
    val interacao = remember { MutableInteractionSource() }
    val estadoDoTexto = rememberEstadoDoTexto(valor, selecionarTudoNaEntrada, aoMudar)
    val cores = AmigoTextFieldDefaults.cores()
    val componentes = AmigoTheme.componentColors
    val comErro = erro != null
    val alturaMinima = AmigoTheme.layout.buttonHeight
    val reservaDoRotulo = with(LocalDensity.current) { MaterialTheme.typography.bodySmall.lineHeight.toDp() / 2 }
    val cursor = if (comErro) componentes.textfieldOutlineError else componentes.textfieldOutlineFocused
    val campo: @Composable () -> Unit = {
        BasicTextField(
            value = estadoDoTexto.valor,
            onValueChange = estadoDoTexto.aoMudar,
            modifier = modifier
                .padding(top = reservaDoRotulo)
                .fillMaxWidth()
                .defaultMinSize(minHeight = alturaMinima)
                .semantics { if (erro != null) error(erro) },
            enabled = enabled,
            textStyle = MaterialTheme.typography.bodyMedium.copy(
                color = if (enabled) componentes.textfieldInput else AmigoTheme.colors.disabledContent,
            ),
            keyboardOptions = teclado,
            keyboardActions = acoesDoTeclado,
            singleLine = true,
            interactionSource = interacao,
            cursorBrush = SolidColor(cursor),
            decorationBox = { campo ->
                OutlinedTextFieldDefaults.DecorationBox(
                    value = valor,
                    innerTextField = campo,
                    enabled = enabled,
                    singleLine = true,
                    visualTransformation = VisualTransformation.None,
                    interactionSource = interacao,
                    isError = comErro,
                    label = { RotuloDoCampo(rotulo, descricaoDoRotulo) },
                    prefix = prefixo?.let { { PrefixoDoCampo(it) } },
                    trailingIcon = if (comErro || (valor.isNotEmpty() && enabled)) {
                        { FimDoCampo(comErro, valor.isNotEmpty() && enabled) { aoMudar("") } }
                    } else {
                        null
                    },
                    supportingText = if (erro != null || apoio != null || mostraContador(valor, limite)) {
                        { ApoioDoCampo(erro, apoio, valor.length, limite) }
                    } else {
                        null
                    },
                    colors = cores,
                    container = { ContornoDoCampo(enabled, comErro, interacao, cores) },
                )
            },
        )
    }
    InterceptPlatformTextInput(SemAprendizadoPersonalizado, campo)
}

/** O [valor] do `BasicTextField` (texto e seleção) e o que fazer quando ele muda ([aoMudar]). */
private class EstadoDoTexto(val valor: TextFieldValue, val aoMudar: (TextFieldValue) -> Unit)

/**
 * Mesmo desenho do `BasicTextField(String)` do Compose: o texto é sempre o de [valor] e a seleção é do campo; a única
 * diferença é a seleção inicial, que o overload de String não deixa escolher ([selecionarTudo]).
 */
@Composable
private fun rememberEstadoDoTexto(valor: String, selecionarTudo: Boolean, aoMudar: (String) -> Unit): EstadoDoTexto {
    var estado by remember {
        val selecao = if (selecionarTudo) TextRange(0, valor.length) else TextRange.Zero
        mutableStateOf(TextFieldValue(text = valor, selection = selecao))
    }
    val atual = estado.copy(text = valor)
    SideEffect {
        if (atual.selection != estado.selection || atual.composition != estado.composition) estado = atual
    }
    return EstadoDoTexto(atual) {
        estado = it
        if (valor != it.text) aoMudar(it.text)
    }
}

@Composable
private fun RotuloDoCampo(rotulo: String, descricao: String?) {
    Text(
        text = rotulo,
        modifier = if (descricao == null) Modifier else Modifier.semantics { contentDescription = descricao },
    )
}

/** O prefixo só se vê: o leitor de tela já ouve a unidade no rótulo. */
@Composable
private fun PrefixoDoCampo(prefixo: String) {
    Text(
        text = prefixo,
        modifier = Modifier.clearAndSetSemantics { },
        style = MaterialTheme.typography.bodyMedium,
    )
}

@Composable
internal fun ContornoDoCampo(
    enabled: Boolean,
    comErro: Boolean,
    interacao: MutableInteractionSource,
    cores: TextFieldColors,
) {
    OutlinedTextFieldDefaults.Container(
        enabled = enabled,
        isError = comErro,
        interactionSource = interacao,
        colors = cores,
        shape = MaterialTheme.shapes.medium,
        focusedBorderThickness = AnelDoCampo.focado,
        unfocusedBorderThickness = if (comErro) AnelDoCampo.focado else AnelDoCampo.repouso,
    )
}

/** Espessuras do contorno: 1 dp em repouso e 2 dp com foco ou erro (DS §5.1). */
internal object AnelDoCampo {
    val repouso = 1.dp
    val focado = 2.dp
}

private fun mostraContador(valor: String, limite: Int?): Boolean =
    limite != null && valor.length >= AmigoTextFieldDefaults.CONTADOR_A_PARTIR_DE

@Composable
private fun FimDoCampo(comErro: Boolean, comTexto: Boolean, aoLimpar: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (comErro) {
            AmigoIcon(
                icone = AmigoIcons.Error,
                contentDescription = stringResource(R.string.ds_campo_erro),
                tint = AmigoTheme.componentColors.textfieldError,
            )
        }
        if (comTexto) {
            AmigoIconButton(
                icone = AmigoIcons.Close,
                contentDescription = stringResource(R.string.ds_campo_limpar),
                onClick = aoLimpar,
                tint = AmigoTheme.componentColors.textfieldLabel,
            )
        }
    }
}

@Composable
private fun ApoioDoCampo(erro: String?, apoio: String?, tamanho: Int, limite: Int?) {
    val c = AmigoTheme.componentColors
    Row(modifier = Modifier.fillMaxWidth()) {
        val mensagem = erro ?: apoio
        if (mensagem != null) {
            Text(
                text = mensagem,
                modifier = Modifier
                    .weight(1f)
                    .semantics { if (erro != null) liveRegion = LiveRegionMode.Polite },
            )
        }
        if (limite != null && tamanho >= AmigoTextFieldDefaults.CONTADOR_A_PARTIR_DE) {
            Text(
                text = "$tamanho/$limite",
                style = MaterialTheme.typography.labelSmall,
                color = if (tamanho > limite) c.textfieldError else c.textfieldSupporting,
            )
        }
    }
}

/**
 * Pede ao teclado que não aprenda com o que se digita (`IME_FLAG_NO_PERSONALIZED_LEARNING`): nomes de pessoas não
 * podem ir parar no dicionário do teclado. O Compose não expõe o flag em `KeyboardOptions`, então ele entra no
 * `EditorInfo` depois de o Compose montá-lo.
 */
@OptIn(ExperimentalComposeUiApi::class)
internal object SemAprendizadoPersonalizado : PlatformTextInputInterceptor {
    override suspend fun interceptStartInputMethod(
        request: PlatformTextInputMethodRequest,
        nextHandler: PlatformTextInputSession,
    ): Nothing = nextHandler.startInputMethod(PedidoSemAprendizado(request))
}

/** O pedido original do Compose com `IME_FLAG_NO_PERSONALIZED_LEARNING` somado ao `EditorInfo`. */
@OptIn(ExperimentalComposeUiApi::class)
private class PedidoSemAprendizado(private val original: PlatformTextInputMethodRequest) :
    PlatformTextInputMethodRequest {
    override fun createInputConnection(outAttributes: EditorInfo): InputConnection {
        val conexao = original.createInputConnection(outAttributes)
        outAttributes.imeOptions = outAttributes.imeOptions or EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING
        return conexao
    }
}
