package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

private val AlturaDoEstadoVazio = 560.dp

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
internal fun PreviewDeEstadosVazios() = PalcoDaGaleria { GaleriaDeEstadosVazios() }

@PreviewsDoSistema
@Composable
internal fun PreviewDeBanners() = PalcoDaGaleria { GaleriaDeBanners() }

@PreviewsDoSistema
@Composable
internal fun PreviewDeDialogo() = PalcoDaGaleria { GaleriaDeDialogo() }

@PreviewsDoSistema
@Composable
internal fun PreviewDeFolha() = PalcoDaGaleria { GaleriaDeFolha() }
