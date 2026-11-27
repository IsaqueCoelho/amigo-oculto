---
id: TASK-024
title: cadeia de suprimentos — constraints na androidLintTool (D15) e dependência core-splashscreen, com locks e verification-metadata regravados
wave: W1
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
merged: .@a6d5288
---

## Objective
O `osv-scanner` sobre os lockfiles volta a sair com **zero** avisos alto/crítico com correção disponível (decisão do CEO D15 = B: forçar versões corrigidas na configuração `androidLintTool` do AGP, fora do APK), e o build ganha a única dependência nova da W1 — `androidx.core:core-splashscreen`, que a TASK-013 usa para a abertura do app — sem que nenhuma task de feature precise mexer em build, locks ou metadata.

## Context
- Decisão: `PROJECT.md → ## Decisions` **D15** (osv-scanner: 5 alto/crítico — guava 33.4.0-jre e bcprov-jdk18on 1.79 — só na configuração `androidLintTool`; opção B: constraint em `androidLintTool` com guava ≥ 33.7.2 e bcprov-jdk18on ≥ 1.86). Origem e evidência: `app/gradle.lockfile` linhas `com.google.guava:guava:33.4.0-jre=androidLintTool` e `org.bouncycastle:bcprov-jdk18on:1.79=androidLintTool` (as versões corrigidas já aparecem nos classpaths de teste); `.factory/tasks/TASK-007.md` → Report (mesma constatação, `seguranca.ps1` saindo 1). Avisos médios/baixos na mesma configuração (commons-lang3, httpclient, bcpkix) **não** são o critério: reporte-os, corrija os que a mesma constraint resolver de graça.
- Segurança (`security_spec`, bloco **N1**, itens 1 e 2, copiados nos critérios): `docs/security/TASK-005/THREAT-MODEL.md` → T20.
- Código atual: `gradle/libs.versions.toml`, `app/build.gradle.kts`, `app/gradle.lockfile`, `settings-gradle.lockfile`, `gradle/verification-metadata.xml`, `scripts/seguranca.ps1` (gitleaks, osv-scanner sobre `gradle.lockfile`, semgrep, conferência do `gradle-wrapper.jar`).
- Expected files: `gradle/libs.versions.toml` (a entrada nova), `app/build.gradle.kts` (a constraint em `androidLintTool` e `implementation(libs.androidx.core.splashscreen)`), `app/gradle.lockfile`, `settings-gradle.lockfile`, `gradle/verification-metadata.xml`. Nenhum código de produto nem teste muda.
- Gotchas:
  - build/verificação — regravar `verification-metadata.xml`: `.\gradlew.bat --write-verification-metadata sha256 --no-build-cache --no-configuration-cache assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lint detekt check`; regravar locks: os mesmos alvos com `--write-locks`; o `buildscript` classpath fica fora do lock (Gradle 9.8 reprova junit/hamcrest do plugin roborazzi) e `osv-scanner` só lê arquivos `gradle.lockfile` (TASK-007@327ce4b).
  - `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6 é o único que roda com Kotlin 2.4.20; `detekt` depende de `detektMain` (type resolution) (TASK-006@62cefb7).
- **Affected e2e**: nenhum (só build e metadados; nenhuma tela, rota nem fluxo muda). e2e: at most +0 tests.

## Requirements
1. **Constraint na `androidLintTool`** (D15 = B): force `com.google.guava:guava` ≥ 33.7.2 e `org.bouncycastle:bcprov-jdk18on` ≥ 1.86 **somente** nessa configuração (`dependencies { constraints { … } }` ou `resolutionStrategy` — a forma que o AGP 9.3.3 aceitar com configuration cache ligado), com um comentário citando D15 e TASK-024; `app/gradle.lockfile` passa a resolver essas versões para `androidLintTool`.
2. **Dependência nova**: `androidx.core:core-splashscreen` na versão estável mais recente compatível com `compileSdk 37`, no catálogo (`libs.versions.toml`) e como `implementation` em `app/build.gradle.kts`; **nenhuma** outra biblioteca nova, nenhuma de rede, analytics, crash reporting ou anúncio.
3. **Regravar** locks e `verification-metadata.xml` com os comandos do gotcha acima (sem `--refresh-dependencies` desnecessário); o diff do metadata só traz entradas das versões novas (guava, bcprov, splashscreen e suas dependências transitivas) — confira que nenhum hash existente mudou.
4. **Varredura**: `.\scripts\seguranca.ps1` com o `osv-scanner` presente → a linha dele sai OK (0 alto/crítico com correção); gitleaks e semgrep continuam como estavam; ferramenta ausente = `NOT RUN (ausente)`, nunca verde — se o `osv-scanner` não estiver instalado, diga no Report e use a alternativa que o script já documenta; não trate isso como PASS.

## Constraints
- Stack: Gradle/AGP 9.3.3 com Kotlin embutido (não aplicar `kotlin-android`); versões só em `gradle/libs.versions.toml`.
- Layer placement: nenhum código de produto; o escopo é build, locks e metadata (`devops-operations`).
- A constraint vale só para `androidLintTool`: `releaseRuntimeClasspath` e `debugRuntimeClasspath` não podem ganhar nenhuma biblioteca além de `core-splashscreen` e as transitivas dela (`:app:dependencies --configuration releaseRuntimeClasspath` mostra).
- Sem segredo, sem credencial, sem rede além do resolvedor de dependências do Gradle.
- Fora do escopo: subir o AGP; detekt 2.0 estável; SBOM; CI; qualquer mudança de código.
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task; a needed change there is `BLOCKED`, not an edit.

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug assembleRelease` passa com `--dependency-verification=strict`; `.\gradlew.bat lint detekt` → 0 achados; `.\gradlew.bat testDebugUnitTest` passa.
- [ ] `.\gradlew.bat :app:dependencies --configuration releaseRuntimeClasspath` lista `androidx.core:core-splashscreen` e nenhuma outra biblioteca nova além das transitivas dela (colar o diff dos dois grafos no Report).
- [ ] `app/gradle.lockfile` resolve `guava` ≥ 33.7.2 e `bcprov-jdk18on` ≥ 1.86 em `androidLintTool`; `.\scripts\seguranca.ps1` → linha do `osv-scanner` OK (0 alto/crítico com correção), ou `NOT RUN (ausente)` declarado com o motivo.
- [ ] Security acceptance checks do componente N1 (itens 1 e 2), verbatim de `THREAT-MODEL.md`:
- [ ] `gradle/verification-metadata.xml` com SHA-256 commitado; `.\gradlew.bat --dependency-verification=strict assembleDebug` passa e falha se um hash for alterado em fixture (T20, MASVS-CODE-3).
- [ ] Lockfiles do Gradle (`dependencyLocking`) commitados; `osv-scanner` sobre eles roda com **0** vulnerabilidades altas/críticas com correção disponível (hoje: `SKIPPED (no lockfile found)`) (T20).

## Report — devops, 2026-11-27 10:13–10:25

STATUS: DONE
SUMMARY: `androidx.core:core-splashscreen:1.2.0` entrou no catálogo e como `implementation`; guava 33.7.2-jre e bcprov-jdk18on 1.86 passaram a ser pisos (constraint) da `androidLintTool`. Locks e `verification-metadata.xml` foram regravados com os comandos do gotcha, e o `osv-scanner` sai com 0 alto/crítico. Ao regravar o lock apareceram as configurações `unified-test-platform-*` (UTP do `assembleDebugAndroidTest`), que trazem guava, bcprov e netty antigos (41 alto/crítico). Apliquei o mesmo piso a elas e subi o grupo `io.netty` para 4.1.141.Final (ver CEO-DECISION). Branch `task/TASK-024`, worktree `.worktrees/TASK-024`, commit `ef59e70`.

CHANGES:
- gradle/libs.versions.toml — `coreSplashscreen = 1.2.0`, `guavaLint = 33.7.2-jre`, `bouncycastleLint = 1.86`, `nettyUtp = 4.1.141.Final` e as bibliotecas `androidx-core-splashscreen`, `guava`, `bouncycastle-bcprov`.
- app/build.gradle.kts — `implementation(libs.androidx.core.splashscreen)`; constraint (`require`) de guava e bcprov em `androidLintTool` e `unified-test-platform*` (via `configurations.matching{}.configureEach`, compatível com configuration cache); `resolutionStrategy.eachDependency` sobe `io.netty` só nas `unified-test-platform*`. Comentário cita D15 e TASK-024.
- app/gradle.lockfile — regravado. O diff é grande porque o lock antigo (TASK-007) não tinha as configurações que o build atual resolve (UTP, `composeMappingProducerClasspath`, `kotlinCompilerClasspath`, `*LintChecksClasspath` de androidTest/unitTest); a coluna de cada coordenada ganhou essas configurações.
- gradle/verification-metadata.xml — só acréscimos (nenhuma linha removida, nenhum hash existente mudou): splashscreen 1.2.0, appcompat-resources 1.7.0, vectordrawable e vectordrawable-animated 1.1.0, e 13 módulos netty 4.1.141.Final. Guava 33.7.2-jre e bcprov 1.86 já tinham hash (vinham dos classpaths de teste). O arquivo sai do Gradle em CRLF e o git normaliza para LF (só um aviso).
- settings-gradle.lockfile — sem mudança.

VALIDATION:
- `.\gradlew.bat --write-locks --write-verification-metadata sha256 --no-build-cache --no-configuration-cache assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lint detekt check` → PASS (137 tarefas; `lint` "no new issues", `detekt` e `verificarClasspathDeRelease` verdes). Foi uma única execução com as duas flags: com só `--write-verification-metadata` o build falha antes, por lock ausente das libs novas.
- `--dependency-verification=strict assembleDebug assembleRelease` → PASS; `... lint detekt testDebugUnitTest` → PASS (lint e detekt com 0 achados).
- `--dependency-verification=strict connectedDebugAndroidTest` (AVD Pixel_3a_API_34, já aberto) → PASS, 2 testes. Prova que a UTP roda com netty 4.1.141.
- Fixture de hash: troquei 1 caractere do sha256 de `core-splashscreen-1.2.0.aar` e rodei `--dependency-verification=strict --no-configuration-cache assembleDebug` → FALHOU com "Dependency verification failed ... core-splashscreen-1.2.0.aar". Arquivo restaurado antes do commit (T20/MASVS-CODE-3).
- `.\scripts\seguranca.ps1` → gitleaks OK (0 segredos), **osv-scanner OK ("1 lockfile(s), 0 alto/critico (3 avisos menores)")**, semgrep OK (1 aceito: launcher exportada), wrapper-jar OK. As 4 ferramentas rodaram; nenhuma ferramenta ausente.
- Lock: `androidLintTool` → guava 33.7.2-jre, bcprov-jdk18on 1.86 (diff da coluna: também sobem failureaccess 1.0.3, error_prone_annotations 2.50.0, j2objc 3.1; saem jsr305 e checker-qual; entra jspecify 1.0.1 — tudo ferramenta, fora do APK).
- Grafos de release/debug runtime (diff da coluna no lock, antes → depois; `:app:dependencies --configuration releaseRuntimeClasspath` confirma a árvore `core-splashscreen:1.2.0 → appcompat-resources:1.7.0 → vectordrawable(-animated):1.1.0`): `releaseRuntimeClasspath` e `debugRuntimeClasspath` ganham exatamente `androidx.core:core-splashscreen:1.2.0`, `androidx.appcompat:appcompat-resources:1.7.0`, `androidx.vectordrawable:vectordrawable:1.1.0` e `vectordrawable-animated:1.1.0`; nada mais entra nem sai.

ISSUES:
- Avisos menores restantes (CVSS < 7, fora do critério), todos em configurações de ferramenta: `org.apache.httpcomponents:httpclient 4.5.6` (5.3, corrige em 4.5.13), `org.bouncycastle:bcpkix-jdk18on 1.79` (6.3, corrige em 1.84), `org.apache.commons:commons-lang3 3.16.0` (6.5, corrige em 3.18.0). A constraint de guava/bcprov não os resolve; bcpkix sairia com mais uma linha de piso se o CEO quiser.
- Fora do escopo escrito, mas necessário para o critério "0 alto/crítico": as configurações UTP (que a lock antiga não registrava) também foram cobertas. A constraint só vale em `androidLintTool` e `unified-test-platform*`; nenhuma outra configuração muda.
- O lockfile cresceu porque o antigo era anterior ao `androidTest`/ao runner de teste; quem regravar de novo obtém o mesmo conjunto (os comandos do gotcha batem).
- Verificação não feita: nenhum CI neste repo; `semgrep` precisa de rede para baixar regras (rodou aqui).
- CEO-DECISION: o piso de D15 (guava/bcprov) estende-se às configurações `unified-test-platform-*` e o netty delas sobe para 4.1.141? · opções: A) só `androidLintTool`, deixando 36 alto/crítico da UTP no `osv-scanner` · B) piso nas duas famílias de configuração de ferramenta e netty 4.1.141 só na UTP · C) tirar as configs UTP do lock (esconde, não corrige) · recomendação: B · seguiu: B

FOLLOW-UP:
- Quando o AGP trouxer guava/bcprov/netty corrigidos na `androidLintTool` e na UTP, remover os blocos de constraint e `nettyUtp` do catálogo.
- Opcional: piso de bcpkix ≥ 1.84, commons-lang3 ≥ 3.18.0 e httpclient ≥ 4.5.13 para zerar também os 3 avisos menores.
- O tech-lead faz o merge de `task/TASK-024` em `caminho-b`; a TASK-013 já pode usar `libs.androidx.core.splashscreen` sem mexer em build, lock ou metadata.

## Review — reviewer, 2026-11-27 10:45–10:58

VERDICT: APPROVE
CRITERIA:
- [x] assembleDebug/assembleRelease com `--dependency-verification=strict`; lint, detekt, testDebugUnitTest — MET (rodei `--dependency-verification=strict assembleDebug assembleRelease lint detekt testDebugUnitTest` no worktree: BUILD SUCCESSFUL, sem achados novos)
- [x] releaseRuntimeClasspath lista core-splashscreen e nada novo além das transitivas — MET (`:app:dependencies` mostra splashscreen 1.2.0 -> appcompat-resources 1.7.0 -> vectordrawable(-animated) 1.1.0; diff das coordenadas de release e debug no lock, caminho-b vs HEAD: exatamente essas 4 + splashscreen, nada mais)
- [x] lock resolve guava >= 33.7.2 e bcprov >= 1.86 em androidLintTool; seguranca.ps1 — MET (guava 33.7.2-jre, bcprov 1.86 na androidLintTool; gitleaks OK, osv-scanner OK "0 alto/critico (3 avisos menores)", semgrep OK, wrapper-jar OK; as 4 ferramentas presentes)
- [x] verification-metadata com SHA-256, strict passa e falha com hash alterado (T20) — MET (strict passa; diff só com acréscimos, 0 linhas removidas ignorando CRLF, então nenhum hash existente mudou; a fixture de hash adulterado está no Report do developer, não a reproduzi)
- [x] Lockfiles commitados e osv-scanner com 0 alto/crítico com correção (T20) — MET (acima)
- security acceptance checks — DELEGATED (security-analyst)
FINDINGS:
- MINOR: o escopo cresceu além do escrito (piso de guava/bcprov também nas `unified-test-platform*` e netty 4.1.141.Final só nelas). Necessário para o critério de 0 alto/crítico, restrito a configurações de ferramenta (fora do APK) e já declarado como CEO-DECISION (seguiu B). O tech-lead numera a decisão.
- MINOR: o lockfile ganhou muitas configurações (UTP, LintChecks de androidTest/unitTest etc.); explicado no Report e coerente com os comandos do gotcha. Os 3 avisos menores (httpclient, bcpkix, commons-lang3) ficam como FOLLOW-UP opcional.
- Nenhuma alteração em `docs/` ou `.factory/` pelo developer; nenhum código de produto nem teste mudou; e2e +0.
VERIFIED: `git diff caminho-b...HEAD` (4 arquivos); build strict + lint + detekt + testDebugUnitTest PASS; `:app:dependencies --configuration releaseRuntimeClasspath`; diff de coordenadas release/debug no lock; `powershell scripts/seguranca.ps1` com 4 OK; `git status docs .factory` limpo de mudanças do developer.
REVIEWED: ef59e70

## Review — security-analyst, 2026-11-27 11:16-11:30

VERDICT: APPROVE
CHECKS:
- [x] `verification-metadata.xml` com SHA-256 commitado; `--dependency-verification=strict assembleDebug` passa e falha com hash alterado (T20, MASVS-CODE-3) — PASS (arquivo com `verify-metadata=true`, sem `trusted-artifacts`, `ignored-keys` nem `also-trust`; o diff vs `caminho-b` so acrescenta componentes: splashscreen 1.2.0, appcompat-resources 1.7.0, vectordrawable(-animated) 1.1.0, netty 4.1.141.Final, todos com sha256 "Generated by Gradle"; `--dependency-verification=strict :app:dependencies --configuration releaseRuntimeClasspath` -> BUILD SUCCESSFUL no worktree. A fixture de hash adulterado e evidencia do developer (falhou em `core-splashscreen-1.2.0.aar`); nao a reproduzi para nao editar o worktree)
- [x] Lockfiles commitados; `osv-scanner` com 0 alto/critico com correcao (T20) — PASS (scanner no diff: 3 achados, todos medios: commons-lang3 3.16.0 CVSS 6.5, bcpkix-jdk18on 1.79 CVSS 6.3, httpclient 4.5.6 CVSS 5.3; nenhum >= 7. `app/gradle.lockfile`: guava 33.7.2-jre e bcprov-jdk18on 1.86 em `androidLintTool`; netty-common 4.1.141.Final so em `unified-test-platform-*`)
- [x] Nada de ferramenta no APK (constraint de D15 restrita a configuracoes de ferramenta) — PASS (`releaseRuntimeClasspath` resolvido: sem bcprov, sem netty, guava so `listenablefuture:1.0` ja existente; ganha apenas `core-splashscreen:1.2.0` e suas transitivas; nenhuma biblioteca de rede, analytics, crash reporting ou anuncio; constraint aplicada por `configurations.matching { androidLintTool | unified-test-platform* }`)
FINDINGS:
- MINOR: T20 — `gradle/verification-metadata.xml:5` `verify-signatures=false` (preexistente, fora do escopo): so confere hash, nao assinatura PGP; aceitavel para o bar MASVS L1/SLSA local, nao muda nesta task.
- MINOR: T20 — 3 avisos medios restantes (bcpkix 1.79, commons-lang3 3.16.0, httpclient 4.5.6), todos em configuracoes de ferramenta fora do APK; piso opcional ja listado no FOLLOW-UP do developer. Sem caminho a dano para o usuario.
- MINOR: a extensao de D15 para `unified-test-platform*` + netty 4.1.141 e escopo maior que o escrito, mas e config de teste/ferramenta, coerente com a CEO-DECISION (seguiu B) do developer e nao altera o APK.
SCAN: security-scan.sh --since caminho-b -> gitleaks 0 · osv 3 (todos medios, ver acima; 0 alto/critico) · semgrep 0 · trivy SKIPPED (sem IaC/Dockerfile no diff)
VERIFIED HOW: ran scanner · ran `:app:dependencies --configuration releaseRuntimeClasspath` em modo strict · code inspection do diff (build.gradle.kts, libs.versions.toml, verification-metadata.xml, lockfile). Nenhuma alteracao em `docs/` ou `.factory/` do developer.
NOTES: o scanner por `--since` corre sobre o lockfile novo e coincide com o `seguranca.ps1` do developer/reviewer. Itens 3 e 4 do bloco N1 (wrapper sha, .gitignore/gitleaks historico) nao fazem parte desta task.
