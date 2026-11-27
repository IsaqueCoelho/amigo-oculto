package com.cdi.amigooculto.ui.revelacao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.domain.ControleTentativas
import com.cdi.amigooculto.domain.FalhaArmazenamento
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.GrupoRepositorio
import com.cdi.amigooculto.domain.ProtetorPin
import com.cdi.amigooculto.domain.RegistrarRevelacao
import com.cdi.amigooculto.domain.SituacaoRevelacao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock

data class PessoaRevelacao(val id: String, val nome: String, val situacao: SituacaoRevelacao)

enum class MotivoIndisponivel { ERRO_LEITURA, GRUPO_INEXISTENTE, SEM_SORTEIO }

enum class ErroPin { INCOMPLETO, NAO_CONFERE, INCORRETO, BLOQUEADO }

enum class AvisoRevelacao { PIN_SALVO, ERRO_SALVAR }

data class CriacaoPin(val pin: String = "", val confirmacao: String = "", val erro: ErroPin? = null)

sealed interface RevelacaoUiState {
    data object Carregando : RevelacaoUiState
    data class Indisponivel(val motivo: MotivoIndisponivel) : RevelacaoUiState

    /** Lista para cada pessoa tocar no próprio nome. */
    data class Escolha(
        val nomeGrupo: String,
        val pessoas: List<PessoaRevelacao>,
        val aviso: AvisoRevelacao? = null,
    ) : RevelacaoUiState {
        val vistos: Int get() = pessoas.count { it.situacao != SituacaoRevelacao.NAO_VIU }
        val todosViram: Boolean get() = pessoas.isNotEmpty() && vistos == pessoas.size
    }

    data class Confirmacao(val pessoa: PessoaRevelacao, val registrando: Boolean = false) : RevelacaoUiState

    /** A pessoa já viu e não criou PIN: não dá para rever. */
    data class JaViu(val pessoa: PessoaRevelacao) : RevelacaoUiState

    data class PedirPin(
        val pessoa: PessoaRevelacao,
        val pin: String = "",
        val erro: ErroPin? = null,
        val tentativasRestantes: Int? = null,
        val segundosBloqueio: Long = 0,
    ) : RevelacaoUiState

    /** Único estado que carrega o nome sorteado. */
    data class Raspadinha(
        val pessoa: PessoaRevelacao,
        val tirado: String,
        val revelado: Boolean = false,
        val criacaoPin: CriacaoPin? = null,
        val aviso: AvisoRevelacao? = null,
    ) : RevelacaoUiState {
        val temPin: Boolean get() = pessoa.situacao == SituacaoRevelacao.VIU_COM_PIN
    }
}

/**
 * Passa-e-revela. O estado público é derivado de duas fontes: o grupo salvo e a etapa em que a tela está.
 * Assim, qualquer mudança no grupo (ex.: sorteio refeito) é refletida na hora.
 */
class RevelacaoViewModel(
    private val grupoId: String,
    private val repositorio: GrupoRepositorio,
    private val registrar: RegistrarRevelacao,
    private val relogio: Clock,
    /**
     * Erros de PIN por pessoa. Vem de fora (escopo do app) para que sair e voltar à tela
     * não zere o bloqueio e facilite adivinhar o PIN de outra pessoa.
     */
    private val tentativas: MutableMap<String, ControleTentativas> = mutableMapOf(),
) : ViewModel() {

    private sealed interface Etapa {
        data class Escolha(val aviso: AvisoRevelacao? = null) : Etapa
        data class Confirmacao(val id: String, val registrando: Boolean = false) : Etapa
        data class JaViu(val id: String) : Etapa
        data class PedirPin(val id: String, val pin: String = "", val erro: ErroPin? = null, val restantes: Int? = null, val segundos: Long = 0) : Etapa
        data class Raspadinha(val id: String, val revelado: Boolean = false, val criacaoPin: CriacaoPin? = null, val aviso: AvisoRevelacao? = null) : Etapa
    }

    private val etapa = MutableStateFlow<Etapa>(Etapa.Escolha())
    private val _estado = MutableStateFlow<RevelacaoUiState>(RevelacaoUiState.Carregando)
    val estado: StateFlow<RevelacaoUiState> = _estado.asStateFlow()

    private var grupoAtual: Grupo? = null

    init {
        viewModelScope.launch {
            combine(repositorio.observarGrupo(grupoId), etapa, ::montar)
                .catch { erro ->
                    if (erro !is FalhaArmazenamento) throw erro
                    emit(RevelacaoUiState.Indisponivel(MotivoIndisponivel.ERRO_LEITURA))
                }
                .collect { _estado.value = it }
        }
    }

    fun escolher(id: String) = etapa.update { if (it is Etapa.Escolha) Etapa.Confirmacao(id) else it }

    /** "Sim, sou eu". Na primeira vez, registra que a pessoa viu antes de mostrar qualquer coisa. */
    fun confirmarIdentidade() {
        val atual = _estado.value as? RevelacaoUiState.Confirmacao ?: return
        if (atual.registrando) return
        val pessoa = atual.pessoa
        when (pessoa.situacao) {
            SituacaoRevelacao.VIU_SEM_PIN -> etapa.value = Etapa.JaViu(pessoa.id)
            SituacaoRevelacao.VIU_COM_PIN -> etapa.value = Etapa.PedirPin(pessoa.id)
            SituacaoRevelacao.NAO_VIU -> {
                etapa.value = Etapa.Confirmacao(pessoa.id, registrando = true)
                viewModelScope.launch {
                    val proxima = try {
                        registrar.marcarVisto(grupoId, pessoa.id)
                        Etapa.Raspadinha(pessoa.id)
                    } catch (_: FalhaArmazenamento) {
                        Etapa.Escolha(AvisoRevelacao.ERRO_SALVAR)
                    }
                    // Se a tela foi escondida enquanto gravava, não mostra o resultado.
                    etapa.update { if (it == Etapa.Confirmacao(pessoa.id, registrando = true)) proxima else it }
                }
            }
        }
    }

    /** Volta para a lista sem mostrar nada. Também usado quando o app vai para segundo plano. */
    fun esconder() {
        etapa.value = Etapa.Escolha()
    }

    fun avisoExibido() = etapa.update {
        when (it) {
            is Etapa.Escolha -> it.copy(aviso = null)
            is Etapa.Raspadinha -> it.copy(aviso = null)
            else -> it
        }
    }

    // region PIN para rever

    fun alterarPin(texto: String) = etapa.update {
        if (it is Etapa.PedirPin) it.copy(pin = soDigitos(texto), erro = null) else it
    }

    fun verificarPin() {
        val atual = etapa.value as? Etapa.PedirPin ?: return
        val agora = relogio.instant()
        val chave = "$grupoId/${atual.id}"
        val controle = tentativas[chave] ?: ControleTentativas()
        if (controle.bloqueado(agora)) {
            etapa.value = atual.copy(pin = "", erro = ErroPin.BLOQUEADO, segundos = controle.segundosRestantes(agora))
            return
        }
        if (!ProtetorPin.valido(atual.pin)) {
            etapa.value = atual.copy(erro = ErroPin.INCOMPLETO)
            return
        }
        val protegido = grupoAtual?.sorteio?.revelacoes?.get(atual.id)?.pin
        if (protegido != null && ProtetorPin.confere(atual.pin, protegido)) {
            tentativas.remove(chave)
            etapa.value = Etapa.Raspadinha(atual.id)
            return
        }
        val novo = controle.comErro(agora)
        tentativas[chave] = novo
        etapa.value = if (novo.bloqueado(agora)) {
            atual.copy(pin = "", erro = ErroPin.BLOQUEADO, segundos = novo.segundosRestantes(agora), restantes = null)
        } else {
            atual.copy(pin = "", erro = ErroPin.INCORRETO, restantes = novo.tentativasRestantes())
        }
    }

    // endregion

    // region Raspadinha

    fun revelar() = etapa.update { if (it is Etapa.Raspadinha) it.copy(revelado = true) else it }

    fun abrirCriacaoPin() = etapa.update {
        if (it is Etapa.Raspadinha && it.revelado) it.copy(criacaoPin = CriacaoPin()) else it
    }

    fun alterarCriacaoPin(pin: String, confirmacao: String) = etapa.update {
        if (it is Etapa.Raspadinha && it.criacaoPin != null) {
            it.copy(criacaoPin = CriacaoPin(soDigitos(pin), soDigitos(confirmacao)))
        } else {
            it
        }
    }

    fun fecharCriacaoPin() = etapa.update { if (it is Etapa.Raspadinha) it.copy(criacaoPin = null) else it }

    fun salvarPin() {
        val atual = etapa.value as? Etapa.Raspadinha ?: return
        val criacao = atual.criacaoPin ?: return
        val erro = when {
            !ProtetorPin.valido(criacao.pin) -> ErroPin.INCOMPLETO
            criacao.pin != criacao.confirmacao -> ErroPin.NAO_CONFERE
            else -> null
        }
        if (erro != null) {
            etapa.value = atual.copy(criacaoPin = criacao.copy(erro = erro))
            return
        }
        viewModelScope.launch {
            val aviso = try {
                registrar.definirPin(grupoId, atual.id, criacao.pin)
                AvisoRevelacao.PIN_SALVO
            } catch (_: FalhaArmazenamento) {
                AvisoRevelacao.ERRO_SALVAR
            }
            etapa.update { if (it is Etapa.Raspadinha && it.id == atual.id) it.copy(criacaoPin = null, aviso = aviso) else it }
        }
    }

    // endregion

    private fun montar(grupo: Grupo?, etapa: Etapa): RevelacaoUiState {
        grupoAtual = grupo
        if (grupo == null) return RevelacaoUiState.Indisponivel(MotivoIndisponivel.GRUPO_INEXISTENTE)
        val sorteio = grupo.sorteio ?: return RevelacaoUiState.Indisponivel(MotivoIndisponivel.SEM_SORTEIO)
        val pessoas = grupo.participantes.filter { it.id in sorteio.pares }.map {
            PessoaRevelacao(it.id, it.nome, sorteio.situacao(it.id))
        }
        fun pessoa(id: String) = pessoas.firstOrNull { it.id == id }
        val escolha = RevelacaoUiState.Escolha(grupo.nome, pessoas)

        return when (etapa) {
            is Etapa.Escolha -> escolha.copy(aviso = etapa.aviso)
            is Etapa.Confirmacao -> pessoa(etapa.id)?.let { RevelacaoUiState.Confirmacao(it, etapa.registrando) } ?: escolha
            is Etapa.JaViu -> pessoa(etapa.id)?.let { RevelacaoUiState.JaViu(it) } ?: escolha
            is Etapa.PedirPin -> pessoa(etapa.id)?.let {
                RevelacaoUiState.PedirPin(it, etapa.pin, etapa.erro, etapa.restantes, etapa.segundos)
            } ?: escolha
            is Etapa.Raspadinha -> {
                val p = pessoa(etapa.id)
                val tirado = sorteio.pares[etapa.id]?.let { grupo.participante(it)?.nome }
                if (p == null || tirado == null) {
                    escolha
                } else {
                    RevelacaoUiState.Raspadinha(p, tirado, etapa.revelado, etapa.criacaoPin, etapa.aviso)
                }
            }
        }
    }

    private fun soDigitos(texto: String) = texto.filter { it in '0'..'9' }.take(ProtetorPin.TAMANHO)
}
