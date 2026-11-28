package com.cdi.amigooculto.feature.grupo.di

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStore
import com.cdi.amigooculto.domain.Sorteador
import com.cdi.amigooculto.feature.grupo.data.DocumentoDoGrupo
import com.cdi.amigooculto.feature.grupo.data.GeradorDeIdUuid
import com.cdi.amigooculto.feature.grupo.data.GeradorDeSeedSeguro
import com.cdi.amigooculto.feature.grupo.data.GrupoRepositoryDataStore
import com.cdi.amigooculto.feature.grupo.data.RelogioDeParede
import com.cdi.amigooculto.feature.grupo.domain.AdicionarParticipante
import com.cdi.amigooculto.feature.grupo.domain.CriarGrupo
import com.cdi.amigooculto.feature.grupo.domain.DesmarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.EditarGrupo
import com.cdi.amigooculto.feature.grupo.domain.EditarParticipante
import com.cdi.amigooculto.feature.grupo.domain.ExcluirGrupo
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeId
import com.cdi.amigooculto.feature.grupo.domain.GeradorDeSeed
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.MarcarDupla
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupos
import com.cdi.amigooculto.feature.grupo.domain.ObterEtapaInicial
import com.cdi.amigooculto.feature.grupo.domain.RefazerSorteio
import com.cdi.amigooculto.feature.grupo.domain.Relogio
import com.cdi.amigooculto.feature.grupo.domain.RemoverParticipante
import com.cdi.amigooculto.feature.grupo.domain.RestaurarParticipante
import com.cdi.amigooculto.feature.grupo.domain.SortearGrupo
import com.cdi.amigooculto.feature.grupo.domain.VerificarViabilidade
import com.cdi.amigooculto.feature.grupo.presentation.inicio.InicioViewModel
import com.cdi.amigooculto.feature.grupo.presentation.inicio.ListaGruposViewModel
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.CasosDoFormularioDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.novogrupo.NovoGrupoViewModel
import com.cdi.amigooculto.feature.grupo.presentation.participantes.CasosDeUsoDoGrupo
import com.cdi.amigooculto.feature.grupo.presentation.participantes.ParticipantesViewModel
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.CasosDeRestricoes
import com.cdi.amigooculto.feature.grupo.presentation.restricoes.RestricoesViewModel

/**
 * Módulo de DI da feature grupo (ADR-9): abre o documento de grupos com a [FabricaDeDocumentStore] que o container
 * entrega (arquivo em produção, memória no e2e), monta o repositório e os casos de uso, e expõe só o contrato
 * [GrupoRepository] e os casos de uso: as fábricas de ViewModel da TASK-013 saem daqui. Os geradores e o relógio são
 * parâmetros para o teste trocá-los; o padrão é o de produção (`SecureRandom`, UUID, relógio de parede).
 *
 * O [sorteador] é o contrato `Sorteador`, o mesmo para o sorteio e para a viabilidade. Não conhece `data` de outra
 * feature, nem outra feature conhece a `data` desta: a feature revelação recebe só [repositorio].
 */
class GrupoModule(
    documentos: FabricaDeDocumentStore,
    sorteador: Sorteador,
    val relogio: Relogio = RelogioDeParede(),
    geradorDeId: GeradorDeId = GeradorDeIdUuid(),
    geradorDeSeed: GeradorDeSeed = GeradorDeSeedSeguro(),
) {
    val repositorio: GrupoRepository = GrupoRepositoryDataStore(DocumentoDoGrupo.abrir(documentos))

    val criarGrupo = CriarGrupo(repositorio, geradorDeId, relogio)
    val editarGrupo = EditarGrupo(repositorio, relogio)
    val adicionarParticipante = AdicionarParticipante(repositorio, geradorDeId, relogio)
    val editarParticipante = EditarParticipante(repositorio, relogio)
    val removerParticipante = RemoverParticipante(repositorio, relogio)
    val restaurarParticipante = RestaurarParticipante(repositorio, relogio)
    val sortearGrupo = SortearGrupo(repositorio, sorteador, geradorDeSeed, relogio)
    val observarGrupos = ObservarGrupos(repositorio)
    val observarGrupo = ObservarGrupo(repositorio)
    val excluirGrupo = ExcluirGrupo(repositorio)
    val obterEtapaInicial = ObterEtapaInicial()
    val verificarViabilidade = VerificarViabilidade(repositorio, sorteador)
    val marcarDupla = MarcarDupla(repositorio, relogio)
    val desmarcarDupla = DesmarcarDupla(repositorio, relogio)
    val refazerSorteio = RefazerSorteio(repositorio, relogio)

    /** A abertura (S9): só decide a etapa do grupo mais recente; "Meus grupos" é a `fabricaDaListaDeGrupos`. */
    fun fabricaDoInicio(): ViewModelProvider.Factory = viewModelFactory {
        initializer { InicioViewModel(observarGrupos, obterEtapaInicial) }
    }

    /**
     * "Meus grupos": [estadoDaEntrada] é o `SavedStateHandle` da entrada dele na pilha, onde o Grupo deixa o aviso do
     * grupo apagado (só o nome).
     */
    fun fabricaDaListaDeGrupos(estadoDaEntrada: SavedStateHandle): ViewModelProvider.Factory = viewModelFactory {
        initializer { ListaGruposViewModel(estadoDaEntrada, observarGrupos) }
    }

    fun fabricaDoNovoGrupo(): ViewModelProvider.Factory = viewModelFactory {
        initializer { NovoGrupoViewModel(CasosDoFormularioDoGrupo(criarGrupo, editarGrupo, observarGrupo)) }
    }

    /** "Editar grupo" (nome e troca) do grupo [grupoId]: o mesmo formulário, pré-preenchido. */
    fun fabricaDoEditarGrupo(grupoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            NovoGrupoViewModel(CasosDoFormularioDoGrupo(criarGrupo, editarGrupo, observarGrupo), grupoId)
        }
    }

    /** A tela Grupo de [grupoId]: só casos de uso do domínio; nenhum devolve par à apresentação. */
    fun fabricaDosParticipantes(grupoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ParticipantesViewModel(
                grupoId,
                CasosDeUsoDoGrupo(
                    observarGrupo = observarGrupo,
                    adicionarParticipante = adicionarParticipante,
                    editarParticipante = editarParticipante,
                    removerParticipante = removerParticipante,
                    restaurarParticipante = restaurarParticipante,
                    sortearGrupo = sortearGrupo,
                    verificarViabilidade = verificarViabilidade,
                    excluirGrupo = excluirGrupo,
                    refazerSorteio = refazerSorteio,
                ),
            )
        }
    }

    /** "Quem não se tira" de [grupoId]: marca, desmarca e pergunta a viabilidade; nenhum caso de uso devolve par. */
    fun fabricaDasRestricoes(grupoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            RestricoesViewModel(
                grupoId,
                CasosDeRestricoes(
                    observarGrupo = observarGrupo,
                    marcarDupla = marcarDupla,
                    desmarcarDupla = desmarcarDupla,
                    verificarViabilidade = verificarViabilidade,
                ),
            )
        }
    }
}
