package com.cdi.amigooculto.feature.revelacao.presentation.passagem

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.DispensarAvisoDaVez
import com.cdi.amigooculto.feature.revelacao.domain.EtapaDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.ObterPassagem
import com.cdi.amigooculto.feature.revelacao.domain.Passagem
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Os casos de uso da Passagem (todos do domínio da feature; nenhum devolve par). */
class CasosDaPassagem(
    val observarGrupo: ObservarGrupo,
    val obterPassagem: ObterPassagem,
    val dispensarAviso: DispensarAvisoDaVez,
    val avisos: AvisosDaPassagem,
)

/**
 * A Passagem (tela 7): quem ainda não revelou, quem já revelou, o N de M e os avisos (revelação interrompida e "Carla
 * já revelou."). Observa o modelo de leitura do grupo, então a lista se atualiza sozinha quando a pessoa volta da vez.
 * Não guarda nada além de nomes públicos e vive enquanto a Passagem está na pilha.
 */
class PassagemViewModel(private val grupoId: String, private val casos: CasosDaPassagem) : ViewModel() {
    private val _estado = MutableStateFlow(PassagemUiState())
    val estado: StateFlow<PassagemUiState> = _estado.asStateFlow()

    /**
     * A Passagem como a tela a mostrou pela última vez (só nomes públicos). Ao voltar de uma vez a tela começa por ela
     * e só depois passa para a atual: é isso que faz o nome "descer" para "Já revelaram" e a barra avançar (spec, tela
     * 7, *Movimento*).
     */
    var passagemExibida: Passagem? = null
        private set

    private var letreiroJaAceso = false
    private var serial = 0
    private var idDoRecado: String? = null
    private var avisoDispensado: Passagem? = null

    init {
        viewModelScope.launch {
            combine(casos.observarGrupo(grupoId), casos.avisos.jaRevelou) { grupo, jaRevelou -> grupo to jaRevelou }
                .collect { (grupo, jaRevelou) -> aplicar(grupo, jaRevelou) }
        }
    }

    private fun aplicar(grupo: Grupo?, jaRevelou: String?) {
        when (val etapa = casos.obterPassagem(grupo)) {
            EtapaDaPassagem.Indisponivel -> {
                // Grupo refeito (RN10) ou sumido: a Passagem velha, com o "N de M" e o nome antigos, não volta à tela.
                passagemExibida = null
                _estado.update { it.copy(carregando = false, passagem = null, destino = DestinoDaPassagem.Grupo) }
            }

            is EtapaDaPassagem.Concluida ->
                _estado.update { it.copy(carregando = false, passagem = null, destino = DestinoDaPassagem.Fim) }

            is EtapaDaPassagem.EmCurso -> {
                val passagem = etapa.passagem.semOAvisoDispensado()
                val recado = recadoDe(passagem, jaRevelou)
                _estado.update {
                    it.copy(
                        carregando = false,
                        passagem = passagem,
                        acenderLetreiro = passagem.primeiraVez && !letreiroJaAceso,
                        recado = recado ?: it.recado,
                        destino = null,
                    )
                }
            }
        }
    }

    /** Um recado novo, se [jaRevelou] é de alguém deste grupo e ainda não virou recado; o mesmo id não repete. */
    private fun recadoDe(passagem: Passagem, jaRevelou: String?): RecadoJaRevelou? {
        if (jaRevelou == null) {
            idDoRecado = null
            return null
        }
        val pessoa = (passagem.pendentes + passagem.reveladas).firstOrNull { it.id == jaRevelou }
        return pessoa?.takeIf { jaRevelou != idDoRecado }?.let {
            idDoRecado = jaRevelou
            RecadoJaRevelou(it.nome, ++serial)
        }
    }

    /** O aviso de interrupção que a pessoa já dispensou não volta enquanto o sinal for o mesmo. */
    private fun Passagem.semOAvisoDispensado(): Passagem =
        if (interrupcao != null && interrupcao == avisoDispensado?.interrupcao) copy(interrupcao = null) else this

    /** A tela já tem o letreiro aceso (primeira vez): ele não acende de novo quando a pessoa voltar. */
    fun letreiroAceso() {
        letreiroJaAceso = true
        _estado.update { it.copy(acenderLetreiro = false) }
    }

    /** A tela mostrou a Passagem [passagem]: guarda para a volta de uma vez. */
    fun passagemMostrada(passagem: Passagem) {
        passagemExibida = passagem
    }

    /** "Entendi" no aviso de revelação interrompida: some na hora e o sinal é apagado do grupo. */
    fun dispensarAviso() {
        val atual = _estado.value.passagem ?: return
        if (atual.interrupcao == null) return
        avisoDispensado = atual
        _estado.update { it.copy(passagem = atual.copy(interrupcao = null)) }
        viewModelScope.launch { casos.dispensarAviso(grupoId) }
    }

    /** O snackbar do recado [serial] já foi mostrado: não aparece de novo, nem depois de girar a tela. */
    fun recadoMostrado(serial: Int) {
        if (_estado.value.recado?.serial != serial) return
        _estado.update { it.copy(recado = null) }
        idDoRecado?.let { casos.avisos.recadoMostrado(it) }
    }

    /** A tela já atendeu o [destino]. */
    fun destinoAtendido() = _estado.update { it.copy(destino = null) }
}
