package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonSize
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSheet
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextField
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextFieldDefaults
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_NOME

/**
 * Tela 4, "Editar nome" (sheet sobre o Grupo): o campo vem com o nome atual e o teclado aberto, "Cancelar" e
 * "Salvar" (só habilita com mudança). Mesmas regras e erros do campo do Grupo (o próprio nome não conta como
 * repetido, o domínio decide); o `id` do participante não muda. Voltar e arrastar para baixo cancelam.
 */
@Composable
internal fun EditarNomeSheet(edicao: EdicaoDeNome, acoes: ParticipantesAcoes) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    AmigoSheet(aoFechar = acoes.aoCancelarEdicao) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = AmigoTheme.spacing.s5),
            verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s4),
        ) {
            Text(
                text = stringResource(R.string.grupo_editar_titulo),
                modifier = Modifier.semantics { heading() },
                color = MaterialTheme.colorScheme.onSurface,
                style = MaterialTheme.typography.headlineSmall,
            )
            if (edicao.falhaAoSalvar) {
                InlineBanner(
                    tom = AmigoBannerTom.Erro,
                    texto = stringResource(R.string.grupo_banner_falha_ao_salvar),
                    acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_tentar_de_novo), acoes.aoSalvarEdicao),
                    anunciar = true,
                )
            }
            AmigoTextField(
                valor = edicao.texto,
                aoMudar = acoes.aoMudarEdicao,
                rotulo = stringResource(R.string.grupo_campo_rotulo),
                modifier = Modifier.focusRequester(foco),
                erro = edicao.erro?.texto(),
                limite = TAMANHO_MAXIMO_DO_NOME,
                teclado = AmigoTextFieldDefaults.campoDeNome(ImeAction.Done),
                acoesDoTeclado = KeyboardActions(onDone = { acoes.aoSalvarEdicao() }),
                selecionarTudoNaEntrada = true,
            )
            AcoesDoSheet(edicao, acoes)
        }
    }
}

@Composable
private fun AcoesDoSheet(edicao: EdicaoDeNome, acoes: ParticipantesAcoes) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.End),
        verticalAlignment = Alignment.Bottom,
    ) {
        AmigoButton(
            texto = stringResource(R.string.grupo_acao_cancelar),
            onClick = acoes.aoCancelarEdicao,
            variante = AmigoButtonVariant.Texto,
            tamanho = AmigoButtonSize.M,
        )
        AmigoButton(
            texto = stringResource(R.string.grupo_acao_salvar),
            onClick = acoes.aoSalvarEdicao,
            // O motivo de "Salvar" desabilitado fica acima do botão; a largura intrínseca mínima prende a coluna à
            // largura do botão (o motivo quebra entre palavras) e as duas ações ficam juntas à direita (protótipo).
            modifier = Modifier.width(IntrinsicSize.Min),
            tamanho = AmigoButtonSize.M,
            enabled = edicao.mudou,
            motivoDesabilitado = stringResource(R.string.grupo_editar_sem_mudanca),
        )
    }
}
