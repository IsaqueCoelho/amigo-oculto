package com.cdi.amigooculto.feature.revelacao.presentation

import android.content.Context
import android.view.accessibility.AccessibilityManager
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext

/** O leitor de tela (TalkBack, exploração por toque) está ligado? Acompanha o sistema enquanto a tela existe. */
@Composable
internal fun rememberLeitorDeTelaLigado(): Boolean {
    val contexto = LocalContext.current
    val gerente = remember(contexto) {
        contexto.getSystemService(Context.ACCESSIBILITY_SERVICE) as AccessibilityManager
    }
    var ligado by remember(gerente) { mutableStateOf(gerente.isTouchExplorationEnabled) }
    DisposableEffect(gerente) {
        val ouvinte = AccessibilityManager.TouchExplorationStateChangeListener { ligado = it }
        gerente.addTouchExplorationStateChangeListener(ouvinte)
        onDispose { gerente.removeTouchExplorationStateChangeListener(ouvinte) }
    }
    return ligado
}
