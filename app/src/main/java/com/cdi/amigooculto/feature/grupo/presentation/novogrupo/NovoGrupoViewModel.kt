package com.cdi.amigooculto.feature.grupo.presentation.novogrupo

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.CriarGrupo
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.NomeNormalizado
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_NOME
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/**
 * O estado de "Novo grupo" (tela 2, W1: só o campo Nome). [grupoCriado] é um evento de uma vez: a tela abre o Grupo
 * (substituindo esta tela na pilha) e avisa o ViewModel.
 */
@Immutable
data class NovoGrupoUiState(
    val nome: String = "",
    val erroDoNome: Boolean = false,
    val salvando: Boolean = false,
    val falhaAoSalvar: Boolean = false,
    val confirmarDescarte: Boolean = false,
    val grupoCriado: String? = null,
) {
    /** Há texto que valha guardar: o que sobra do nome depois da limpeza do domínio não é vazio. */
    val temTexto: Boolean get() = NomeNormalizado.de(nome) != null

    val podeCriar: Boolean get() = temTexto && !salvando
}

/**
 * "Novo grupo": o nome digitado fica sempre no campo (nenhum erro o apaga); o domínio limpa e valida o nome, e a
 * tela só mostra o que ele devolve. O campo recorta o texto no máximo do domínio, para quem digita ver o contador
 * em vez de perder letras na hora de criar.
 */
class NovoGrupoViewModel(private val criarGrupo: CriarGrupo) : ViewModel() {
    private val _estado = MutableStateFlow(NovoGrupoUiState())
    val estado: StateFlow<NovoGrupoUiState> = _estado.asStateFlow()

    fun mudarNome(texto: String) = _estado.update {
        it.copy(nome = texto.take(TAMANHO_MAXIMO_DO_NOME), erroDoNome = false, falhaAoSalvar = false)
    }

    /** O campo perdeu o foco: só com espaços o nome é inválido e o erro aparece (validação ao sair, nunca a cada tecla). */
    fun aoSairDoCampo() = _estado.update {
        it.copy(erroDoNome = it.nome.isNotEmpty() && !it.temTexto)
    }

    fun criar() {
        val atual = _estado.value
        if (!atual.podeCriar) return
        _estado.update { it.copy(salvando = true, falhaAoSalvar = false) }
        viewModelScope.launch {
            when (val resultado = criarGrupo(atual.nome)) {
                is ResultadoGrupo.Ok -> _estado.update { it.copy(salvando = false, grupoCriado = resultado.valor) }

                is ResultadoGrupo.Erro -> _estado.update {
                    when (resultado.erro) {
                        ErroGrupo.NomeVazio -> it.copy(salvando = false, erroDoNome = true)
                        else -> it.copy(salvando = false, falhaAoSalvar = true)
                    }
                }
            }
        }
    }

    /** A tela já abriu o Grupo criado. */
    fun grupoAberto() = _estado.update { it.copy(grupoCriado = null) }

    /** ✕ ou Voltar com texto digitado: pergunta antes de descartar. Devolve `true` se já pode sair. */
    fun pedirSaida(): Boolean {
        if (!_estado.value.temTexto) return true
        _estado.update { it.copy(confirmarDescarte = true) }
        return false
    }

    fun continuarEditando() = _estado.update { it.copy(confirmarDescarte = false) }
}
