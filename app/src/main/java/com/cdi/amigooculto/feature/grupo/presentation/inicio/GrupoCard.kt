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
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoChipTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.CountChip
import com.cdi.amigooculto.core.designsystem.componentes.ProgressCount
import com.cdi.amigooculto.core.designsystem.componentes.StatusChip
import com.cdi.amigooculto.core.designsystem.componentes.anelDeFoco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.grupo.presentation.textoDePessoas

/** Medidas do cartão do grupo (DS §5.3) que o tema não nomeia. */
internal object GrupoCardDefaults {
    /** A faixa da orla no topo do cartão: 4 dp de degradê `primary → secondary → tertiary`, decorativa. */
    val AlturaDaFaixa = 4.dp

    /** Borda de 1 dp `outline-variant`, só no tema claro. */
    val EspessuraDaBorda = 1.dp

    /** Nível 2 do §4.5: sombra só no claro; no escuro o tom `surface-container` já separa. */
    const val NIVEL_DE_ELEVACAO = 2

    const val LINHAS_DO_NOME = 2
}

/**
 * Cartão do grupo (DS §5.3, feature `grupo`): `surface-container`, raio `lg`, padding 20, borda de 1 dp só no claro,
 * faixa da orla no topo, nome em `headlineSmall` (até 2 linhas), chips de contagem e status e, com o grupo sorteado,
 * o `ProgressCount`. É um alvo só, com a descrição "Família 2026, 7 pessoas, sorteado, 2 de 6 revelaram". Não mostra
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
                        rotulo = stringResource(R.string.grupo_progresso, grupo.revelaram, grupo.pessoas),
                        rotuloDeConclusao = stringResource(R.string.grupo_todos_revelaram),
                    )
                }
            }
        }
    }
}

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
            partes += stringResource(R.string.grupo_progresso, grupo.revelaram, grupo.pessoas)
        }

        SituacaoDoCartao.Concluido -> partes += stringResource(R.string.grupo_status_concluido).lowercase()
    }
    return partes.joinToString(", ")
}
