package com.cdi.amigooculto

import android.app.Application
import com.cdi.amigooculto.core.storage.FabricaDeDocumentStoreEmArquivo
import com.cdi.amigooculto.di.AppContainer
import com.cdi.amigooculto.di.SorteadorSobDemanda
import com.cdi.amigooculto.domain.SorteadorProvider
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okio.Path
import okio.Path.Companion.toOkioPath
import java.io.File

/**
 * Cria o [AppContainer] uma vez por processo. `open` com [criarContainer] aberto de propósito: é o ponto de
 * extensão do e2e, onde a `AmigoOcultoTestApplication` devolve um container com os fakes (armazenamento em
 * memória e, na W2, o relógio monotônico falso) sem o app saber que está sendo testado.
 */
open class AmigoOcultoApplication : Application() {
    lateinit var container: AppContainer
        protected set

    override fun onCreate() {
        super.onCreate()
        container = criarContainer()
    }

    /**
     * O container de produção: o documento de grupos em arquivo, em `noBackupFilesDir/datastore/amigo-oculto.json`
     * (fora de qualquer backup, T5), e o `Sorteador` do contrato, criado só no primeiro sorteio.
     */
    open fun criarContainer(): AppContainer = AppContainer(
        documentos = FabricaDeDocumentStoreEmArquivo(
            diretorio = diretorioDosDocumentos(noBackupFilesDir),
            escopo = escopoDeArmazenamento(),
        ),
        sorteador = SorteadorSobDemanda { SorteadorProvider.criar() },
    )

    companion object {
        /** A pasta dos documentos dentro de [noBackupFilesDir]: o Android nunca a leva a backup nem a transferência. */
        internal fun diretorioDosDocumentos(noBackupFilesDir: File): Path =
            File(noBackupFilesDir, "datastore").toOkioPath()

        /** O escopo do DataStore: vive o processo todo, em segundo plano, e uma falha dele não derruba o app. */
        internal fun escopoDeArmazenamento(dispatcher: CoroutineDispatcher = Dispatchers.IO): CoroutineScope =
            CoroutineScope(SupervisorJob() + dispatcher)
    }
}
