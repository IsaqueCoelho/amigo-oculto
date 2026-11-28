package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonSize
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoDialog
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner

/*
 * "Refazer o sorteio" na tela Grupo (TASK-019, tela 11 e tela 3): o diálogo destrutivo, o banner que avisa que o
 * sorteio foi desfeito e o Texto "Refazer sorteio" do bloco de status. Nenhum texto daqui fala de par, seed ou nome
 * sorteado.
 */

/**
 * "Refazer o sorteio de Família 2026?" (tela 11, destrutivo, ícone `warning`): o corpo muda por caso (já há revelações,
 * ninguém revelou, todos revelaram) e, com ao menos um PIN e alguma revelação, termina avisando que os PINs deixam de
 * valer. O foco inicial é o "Cancelar"; o Perigo "Refazer sorteio" confirma.
 */
@Composable
internal fun DialogoDeRefazer(estado: ParticipantesUiState, acoes: ParticipantesAcoes) {
    if (!estado.confirmarRefazer) return
    val corpo = when (estado.casoDoRefazer) {
        CasoDoRefazer.ComRevelacoes ->
            stringResource(R.string.grupo_refazer_corpo_com_revelacoes, estado.revelaram, estado.total)

        CasoDoRefazer.NinguemRevelou -> stringResource(R.string.grupo_refazer_corpo_ninguem)

        CasoDoRefazer.Concluido -> stringResource(R.string.grupo_refazer_corpo_concluido)
    }
    AmigoDialog(
        titulo = stringResource(R.string.grupo_refazer_titulo, estado.nomeDoGrupo),
        corpo = if (estado.avisarQueOsPinsSomem) "$corpo ${stringResource(R.string.grupo_refazer_pins)}" else corpo,
        rotuloConfirmar = stringResource(R.string.grupo_refazer_sorteio),
        aoConfirmar = acoes.aoConfirmarRefazer,
        rotuloCancelar = stringResource(R.string.grupo_acao_cancelar),
        aoCancelar = acoes.aoCancelarRefazer,
        destrutivo = true,
    )
}

/** O banner de evento "Sorteio desfeito…" no topo da montagem; "Entendi" o dispensa. Nunca é guardado. */
@Composable
internal fun BannerDoSorteioDesfeito(estado: ParticipantesUiState, acoes: ParticipantesAcoes) {
    if (!estado.mostrarSorteioDesfeito) return
    InlineBanner(
        tom = AmigoBannerTom.Info,
        texto = stringResource(R.string.grupo_sorteio_desfeito),
        acao = AmigoBannerAcao(stringResource(R.string.grupo_acao_entendi), acoes.aoDispensarSorteioDesfeito),
        anunciar = true,
    )
}

/** O Texto `restart_alt` "Refazer sorteio" do bloco de status (tela 3), ao lado do aviso de lista travada. */
@Composable
internal fun RefazerSorteioTexto(acoes: ParticipantesAcoes, modifier: Modifier = Modifier) {
    AmigoButton(
        texto = stringResource(R.string.grupo_refazer_sorteio),
        onClick = acoes.aoPedirRefazer,
        modifier = modifier,
        variante = AmigoButtonVariant.Texto,
        tamanho = AmigoButtonSize.M,
        icone = AmigoIcons.RestartAlt,
    )
}
