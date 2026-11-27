# amigo — PROJECT

objective:
product: App Android de amigo oculto (Kotlin, Jetpack Compose, Material 3), 100% offline — sem backend e sem permissão de internet.
users:
repo_path: C:\Users\Isaque\Projects\amigo-b
design_approved:
waves_done:
push_after_wave: false

## Repos

| repo | stack | default_branch | runner | build | lint | test | e2e |
|------|-------|----------------|--------|-------|------|------|-----|
| . | android | caminho-b | local | `.\gradlew.bat assembleDebug` | `.\gradlew.bat lint` | `.\gradlew.bat testDebugUnitTest` | — |

## Environment

| tool | found | version | status |
|------|-------|---------|--------|
| git | yes | 2.55.0.windows.5 | OK |
| gh | yes | logged in | OK (opcional) |
| JDK | yes | 17.0.8 | OK |
| Android SDK | yes | %LOCALAPPDATA%\Android\Sdk (platforms até android-37.0, build-tools 37.0.0) | OK — ANDROID_HOME via settings.local.json |
| adb | yes | 1.0.41 (37.0.0) | OK |
| AVD | yes | Pixel_3a_API_30, Pixel_3a_API_34_extension_level_7_x86_64 | OK |
| emulator accel | yes | WHPX | OK |

## Product

## Decisions

## Open decisions

## Constraints
- 100% offline: sem backend e sem permissão de internet.
- `app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt` é contrato fixo: não mudar assinaturas, nomes nem o pacote.
- Textos da interface em português do Brasil.
- AGP 9 com Kotlin embutido: não aplicar o plugin `kotlin-android`; versões em `gradle/libs.versions.toml`.
- Módulo único `:app`; namespace `com.cdi.amigooculto`; minSdk 26, compile/targetSdk 37; JDK 17.

## Gotchas

## Follow-ups

## Learnings
