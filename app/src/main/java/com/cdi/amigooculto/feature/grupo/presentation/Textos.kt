package com.cdi.amigooculto.feature.grupo.presentation

import android.content.res.Resources
import androidx.annotation.PluralsRes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.platform.LocalResources
import com.cdi.amigooculto.R

/**
 * Escolhe o plural do português por conta própria: em `pt` o ICU manda 0 para o singular ("0 pessoa"), e o design pede
 * "0 pessoas" (DESIGN.md → *Formatos e plurais*: só o 1 é singular). Vale igual em qualquer idioma do aparelho.
 */
internal fun quantidadeDePlural(quantidade: Int): Int = if (quantidade == 1) 1 else 2

/** O texto do plural [id] para [quantidade] (o primeiro argumento do formato). */
internal fun Resources.plural(@PluralsRes id: Int, quantidade: Int, vararg argumentos: Any): String =
    getQuantityString(id, quantidadeDePlural(quantidade), *argumentos)

/** "1 pessoa" · "7 pessoas". */
@Composable
@ReadOnlyComposable
internal fun textoDePessoas(quantidade: Int): String =
    LocalResources.current.plural(R.plurals.grupo_pessoas, quantidade, quantidade)
