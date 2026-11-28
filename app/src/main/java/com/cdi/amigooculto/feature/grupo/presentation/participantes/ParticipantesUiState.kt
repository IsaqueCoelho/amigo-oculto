package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.compose.runtime.Immutable
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.Restricao
import com.cdi.amigooculto.feature.grupo.domain.LIMITE_DE_PARTICIPANTES
import com.cdi.amigooculto.feature.grupo.domain.MINIMO_PARA_SORTEAR
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.presentation.DuplaUi

/** Em que ponto o grupo está, como a tela o mostra: monta a lista, acompanha a passagem ou terminou. */
enum class EtapaDoGrupo { Montando, Sorteado, Concluido }

/**
 * Uma pessoa da lista. [revelou] só diz se já tirou o seu amigo e [comPin] se criou PIN para rever (público como o
 * "revelou", RN14): nunca quem ele tirou (ADR-4), nem o PIN, nem o hash.
 */
@Immutable
data class ParticipanteUi(val id: String, val nome: String, val revelou: Boolean, val comPin: Boolean = false)

/** O que está errado no campo de nome (a mensagem é da tela; a regra é do domínio). */
sealed interface ErroDoCampo {
    data object Vazio : ErroDoCampo

    /** O nome [nome] já está no grupo (o texto do item existente, sem diferenciar caixa nem espaços). */
    data class Repetido(val nome: String) : ErroDoCampo

    data object Limite : ErroDoCampo
}

/** O item existente que pisca quando se tenta repetir o nome; [serial] faz piscar de novo na tentativa seguinte. */
@Immutable
data class DestaqueDoItem(val id: String, val serial: Int)

/**
 * Quem acabou de sair da lista, para o "Desfazer" do snackbar; [serial] distingue duas remoções seguidas. [restricoes]
 * são as duplas que saíram com a pessoa (o "Desfazer" as devolve) e [duplasCom] os nomes de quem formava dupla com ela,
 * A→Z, para o aviso "Ana saiu do grupo e da dupla com Beto.".
 */
@Immutable
data class RemocaoDesfazivel(
    val participante: Participante,
    val posicao: Int,
    val serial: Int,
    val restricoes: List<Restricao> = emptyList(),
    val duplasCom: List<String> = emptyList(),
)

/** O sheet "Editar nome" (tela 4): o nome atual, o texto em edição e o que deu errado. */
@Immutable
data class EdicaoDeNome(
    val id: String,
    val original: String,
    val texto: String,
    val erro: ErroDoCampo? = null,
    val falhaAoSalvar: Boolean = false,
) {
    val mudou: Boolean get() = texto != original
}

/**
 * O estado da tela Grupo (tela 3). Só tem o que o modelo de leitura `Grupo` já mostra: nomes, quem revelou e
 * contagens. Nenhum campo é par, seed ou "quem tirou quem" (ADR-4), em nenhuma etapa. Os campos [abrirPassagem]
 * são eventos de uma vez, consumidos pela tela.
 */
@Immutable
data class ParticipantesUiState(
    val carregando: Boolean = true,
    val naoEncontrado: Boolean = false,
    val nomeDoGrupo: String = "",
    /** Data, local e valor sugerido da troca, se já foram combinados (públicos; o `toString` deles é redigido). */
    val troca: Troca? = null,
    val etapa: EtapaDoGrupo = EtapaDoGrupo.Montando,
    /** Montando: o mais recente em cima. Sorteado e Concluído: A→Z. */
    val participantes: List<ParticipanteUi> = emptyList(),
    val revelaram: Int = 0,
    val campo: String = "",
    val erroDoCampo: ErroDoCampo? = null,
    val destaque: DestaqueDoItem? = null,
    val recemAdicionado: String? = null,
    val confirmarSorteio: Boolean = false,
    val sorteando: Boolean = false,
    val motivoDaFalhaDoSorteio: String? = null,
    val falhaAoSalvar: Boolean = false,
    val edicao: EdicaoDeNome? = null,
    val remocao: RemocaoDesfazivel? = null,
    val abrirPassagem: Boolean = false,
    /** As duplas que não se tiram, a mais recente primeiro: o resumo da linha "Quem não se tira" (tela 3, item 7). */
    val duplas: List<DuplaUi> = emptyList(),
    /** As duplas travam o sorteio (o domínio disse `Impossivel`): a linha vira aviso e "Sortear" desabilita. */
    val restricoesTravam: Boolean = false,
    /** "Apagar grupo" (TASK-018, tela 12): o diálogo "Apagar o grupo Família 2026?" está aberto. */
    val confirmarApagar: Boolean = false,
    val apagando: Boolean = false,
    /** Evento de uma vez: o grupo foi apagado de verdade; guarda o nome para o aviso em Meus grupos. */
    val grupoApagado: String? = null,
) {
    val total: Int get() = participantes.size

    /** Pelo menos uma pessoa criou PIN: o bloco de status avisa que quem tem PIN pode rever tocando no nome. */
    val temAlguemComPin: Boolean get() = participantes.any { it.comPin }

    val limiteAtingido: Boolean get() = total >= LIMITE_DE_PARTICIPANTES

    /** O grupo ainda não chegou, sumiu ou está sendo sorteado ou apagado: nada de abrir o "Apagar o grupo?". */
    val ocupado: Boolean get() = carregando || naoEncontrado || apagando || sorteando

    /** Quem ainda não revelou, para o aviso do "Apagar grupo": só existe depois do sorteio (Montando: 0). */
    val pendentes: Int get() = if (etapa == EtapaDoGrupo.Sorteado) total - revelaram else 0

    /** Quantas pessoas ainda faltam para poder sortear (0 = pode). */
    val faltam: Int get() = (MINIMO_PARA_SORTEAR - total).coerceAtLeast(0)

    val podeSortear: Boolean
        get() = etapa == EtapaDoGrupo.Montando && faltam == 0 && !restricoesTravam && !sorteando
}
