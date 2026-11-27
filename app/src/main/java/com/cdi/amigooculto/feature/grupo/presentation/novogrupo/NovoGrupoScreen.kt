package com.cdi.amigooculto.feature.grupo.presentation.novogrupo

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoDatePicker
import com.cdi.amigooculto.core.designsystem.componentes.AmigoDialog
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoPickerField
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextField
import com.cdi.amigooculto.core.designsystem.componentes.AmigoTextFieldDefaults
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.templates.TemplateOrla
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.ui.FormatosPtBr
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_LOCAL
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_NOME

/**
 * Liga o [NovoGrupoViewModel] à tela: abre o Grupo quando o formulário foi guardado ([aoSalvar], com o id do grupo) e
 * fecha a tela quando a saída está liberada ([aoFechar]), ou quando o grupo que se editava deixou de existir.
 */
@Composable
fun NovoGrupoRoute(
    viewModel: NovoGrupoViewModel,
    aoFechar: () -> Unit,
    aoSalvar: (grupoId: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.grupoSalvo) {
        estado.grupoSalvo?.let { grupoId ->
            aoSalvar(grupoId)
            viewModel.grupoAberto()
        }
    }
    LaunchedEffect(estado.naoEncontrado) { if (estado.naoEncontrado) aoFechar() }
    // Com algo escrito (ou mudado, ao editar) o Voltar do sistema pergunta antes (tabela "Voltar do sistema em cada
    // ponto"); sem nada, o padrão do Navigation fecha a tela, inclusive com a prévia do Voltar preditivo.
    BackHandler(enabled = estado.haAlgoParaDescartar) { viewModel.pedirSaida() }
    val acoes = NovoGrupoAcoes(
        aoMudarNome = viewModel::mudarNome,
        aoSairDoNome = viewModel::aoSairDoCampo,
        aoAbrirSeletorDeData = viewModel::abrirSeletorDeData,
        aoEscolherData = viewModel::escolherData,
        aoFecharSeletorDeData = viewModel::fecharSeletorDeData,
        aoTirarData = viewModel::tirarData,
        aoMudarLocal = viewModel::mudarLocal,
        aoMudarValor = viewModel::mudarValor,
        aoSairDoValor = viewModel::aoSairDoValor,
        aoSalvar = viewModel::salvar,
        aoFechar = { if (viewModel.pedirSaida()) aoFechar() },
        aoContinuarEditando = viewModel::continuarEditando,
        aoDescartar = aoFechar,
    )
    NovoGrupoScreen(estado = estado, acoes = acoes, modifier = modifier)
}

/**
 * Tela 2, "Novo grupo" e "Editar grupo" (template Orla): o campo Nome, o bloco "A troca" (Data, Local e Valor
 * sugerido, tudo opcional) e, no rodapé, o motivo e "Criar grupo" / "Salvar". Ao editar, o formulário vem preenchido e
 * "Salvar" espera uma mudança. Antes de o grupo editado chegar, nada é desenhado.
 */
@Composable
fun NovoGrupoScreen(estado: NovoGrupoUiState, acoes: NovoGrupoAcoes, modifier: Modifier = Modifier) {
    if (estado.carregando || estado.naoEncontrado) {
        Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    val focoDoNome = remember { FocusRequester() }
    val focoDoValor = remember { FocusRequester() }
    // O foco e o teclado entram no Nome ao criar; ao editar a pessoa escolhe o que mexer.
    LaunchedEffect(Unit) { if (!estado.editando) focoDoNome.requestFocus() }
    LaunchedEffect(estado.pedidosDeFocoNoValor) { if (estado.pedidosDeFocoNoValor > 0) focoDoValor.requestFocus() }
    TemplateOrla(
        titulo = stringResource(if (estado.editando) R.string.grupo_editar_grupo else R.string.grupo_novo_titulo),
        modifier = modifier,
        navegacao = AmigoNavegacao.Fechar,
        aoNavegar = acoes.aoFechar,
        rodape = { RodapeDoFormulario(estado, acoes.aoSalvar) },
        arranjo = Arrangement.spacedBy(AmigoTheme.spacing.s4),
    ) {
        CampoDoNome(estado, acoes, focoDoNome)
        BlocoDaTroca(estado, acoes, focoDoValor)
    }
    if (estado.seletorDeData) {
        AmigoDatePicker(
            dataInicial = estado.campos.data,
            aoConfirmar = acoes.aoEscolherData,
            aoCancelar = acoes.aoFecharSeletorDeData,
        )
    }
    if (estado.confirmarDescarte) {
        AmigoDialog(
            titulo = stringResource(
                if (estado.editando) R.string.grupo_descartar_mudancas_titulo else R.string.grupo_descartar_titulo,
            ),
            corpo = stringResource(
                if (estado.editando) R.string.grupo_descartar_mudancas_corpo else R.string.grupo_descartar_corpo,
            ),
            rotuloConfirmar = stringResource(R.string.grupo_descartar_confirmar),
            aoConfirmar = acoes.aoDescartar,
            rotuloCancelar = stringResource(R.string.grupo_descartar_continuar),
            aoCancelar = acoes.aoContinuarEditando,
            destrutivo = true,
        )
    }
}

/** Chama [aoSair] quando o campo perde o foco depois de ter tido (nunca na primeira composição). */
@Composable
private fun Modifier.aoPerderOFoco(aoSair: () -> Unit): Modifier {
    var jaTeveFoco by remember { mutableStateOf(false) }
    return onFocusChanged {
        if (it.isFocused) {
            jaTeveFoco = true
        } else if (jaTeveFoco) {
            aoSair()
        }
    }
}

@Composable
private fun CampoDoNome(estado: NovoGrupoUiState, acoes: NovoGrupoAcoes, foco: FocusRequester) {
    AmigoTextField(
        valor = estado.campos.nome,
        aoMudar = acoes.aoMudarNome,
        rotulo = stringResource(R.string.grupo_novo_rotulo),
        modifier = Modifier.focusRequester(foco).aoPerderOFoco(acoes.aoSairDoNome),
        apoio = stringResource(R.string.grupo_novo_apoio),
        erro = if (estado.erroDoNome) stringResource(R.string.grupo_novo_erro_vazio) else null,
        limite = TAMANHO_MAXIMO_DO_NOME,
        teclado = AmigoTextFieldDefaults.campoDeNome(ImeAction.Next),
    )
}

/** "A troca": o título, o apoio e os campos Data, Local e Valor sugerido (tela 2). */
@Composable
private fun BlocoDaTroca(estado: NovoGrupoUiState, acoes: NovoGrupoAcoes, focoDoValor: FocusRequester) {
    val focoDaTela = LocalFocusManager.current
    Column(
        modifier = Modifier.padding(top = AmigoTheme.spacing.s4),
        verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s1),
    ) {
        Text(
            text = stringResource(R.string.grupo_troca_titulo),
            modifier = Modifier.semantics { heading() },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleSmall,
        )
        Text(
            text = stringResource(R.string.grupo_troca_apoio),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
    CampoDaData(estado, acoes)
    AmigoTextField(
        valor = estado.campos.local,
        aoMudar = acoes.aoMudarLocal,
        rotulo = stringResource(R.string.grupo_local_rotulo),
        apoio = stringResource(R.string.grupo_local_apoio),
        limite = TAMANHO_MAXIMO_DO_LOCAL,
        teclado = AmigoTextFieldDefaults.campoDeLocal(ImeAction.Next),
    )
    AmigoTextField(
        valor = estado.campos.valor,
        aoMudar = acoes.aoMudarValor,
        rotulo = stringResource(R.string.grupo_valor_rotulo),
        modifier = Modifier.focusRequester(focoDoValor).aoPerderOFoco(acoes.aoSairDoValor),
        apoio = stringResource(R.string.grupo_valor_apoio),
        erro = if (estado.erroDoValor) stringResource(R.string.grupo_valor_erro) else null,
        teclado = AmigoTextFieldDefaults.campoDeValor(ImeAction.Done),
        // "Concluído" é o último campo: tira o foco (o teclado fecha e o valor é conferido, como ao sair do campo).
        acoesDoTeclado = KeyboardActions(onDone = { focoDaTela.clearFocus() }),
        prefixo = stringResource(R.string.grupo_valor_prefixo),
        descricaoDoRotulo = stringResource(R.string.grupo_valor_descricao),
    )
}

/** O campo "Data": só leitura, com `event` à direita; com data, o × a tira ("Tirar a data"). */
@Composable
private fun CampoDaData(estado: NovoGrupoUiState, acoes: NovoGrupoAcoes) {
    AmigoPickerField(
        valor = estado.campos.data?.let { FormatosPtBr.dataCurtaComAno(it) }.orEmpty(),
        rotulo = stringResource(R.string.grupo_data_rotulo),
        aoAbrir = acoes.aoAbrirSeletorDeData,
        descricaoDoAbrir = stringResource(R.string.grupo_data_escolher),
        apoio = stringResource(if (estado.dataPassou) R.string.grupo_data_passou else R.string.grupo_data_apoio),
        aoLimpar = acoes.aoTirarData,
        descricaoDoLimpar = stringResource(R.string.grupo_data_tirar),
    )
}

@Composable
private fun RodapeDoFormulario(estado: NovoGrupoUiState, aoSalvar: () -> Unit) {
    Column {
        if (estado.falhaAoSalvar) {
            InlineBanner(
                tom = AmigoBannerTom.Erro,
                texto = stringResource(R.string.grupo_novo_falha_ao_salvar),
                modifier = Modifier.padding(bottom = AmigoTheme.spacing.s3),
                acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_tentar_de_novo), aoSalvar),
                anunciar = true,
            )
        }
        val motivo = when (estado.motivoDoBotao) {
            MotivoDoBotao.SemMudanca -> R.string.grupo_editar_sem_mudanca
            else -> R.string.grupo_novo_motivo
        }
        AmigoButton(
            texto = stringResource(if (estado.editando) R.string.grupo_acao_salvar else R.string.grupo_novo_criar),
            onClick = aoSalvar,
            enabled = estado.podeSalvar || estado.salvando,
            motivoDesabilitado = stringResource(motivo),
            carregando = estado.salvando,
            rotuloCarregando = stringResource(R.string.grupo_novo_salvando),
        )
    }
}
