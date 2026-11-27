---
id: TASK-006
title: harness de testes em dois níveis, detekt, lint warningsAsErrors e verificação de manifesto sem INTERNET
wave: W0
role: devops
repo: .
stack: android
ui: false
security: true
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: []
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged: .@62cefb7
---

## Objective
O repositório passa a ter a pilha de build e de teste do ADR-11/12 provada e verde: dependências e plugins que as features vão usar, análise estática travando em zero achados, harness unitário (Robolectric + Compose ui-test + Roborazzi) e instrumentado (`connectedDebugAndroidTest` no AVD), e a checagem de manifesto sem INTERNET no `check`. Depois desta task nenhuma task de feature mexe em `libs.versions.toml` nem em dependências.

## Context
- Arquitetura: `docs/architecture/TASK-004.md` → ADR-11 (Testes), ADR-12 (Análise estática), RISKS & MITIGATIONS (fallback por ferramenta incompatível com AGP 9 + Kotlin 2.4.20).
- Segurança: `docs/security/TASK-005/THREAT-MODEL.md` → bloco **O1** (copiado nos critérios).
- Arquivos hoje: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `settings.gradle.kts`, `gradle.properties` (configuration cache ligado), `app/src/main/AndroidManifest.xml` (ainda com `allowBackup="true"`: o manifesto é da TASK-008, não toque).
- AVD: `Pixel_3a_API_34_extension_level_7_x86_64` (WHPX). Se `adb devices` não listar aparelho, suba-o em segundo plano (`emulator -avd Pixel_3a_API_34_extension_level_7_x86_64 -no-snapshot -no-audio`) e espere `adb shell getprop sys.boot_completed` = 1.
- JDK 17, Windows, comandos PowerShell na raiz (`.\gradlew.bat`). `ANDROID_HOME` vem de `.claude/settings.local.json`.
- Expected files: `gradle/libs.versions.toml`, `build.gradle.kts`, `app/build.gradle.kts`, `config/detekt/detekt.yml`, `app/src/test/resources/robolectric.properties`, `app/src/test/java/com/cdi/amigooculto/harness/*Test.kt`, `app/src/test/java/com/cdi/amigooculto/build/{VerificarSemInternetTest,ManifestoMescladoTest}.kt` + fixtures, `app/src/androidTest/java/com/cdi/amigooculto/{AmigoOcultoTestRunner,HarnessInstrumentadoTest}.kt`.
- Decisão do tech-lead (W0): o `ManifestoMescladoTest` nasce aqui com todas as asserções de O1 **exceto** `allowBackup="false"`, porque o manifesto atual ainda tem `allowBackup="true"`; a TASK-008 acrescenta essa linha ao teste quando troca o manifesto.

## Requirements
Cada fatia, um commit.
1. **Dependências e plugins** (ADR-11): plugin `kotlin.plugin.serialization`; navigation-compose (≥ 2.8, tipada), lifecycle-viewmodel-compose, lifecycle-runtime-compose, kotlinx-coroutines (+ `-test`), kotlinx-serialization-json, `datastore-core-okio`, `okio` (+ `okio-fakefilesystem` em test); `testImplementation`: Robolectric, `compose-ui-test-junit4`, Roborazzi (+ `-compose`, `-junit-rule`); `debugImplementation`: `compose-ui-test-manifest`; `androidTestImplementation`: `androidx.test:runner`, `ext:junit`, `compose-ui-test-junit4`. Tudo via catálogo, sem versão dinâmica. Registre as versões escolhidas e qualquer fallback em `## Report`.
2. **Lint** `warningsAsErrors = true`, `abortOnError = true`, sem `disable` das checagens de segurança listadas em O1; supressão só com o id `TASK-006` no comentário.
3. **detekt** (+ regras de formatação se compatíveis) com `config/detekt/detekt.yml`, `maxIssues: 0`, ligado ao `check`; `ForbiddenImport`/`ForbiddenMethodCall` conforme O1 só para `src/main`. Se a versão do detekt não rodar com Kotlin 2.4.20/AGP 9, registre o bloqueio em `## Report` (o `ArquiteturaTest` da TASK-008 assume as regras de sigilo) — nunca desligue a análise estática em silêncio.
4. **Harness unitário**: `robolectric.properties` com o maior SDK suportado pela versão escolhida (registre qual); system properties de teste no Gradle: `amigo.tokens` (= `.factory/tokens.json`) e `amigo.src.main` (= `app/src/main/java`), absolutos a partir de `rootProject.projectDir` (funciona dentro de `.worktrees/`); um teste Robolectric que compõe um `@Composable` mínimo com ui-test e captura um screenshot Roborazzi (grava e verifica) — a prova de que a pilha compõe (`validates:` da W0). Se Roborazzi for incompatível, fallback do RISKS: sem screenshots, registrado em `## Report` com uma linha para `## Follow-ups`.
5. **Verificação sem INTERNET**: tarefa Gradle `verificarSemInternet` sobre o manifesto mesclado de **debug e release**, ligada ao `check`; `VerificarSemInternetTest` com manifesto de fixture que contém `INTERNET` e precisa reprovar; `ManifestoMescladoTest` (lê `build/intermediates/merged_manifests/release/**`, com a dependência de task necessária) conforme O1, menos `allowBackup`.
6. **Classpath de release limpo**: tarefa `verificarClasspathDeRelease` no `check` que falha se `releaseRuntimeClasspath` listar Robolectric, Roborazzi, ui-test, junit, detekt ou biblioteca de rede/analytics/crash/anúncio (O1, T9/T20). Nenhum `signingConfigs` com senha literal.
7. **Harness instrumentado**: `testInstrumentationRunner = com.cdi.amigooculto.AmigoOcultoTestRunner`; `AmigoOcultoTestRunner` é só uma subclasse de `AndroidJUnitRunner` (a TASK-008 acrescenta o `newApplication`, sem mexer em build); `HarnessInstrumentadoTest` mínimo (confere o `packageName` do contexto) para provar que `connectedDebugAndroidTest` instala e roda no AVD.
8. Registre no `## Report` o comando de lint e o de e2e finais para o tech-lead gravar em `## Repos` (esperado: `.\gradlew.bat lint detekt` e `.\gradlew.bat connectedDebugAndroidTest`) e o tempo do `connectedDebugAndroidTest`.

## Constraints
- `docs/` e `.factory/` são somente leitura para esta task; precisar mudar algo ali = `BLOCKED`.
- Fora de escopo: `verification-metadata`, lockfiles, wrapper sha, `.gitignore` de keystore e script de varredura (TASK-007); manifesto, `res/xml`, `MainActivity` e qualquer código de produto (TASK-008); fontes e tema (W1).
- Não aplique o plugin `kotlin-android` (AGP 9 com Kotlin embutido). Dependência de rede, analytics, anúncio ou crash reporting é proibida em qualquer configuração.
- Hermético: nenhum teste depende de internet, relógio de parede ou ordem de execução.

## Acceptance Criteria
- [ ] `.\gradlew.bat check` e `.\gradlew.bat assembleDebug` verdes, `lint` e `detekt` com 0 achados (colar a contagem).
- [ ] `.\gradlew.bat connectedDebugAndroidTest` roda no AVD e passa (e2e: at most +1 test, o smoke do harness).
- [ ] `gradlew check` falha se o manifesto mesclado de **debug ou release** declarar `INTERNET`: tarefa `verificarSemInternet` + `VerificarSemInternetTest` com manifesto de fixture que contém a permissão e precisa reprovar (T9, MASVS-NETWORK-1).
- [ ] Teste do manifesto mesclado de release (`ManifestoMescladoTest`, lê `build/intermediates/merged_manifests/release/**`): só `uses-permission` = `${applicationId}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; só `MainActivity` exportada (mais o receiver do `profileinstaller` protegido por `DUMP`, se existir); sem `<data>`/`VIEW`/`SEND` em intent-filter; sem `android:debuggable="true"`; `allowBackup="false"` (T5, T9, T18, MASVS-PLATFORM-1) — este último item fica para a TASK-008 (decisão do tech-lead, Context).
- [ ] detekt em `config/detekt/detekt.yml` com `ForbiddenImport`/`ForbiddenMethodCall` para `android.util.Log`, `println`, `print`, `printStackTrace`, `System.out`, `System.err`, `java.net.*`, `javax.net.*`, `android.net.*`, `android.webkit.*`, `android.speech.tts.*` em `src/main`; `.\gradlew.bat detekt` verde (T6, T9).
- [ ] Lint com `warningsAsErrors` e **sem** `disable` das checagens de segurança (`AllowBackup`, `ExportedContentProvider`, `ExportedReceiver`, `ExportedService`, `UnsafeIntentLaunch`, `HardcodedDebugMode`, `SetJavaScriptEnabled`, `TrustAllX509TrustManager`, `UnspecifiedImmutableFlag`); toda supressão cita o id da task: `.\gradlew.bat lint` → 0 (MASVS-PLATFORM-1).
- [ ] Robolectric, Roborazzi, ui-test, junit e detekt só em `testImplementation`/`androidTestImplementation`/`debugImplementation`: `.\gradlew.bat :app:dependencies --configuration releaseRuntimeClasspath` não lista nenhum deles nem biblioteca de rede, analytics, crash reporting ou anúncio (T9, T20); `verificarClasspathDeRelease` reprova quando um deles entra.
- [ ] `build.gradle.kts` não define `signingConfigs` com senha literal; leitura só de `local.properties`/ambiente (T20).
- [ ] O teste Robolectric + Roborazzi roda em `testDebugUnitTest` (ou o fallback está registrado com motivo); nenhum teste foi apagado, ignorado ou afrouxado.

## Report — devops, 2026-11-27 01:30–02:08

STATUS: DONE
SUMMARY: Pilha ADR-11/12 provada e verde no worktree `.worktrees/TASK-006` (branch `task/TASK-006`, HEAD `9717b94`): dependencias no catalogo, lint `warningsAsErrors`, detekt 2.0 com type resolution e regras de sigilo/rede, harness Robolectric + ui-test + Roborazzi, `verificarSemInternet`, `verificarClasspathDeRelease` e harness instrumentado rodando no AVD. Nenhuma versao dinamica; nenhum teste apagado ou afrouxado.

COMANDOS FINAIS para `## Repos` (tech-lead):
- lint: `.\gradlew.bat lint detekt` · e2e: `.\gradlew.bat connectedDebugAndroidTest` · test: `.\gradlew.bat testDebugUnitTest` · check completo: `.\gradlew.bat check` (inclui lint, detekt, testes, `verificarSemInternet`, `verificarClasspathDeRelease`).
- `connectedDebugAndroidTest`: 36 s no total (build frio do androidTest + instalacao + 1 teste) no AVD ja ligado.

VERSOES ESCOLHIDAS (todas fixas no catalogo): navigation-compose 2.10.2 · lifecycle 2.11.1 · coroutines 1.11.0 · serialization-json 1.13.0 · datastore-core-okio 1.3.0 · okio 3.18.2 · Robolectric 4.18.1 · Roborazzi 1.79.0 · detekt `dev.detekt` 2.0.0-alpha.6 (+ `detekt-rules-ktlint-wrapper` 2.0.0-alpha.6, formatacao) · androidx.test runner 1.7.0 / ext-junit 1.2.1 · plugin `kotlin.plugin.serialization` 2.4.20.
- Robolectric `sdk=35` (+ `graphicsMode=NATIVE`) em `robolectric.properties`: o SDK 36+ exige Java 21 e o projeto e JDK 17. Sem fallback de ferramenta: Roborazzi grava e verifica um screenshot (temporario, hermetico) no `testDebugUnitTest`.
- detekt: a versao estavel 1.x nao roda com Kotlin 2.4.20; usado o 2.0.0-alpha (unica compativel). Ver ISSUES.

CHANGES:
- `gradle/libs.versions.toml`, `build.gradle.kts` — catalogo e plugins (serialization, detekt, roborazzi) de ADR-11/12.
- `app/build.gradle.kts` — dependencias por configuracao (ferramentas de teste so em test/androidTest/debug), lint, detekt (`detekt` depende de `detektMain` para type resolution), system properties `amigo.tokens`/`amigo.src.main`/`amigo.manifest.release`, runner instrumentado, tarefas `verificarSemInternet` e `verificarClasspathDeRelease` no `check`. Sem `signingConfigs`.
- `app/lint-baseline.xml` — unica entrada: `MissingApplicationIcon` (icone do launcher e entrega do design; comentario cita TASK-006). Remover quando o manifesto ganhar `android:icon`.
- `config/detekt/detekt.yml` — `ForbiddenImport`/`ForbiddenMethodCall` (Log, println/print, printStackTrace, System.out/err, java.net, javax.net, android.net, android.webkit, android.speech.tts) so em `src/main`; ktlint; excecao de formatacao para o contrato `Sorteador.kt` (nao reescrito).
- `config/verificacao/VerificarSemInternet.java` — fonte unica (so JDK): executada pela tarefa Gradle e compilada como fonte de teste.
- `app/src/test/.../build/{VerificarSemInternetTest,ManifestoMescladoTest}.kt` + `app/src/test/resources/fixtures/manifestos/*.xml` — 6 + 11 testes; `ManifestoMescladoTest` cobre O1 exceto `allowBackup="false"` (TASK-008, decisao do tech-lead).
- `app/src/test/.../harness/{ComposeRoborazziHarnessTest,PropriedadesDoHarnessTest}.kt`, `app/src/test/resources/robolectric.properties` — prova de composicao e das propriedades do harness.
- `app/src/androidTest/.../{AmigoOcultoTestRunner,HarnessInstrumentadoTest}.kt` — runner (so subclasse) e smoke.
- `.gitignore` — `build/` virou `/build/` e `/app/build/`: o padrao antigo ignorava o pacote `com/cdi/amigooculto/build/` dos testes. Nada mais mudou (keystore e varredura sao da TASK-007).

VALIDATION (no worktree, `--no-build-cache` onde indicado):
- `.\gradlew.bat clean check assembleDebug lint detekt --no-build-cache` → PASS (BUILD SUCCESSFUL em 39 s, build limpo). detekt: 0 achados (`detekt.xml` sem `<error>`); lint: "no new issues" (1 do baseline, ver acima), `lint-results-debug.xml` so com o informativo `LintBaseline`.
- Testes unitarios: 21 em `testDebugUnitTest` (11 ManifestoMesclado, 6 VerificarSemInternet, 2 Roborazzi, 2 propriedades), 0 falhas/ignorados.
- `.\gradlew.bat connectedDebugAndroidTest` → PASS, "Finished 1 tests" em `Pixel_3a_API_34_extension_level_7_x86_64`.
- Prova negativa de `verificarSemInternet`: com `INTERNET` no manifesto, `.\gradlew.bat verificarSemInternet` → FAILED listando debug e release; `testDebugUnitTest` tambem falha em `ManifestoMescladoTest` (manifesto revertido depois).
- Prova negativa de `verificarClasspathDeRelease`: com `implementation(libs.junit)` e `implementation(libs.robolectric)` → FAILED listando junit, hamcrest, androidx.test:monitor e org.robolectric:* (build revertido). Sem isso o classpath de release esta limpo (nenhuma ferramenta de teste/analise, rede, analytics, crash ou anuncio); a tarefa tambem falha se resolver vazio.
- `grep signingConfigs` em `*.kts` → nenhum.

ROLLBACK: `git revert` dos 7 commits da branch `task/TASK-006` (ou descartar o worktree `.worktrees/TASK-006` e a branch). Nada fora do repo foi alterado; o AVD ja estava ligado.

ISSUES:
- Risco aceito: detekt `2.0.0-alpha.6` e pre-release (a 1.x nao suporta Kotlin 2.4.20). `ArquiteturaTest` (TASK-008) pode assumir que as regras de sigilo existem: existem e rodam via `detektMain`/`detektDebug`/`detektRelease`. O `detekt` simples (PSI) nao executa `ForbiddenMethodCall`; por isso `detekt` depende de `detektMain`.
- Lint: `AndroidGradlePluginVersion`, `GradleDependency` e `NewerVersionAvailable` ficam desabilitadas (comentario `TASK-006` no build): consultam a rede e quebram a reprodutibilidade. Nenhuma checagem de seguranca de O1 foi desabilitada.
- Lint so pode estar verde porque o `MissingApplicationIcon` esta no baseline; a TASK-008 (manifesto) e a W1 (icone) devem remove-lo.
- Nao verificado: execucao em CI (nao ha pipeline); Roborazzi so rodou em Windows/JDK 17.
- CEO-DECISION: nenhuma.

FOLLOW-UP:
- Em `## Follow-ups`: trocar detekt para 2.0 estavel quando sair; remover `lint-baseline.xml` quando o launcher tiver icone; TASK-008 acrescenta `allowBackup="false"` ao `ManifestoMescladoTest` e o `newApplication` ao `AmigoOcultoTestRunner`.

## Review — reviewer, 2026-11-27 02:07–02:19

VERDICT: APPROVE
CRITERIA:
- [x] `check` e `assembleDebug` verdes, lint e detekt com 0 achados — MET (`gradlew check assembleDebug lint detekt` BUILD SUCCESSFUL no worktree; `detekt/{detekt,debug,release}.xml` com 0 `<error>`; lint sem achados novos, 1 entrada de baseline, ver MINOR)
- [x] `connectedDebugAndroidTest` roda no AVD e passa — MET ("Finished 1 tests on Pixel_3a_API_34_extension_level_7_x86_64(AVD) - 14", BUILD SUCCESSFUL; +1 teste e2e, dentro do orcamento)
- [x] `check` falha com INTERNET no manifesto mesclado de debug/release — MET (`verificarSemInternet` roda debug e release, falha em diretorio vazio/inexistente; `VerificarSemInternetTest` 6/6 com fixtures `com-internet*.xml`; negativa do developer registrada)
- [x] `ManifestoMescladoTest` de release (O1 menos `allowBackup`) — MET (11/11; le o merged_manifests/release recursivo, task depende de `processReleaseManifest`; cada regra tem teste que reprova com fixture; `allowBackup` fica para a TASK-008 por decisao do tech-lead)
- [x] detekt com `ForbiddenImport`/`ForbiddenMethodCall` so em `src/main` — MET (prova negativa minha numa copia em scratchpad: `Log`, `java.net.URL`, `Log.d`, `println`, `print`, `System.out.println`, `printStackTrace` reprovam em `detektMain/Debug/Release`; excludes de test/androidTest no yml)
- [x] Lint `warningsAsErrors`, sem `disable` de seguranca, supressao com id — MET (so desabilita `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable`, com comentario TASK-006; nenhuma da lista de O1)
- [x] Classpath de release sem ferramenta de teste/analise/rede/analytics — MET (`verificarClasspathDeRelease` no `check`, verde; `:app:dependencies --configuration releaseRuntimeClasspath` filtrado por robolectric/roborazzi/junit/detekt/okhttp/firebase/test → vazio; falha se resolver vazio; negativa do developer registrada)
- [x] Sem `signingConfigs` com senha literal — MET (grep em `*.kts`: nenhum)
- [x] Robolectric + Roborazzi em `testDebugUnitTest`, nada apagado/ignorado — MET (21 testes, 0 falhas/ignorados, reexecutados com `cleanTestDebugUnitTest --no-build-cache`; grava, verifica e prova que muda reprova; `sdk=35` justificado pelo JDK 17)
- design acceptance checks — n/a (ui: false) · security acceptance checks — DELEGATED (security-analyst)
FINDINGS:
- MINOR: `app/lint-baseline.xml` nasce com 1 entrada (`MissingApplicationIcon`), o que e um baseline "crescido" de 0 para 1. Aceito porque o unico conserto e `android:icon` no manifesto (fora de escopo, TASK-008/W1), o comentario cita TASK-006 e ha plano de remocao. O tech-lead deve garantir que a TASK-008 (ou a W1) remova o baseline e grave isso em `## Follow-ups`, senao o arquivo vira divida permanente.
- MINOR: detekt `2.0.0-alpha.6` e pre-release (a 1.x nao roda com Kotlin 2.4.20); risco aceito e registrado no Report, com follow-up para migrar ao estavel. As regras de sigilo/rede foram provadas efetivas (acima).
- MINOR: `verificarSemInternet` e `verificarClasspathDeRelease` ficam `outputs.upToDateWhen { false }`/sem outputs; custo desprezivel, so registro.
- Sem alteracao em `docs/` ou `.factory/` pelo developer (`git diff caminho-b...HEAD -- docs .factory` vazio). Commits referenciam TASK-006. `.gitignore` ajustado so para nao ignorar o pacote `build/` dos testes (necessario e minimo).
VERIFIED: no worktree `.worktrees/TASK-006` — `gradlew.bat check assembleDebug lint detekt` → PASS; `cleanTestDebugUnitTest testDebugUnitTest detekt verificarClasspathDeRelease --no-build-cache --rerun` → PASS (11+6+2+2 testes, 0 falhas); `connectedDebugAndroidTest` → PASS (1 teste, AVD); prova negativa de detekt em copia (`git archive` + arquivo violador) → FAIL com os 8 achados esperados; grep de `signingConfigs` → vazio. Nao verificado: CI (nao existe pipeline).
REVIEWED: 9717b94

## Review — security-analyst, 2026-11-27 02:09–02:12

VERDICT: APPROVE
CHECKS:
- [x] `check` falha com `INTERNET` no manifesto mesclado de debug ou release — PASS (`config/verificacao/VerificarSemInternet.java` varre `merged_manifests/{debug,release}`, cobre `uses-permission` e `uses-permission-sdk-23`, falha em diretorio ausente ou vazio, parser com DOCTYPE desligado; `VerificarSemInternetTest` 6/6 com fixtures `com-internet*.xml`; tarefa em `check` em `app/build.gradle.kts`; `gradlew check` BUILD SUCCESSFUL no worktree)
- [x] `ManifestoMescladoTest` de release (O1 menos `allowBackup`, decisao do tech-lead) — PASS (11 testes: permissao unica, so `MainActivity` exportada com excecao do `ProfileInstallReceiver` com `DUMP`, `<data>`/VIEW/SEND/SENDTO reprovam, `debuggable`; componente com intent-filter sem `exported` conta como exportado; cada regra tem teste negativo)
- [x] detekt `ForbiddenImport`/`ForbiddenMethodCall` em `src/main` — PASS (`config/detekt/detekt.yml`; `detekt.xml`, `debug.xml`, `release.xml` com 0 `<error>`; `detekt` depende de `detektMain` para type resolution; o reviewer provou a negativa em copia com 8 violacoes)
- [x] Lint `warningsAsErrors`, sem `disable` de seguranca — PASS (so `AndroidGradlePluginVersion`, `GradleDependency`, `NewerVersionAvailable` desabilitadas, com comentario TASK-006; nenhuma da lista de O1; sem `lint.xml`; sem `@Suppress`/`@SuppressLint`/`tools:ignore` no diff)
- [x] Classpath de release limpo — PASS (`:app:dependencies --configuration releaseRuntimeClasspath` filtrado por robolectric/roborazzi/junit/detekt/okhttp/firebase/analytics/sentry/ui-test/androidx.test → vazio; `verificarClasspathDeRelease` no `check`, falha se resolver vazio, negativa do developer registrada; ui-test-manifest e ui-tooling so em `debugImplementation`)
- [x] Sem `signingConfigs` com senha literal — PASS (grep em `*.kts` → vazio; nenhum segredo literal no diff)

FINDINGS:
- MINOR: T6/T9 — `config/detekt/detekt.yml` — `ForbiddenImport` so pega import; uso totalmente qualificado sem import (`java.net.URL(...)`, `android.util.Log.d` com wildcard `android.util.*`) so e pego por `ForbiddenMethodCall` para `Log.*`; `java.net` qualificado escapa. Sem caminho atual (nao ha codigo de producao com isso, e `INTERNET` removido bloqueia a rede de qualquer forma). Hardening: o `ArquiteturaTest` da TASK-008 deve varrer o texto de `src/main` por `java.net.`, `javax.net.`, `android.net.`, `android.webkit.`, `android.util.Log` sem depender de import.
- MINOR: T20 — lista de `verificarClasspathDeRelease` nao cobre `androidx.webkit.`, `androidx.work`, `org.jetbrains.kotlin:kotlin-test`; ampliar quando a lista for revista (sem dependencia deles hoje).
- MINOR: T20 — detekt `2.0.0-alpha.6` (pre-release, so build-time) e plugins vindos sem `verification-metadata`; coberto pelo bloco N1 (TASK-007), nada a fazer aqui.
- MINOR: `.gitignore` troca `build/` por `/build/` e `/app/build/`; aceitavel e necessario. Qualquer novo modulo precisara do seu `/<modulo>/build/`.

SCAN: security-scan.sh --since caminho-b → gitleaks 0 · osv-scanner NOT RUN (sem lockfile; entregue pela N1/TASK-007) · semgrep 0 · trivy NOT RUN (nenhum IaC/Dockerfile no diff)
VERIFIED HOW: ran scanner · ran `gradlew check` no worktree (BUILD SUCCESSFUL, lint e detekt sem achados novos) · ran `:app:dependencies --configuration releaseRuntimeClasspath` · code inspection do diff completo (build, detekt.yml, VerificarSemInternet.java, testes)
NOTES: para `## Follow-ups` do tech-lead: (1) TASK-008 acrescenta `allowBackup="false"` ao `ManifestoMescladoTest` (item pendente do bloco O1, nao fechado ainda) e um scan textual em `ArquiteturaTest`; (2) osv-scanner so passa a valer com lockfiles da TASK-007 (N1); (3) remover `app/lint-baseline.xml` quando o manifesto ganhar `android:icon`.
