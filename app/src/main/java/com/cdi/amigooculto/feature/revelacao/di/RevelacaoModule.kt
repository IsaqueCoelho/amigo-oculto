package com.cdi.amigooculto.feature.revelacao.di

import com.cdi.amigooculto.feature.grupo.domain.GrupoRepository

/**
 * Módulo de DI da feature revelação (ADR-9): montará os casos de uso e as fábricas de ViewModel dela. Recebe pelo
 * construtor só o contrato [GrupoRepository] da feature grupo (o pacote `domain` é o único que uma feature importa da
 * outra); a TASK-014 o usa para montar `RevelarAmigo` e a passagem.
 */
class RevelacaoModule(val grupoRepository: GrupoRepository)
