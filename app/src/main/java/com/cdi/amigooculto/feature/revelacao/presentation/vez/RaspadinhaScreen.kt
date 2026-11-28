package com.cdi.amigooculto.feature.revelacao.presentation.vez

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.componentes.NeonSign
import com.cdi.amigooculto.core.designsystem.componentes.NeonSize
import com.cdi.amigooculto.core.designsystem.componentes.NeonTone
import com.cdi.amigooculto.core.designsystem.componentes.NomeRevelado
import com.cdi.amigooculto.core.designsystem.componentes.ScratchCard
import com.cdi.amigooculto.core.designsystem.componentes.ScratchCardRevealButton
import com.cdi.amigooculto.core.designsystem.componentes.ScratchCardState
import com.cdi.amigooculto.core.designsystem.componentes.rememberScratchCardState
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Tela 9, "Raspe e descubra" (template Palco compacto), do estado `Raspadinha` em diante do destino da vez: o chamador
 * a põe dentro da `TelaSegura`. Quadro a quadro (spec, "Raspadinha e ADR-7"):
 *
 * - em repouso, a película é 100 % opaca, o nome **não existe** (nem na composição nem na semântica) e "Revelar sem
 *   raspar" está no calçadão desde o 1º quadro;
 * - o 1º toque (raspar, "Revelar sem raspar" ou a ação "Revelar") chama [VezAcoes.aoPrimeiroToque] uma vez; até a
 *   gravação responder o `content` do cartão é `null` e a película não apaga;
 * - com o nome gravado ([VezUiState.Revelado]) o mesmo traço passa a apagar; aos 55 % (ou sem raspar) o cartão revela,
 *   o letreiro apaga o brilho e o calçadão passa a "Esconder e passar";
 * - na falha ([VezUiState.FalhaAoGravar]) a película volta intacta, o nome nunca aparece e o calçadão oferece "Tentar
 *   de novo" e "Voltar à lista".
 *
 * Ao girar a tela o cartão nasce de novo: se o nome já estava revelado, ele é revelado sem pedir outro toque e sem
 * chamar `RevelarAmigo` de novo (quem guarda o nome é o ViewModel, nunca o cartão).
 */
@Composable
internal fun RaspadinhaScreen(estado: VezUiState, acoes: VezAcoes, modifier: Modifier = Modifier) {
    // A película volta intacta depois de uma falha: o cartão novo não lembra do toque que não gravou.
    var rodada by remember { mutableIntStateOf(0) }
    LaunchedEffect(estado == VezUiState.FalhaAoGravar) { if (estado == VezUiState.FalhaAoGravar) rodada++ }
    val cartao = key(rodada) { rememberScratchCardState() }
    val jaRevelado = remember { estado is VezUiState.Revelado }
    LaunchedEffect(Unit) { if (jaRevelado) cartao.revealWithoutScratching() }

    val podeSair = estado == VezUiState.Raspadinha || estado == VezUiState.FalhaAoGravar
    TemplatePalco(
        modifier = modifier,
        compacto = true,
        navegacao = AmigoNavegacao.Fechar,
        aoNavegar = if (podeSair) acoes.aoVoltar else null,
        descricaoDaNavegacao = stringResource(R.string.revelacao_vez_sair),
        corpo = { CorpoDaRaspadinha(estado, cartao, acoes, reservarTopo = !podeSair) },
        acoes = { AcoesDaRaspadinha(estado, cartao, acoes) },
    )
}

@Composable
private fun CorpoDaRaspadinha(estado: VezUiState, cartao: ScratchCardState, acoes: VezAcoes, reservarTopo: Boolean) {
    // O ✕ some depois do 1º toque, mas o céu não pode encolher 48 dp: o que ele ocupava (menos o espaço entre itens).
    if (reservarTopo) Spacer(Modifier.height(AmigoTheme.layout.touchTarget - AmigoTheme.spacing.s4))
    NeonSign(
        text = stringResource(R.string.revelacao_vez_titulo),
        size = NeonSize.Small,
        tone = NeonTone.Tertiary,
        lit = !cartao.revealing,
        animateEntry = false,
    )
    if (estado !is VezUiState.Saindo) {
        val revelado = estado as? VezUiState.Revelado
        ScratchCard(
            content = revelado?.let { { ConteudoDoCartao(it.amigo) } },
            onFirstTouch = acoes.aoPrimeiroToque,
            state = cartao,
            armed = estado == VezUiState.Gravando || revelado != null,
        )
    }
    if (cartao.revealing && estado is VezUiState.Revelado) {
        val aviso = if (estado.comPin) R.string.revelacao_vez_decore_com_pin else R.string.revelacao_vez_decore
        Text(text = stringResource(aviso))
    }
}

/** O que mora sob a película: "Você tirou" e o nome (`revealName`, 40 → 28 sp, até 3 linhas). */
@Composable
internal fun ConteudoDoCartao(amigo: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(
            text = stringResource(R.string.revelacao_vez_voce_tirou),
            color = AmigoTheme.componentColors.raspadinhaCaption,
            style = MaterialTheme.typography.titleMedium,
        )
        NomeRevelado(text = amigo)
    }
}

/** O calçadão: "Revelar sem raspar" antes de revelar, "Esconder e passar" depois, ou o erro e as saídas da falha. */
@Composable
private fun AcoesDaRaspadinha(estado: VezUiState, cartao: ScratchCardState, acoes: VezAcoes) {
    when {
        estado == VezUiState.FalhaAoGravar -> {
            InlineBanner(
                tom = AmigoBannerTom.Erro,
                texto = stringResource(R.string.revelacao_vez_falha),
                anunciar = true,
            )
            AmigoButton(
                texto = stringResource(R.string.revelacao_vez_tentar_de_novo),
                onClick = acoes.aoPrimeiroToque,
            )
            AmigoButton(
                texto = stringResource(R.string.revelacao_vez_voltar_lista),
                onClick = acoes.aoVoltar,
                variante = AmigoButtonVariant.Texto,
            )
        }

        cartao.revealing && estado is VezUiState.Revelado -> AmigoButton(
            texto = stringResource(R.string.revelacao_vez_esconder),
            onClick = acoes.aoEsconder,
        )

        estado == VezUiState.Raspadinha || estado == VezUiState.Gravando || estado is VezUiState.Revelado ->
            ScratchCardRevealButton(cartao)
    }
}
