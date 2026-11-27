package com.cdi.amigooculto.feature.grupo.presentation.novogrupo

import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.core.ui.FormatosPtBr
import com.cdi.amigooculto.feature.grupo.domain.CriarGrupo
import com.cdi.amigooculto.feature.grupo.domain.EditarGrupo
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.LeituraDoValor
import com.cdi.amigooculto.feature.grupo.domain.NomeNormalizado
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_LOCAL
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_NOME
import com.cdi.amigooculto.feature.grupo.domain.Troca
import com.cdi.amigooculto.feature.grupo.domain.lerValorEmReais
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.time.LocalDate

/** O que o formulário mostra em cada campo (o texto do valor é o que a pessoa digitou, e não o número lido). */
@Immutable
data class CamposDoGrupo(
    val nome: String = "",
    val data: LocalDate? = null,
    val local: String = "",
    val valor: String = "",
) {
    /** Nada de nome, data, local ou valor vai a log: o nome do grupo e a troca são dados pessoais (T6). */
    override fun toString(): String = "CamposDoGrupo(redigido)"
}

/** Por que o botão do rodapé está desabilitado: o texto do motivo é da tela. */
enum class MotivoDoBotao { NomeVazio, SemMudanca }

/**
 * O estado de "Novo grupo" e de "Editar grupo" (tela 2): o mesmo formulário, com o nome e a troca (data, local e valor
 * sugerido). Em [editando] o formulário parte de [original] e só aceita salvar depois de uma mudança. [grupoSalvo] é um
 * evento de uma vez: a tela navega e avisa o ViewModel. O [toString] é redigido: nome, data, local e valor não vão a
 * log (T6, E2).
 */
@Immutable
data class NovoGrupoUiState(
    val campos: CamposDoGrupo = CamposDoGrupo(),
    val original: CamposDoGrupo? = null,
    val editando: Boolean = false,
    val carregando: Boolean = false,
    val naoEncontrado: Boolean = false,
    val dataPassou: Boolean = false,
    val erroDoNome: Boolean = false,
    val erroDoValor: Boolean = false,
    val pedidosDeFocoNoValor: Int = 0,
    val seletorDeData: Boolean = false,
    val salvando: Boolean = false,
    val falhaAoSalvar: Boolean = false,
    val confirmarDescarte: Boolean = false,
    val grupoSalvo: String? = null,
) {
    val nome: String get() = campos.nome

    /** O nome, depois da limpeza do domínio, não é vazio. */
    val temTexto: Boolean get() = NomeNormalizado.de(campos.nome) != null

    /** Editar: algo difere do que o grupo tinha ao abrir. */
    val mudou: Boolean get() = original != null && campos != original

    /** Há o que perder se a tela fechar: em editar, uma mudança; em criar, qualquer campo com algo escrito. */
    val haAlgoParaDescartar: Boolean
        get() = if (editando) {
            mudou
        } else {
            temTexto || campos.data != null || campos.local.isNotBlank() || campos.valor.isNotEmpty()
        }

    val motivoDoBotao: MotivoDoBotao?
        get() = when {
            !temTexto -> MotivoDoBotao.NomeVazio
            editando && !mudou -> MotivoDoBotao.SemMudanca
            else -> null
        }

    val podeSalvar: Boolean get() = !carregando && motivoDoBotao == null && !salvando

    override fun toString(): String = "NovoGrupoUiState(redigido)"
}

/** Os casos de uso do formulário do grupo (todos do domínio da feature). */
class CasosDoFormularioDoGrupo(
    val criarGrupo: CriarGrupo,
    val editarGrupo: EditarGrupo,
    val observarGrupo: ObservarGrupo,
)

/**
 * "Novo grupo" ([grupoId] nulo) e "Editar grupo" (o grupo [grupoId], pré-preenchido). O que se digita fica sempre no
 * campo (nenhum erro o apaga); o domínio limpa e valida o nome e a troca, e a tela só mostra o que ele devolve. Os
 * campos recortam o texto nos máximos do domínio, para quem digita ver o contador em vez de perder letras no fim.
 * [hoje] só serve ao aviso "Essa data já passou.", que não bloqueia nada.
 */
@Suppress("TooManyFunctions") // TASK-017: ViewModel de formulario, uma funcao por campo e por acao da tela.
class NovoGrupoViewModel(
    private val casos: CasosDoFormularioDoGrupo,
    private val grupoId: String? = null,
    private val hoje: () -> LocalDate = { LocalDate.now() },
) : ViewModel() {
    private val _estado = MutableStateFlow(NovoGrupoUiState(editando = grupoId != null, carregando = grupoId != null))
    val estado: StateFlow<NovoGrupoUiState> = _estado.asStateFlow()

    init {
        if (grupoId != null) carregarOGrupo(grupoId)
    }

    /** Pré-preenche com o grupo de hoje, uma vez: o que mudar depois nele não apaga o que a pessoa está digitando. */
    private fun carregarOGrupo(grupoId: String) {
        viewModelScope.launch {
            val grupo = casos.observarGrupo(grupoId).first()
            if (grupo == null) {
                _estado.update { it.copy(carregando = false, naoEncontrado = true) }
                return@launch
            }
            val troca = grupo.troca
            val campos = CamposDoGrupo(
                nome = grupo.nome,
                data = troca?.data,
                local = troca?.local.orEmpty(),
                valor = troca?.valorCentavos?.let { FormatosPtBr.valorParaCampo(it) }.orEmpty(),
            )
            _estado.update { it.copy(carregando = false, campos = campos, original = campos).comDataPassada() }
        }
    }

    private fun NovoGrupoUiState.comDataPassada(): NovoGrupoUiState =
        copy(dataPassou = campos.data?.isBefore(hoje()) == true)

    private fun mudarCampos(
        sem: NovoGrupoUiState.() -> NovoGrupoUiState = { this },
        ajuste: CamposDoGrupo.() -> CamposDoGrupo,
    ) = _estado.update { it.copy(campos = it.campos.ajuste(), falhaAoSalvar = false).sem() }

    fun mudarNome(texto: String) = mudarCampos(sem = { copy(erroDoNome = false) }) {
        copy(nome = texto.take(TAMANHO_MAXIMO_DO_NOME))
    }

    /** O campo Nome perdeu o foco: só com espaços o nome é inválido e o erro aparece (ao sair, nunca a cada tecla). */
    fun aoSairDoCampo() = _estado.update {
        it.copy(erroDoNome = it.campos.nome.isNotEmpty() && !it.temTexto)
    }

    fun mudarLocal(texto: String) = mudarCampos { copy(local = texto.take(TAMANHO_MAXIMO_DO_LOCAL)) }

    /** Só dígitos, vírgula e ponto de milhar entram no valor; o resto é descartado na hora (tela 2). */
    fun mudarValor(texto: String) = mudarCampos(sem = { copy(erroDoValor = false) }) {
        copy(valor = texto.filter { it in '0'..'9' || it == ',' || it == '.' }.take(TAMANHO_MAXIMO_DO_VALOR))
    }

    /** O campo Valor perdeu o foco: texto que não é um valor mostra o erro (e vazio é "sem valor", sem erro). */
    fun aoSairDoValor() = _estado.update {
        it.copy(erroDoValor = lerValorEmReais(it.campos.valor) == LeituraDoValor.Invalido)
    }

    // --- Data ---

    fun abrirSeletorDeData() = _estado.update { it.copy(seletorDeData = true) }

    fun fecharSeletorDeData() = _estado.update { it.copy(seletorDeData = false) }

    /** "Ok" no seletor: a data entra no campo, ainda que seja do passado (o aviso não bloqueia). */
    fun escolherData(data: LocalDate) {
        mudarCampos { copy(data = data) }
        _estado.update { it.copy(seletorDeData = false).comDataPassada() }
    }

    /** O × do campo Data ("Tirar a data"). */
    fun tirarData() {
        mudarCampos { copy(data = null) }
        _estado.update { it.comDataPassada() }
    }

    // --- Salvar ---

    /** "Criar grupo" ou "Salvar": grava; um valor que não é número pede o foco no campo e não grava nada. */
    fun salvar() {
        val atual = _estado.value
        if (!atual.podeSalvar) return
        val leitura = lerValorEmReais(atual.campos.valor)
        if (leitura == LeituraDoValor.Invalido) {
            _estado.update { it.copy(erroDoValor = true, pedidosDeFocoNoValor = it.pedidosDeFocoNoValor + 1) }
            return
        }
        val centavos = (leitura as? LeituraDoValor.Reais)?.centavos
        val troca = Troca(data = atual.campos.data, local = atual.campos.local, valorCentavos = centavos)
        _estado.update { it.copy(salvando = true, falhaAoSalvar = false) }
        viewModelScope.launch {
            val resultado = if (grupoId == null) {
                casos.criarGrupo(atual.campos.nome, troca)
            } else {
                casos.editarGrupo(grupoId, atual.campos.nome, troca).let { desfecho ->
                    when (desfecho) {
                        is ResultadoGrupo.Ok -> ResultadoGrupo.Ok(grupoId)
                        is ResultadoGrupo.Erro -> desfecho
                    }
                }
            }
            _estado.update { it.comResultado(resultado) }
        }
    }

    private fun NovoGrupoUiState.comResultado(resultado: ResultadoGrupo<String>): NovoGrupoUiState = when (resultado) {
        is ResultadoGrupo.Ok -> copy(salvando = false, grupoSalvo = resultado.valor)

        is ResultadoGrupo.Erro -> when (resultado.erro) {
            ErroGrupo.NomeVazio -> copy(salvando = false, erroDoNome = true)
            ErroGrupo.ValorInvalido -> copy(salvando = false, erroDoValor = true)
            ErroGrupo.NaoEncontrado -> copy(salvando = false, naoEncontrado = true)
            else -> copy(salvando = false, falhaAoSalvar = true)
        }
    }

    /** A tela já navegou para o Grupo. */
    fun grupoAberto() = _estado.update { it.copy(grupoSalvo = null) }

    // --- Sair ---

    /** ✕ ou Voltar com algo escrito (ou, em editar, mudado): pergunta antes de descartar. Devolve `true` se pode sair. */
    fun pedirSaida(): Boolean {
        if (!_estado.value.haAlgoParaDescartar) return true
        _estado.update { it.copy(confirmarDescarte = true) }
        return false
    }

    fun continuarEditando() = _estado.update { it.copy(confirmarDescarte = false) }

    private companion object {
        /** "99.999,99": o maior valor que cabe, com o ponto de milhar. */
        const val TAMANHO_MAXIMO_DO_VALOR = 9
    }
}
