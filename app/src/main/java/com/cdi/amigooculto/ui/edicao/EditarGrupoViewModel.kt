package com.cdi.amigooculto.ui.edicao

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.domain.DetalhesTroca
import com.cdi.amigooculto.domain.Dinheiro
import com.cdi.amigooculto.domain.ErroEdicao
import com.cdi.amigooculto.domain.FalhaArmazenamento
import com.cdi.amigooculto.domain.Grupo
import com.cdi.amigooculto.domain.GrupoRepositorio
import com.cdi.amigooculto.domain.Nomes
import com.cdi.amigooculto.domain.Participante
import com.cdi.amigooculto.domain.RascunhoGrupo
import com.cdi.amigooculto.domain.RegrasGrupo
import com.cdi.amigooculto.domain.RestricaoExibida
import com.cdi.amigooculto.domain.ResultadoEdicao
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.Clock
import java.time.LocalDate
import java.time.LocalTime

enum class ErroNomeGrupo { OBRIGATORIO }

data class DialogoRestricao(
    val quem: String? = null,
    val naoPodeTirar: String? = null,
    val nosDoisSentidos: Boolean = true,
    val erro: ErroEdicao? = null,
) {
    val podeConfirmar: Boolean get() = quem != null && naoPodeTirar != null && quem != naoPodeTirar
}

data class DialogoRenomear(val id: String, val texto: String, val erro: ErroEdicao? = null)

data class EditarGrupoUiState(
    val carregando: Boolean = true,
    val indisponivel: Boolean = false,
    val novo: Boolean = true,
    val nome: String = "",
    val erroNome: ErroNomeGrupo? = null,
    val data: LocalDate? = null,
    val hora: LocalTime? = null,
    val local: String = "",
    val valor: String = "",
    val erroValor: Boolean = false,
    val participantes: List<Participante> = emptyList(),
    val novoParticipante: String = "",
    val erroNovoParticipante: ErroEdicao? = null,
    val restricoes: List<RestricaoExibida> = emptyList(),
    val dialogoRestricao: DialogoRestricao? = null,
    val dialogoRenomear: DialogoRenomear? = null,
    val confirmarApagarSorteio: Boolean = false,
    val confirmarDescarte: Boolean = false,
    val salvando: Boolean = false,
    val erroSalvar: Boolean = false,
    /** Preenchido quando o grupo foi salvo: a tela usa para navegar. */
    val salvoId: String? = null,
    /** Preenchido quando o usuário decidiu sair sem salvar. */
    val saiu: Boolean = false,
) {
    fun nomeDe(id: String): String = participantes.firstOrNull { it.id == id }?.nome.orEmpty()
}

/** Criação (grupoId nulo) e edição de um grupo. */
class EditarGrupoViewModel(
    private val grupoId: String?,
    private val repositorio: GrupoRepositorio,
    private val relogio: Clock,
    private val gerarId: () -> String,
) : ViewModel() {

    private val _estado = MutableStateFlow(EditarGrupoUiState(carregando = grupoId != null, novo = grupoId == null))
    val estado: StateFlow<EditarGrupoUiState> = _estado.asStateFlow()

    private var original: Grupo? = null
    private var rascunho = RascunhoGrupo()
    private var formularioInicial = Formulario()

    init {
        if (grupoId != null) carregar(grupoId)
    }

    // region Campos do grupo

    fun alterarNome(texto: String) = _estado.update {
        it.copy(nome = texto.take(RegrasGrupo.MAX_NOME_GRUPO), erroNome = null)
    }

    fun alterarData(data: LocalDate?) = _estado.update { it.copy(data = data, hora = if (data == null) null else it.hora) }

    fun alterarHora(hora: LocalTime?) = _estado.update { it.copy(hora = hora) }

    fun alterarLocal(texto: String) = _estado.update { it.copy(local = texto.take(RegrasGrupo.MAX_LOCAL)) }

    fun alterarValor(texto: String) = _estado.update {
        it.copy(valor = texto.filter { c -> c.isDigit() || c == ',' || c == '.' }.take(MAX_VALOR), erroValor = false)
    }

    // endregion

    // region Participantes

    fun alterarNovoParticipante(texto: String) = _estado.update {
        it.copy(novoParticipante = texto.take(RegrasGrupo.MAX_NOME_PARTICIPANTE), erroNovoParticipante = null)
    }

    /** Devolve true se a pessoa foi adicionada. */
    fun adicionarParticipante(): Boolean {
        return when (val r = rascunho.adicionarParticipante(gerarId(), _estado.value.novoParticipante)) {
            is ResultadoEdicao.Ok -> {
                aplicar(r.rascunho)
                _estado.update { it.copy(novoParticipante = "", erroNovoParticipante = null) }
                true
            }
            is ResultadoEdicao.Erro -> {
                _estado.update { it.copy(erroNovoParticipante = r.erro) }
                false
            }
        }
    }

    fun removerParticipante(id: String) = aplicar(rascunho.removerParticipante(id))

    fun abrirRenomear(id: String) {
        val pessoa = rascunho.participantes.firstOrNull { it.id == id } ?: return
        _estado.update { it.copy(dialogoRenomear = DialogoRenomear(id, pessoa.nome)) }
    }

    fun alterarTextoRenomear(texto: String) = _estado.update {
        it.copy(dialogoRenomear = it.dialogoRenomear?.copy(texto = texto.take(RegrasGrupo.MAX_NOME_PARTICIPANTE), erro = null))
    }

    fun confirmarRenomear() {
        val dialogo = _estado.value.dialogoRenomear ?: return
        when (val r = rascunho.renomearParticipante(dialogo.id, dialogo.texto)) {
            is ResultadoEdicao.Ok -> {
                aplicar(r.rascunho)
                _estado.update { it.copy(dialogoRenomear = null) }
            }
            is ResultadoEdicao.Erro -> _estado.update { it.copy(dialogoRenomear = dialogo.copy(erro = r.erro)) }
        }
    }

    fun fecharRenomear() = _estado.update { it.copy(dialogoRenomear = null) }

    // endregion

    // region Restrições

    fun abrirRestricao() = _estado.update { it.copy(dialogoRestricao = DialogoRestricao()) }

    fun alterarRestricao(dialogo: DialogoRestricao) = _estado.update { it.copy(dialogoRestricao = dialogo.copy(erro = null)) }

    fun confirmarRestricao() {
        val dialogo = _estado.value.dialogoRestricao ?: return
        val quem = dialogo.quem ?: return
        val alvo = dialogo.naoPodeTirar ?: return
        when (val r = rascunho.adicionarRestricao(quem, alvo, dialogo.nosDoisSentidos)) {
            is ResultadoEdicao.Ok -> {
                aplicar(r.rascunho)
                _estado.update { it.copy(dialogoRestricao = null) }
            }
            is ResultadoEdicao.Erro -> _estado.update { it.copy(dialogoRestricao = dialogo.copy(erro = r.erro)) }
        }
    }

    fun fecharRestricao() = _estado.update { it.copy(dialogoRestricao = null) }

    fun removerRestricao(item: RestricaoExibida) = aplicar(rascunho.removerRestricao(item))

    // endregion

    // region Salvar e sair

    fun salvar() {
        if (_estado.value.salvando) return
        if (_estado.value.novoParticipante.isNotBlank() && !adicionarParticipante()) return

        val atual = _estado.value
        val nomeLimpo = Nomes.limpar(atual.nome)
        val valor = atual.valor.takeIf { it.isNotBlank() }?.let { Dinheiro.lerReais(it) }
        val erroValor = atual.valor.isNotBlank() && valor == null
        if (nomeLimpo.isEmpty() || erroValor) {
            _estado.update {
                it.copy(erroNome = if (nomeLimpo.isEmpty()) ErroNomeGrupo.OBRIGATORIO else null, erroValor = erroValor)
            }
            return
        }
        if (original?.alteracaoInvalidaSorteio(rascunho) == true) {
            _estado.update { it.copy(confirmarApagarSorteio = true) }
            return
        }
        gravar()
    }

    fun confirmarApagarSorteio() {
        _estado.update { it.copy(confirmarApagarSorteio = false) }
        gravar()
    }

    fun cancelarApagarSorteio() = _estado.update { it.copy(confirmarApagarSorteio = false) }

    fun erroSalvarExibido() = _estado.update { it.copy(erroSalvar = false) }

    /** Chamado pelo botão voltar: pede confirmação se houver mudanças não salvas. */
    fun voltar() = _estado.update {
        if (temAlteracoes()) it.copy(confirmarDescarte = true) else it.copy(saiu = true)
    }

    fun descartar() = _estado.update { it.copy(confirmarDescarte = false, saiu = true) }

    fun continuarEditando() = _estado.update { it.copy(confirmarDescarte = false) }

    fun temAlteracoes(): Boolean = formularioAtual() != formularioInicial

    // endregion

    private fun gravar() {
        val atual = _estado.value
        val detalhes = DetalhesTroca(
            data = atual.data,
            hora = atual.hora.takeIf { atual.data != null },
            local = atual.local.trim(),
            valorSugeridoCentavos = atual.valor.takeIf { it.isNotBlank() }?.let { Dinheiro.lerReais(it) },
        )
        val congelado = rascunho
        _estado.update { it.copy(salvando = true) }
        viewModelScope.launch {
            try {
                val id = if (grupoId == null) {
                    val novo = Grupo(id = gerarId(), nome = "", criadoEm = relogio.instant()).editado(atual.nome, detalhes, congelado)
                    repositorio.salvar(novo)
                    novo.id
                } else {
                    repositorio.atualizar(grupoId) { it.editado(atual.nome, detalhes, congelado) }?.id
                }
                _estado.update {
                    if (id == null) it.copy(salvando = false, indisponivel = true) else it.copy(salvando = false, salvoId = id)
                }
            } catch (_: FalhaArmazenamento) {
                _estado.update { it.copy(salvando = false, erroSalvar = true) }
            }
        }
    }

    private fun carregar(id: String) {
        viewModelScope.launch {
            val grupo = try {
                repositorio.observarGrupo(id).first()
            } catch (_: FalhaArmazenamento) {
                null
            }
            if (grupo == null) {
                _estado.update { it.copy(carregando = false, indisponivel = true) }
                return@launch
            }
            original = grupo
            rascunho = RascunhoGrupo(grupo.participantes, grupo.restricoes)
            _estado.update {
                it.copy(
                    carregando = false,
                    nome = grupo.nome,
                    data = grupo.detalhes.data,
                    hora = grupo.detalhes.hora,
                    local = grupo.detalhes.local,
                    valor = grupo.detalhes.valorSugeridoCentavos?.let(Dinheiro::paraEdicao).orEmpty(),
                    participantes = rascunho.participantes,
                    restricoes = rascunho.restricoesExibidas(),
                )
            }
            formularioInicial = formularioAtual()
        }
    }

    private fun aplicar(novo: RascunhoGrupo) {
        rascunho = novo
        _estado.update { it.copy(participantes = novo.participantes, restricoes = novo.restricoesExibidas()) }
    }

    /** O que conta como "alteração" para avisar antes de sair. */
    private data class Formulario(
        val nome: String = "",
        val data: LocalDate? = null,
        val hora: LocalTime? = null,
        val local: String = "",
        val valor: String = "",
        val novoParticipante: String = "",
        val rascunho: RascunhoGrupo = RascunhoGrupo(),
    )

    private fun formularioAtual() = _estado.value.let {
        Formulario(it.nome.trim(), it.data, it.hora, it.local.trim(), it.valor, it.novoParticipante.trim(), rascunho)
    }

    private companion object {
        const val MAX_VALOR = 15
    }
}
