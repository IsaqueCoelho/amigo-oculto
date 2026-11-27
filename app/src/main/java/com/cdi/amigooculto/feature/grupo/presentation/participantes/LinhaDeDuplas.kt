package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoListItem
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.grupo.presentation.apoioDasDuplas
import com.cdi.amigooculto.feature.grupo.presentation.plural

/**
 * A linha "Quem não se tira" do Grupo (tela 3, item 7): líder `block`, o resumo das duplas no apoio e `chevron_right`,
 * e o item todo leva à tela 5. Com as duplas travando o sorteio o líder vira `warning` na cor `warning` e o apoio diz
 * "Do jeito que está, não dá para sortear". Depois do sorteio (D9 = A) a linha continua tocável e a tela 5 abre só
 * leitura: quem decide isso é a `Situacao` do grupo, nunca esta linha. Só tem nomes de quem está proibido de se tirar.
 */
@Composable
internal fun LinhaDeDuplas(estado: ParticipantesUiState, aoAbrir: () -> Unit, modifier: Modifier = Modifier) {
    val travam = estado.restricoesTravam
    AmigoListItem(
        titulo = stringResource(R.string.grupo_restricoes_titulo),
        modifier = modifier,
        apoio = if (travam) {
            stringResource(R.string.grupo_duplas_travam)
        } else {
            LocalResources.current.apoioDasDuplas(estado.duplas)
        },
        lider = {
            if (travam) {
                AmigoIcon(AmigoIcons.Warning, contentDescription = null, tint = AmigoTheme.colors.warning)
            } else {
                AmigoIcon(AmigoIcons.Block, contentDescription = null)
            }
        },
        final = { AmigoIcon(AmigoIcons.ChevronRight, contentDescription = null) },
        aoClicar = aoAbrir,
    )
}

/**
 * Por que "Sortear" está desabilitado: com as duplas travando o sorteio, "As restrições travam o sorteio. Ajuste em
 * Quem não se tira."; senão quantas pessoas faltam ("Faltam 2 pessoas para sortear."). As duas não se somam: o
 * domínio só verifica as duplas com pessoas suficientes.
 */
@Composable
internal fun motivoDoSortearDesabilitado(estado: ParticipantesUiState): String = if (estado.restricoesTravam) {
    stringResource(R.string.grupo_sortear_motivo_restricoes)
} else {
    LocalResources.current.plural(R.plurals.grupo_faltam_para_sortear, estado.faltam, estado.faltam)
}
