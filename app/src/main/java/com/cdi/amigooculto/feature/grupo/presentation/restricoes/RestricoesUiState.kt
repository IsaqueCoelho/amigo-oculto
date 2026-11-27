package com.cdi.amigooculto.feature.grupo.presentation.restricoes

import androidx.compose.runtime.Immutable
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.feature.grupo.domain.MINIMO_PARA_SORTEAR
import com.cdi.amigooculto.feature.grupo.presentation.DuplaUi

/** Quantas pessoas formam uma dupla. */
internal const val PESSOAS_DA_DUPLA = 2

/**
 * Uma pessoa na sheet "Quem não deve se tirar?". [posicao] é 1 ou 2 quando ela está marcada (a ordem da escolha) e 0
 * quando não. [jaNaoSeTiram]: já forma dupla com a primeira escolhida (fica desabilitada, com o apoio dizendo o
 * porquê).
 */
@Immutable
data class OpcaoDaDupla(
    val pessoa: Participante,
    val posicao: Int,
    val habilitada: Boolean,
    val jaNaoSeTiram: Boolean,
) {
    val marcada: Boolean get() = posicao > 0
}

/** A sheet aberta: quem foi escolhido, na ordem; [falhaAoSalvar] mostra o aviso com "Tentar de novo" dentro dela. */
@Immutable
data class EscolhaDeDupla(val escolhidas: List<String> = emptyList(), val falhaAoSalvar: Boolean = false) {
    val completa: Boolean get() = escolhidas.size == PESSOAS_DA_DUPLA
}

/** Quem acabou de ser desmarcada, para o "Desfazer" do snackbar; [serial] distingue duas desmarcações seguidas. */
@Immutable
data class DuplaDesmarcada(val dupla: DuplaUi, val serial: Int)

/**
 * O estado da tela 5, "Quem não se tira". Só tem nomes e as duplas que **não podem** se tirar: nenhum campo é par,
 * seed ou resultado do sorteio (T19). Da viabilidade só chega [motivoDoImpossivel], o texto do domínio.
 * [somenteLeitura] vem da situação do grupo (depois do sorteio, D9 = A): sem "Marcar", sem `close`, sem sheet.
 */
@Immutable
data class RestricoesUiState(
    val carregando: Boolean = true,
    val naoEncontrado: Boolean = false,
    val somenteLeitura: Boolean = false,
    /** Todas as pessoas do grupo, de A a Z (a lista da sheet). */
    val participantes: List<Participante> = emptyList(),
    /** As duplas, a mais recente primeiro. */
    val duplas: List<DuplaUi> = emptyList(),
    /** O texto do `Sorteador` quando as duplas travam o sorteio; nulo quando dá para sortear. */
    val motivoDoImpossivel: String? = null,
    val escolha: EscolhaDeDupla? = null,
    /** Os ids da dupla que acabou de entrar na lista, para o destaque do item novo. */
    val recemMarcada: Set<String> = emptySet(),
    val desmarcada: DuplaDesmarcada? = null,
    val falhaAoSalvar: Boolean = false,
) {
    val total: Int get() = participantes.size

    /** Com menos de [MINIMO_PARA_SORTEAR] pessoas ainda não há o que marcar (RN3). */
    val poucos: Boolean get() = total < MINIMO_PARA_SORTEAR

    val podeMarcar: Boolean get() = !somenteLeitura && !poucos

    /**
     * As linhas da sheet, de A a Z. Marcada: sempre habilitada (para desmarcar). Com uma escolhida, quem já forma dupla
     * com ela fica desabilitada ("Já não se tiram"); com duas, as demais.
     */
    fun opcoes(): List<OpcaoDaDupla> {
        val escolhidas = escolha?.escolhidas.orEmpty()
        val primeira = escolhidas.firstOrNull()
        return participantes.map { pessoa ->
            val posicao = escolhidas.indexOf(pessoa.id) + 1
            val jaForma = escolhidas.size == 1 && posicao == 0 && primeira != null &&
                duplas.any { it.forma(primeira, pessoa.id) }
            val completa = escolhidas.size == PESSOAS_DA_DUPLA && posicao == 0
            OpcaoDaDupla(pessoa, posicao, habilitada = !jaForma && !completa, jaNaoSeTiram = jaForma)
        }
    }
}
