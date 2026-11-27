package com.cdi.amigooculto.core.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.view.View
import android.view.Window
import android.view.WindowManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.platform.LocalView
import com.cdi.amigooculto.R

/**
 * Invólucro das telas que mostram segredo (ADR-7, T1, T11): enquanto o [conteudo] está na composição, a janela
 * fica com `FLAG_SECURE` (sem captura, gravação, espelhamento nem miniatura em recentes), e a view raiz dela
 * (`decorView`, a hospedeira de tudo que é desenhado) sem autofill nem content capture e, no SDK 35+, marcada
 * como sensível.
 *
 * Conta referências: duas [TelaSegura] sobrepostas (a que sai e a que entra numa transição) mantêm a proteção
 * até a última sair. A proteção só é solta depois de o [conteudo] sair da composição: o efeito é declarado antes
 * dele, e o Compose descarta os efeitos na ordem inversa.
 */
@Composable
fun TelaSegura(conteudo: @Composable () -> Unit) {
    val janela = LocalView.current.context.activity()?.window
    DisposableEffect(janela) {
        val protecao = janela?.protecao()
        protecao?.adquirir()
        onDispose { protecao?.liberar() }
    }
    conteudo()
}

/**
 * Estado de proteção de uma janela: guardado na raiz dela e usado só pela thread de UI.
 * A hospedeira é a `decorView`: o `AndroidComposeView` ignora `importantForAutofill`, e a janela inteira já é
 * protegida por `FLAG_SECURE`, então proteger a raiz não deixa nada de fora.
 */
internal class ProtecaoDaJanela(val janela: Window) {
    private var referencias = 0
    private var originais: AtributosDeSigilo? = null

    fun adquirir() {
        if (referencias == 0) {
            val raiz = janela.decorView
            originais = raiz.atributosDeSigilo()
            janela.addFlags(WindowManager.LayoutParams.FLAG_SECURE)
            raiz.protegerDeAutofillECaptura()
        }
        referencias++
    }

    fun liberar() {
        if (referencias == 0) return
        referencias--
        if (referencias == 0) {
            janela.clearFlags(WindowManager.LayoutParams.FLAG_SECURE)
            originais?.let { janela.decorView.restaurar(it) }
            originais = null
        }
    }
}

/** Valores que a [TelaSegura] troca na view raiz e devolve quando a última sai. */
internal data class AtributosDeSigilo(val autofill: Int, val contentCapture: Int, val sensibilidade: Int)

/**
 * A proteção guardada na raiz só vale se for desta janela: ao girar a tela o sistema reaproveita a `decorView` numa
 * janela nova (preservação de janela), com a proteção da antiga ainda pendurada nela, e ligar a flag na janela antiga
 * deixaria a nova sem `FLAG_SECURE` com o nome na tela (TASK-014).
 */
private fun Window.protecao(): ProtecaoDaJanela {
    val raiz = decorView
    val guardada = raiz.getTag(R.id.tela_segura_protecao) as? ProtecaoDaJanela
    return guardada?.takeIf { it.janela === this }
        ?: ProtecaoDaJanela(this).also { raiz.setTag(R.id.tela_segura_protecao, it) }
}

private fun Context.activity(): Activity? {
    var atual: Context? = this
    while (atual is ContextWrapper) {
        if (atual is Activity) return atual
        atual = atual.baseContext
    }
    return null
}

private fun View.atributosDeSigilo() = AtributosDeSigilo(
    autofill = importantForAutofill,
    contentCapture = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) importantForContentCapture else 0,
    sensibilidade = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) contentSensitivity else 0,
)

private fun View.protegerDeAutofillECaptura() {
    importantForAutofill = View.IMPORTANT_FOR_AUTOFILL_NO_EXCLUDE_DESCENDANTS
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        importantForContentCapture = View.IMPORTANT_FOR_CONTENT_CAPTURE_NO_EXCLUDE_DESCENDANTS
    }
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        setContentSensitivity(View.CONTENT_SENSITIVITY_SENSITIVE)
    }
}

private fun View.restaurar(originais: AtributosDeSigilo) {
    importantForAutofill = originais.autofill
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) importantForContentCapture = originais.contentCapture
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.VANILLA_ICE_CREAM) {
        setContentSensitivity(originais.sensibilidade)
    }
}
