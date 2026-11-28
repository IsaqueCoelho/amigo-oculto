package com.cdi.amigooculto.feature.revelacao.presentation.rever

import android.content.res.Resources
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.text
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.style.TextAlign
import com.cdi.amigooculto.R
import com.cdi.amigooculto.core.designsystem.componentes.AmigoBannerTom
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonDefaults
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoDialog
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoNavegacao
import com.cdi.amigooculto.core.designsystem.componentes.InlineBanner
import com.cdi.amigooculto.core.designsystem.componentes.PinApoio
import com.cdi.amigooculto.core.designsystem.componentes.PinApoioTom
import com.cdi.amigooculto.core.designsystem.componentes.PinField
import com.cdi.amigooculto.core.designsystem.componentes.PinFieldDefaults
import com.cdi.amigooculto.core.designsystem.componentes.ScratchCard
import com.cdi.amigooculto.core.designsystem.componentes.rememberScratchCardState
import com.cdi.amigooculto.core.designsystem.templates.TemplatePalco
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme
import com.cdi.amigooculto.core.ui.AoSairDoPrimeiroPlano
import com.cdi.amigooculto.core.ui.TelaSegura
import com.cdi.amigooculto.feature.revelacao.domain.Pin
import com.cdi.amigooculto.feature.revelacao.presentation.plural
import com.cdi.amigooculto.feature.revelacao.presentation.rememberLeitorDeTelaLigado
import com.cdi.amigooculto.feature.revelacao.presentation.vez.AvisoDoCeu
import com.cdi.amigooculto.feature.revelacao.presentation.vez.ConteudoDoCartao
import kotlinx.coroutines.delay
import java.util.Locale

/** Só depois disto "Conferindo…" aparece: uma conferência rápida não pisca texto (spec, tela 15). */
private const val ATRASO_DO_CONFERINDO_MS = 150L

private const val SEGUNDOS_POR_MINUTO = 60
private const val MINUTOS_POR_HORA = 60
private const val MS_POR_SEGUNDO = 1_000L

/** O que o Rever pede ao ViewModel. [aoConferir] é o 4º número; [aoVoltar] é ✕/Voltar e também "Esconder e passar". */
class ReverAcoes(
    val aoVoltar: () -> Unit,
    val aoConferir: () -> Unit,
    val aoEsqueci: () -> Unit,
    val aoFecharEsqueci: () -> Unit,
)

/**
 * Liga o [ReverViewModel] à tela e ao sistema, tudo dentro da [TelaSegura] (a rota inteira, do primeiro quadro ao
 * último, digitando, conferindo, errado, bloqueado e revisto):
 *
 * - [AoSairDoPrimeiroPlano] manda o ON_STOP (que nunca é girar a tela) ao ViewModel, que tira o nome e volta à origem;
 * - o `BackHandler` está **sempre** ligado: sem prévia de Voltar preditivo, que encolheria a tela com o nome à mostra;
 * - o estado é coletado **sem** atrelar ao ciclo de vida: parada, a composição ainda reflete o ViewModel e o nome já
 *   não está nela quando a tela volta.
 *
 * [aoSair] leva à [SaidaDoRever]; quem navega é o grafo.
 */
@Composable
fun ReverRoute(viewModel: ReverViewModel, aoSair: (SaidaDoRever) -> Unit, modifier: Modifier = Modifier) {
    val estado by viewModel.estado.collectAsState()
    val esqueceu by viewModel.esqueceu.collectAsState()
    val sair by rememberUpdatedState(aoSair)
    LaunchedEffect(viewModel) { viewModel.saidas.collect { saida -> sair(saida) } }
    AoSairDoPrimeiroPlano(viewModel::aoParar)
    BackHandler(onBack = viewModel::voltar)
    TelaSegura {
        ReverScreen(
            estado = estado,
            esqueceu = esqueceu,
            acoes = ReverAcoes(
                aoVoltar = viewModel::voltar,
                aoConferir = viewModel::conferir,
                aoEsqueci = viewModel::esqueci,
                aoFecharEsqueci = viewModel::fecharEsqueci,
            ),
            modifier = modifier,
        )
    }
}

/**
 * Tela 15, "Digite seu PIN" (template Palco compacto). Digitando, conferindo, errado e bloqueado compartilham o mesmo
 * campo (a mesma posição na composição: o foco e o teclado não piscam entre um e outro); depois de acertar, o céu troca
 * o título pelo cartão **já revelado** (sem película) e o calçadão, o campo por "Esconder e passar". O nome só existe em
 * [ReverUiState.Revisto]. Nada aqui lê relógio nem decide regra: o ViewModel entrega o estado pronto.
 */
@Composable
fun ReverScreen(estado: ReverUiState, esqueceu: Boolean, acoes: ReverAcoes, modifier: Modifier = Modifier) {
    val leitorLigado = rememberLeitorDeTelaLigado()
    TemplatePalco(
        modifier = modifier,
        compacto = true,
        navegacao = AmigoNavegacao.Fechar,
        aoNavegar = if (estado is ReverUiState.Carregando) null else acoes.aoVoltar,
        descricaoDaNavegacao = stringResource(R.string.rever_voltar),
        corpo = {
            when (estado) {
                is ReverUiState.Revisto -> CorpoDoRevisto(estado.amigo)
                is ReverUiState.Carregando, ReverUiState.Saindo -> Unit
                else -> CorpoDoCampo(nome = estado.nomeDeQuemReve(), leitorLigado = leitorLigado)
            }
        },
        acoes = {
            if (estado is ReverUiState.Revisto) {
                AmigoButton(texto = stringResource(R.string.revelacao_vez_esconder), onClick = acoes.aoVoltar)
            } else {
                CampoDoRever(estado, acoes)
            }
        },
    )
    if (esqueceu) {
        AmigoDialog(
            titulo = stringResource(R.string.rever_esqueceu_titulo),
            corpo = stringResource(R.string.rever_esqueceu_corpo),
            rotuloConfirmar = stringResource(R.string.rever_esqueceu_entendi),
            aoConfirmar = acoes.aoFecharEsqueci,
            rotuloCancelar = null,
            aoCancelar = acoes.aoFecharEsqueci,
            icone = AmigoIcons.Info,
        )
    }
}

private fun ReverUiState.nomeDeQuemReve(): String = when (this) {
    is ReverUiState.DigitandoPin -> nome
    is ReverUiState.Verificando -> nome
    is ReverUiState.Bloqueado -> nome
    else -> ""
}

/** O céu enquanto a pessoa digita: kicker (quem revê), título, subtítulo e, só com TalkBack, o aviso do fone. */
@Composable
private fun CorpoDoCampo(nome: String, leitorLigado: Boolean) {
    Text(
        text = nome,
        color = AmigoTheme.colors.onSkyVariant,
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.titleSmall,
    )
    Text(
        text = stringResource(R.string.rever_titulo),
        modifier = Modifier.semantics { heading() },
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.headlineSmall,
    )
    Text(
        text = stringResource(R.string.rever_subtitulo),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyMedium,
    )
    if (leitorLigado) AvisoDoCeu(AmigoIcons.Info, stringResource(R.string.revelacao_confirmar_aviso_fone))
}

/**
 * O céu depois de acertar: o cartão **sem película** ("Você tirou" + nome) e "Esconda antes de passar o celular.". O
 * cartão nasce já revelado (também depois de girar a tela: quem guarda o nome é o ViewModel, nunca o cartão).
 */
@Composable
private fun CorpoDoRevisto(amigo: String) {
    val cartao = rememberScratchCardState()
    LaunchedEffect(Unit) { cartao.revealWithoutScratching() }
    ScratchCard(
        content = { ConteudoDoCartao(amigo) },
        onFirstTouch = {},
        state = cartao,
        armed = true,
    )
    Text(
        text = stringResource(R.string.rever_esconda),
        textAlign = TextAlign.Center,
        style = MaterialTheme.typography.bodyLarge,
    )
}

/**
 * O calçadão do Rever: o campo (4 casas, sem "Mostrar"), a linha de apoio da tabela de estados da tela 15 e "Esqueci o
 * PIN". O 4º número confere sozinho; não há botão de confirmar.
 */
@Composable
private fun CampoDoRever(estado: ReverUiState, acoes: ReverAcoes) {
    val pin: TextFieldState = when (estado) {
        is ReverUiState.DigitandoPin -> estado.pin
        is ReverUiState.Verificando -> estado.pin
        is ReverUiState.Bloqueado -> estado.pin
        else -> return
    }
    val digitando = estado as? ReverUiState.DigitandoPin
    val foco = remember { FocusRequester() }
    val teclado = LocalSoftwareKeyboardController.current
    // O teclado abre sozinho ao entrar e depois de um erro; ao bloquear fecha; depois da espera abre no toque.
    val pedirFoco = digitando != null && digitando.aviso != AvisoDoRever.PodeTentarDeNovo
    LaunchedEffect(pedirFoco, digitando?.tremor) { if (pedirFoco) foco.requestFocus() }
    LaunchedEffect(estado is ReverUiState.Bloqueado) { if (estado is ReverUiState.Bloqueado) teclado?.hide() }
    // Confere sozinho no 4º número; o ViewModel ignora a chamada fora de `DigitandoPin`.
    val completo = pin.text.length == Pin.TAMANHO
    LaunchedEffect(completo, digitando != null) { if (completo && digitando != null) acoes.aoConferir() }
    // O tremor só dispara quando o contador sobe: sem estado digitando (conferindo) o último valor fica.
    var tremor by remember { mutableIntStateOf(0) }
    if (digitando != null) tremor = digitando.tremor
    val vazio = pin.text.isEmpty()
    val errado = digitando?.aviso is AvisoDoRever.Errado && vazio
    val conferindo = estado is ReverUiState.Verificando && rememberPassouDoAtraso()

    if (digitando?.aviso == AvisoDoRever.FalhaAoConferir) {
        InlineBanner(tom = AmigoBannerTom.Erro, texto = stringResource(R.string.rever_falha), anunciar = true)
    }
    PinField(
        estado = pin,
        rotulo = stringResource(R.string.rever_rotulo),
        modifier = Modifier.fillMaxWidth().padding(vertical = AmigoTheme.spacing.s1),
        erro = errado,
        habilitado = digitando != null,
        apoio = if (conferindo || estado is ReverUiState.Bloqueado) null else apoioDoCampo(digitando, vazio),
        gatilhoDoTremor = tremor,
        focusRequester = foco,
    )
    when {
        conferindo -> ApoioDeEspera(carregando = true, texto = stringResource(R.string.rever_conferindo))
        estado is ReverUiState.Bloqueado -> ApoioDoBloqueio(estado)
    }
    AmigoButton(
        texto = stringResource(R.string.rever_esqueci),
        onClick = acoes.aoEsqueci,
        variante = AmigoButtonVariant.Texto,
        enabled = estado !is ReverUiState.Verificando,
        motivoDesabilitado = stringResource(R.string.rever_conferindo),
        motivoVisivel = false,
    )
}

/** "Conferindo…" só aparece se a conferência passa de 150 ms; some junto com a conferência (a chave é a composição). */
@Composable
private fun rememberPassouDoAtraso(): Boolean {
    var passou by remember { mutableStateOf(false) }
    LaunchedEffect(Unit) {
        delay(ATRASO_DO_CONFERINDO_MS)
        passou = true
    }
    return passou
}

/** A linha de apoio ao digitar (tabela de estados da tela 15): errado, "pode tentar de novo" ou o texto de sempre. */
@Composable
private fun apoioDoCampo(digitando: ReverUiState.DigitandoPin?, vazio: Boolean): PinApoio {
    val recursos = LocalResources.current
    return when (val aviso = digitando?.aviso) {
        is AvisoDoRever.Errado ->
            if (vazio) {
                PinApoio(recursos.plural(R.plurals.rever_incorreto, aviso.restantes, aviso.restantes), PinApoioTom.Erro)
            } else {
                PinApoio(stringResource(R.string.rever_apoio))
            }

        AvisoDoRever.PodeTentarDeNovo ->
            PinApoio(stringResource(if (vazio) R.string.rever_pode_tentar else R.string.rever_apoio))

        else -> PinApoio(stringResource(R.string.rever_apoio))
    }
}

/** O bloqueio: `lock_clock` e "Muitas tentativas. Tente de novo em 0:30." contando a cada segundo. */
@Composable
private fun ApoioDoBloqueio(estado: ReverUiState.Bloqueado) {
    val recursos = LocalResources.current
    val visual = stringResource(R.string.rever_bloqueado, textoDaEspera(recursos, estado.restanteMs))
    // O leitor de tela ouve o primeiro valor de cada bloqueio e o fim da espera, nunca a contagem a cada segundo.
    val anunciado = remember(estado.rodada) { visual }
    ApoioDeEspera(carregando = false, texto = visual, anunciado = anunciado)
}

/**
 * A linha de apoio com indicador (conferindo) ou `lock_clock` (bloqueado), no mesmo desenho da linha do `PinField`.
 * [anunciado] é o que o leitor de tela lê (um valor fixo): o texto visível muda a cada segundo sem reanunciar.
 */
@Composable
private fun ApoioDeEspera(carregando: Boolean, texto: String, anunciado: String = texto) {
    val cor = PinFieldDefaults.cores().apoio
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = PinFieldDefaults.AlturaMinimaDoApoio)
            .padding(top = AmigoTheme.spacing.s1),
        horizontalArrangement = Arrangement.spacedBy(AmigoTheme.spacing.s2, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.Top,
    ) {
        if (carregando) {
            CircularProgressIndicator(
                modifier = Modifier.size(PinFieldDefaults.IconeDoApoio),
                color = cor,
                strokeWidth = AmigoButtonDefaults.EspessuraDoIndicador,
            )
        } else {
            AmigoIcon(
                AmigoIcons.LockClock,
                contentDescription = null,
                tint = cor,
                tamanho = PinFieldDefaults.IconeDoApoio,
            )
        }
        Text(
            text = texto,
            modifier = Modifier
                .weight(1f, fill = false)
                .clearAndSetSemantics {
                    contentDescription = anunciado
                    text = AnnotatedString(anunciado)
                    liveRegion = LiveRegionMode.Polite
                },
            style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
            color = cor,
            textAlign = TextAlign.Center,
        )
    }
}

/**
 * A espera do bloqueio, arredondada para cima ao segundo: `m:ss` até 59:59 ("0:30", "1:00", "4:00") e `H h MM min`
 * depois ("1 h 04 min"), spec *Formatos e plurais*.
 */
internal fun textoDaEspera(recursos: Resources, restanteMs: Long): String {
    val segundos = ((restanteMs + MS_POR_SEGUNDO - 1) / MS_POR_SEGUNDO).coerceAtLeast(0L)
    val limite = (SEGUNDOS_POR_MINUTO * MINUTOS_POR_HORA).toLong()
    if (segundos < limite) return String.format(Locale.ROOT, "%d:%02d", segundos / SEGUNDOS_POR_MINUTO, segundos % SEGUNDOS_POR_MINUTO)
    val minutos = (segundos + SEGUNDOS_POR_MINUTO - 1) / SEGUNDOS_POR_MINUTO
    return recursos.getString(R.string.rever_espera_horas, minutos / MINUTOS_POR_HORA, minutos % MINUTOS_POR_HORA)
}
