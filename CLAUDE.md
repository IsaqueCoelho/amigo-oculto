# Amigo Oculto: app Android

- Stack: Kotlin, Jetpack Compose e Material 3, num único módulo `:app`. Versões em `gradle/libs.versions.toml`; AGP 9 com Kotlin embutido (não aplique o plugin `kotlin-android`).
- Ambiente: JDK 17, Android SDK em `local.properties` (não versionado), Windows.
- Comandos (PowerShell, na raiz): `.\gradlew.bat check` (lint e testes unitários) · `.\gradlew.bat assembleDebug` · `.\gradlew.bat installDebug` (precisa de emulador ou aparelho).
- O app é 100% offline: sem backend e sem permissão de internet.
- `app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt` é um contrato fixo: não mude assinaturas, nomes nem o pacote.
- Textos da interface em português do Brasil.
