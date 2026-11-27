package com.cdi.amigooculto.feature.grupo.presentation

import android.content.res.Resources
import com.cdi.amigooculto.R

/*
 * Os textos das duplas que não se tiram (DESIGN.md → tela 3, item 7, e tela 5): nomes e contagens por extenso, com os
 * plurais de *Formatos e plurais*. Funções sobre `Resources` para servirem à composição e ao snackbar.
 */

/** A dupla como título: "Ana e Beto". */
internal fun Resources.textoDaDupla(dupla: DuplaUi): String =
    getString(R.string.grupo_restricoes_dupla, dupla.primeira, dupla.segunda)

/**
 * O apoio da linha "Quem não se tira" do Grupo: "Ninguém marcado" · "Ana e Beto" · "Ana e Beto, Carla e Davi" ·
 * "3 duplas".
 */
internal fun Resources.apoioDasDuplas(duplas: List<DuplaUi>): String = when {
    duplas.isEmpty() -> getString(R.string.grupo_duplas_ninguem)
    duplas.size <= DUPLAS_POR_EXTENSO -> duplas.joinToString(", ") { textoDaDupla(it) }
    else -> plural(R.plurals.grupo_duplas, duplas.size, duplas.size)
}

/** "Beto" · "Beto e Carla" · "Beto, Carla e Davi" · 4 ou mais: "Beto, Carla, Davi e mais 1 pessoa". */
internal fun Resources.nomesPorExtenso(nomes: List<String>): String = when {
    nomes.size <= 1 -> nomes.joinToString()

    nomes.size <= NOMES_POR_EXTENSO ->
        getString(R.string.grupo_nomes_e, nomes.dropLast(1).joinToString(", "), nomes.last())

    else -> {
        val restantes = nomes.size - NOMES_POR_EXTENSO
        plural(R.plurals.grupo_nomes_e_mais, restantes, nomes.take(NOMES_POR_EXTENSO).joinToString(", "), restantes)
    }
}

private const val DUPLAS_POR_EXTENSO = 2
private const val NOMES_POR_EXTENSO = 3
