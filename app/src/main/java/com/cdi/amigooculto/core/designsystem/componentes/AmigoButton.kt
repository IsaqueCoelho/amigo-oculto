package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonColors
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.designsystem.theme.brilhoDeCaixa
import kotlinx.coroutines.delay

/** As quatro variantes do botão (DS §5.1). */
enum class AmigoButtonVariant {
    /** A única ação principal da tela: `primary` / `on-primary`. */
    Primario,

    /** Alternativa ao lado ou abaixo da principal: `secondary-container`. */
    Secundario,

    /** Cancelar, ação terciária, "Revelar sem raspar": sem container, rótulo `primary`. */
    Texto,

    /** Confirmar ação destrutiva, só dentro de diálogo: `error` / `on-error`. */
    Perigo,
}

/** Tamanho do botão: `L` 56 dp (rodapé e palco, largura total da coluna), `M` 48 dp (inline e diálogo). */
enum class AmigoButtonSize { L, M }

/** Valores e cores do botão (DS §5.1), para quem precisa de um botão do sistema fora do [AmigoButton]. */
object AmigoButtonDefaults {
    /** Botões são pílulas (`radius.full`). */
    val Shape: Shape = CircleShape

    /** Largura mínima do container. */
    val LarguraMinima: Dp = 88.dp

    /** O indicador de "carregando" só aparece se a operação passar disto (DS §5.1). */
    const val ATRASO_CARREGANDO_MS: Long = 150L

    /** Escala do botão pressionado (`spring.press`). */
    const val ESCALA_PRESSIONADO: Float = 0.98f

    private const val TAMANHO_DO_INDICADOR_DP = 20
    private const val ESPESSURA_DO_INDICADOR_DP = 2

    /** Tamanho do ícone e do indicador de carregando dentro do botão. */
    val TamanhoDoIcone: Dp = TAMANHO_DO_INDICADOR_DP.dp

    internal val EspessuraDoIndicador: Dp = ESPESSURA_DO_INDICADOR_DP.dp

    /** Cores da [variante] a partir dos tokens `component.button.*` (claro e escuro). */
    @Composable
    fun cores(variante: AmigoButtonVariant): ButtonColors {
        val c = AmigoTheme.componentColors
        val semContainer = Color.Transparent
        return when (variante) {
            AmigoButtonVariant.Primario -> ButtonColors(
                containerColor = c.buttonPrimaryContainer,
                contentColor = c.buttonPrimaryLabel,
                disabledContainerColor = c.buttonDisabledContainer,
                disabledContentColor = c.buttonDisabledLabel,
            )

            AmigoButtonVariant.Secundario -> ButtonColors(
                containerColor = c.buttonSecondaryContainer,
                contentColor = c.buttonSecondaryLabel,
                disabledContainerColor = c.buttonDisabledContainer,
                disabledContentColor = c.buttonDisabledLabel,
            )

            AmigoButtonVariant.Texto -> ButtonColors(
                containerColor = semContainer,
                contentColor = c.buttonTextLabel,
                disabledContainerColor = semContainer,
                disabledContentColor = c.buttonDisabledLabel,
            )

            AmigoButtonVariant.Perigo -> ButtonColors(
                containerColor = c.buttonDangerContainer,
                contentColor = c.buttonDangerLabel,
                disabledContainerColor = c.buttonDisabledContainer,
                disabledContentColor = c.buttonDisabledLabel,
            )
        }
    }
}

/**
 * Botão do sistema (DS §5.1): pílula, ícone opcional de 20 dp à esquerda, rótulo `labelLarge`.
 *
 * - **Desabilitado**: [motivoDesabilitado] é obrigatório e aparece em texto (`bodySmall`, `on-surface-variant`) logo
 *   acima do botão ("botão desabilitado sem motivo" é o que o design proíbe); sem ele a composição falha. Com
 *   [motivoVisivel] falso o motivo é o de uma linha que a tela já mostra (a linha de apoio do campo de PIN, tela 8):
 *   continua obrigatório, mas não se repete na tela (TASK-023).
 * - **Carregando**: [carregando] troca o rótulo por um indicador de 20 dp mais [rotuloCarregando] ("Sorteando…"), trava
 *   a largura, ignora toques e anuncia o estado. O indicador só aparece se a operação passar de 150 ms.
 * - **Foco**: anel `focus-ring` de 2 dp com 2 dp de folga; **pressionado**: escala 0,98 com `spring.press`, parada com
 *   "Remover animações".
 * - [brilho] liga o `glow.soft` na variante Primário, só no tema escuro: use no foco do palco, nunca em dois.
 *
 * O [tamanho] `L` ocupa a largura da coluna; `M` ajusta ao conteúdo. A altura cresce com a escala da fonte.
 */
@Suppress("LongParameterList") // TASK-010: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun AmigoButton(
    texto: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    variante: AmigoButtonVariant = AmigoButtonVariant.Primario,
    tamanho: AmigoButtonSize = AmigoButtonSize.L,
    @DrawableRes icone: Int? = null,
    enabled: Boolean = true,
    motivoDesabilitado: String? = null,
    motivoVisivel: Boolean = true,
    carregando: Boolean = false,
    rotuloCarregando: String? = null,
    brilho: Boolean = false,
) {
    require(enabled || !motivoDesabilitado.isNullOrBlank()) {
        "AmigoButton desabilitado precisa do motivo em texto (motivoDesabilitado): DS §5.1"
    }
    val interacao = remember { MutableInteractionSource() }
    val visivelCarregando = rememberCarregandoVisivel(carregando)
    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        if (!enabled && motivoDesabilitado != null && motivoVisivel) {
            Text(
                text = motivoDesabilitado,
                modifier = Modifier.fillMaxWidth().padding(bottom = AmigoTheme.spacing.s2),
                color = AmigoTheme.componentColors.textfieldSupporting,
                style = MaterialTheme.typography.bodySmall,
                textAlign = TextAlign.Center,
            )
        }
        CorpoDoBotao(
            texto = texto,
            onClick = { if (!carregando) onClick() },
            variante = variante,
            tamanho = tamanho,
            icone = icone,
            enabled = enabled,
            carregando = visivelCarregando,
            rotuloCarregando = rotuloCarregando,
            brilho = brilho && enabled,
            interacao = interacao,
        )
    }
}

/** "Carregando" só fica visível depois de [AmigoButtonDefaults.ATRASO_CARREGANDO_MS] (DS §5.1). */
@Composable
private fun rememberCarregandoVisivel(carregando: Boolean): Boolean {
    var visivel by remember { mutableStateOf(false) }
    LaunchedEffect(carregando) {
        if (carregando) {
            delay(AmigoButtonDefaults.ATRASO_CARREGANDO_MS)
            visivel = true
        } else {
            visivel = false
        }
    }
    return visivel && carregando
}

/** Aparência dinâmica do botão: escala ao pressionar, largura travada ao carregar, brilho, anel de foco e semântica. */
@Composable
private fun Modifier.estiloDoBotao(
    cheio: Boolean,
    brilho: Boolean,
    carregando: Boolean,
    rotuloCarregando: String?,
    interacao: MutableInteractionSource,
): Modifier {
    val motion = AmigoTheme.motion
    val pressionado by interacao.collectIsPressedAsState()
    val escala by animateFloatAsState(
        targetValue = if (pressionado && !motion.reduceMotion) AmigoButtonDefaults.ESCALA_PRESSIONADO else 1f,
        animationSpec = motion.springPress(),
        label = "escalaDoBotao",
    )
    val densidade = LocalDensity.current
    var larguraNatural by remember { mutableStateOf<Dp?>(null) }
    val travada = larguraNatural?.takeIf { carregando }
    val altura = if (cheio) AmigoTheme.layout.buttonHeight else AmigoTheme.layout.buttonHeightCompact
    return this
        .then(if (cheio) Modifier.fillMaxWidth() else Modifier)
        .then(if (brilho && AmigoTheme.escuro) Modifier.brilhoDoBotao() else Modifier)
        .graphicsLayer {
            scaleX = escala
            scaleY = escala
        }
        .anelDeFoco(interacao, AmigoTheme.radius.full)
        .onSizeChanged { if (!carregando) larguraNatural = with(densidade) { it.width.toDp() } }
        .then(if (travada != null) Modifier.width(travada) else Modifier)
        .heightIn(min = altura)
        .defaultMinSize(minWidth = AmigoButtonDefaults.LarguraMinima)
        .semantics { if (carregando) stateDescription = rotuloCarregando.orEmpty() }
}

@Suppress("LongParameterList") // TASK-010: composable privado que junta os estados do botao num so lugar.
@Composable
private fun CorpoDoBotao(
    texto: String,
    onClick: () -> Unit,
    variante: AmigoButtonVariant,
    tamanho: AmigoButtonSize,
    icone: Int?,
    enabled: Boolean,
    carregando: Boolean,
    rotuloCarregando: String?,
    brilho: Boolean,
    interacao: MutableInteractionSource,
) {
    val cheio = tamanho == AmigoButtonSize.L
    val modificador = Modifier.estiloDoBotao(cheio, brilho, carregando, rotuloCarregando, interacao)
    val espacamento = AmigoTheme.spacing
    val margem = if (variante == AmigoButtonVariant.Texto) {
        PaddingValues(espacamento.s3)
    } else {
        PaddingValues(horizontal = if (cheio) espacamento.s6 else espacamento.s5, vertical = espacamento.s3)
    }
    val cores = AmigoButtonDefaults.cores(variante)
    val conteudo: @Composable RowScope.() -> Unit = { RotuloDoBotao(texto, icone, carregando, rotuloCarregando) }
    val forma = AmigoButtonDefaults.Shape
    when (variante) {
        AmigoButtonVariant.Secundario -> FilledTonalButton(
            onClick = onClick,
            modifier = modificador,
            enabled = enabled,
            shape = forma,
            colors = cores,
            contentPadding = margem,
            interactionSource = interacao,
            content = conteudo,
        )

        AmigoButtonVariant.Texto -> TextButton(
            onClick = onClick,
            modifier = modificador,
            enabled = enabled,
            shape = forma,
            colors = cores,
            contentPadding = margem,
            interactionSource = interacao,
            content = conteudo,
        )

        else -> Button(
            onClick = onClick,
            modifier = modificador,
            enabled = enabled,
            shape = forma,
            colors = cores,
            contentPadding = margem,
            interactionSource = interacao,
            content = conteudo,
        )
    }
}

@Composable
private fun Modifier.brilhoDoBotao(): Modifier = brilhoDeCaixa(
    glow = AmigoTheme.glow,
    nivel = AmigoTheme.glow.soft,
    cor = AmigoTheme.componentColors.buttonPrimaryGlow,
    forma = AmigoButtonDefaults.Shape,
    escuro = AmigoTheme.escuro,
)

@Composable
private fun RotuloDoBotao(texto: String, icone: Int?, carregando: Boolean, rotuloCarregando: String?) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (carregando) {
            CircularProgressIndicator(
                modifier = Modifier.size(AmigoButtonDefaults.TamanhoDoIcone),
                color = LocalContentColor.current,
                strokeWidth = AmigoButtonDefaults.EspessuraDoIndicador,
            )
            if (rotuloCarregando != null) Text(rotuloCarregando, textAlign = TextAlign.Center)
        } else {
            if (icone != null) AmigoIcon(icone, contentDescription = null, tamanho = AmigoButtonDefaults.TamanhoDoIcone)
            Text(texto, textAlign = TextAlign.Center)
        }
    }
}
