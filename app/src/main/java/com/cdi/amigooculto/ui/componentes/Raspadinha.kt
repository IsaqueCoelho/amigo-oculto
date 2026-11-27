package com.cdi.amigooculto.ui.componentes

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.cdi.amigooculto.ui.tema.Neon
import kotlin.math.hypot

private const val GRADE = 12
private const val FRACAO_PARA_REVELAR = 0.55f

/**
 * Cartão de raspadinha: [conteudo] fica escondido sob uma camada neon que sai com o dedo.
 * Ao raspar boa parte (ou pela ação de acessibilidade), chama [onRevelar].
 * Enquanto não revelado, o conteúdo fica invisível também para o leitor de tela.
 */
@Composable
fun Raspadinha(
    revelado: Boolean,
    onRevelar: () -> Unit,
    textoCapa: String,
    descricaoAcessivel: String,
    rotuloAcao: String,
    modifier: Modifier = Modifier,
    conteudo: @Composable BoxScope.() -> Unit,
) {
    val pontos = remember { mutableStateListOf<Offset>() }
    val celulas = remember { BooleanArray(GRADE * GRADE) }
    val revelar by rememberUpdatedState(onRevelar)
    val opacidade by animateFloatAsState(if (revelado) 0f else 1f, tween(450), label = "capa")
    val medidor = rememberTextMeasurer()

    Box(
        modifier
            .fillMaxWidth()
            .heightIn(min = 200.dp)
            .clip(RoundedCornerShape(24.dp))
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            Modifier.then(if (revelado) Modifier else Modifier.clearAndSetSemantics { }),
            contentAlignment = Alignment.Center,
            content = conteudo,
        )
        if (opacidade > 0f) {
            Canvas(
                Modifier
                    .matchParentSize()
                    // Raspar começando na borda não deve acionar o gesto de voltar do sistema.
                    .systemGestureExclusion()
                    .graphicsLayer {
                        alpha = opacidade
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .semantics {
                        contentDescription = descricaoAcessivel
                        role = Role.Button
                        onClick(label = rotuloAcao) {
                            revelar()
                            true
                        }
                    }
                    .pointerInput(revelado) {
                        if (revelado) return@pointerInput
                        val raio = 30.dp.toPx()
                        var ultimo: Offset? = null
                        fun raspar(ponto: Offset) {
                            val anterior = ultimo
                            if (anterior != null) {
                                // Preenche o caminho entre eventos para o traço não ficar pontilhado.
                                val distancia = (ponto - anterior).getDistance()
                                val passos = (distancia / (raio / 3)).toInt()
                                for (i in 1..passos) pontos += anterior + (ponto - anterior) * (i / (passos + 1f))
                            }
                            pontos += ponto
                            ultimo = ponto
                            marcar(ponto, raio, size.width.toFloat(), size.height.toFloat(), celulas)
                            if (celulas.count { it } >= celulas.size * FRACAO_PARA_REVELAR) revelar()
                        }
                        detectDragGestures(
                            onDragStart = { ultimo = null; raspar(it) },
                            onDragEnd = { ultimo = null },
                        ) { mudanca, _ ->
                            mudanca.consume()
                            raspar(mudanca.position)
                        }
                    },
            ) {
                desenharCapa(textoCapa, medidor)
                val raio = 30.dp.toPx()
                pontos.forEach { drawCircle(Color.Black, radius = raio, center = it, blendMode = BlendMode.Clear) }
            }
        }
    }
}

private fun marcar(ponto: Offset, raio: Float, largura: Float, altura: Float, celulas: BooleanArray) {
    val w = largura / GRADE
    val h = altura / GRADE
    for (linha in 0 until GRADE) {
        for (coluna in 0 until GRADE) {
            val cx = (coluna + 0.5f) * w
            val cy = (linha + 0.5f) * h
            if (hypot(cx - ponto.x, cy - ponto.y) <= raio) celulas[linha * GRADE + coluna] = true
        }
    }
}

private fun DrawScope.desenharCapa(texto: String, medidor: TextMeasurer) {
    drawRect(Brush.linearGradient(listOf(Neon.Magenta, Neon.Ameixa, Neon.RoxoProfundo, Neon.Coral)))
    // Estrelinhas e listras para parecer uma raspadinha de verdade.
    val passo = 28.dp.toPx()
    var y = passo / 2
    var linha = 0
    while (y < size.height) {
        var x = if (linha % 2 == 0) passo / 2 else passo
        while (x < size.width) {
            drawCircle(Neon.Sol.copy(alpha = 0.35f), radius = 2.dp.toPx(), center = Offset(x, y))
            x += passo
        }
        y += passo
        linha++
    }
    val layout = medidor.measure(
        texto,
        style = TextStyle(
            color = Color.White,
            fontSize = 24.sp,
            fontWeight = FontWeight.Black,
            textAlign = TextAlign.Center,
            letterSpacing = 2.sp,
        ),
        constraints = Constraints(maxWidth = size.width.toInt().coerceAtLeast(1)),
    )
    drawText(
        layout,
        topLeft = Offset((size.width - layout.size.width) / 2, (size.height - layout.size.height) / 2),
    )
}
