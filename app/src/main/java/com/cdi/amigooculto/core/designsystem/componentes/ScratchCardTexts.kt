package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.ui.res.stringResource
import com.cdi.amigooculto.R

/**
 * Os textos da [ScratchCard] e do [ScratchCardRevealButton]: a copy é do chamador (DS §8), os padrões vêm de
 * `res/values/strings_destaque.xml`. Nenhum deles leva o conteúdo secreto.
 */
@Immutable
@Suppress("LongParameterList") // TASK-011: um campo por texto de copy da raspadinha.
class ScratchCardTexts(
    /** Descrição do cartão para o leitor de tela antes de revelar. */
    val description: String,
    /** Rótulo da ação personalizada e do clique do cartão. */
    val revealAction: String,
    /** Título da película em repouso. */
    val scratchHere: String,
    /** Apoio da película em repouso. */
    val useFinger: String,
    /** Título da película com o leitor de tela ligado. */
    val doubleTapToReveal: String,
    /** Título da película enquanto o chamador grava (`armed` e sem conteúdo). */
    val wait: String,
    /** Rótulo do botão "Revelar sem raspar". */
    val revealWithoutScratching: String,
)

/** Textos padrão em pt-BR; qualquer um pode ser trocado pelo chamador. */
@Suppress("LongParameterList") // TASK-011: um parametro por texto de copy, todos com padrao.
@Composable
fun scratchCardTexts(
    description: String = stringResource(R.string.ds_raspadinha_descricao),
    revealAction: String = stringResource(R.string.ds_raspadinha_acao_revelar),
    scratchHere: String = stringResource(R.string.ds_raspadinha_raspe_aqui),
    useFinger: String = stringResource(R.string.ds_raspadinha_use_o_dedo),
    doubleTapToReveal: String = stringResource(R.string.ds_raspadinha_toque_duas_vezes),
    wait: String = stringResource(R.string.ds_raspadinha_so_um_instante),
    revealWithoutScratching: String = stringResource(R.string.ds_raspadinha_revelar_sem_raspar),
): ScratchCardTexts = ScratchCardTexts(
    description = description,
    revealAction = revealAction,
    scratchHere = scratchHere,
    useFinger = useFinger,
    doubleTapToReveal = doubleTapToReveal,
    wait = wait,
    revealWithoutScratching = revealWithoutScratching,
)
