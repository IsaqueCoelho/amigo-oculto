package com.cdi.amigooculto.feature.revelacao.di

import android.content.Context
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.ObservarGrupo
import com.cdi.amigooculto.feature.grupo.domain.Relogio
import com.cdi.amigooculto.feature.revelacao.data.HasherDePinPbkdf2
import com.cdi.amigooculto.feature.revelacao.data.RelogioMonotonicoAndroid
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.ConsultarRever
import com.cdi.amigooculto.feature.revelacao.domain.DispensarAvisoDaVez
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.HasherDePin
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterPassagem
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.PrepararPin
import com.cdi.amigooculto.feature.revelacao.domain.RelogioMonotonico
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
import com.cdi.amigooculto.feature.revelacao.domain.ReverAmigo
import com.cdi.amigooculto.feature.revelacao.presentation.fim.FimViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.CasosDaPassagem
import com.cdi.amigooculto.feature.revelacao.presentation.passagem.PassagemViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.rever.CasosDoRever
import com.cdi.amigooculto.feature.revelacao.presentation.rever.ReverViewModel
import com.cdi.amigooculto.feature.revelacao.presentation.vez.CasosDaVez
import com.cdi.amigooculto.feature.revelacao.presentation.vez.VezViewModel
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

/**
 * Módulo de DI da feature revelação (ADR-9): monta os casos de uso e expõe as fábricas de ViewModel. Recebe pelo
 * construtor só o contrato [GrupoRepository] da feature grupo (o pacote `domain` é o único que uma feature importa da
 * outra), o [relogio] de parede (só para `atualizadoEm`), o [relogioMonotonico] do bloqueio do PIN (o slot que o e2e
 * troca por um falso; em produção, [relogioMonotonicoDoAparelho]) e o [escopoDaAplicacao], onde rodam as gravações
 * que precisam terminar mesmo depois de a tela sair (apagar o sinal da vez ao esconder). O [hasher] tem o PBKDF2 de
 * produção como padrão. Os parâmetros existem para o teste trocá-los.
 */
class RevelacaoModule(
    val grupoRepository: GrupoRepository,
    relogio: Relogio,
    val relogioMonotonico: RelogioMonotonico,
    hasher: HasherDePin = HasherDePinPbkdf2(),
    private val escopoDaAplicacao: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.Default),
) {
    val revelarAmigo = RevelarAmigo(grupoRepository, relogio)

    /** Deriva a credencial do PIN (fora do lock), recusando PIN fácil: só deriva, quem grava é [revelarAmigo]. */
    val prepararPin = PrepararPin(hasher)

    /** O estado do rever (livre, bloqueado ou sem PIN) sem contar tentativa. */
    val consultarRever = ConsultarRever(grupoRepository, relogioMonotonico)

    /** Rever com o PIN: contagem pessimista, bloqueio por relógio monotônico, nome só depois do acerto gravado. */
    val reverAmigo = ReverAmigo(grupoRepository, hasher, relogioMonotonico)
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
                casos = CasosDaVez(obterVez, revelarAmigo, iniciarVez, encerrarVez, avisosDaPassagem, prepararPin),
                escopoDaAplicacao = escopoDaAplicacao,
            )
        }
    }

    /**
     * O Rever de [participanteId] em [grupoId] (tela 15): o único outro ViewModel que recebe o nome sorteado, e só do
     * `ReverAmigo`, depois de o acerto estar gravado. Os ids vêm da rota; o nome e o PIN nunca.
     */
    fun fabricaDoRever(grupoId: String, participanteId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer {
            ReverViewModel(
                grupoId = grupoId,
                participanteId = participanteId,
                casos = CasosDoRever(observarGrupo, consultarRever, reverAmigo, relogioMonotonico),
            )
        }
    }

    fun fabricaDoFim(grupoId: String): ViewModelProvider.Factory = viewModelFactory {
        initializer { FimViewModel(grupoId, observarGrupo) }
    }
}

/**
 * O relógio monotônico de produção (ADR-13): `elapsedRealtime` + `BOOT_COUNT` do aparelho, sem permissão. O
 * `AmigoOcultoApplication` o entrega ao `AppContainer`; o e2e entrega um falso no lugar. É a única coisa em que a
 * revelação precisa do [contexto].
 */
fun relogioMonotonicoDoAparelho(contexto: Context): RelogioMonotonico = RelogioMonotonicoAndroid(contexto)
