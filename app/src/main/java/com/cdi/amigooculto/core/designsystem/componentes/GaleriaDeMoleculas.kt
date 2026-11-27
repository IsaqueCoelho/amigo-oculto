package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
    Column {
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
private val AlturaDoEstadoVazio = 560.dp

/** Nota de privacidade: o texto é de cada tela. */
@Composable
internal fun GaleriaDePrivacidade() {
    PrivacyNote(texto = "Os nomes ficam só neste aparelho.")
}

/** Estado vazio: completo (com arte e ação) e compacto (arte de 72 dp). */
@Composable
internal fun GaleriaDeEstadosVazios() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4)) {
        // A variante cheia ancora o conteúdo na altura que recebe: na galeria, uma altura de tela de celular pequena.
        Box(modifier = Modifier.height(AlturaDoEstadoVazio)) {
            EmptyState(
                arte = { AmigoArteDoVazio(it) },
                titulo = "Nenhum grupo ainda",
                corpo = "Crie um grupo para sortear o amigo oculto.",
                acao = { AmigoButton(texto = "Criar grupo", onClick = {}, tamanho = AmigoButtonSize.M) },
            )
        }
        EmptyState(
            arte = { AmigoArteDoVazio(it) },
            titulo = "Ninguém por aqui",
            corpo = "Adicione pelo menos 3 pessoas.",
            compacto = true,
        )
    }
}

/** Banner em linha: informação, aviso e erro, com e sem ação. */
@Composable
internal fun GaleriaDeBanners() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3)) {
        InlineBanner(tom = AmigoBannerTom.Info, texto = "Os nomes ficam só neste aparelho.")
        InlineBanner(tom = AmigoBannerTom.Aviso, texto = "Falta uma pessoa para sortear.")
        InlineBanner(
            tom = AmigoBannerTom.Erro,
            texto = "Não deu para sortear.",
            acao = AmigoBannerAcao(rotulo = "Tentar de novo", aoClicar = {}),
        )
    }
}

/** Diálogo comum e destrutivo (o objeto vai no título). */
@Composable
internal fun GaleriaDeDialogo(destrutivo: Boolean = true) {
    if (destrutivo) {
        AmigoDialog(
            titulo = "Apagar o grupo Família 2026?",
            corpo = "Os 7 nomes e o sorteio somem deste aparelho. Não dá para desfazer.",
            rotuloConfirmar = "Apagar grupo",
            aoConfirmar = {},
            rotuloCancelar = "Cancelar",
            aoCancelar = {},
            destrutivo = true,
        )
    } else {
        AmigoDialog(
            titulo = "Sortear agora?",
            corpo = "Ana, Beto e Carla Souza entram no sorteio.",
            rotuloConfirmar = "Sortear",
            aoConfirmar = {},
            rotuloCancelar = "Cancelar",
            aoCancelar = {},
        )
    }
}

/** Folha de baixo com um campo de nome. */
@Composable
internal fun GaleriaDeFolha() {
    AmigoSheet(aoFechar = {}) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AmigoTheme.spacing.s4),
            verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3),
        ) {
            Text(text = "Adicionar pessoa", style = MaterialTheme.typography.titleLarge)
            AmigoTextField(valor = "Carla Souza", aoMudar = {}, rotulo = "Nome", modifier = Modifier.fillMaxWidth())
            AmigoButton(texto = "Adicionar", onClick = {}, icone = AmigoIcons.Add)
        }
    }
}

@PreviewsDoSistema
@Composable
private fun PreviewDeBarras() = PalcoDaGaleria { GaleriaDeBarras() }

@PreviewsDoSistema
@Composable
private fun PreviewDeItens() = PalcoDaGaleria { GaleriaDeItens() }

@PreviewsDoSistema
@Composable
private fun PreviewDeSnackbar() = PalcoDaGaleria { GaleriaDeSnackbar() }

@PreviewsDoSistema
@Composable
private fun PreviewDePrivacidade() = PalcoDaGaleria { GaleriaDePrivacidade() }

@PreviewsDoSistema
@Composable
private fun PreviewDeEstadosVazios() = PalcoDaGaleria { GaleriaDeEstadosVazios() }

@PreviewsDoSistema
@Composable
private fun PreviewDeBanners() = PalcoDaGaleria { GaleriaDeBanners() }

@PreviewsDoSistema
@Composable
private fun PreviewDeDialogo() = PalcoDaGaleria { GaleriaDeDialogo() }

@PreviewsDoSistema
@Composable
private fun PreviewDeFolha() = PalcoDaGaleria { GaleriaDeFolha() }
