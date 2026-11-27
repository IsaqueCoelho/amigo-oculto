package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.BasicSecureTextField
import androidx.compose.foundation.text.input.InputTransformation
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldBuffer
import androidx.compose.foundation.text.input.TextFieldDecorator
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.TextObfuscationMode
import androidx.compose.foundation.text.input.placeCursorAtEnd
import androidx.compose.foundation.text.selection.LocalTextSelectionColors
import androidx.compose.foundation.text.selection.TextSelectionColors
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.Clipboard
import androidx.compose.ui.platform.InterceptPlatformTextInput
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalTextToolbar
import androidx.compose.ui.platform.TextToolbar
import androidx.compose.ui.platform.TextToolbarStatus
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.editableText
import androidx.compose.ui.semantics.focused
import androidx.compose.ui.semantics.isSensitiveData
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.password
import androidx.compose.ui.semantics.requestFocus
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoMotion
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.ui.TelaSegura

/** O tom da linha de apoio do [PinField]: neutro (`on-surface-variant`), aviso (ícone `warning`) ou erro (`error`). */
enum class PinApoioTom { Neutro, Aviso, Erro }

/**
 * A linha de apoio logo abaixo das casas: o [texto] (de quem chama), o [tom] e, se o chamador quiser outro, o [icone]
 * (o padrão é `error` no erro, `warning` no aviso e nenhum no neutro). A cor nunca vai sozinha: erro e aviso levam
 * ícone e texto.
 */
@Immutable
class PinApoio(val texto: String, val tom: PinApoioTom = PinApoioTom.Neutro, @DrawableRes val icone: Int? = null)

/**
 * Campo de PIN de senha do sistema (DS §5.2): [tamanho] casas de 52 × 56 dp (4 por padrão), raio `md`, e por baixo um
 * `BasicSecureTextField` com teclado numérico de senha. Genérico: nada aqui sabe o que o PIN protege; o texto de
 * apoio, o rótulo e as regras (PIN fácil, bloqueio) são de quem chama.
 *
 * - **Estado do chamador**: o [estado] é do chamador e o componente nunca cria nem salva um (sem `rememberSaveable`,
 *   sem `rememberTextFieldState`): o PIN em claro vive onde quem chama o puser, nunca em estado salvo.
 * - **Entrada**: só dígitos ASCII e no máximo [tamanho] (o número a mais é ignorado), o cursor sempre no fim. Não há
 *   colar, copiar nem menu de texto: o componente troca a área de transferência e a barra de texto por versões que
 *   não fazem nada para o campo. O teclado é o de senha numérica, sem autocorreção, que não aprende com o que se
 *   digita (`IME_FLAG_NO_PERSONALIZED_LEARNING`).
 * - **Semântica**: um só nó `password()` com o [rotulo] e o estado "N de 4 números"; **nunca** os números, nem com
 *   [mostrar]: o nó não leva texto digitado, `contentType` (autofill) nem dados de preenchimento, e vai marcado como
 *   sensível. "Mostrar" só troca o desenho das casas (o número no lugar do ponto), que não tem semântica nenhuma.
 * - **Janela**: enquanto o campo está na composição, [TelaSegura] mantém a janela sem autofill, sem content capture,
 *   sem captura de tela nem miniatura em recentes (as telas que usam o campo continuam dentro de [TelaSegura]; a
 *   contagem de referências deixa as duas se sobreporem).
 * - **Erro e desabilitado** só mudam o desenho (contorno de 2 dp `textfield.outline-error` nas casas; 38 %), a
 *   semântica segue a mesma (o desabilitado também se declara desabilitado ao leitor de tela).
 * - **Tremor**: quando [gatilhoDoTremor] muda, as casas tremem ±8 dp em três ciclos de `base` (220 ms), `standard`; a
 *   primeira composição nunca treme e, com "Remover animações", só resta o contorno de erro fixo.
 * - **"Mostrar PIN"**: com [onMostrarChange] há o botão de 48 dp (`visibility` ⇄ `visibility_off`, "Mostrar PIN" ⇄
 *   "Esconder PIN"); nulo = sem botão (o Rever).
 * - A linha de 288 dp (casas, vãos e botão) cabe na coluna de 320 dp; se a coluna for menor, as casas encolhem até
 *   44 dp. A altura da casa cresce com a escala da fonte.
 * - O anel de foco (teclado, D-pad) é desenhado 4 dp para fora das casas: quem chama deixa essa folga em volta.
 * - [aoConcluir] é a ação "Concluído" do teclado (sem ele o teclado só perde o foco); [focusRequester] deixa quem
 *   chama levar o foco ao campo (o teclado abre junto).
 */
@Suppress("LongParameterList") // TASK-022: API de componente Compose, todos os parametros nomeados e com padrao.
@OptIn(ExperimentalComposeUiApi::class)
@Composable
fun PinField(
    estado: TextFieldState,
    rotulo: String,
    modifier: Modifier = Modifier,
    tamanho: Int = PinFieldDefaults.TAMANHO,
    mostrar: Boolean = false,
    onMostrarChange: ((Boolean) -> Unit)? = null,
    erro: Boolean = false,
    habilitado: Boolean = true,
    apoio: PinApoio? = null,
    gatilhoDoTremor: Int = 0,
    aoConcluir: (() -> Unit)? = null,
    focusRequester: FocusRequester? = null,
) {
    require(tamanho > 0) { "o PIN precisa de ao menos uma casa" }
    val foco = focusRequester ?: remember { FocusRequester() }
    val aparencia = AparenciaDoPin(tamanho, mostrar, erro, habilitado)
    TelaSegura {
        SemColarNemMenu {
            InterceptPlatformTextInput(SemAprendizadoPersonalizado) {
                Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
                    LinhaDoPin(estado, rotulo, aparencia, onMostrarChange, gatilhoDoTremor, aoConcluir, foco)
                    if (apoio != null) ApoioDoPin(apoio)
                }
            }
        }
    }
}

/** O que muda o desenho do campo; nada daqui carrega o que foi digitado. */
@Immutable
private class AparenciaDoPin(val tamanho: Int, val mostrar: Boolean, val erro: Boolean, val habilitado: Boolean)

@Suppress("LongParameterList") // TASK-022: composable privado, cada parametro vem direto da API publica do PinField.
@Composable
private fun LinhaDoPin(
    estado: TextFieldState,
    rotulo: String,
    aparencia: AparenciaDoPin,
    onMostrarChange: ((Boolean) -> Unit)?,
    gatilhoDoTremor: Int,
    aoConcluir: (() -> Unit)?,
    foco: FocusRequester,
) {
    val espaco = AmigoTheme.spacing.s2
    BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
        val casa = PinFieldDefaults.larguraDaCasa(
            colunaDisponivel = maxWidth,
            tamanho = aparencia.tamanho,
            comBotao = onMostrarChange != null,
            espaco = espaco,
            botao = AmigoTheme.layout.touchTarget,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(espaco, Alignment.CenterHorizontally),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CampoDoPin(estado, rotulo, aparencia, GeometriaDasCasas(casa, espaco), gatilhoDoTremor, aoConcluir, foco)
            if (onMostrarChange != null) BotaoMostrar(aparencia, onMostrarChange)
        }
    }
}

/** Medidas das casas: a largura de cada uma e o vão entre elas. */
@Immutable
private class GeometriaDasCasas(val larguraDaCasa: Dp, val espaco: Dp)

@Suppress("LongParameterList") // TASK-022: composable privado, cada parametro vem direto da API publica do PinField.
@Composable
private fun CampoDoPin(
    estado: TextFieldState,
    rotulo: String,
    aparencia: AparenciaDoPin,
    geometria: GeometriaDasCasas,
    gatilhoDoTremor: Int,
    aoConcluir: (() -> Unit)?,
    foco: FocusRequester,
) {
    val estilo = MaterialTheme.typography.headlineSmall
    val altura = with(LocalDensity.current) { maxOf(PinFieldDefaults.AlturaDaCasa, estilo.lineHeight.toDp()) }
    val largura = geometria.larguraDaCasa * aparencia.tamanho + geometria.espaco * (aparencia.tamanho - 1)
    val interacao = remember { MutableInteractionSource() }
    val focado by interacao.collectIsFocusedAsState()
    val tremor = rememberTremor(gatilhoDoTremor)
    val filtro = remember(aparencia.tamanho) { SoDigitos(aparencia.tamanho) }
    val quantidade = estado.text.length
    val descricao = DescricaoDoPin(
        rotulo = rotulo,
        estado = pluralStringResource(R.plurals.ds_pin_estado, aparencia.tamanho, quantidade, aparencia.tamanho),
        pontos = PONTO_DO_LEITOR.repeat(quantidade),
        habilitado = aparencia.habilitado,
    )
    FixarCursorNoFim(estado)
    BasicSecureTextField(
        state = estado,
        modifier = Modifier
            .clearAndSetSemantics { semanticaDoPin(descricao, focado, foco) }
            .focusRequester(foco)
            .size(largura, altura)
            .anelDeFoco(interacao, AmigoTheme.radius.md),
        enabled = aparencia.habilitado,
        inputTransformation = filtro,
        textStyle = MaterialTheme.typography.bodySmall.copy(color = Color.Transparent),
        keyboardOptions = PinFieldDefaults.TecladoDeSenhaNumerica,
        onKeyboardAction = aoConcluir?.let { concluir -> KeyboardActionHandler { concluir() } },
        interactionSource = interacao,
        cursorBrush = SolidColor(Color.Transparent),
        decorator = TextFieldDecorator { campo ->
            Box(modifier = Modifier.fillMaxSize()) {
                CasasDoPin(estado, aparencia, geometria, estilo, focado, tremor)
                campo()
            }
        },
        textObfuscationMode = if (aparencia.mostrar) {
            TextObfuscationMode.Visible
        } else {
            TextObfuscationMode.RevealLastTyped
        },
    )
}

/**
 * A semântica do campo, no lugar da que o Compose monta sozinho: o campo seguro do Compose publica o texto digitado
 * (`EditableText` e `InputText`), um `contentType` de senha e os dados de preenchimento do autofill, e nada disso pode
 * existir para um PIN. Aqui só sobram o rótulo, o estado "N de 4 números", o `password()` e as ações de foco.
 */
private fun SemanticsPropertyReceiver.semanticaDoPin(descricao: DescricaoDoPin, focado: Boolean, foco: FocusRequester) {
    password()
    isSensitiveData = true
    contentDescription = descricao.rotulo
    stateDescription = descricao.estado
    // Só pontos, na mesma quantidade dos números: o leitor de tela tem um campo de texto, sem nenhum número dele.
    editableText = AnnotatedString(descricao.pontos)
    this.focused = focado
    if (!descricao.habilitado) disabled()
    requestFocus {
        foco.requestFocus()
        true
    }
    onClick {
        foco.requestFocus()
        true
    }
}

/** O que o leitor de tela sabe do campo: o rótulo, "N de 4 números" e um ponto por número (nunca os números). */
@Immutable
private class DescricaoDoPin(val rotulo: String, val estado: String, val pontos: String, val habilitado: Boolean)

private const val PONTO_DO_LEITOR = "•"

/** O número a mais não entra e só entra dígito ASCII: vale para digitar, colar e para o que o teclado fizer. */
internal class SoDigitos(private val tamanho: Int) : InputTransformation {
    override fun TextFieldBuffer.transformInput() {
        if (!estaLimpo()) {
            val atual = asCharSequence()
            val limpo = StringBuilder(tamanho)
            for (c in atual) if (c in '0'..'9' && limpo.length < tamanho) limpo.append(c)
            replace(0, length, limpo)
        }
        placeCursorAtEnd()
    }

    private fun TextFieldBuffer.estaLimpo(): Boolean = length <= tamanho && asCharSequence().all { it in '0'..'9' }
}

/** O cursor do campo fica sempre depois do último número: tocar numa casa não escolhe onde o número entra. */
@Composable
private fun FixarCursorNoFim(estado: TextFieldState) {
    LaunchedEffect(estado) {
        snapshotFlow { estado.selection }.collect { selecao ->
            if (!selecao.collapsed || selecao.start != estado.text.length) estado.edit { placeCursorAtEnd() }
        }
    }
}

/**
 * O deslocamento horizontal do tremor, de −1 a 1 (vezes a amplitude). Anima quando [gatilho] muda, nunca na primeira
 * composição, e nunca com "Remover animações".
 */
@Composable
private fun rememberTremor(gatilho: Int): Animatable<Float, AnimationVector1D> {
    val motion = AmigoTheme.motion
    val deslocamento = remember { Animatable(0f) }
    var visto by remember { mutableIntStateOf(gatilho) }
    LaunchedEffect(gatilho) {
        if (gatilho != visto) {
            visto = gatilho
            if (!motion.reduceMotion) {
                deslocamento.snapTo(0f)
                deslocamento.animateTo(0f, tremorEmTresCiclos(motion))
            }
        }
    }
    return deslocamento
}

/** `base standard`: esquerda, direita, esquerda, direita, esquerda e de volta ao lugar (DS, Movimento). */
private fun tremorEmTresCiclos(motion: AmigoMotion): FiniteAnimationSpec<Float> = keyframes {
    durationMillis = motion.base
    for ((percentual, lado) in PONTOS_DO_TREMOR) {
        lado at (motion.base * percentual / CEM_POR_CENTO) using motion.standard
    }
}

private val PONTOS_DO_TREMOR = listOf(16 to -1f, 33 to 1f, 50 to -1f, 66 to 1f, 83 to -1f)

private const val CEM_POR_CENTO = 100

@Suppress("LongParameterList") // TASK-022: composable privado, cada parametro vem direto da API publica do PinField.
@Composable
private fun CasasDoPin(
    estado: TextFieldState,
    aparencia: AparenciaDoPin,
    geometria: GeometriaDasCasas,
    estilo: TextStyle,
    focado: Boolean,
    tremor: Animatable<Float, AnimationVector1D>,
) {
    val pincel = PincelDasCasas(aparencia, PinFieldDefaults.cores(), estilo, rememberTextMeasurer(), geometria, focado)
    val raio = AmigoTheme.radius.md
    val amplitude = PinFieldDefaults.AmplitudeDoTremor
    val desabilitado = AmigoTheme.state.disabledContent
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                translationX = tremor.value * amplitude.toPx()
                alpha = if (aparencia.habilitado) 1f else desabilitado
            },
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .testTag(PinFieldDefaults.MARCA_DAS_CASAS)
                .drawBehind { with(pincel) { desenhar(estado, raio.toPx()) } },
        )
    }
}

/**
 * Desenha as casas: a que não tem número, o ponto (ou o número, com "Mostrar") da que tem, o contorno de 2 dp na casa
 * atual (e nas quatro no erro) e o cursor. É desenho puro, sem nó de semântica: nada do que foi digitado vai para a
 * árvore do leitor de tela, nem com "Mostrar".
 */
private class PincelDasCasas(
    private val aparencia: AparenciaDoPin,
    private val cores: PinFieldCores,
    private val estilo: TextStyle,
    private val medidor: TextMeasurer,
    private val geometria: GeometriaDasCasas,
    private val focado: Boolean,
) {
    fun DrawScope.desenhar(estado: TextFieldState, raio: Float) {
        val preenchidas = estado.text.length
        val casa = Size(geometria.larguraDaCasa.toPx(), size.height)
        repeat(aparencia.tamanho) { indice ->
            val origem = Offset(indice * (casa.width + geometria.espaco.toPx()), 0f)
            val atual = focado && aparencia.habilitado && indice == preenchidas
            desenharContorno(origem, casa, raio, atual)
            when {
                indice < preenchidas -> desenharNumero(origem, casa, estado.text[indice])
                atual -> desenharCursor(origem, casa)
            }
        }
    }

    private fun DrawScope.desenharContorno(origem: Offset, casa: Size, raio: Float, atual: Boolean) {
        drawRoundRect(cores.container, origem, casa, CornerRadius(raio))
        val ativo = aparencia.erro || atual
        val espessura = (if (ativo) PinFieldDefaults.ContornoAtivo else PinFieldDefaults.ContornoEmRepouso).toPx()
        val cor = when {
            aparencia.erro -> cores.contornoErro
            atual -> cores.contornoFocado
            else -> cores.contorno
        }
        // O traço é centrado no caminho: recuado meia espessura, ele fica todo dentro da casa (como o `inset` do CSS).
        drawRoundRect(
            color = cor,
            topLeft = origem + Offset(espessura / 2f, espessura / 2f),
            size = Size(casa.width - espessura, casa.height - espessura),
            cornerRadius = CornerRadius(raio - espessura / 2f),
            style = Stroke(width = espessura),
        )
    }

    /** O ponto de 12 dp, ou, com "Mostrar", o número em `headlineSmall` (só desenho: o texto não vira nó). */
    private fun DrawScope.desenharNumero(origem: Offset, casa: Size, numero: Char) {
        val centro = origem + Offset(casa.width / 2f, casa.height / 2f)
        if (aparencia.mostrar) {
            val texto = medidor.measure(numero.toString(), estilo)
            val canto = centro - Offset(texto.size.width / 2f, texto.size.height / 2f)
            drawText(texto, color = cores.conteudo, topLeft = canto)
        } else {
            drawCircle(cores.conteudo, radius = PinFieldDefaults.DiametroDoPonto.toPx() / 2f, center = centro)
        }
    }

    private fun DrawScope.desenharCursor(origem: Offset, casa: Size) {
        val largura = PinFieldDefaults.LarguraDoCursor.toPx()
        val altura = estilo.fontSize.toPx()
        val centro = origem + Offset(casa.width / 2f, casa.height / 2f)
        drawRoundRect(
            color = if (aparencia.erro) cores.contornoErro else cores.contornoFocado,
            topLeft = centro - Offset(largura / 2f, altura / 2f),
            size = Size(largura, altura),
            cornerRadius = CornerRadius(largura / 2f),
        )
    }
}

@Composable
private fun BotaoMostrar(aparencia: AparenciaDoPin, onMostrarChange: (Boolean) -> Unit) {
    val mostrar = aparencia.mostrar
    AmigoIconButton(
        icone = if (mostrar) AmigoIcons.VisibilityOff else AmigoIcons.Visibility,
        contentDescription = stringResource(if (mostrar) R.string.ds_pin_esconder else R.string.ds_pin_mostrar),
        onClick = { onMostrarChange(!mostrar) },
        enabled = aparencia.habilitado,
        tint = AmigoTheme.componentColors.textfieldLabel,
    )
}

/** Linha de apoio: centrada, `bodySmall`, região viva educada; erro e aviso levam ícone de 20 dp (DS §5.2). */
@Composable
private fun ApoioDoPin(apoio: PinApoio) {
    val cores = PinFieldDefaults.cores()
    val corDoTexto = if (apoio.tom == PinApoioTom.Erro) cores.contornoErro else cores.apoio
    val corDoIcone = if (apoio.tom == PinApoioTom.Aviso) AmigoTheme.colors.warning else corDoTexto
    val icone = apoio.icone ?: when (apoio.tom) {
        PinApoioTom.Erro -> AmigoIcons.Error
        PinApoioTom.Aviso -> AmigoIcons.Warning
        PinApoioTom.Neutro -> null
    }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PinFieldDefaults.AlturaMinimaDoApoio)
            .padding(top = AmigoTheme.spacing.s1),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        if (icone != null) {
            AmigoIcon(icone, contentDescription = null, tint = corDoIcone, tamanho = PinFieldDefaults.IconeDoApoio)
        }
        Text(
            text = apoio.texto,
            modifier = Modifier
                .weight(1f, fill = false)
                .semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.bodySmall,
            color = corDoTexto,
            textAlign = TextAlign.Center,
        )
    }
}

/** A selecao do campo nunca aparece: as alças e o destaque do texto escondido ficam transparentes. */
private val SelecaoInvisivel = TextSelectionColors(handleColor = Color.Transparent, backgroundColor = Color.Transparent)

/**
 * O [conteudo] sem colar, copiar nem menu de texto: a área de transferência e a barra de texto que os campos de
 * dentro enxergam não fazem nada (colar não lê, copiar não grava, o menu não abre) e a seleção fica sem cor.
 */
@Composable
internal fun SemColarNemMenu(conteudo: @Composable () -> Unit) {
    val real = LocalClipboard.current
    val semColar = remember(real) { SemColar(real) }
    CompositionLocalProvider(
        LocalClipboard provides semColar,
        LocalTextToolbar provides SemMenuDeTexto,
        LocalTextSelectionColors provides SelecaoInvisivel,
        content = conteudo,
    )
}

/** Área de transferência do campo: nada se lê (colar não faz nada) e nada se grava (copiar e cortar não existem). */
internal class SemColar(private val real: Clipboard) : Clipboard by real {
    override suspend fun getClipEntry(): ClipEntry? = null

    override suspend fun setClipEntry(clipEntry: ClipEntry?) = Unit
}

/** Sem menu de texto no campo: nem copiar, nem colar, nem recortar, nem selecionar tudo. */
internal object SemMenuDeTexto : TextToolbar {
    override val status: TextToolbarStatus = TextToolbarStatus.Hidden

    override fun showMenu(
        rect: Rect,
        onCopyRequested: (() -> Unit)?,
        onPasteRequested: (() -> Unit)?,
        onCutRequested: (() -> Unit)?,
        onSelectAllRequested: (() -> Unit)?,
    ) = Unit

    override fun hide() = Unit
}
