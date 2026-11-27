package com.cdi.amigooculto.ui.componentes

import androidx.annotation.DrawableRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.cdi.amigooculto.R
import com.cdi.amigooculto.ui.tema.LocalEfeitos
import com.cdi.amigooculto.ui.tema.Neon

@Composable
fun Icone(@DrawableRes id: Int, descricao: String?, modifier: Modifier = Modifier, tint: Color? = null) {
    if (tint == null) {
        Icon(painterResource(id), contentDescription = descricao, modifier = modifier)
    } else {
        Icon(painterResource(id), contentDescription = descricao, modifier = modifier, tint = tint)
    }
}

/** Barra superior com faixa de pôr do sol. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TopoNeon(
    titulo: String,
    onVoltar: (() -> Unit)?,
    acoes: @Composable RowScope.() -> Unit = {},
) {
    val efeitos = LocalEfeitos.current
    Box(Modifier.background(efeitos.faixaTopo)) {
        TopAppBar(
            title = { Text(titulo, maxLines = 2, overflow = TextOverflow.Ellipsis) },
            navigationIcon = {
                if (onVoltar != null) {
                    IconButton(onClick = onVoltar) { Icone(R.drawable.ic_back, stringResource(R.string.acao_voltar)) }
                }
            },
            actions = acoes,
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent,
                titleContentColor = efeitos.textoSobreCeu,
                navigationIconContentColor = efeitos.textoSobreCeu,
                actionIconContentColor = efeitos.textoSobreCeu,
            ),
        )
    }
}

@Composable
fun CarregandoTela(modifier: Modifier = Modifier) {
    val descricao = stringResource(R.string.carregando)
    Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        CircularProgressIndicator(Modifier.semantics { contentDescription = descricao })
    }
}

/** Mensagem de tela cheia para estados vazios e erros, com ação opcional. Rola se a fonte for grande. */
@Composable
fun MensagemTela(
    @DrawableRes icone: Int,
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    acao: String? = null,
    onAcao: () -> Unit = {},
    corIcone: Color = MaterialTheme.colorScheme.primary,
) {
    Column(
        modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.Center,
    ) {
        MensagemConteudo(icone, titulo, texto, acao = acao, onAcao = onAcao, corIcone = corIcone)
    }
}

/** O conteúdo de [MensagemTela], para usar dentro de uma área que já rola. */
@Composable
fun MensagemConteudo(
    @DrawableRes icone: Int,
    titulo: String,
    texto: String,
    modifier: Modifier = Modifier,
    acao: String? = null,
    onAcao: () -> Unit = {},
    corIcone: Color = MaterialTheme.colorScheme.primary,
) {
    Column(
        modifier.fillMaxWidth().padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icone(icone, null, Modifier.size(56.dp), tint = corIcone)
        Spacer(Modifier.height(16.dp))
        Text(
            titulo,
            style = MaterialTheme.typography.headlineSmall,
            textAlign = TextAlign.Center,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(Modifier.height(8.dp))
        Text(
            texto,
            style = MaterialTheme.typography.bodyLarge,
            textAlign = TextAlign.Center,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (acao != null) {
            Spacer(Modifier.height(24.dp))
            Button(onClick = onAcao) { Text(acao) }
        }
    }
}

/** Título de seção, marcado como cabeçalho para o leitor de tela. */
@Composable
fun TituloSecao(texto: String, modifier: Modifier = Modifier) {
    Text(
        texto,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        modifier = modifier.semantics { heading() },
    )
}

/** Linha com ícone e texto, para detalhes da troca. */
@Composable
fun LinhaInfo(@DrawableRes icone: Int, texto: String, modifier: Modifier = Modifier) {
    Row(modifier.padding(vertical = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        Icone(icone, null, Modifier.size(20.dp), tint = MaterialTheme.colorScheme.secondary)
        Spacer(Modifier.width(12.dp))
        Text(texto, style = MaterialTheme.typography.bodyLarge)
    }
}

@Composable
fun Secao(modifier: Modifier = Modifier, conteudo: @Composable ColumnScope.() -> Unit) {
    Column(modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(8.dp), content = conteudo)
}

/** Sol retrô listrado sobre um horizonte quadriculado. Puramente decorativo. */
@Composable
fun SolRetro(modifier: Modifier = Modifier) {
    Canvas(
        modifier
            .clearAndSetSemantics { }
            .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen },
    ) {
        val horizonte = size.height * 0.72f
        val raio = minOf(size.width * 0.28f, horizonte * 0.95f)
        val centro = Offset(size.width / 2, horizonte)
        drawCircle(
            brush = Brush.verticalGradient(
                listOf(Neon.Sol, Neon.Coral, Neon.Magenta),
                startY = centro.y - raio,
                endY = centro.y,
            ),
            radius = raio,
            center = centro,
        )
        // Listras recortadas na metade de baixo do sol.
        var y = centro.y - raio * 0.45f
        var altura = raio * 0.04f
        while (y < centro.y) {
            drawRect(Color.Black, topLeft = Offset(0f, y), size = Size(size.width, altura), blendMode = BlendMode.Clear)
            y += raio * 0.14f
            altura *= 1.35f
        }
        // Chão quadriculado em perspectiva.
        drawRect(Color.Black, topLeft = Offset(0f, horizonte), size = Size(size.width, size.height - horizonte), blendMode = BlendMode.Clear)
        val linha = Neon.Turquesa.copy(alpha = 0.8f)
        val chao = size.height - horizonte
        var passo = chao * 0.12f
        var linhaY = horizonte
        while (linhaY < size.height) {
            drawLine(linha, Offset(0f, linhaY), Offset(size.width, linhaY), strokeWidth = 2f)
            linhaY += passo
            passo *= 1.5f
        }
        val colunas = 9
        for (i in 0..colunas) {
            val xTopo = size.width * (0.3f + 0.4f * i / colunas)
            val xBase = size.width * (-0.4f + 1.8f * i / colunas)
            drawLine(linha, Offset(xTopo, horizonte), Offset(xBase, size.height), strokeWidth = 2f)
        }
    }
}
