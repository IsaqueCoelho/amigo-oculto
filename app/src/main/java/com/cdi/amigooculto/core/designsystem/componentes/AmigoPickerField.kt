package com.cdi.amigooculto.core.designsystem.componentes

import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.VisualTransformation
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/**
 * Campo de escolha (DS §5.1, o "Data" do Novo grupo): tem o desenho do [AmigoTextField], mas não se digita nele. Ele é
 * um botão só: tocar em qualquer ponto chama [aoAbrir] (o seletor de data, uma lista) e o [valor] escolhido aparece
 * como texto. Sem [valor] só o rótulo fica, no lugar do texto; o ícone [icone] no fim lembra de que dá para escolher.
 *
 * Com valor e [aoLimpar], o ícone vira um `close` de 48 dp ([descricaoDoLimpar], "Tirar a data") que apaga a escolha
 * sem abrir o seletor. [descricaoDoAbrir] é o que o leitor de tela fala para tocar duas vezes ("Escolher a data").
 * O contorno, o rótulo flutuante e o apoio são os do campo de texto, inclusive a reserva acima do rótulo.
 */
@Suppress("LongParameterList") // TASK-017: API de componente Compose, todos os parametros nomeados e com padrao.
@Composable
fun AmigoPickerField(
    valor: String,
    rotulo: String,
    aoAbrir: () -> Unit,
    descricaoDoAbrir: String,
    modifier: Modifier = Modifier,
    apoio: String? = null,
    icone: Int = AmigoIcons.Event,
    aoLimpar: (() -> Unit)? = null,
    descricaoDoLimpar: String? = null,
) {
    val interacao = remember { MutableInteractionSource() }
    val cores = AmigoTextFieldDefaults.cores()
    val componentes = AmigoTheme.componentColors
    val reservaDoRotulo = with(LocalDensity.current) { MaterialTheme.typography.bodySmall.lineHeight.toDp() / 2 }
    val comValor = valor.isNotEmpty()
    Box(
        modifier = modifier
            .padding(top = reservaDoRotulo)
            .fillMaxWidth()
            .defaultMinSize(minHeight = AmigoTheme.layout.buttonHeight)
            .clickable(
                interactionSource = interacao,
                indication = null,
                onClickLabel = descricaoDoAbrir,
                role = Role.Button,
                onClick = aoAbrir,
            ),
        // O contorno ocupa a largura toda do campo, como no campo de texto (o Box soltaria a largura mínima).
        propagateMinConstraints = true,
    ) {
        OutlinedTextFieldDefaults.DecorationBox(
            value = valor,
            innerTextField = {
                // Sem valor não há texto: um `Text` vazio ainda seria um nó de texto de 0 x 0 na árvore.
                if (comValor) {
                    Text(text = valor, color = componentes.textfieldInput, style = MaterialTheme.typography.bodyMedium)
                } else {
                    Box(modifier = Modifier)
                }
            },
            enabled = true,
            singleLine = true,
            visualTransformation = VisualTransformation.None,
            interactionSource = interacao,
            isError = false,
            label = { Text(rotulo) },
            trailingIcon = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (comValor && aoLimpar != null && descricaoDoLimpar != null) {
                        AmigoIconButton(
                            icone = AmigoIcons.Close,
                            contentDescription = descricaoDoLimpar,
                            onClick = aoLimpar,
                            tint = componentes.textfieldLabel,
                        )
                    } else {
                        AmigoIcon(icone = icone, contentDescription = null, tint = componentes.textfieldLabel)
                    }
                }
            },
            supportingText = apoio?.let { { Text(it) } },
            colors = cores,
            container = { ContornoDoCampo(enabled = true, comErro = false, interacao = interacao, cores = cores) },
        )
    }
}
