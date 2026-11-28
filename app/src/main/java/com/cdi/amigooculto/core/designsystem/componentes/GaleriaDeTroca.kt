package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.ui.FormatosPtBr
import java.time.LocalDate

/** Os valores de exemplo das galerias, em centavos: R$ 49,90 e R$ 1.200. */
private const val VALOR_DE_EXEMPLO = 4_990L
private const val VALOR_ALTO_DE_EXEMPLO = 120_000L

/** O sábado de exemplo das galerias: 20 de dezembro de 2025. */
private val SABADO_DA_TROCA: LocalDate = LocalDate.of(2025, 12, 20)

/** Resumo da troca: completo e tocável (Grupo), só com o local, e completo de leitura (Fim, data por extenso). */
@Composable
internal fun GaleriaDeTroca() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3)) {
        TrocaResumo(
            data = FormatosPtBr.dataCurta(SABADO_DA_TROCA),
            local = "Casa da vó",
            valor = FormatosPtBr.valor(VALOR_DE_EXEMPLO),
            descricao = descricaoDaTroca(
                FormatosPtBr.dataLongaParaFala(SABADO_DA_TROCA),
                "Casa da vó",
                FormatosPtBr.valor(VALOR_DE_EXEMPLO),
                editavel = true,
            ),
            aoClicar = {},
        )
        TrocaResumo(
            data = null,
            local = "Salão de festas do prédio, bloco B, ao lado da piscina",
            valor = null,
            descricao = descricaoDaTroca(null, "Salão de festas do prédio, bloco B, ao lado da piscina", null, true),
            aoClicar = {},
        )
        TrocaResumo(
            data = FormatosPtBr.dataLonga(SABADO_DA_TROCA),
            local = "Casa da vó",
            valor = FormatosPtBr.valor(VALOR_ALTO_DE_EXEMPLO),
            descricao = descricaoDaTroca(
                FormatosPtBr.dataLongaParaFala(SABADO_DA_TROCA),
                "Casa da vó",
                FormatosPtBr.valor(VALOR_ALTO_DE_EXEMPLO),
                editavel = false,
            ),
        )
    }
}

/** Uma app bar com o ⋮ e os três itens do Grupo: o destrutivo em `error`. */
@Composable
internal fun GaleriaDoMenuDeOpcoes() {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(text = "Família 2026", style = MaterialTheme.typography.titleLarge)
        OverflowMenu(
            itens = listOf(
                ItemDoMenu("Editar grupo", AmigoIcons.Edit, aoClicar = {}),
                ItemDoMenu("Refazer sorteio", AmigoIcons.RestartAlt, aoClicar = {}),
                ItemDoMenu("Apagar grupo", AmigoIcons.Delete, aoClicar = {}, destrutivo = true),
            ),
        )
    }
}

/** Os campos do formulário da troca: Data (vazio e escolhida), Local e Valor com o prefixo "R$" (vazio e com erro). */
@Composable
internal fun GaleriaDeCamposDaTroca() {
    Column(verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4)) {
        AmigoPickerField(
            valor = "",
            rotulo = "Data",
            aoAbrir = {},
            descricaoDoAbrir = "Escolher a data",
            apoio = "Toque para escolher",
        )
        AmigoPickerField(
            valor = FormatosPtBr.dataCurtaComAno(SABADO_DA_TROCA),
            rotulo = "Data",
            aoAbrir = {},
            descricaoDoAbrir = "Escolher a data",
            apoio = "Essa data já passou.",
            aoLimpar = {},
            descricaoDoLimpar = "Tirar a data",
        )
        AmigoTextField(
            valor = "Salão de festas do prédio, bloco B, ao lado da piscina",
            aoMudar = {},
            rotulo = "Local",
            apoio = "Ex.: casa da vó",
            limite = 60,
            teclado = AmigoTextFieldDefaults.campoDeLocal(),
        )
        AmigoTextField(
            valor = "49,90",
            aoMudar = {},
            rotulo = "Valor sugerido",
            apoio = "Por presente",
            teclado = AmigoTextFieldDefaults.campoDeValor(),
            prefixo = "R$",
            descricaoDoRotulo = "Valor sugerido, em reais",
        )
        AmigoTextField(
            valor = "80,999",
            aoMudar = {},
            rotulo = "Valor sugerido",
            erro = "Use só números, como 50 ou 49,90.",
            teclado = AmigoTextFieldDefaults.campoDeValor(),
            prefixo = "R$",
            descricaoDoRotulo = "Valor sugerido, em reais",
        )
    }
}

/** O seletor de data aberto no sábado de exemplo. */
@Composable
internal fun GaleriaDoSeletorDeData() {
    AmigoDatePicker(dataInicial = SABADO_DA_TROCA, aoConfirmar = {}, aoCancelar = {})
}

@PreviewsDoSistema
@Composable
internal fun PreviewDeTroca() = PalcoDaGaleria { GaleriaDeTroca() }

@PreviewsDoSistema
@Composable
internal fun PreviewDoMenuDeOpcoes() = PalcoDaGaleria { GaleriaDoMenuDeOpcoes() }

@PreviewsDoSistema
@Composable
internal fun PreviewDeCamposDaTroca() = PalcoDaGaleria { GaleriaDeCamposDaTroca() }

@PreviewsDoSistema
@Composable
internal fun PreviewDoSeletorDeData() = PalcoDaGaleria { GaleriaDoSeletorDeData() }
