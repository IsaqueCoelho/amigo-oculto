package com.cdi.amigooculto.feature.grupo.domain

/**
 * Tudo o que pode dar errado numa operação do grupo. Nenhum caso carrega exceção, nome digitado, seed ou par: o
 * único texto é o [SorteioImpossivel.motivo], que o `Sorteador` já escreve só com nomes (T6).
 */
sealed interface ErroGrupo {
    /** O nome ficou vazio depois de normalizado (só espaços ou só caracteres invisíveis). */
    data object NomeVazio : ErroGrupo

    /** Já existe alguém com este nome no grupo, sem diferenciar caixa nem espaços (RN4). */
    data object NomeRepetido : ErroGrupo

    /** O grupo já tem [LIMITE_DE_PARTICIPANTES] pessoas. */
    data object GrupoCheio : ErroGrupo

    /** Depois do sorteio a lista não muda e não se sorteia de novo sem antes refazer o sorteio (T13). */
    data object GrupoJaSorteado : ErroGrupo

    /** Só se refaz um sorteio que existe: o grupo ainda está em montagem (RN10). */
    data object GrupoNaoSorteado : ErroGrupo

    /** Menos de [MINIMO_PARA_SORTEAR] participantes (RN3). */
    data object ParticipantesInsuficientes : ErroGrupo

    /** Uma dupla que não se tira precisa de duas pessoas diferentes (RN2). */
    data object DuplaInvalida : ErroGrupo

    /** O `Sorteador` não achou atribuição válida; [motivo] é o texto dele, para o usuário. */
    data class SorteioImpossivel(val motivo: String) : ErroGrupo

    /** O grupo ou o participante não existe. */
    data object NaoEncontrado : ErroGrupo

    /** Esta pessoa já revelou o seu amigo: só se revela uma vez (RN5, RN8). */
    data object JaRevelado : ErroGrupo

    /** O local da troca passou de [TAMANHO_MAXIMO_DO_LOCAL] caracteres (a tela recorta o campo; o domínio recusa). */
    data object LocalInvalido : ErroGrupo

    /** O valor sugerido da troca não é maior que zero ou passa de R$ 99.999. */
    data object ValorInvalido : ErroGrupo

    /** A gravação falhou. O documento anterior continua intacto. */
    data object FalhaAoSalvar : ErroGrupo
}
