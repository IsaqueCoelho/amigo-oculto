package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoDialog
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.componentes.NeonSign
import com.cdi.amigooculto.core.designsystem.componentes.NeonSize
import com.cdi.amigooculto.core.designsystem.componentes.PrivacyNote
import com.cdi.amigooculto.core.designsystem.templates.TemplateOrla
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** O que "Meus grupos" faz para fora dela: o grafo e o `AppNavHost` traduzem cada um em rota. */
class InicioAcoes(
    val aoAbrirGrupo: (grupoId: String) -> Unit,
    val aoAbrirPassagem: (grupoId: String) -> Unit,
    val aoCriarGrupo: () -> Unit,
    val aoResolverAbertura: () -> Unit,
)

/**
 * Liga o [InicioViewModel] à tela: leva à etapa decidida na abertura (S9), abre o Novo grupo depois de "Começar outro
 * grupo" e avisa que a abertura foi resolvida (o splash sai).
 */
@Composable
fun InicioRoute(viewModel: InicioViewModel, acoes: InicioAcoes, modifier: Modifier = Modifier) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    LaunchedEffect(estado.abrir) {
        when (val abertura = estado.abrir) {
            is AberturaDoApp.Grupo -> acoes.aoAbrirGrupo(abertura.grupoId)

            is AberturaDoApp.Passagem -> {
                acoes.aoAbrirGrupo(abertura.grupoId)
                acoes.aoAbrirPassagem(abertura.grupoId)
            }

            null -> Unit
        }
        if (estado.abrir != null) viewModel.aberturaConsumida()
    }
    LaunchedEffect(estado.novoGrupo) {
        if (estado.novoGrupo) {
            acoes.aoCriarGrupo()
            viewModel.novoGrupoAberto()
        }
    }
    LaunchedEffect(estado.carregando) { if (!estado.carregando) acoes.aoResolverAbertura() }
    InicioScreen(
        estado = estado,
        modifier = modifier,
        aoCriarGrupo = acoes.aoCriarGrupo,
        aoAbrirGrupo = acoes.aoAbrirGrupo,
        aoPedirComecarOutro = viewModel::pedirComecarOutro,
        aoCancelarComecarOutro = viewModel::cancelarComecarOutro,
        aoConfirmarComecarOutro = viewModel::confirmarComecarOutro,
    )
}

/**
 * Tela 1, "Meus grupos". Enquanto a decisão da abertura não chega (ou há uma etapa a abrir) a tela não desenha nada: o
 * splash cobre, e nenhum quadro de "Meus grupos" pisca antes de o app ir ao grupo em andamento.
 */
@Suppress("LongParameterList") // TASK-013: tela Compose, um callback por ação da tela.
@Composable
fun InicioScreen(
    estado: InicioUiState,
    aoCriarGrupo: () -> Unit,
    aoAbrirGrupo: (grupoId: String) -> Unit,
    aoPedirComecarOutro: () -> Unit,
    aoCancelarComecarOutro: () -> Unit,
    aoConfirmarComecarOutro: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when {
        estado.carregando || estado.abrir != null ->
            Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))

        estado.grupos.isEmpty() -> PrimeiraVez(aoCriarGrupo, modifier)

        else -> MeusGrupos(estado, aoAbrirGrupo, aoPedirComecarOutro, modifier)
    }
    val alvo = estado.grupos.firstOrNull()
    if (estado.confirmarComecarOutro && alvo != null) {
        AmigoDialog(
            titulo = stringResource(R.string.grupo_outro_titulo),
            corpo = stringResource(R.string.grupo_outro_corpo, alvo.nome),
            rotuloConfirmar = stringResource(R.string.grupo_outro_confirmar),
            aoConfirmar = aoConfirmarComecarOutro,
            rotuloCancelar = stringResource(R.string.grupo_acao_cancelar),
            aoCancelar = aoCancelarComecarOutro,
            destrutivo = true,
        )
    }
}

/** Primeira vez, template Palco: o letreiro é a única luz; "Criar grupo" e a nota de privacidade ficam no calçadão. */
@Composable
private fun PrimeiraVez(aoCriarGrupo: () -> Unit, modifier: Modifier) {
    TemplatePalco(
        modifier = modifier,
        corpo = {
            NeonSign(text = stringResource(R.string.grupo_inicio_letreiro), size = NeonSize.Large)
            Text(
                text = stringResource(R.string.grupo_inicio_apoio),
                color = AmigoTheme.colors.onSky,
                textAlign = TextAlign.Center,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        acoes = {
            AmigoButton(
                texto = stringResource(R.string.grupo_inicio_criar),
                onClick = aoCriarGrupo,
                icone = AmigoIcons.Add,
            )
            PrivacyNote(texto = stringResource(R.string.grupo_inicio_privacidade))
        },
    )
}

/** Com grupo, template Orla: os cartões (no W1, no máximo um) e "Começar outro grupo" no rodapé. */
@Composable
private fun MeusGrupos(
    estado: InicioUiState,
    aoAbrirGrupo: (grupoId: String) -> Unit,
    aoPedirComecarOutro: () -> Unit,
    modifier: Modifier,
) {
    TemplateOrla(
        titulo = stringResource(R.string.grupo_inicio_titulo),
        modifier = modifier,
        rodape = {
            AmigoButton(
                texto = stringResource(R.string.grupo_inicio_comecar_outro),
                onClick = aoPedirComecarOutro,
                variante = AmigoButtonVariant.Secundario,
            )
        },
        arranjo = Arrangement.spacedBy(AmigoTheme.spacing.s3),
    ) {
        if (estado.falhaAoApagar) {
            InlineBanner(
                tom = AmigoBannerTom.Erro,
                texto = stringResource(R.string.grupo_novo_falha_ao_salvar),
                acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_tentar_de_novo), aoPedirComecarOutro),
                anunciar = true,
            )
        }
        estado.grupos.forEach { grupo -> GrupoCard(grupo = grupo, aoClicar = { aoAbrirGrupo(grupo.id) }) }
    }
}
