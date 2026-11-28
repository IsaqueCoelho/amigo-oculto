package com.cdi.amigooculto.feature.revelacao.presentation.vez

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.PinApoio
import com.cdi.amigooculto.core.designsystem.componentes.PinApoioTom
import com.cdi.amigooculto.core.designsystem.componentes.PinField
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.revelacao.domain.Pin
import com.cdi.amigooculto.feature.revelacao.domain.ehFacil

/**
 * O que o domínio diz do que foi digitado no passo "Crie um PIN" (tela 8): a regra (4 dígitos, não ser um dos 114 fáceis
 * de adivinhar) é do domínio (`Pin.de`, `ehFacil`); a tela só a reflete na linha de apoio e no "Revelar".
 */
internal sealed interface VereditoDoPin {
    /** Ainda não são 4 números: faltam [numeros] (4 = nada digitado). */
    data class Faltam(val numeros: Int) : VereditoDoPin

    /** 4 números que o domínio aceita: "Revelar" habilita. */
    data object Pronto : VereditoDoPin

    /** 4 números óbvios (1111, 1234, 1212…): o domínio recusa. */
    data object Facil : VereditoDoPin
}

/** O veredito sobre os [digitos] do campo; o texto não sai daqui. */
internal fun vereditoDoPin(digitos: CharSequence): VereditoDoPin {
    val pin = Pin.de(digitos.toString())
    return when {
        pin == null -> VereditoDoPin.Faltam((Pin.TAMANHO - digitos.length).coerceAtLeast(1))
        pin.ehFacil() -> VereditoDoPin.Facil
        else -> VereditoDoPin.Pronto
    }
}

/**
 * Tela 8, passo 2, "Crie um PIN para rever depois" (template Palco compacto), o estado `CriandoPin` do destino da vez: o
 * chamador a põe dentro da `TelaSegura`. O campo é o `PinField` com o `TextFieldState` do ViewModel; o teclado numérico
 * do sistema abre sozinho e fecha com 4 números válidos; a linha de apoio segue a tabela de estados e é também o motivo
 * do "Revelar" desabilitado (o botão não repete o texto). "Pular" segue sem PIN e sem diálogo. O calçadão sobe com o
 * teclado (`imePadding`) e o céu encolhe e rola.
 */
@Composable
internal fun CriandoPinScreen(estado: VezUiState.CriandoPin, acoes: VezAcoes, modifier: Modifier = Modifier) {
    val veredito = vereditoDoPin(estado.pin.text)
    val pronto = veredito == VereditoDoPin.Pronto
    val foco = remember { FocusRequester() }
    val teclado = LocalSoftwareKeyboardController.current
    // O teclado abre sozinho com o foco no campo e fecha quando há 4 números válidos.
    LaunchedEffect(Unit) { foco.requestFocus() }
    LaunchedEffect(pronto) { if (pronto) teclado?.hide() }
    var tremor by remember { mutableIntStateOf(0) }
    LaunchedEffect(veredito == VereditoDoPin.Facil) { if (veredito == VereditoDoPin.Facil) tremor++ }
    val apoio = apoioDoPin(veredito)
    TemplatePalco(
        modifier = modifier.imePadding(),
        compacto = true,
        navegacao = AmigoNavegacao.Voltar,
        aoNavegar = acoes.aoVoltar,
        descricaoDaNavegacao = stringResource(R.string.revelacao_pin_voltar),
        corpo = { CorpoDoPasso(estado.nome) },
        acoes = {
            PinField(
                estado = estado.pin,
                rotulo = stringResource(R.string.revelacao_pin_rotulo),
                modifier = Modifier.fillMaxWidth().padding(vertical = AmigoTheme.spacing.s1),
                mostrar = estado.mostrar,
                onMostrarChange = acoes.aoMostrarPin,
                erro = veredito == VereditoDoPin.Facil,
                apoio = apoio,
                gatilhoDoTremor = tremor,
                aoConcluir = { if (pronto) acoes.aoRevelarComPin() },
                focusRequester = foco,
            )
            AmigoButton(
                texto = stringResource(R.string.revelacao_pin_revelar),
                onClick = acoes.aoRevelarComPin,
                enabled = pronto,
                motivoDesabilitado = apoio.texto,
                motivoVisivel = false,
                brilho = true,
            )
            AmigoButton(
                texto = stringResource(R.string.revelacao_pin_pular),
                onClick = acoes.aoPular,
                variante = AmigoButtonVariant.Texto,
            )
        },
    )
}

@Composable
private fun CorpoDoPasso(nome: String) {
    Text(
        text = nome,
        color = AmigoTheme.colors.onSkyVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = stringResource(R.string.revelacao_pin_titulo),
        modifier = Modifier.semantics { heading() },
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineSmall,
    )
    AvisoDoCeu(AmigoIcons.VisibilityOff, stringResource(R.string.revelacao_pin_opcional))
}

/** A linha de apoio da tabela de estados da tela 8 (vazio, parcial, pronto, fácil de adivinhar). */
@Composable
private fun apoioDoPin(veredito: VereditoDoPin): PinApoio = when (veredito) {
    is VereditoDoPin.Faltam ->
        if (veredito.numeros == Pin.TAMANHO) {
            PinApoio(stringResource(R.string.revelacao_pin_apoio_vazio))
        } else {
            PinApoio(pluralStringResource(R.plurals.revelacao_pin_faltam, veredito.numeros, veredito.numeros))
        }

    VereditoDoPin.Pronto -> PinApoio(stringResource(R.string.revelacao_pin_apoio_pronto))

    VereditoDoPin.Facil -> PinApoio(stringResource(R.string.revelacao_pin_apoio_facil), PinApoioTom.Erro)
}
