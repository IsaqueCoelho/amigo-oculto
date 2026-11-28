package com.cdi.amigooculto.feature.grupo.presentation.inicio

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarHost
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.NeonSign
import com.cdi.amigooculto.core.designsystem.componentes.NeonSize
import com.cdi.amigooculto.core.designsystem.componentes.PrivacyNote
import com.cdi.amigooculto.core.designsystem.componentes.rememberAmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.templates.TemplateOrla
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Liga o [ListaGruposViewModel] à tela e mostra o snackbar "Família 2026 foi apagado." quando o Grupo acabou de apagar
 * um grupo e voltou para cá (sem "Desfazer": pares e PINs foram apagados de verdade, RN11).
 */
@Composable
fun ListaGruposRoute(viewModel: ListaGruposViewModel, acoes: ListaGruposAcoes, modifier: Modifier = Modifier) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = rememberAmigoSnackbarState()
    val recursos = LocalResources.current
    LaunchedEffect(estado.grupoApagado) {
        val nome = estado.grupoApagado ?: return@LaunchedEffect
        try {
            snackbar.mostrar(recursos.getString(R.string.grupo_apagado, nome))
        } finally {
            viewModel.avisoDeApagadoEncerrado()
        }
    }
    ListaGruposScreen(estado = estado, snackbar = snackbar, acoes = acoes, modifier = modifier)
}

/**
 * Tela 1, "Meus grupos". Enquanto o documento não chega a tela não desenha nada: o splash cobre, e nenhum quadro da
 * lista pisca antes da hora. Sem grupo é a primeira vez (Palco); com grupos, a lista de cartões (Orla) e "Novo grupo".
 */
@Composable
fun ListaGruposScreen(
    estado: ListaGruposUiState,
    snackbar: AmigoSnackbarState,
    acoes: ListaGruposAcoes,
    modifier: Modifier = Modifier,
) {
    when {
        estado.carregando -> Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))

        estado.grupos.isEmpty() -> PrimeiraVez(snackbar, acoes.aoCriarGrupo, modifier)

        else -> MeusGrupos(estado, snackbar, acoes, modifier)
    }
}

/**
 * Primeira vez, template Palco: o letreiro é a única luz; "Criar grupo" e a nota de privacidade ficam no calçadão. O
 * snackbar do grupo apagado também cabe aqui: apagar o último grupo leva a esta tela.
 */
@Composable
private fun PrimeiraVez(snackbar: AmigoSnackbarState, aoCriarGrupo: () -> Unit, modifier: Modifier) {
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
            Column {
                AmigoSnackbarHost(snackbar)
                AmigoButton(
                    texto = stringResource(R.string.grupo_inicio_criar),
                    onClick = aoCriarGrupo,
                    icone = AmigoIcons.Add,
                )
            }
            PrivacyNote(texto = stringResource(R.string.grupo_inicio_privacidade))
        },
    )
}

/** Com grupos, template Orla: os cartões, do mais recente ao mais antigo, e "Novo grupo" no rodapé. */
@Composable
private fun MeusGrupos(
    estado: ListaGruposUiState,
    snackbar: AmigoSnackbarState,
    acoes: ListaGruposAcoes,
    modifier: Modifier,
) {
    TemplateOrla(
        titulo = stringResource(R.string.grupo_inicio_titulo),
        modifier = modifier,
        rodape = {
            AmigoSnackbarHost(snackbar)
            AmigoButton(
                texto = stringResource(R.string.grupo_inicio_novo),
                onClick = acoes.aoCriarGrupo,
                icone = AmigoIcons.Add,
            )
        },
        arranjo = Arrangement.spacedBy(AmigoTheme.spacing.s3),
    ) {
        estado.grupos.forEachIndexed { indice, grupo ->
            key(grupo.id) {
                EntradaDoCartao(indice) { GrupoCard(grupo = grupo, aoClicar = { acoes.aoAbrirGrupo(grupo.id) }) }
            }
        }
    }
}
