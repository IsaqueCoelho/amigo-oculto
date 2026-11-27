package com.cdi.amigooculto.core.ui

import androidx.activity.compose.LocalActivity
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberUpdatedState
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect

/**
 * Chama [onStop] quando a tela deixa o primeiro plano (Home, recentes, tela apagada): o ON_STOP do ciclo de vida.
 * Girar a tela recria a atividade e também a para, mas isso não é sair do primeiro plano: com
 * `isChangingConfigurations` o [onStop] não é chamado (T7), e o segredo guardado no ViewModel sobrevive à rotação.
 */
@Composable
fun AoSairDoPrimeiroPlano(onStop: () -> Unit) {
    val atividade = LocalActivity.current
    val aoParar = rememberUpdatedState(onStop)
    LifecycleEventEffect(Lifecycle.Event.ON_STOP) {
        if (atividade?.isChangingConfigurations != true) aoParar.value()
    }
}
