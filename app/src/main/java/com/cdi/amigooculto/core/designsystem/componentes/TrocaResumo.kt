package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Medidas do resumo da troca (DESIGN.md → adições ao design system). */
object TrocaResumoDefaults {
    /** Tamanho dos ícones das linhas: 20 dp. */
    val TamanhoDoIcone: Dp = 20.dp
}

/**
 * Resumo da troca (organismo do design system, DESIGN.md → adições): até 3 linhas de ícone de 20 dp + `bodyMedium`
 * (`event` a [data], `location_on` o [local], `payments` o [valor]), container `surface-container-low`, raio `md`,
 * padding 12/16. Uma linha sem texto some; sem nenhuma, o resumo inteiro some.
 *
 * Genérico de propósito: recebe só texto **já formatado** (o formato pt-BR mora em `core/ui`) e não conhece a troca
 * do grupo, para a tela do Grupo e a do Fim usarem o mesmo desenho. Com [aoClicar] o resumo todo é o alvo (mínimo de
 * 48 dp, anel de foco, `chevron_right` no fim); sem ele é só leitura (o Fim). [descricao] é a frase que o leitor de
 * tela lê no lugar das linhas (ver [descricaoDaTroca]). Nenhum texto daqui vai a log.
 */
@Suppress("LongParameterList") // TASK-017: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun TrocaResumo(
    data: String?,
    local: String?,
    valor: String?,
    descricao: String,
    modifier: Modifier = Modifier,
    aoClicar: (() -> Unit)? = null,
) {
    if (data == null && local == null && valor == null) return
    val forma = MaterialTheme.shapes.medium
    val cor = MaterialTheme.colorScheme.surfaceContainerLow
    val moldura = modifier.fillMaxWidth().heightIn(min = AmigoTheme.layout.touchTarget)
    val conteudo: @Composable () -> Unit = {
        LinhasDaTroca(data, local, valor, descricao, comChevron = aoClicar != null)
    }
    if (aoClicar != null) {
        val interacao = remember { MutableInteractionSource() }
        Surface(
            onClick = aoClicar,
            modifier = moldura.anelDeFoco(interacao, AmigoTheme.radius.md),
            shape = forma,
            color = cor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            interactionSource = interacao,
            content = conteudo,
        )
    } else {
        Surface(
            modifier = moldura,
            shape = forma,
            color = cor,
            contentColor = MaterialTheme.colorScheme.onSurface,
            content = conteudo,
        )
    }
}

@Composable
private fun LinhasDaTroca(data: String?, local: String?, valor: String?, descricao: String, comChevron: Boolean) {
    val espacamento = AmigoTheme.spacing
    Row(
        modifier = Modifier
            .fillMaxWidth()
            // O leitor de tela lê a frase inteira, e não as linhas soltas; o pai clicável junta o resto.
            .clearAndSetSemantics { contentDescription = descricao }
            .padding(horizontal = espacamento.s4, vertical = espacamento.s3),
        horizontalArrangement = Arrangement.spacedBy(espacamento.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(espacamento.s2)) {
            data?.let { LinhaDaTroca(AmigoIcons.Event, it) }
            local?.let { LinhaDaTroca(AmigoIcons.LocationOn, it) }
            valor?.let { LinhaDaTroca(AmigoIcons.Payments, it) }
        }
        if (comChevron) {
            AmigoIcon(
                icone = AmigoIcons.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun LinhaDaTroca(@DrawableRes icone: Int, texto: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s3),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AmigoIcon(
            icone = icone,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            tamanho = TrocaResumoDefaults.TamanhoDoIcone,
        )
        Text(
            text = texto,
            modifier = Modifier.weight(1f),
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.bodyMedium,
        )
    }
}

/**
 * A frase que o leitor de tela lê para o [TrocaResumo]: "Troca: sábado, 20 de dezembro, Casa da vó, valor sugerido
 * R$ 50. Toque para editar." As partes que faltam não entram; [editavel] liga o "Toque para editar." do final.
 */
@Composable
fun descricaoDaTroca(dataPorExtenso: String?, local: String?, valor: String?, editavel: Boolean): String {
    val partes = listOfNotNull(
        dataPorExtenso,
        local,
        valor?.let { stringResource(R.string.ds_troca_valor_descricao, it) },
    )
    val frase = stringResource(R.string.ds_troca_descricao, partes.joinToString(", "))
    return if (editavel) "$frase ${stringResource(R.string.ds_troca_toque_para_editar)}" else frase
}
