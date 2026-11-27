package com.cdi.amigooculto.core.designsystem.templates

import android.content.res.Configuration
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.tooling.preview.Preview
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButton
import com.cdi.amigooculto.core.designsystem.componentes.AmigoButtonVariant
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcon
import com.cdi.amigooculto.core.designsystem.componentes.AmigoIcons
import com.cdi.amigooculto.core.designsystem.componentes.AmigoListItem
import com.cdi.amigooculto.core.designsystem.componentes.CountChip
import com.cdi.amigooculto.core.designsystem.componentes.NOME_FICTICIO_DA_GALERIA
import com.cdi.amigooculto.core.designsystem.componentes.NeonSign
import com.cdi.amigooculto.core.designsystem.componentes.NeonSize
import com.cdi.amigooculto.core.designsystem.componentes.PrivacyNote
import com.cdi.amigooculto.core.designsystem.componentes.ScratchCard
import com.cdi.amigooculto.core.designsystem.componentes.ScratchCardRevealButton
import com.cdi.amigooculto.core.designsystem.componentes.rememberScratchCardState
import com.cdi.amigooculto.core.designsystem.theme.AmigoOcultoTheme
import com.cdi.amigooculto.core.designsystem.theme.AmigoTheme

/** Os quatro previews de uma tela inteira: claro, escuro, `fontScale = 2f` e largura 320 dp. */
@Preview(name = "claro", showBackground = true, widthDp = 360, heightDp = 740)
@Preview(
    name = "escuro",
    showBackground = true,
    widthDp = 360,
    heightDp = 740,
    uiMode = Configuration.UI_MODE_NIGHT_YES or Configuration.UI_MODE_TYPE_NORMAL,
)
@Preview(name = "fonte 2x 320dp", showBackground = true, widthDp = 320, heightDp = 740, fontScale = 2f)
internal annotation class PreviewsDeTela

/** Marcas dos nós das telas de exemplo, para os testes. */
internal const val MARCA_DO_TITULO_DO_PALCO = "palco-titulo"
internal const val MARCA_DA_INSTRUCAO_DO_PALCO = "palco-instrucao"
internal const val MARCA_DO_LETREIRO_DO_PALCO = "palco-letreiro"
internal const val MARCA_DA_RASPADINHA_DO_PALCO = "palco-raspadinha"
internal const val MARCA_DA_ACAO_DO_PALCO = "palco-acao-principal"
internal const val MARCA_DO_RODAPE_DA_ORLA = "orla-rodape"

/** Palco de passagem: kicker, título, instrução e as duas ações do calçadão (uma Primária L e uma Texto). */
@Composable
internal fun TelaDePalcoDeExemplo(aoFechar: (() -> Unit)? = {}, palmeiras: Boolean = false) {
    TemplatePalco(
        aoNavegar = aoFechar,
        palmeiras = palmeiras,
        corpo = {
            Text(
                text = "Passe o celular para",
                color = AmigoTheme.colors.onSkyVariant,
                style = MaterialTheme.typography.titleSmall,
            )
            Text(
                text = "Carla Souza",
                modifier = Modifier.testTag(MARCA_DO_TITULO_DO_PALCO),
                style = MaterialTheme.typography.headlineLarge,
            )
            Text(text = "Só Carla deve olhar a próxima tela.", modifier = Modifier.testTag(MARCA_DA_INSTRUCAO_DO_PALCO))
        },
        acoes = {
            AmigoButton(
                texto = "Sou Carla, revelar",
                onClick = {},
                modifier = Modifier.testTag(MARCA_DA_ACAO_DO_PALCO),
                brilho = true,
            )
            AmigoButton(texto = "Não sou Carla", onClick = {}, variante = AmigoButtonVariant.Texto)
        },
    )
}

/** Palco compacto da revelação: letreiro, a raspadinha com o conteúdo-sentinela e "Revelar sem raspar" no calçadão. */
@Composable
internal fun TelaDePalcoCompactoDeExemplo(revelada: Boolean = false) {
    val estado = rememberScratchCardState()
    TemplatePalco(
        compacto = true,
        aoNavegar = null,
        corpo = {
            NeonSign(
                text = "Raspe e descubra",
                modifier = Modifier.testTag(MARCA_DO_LETREIRO_DO_PALCO),
                size = NeonSize.Small,
                lit = !estado.revealing,
                animateEntry = false,
            )
            Box(modifier = Modifier.testTag(MARCA_DA_RASPADINHA_DO_PALCO)) {
                ScratchCard(
                    content = if (revelada) {
                        { Text(text = NOME_FICTICIO_DA_GALERIA, color = AmigoTheme.componentColors.raspadinhaName) }
                    } else {
                        null
                    },
                    onFirstTouch = {},
                    state = estado,
                )
            }
        },
        acoes = { ScratchCardRevealButton(estado) },
    )
}

/** Orla de formulário: app bar, nota de privacidade, contagem, itens e o rodapé com a ação principal. */
@Composable
internal fun TelaDeOrlaDeExemplo(desabilitado: Boolean = false) {
    TemplateOrla(
        titulo = "Família 2026",
        aoNavegar = {},
        rodape = {
            AmigoButton(
                texto = "Sortear",
                onClick = {},
                modifier = Modifier.testTag(MARCA_DO_RODAPE_DA_ORLA),
                icone = AmigoIcons.Shuffle,
                enabled = !desabilitado,
                motivoDesabilitado = if (desabilitado) "Adicione pelo menos 3 pessoas." else null,
            )
        },
    ) {
        PrivacyNote(texto = "Os nomes ficam só neste aparelho.")
        CountChip(texto = "5 pessoas")
        listOf("Ana", "Beto", "Carla Souza", "Davi", "Elisa").forEach { nome ->
            AmigoListItem(
                titulo = nome,
                lider = { AmigoIcon(AmigoIcons.Person, contentDescription = null) },
                aoClicar = {},
            )
        }
    }
}

/** Palco + lista de passagem: cabeçalho de céu compacto e a lista de quem ainda não revelou no calçadão. */
@Composable
internal fun TelaDePalcoListaDeExemplo() {
    TemplatePalcoLista(
        aoNavegar = {},
        cabecalho = {
            NeonSign(
                text = "Quem revela agora?",
                modifier = Modifier.testTag(MARCA_DO_LETREIRO_DO_PALCO),
                size = NeonSize.Small,
                kicker = "Família 2026",
                animateEntry = false,
            )
            Text(text = "Escolha seu nome e passe o celular.", modifier = Modifier.testTag(MARCA_DA_INSTRUCAO_DO_PALCO))
        },
        lista = {
            items(listOf("Ana", "Beto", "Carla Souza", "Davi", "Elisa", "Fábio", "Gabi", "Hugo")) { nome ->
                AmigoListItem(
                    titulo = nome,
                    lider = { AmigoIcon(AmigoIcons.HourglassEmpty, contentDescription = null) },
                    final = { AmigoIcon(AmigoIcons.ChevronRight, contentDescription = null) },
                    aoClicar = {},
                )
            }
        },
    )
}

@Composable
private fun TelaDeExemplo(escuro: Boolean = isSystemInDarkTheme(), conteudo: @Composable () -> Unit) {
    AmigoOcultoTheme(escuro = escuro) { Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopStart) { conteudo() } }
}

@PreviewsDeTela
@Composable
internal fun PreviewDePalco() = TelaDeExemplo { TelaDePalcoDeExemplo() }

@PreviewsDeTela
@Composable
internal fun PreviewDePalcoCompacto() = TelaDeExemplo { TelaDePalcoCompactoDeExemplo() }

@PreviewsDeTela
@Composable
internal fun PreviewDeOrla() = TelaDeExemplo { TelaDeOrlaDeExemplo() }

@PreviewsDeTela
@Composable
internal fun PreviewDePalcoLista() = TelaDeExemplo { TelaDePalcoListaDeExemplo() }

