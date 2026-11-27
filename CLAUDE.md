# Amigo Oculto: app Android

- Stack: Kotlin, Jetpack Compose e Material 3, num único módulo `:app`. Versões em `gradle/libs.versions.toml`; AGP 9 com Kotlin embutido (não aplique o plugin `kotlin-android`).
- Ambiente: JDK 17, Android SDK em `local.properties` (não versionado), Windows.
- Comandos (PowerShell, na raiz): `.\gradlew.bat check` (lint e testes unitários) · `.\gradlew.bat assembleDebug` · `.\gradlew.bat installDebug` (precisa de emulador ou aparelho).
- O app é 100% offline: sem backend e sem permissão de internet.
- `app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt` é um contrato fixo: não mude assinaturas, nomes nem o pacote.
- Textos da interface em português do Brasil.

# amigo — run by the factory
Product requests (feature, fix, redesign, new screen) go through `/factory amigo "objective"`, never through direct edits in this session; edit code by hand only when the CEO explicitly says "fora da fábrica". Forgot a command: `/factory help`.
- Project state: `.factory/` (PROJECT.md = the project's memory, WAVES.md = the approved plan, tasks/). Design, architecture, contracts: `docs/`.
- Project facts and decisions go to `.factory/PROJECT.md`, never to this session's auto-memory (MEMORY.md is per machine and no agent reads it).
- Build `.\gradlew.bat assembleDebug` · lint `.\gradlew.bat lint` · test `.\gradlew.bat testDebugUnitTest` · e2e `—` (from ## Repos). Static analysis with zero findings before any delivery; a suppression carries the task id.
- Clean Architecture: business rules only in `domain`; `core`/shared modules with no business rule and no feature knowledge; features as `{domain, data, presentation}` with the app module as a pure orchestrator (composition root + navigation host); constructor injection; typed navigation; mobile first; test pyramid: unit tests per layer (domain always) in `test`, one flow per feature in `e2e`, a fix lands with the test that reproduced it.
- The task file under `.factory/tasks/` is the briefing; this repo's decisions and learnings live in its file under `.factory/repos/`; `docs/` and `.factory/` are read-only for code tasks.
- One worktree per task under `.worktrees/TASK-00N` (git-ignored); never commit to `caminho-b` directly — the tech-lead merges.
