package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
