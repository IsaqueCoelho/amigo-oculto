package com.cdi.amigooculto.feature.revelacao.presentation.rever

/** O que o Rever pede ao ViewModel. [aoConferir] é o 4º número; [aoVoltar] é ✕/Voltar e também "Esconder e passar". */
class ReverAcoes(
    val aoVoltar: () -> Unit,
    val aoConferir: () -> Unit,
    val aoEsqueci: () -> Unit,
    val aoFecharEsqueci: () -> Unit,
)
