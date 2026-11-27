package com.cdi.amigooculto

import android.app.Application
import android.content.Context
import com.cdi.amigooculto.data.JsonGrupoRepositorio
import com.cdi.amigooculto.domain.ControleTentativas
import com.cdi.amigooculto.domain.GrupoRepositorio
import com.cdi.amigooculto.domain.RealizarSorteio
import com.cdi.amigooculto.domain.RegistrarRevelacao
import com.cdi.amigooculto.domain.SorteadorProvider
import java.io.File
import java.security.SecureRandom
import java.time.Clock
import java.util.UUID

/** Raiz de composição: cria as dependências uma única vez para o app todo. */
class AppContainer(context: Context) {
    val relogio: Clock = Clock.systemDefaultZone()
    val repositorio: GrupoRepositorio = JsonGrupoRepositorio(File(context.filesDir, "grupos.json"))
    val gerarId: () -> String = { UUID.randomUUID().toString() }

    private val aleatorio = SecureRandom()
    val realizarSorteio = RealizarSorteio(repositorio, SorteadorProvider.criar(), relogio) { aleatorio.nextLong() }
    val registrarRevelacao = RegistrarRevelacao(repositorio, relogio)

    /** Bloqueio de tentativas de PIN, compartilhado enquanto o app estiver aberto. */
    val tentativasPin = mutableMapOf<String, ControleTentativas>()
}

class AmigoOcultoApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }
}
