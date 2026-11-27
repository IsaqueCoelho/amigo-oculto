package com.cdi.amigooculto.feature.revelacao.di

import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository
import com.cdi.amigooculto.feature.grupo.domain.Relogio
import com.cdi.amigooculto.feature.revelacao.domain.AvisosDaPassagem
import com.cdi.amigooculto.feature.revelacao.domain.DispensarAvisoDaVez
import com.cdi.amigooculto.feature.revelacao.domain.EncerrarVez
import com.cdi.amigooculto.feature.revelacao.domain.IniciarVez
import com.cdi.amigooculto.feature.revelacao.domain.ObterPassagem
import com.cdi.amigooculto.feature.revelacao.domain.ObterVez
import com.cdi.amigooculto.feature.revelacao.domain.RevelarAmigo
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
}
