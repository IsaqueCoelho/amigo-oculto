package com.cdi.amigooculto.core.designsystem.componentes

import androidx.annotation.DrawableRes
import com.cdi.amigooculto.R

/** O que o ícone de navegação da app bar faz: voltar (`arrow_back`) ou fechar (`close`). */
enum class AmigoNavegacao(@get:DrawableRes val icone: Int, val descricao: Int) {
    Voltar(AmigoIcons.ArrowBack, R.string.ds_voltar),
    Fechar(AmigoIcons.Close, R.string.ds_fechar),
}
