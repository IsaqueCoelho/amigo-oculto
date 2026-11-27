plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.cyclonedx) apply false
    alias(libs.plugins.detekt) apply false
    alias(libs.plugins.kotlin.compose) apply false
    alias(libs.plugins.kotlin.serialization) apply false
    alias(libs.plugins.roborazzi) apply false
}

// TASK-007 (T20, MASVS-CODE-3): versoes resolvidas travadas em lockfile; mudar uma versao exige
// regravar com `.\gradlew.bat <tarefas> --write-locks` e revisar o diff dos `*.lockfile`.
// O classpath dos plugins (buildscript) fica fora: com `activateDependencyLocking()` o Gradle 9.8
// reprova o `classpath` ("junit:junit e hamcrest-core nao fazem parte do lock", vindos do plugin
// roborazzi) mesmo depois de `--write-locks`; ele segue coberto por `verification-metadata.xml`.

allprojects {
    dependencyLocking {
        lockAllConfigurations()
    }
}
