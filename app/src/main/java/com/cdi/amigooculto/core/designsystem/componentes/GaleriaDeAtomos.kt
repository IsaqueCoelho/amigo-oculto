package com.cdi.amigooculto.core.designsystem.componentes

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Os quatro previews obrigatórios de cada componente (DS §5.4): claro, escuro, `fontScale = 2f` e largura 320 dp. */
@Preview(name = "claro", showBackground = true, widthDp = 360)
@Preview(
    name = "escuro",
    showBackground = true,
    widthDp = 360,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "fonte 2x 320dp", showBackground = true, widthDp = 320, fontScale = 2f)
internal annotation class PreviewsDoSistema

/**
 * Palco das galerias: tema Orla Neon e fundo `surface`, como uma tela. É o que as capturas Roborazzi e os previews
 * compartilham, para o design-reviewer ver exatamente o que o IDE mostra. Só nomes fictícios (Ana, Beto, Carla Souza).
 */
@Composable
internal fun PalcoDaGaleria(
    escuro: Boolean = isSystemInDarkTheme(),
    conteudo: @Composable ColumnScope.() -> Unit,
) {
    AmigoOcultoTheme(escuro = escuro) {
        Surface(color = MaterialTheme.colorScheme.surface) {
            Column(
                modifier = Modifier.padding(AmigoTheme.spacing.s4),
                verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4),
                content = conteudo,
            )
        }
    }
}

/** Botões: as quatro variantes, os dois tamanhos, ícone, desabilitado com motivo e carregando. */
@Composable
internal fun GaleriaDeBotoes() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3)) {
        AmigoButton(texto = "Sortear", onClick = {}, icone = AmigoIcons.Shuffle)
        AmigoButton(texto = "Adicionar Ana", onClick = {}, variante = AmigoButtonVariant.Secundario)
        FlowRow(horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2)) {
            AmigoButton(
                texto = "Cancelar",
                onClick = {},
                variante = AmigoButtonVariant.Texto,
                tamanho = AmigoButtonSize.M,
            )
            AmigoButton(
                texto = "Apagar grupo",
                onClick = {},
                variante = AmigoButtonVariant.Perigo,
                tamanho = AmigoButtonSize.M,
            )
            AmigoButton(texto = "Adicionar", onClick = {}, tamanho = AmigoButtonSize.M, icone = AmigoIcons.Add)
        }
        AmigoButton(
            texto = "Sortear",
            onClick = {},
            enabled = false,
            motivoDesabilitado = "Adicione ao menos 3 pessoas para sortear.",
        )
        AmigoButton(
            texto = "Sortear",
            onClick = {},
            carregando = true,
            rotuloCarregando = "Sorteando…",
        )
    }
}

/** Campo de texto: vazio, preenchido, contador, erro com texto mantido e desabilitado. */
@Composable
internal fun GaleriaDeCampos() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3)) {
        AmigoTextField(valor = "", aoMudar = {}, rotulo = "Nome do grupo")
        AmigoTextField(valor = "Ana Souza", aoMudar = {}, rotulo = "Nome", apoio = "Como aparece na lista.")
        AmigoTextField(
            valor = "Carla Souza e Beto Lima da Silva",
            aoMudar = {},
            rotulo = "Nome",
            limite = 40,
        )
        AmigoTextField(
            valor = "Ana",
            aoMudar = {},
            rotulo = "Nome",
            erro = "Já existe uma Ana neste grupo.",
        )
        AmigoTextField(valor = "Beto", aoMudar = {}, rotulo = "Nome", enabled = false)
    }
}

/** Chips: as variantes do §5.1 (Pendente, Revelou, Contagem, Montando, Sorteado, Concluído). */
@Composable
internal fun GaleriaDeChips() {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
    ) {
        StatusChip("Pendente", AmigoIcons.HourglassEmpty, AmigoChipTom.Contorno)
        StatusChip("Revelou", AmigoIcons.CheckCircle, AmigoChipTom.Sucesso)
        CountChip("7 pessoas")
        StatusChip("Montando", AmigoIcons.Edit, AmigoChipTom.Contorno)
        StatusChip("Sorteado", AmigoIcons.Shuffle, AmigoChipTom.Destaque)
        StatusChip("Concluído", AmigoIcons.Celebration, AmigoChipTom.Sucesso)
    }
}

/** Progresso: segmentado até 12, contínuo acima, e a contagem "N de M" com e sem conclusão. */
@Composable
internal fun GaleriaDeProgresso() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3)) {
        ProgressCount(feitos = 3, total = 8, rotulo = "3 de 8 revelaram", rotuloDeConclusao = "Todos revelaram")
        ProgressCount(feitos = 8, total = 8, rotulo = "8 de 8 revelaram", rotuloDeConclusao = "Todos revelaram")
        ProgressCount(feitos = 7, total = 20, rotulo = "7 de 20 revelaram", rotuloDeConclusao = "Todos revelaram")
        ProgressoBarra(feitos = 0, total = 5)
    }
}

@PreviewsDoSistema
@Composable
private fun PreviewDeBotoes() = PalcoDaGaleria { GaleriaDeBotoes() }

@PreviewsDoSistema
@Composable
private fun PreviewDeCampos() = PalcoDaGaleria { GaleriaDeCampos() }

@PreviewsDoSistema
@Composable
private fun PreviewDeChips() = PalcoDaGaleria { GaleriaDeChips() }

@PreviewsDoSistema
@Composable
private fun PreviewDeProgresso() = PalcoDaGaleria { GaleriaDeProgresso() }
