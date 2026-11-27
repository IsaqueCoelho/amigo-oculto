plugins {
    alias(libs.plugins.android.application)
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

dependencies {
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.compose.material3)
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.tooling.preview)
    implementation(libs.androidx.core.ktx)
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
