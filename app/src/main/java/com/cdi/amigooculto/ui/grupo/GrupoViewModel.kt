package com.cdi.amigooculto.ui.grupo

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.domain.DetalhesTroca
import com.cdi.amigooculto.domain.FalhaArmazenamento
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.GrupoRepositorio
import com.cdi.amigooculto.domain.RascunhoGrupo
import com.cdi.amigooculto.domain.RealizarSorteio
import com.cdi.amigooculto.domain.RegrasGrupo
import com.cdi.amigooculto.domain.ResultadoSorteio
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Instant

/** O que a tela do grupo mostra. Nunca inclui os pares do sorteio. */
data class DetalheGrupo(
    val nome: String,
    val detalhes: DetalhesTroca,
    val participantes: List<ParticipanteDetalhe>,
    val restricoes: List<RestricaoNomes>,
    val sorteadoEm: Instant?,
) {
    val sorteado: Boolean get() = sorteadoEm != null
    val vistos: Int get() = participantes.count { it.jaViu }
    val faltamParaSortear: Int get() = (RegrasGrupo.MIN_PARTICIPANTES - participantes.size).coerceAtLeast(0)
}

data class ParticipanteDetalhe(val id: String, val nome: String, val jaViu: Boolean)

data class RestricaoNomes(val quem: String, val naoPodeTirar: String, val mutua: Boolean)

enum class AvisoGrupo { SORTEIO_FEITO, ERRO_SALVAR }

sealed interface GrupoUiState {
    data object Carregando : GrupoUiState
    data object ErroLeitura : GrupoUiState
    data object NaoEncontrado : GrupoUiState
    data object Excluido : GrupoUiState
    data class Pronto(
        val grupo: DetalheGrupo,
        val sorteando: Boolean = false,
        val falhaSorteio: String? = null,
        val aviso: AvisoGrupo? = null,
    ) : GrupoUiState
}

class GrupoViewModel(
    private val grupoId: String,
    private val repositorio: GrupoRepositorio,
    private val realizarSorteio: RealizarSorteio,
) : ViewModel() {

    private val _estado = MutableStateFlow<GrupoUiState>(GrupoUiState.Carregando)
    val estado: StateFlow<GrupoUiState> = _estado.asStateFlow()

    private var observacao: Job? = null
    private var excluido = false

    init {
        observar()
    }

    fun tentarDeNovo() = observar()

    fun sortear() {
        val atual = _estado.value as? GrupoUiState.Pronto ?: return
        if (atual.sorteando) return
        _estado.value = atual.copy(sorteando = true, falhaSorteio = null)
        viewModelScope.launch {
            val resultado = try {
                realizarSorteio(grupoId)
            } catch (_: FalhaArmazenamento) {
                null
            }
            atualizarPronto {
                when (resultado) {
                    null -> it.copy(sorteando = false, aviso = AvisoGrupo.ERRO_SALVAR)
                    is ResultadoSorteio.Falha -> it.copy(sorteando = false, falhaSorteio = resultado.motivo)
                    is ResultadoSorteio.Sucesso -> it.copy(sorteando = false, aviso = AvisoGrupo.SORTEIO_FEITO)
                }
            }
        }
    }

    fun excluir() {
        viewModelScope.launch {
            try {
                excluido = true
                repositorio.excluir(grupoId)
                observacao?.cancel()
                _estado.value = GrupoUiState.Excluido
            } catch (_: FalhaArmazenamento) {
                excluido = false
                atualizarPronto { it.copy(aviso = AvisoGrupo.ERRO_SALVAR) }
            }
        }
    }

    fun avisoExibido() = atualizarPronto { it.copy(aviso = null) }

    fun fecharFalha() = atualizarPronto { it.copy(falhaSorteio = null) }

    private fun atualizarPronto(transformar: (GrupoUiState.Pronto) -> GrupoUiState.Pronto) {
        _estado.update { if (it is GrupoUiState.Pronto) transformar(it) else it }
    }

    private fun observar() {
        observacao?.cancel()
        _estado.value = GrupoUiState.Carregando
        observacao = viewModelScope.launch {
            repositorio.observarGrupo(grupoId)
                .catch { erro ->
                    if (erro !is FalhaArmazenamento) throw erro
                    _estado.value = GrupoUiState.ErroLeitura
                }
                .collect { grupo ->
                    if (excluido) return@collect
                    _estado.update { anterior ->
                        when {
                            grupo == null -> GrupoUiState.NaoEncontrado
                            anterior is GrupoUiState.Pronto -> anterior.copy(grupo = detalhar(grupo))
                            else -> GrupoUiState.Pronto(detalhar(grupo))
                        }
                    }
                }
        }
    }

    private fun detalhar(grupo: Grupo): DetalheGrupo {
        val nomes = grupo.participantes.associate { it.id to it.nome }
        val sorteio = grupo.sorteio
        return DetalheGrupo(
            nome = grupo.nome,
            detalhes = grupo.detalhes,
            participantes = grupo.participantes.map {
                ParticipanteDetalhe(it.id, it.nome, jaViu = sorteio?.revelacoes?.containsKey(it.id) == true)
            },
            restricoes = RascunhoGrupo(grupo.participantes, grupo.restricoes).restricoesExibidas().mapNotNull {
                val quem = nomes[it.quem] ?: return@mapNotNull null
                val alvo = nomes[it.naoPodeTirar] ?: return@mapNotNull null
                RestricaoNomes(quem, alvo, it.mutua)
            },
            sorteadoEm = sorteio?.realizadoEm,
        )
    }
}
