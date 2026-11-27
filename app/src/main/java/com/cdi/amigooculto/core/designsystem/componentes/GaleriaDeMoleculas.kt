package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** App bar: em repouso (container transparente), rolada (`surface-container`) e com ação e "fechar". */
@Composable
internal fun GaleriaDeBarras() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3)) {
        AmigoTopBar(titulo = "Novo grupo", aoNavegar = {})
        AmigoTopBar(titulo = "Participantes", aoNavegar = {}, rolado = true)
        AmigoTopBar(
            titulo = "Editar nome",
            navegacao = AmigoNavegacao.Fechar,
            aoNavegar = {},
            acoes = {
                AmigoIconButton(icone = AmigoIcons.Delete, contentDescription = "Apagar", onClick = {})
            },
        )
    }
}

/** Item de lista: com líder e chip final, clicável com apoio, e desabilitado. */
@Composable
internal fun GaleriaDeItens() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2)) {
        AmigoListItem(
            titulo = "Ana Souza",
            apoio = "Toque para editar",
            lider = { AmigoIcon(AmigoIcons.Person, contentDescription = null) },
            final = { StatusChip("Pendente", AmigoIcons.HourglassEmpty, AmigoChipTom.Contorno) },
            aoClicar = {},
        )
        AmigoListItem(
            titulo = "Beto Lima",
            lider = { AmigoIcon(AmigoIcons.Person, contentDescription = null) },
            final = { StatusChip("Revelou", AmigoIcons.CheckCircle, AmigoChipTom.Sucesso) },
            aoClicar = {},
        )
        AmigoListItem(
            titulo = "Carla Souza",
            apoio = "Sorteio em andamento",
            lider = { AmigoIcon(AmigoIcons.Person, contentDescription = null) },
            aoClicar = {},
            habilitado = false,
        )
    }
}

/** Snackbar com a ação "Desfazer" (o texto nunca traz conteúdo do sorteio). */
@Composable
internal fun GaleriaDeSnackbar() {
    val estado = rememberAmigoSnackbarState()
    LaunchedEffect(estado) { estado.mostrar(mensagem = "Beto removido", rotuloDaAcao = "Desfazer") }
    AmigoSnackbarHost(estado = estado, modifier = Modifier.fillMaxWidth().heightIn(min = AlturaDoSnackbar))
}

private val AlturaDoSnackbar = 72.dp

/** Nota de privacidade: o texto é de cada tela. */
@Composable
internal fun GaleriaDePrivacidade() {
    PrivacyNote(texto = "Os nomes ficam só neste aparelho.")
}

/**
 * Campo de PIN (TASK-022): vazio, parcial, pronto, erro, "Mostrar", desabilitado com aviso e sem o botão "Mostrar"
 * (o do Rever). Os textos de apoio são só de amostra: o de cada tela é do chamador. Só dígitos de amostra.
 */
@Composable
internal fun GaleriaDePin() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4)) {
        PinDeAmostra("", PinApoio("4 números que só você sabe. Não dá para trocar depois."))
        PinDeAmostra("24", PinApoio("Faltam 2 números."))
        PinDeAmostra("2468", PinApoio("Pronto. O PIN passa a valer no primeiro toque na raspadinha."))
        PinDeAmostra(
            "1111",
            PinApoio("Esse PIN é fácil de adivinhar. Tente outro.", PinApoioTom.Erro),
            erro = true,
        )
        PinDeAmostra("2468", PinApoio("Pronto. O PIN passa a valer no primeiro toque na raspadinha."), mostrar = true)
        PinDeAmostra(
            "2468",
            PinApoio("Muitas tentativas. Tente de novo em 0:30.", PinApoioTom.Aviso, AmigoIcons.Lock),
            habilitado = false,
        )
        PinDeAmostra("24", PinApoio("O PIN que você criou na sua vez."), comBotao = false)
    }
}

@Suppress("LongParameterList") // TASK-022: amostra da galeria, cada parametro e um estado do campo.
@Composable
private fun PinDeAmostra(
    digitos: String,
    apoio: PinApoio,
    mostrar: Boolean = false,
    comBotao: Boolean = true,
    erro: Boolean = false,
    habilitado: Boolean = true,
) {
    val estado = remember { TextFieldState(digitos) }
    var mostrando by remember { mutableStateOf(mostrar) }
    PinField(
        estado = estado,
        rotulo = "PIN para rever, opcional",
        mostrar = mostrando,
        onMostrarChange = if (comBotao) ({ mostrando = it }) else null,
        erro = erro,
        habilitado = habilitado,
        apoio = apoio,
    )
}

@PreviewsDoSistema
@Composable
internal fun PreviewDeBarras() = PalcoDaGaleria { GaleriaDeBarras() }

@PreviewsDoSistema
@Composable
internal fun PreviewDeItens() = PalcoDaGaleria { GaleriaDeItens() }

@PreviewsDoSistema
@Composable
internal fun PreviewDeSnackbar() = PalcoDaGaleria { GaleriaDeSnackbar() }

@PreviewsDoSistema
@Composable
internal fun PreviewDePrivacidade() = PalcoDaGaleria { GaleriaDePrivacidade() }

@PreviewsDoSistema
@Composable
internal fun PreviewDePin() = PalcoDaGaleria { GaleriaDePin() }
