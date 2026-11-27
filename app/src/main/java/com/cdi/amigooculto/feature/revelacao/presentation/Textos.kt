package com.cdi.amigooculto.feature.revelacao.presentation

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import com.cdi.amigooculto.R

/**
 * Escolhe o plural do português por conta própria: em `pt` o ICU manda 0 para o singular, e o design pede só o 1 como
 * singular (DESIGN.md → *Formatos e plurais*). Cada feature tem o seu: uma feature não importa a apresentação da outra.
 */
internal fun quantidadeDePlural(quantidade: Int): Int = if (quantidade == 1) 1 else 2

/** O texto do plural [id] para [quantidade] (o primeiro argumento do formato). */
internal fun Resources.plural(@PluralsRes id: Int, quantidade: Int, vararg argumentos: Any): String =
    getQuantityString(id, quantidadeDePlural(quantidade), *argumentos)

/** "3 de 7 revelaram" (o plural vem do total de pessoas). */
@Composable
@ReadOnlyComposable
internal fun textoDoProgresso(revelaram: Int, total: Int): String =
    LocalResources.current.plural(R.plurals.revelacao_progresso, total, revelaram, total)
