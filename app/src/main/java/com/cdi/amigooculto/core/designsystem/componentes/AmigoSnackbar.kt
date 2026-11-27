package com.cdi.amigooculto.core.designsystem.componentes

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.slideInVertically
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarData
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Duração do snackbar (DS §5.2): 4 s sem ação, 10 s com ação; com leitor de tela (TalkBack) ligado e ação presente o
 * snackbar não some sozinho, porque quem usa o leitor precisa de tempo para chegar ao "Desfazer".
 */
fun duracaoDoSnackbar(comAcao: Boolean, leitorDeTelaLigado: Boolean): SnackbarDuration = when {
    !comAcao -> SnackbarDuration.Short
    leitorDeTelaLigado -> SnackbarDuration.Indefinite
    else -> SnackbarDuration.Long
}

/**
 * Estado do snackbar: um de cada vez (a fila é do `SnackbarHostState`). [leitorDeTelaLigado] é consultado a cada
 * [mostrar], para refletir o TalkBack no momento.
 */
@Stable
class AmigoSnackbarState(
    internal val host: SnackbarHostState = SnackbarHostState(),
    private val leitorDeTelaLigado: () -> Boolean = { false },
) {
    /**
     * Mostra [mensagem] com a ação opcional [rotuloDaAcao] ("Desfazer"). Devolve o que a pessoa fez. Nunca passe
     * conteúdo do sorteio: o snackbar é lido em voz alta e aparece em capturas.
     */
    suspend fun mostrar(mensagem: String, rotuloDaAcao: String? = null): SnackbarResult {
        val leitor = leitorDeTelaLigado()
        return host.showSnackbar(
            message = mensagem,
            actionLabel = rotuloDaAcao,
            withDismissAction = leitor && rotuloDaAcao != null,
            duration = duracaoDoSnackbar(rotuloDaAcao != null, leitor),
        )
    }
}

/** Lembra um [AmigoSnackbarState] que consulta o TalkBack (exploração por toque) do sistema. */
@Composable
fun rememberAmigoSnackbarState(): AmigoSnackbarState {
    val contexto = LocalContext.current
    return remember(contexto) {
        val acessibilidade = contexto.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
        AmigoSnackbarState(leitorDeTelaLigado = { acessibilidade.isTouchExplorationEnabled })
    }
}

/**
 * Onde os snackbars aparecem: `inverse-surface`, texto `bodyMedium` em `inverse-on-surface`, ação `labelLarge` em
 * `inverse-primary`, raio `sm`, até 560 dp. Entra subindo 16 dp com fade em `base decelerate` (só fade com "Remover
 * animações"). Posicione 16 dp acima do rodapé de ação e da barra de navegação.
 */
@Composable
fun AmigoSnackbarHost(estado: AmigoSnackbarState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = estado.host, modifier = modifier) { dados -> AmigoSnackbar(dados) }
}

@Composable
private fun AmigoSnackbar(dados: SnackbarData) {
    val c = AmigoTheme.componentColors
    val motion = AmigoTheme.motion
    val visivel = remember { MutableTransitionState(false).apply { targetState = true } }
    val subida = with(LocalDensity.current) { SUBIDA_DE_ENTRADA.dp.roundToPx() }
    AnimatedVisibility(
        visibleState = visivel,
        enter = fadeIn(tween(motion.fade.coerceAtLeast(motion.base), easing = motion.decelerate)) +
            if (motion.reduceMotion) {
                EnterTransition.None
            } else {
                slideInVertically(tween(motion.base, easing = motion.decelerate)) { subida }
            },
    ) {
        Box(modifier = Modifier.widthIn(max = AmigoTheme.layout.contentMax)) { CorpoDoSnackbar(dados) }
    }
}

/**
 * O corpo é próprio (não o `Snackbar` do Material, que fixa 6 dp de sombra): `inverse-surface`, nível de elevação 4 do
 * §4.5, que é `shadowElevation` no claro e nenhuma sombra no escuro.
 */
@Composable
private fun CorpoDoSnackbar(dados: SnackbarData) {
    val c = AmigoTheme.componentColors
    val espacamento = AmigoTheme.spacing
    val interacao = remember { MutableInteractionSource() }
    Surface(
        shape = MaterialTheme.shapes.small,
        color = c.snackbarContainer,
        contentColor = c.snackbarLabel,
        shadowElevation = AmigoTheme.elevation.sombra(NIVEL_DE_ELEVACAO),
    ) {
        Row(
            modifier = Modifier.padding(start = espacamento.s4),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = dados.visuals.message,
                modifier = Modifier.weight(1f).padding(vertical = espacamento.s3),
                style = MaterialTheme.typography.bodyMedium,
            )
            dados.visuals.actionLabel?.let { rotulo ->
                TextButton(
                    onClick = dados::performAction,
                    modifier = Modifier.anelDeFoco(interacao, AmigoTheme.radius.full),
                    colors = ButtonDefaults.textButtonColors(contentColor = c.snackbarAction),
                    interactionSource = interacao,
                ) { Text(text = rotulo, style = MaterialTheme.typography.labelLarge) }
            }
            if (dados.visuals.withDismissAction) {
                AmigoIconButton(
                    icone = AmigoIcons.Close,
                    contentDescription = stringResource(R.string.ds_fechar),
                    onClick = dados::dismiss,
                    tint = c.snackbarLabel,
                )
            }
        }
    }
}

private const val NIVEL_DE_ELEVACAO = 4
private const val SUBIDA_DE_ENTRADA = 16
