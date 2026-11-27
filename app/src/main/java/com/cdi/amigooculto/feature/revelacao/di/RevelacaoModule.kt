package com.cdi.amigooculto.feature.revelacao.di

import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.Relogio
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.DispensarAvisoDaVez
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterPassagem
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.CasosDaPassagem
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.vez.CasosDaVez
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Módulo de DI da feature revelação (ADR-9): monta os casos de uso e expõe as fábricas de ViewModel. Recebe pelo
 * construtor só o contrato [GrupoRepository] da feature grupo (o pacote `domain` é o único que uma feature importa da
 * outra), o [relogio] (só para `atualizadoEm`) e o [escopoDaAplicacao], onde rodam as gravações que precisam
 * terminar mesmo depois de a tela sair (apagar o sinal da vez ao esconder). Os parâmetros existem para o teste
 * trocá-los; o padrão é o de produção.
 */
class RevelacaoModule(
    val grupoRepository: GrupoRepository,
    relogio: Relogio = Relogio { System.currentTimeMillis() },
    private val escopoDaAplicacao: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    val revelarAmigo = RevelarAmigo(grupoRepository, relogio)
    val obterPassagem = ObterPassagem()
    val obterVez = ObterVez(grupoRepository)
    val iniciarVez = IniciarVez(grupoRepository)
    val encerrarVez = EncerrarVez(grupoRepository)
    val dispensarAvisoDaVez = DispensarAvisoDaVez(grupoRepository)

    /** O recado "já revelou" da vez para a Passagem: uma instância por processo, só em memória, só com ids. */
    val avisosDaPassagem = AvisosDaPassagem()

    private val observarGrupo = ObservarGrupo(grupoRepository)

    /** A Passagem de [grupoId]: só nomes públicos; nenhum caso de uso aqui devolve par. */
    fun fabricaDaPassagem(grupoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            val casos = CasosDaPassagem(observarGrupo, obterPassagem, dispensarAvisoDaVez, avisosDaPassagem)
            PassagemViewModel(grupoId, casos)
        }
    }

    /**
     * A vez de [participanteId] em [grupoId]: o único ViewModel que recebe o nome sorteado, e só do `RevelarAmigo`,
     * depois de gravado. Os ids vêm da rota; o nome nunca.
     */
    fun fabricaDaVez(grupoId: String, participanteId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            VezViewModel(
                grupoId = grupoId,
                participanteId = participanteId,
                casos = CasosDaVez(obterVez, revelarAmigo, iniciarVez, encerrarVez, avisosDaPassagem),
                escopoDaAplicacao = escopoDaAplicacao,
            )
        }
    }

    fun fabricaDoFim(grupoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer { FimViewModel(grupoId, observarGrupo) }
    }
}
