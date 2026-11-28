package com.cdi.amigooculto.feature.grupo.presentation.participantes

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.cdi.amigooculto.feature.grupo.domain.AdicionarParticipante
import com.cdi.amigooculto.feature.grupo.domain.EditarParticipante
import com.cdi.amigooculto.feature.grupo.domain.ErroGrupo
import com.cdi.amigooculto.feature.grupo.domain.ExcluirGrupo
import com.cdi.amigooculto.feature.grupo.domain.Grupo
import com.cdi.amigooculto.feature.grupo.domain.NomeNormalizado
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.RefazerSorteio
import com.cdi.amigooculto.feature.grupo.domain.RemoverParticipante
import com.cdi.amigooculto.feature.grupo.domain.RestaurarParticipante
import com.cdi.amigooculto.feature.grupo.domain.ResultadoGrupo
import com.cdi.amigooculto.feature.grupo.domain.Situacao
import com.cdi.amigooculto.feature.grupo.domain.SortearGrupo
import com.cdi.amigooculto.feature.grupo.domain.TAMANHO_MAXIMO_DO_NOME
import com.cdi.amigooculto.feature.grupo.domain.VerificarViabilidade
import com.cdi.amigooculto.feature.grupo.domain.Viabilidade
import com.cdi.amigooculto.feature.grupo.domain.duplasDe
import com.cdi.amigooculto.feature.grupo.presentation.paraUi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Os casos de uso que a tela Grupo usa (todos do domínio da feature; nenhum devolve par). */
@Suppress("LongParameterList") // TASK-016: um caso de uso por ação da tela Grupo, injetados pelo construtor.
class CasosDeUsoDoGrupo(
    val observarGrupo: ObservarGrupo,
    val adicionarParticipante: AdicionarParticipante,
    val editarParticipante: EditarParticipante,
    val removerParticipante: RemoverParticipante,
    val restaurarParticipante: RestaurarParticipante,
    val sortearGrupo: SortearGrupo,
    val verificarViabilidade: VerificarViabilidade,
    val excluirGrupo: ExcluirGrupo,
    val refazerSorteio: RefazerSorteio,
)

/**
 * A tela Grupo (tela 3): monta a lista, edita e remove nomes, sorteia e acompanha a passagem. As regras de nome e de
 * sorteio são do domínio, que devolve [ErroGrupo]; aqui só se escolhe o que mostrar. Nenhum erro apaga o que a pessoa
 * digitou. Uma falha ao salvar vira o banner "Tentar de novo", que repete a última ação.
 */
@Suppress("TooManyFunctions") // TASK-013: ViewModel da tela Grupo, uma função por ação da tela.
class ParticipantesViewModel(private val grupoId: String, private val casos: CasosDeUsoDoGrupo) : ViewModel() {
    private val _estado = MutableStateFlow(ParticipantesUiState())
    val estado: StateFlow<ParticipantesUiState> = _estado.asStateFlow()

    private var tentarDeNovoAcao: (() -> Unit)? = null
    private var adicionando = false
    private var serial = 0

    /** O grupo está sendo apagado por aqui: o documento deixar de tê-lo não é "grupo não encontrado". */
    private var excluindo = false

    init {
        viewModelScope.launch {
            casos.observarGrupo(grupoId).collect { grupo ->
                _estado.update { estadoAtual -> estadoAtual.comOGrupo(grupo) }
            }
        }
    }

    private fun ParticipantesUiState.comOGrupo(grupo: Grupo?): ParticipantesUiState {
        if (grupo == null) return if (excluindo) this else copy(carregando = false, naoEncontrado = true)
        val etapa = when (grupo.situacao) {
            Situacao.Montando -> EtapaDoGrupo.Montando
            is Situacao.Sorteado -> EtapaDoGrupo.Sorteado
            is Situacao.Concluido -> EtapaDoGrupo.Concluido
        }
        val revelados = when (val situacao = grupo.situacao) {
            Situacao.Montando -> emptySet()
            is Situacao.Sorteado -> situacao.revelados
            is Situacao.Concluido -> grupo.participantes.map { it.id }.toSet()
        }
        val comPin = when (val situacao = grupo.situacao) {
            Situacao.Montando -> emptySet()
            is Situacao.Sorteado -> situacao.comPin
            is Situacao.Concluido -> situacao.comPin
        }
        val pessoas = grupo.participantes.map { ParticipanteUi(it.id, it.nome, it.id in revelados, it.id in comPin) }
        return copy(
            carregando = false,
            naoEncontrado = false,
            nomeDoGrupo = grupo.nome,
            troca = grupo.troca,
            etapa = etapa,
            participantes = if (etapa == EtapaDoGrupo.Montando) pessoas.reversed() else pessoas.ordenadasDeAAZ(),
            revelaram = revelados.size,
            duplas = duplasDe(grupo.restricoes, grupo.participantes).map { it.paraUi() },
            restricoesTravam = casos.verificarViabilidade.aoVivo(grupo) is Viabilidade.Impossivel,
        )
    }

    private fun List<ParticipanteUi>.ordenadasDeAAZ(): List<ParticipanteUi> =
        sortedWith(compareBy<ParticipanteUi, String>(String.CASE_INSENSITIVE_ORDER) { it.nome }.thenBy { it.id })

    // --- campo "Nome de quem participa" ---

    fun mudarCampo(texto: String) =
        _estado.update { it.copy(campo = texto.take(TAMANHO_MAXIMO_DO_NOME), erroDoCampo = null) }

    fun adicionar() {
        val texto = _estado.value.campo
        if (adicionando) return
        adicionando = true
        _estado.update { it.copy(falhaAoSalvar = false) }
        viewModelScope.launch {
            val resultado = casos.adicionarParticipante(grupoId, texto)
            adicionando = false
            when (resultado) {
                is ResultadoGrupo.Ok -> _estado.update {
                    it.copy(
                        campo = "",
                        erroDoCampo = null,
                        recemAdicionado = resultado.valor.id,
                        sorteioDesfeito = false,
                    )
                }

                is ResultadoGrupo.Erro -> aoFalharAoAdicionar(resultado.erro, texto) { adicionar() }
            }
        }
    }

    private fun aoFalharAoAdicionar(erro: ErroGrupo, texto: String, repetir: () -> Unit) {
        when (erro) {
            ErroGrupo.NomeVazio -> _estado.update { it.copy(erroDoCampo = ErroDoCampo.Vazio) }

            ErroGrupo.NomeRepetido -> {
                val existente = participanteComONome(texto)
                _estado.update {
                    it.copy(
                        erroDoCampo = ErroDoCampo.Repetido(existente?.nome ?: texto.trim()),
                        destaque = existente?.let { dono -> DestaqueDoItem(dono.id, ++serial) },
                    )
                }
            }

            ErroGrupo.GrupoCheio -> _estado.update { it.copy(erroDoCampo = ErroDoCampo.Limite) }

            ErroGrupo.FalhaAoSalvar -> falhouAoSalvar(repetir)

            else -> Unit
        }
    }

    private fun participanteComONome(texto: String): ParticipanteUi? {
        val chave = NomeNormalizado.de(texto)?.chave ?: return null
        return _estado.value.participantes.firstOrNull { NomeNormalizado.chaveDe(it.nome) == chave }
    }

    // --- remover e desfazer ---

    fun remover(participanteId: String) {
        _estado.update { it.copy(falhaAoSalvar = false) }
        viewModelScope.launch {
            when (val resultado = casos.removerParticipante(grupoId, participanteId)) {
                is ResultadoGrupo.Ok -> _estado.update {
                    val removido = resultado.valor
                    it.copy(
                        remocao = RemocaoDesfazivel(
                            participante = removido.participante,
                            posicao = removido.posicao,
                            serial = ++serial,
                            restricoes = removido.restricoes,
                            duplasCom = removido.duplasCom.map { dupla -> dupla.nome },
                        ),
                    )
                }

                is ResultadoGrupo.Erro -> if (resultado.erro == ErroGrupo.FalhaAoSalvar) {
                    falhouAoSalvar { remover(participanteId) }
                }
            }
        }
    }

    /** O "Desfazer" do snackbar: devolve a pessoa com o mesmo id, nome e posição, e as duplas que saíram com ela. */
    fun desfazerRemocao() {
        val remocao = _estado.value.remocao ?: return
        _estado.update { it.copy(remocao = null, falhaAoSalvar = false) }
        viewModelScope.launch {
            val resultado = casos.restaurarParticipante(
                grupoId,
                remocao.participante,
                remocao.posicao,
                remocao.restricoes,
            )
            if (resultado is ResultadoGrupo.Erro && resultado.erro == ErroGrupo.FalhaAoSalvar) {
                _estado.update { it.copy(remocao = remocao) }
                falhouAoSalvar { desfazerRemocao() }
            }
        }
    }

    /** O snackbar da remoção [serial] acabou (tempo ou dispensado): não há mais o que desfazer. */
    fun remocaoEncerrada(serial: Int) = _estado.update {
        if (it.remocao?.serial == serial) it.copy(remocao = null) else it
    }

    // --- sheet "Editar nome" ---

    fun editar(participanteId: String) {
        val pessoa = _estado.value.participantes.firstOrNull { it.id == participanteId } ?: return
        if (_estado.value.etapa != EtapaDoGrupo.Montando) return
        _estado.update { it.copy(edicao = EdicaoDeNome(pessoa.id, original = pessoa.nome, texto = pessoa.nome)) }
    }

    fun mudarEdicao(texto: String) = _estado.update {
        val aparado = texto.take(TAMANHO_MAXIMO_DO_NOME)
        it.copy(edicao = it.edicao?.copy(texto = aparado, erro = null, falhaAoSalvar = false))
    }

    fun cancelarEdicao() = _estado.update { it.copy(edicao = null) }

    fun salvarEdicao() {
        val edicao = _estado.value.edicao?.takeIf { it.mudou } ?: return
        viewModelScope.launch {
            when (val resultado = casos.editarParticipante(grupoId, edicao.id, edicao.texto)) {
                is ResultadoGrupo.Ok -> _estado.update { it.copy(edicao = null) }
                is ResultadoGrupo.Erro -> _estado.update { it.copy(edicao = edicao.comErro(resultado.erro)) }
            }
        }
    }

    private fun EdicaoDeNome.comErro(erro: ErroGrupo): EdicaoDeNome? = when (erro) {
        ErroGrupo.NomeVazio -> copy(erro = ErroDoCampo.Vazio)
        ErroGrupo.NomeRepetido -> copy(erro = ErroDoCampo.Repetido(participanteComONome(texto)?.nome ?: texto.trim()))
        ErroGrupo.FalhaAoSalvar -> copy(falhaAoSalvar = true)
        else -> null
    }

    // --- sortear ---

    fun pedirSorteio() = _estado.update { if (it.podeSortear) it.copy(confirmarSorteio = true) else it }

    fun cancelarSorteio() = _estado.update { it.copy(confirmarSorteio = false) }

    /** Confirmou "Sortear agora?": o botão do rodapé mostra "Sorteando…" se passar de 150 ms. */
    fun confirmarSorteio() {
        _estado.update {
            it.copy(confirmarSorteio = false, sorteando = true, falhaAoSalvar = false, sorteioDesfeito = false)
        }
        viewModelScope.launch {
            val resultado = casos.sortearGrupo(grupoId)
            _estado.update { it.copy(sorteando = false) }
            when (resultado) {
                is ResultadoGrupo.Ok -> _estado.update { it.copy(abrirPassagem = true) }

                is ResultadoGrupo.Erro -> when (val erro = resultado.erro) {
                    is ErroGrupo.SorteioImpossivel -> _estado.update { it.copy(motivoDaFalhaDoSorteio = erro.motivo) }
                    ErroGrupo.FalhaAoSalvar -> falhouAoSalvar { confirmarSorteio() }
                    else -> Unit
                }
            }
        }
    }

    fun fecharFalhaDoSorteio() = _estado.update { it.copy(motivoDaFalhaDoSorteio = null) }

    /** A tela já abriu a passagem do sorteio. */
    fun passagemAberta() = _estado.update { it.copy(abrirPassagem = false) }

    // --- apagar o grupo (TASK-018, tela 12) ---

    fun pedirApagar() = _estado.update { if (it.ocupado) it else it.copy(confirmarApagar = true) }

    fun cancelarApagar() = _estado.update { it.copy(confirmarApagar = false) }

    /**
     * Confirmou "Apagar o grupo?": apaga o grupo, os pares, a seed e os PINs de verdade (RN11) e, dando certo, pede a
     * volta a Meus grupos com o nome para o aviso. Sem "Desfazer". Uma falha ao gravar deixa o grupo como estava e
     * oferece "Tentar de novo".
     */
    fun confirmarApagar() {
        val atual = _estado.value
        if (atual.apagando || atual.carregando || atual.naoEncontrado) return
        excluindo = true
        _estado.update { it.copy(confirmarApagar = false, apagando = true, falhaAoSalvar = false) }
        viewModelScope.launch {
            when (val resultado = casos.excluirGrupo(grupoId)) {
                is ResultadoGrupo.Ok -> _estado.update { it.copy(apagando = false, grupoApagado = atual.nomeDoGrupo) }

                is ResultadoGrupo.Erro -> {
                    excluindo = false
                    _estado.update { it.copy(apagando = false) }
                    if (resultado.erro == ErroGrupo.FalhaAoSalvar) falhouAoSalvar { confirmarApagar() }
                }
            }
        }
    }

    /** A tela já levou a Meus grupos com o aviso. */
    fun apagadoAvisado() = _estado.update { it.copy(grupoApagado = null) }

    // --- refazer o sorteio (TASK-019, tela 11) ---

    /** "Refazer sorteio" do ⋮ ou do Texto do bloco de status: só com o sorteio feito (Sorteado e Concluído). */
    fun pedirRefazer() = _estado.update { if (it.podeRefazer) it.copy(confirmarRefazer = true) else it }

    fun cancelarRefazer() = _estado.update { it.copy(confirmarRefazer = false) }

    /**
     * Confirmou "Refazer o sorteio?": o domínio apaga pares, seed, revelações e PINs de uma vez (RN10) e o grupo volta
     * a Montando; a tela mostra o banner "Sorteio desfeito…", que é só um evento (não se guarda). Uma falha ao gravar
     * deixa o sorteio como estava e oferece "Tentar de novo".
     */
    fun confirmarRefazer() {
        val atual = _estado.value
        if (atual.refazendo || atual.carregando || atual.naoEncontrado || atual.etapa == EtapaDoGrupo.Montando) return
        _estado.update { it.copy(confirmarRefazer = false, refazendo = true, falhaAoSalvar = false) }
        viewModelScope.launch {
            val resultado = casos.refazerSorteio(grupoId)
            _estado.update { it.copy(refazendo = false) }
            when (resultado) {
                is ResultadoGrupo.Ok -> _estado.update { it.copy(sorteioDesfeito = true) }

                // `GrupoNaoSorteado`: o grupo já estava em montagem (outra tela o refez); a tela já o mostra assim.
                is ResultadoGrupo.Erro -> if (resultado.erro == ErroGrupo.FalhaAoSalvar) {
                    falhouAoSalvar { confirmarRefazer() }
                }
            }
        }
    }

    /** "Entendi" no banner "Sorteio desfeito…". */
    fun dispensarSorteioDesfeito() = _estado.update { it.copy(sorteioDesfeito = false) }

    // --- falha ao salvar ---

    private fun falhouAoSalvar(repetir: () -> Unit) {
        tentarDeNovoAcao = repetir
        _estado.update { it.copy(falhaAoSalvar = true) }
    }

    /** "Tentar de novo" do banner: repete a última ação que não gravou. */
    fun tentarDeNovo() {
        val acao = tentarDeNovoAcao ?: return
        tentarDeNovoAcao = null
        _estado.update { it.copy(falhaAoSalvar = false) }
        acao()
    }
}
