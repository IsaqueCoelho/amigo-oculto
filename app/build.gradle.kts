import org.gradle.api.artifacts.component.ModuleComponentIdentifier

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.cyclonedx)
    alias(libs.plugins.detekt)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.roborazzi)
}

android {
    namespace = "com.cdi.amigooculto"
    compileSdk {
        version = release(37)
    }

    defaultConfig {
        applicationId = "com.cdi.amigooculto"
        minSdk = 26
        targetSdk = 37
        versionCode = 1
        versionName = "1.0"
        testInstrumentationRunner = "com.cdi.amigooculto.AmigoOcultoTestRunner"
    }

    buildTypes {
        release {
            optimization {
                enable = false
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
    }

    lint {
        warningsAsErrors = true
        abortOnError = true
        checkDependencies = true
        baseline = file("lint-baseline.xml")
        // TASK-006: estas checagens consultam o Maven/Gradle na rede e reprovam o build
        // quando sai uma versao nova, quebrando a reprodutibilidade; as versoes sao
        // fixadas no catalogo e atualizadas por task de devops. Nenhuma e de seguranca.
        disable += setOf("AndroidGradlePluginVersion", "GradleDependency", "NewerVersionAvailable")
    }

    sourceSets {
        // TASK-006: a verificacao de INTERNET e uma fonte Java unica, compilada aqui para o teste e
        // executada como programa pela tarefa `verificarSemInternet`.
        getByName("test") {
            java.directories.add("../config/verificacao")
        }
    }

    testOptions {
        unitTests {
            isIncludeAndroidResources = true
            all { teste ->
                // Caminhos absolutos a partir da raiz do build (tambem dentro de .worktrees/).
                teste.systemProperty("amigo.tokens", rootProject.file(".factory/tokens.json").absolutePath)
                teste.systemProperty("amigo.src.main", file("src/main/java").absolutePath)
                teste.systemProperty(
                    "amigo.manifest.release",
                    layout.buildDirectory.dir("intermediates/merged_manifests/release").get().asFile.absolutePath,
                )
                teste.maxHeapSize = "1g"
            }
        }
    }
}

detekt {
    buildUponDefaultConfig = true
    config.setFrom(rootProject.file("config/detekt/detekt.yml"))
    parallel = true
    autoCorrect = false
    ignoreFailures = false
}

// TASK-006: ForbiddenMethodCall exige type resolution; o `detekt` simples (so PSI) nao a executa.
// Por isso `detekt` depende de `detektMain` (producao, debug e release) e o `check` roda `detekt`.
tasks.named("detekt") {
    dependsOn("detektMain")
}

// TASK-024 (D15 = B, T20): o lint do AGP 9.3.3 traz guava 33.4.0-jre e bcprov-jdk18on 1.79, com
// avisos altos/criticos do osv-scanner; a plataforma de testes instrumentados (UTP, configuracoes
// `unified-test-platform-*`, resolvidas por `assembleDebugAndroidTest`) traz guava, bcprov e netty
// antigos. Sao ferramentas de build/teste, fora do APK: o piso corrigido vale so nessas
// configuracoes e sai quando o AGP trouxer versoes corrigidas. `releaseRuntimeClasspath` e
// `debugRuntimeClasspath` nao mudam.
fun ehFerramentaDeBuild(nome: String) = nome == "androidLintTool" || nome.startsWith("unified-test-platform")

configurations.matching { ehFerramentaDeBuild(it.name) }.configureEach {
    listOf(libs.guava, libs.bouncycastle.bcprov).map { it.get() }.forEach { piso ->
        dependencyConstraints.add(
            project.dependencies.constraints.create("${piso.group}:${piso.name}") {
                version { require(piso.version!!) }
                because("D15/TASK-024: versao sem aviso alto/critico no osv-scanner")
            },
        )
    }
}

// A UTP fixa netty 4.1.93/4.1.110 (via grpc); o grupo inteiro sobe junto para nao misturar modulos.
configurations.matching { it.name.startsWith("unified-test-platform") }.configureEach {
    resolutionStrategy.eachDependency {
        if (requested.group == "io.netty") {
            useVersion(libs.versions.nettyUtp.get())
            because("D15/TASK-024: netty 4.1.93/4.1.110 tem avisos altos/criticos no osv-scanner")
        }
    }
}

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.core.splashscreen)
    implementation(libs.androidx.datastore.core.okio)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.navigation.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.kotlinx.coroutines.core)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.okio)

    detektPlugins(libs.detekt.rules.ktlint.wrapper)

    debugImplementation(libs.androidx.compose.ui.test.manifest)
    debugImplementation(libs.androidx.compose.ui.tooling)

    testImplementation(platform(libs.androidx.compose.bom))
    testImplementation(libs.androidx.compose.ui.test.junit4)
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation(libs.okio.fakefilesystem)
    testImplementation(libs.robolectric)
    testImplementation(libs.roborazzi)
    testImplementation(libs.roborazzi.compose)
    testImplementation(libs.roborazzi.junit.rule)

    androidTestImplementation(platform(libs.androidx.compose.bom))
    androidTestImplementation(libs.androidx.compose.ui.test.junit4)
    androidTestImplementation(libs.androidx.test.ext.junit)
    androidTestImplementation(libs.androidx.test.runner)
}

// TASK-006 (O1/T9, MASVS-NETWORK-1): `check` reprova manifesto mesclado de debug ou release com INTERNET.
val verificarSemInternet = tasks.register<JavaExec>("verificarSemInternet") {
    group = "verification"
    description = "Reprova se o manifesto mesclado de debug ou release declarar INTERNET."
    val manifestos = listOf("debug", "release").map { layout.buildDirectory.dir("intermediates/merged_manifests/$it") }
    dependsOn("processDebugManifest", "processReleaseManifest")
    inputs.files(manifestos.map { fileTree(it) { include("**/AndroidManifest.xml") } })
    classpath = files()
    mainClass.set("com.sun.tools.javac.launcher.Main")
    args(listOf(rootProject.file("config/verificacao/VerificarSemInternet.java").absolutePath) + manifestos.map { it.get().asFile.absolutePath })
    outputs.upToDateWhen { false }
}

tasks.named("check") { dependsOn(verificarSemInternet) }

// O `ManifestoMescladoTest` le o manifesto mesclado de release.
tasks.withType<Test>().configureEach { dependsOn("processReleaseManifest") }

// TASK-006 (O1/T9, T20): o classpath de release nao pode trazer ferramenta de teste/analise nem
// biblioteca de rede, analytics, crash reporting ou anuncio. O `check` reprova quando uma entra.
abstract class VerificarClasspathDeRelease : DefaultTask() {
    @get:Input
    abstract val coordenadas: ListProperty<String>

    @get:Input
    abstract val proibidos: ListProperty<String>

    @TaskAction
    fun verificar() {
        require(coordenadas.get().isNotEmpty()) { "releaseRuntimeClasspath resolveu vazio: a verificacao nao prova nada" }
        val achados = coordenadas.get().filter { coordenada ->
            val grupo = coordenada.substringBefore(':')
            proibidos.get().any { regra ->
                when {
                    regra.endsWith(".") -> grupo == regra.dropLast(1) || grupo.startsWith(regra)
                    else -> coordenada.startsWith(regra)
                }
            }
        }
        if (achados.isNotEmpty()) {
            throw GradleException("releaseRuntimeClasspath traz dependencia proibida (O1, T9/T20): ${achados.sorted()}")
        }
    }
}

val verificarClasspathDeRelease = tasks.register<VerificarClasspathDeRelease>("verificarClasspathDeRelease") {
    group = "verification"
    description = "Reprova se releaseRuntimeClasspath listar teste, analise, rede, analytics, crash ou anuncio."
    coordenadas.set(
        configurations.getByName("releaseRuntimeClasspath").incoming.artifacts.resolvedArtifacts.map { artefatos ->
            artefatos.mapNotNull { artefato ->
                (artefato.id.componentIdentifier as? ModuleComponentIdentifier)?.let { "${it.group}:${it.module}" }
            }.distinct()
        },
    )
    // Regra terminada em "." = grupo e subgrupos; senao, prefixo de `grupo:modulo`.
    proibidos.set(
        listOf(
            // teste e analise
            "org.robolectric.", "io.github.takahirom.", "androidx.test.", "androidx.test:",
            "androidx.compose.ui:ui-test",
            "junit:junit", "org.junit.", "org.hamcrest.", "org.mockito.", "io.mockk.", "dev.detekt.",
            "io.gitlab.arturbosch.detekt.", "com.pinterest.", "com.squareup.okio:okio-fakefilesystem",
            // rede
            "com.squareup.okhttp.", "com.squareup.okhttp3.", "com.squareup.retrofit.", "com.squareup.retrofit2.",
            "io.ktor.", "com.android.volley.", "com.github.bumptech.glide.", "io.coil-kt.", "com.apollographql.",
            "org.chromium.", "com.google.net.cronet.", "com.google.android.gms.", "com.google.android.play.",
            // analytics, crash, anuncio, medicao
            "com.google.firebase.", "io.sentry.", "com.bugsnag.", "com.microsoft.appcenter.", "com.facebook.",
            "com.appsflyer.", "com.mixpanel.", "com.amplitude.", "com.segment.", "com.adjust.", "com.applovin.",
            "com.unity3d.", "com.ironsource.", "com.google.android.ump.", "com.datadoghq.", "io.embrace.",
            "com.flurry.", "com.newrelic.",
        ),
    )
}

tasks.named("check") { dependsOn(verificarClasspathDeRelease) }

// TASK-007 (T20): inventario CycloneDX do que entra no APK de release. Gerado sob demanda por
// `.\gradlew.bat cyclonedxDirectBom` em `app/build/reports/cyclonedx-direct/`; nao entra no repo.
tasks.cyclonedxDirectBom {
    includeConfigs = listOf("releaseRuntimeClasspath")
    projectType = org.cyclonedx.model.Component.Type.APPLICATION
    jsonOutput = layout.buildDirectory.file("reports/sbom/amigo-oculto.cdx.json")
    xmlOutput.unsetConvention()
}

tasks.named("check") { dependsOn(tasks.cyclonedxDirectBom) }
