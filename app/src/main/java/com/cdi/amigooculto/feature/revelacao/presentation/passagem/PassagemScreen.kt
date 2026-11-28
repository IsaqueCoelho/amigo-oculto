package com.cdi.amigooculto.feature.revelacao.presentation.passagem

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerAcao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoChipTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoListItem
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarHost
import com.cdi.amigooculto.core.designsystem.componentes.AmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.componentes.NeonSign
import com.cdi.amigooculto.core.designsystem.componentes.NeonSize
import com.cdi.amigooculto.core.designsystem.componentes.ProgressCount
import com.cdi.amigooculto.core.designsystem.componentes.StatusChip
import com.cdi.amigooculto.core.designsystem.componentes.animarPosicao
import com.cdi.amigooculto.core.designsystem.componentes.rememberAmigoSnackbarState
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalcoLista
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.feature.revelacao.domain.AvisoDeInterrupcao
import com.cdi.amigooculto.feature.revelacao.domain.Passagem
import com.cdi.amigooculto.feature.revelacao.domain.PessoaDaPassagem
import com.cdi.amigooculto.feature.revelacao.presentation.textoDoProgresso
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.filterNotNull

/** Quanto a Passagem espera, ao voltar de uma vez, para o nome descer para "Já revelaram" (tela 7, *Movimento*). */
private const val ATRASO_DA_VOLTA_MS = 260L

/**
 * Liga o [PassagemViewModel] à tela: abre o Fim quando N = M, volta ao Grupo se não há passagem e mostra o snackbar
 * "Carla já revelou." uma vez. Ao voltar de uma revelação a lista começa como estava e passa para a atual depois de uma
 * pausa curta, para o nome descer e a barra avançar à vista.
 */
@Suppress("LongParameterList") // TASK-023: uma saída por destino da Passagem e o recado dos PINs.
@Composable
fun PassagemRoute(
    viewModel: PassagemViewModel,
    aoVoltar: () -> Unit,
    aoEscolher: (participanteId: String) -> Unit,
    aoAbrirFim: () -> Unit,
    aoRever: (participanteId: String) -> Unit,
    modifier: Modifier = Modifier,
    pinsPerderamOValor: Boolean = false,
    aoMostrarOAvisoDosPins: () -> Unit = {},
) {
    val estado by viewModel.estado.collectAsStateWithLifecycle()
    val snackbar = rememberAmigoSnackbarState()
    val recursos = LocalResources.current
    val reduzido = AmigoTheme.motion.reduceMotion
    LaunchedEffect(estado.destino) {
        when (estado.destino) {
            DestinoDaPassagem.Fim -> aoAbrirFim()
            DestinoDaPassagem.Grupo -> aoVoltar()
            null -> Unit
        }
    }
    LaunchedEffect(viewModel) {
        snapshotFlow { estado.recado }.filterNotNull().collect { recado ->
            // Consome antes de mostrar: girar a tela no meio do snackbar não o repete.
            viewModel.recadoMostrado(recado.serial)
            snackbar.mostrar(recursos.getString(R.string.revelacao_snackbar_ja_revelou, recado.nome))
        }
    }
    // Voltando de um Rever de rota velha: "Os PINs deixaram de valer com o novo sorteio." (um recado só, sem PIN).
    val recadoDosPins by rememberUpdatedState(pinsPerderamOValor)
    val consumirORecado by rememberUpdatedState(aoMostrarOAvisoDosPins)
    LaunchedEffect(viewModel) {
        snapshotFlow { recadoDosPins }.filter { it }.collect {
            // Consome antes de mostrar: o recado não se repete e consumir não cancela o snackbar.
            consumirORecado()
            snackbar.mostrar(recursos.getString(R.string.rever_pins_perdidos))
        }
    }
    var exibida by remember { mutableStateOf(viewModel.passagemExibida ?: estado.passagem) }
    var primeiraExibicao by remember { mutableStateOf(true) }
    LaunchedEffect(estado.passagem) {
        val atual = estado.passagem ?: return@LaunchedEffect
        val voltandoDeUmaVez = primeiraExibicao && exibida != null && exibida != atual
        primeiraExibicao = false
        if (voltandoDeUmaVez && !reduzido) delay(ATRASO_DA_VOLTA_MS)
        exibida = atual
        viewModel.passagemMostrada(atual)
    }
    val acoes = PassagemAcoes(
        aoVoltar = aoVoltar,
        aoEscolher = aoEscolher,
        aoDispensarAviso = viewModel::dispensarAviso,
        aoAcenderLetreiro = viewModel::letreiroAceso,
        aoRever = aoRever,
    )
    PassagemScreen(
        passagem = exibida.takeUnless { estado.destino == DestinoDaPassagem.Grupo },
        acenderLetreiro = estado.acenderLetreiro,
        snackbar = snackbar,
        acoes = acoes,
        modifier = modifier,
    )
}

/**
 * Tela 7, "Quem revela agora?" (template Palco + lista): cabeçalho de céu com o letreiro, "N de M revelaram", quem
 * ainda não revelou (tocável), "Já revelaram" (não tocável) e a nota de quem não veio. Nada aqui diz quem tirou quem.
 * Antes de a [passagem] chegar, nada é desenhado.
 */
@Composable
fun PassagemScreen(
    passagem: Passagem?,
    acenderLetreiro: Boolean,
    snackbar: AmigoSnackbarState,
    acoes: PassagemAcoes,
    modifier: Modifier = Modifier,
) {
    if (passagem == null) {
        Box(modifier = modifier.fillMaxSize().background(MaterialTheme.colorScheme.surface))
        return
    }
    // Lido uma vez, na 1ª composição com a passagem: o letreiro acende só na primeira entrada.
    val animarLetreiro = remember { acenderLetreiro }
    LaunchedEffect(Unit) { if (animarLetreiro) acoes.aoAcenderLetreiro() }
    Box(modifier = modifier.fillMaxSize()) {
        TemplatePalcoLista(
            navegacao = AmigoNavegacao.Fechar,
            aoNavegar = acoes.aoVoltar,
            descricaoDaNavegacao = stringResource(R.string.revelacao_passagem_voltar),
            cabecalho = { CabecalhoDaPassagem(passagem, animarLetreiro) },
            lista = { item(key = CHAVE_DO_CORPO) { CorpoDaPassagem(passagem, acoes) } },
        )
        AmigoSnackbarHost(
            estado = snackbar,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .navigationBarsPadding()
                .padding(AmigoTheme.spacing.s4),
        )
    }
}

private const val CHAVE_DO_CORPO = "passagem-corpo"

@Composable
private fun CabecalhoDaPassagem(passagem: Passagem, animarLetreiro: Boolean) {
    val kicker = if (passagem.primeiraVez) {
        stringResource(R.string.revelacao_passagem_kicker_primeira, passagem.nomeDoGrupo)
    } else {
        passagem.nomeDoGrupo
    }
    NeonSign(
        text = stringResource(R.string.revelacao_passagem_titulo),
        size = NeonSize.Small,
        kicker = kicker,
        animateEntry = animarLetreiro,
    )
    Text(text = stringResource(R.string.revelacao_passagem_instrucao))
}

/** O calçadão: aviso de interrupção, progresso, pendentes A→Z, "Já revelaram" A→Z e a nota de quem não veio. */
@Composable
private fun CorpoDaPassagem(passagem: Passagem, acoes: PassagemAcoes) {
    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2)) {
        passagem.interrupcao?.let { AvisoDeRevelacaoInterrompida(it, acoes.aoDispensarAviso) }
        ProgressCount(
            feitos = passagem.revelaram,
            total = passagem.total,
            rotulo = textoDoProgresso(passagem.revelaram, passagem.total),
            rotuloDeConclusao = stringResource(R.string.revelacao_progresso_completo),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        passagem.pendentes.forEach { pessoa ->
            key(pessoa.id) {
                ItemPendente(pessoa, aoEscolher = { acoes.aoEscolher(pessoa.id) }, modifier = Modifier.animarPosicao())
            }
        }
        if (passagem.reveladas.isNotEmpty()) {
            Text(
                text = stringResource(R.string.revelacao_ja_revelaram),
                modifier = Modifier
                    .padding(top = AmigoTheme.spacing.s2)
                    .semantics { heading() }
                    .animarPosicao(),
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                style = MaterialTheme.typography.titleSmall,
            )
        }
        passagem.reveladas.forEach { pessoa ->
            key(pessoa.id) {
                ItemRevelado(pessoa, aoRever = { acoes.aoRever(pessoa.id) }, modifier = Modifier.animarPosicao())
            }
        }
        NotaDoAusente()
    }
}

/** O banner info dispensável da tela 13: só o nome de quem estava na vez, nunca o sorteado. */
@Composable
private fun AvisoDeRevelacaoInterrompida(aviso: AvisoDeInterrupcao, aoDispensar: () -> Unit) {
    val texto = if (aviso.jaTocou) {
        // A variante do que fazer depois: com PIN a pessoa o usa em "Já revelaram"; sem PIN só refazendo o sorteio.
        val saida =
            if (aviso.comPin) R.string.revelacao_aviso_depois_com_pin else R.string.revelacao_aviso_depois_sem_pin
        stringResource(R.string.revelacao_aviso_depois, aviso.nome) + " " + stringResource(saida)
    } else {
        stringResource(R.string.revelacao_aviso_antes, aviso.nome)
    }
    InlineBanner(
        tom = AmigoBannerTom.Info,
        texto = texto,
        acao = AmigoBannerAcao(stringResource(R.string.revelacao_aviso_entendi), aoDispensar),
        anunciar = true,
    )
}

/** Item de quem ainda não revelou: o item todo é o alvo ("Carla Souza, pendente. Toque duas vezes para revelar."). */
@Composable
private fun ItemPendente(pessoa: PessoaDaPassagem, aoEscolher: () -> Unit, modifier: Modifier = Modifier) {
    val descricao = stringResource(R.string.revelacao_item_pendente, pessoa.nome)
    AmigoListItem(
        titulo = pessoa.nome,
        modifier = modifier.semantics { contentDescription = descricao },
        lider = { AmigoIcon(AmigoIcons.HourglassEmpty, contentDescription = null) },
        final = { AmigoIcon(AmigoIcons.ChevronRight, contentDescription = null) },
        aoClicar = aoEscolher,
    )
}

/**
 * Item de quem já revelou. Sem PIN: sem ação, com o chip "Revelou" ("Ana, já revelou"). Com PIN: tocável, o apoio
 * "Revelou · rever com PIN" no lugar do chip e `chevron_right` ("Ana, já revelou. Toque duas vezes para rever com
 * PIN.").
 */
@Composable
private fun ItemRevelado(pessoa: PessoaDaPassagem, aoRever: () -> Unit, modifier: Modifier = Modifier) {
    if (pessoa.comPin) {
        val descricaoComPin = stringResource(R.string.revelacao_item_revelou_com_pin, pessoa.nome)
        AmigoListItem(
            titulo = pessoa.nome,
            modifier = modifier.semantics { contentDescription = descricaoComPin },
            apoio = stringResource(R.string.revelacao_item_apoio_rever),
            lider = { AmigoIcon(AmigoIcons.CheckCircle, contentDescription = null) },
            final = { AmigoIcon(AmigoIcons.ChevronRight, contentDescription = null) },
            aoClicar = aoRever,
        )
        return
    }
    val descricao = stringResource(R.string.revelacao_item_revelou, pessoa.nome)
    AmigoListItem(
        titulo = pessoa.nome,
        modifier = modifier.clearAndSetSemantics { contentDescription = descricao },
        lider = { AmigoIcon(AmigoIcons.CheckCircle, contentDescription = null) },
        final = { StatusChip(stringResource(R.string.revelacao_chip_revelou), AmigoIcons.Check, AmigoChipTom.Sucesso) },
    )
}

/** A nota de quem não veio (S17): o nome fica pendente e a pessoa revela quando pegar o celular. */
@Composable
private fun NotaDoAusente() {
    Row(
        modifier = Modifier.padding(top = AmigoTheme.spacing.s2).fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2),
        verticalAlignment = Alignment.Top,
    ) {
        AmigoIcon(
            icone = AmigoIcons.Info,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            tamanho = AmigoTheme.spacing.s5,
        )
        Text(
            text = stringResource(R.string.revelacao_passagem_nota),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            style = MaterialTheme.typography.bodySmall,
        )
    }
}
