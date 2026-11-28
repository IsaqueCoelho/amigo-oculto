package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonSize
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.TrocaResumo
import com.cdi.amigooculto.core.designsystem.componentes.descricaoDaTroca
import com.cdi.amigooculto.core.ui.FormatosPtBr
import com.cdi.amigooculto.feature.grupo.domain.Troca

/**
 * A troca na tela Grupo (tela 3, itens 1–2 de Montando; também Sorteado e Concluído): com troca, o [TrocaResumo]
 * tocável com a data curta ("Sáb., 20 de dez.", o valor "R$ 50") que leva ao "Editar grupo"; sem troca, o botão Texto
 * "Combinar data, local e valor" que leva ao mesmo lugar. Nada daqui vai a log.
 */
@Composable
internal fun TrocaDoGrupo(troca: Troca?, aoEditar: () -> Unit) {
    if (troca == null) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            AmigoButton(
                texto = stringResource(R.string.grupo_troca_combinar),
                onClick = aoEditar,
                variante = AmigoButtonVariant.Texto,
                tamanho = AmigoButtonSize.M,
                icone = AmigoIcons.Event,
            )
        }
        return
    }
    val valor = troca.valorCentavos?.let { FormatosPtBr.valor(it) }
    TrocaResumo(
        data = troca.data?.let { FormatosPtBr.dataCurta(it) },
        local = troca.local,
        valor = valor,
        descricao = descricaoDaTroca(
            dataPorExtenso = troca.data?.let { FormatosPtBr.dataLongaParaFala(it) },
            local = troca.local,
            valor = valor,
            editavel = true,
        ),
        aoClicar = aoEditar,
    )
}
