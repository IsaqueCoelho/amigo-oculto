package com.cdi.amigooculto.feature.grupo.presentation.novogrupo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoDialog
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextField
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextFieldDefaults
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.templates.TemplateOrla
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_NOME

/** Liga o [NovoGrupoViewModel] à tela: abre o Grupo criado e fecha a tela quando a saída está liberada. */
@Composable
fun NovoGrupoRoute(
    viewModel: NovoGrupoViewModel,
    aoFechar: () -> Unit,
    aoCriar: (grupoId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.grupoCriado) {
        estado.grupoCriado?.let { grupoId ->
            aoCriar(grupoId)
            viewModel.grupoAberto()
        }
    }
    // Com texto digitado o Voltar do sistema pergunta antes (tabela "Voltar do sistema em cada ponto"); sem texto, o
    // padrão do Navigation fecha a tela, inclusive com a prévia do Voltar preditivo.
    BackHandler(enabled = estado.temTexto) { viewModel.pedirSaida() }
    NovoGrupoScreen(
        estado = estado,
        modifier = modifier,
        aoMudarNome = viewModel::mudarNome,
        aoSairDoCampo = viewModel::aoSairDoCampo,
        aoCriar = viewModel::criar,
        aoFechar = { if (viewModel.pedirSaida()) aoFechar() },
        aoContinuarEditando = viewModel::continuarEditando,
        aoDescartar = aoFechar,
    )
}

/** Tela 2, "Novo grupo" (W1), template Orla: o campo Nome e, no rodapé, o motivo e "Criar grupo". */
@Suppress("LongParameterList") // TASK-013: tela Compose, um callback por ação da tela.
@Composable
fun NovoGrupoScreen(
    estado: NovoGrupoUiState,
    aoMudarNome: (String) -> Unit,
    aoSairDoCampo: () -> Unit,
    aoCriar: () -> Unit,
    aoFechar: () -> Unit,
    aoContinuarEditando: () -> Unit,
    aoDescartar: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val foco = remember { FocusRequester() }
    LaunchedEffect(Unit) { foco.requestFocus() }
    TemplateOrla(
        titulo = stringResource(R.string.grupo_novo_titulo),
        modifier = modifier,
        navegacao = AmigoNavegacao.Fechar,
        aoNavegar = aoFechar,
        rodape = { RodapeDoNovoGrupo(estado, aoCriar) },
    ) {
        CampoDoNome(estado, aoMudarNome, aoSairDoCampo, aoCriar, foco)
    }
    if (estado.confirmarDescarte) {
        AmigoDialog(
            titulo = stringResource(R.string.grupo_descartar_titulo),
            corpo = stringResource(R.string.grupo_descartar_corpo),
            rotuloConfirmar = stringResource(R.string.grupo_descartar_confirmar),
            aoConfirmar = aoDescartar,
            rotuloCancelar = stringResource(R.string.grupo_descartar_continuar),
            aoCancelar = aoContinuarEditando,
            destrutivo = true,
        )
    }
}

@Composable
private fun CampoDoNome(
    estado: NovoGrupoUiState,
    aoMudarNome: (String) -> Unit,
    aoSairDoCampo: () -> Unit,
    aoCriar: () -> Unit,
    foco: FocusRequester,
) {
    var jaTeveFoco by remember { mutableStateOf(false) }
    AmigoTextField(
        valor = estado.nome,
        aoMudar = aoMudarNome,
        rotulo = stringResource(R.string.grupo_novo_rotulo),
        modifier = Modifier
            .focusRequester(foco)
            .onFocusChanged {
                if (it.isFocused) {
                    jaTeveFoco = true
                } else if (jaTeveFoco) {
                    aoSairDoCampo()
                }
            },
        apoio = stringResource(R.string.grupo_novo_apoio),
        erro = if (estado.erroDoNome) stringResource(R.string.grupo_novo_erro_vazio) else null,
        limite = TAMANHO_MAXIMO_DO_NOME,
        teclado = AmigoTextFieldDefaults.campoDeNome(ImeAction.Done),
        acoesDoTeclado = KeyboardActions(onDone = { aoCriar() }),
    )
}

@Composable
private fun RodapeDoNovoGrupo(estado: NovoGrupoUiState, aoCriar: () -> Unit) {
    Column {
        if (estado.falhaAoSalvar) {
            InlineBanner(
                tom = AmigoBannerTom.Erro,
                texto = stringResource(R.string.grupo_novo_falha_ao_salvar),
                modifier = Modifier.padding(bottom = AmigoTheme.spacing.s3),
                acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_tentar_de_novo), aoCriar),
                anunciar = true,
            )
        }
        AmigoButton(
            texto = stringResource(R.string.grupo_novo_criar),
            onClick = aoCriar,
            enabled = estado.podeCriar || estado.salvando,
            motivoDesabilitado = stringResource(R.string.grupo_novo_motivo),
            carregando = estado.salvando,
            rotuloCarregando = stringResource(R.string.grupo_novo_salvando),
        )
    }
}
