package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.text.style.TextOverflow
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoChipTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.CountChip
import com.cdi.amigooculto.core.designsystem.componentes.ProgressCount
import com.cdi.amigooculto.core.designsystem.componentes.StatusChip
import com.cdi.amigooculto.core.designsystem.componentes.anelDeFoco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.ui.FormatosPtBr
import com.cdi.amigooculto.feature.grupo.presentation.textoDePessoas
import com.cdi.amigooculto.feature.grupo.presentation.textoDoProgresso

/**
 * Cartão do grupo (DS §5.3, feature `grupo`): `surface-container`, raio `lg`, padding 20, borda de 1 dp só no claro,
 * faixa da orla no topo, nome em `headlineSmall` (até 2 linhas), chips de contagem e status e, com o grupo sorteado,
 * o `ProgressCount` e, se combinada, a linha da troca (data e local). É um alvo só, com a descrição "Família 2026, 7
 * pessoas, sorteado, 2 de 7 revelaram, troca sábado 20 de dezembro". Não mostra
 * par nenhum, em nenhum estado.
 */
@Composable
internal fun GrupoCard(grupo: GrupoResumo, aoClicar: () -> Unit, modifier: Modifier = Modifier) {
    val interacao = remember { MutableInteractionSource() }
    val c = AmigoTheme.componentColors
    val descricao = descricaoDoCartao(grupo)
    Surface(
        onClick = aoClicar,
        modifier = modifier.fillMaxWidth().anelDeFoco(interacao, AmigoTheme.radius.lg),
        shape = MaterialTheme.shapes.large,
        color = c.cardGrupoContainer,
        border = if (AmigoTheme.escuro) null else BorderStroke(GrupoCardDefaults.EspessuraDaBorda, c.cardGrupoBorder),
        shadowElevation = AmigoTheme.elevation.sombra(GrupoCardDefaults.NIVEL_DE_ELEVACAO),
        interactionSource = interacao,
    ) {
        Column(modifier = Modifier.clearAndSetSemantics { contentDescription = descricao }) {
            FaixaDaOrla()
            Column(
                modifier = Modifier.padding(AmigoTheme.spacing.s5),
                verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3),
            ) {
                Text(
                    text = grupo.nome,
                    color = c.cardGrupoTitle,
                    maxLines = GrupoCardDefaults.LINHAS_DO_NOME,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.headlineSmall,
                )
                LinhaDeChips(grupo)
                if (grupo.situacao == SituacaoDoCartao.Sorteado) {
                    ProgressCount(
                        feitos = grupo.revelaram,
                        total = grupo.pessoas,
                        rotulo = textoDoProgresso(grupo.revelaram, grupo.pessoas),
                        rotuloDeConclusao = stringResource(R.string.grupo_todos_revelaram),
                    )
                }
                textoDaTroca(grupo)?.let { linha ->
                    Text(
                        text = linha,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = GrupoCardDefaults.LINHAS_DA_TROCA,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.bodySmall,
                    )
                }
            }
        }
    }
}

/** A linha da troca do cartão, "Sáb., 20 de dez. · Casa da vó": só o que foi combinado; o valor fica no Grupo. */
private fun textoDaTroca(grupo: GrupoResumo): String? =
    listOfNotNull(grupo.dataDaTroca?.let { FormatosPtBr.dataCurta(it) }, grupo.localDaTroca)
        .takeIf { it.isNotEmpty() }
        ?.joinToString(SEPARADOR_DA_TROCA)

private const val SEPARADOR_DA_TROCA = " · "

@Composable
private fun FaixaDaOrla() {
    val esquema = MaterialTheme.colorScheme
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(GrupoCardDefaults.AlturaDaFaixa)
            .background(Brush.horizontalGradient(listOf(esquema.primary, esquema.secondary, esquema.tertiary))),
    )
}

@Composable
private fun LinhaDeChips(grupo: GrupoResumo) {
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        modifier = Modifier.fillMaxWidth(),
    ) {
        CountChip(texto = textoDePessoas(grupo.pessoas))
        when (grupo.situacao) {
            SituacaoDoCartao.Montando ->
                StatusChip(stringResource(R.string.grupo_status_montando), AmigoIcons.Edit, AmigoChipTom.Contorno)

            SituacaoDoCartao.Sorteado ->
                StatusChip(stringResource(R.string.grupo_status_sorteado), AmigoIcons.Shuffle, AmigoChipTom.Destaque)

            SituacaoDoCartao.Concluido ->
                StatusChip(
                    stringResource(R.string.grupo_status_concluido),
                    AmigoIcons.Celebration,
                    AmigoChipTom.Sucesso,
                )
        }
    }
}

@Composable
private fun descricaoDoCartao(grupo: GrupoResumo): String {
    val partes = mutableListOf(grupo.nome, textoDePessoas(grupo.pessoas))
    when (grupo.situacao) {
        SituacaoDoCartao.Montando -> partes += stringResource(R.string.grupo_status_montando).lowercase()

        SituacaoDoCartao.Sorteado -> {
            partes += stringResource(R.string.grupo_status_sorteado).lowercase()
            partes += textoDoProgresso(grupo.revelaram, grupo.pessoas)
        }

        SituacaoDoCartao.Concluido -> partes += stringResource(R.string.grupo_status_concluido).lowercase()
    }
    // A spec lê a data sem a vírgula do dia da semana: "troca sábado 20 de dezembro".
    val troca = listOfNotNull(
        grupo.dataDaTroca?.let { FormatosPtBr.dataLongaParaFala(it).replace(",", "") },
        grupo.localDaTroca,
    )
    if (troca.isNotEmpty()) partes += stringResource(R.string.grupo_cartao_troca, troca.joinToString(", "))
    return partes.joinToString(", ")
}
