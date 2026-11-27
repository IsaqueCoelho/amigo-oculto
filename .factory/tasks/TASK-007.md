---
id: TASK-007
title: supply chain — verification-metadata, lockfiles, distributionSha256Sum, .gitignore de keystore e script de varredura local
wave: W0
role: devops
repo: .
stack: android
ui: false
security: true
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: [TASK-006]
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged: .@327ce4b
---

## Objective
A cadeia de suprimentos do build fica travada: toda dependência e o próprio Gradle com hash verificado, versões resolvidas em lockfile, segredos de assinatura impossíveis de commitar e uma varredura local que diz a verdade sobre o que rodou.

## Context
- Segurança: `docs/security/TASK-005/THREAT-MODEL.md` → bloco **N1** (copiado nos critérios), T20.
- Depois da TASK-006 (já no branch padrão): o conjunto de dependências está completo — esta task cobre `implementation`, `test`, `androidTest`, `debug`, detekt, lint e plugins de build.
- Arquivos: `gradle/wrapper/gradle-wrapper.properties` (Gradle 9.8.0-bin, `validateDistributionUrl=true`), `gradle/wrapper/gradle-wrapper.jar`, `.gitignore`, `gradle.properties` (configuration cache ligado), `build.gradle.kts`/`app/build.gradle.kts`/`settings.gradle.kts` (só o que `dependencyLocking` exigir).
- Expected files: `gradle/verification-metadata.xml`, `app/gradle.lockfile` (e os locks que o Gradle gerar), `gradle/wrapper/gradle-wrapper.properties`, `gradle/wrapper/gradle-wrapper.jar.sha256` (ou registro equivalente em `scripts/`), `.gitignore`, `scripts/seguranca.ps1`.
- A TASK-008 corre em paralelo e **não** mexe em build nem em dependências; o emulador não é necessário aqui (use `assembleDebugAndroidTest` para resolver as dependências de androidTest, nunca `connectedDebugAndroidTest`).
- Ferramentas locais (`gitleaks`, `osv-scanner`, `semgrep`) podem estar ausentes: ausente = `NOT RUN (ausente)`, nunca verde.

## Requirements
1. `gradle/verification-metadata.xml` com SHA-256 de todas as configurações (gerado por `--write-verification-metadata sha256`, cobrindo `assembleDebug`, `assembleRelease`, `assembleDebugAndroidTest`, `testDebugUnitTest`, `lint`, `detekt` e `check`); `--dependency-verification=strict` passa; alterar um hash numa cópia o faz falhar (prove com um comando, sem commitar o hash errado).
2. Lockfiles do Gradle (`dependencyLocking`, `lockAllConfigurations()` ou o escopo compatível com AGP 9 + configuration cache) commitados.
3. `distributionSha256Sum` no `gradle-wrapper.properties` (sha oficial do 9.8.0-bin, conferido contra `https://services.gradle.org/distributions/gradle-9.8.0-bin.zip.sha256`) e o hash do `gradle-wrapper.jar` registrado em arquivo versionado.
4. `.gitignore` cobre `*.jks`, `*.keystore`, `*.p12`, `keystore.properties`.
5. `scripts/seguranca.ps1` roda `gitleaks` (histórico inteiro), `osv-scanner` (sobre os lockfiles) e `semgrep --config p/default` localmente, imprime uma linha por ferramenta e `NOT RUN (ausente)` quando não houver o binário; o JSON bruto nunca entra no repo.
6. SBOM CycloneDX gerado pelo build **se** o plugin for compatível com AGP 9 e configuration cache; senão o lockfile é o inventário e a incompatibilidade vai para `## Report` (o tech-lead a leva a `## Gotchas`).

## Constraints
- `docs/` e `.factory/` são somente leitura para esta task; precisar mudar algo ali = `BLOCKED`.
- Fora de escopo: qualquer código de produto, manifesto, dependências novas ou mudança de versão (se uma versão precisar mudar para ser verificável, `BLOCKED` com a razão); CI.
- Não commitar keystore, senha nem token; nada de rede além do download de dependências e do `.sha256` do Gradle.

## Acceptance Criteria
- [ ] `gradle/verification-metadata.xml` com SHA-256 commitado; `.\gradlew.bat --dependency-verification=strict assembleDebug` passa e falha se um hash for alterado em fixture (T20, MASVS-CODE-3).
- [ ] Lockfiles do Gradle (`dependencyLocking`) commitados; `osv-scanner` sobre eles roda com **0** vulnerabilidades altas/críticas com correção disponível, ou a linha é `NOT RUN (ausente)` com o motivo (T20).
- [ ] `gradle-wrapper.properties` com `distributionSha256Sum`; `gradle/wrapper/gradle-wrapper.jar` com hash registrado (T20).
- [ ] `.gitignore` cobre `*.jks`, `*.keystore`, `*.p12`, `keystore.properties`; `gitleaks detect` (histórico inteiro) → 0, ou `NOT RUN (ausente)` (T20).
- [ ] Script `scripts/seguranca.ps1` roda `gitleaks`, `osv-scanner` e `semgrep --config p/default` localmente e imprime uma linha por ferramenta; ferramenta ausente = `NOT RUN (ausente)`, nunca verde.
- [ ] SBOM CycloneDX gerado pelo build se o plugin for compatível com AGP 9 e configuration cache; senão o lockfile é o inventário e a incompatibilidade é registrada no Report.
- [ ] `.\gradlew.bat check` e `.\gradlew.bat assembleDebug` continuam verdes com a verificação e os locks ligados (lint e detekt com 0 achados).

## Report — devops, 2026-11-27 02:11–02:26

STATUS: DONE
SUMMARY: Cadeia de suprimentos travada no branch `task/TASK-007` (worktree `.worktrees/TASK-007`, 3 commits sobre `62cefb7`): `verification-metadata.xml` SHA-256 (737 componentes), lockfile `app/gradle.lockfile`, wrapper 9.8.0 com `distributionSha256Sum` e hash do jar registrado, `.gitignore` de keystore, SBOM CycloneDX no `check` e `scripts/seguranca.ps1`. Um critério não fechou: o `osv-scanner` acha 5 avisos alto/crítico, todos na ferramenta de lint do AGP (ver ISSUES).
CHANGES:
- gradle/verification-metadata.xml — SHA-256 de tudo que `assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lint detekt check` resolve, mais o plugin CycloneDX; `verify-signatures=false` (só hash).
- app/gradle.lockfile, settings-gradle.lockfile — `dependencyLocking { lockAllConfigurations() }` em `allprojects` (build.gradle.kts); 378 pacotes.
- build.gradle.kts — bloco de locking e `cyclonedx` (apply false).
- app/build.gradle.kts, gradle/libs.versions.toml — plugin `org.cyclonedx.bom` 3.6.1; `cyclonedxDirectBom` (só `releaseRuntimeClasspath`, JSON em `app/build/reports/sbom/amigo-oculto.cdx.json`, fora do repo) ligado ao `check`.
- gradle/wrapper/gradle-wrapper.properties — `distributionSha256Sum=bafd5ce9…58e6c` (igual ao `.sha256` oficial e ao `checksum` de `services.gradle.org/versions/all`); `retries`/`retryBackOffMs` acrescentados pelo gerador.
- gradle/wrapper/gradle-wrapper.jar, gradlew, gradlew.bat — regenerados por `gradlew wrapper --gradle-version 9.8.0`: o jar antigo (`76805e32…`) era o oficial do Gradle 9.0/9.1, não do 9.8.0; o novo bate com o `wrapperChecksum` oficial do 9.8.0.
- gradle/wrapper/gradle-wrapper.jar.sha256 — `238e777f…abd5  gradle-wrapper.jar`.
- .gitignore — `*.jks`, `*.keystore`, `*.p12`, `keystore.properties` (confirmado com `git check-ignore -v`).
- scripts/seguranca.ps1 — gitleaks (histórico), osv-scanner (todos os `gradle.lockfile`, conta CVSS ≥ 7), semgrep `p/default`, hash do wrapper; uma linha por ferramenta, `NOT RUN (ausente)` sem binário; JSON bruto em pasta temporária apagada; saída 0 limpo / 1 achados ou erro / 2 algo não rodou.
VALIDATION:
- `.\gradlew.bat --dependency-verification=strict --rerun-tasks --no-build-cache assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lint detekt check` → PASS (verificação estrita e locks, 136 tarefas executadas).
- Hash alterado em `verification-metadata.xml` (okio-jvm), `--dependency-verification=strict assembleDebug` → FAIL ("Dependency verification failed for configuration ':app:kotlinBuildToolsApiClasspath'"); arquivo restaurado, nada commitado.
- `.\gradlew.bat clean` e `check assembleDebug assembleRelease assembleDebugAndroidTest lint detekt` → PASS (lint "no new issues", detekt 0, SBOM gerado, 125 componentes com purl); `check assembleDebug` final → PASS.
- `--write-verification-metadata` repetido com `--rerun-tasks` → arquivo idêntico (estável); `--write-locks` repetido → lockfile idêntico.
- `powershell scripts\seguranca.ps1` → gitleaks OK (13 commits, 0); osv-scanner ACHADOS (5); semgrep OK (4 achados: 1 aceito, 3 fora de escopo, ver abaixo); wrapper-jar OK; saída 1.
ISSUES:
- Critério osv-scanner NÃO atendido: 5 avisos alto/crítico com correção — guava 33.4.0-jre (GHSA-xxph-c9ww-hj94, 8.2) e bcprov-jdk18on 1.79 (GHSA-574f-3g2m-x479 9.3, GHSA-9pwp-9qqc-pr26 9.3, GHSA-p93r-85wp-75v3 8.9, GHSA-qp49-qgx5-5m26 8.7). Todos só na configuração `androidLintTool` (ferramenta de lint do AGP 9.3.3, não vai ao APK; `releaseRuntimeClasspath` está limpo). A correção exige forçar versões na `androidLintTool` ou subir o AGP: mudança de versão, fora do escopo desta task, então não fiz. Também há avisos médios/baixos (commons-lang3, httpclient, bcpkix) na mesma configuração.
- CEO-DECISION: avisos alto/crítico na ferramenta de lint do AGP (fora do APK): aceitar, forçar versões, ou esperar o AGP? · opções: A) aceitar e documentar até o próximo AGP B) constraint em `androidLintTool` (guava ≥ 33.7.2, bcprov ≥ 1.86) numa task de devops C) subir o AGP · recomendação: B · seguiu: A
- Locking do `buildscript` classpath não entrou: com `activateDependencyLocking()` o Gradle 9.8 reprova o `classpath` ("junit:junit:4.13.2 e hamcrest-core:1.3 não fazem parte do lock") mesmo logo após `--write-locks`, por causa do plugin roborazzi. O classpath dos plugins fica coberto só por `verification-metadata.xml` (versões exatas no catálogo). Candidato a `## Gotchas`.
- `--write-locks` e `--write-verification-metadata` não aceitam o mesmo tipo de execução do dia a dia: regravar exige `--no-configuration-cache` para o metadata; isso e o comando exato vão no cabeçalho dos arquivos gerados / abaixo em Rollback.
- SBOM: o plugin CycloneDX 3.6.1 é compatível com AGP 9.3.3 e configuration cache (entrada reutilizada); emite o aviso "Configuration 'releaseRuntimeClasspath' was resolved during configuration time" (custo de configuração, sem falha). É dependência de build nova, prevista no requisito 6.
- semgrep `p/default`: 4 achados. `exported_activity` na MainActivity (launcher, precisa ser exportada; `ManifestoMescladoTest` garante que é a única) está aceito no script com o id TASK-007; 3 `insecure-object-assign` estão em `docs/design/**/proto.js` (protótipos, fora do APK), excluídos do scan por `--exclude docs/design`.
- Não verificado: `verification-metadata.xml` foi gerado com CRLF (Windows); o Git normaliza para LF e o Gradle aceitou o arquivo commitado. Clean run com `GRADLE_USER_HOME` vazio não foi feito (usei `--rerun-tasks --no-build-cache`); para provar: `$env:GRADLE_USER_HOME=<pasta vazia>; .\gradlew.bat check`.
- Criação do worktree: o tech-lead não tinha criado `.worktrees/TASK-007`; criei por conta própria a partir de `caminho-b` (copiando `local.properties`). `.factory/tasks/TASK-007.md` é não rastreado e foi editado no checkout principal.
FOLLOW-UP:
- Task de devops: resolver os 5 avisos da `androidLintTool` (opção B) ou subir o AGP; depois `scripts/seguranca.ps1` deve sair com 0.
- Gotchas sugeridos: (1) regravar verificação = `.\gradlew.bat --write-verification-metadata sha256 --no-build-cache --no-configuration-cache assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lint detekt check`; (2) regravar locks = mesmos alvos com `--write-locks`; (3) buildscript fora do lock (acima); (4) `osv-scanner` só reconhece arquivos chamados `gradle.lockfile`, e no PATH desta máquina o `osv-scanner` sem extensão é um atalho (o script usa `osv-scanner-bin.exe`).
- Quem mudar uma dependência precisa regravar locks e metadata na mesma task.
- Rollback: `git revert` dos 3 commits (`aec1fe1`, `4dd7680`, `439415f`) ou apagar o branch `task/TASK-007`; voltar o wrapper antigo é `git checkout 62cefb7 -- gradle/wrapper gradlew gradlew.bat`.

## Review — reviewer, 2026-11-27 03:22–03:40

VERDICT: APPROVE
CRITERIA:
- [x] verification-metadata.xml SHA-256 + strict passa + falha com hash alterado — MET (818 componentes, 1446 sha256, sem `trusted-artifacts`/`ignored-keys`/md5/sha1; `--dependency-verification=strict check assembleDebug assembleRelease assembleDebugAndroidTest lint detekt` PASS; em cópia do HEAD fora do repo, o primeiro sha256 adulterado fez `assembleDebug` falhar: "Dependency verification failed for configuration ':app:androidApis' ... activity-1.13.0.aar")
- [ ] Lockfiles commitados; osv-scanner com 0 alto/crítico com correção — NOT MET, por causa externa à task: `scripts/seguranca.ps1` reproduz 5 avisos (guava 33.4.0-jre; bcprov-jdk18on 1.79 x4), todos só na configuração `androidLintTool` (app/gradle.lockfile:215, :286; as versões corrigidas já estão nos classpaths de teste). Corrigir exige mudança de versão/AGP, vetada pelas Constraints; o developer registrou CEO-DECISION (seguiu A). Os lockfiles em si estão commitados e funcionam (build passa com locks; `settings-gradle.lockfile` + `app/gradle.lockfile`).
- [x] distributionSha256Sum + hash do wrapper jar registrado — MET (`bafd5ce9…58e6c` igual a `gradle-wrapper-9.8.0-bin.zip.sha256` e ao `checksum` de services.gradle.org/versions/all, conferidos agora; jar `238e777f…abd5` igual ao `gradle-9.8.0-wrapper.jar.sha256` oficial e ao `sha256sum` local; o jar anterior era de outra versão, regeneração justificada)
- [x] .gitignore cobre *.jks, *.keystore, *.p12, keystore.properties; gitleaks 0 — MET (diff do .gitignore; script: gitleaks OK, histórico inteiro, 0)
- [x] scripts/seguranca.ps1 — MET (uma linha por ferramenta; ausente = `NOT RUN (ausente)` com exit 2; JSON em pasta temporária apagada no `finally`; executado: gitleaks OK, osv-scanner ACHADOS, semgrep OK com 1 aceitação nominal e restrita ao manifesto, wrapper-jar OK; worktree limpo depois)
- [x] SBOM CycloneDX se compatível — MET (plugin 3.6.1 compatível com AGP 9.3.3 e configuration cache; só `releaseRuntimeClasspath`; saída em `build/`, fora do repo; ligado ao `check`; incompatibilidade nenhuma, aviso de resolução em configuração relatado)
- [x] check e assembleDebug verdes com verificação e locks — MET (comando acima: BUILD SUCCESSFUL, configuration cache reutilizado, lint e detekt sem achados)
- design acceptance checks — n/a (ui: false) · security acceptance checks — DELEGATED (security-analyst)
FINDINGS:
- MINOR: o critério osv-scanner (N1, 2º item) só fecha se o CEO responder A (aceitar `androidLintTool` até o próximo AGP) ou depois de uma task devops da opção B; com B/C o `seguranca.ps1` continua saindo 1. O tech-lead deve numerar a CEO-DECISION em `## Open decisions` e, se for B, abrir a task. Não é rework desta task (a correção está vetada pelas Constraints).
- MINOR: `gradle-wrapper.properties` ganhou `retries=0` e `retryBackOffMs=500` do gerador `wrapper`; inofensivo, só registro.
- MINOR: o buildscript classpath fora do lock (limitação do Gradle 9.8 + roborazzi) está justificado em comentário e coberto pelo verification-metadata; deve virar Gotcha.
- Hygiene: nenhum arquivo em `docs/` ou `.factory/` alterado pelos 3 commits (`git diff --stat` conferido); commits citam TASK-007; sem código de produto, manifesto ou versão alterados (única dependência nova: plugin cyclonedx, prevista no R6).
VERIFIED: `git diff caminho-b...HEAD` (13 arquivos); `.\gradlew.bat --dependency-verification=strict check assembleDebug assembleRelease assembleDebugAndroidTest lint detekt` → PASS (muitas tarefas UP-TO-DATE pelo cache compartilhado; lint/detekt executados); fixture adulterada em cópia fora do repo → FAIL esperado; `scripts/seguranca.ps1` → linhas acima; hashes do wrapper conferidos online. Não verificado: build limpo com `GRADLE_USER_HOME` vazio.
REVIEWED: 439415f

## Review — security-analyst, 2026-11-27 03:37–03:50

VERDICT: APPROVE
CHECKS:
- [x] N1-1 `verification-metadata.xml` SHA-256, strict passa e falha com hash alterado — PASS (818 componentes; sem `trusted-artifacts`, `ignored-keys`, md5/sha1 nem `trust`; `verify-metadata=true`, `verify-signatures=false` aceitável pois só hash é exigido; a prova da fixture adulterada é a do reviewer e do developer, não repeti o build completo)
- [ ] N1-2 lockfiles commitados e `osv-scanner` com 0 alto/crítico com correção — FAIL parcial, risco residual: lockfiles OK (`app/gradle.lockfile` 378 pacotes, `settings-gradle.lockfile`); `scripts/seguranca.ps1` reproduz 5 avisos (guava 33.4.0-jre CVSS 8.2; bcprov-jdk18on 1.79 x4, 8.7 a 9.3), todos só na configuração `androidLintTool` (app/gradle.lockfile:215 e :286), ferramenta de lint do AGP que roda no build e não vai ao APK; `releaseRuntimeClasspath` fora dos avisos. Corrigir exige mudança de versão, vetada pelas Constraints da task. Tratado como residual abaixo, com CEO-DECISION
- [x] N1-3 `distributionSha256Sum` e hash do wrapper jar — PASS (`bafd5ce9…58e6c` igual ao `.sha256` oficial de gradle-9.8.0-bin.zip, conferido agora com `curl -L`; jar `238e777f…abd5` igual ao `gradle-9.8.0-wrapper.jar.sha256` oficial e ao `sha256sum` local; registro em `gradle/wrapper/gradle-wrapper.jar.sha256`; `validateDistributionUrl=true` mantido; `gradlew` regenerado sem mudança além de cabeçalho e remoção de `CLASSPATH`)
- [x] N1-4 `.gitignore` de `*.jks`, `*.keystore`, `*.p12`, `keystore.properties`; gitleaks histórico → 0 — PASS (diff do `.gitignore`; `git ls-files` sem keystore; `seguranca.ps1`: gitleaks OK, histórico inteiro; sem `signingConfigs` em `app/build.gradle.kts`)
- [x] `seguranca.ps1` diz a verdade — PASS (executado: uma linha por ferramenta; ausente = `NOT RUN (ausente)` e exit 2; erro de ferramenta = `ERRO`, não verde; JSON em pasta temporária apagada no `finally`, `git status` limpo depois; a aceitação do semgrep é nominal, restrita a `AndroidManifest.xml` e `*exported_activity`; `--exclude docs/design` só cobre os protótipos `proto.js` fora do APK)
- [x] SBOM CycloneDX — PASS (plugin 3.6.1, só `releaseRuntimeClasspath`, saída em `build/`, fora do repo)
FINDINGS:
- MINOR: T20 · app/gradle.lockfile:215, :286 — guava 33.4.0-jre e bcprov-jdk18on 1.79 vulneráveis (5 avisos alto/crítico com correção) na `androidLintTool`; caminho para dano: apenas se o lint processar entrada hostil (hoje só o código do próprio repo), sem presença no APK — constraint de `androidLintTool` (guava >= 33.7.2, bcprov >= 1.86) em task de devops que regrave locks e metadata — `seguranca.ps1` sair 0
- MINOR: `buildscript` classpath fora do lockfile (limitação do Gradle 9.8 com roborazzi); coberto por `verification-metadata.xml` com versões exatas no catálogo; vira Gotcha
- MINOR: `verify-signatures=false`: a integridade vem só do hash gerado na primeira resolução (trust on first use); aceitável para o desenho do projeto, o diff do metadata deve ser revisado em toda mudança de dependência
SCAN: seguranca.ps1 → gitleaks 0 (histórico inteiro) · osv-scanner 5 alto/crítico (guava, bcprov, só `androidLintTool`) · semgrep 0 (1 aceito, launcher exportada) · wrapper-jar OK · trivy não faz parte do script (NOT RUN, sem IaC/Dockerfile no repo)
VERIFIED HOW: ran scanner, code inspection do diff completo (13 arquivos), hashes oficiais conferidos online; não reexecutei o build estrito (o reviewer e o developer o fizeram) nem build limpo com `GRADLE_USER_HOME` vazio
NOTES:
- A aprovação mantém o item N1-2 como risco residual aceito até o gate: o critério literal do modelo (0 alto/crítico com correção) não fecha, e a causa não cabe nesta task. Quando a CEO-DECISION for respondida: A fecha o residual; B exige a task devops abaixo.
- Buracos no modelo: o bloco N1 deveria excluir configurações de ferramenta de build (`androidLintTool`, `kotlinBuildToolsApiClasspath`) do critério osv, ou dizer que são aceitas com prazo.
CEO-DECISION: avisos alto/crítico na `androidLintTool` do AGP (fora do APK): aceitar ou corrigir? · opções: A) aceitar e documentar até o próximo AGP B) constraint em `androidLintTool` numa task devops C) subir o AGP · recomendação: B · seguiu: A (a task entrega o estado atual e o risco fica registrado como residual; é a mesma decisão do Report do developer, numerar uma só vez)
FOLLOW-UP:
- NEW STUB: devops, repo `.`, stack android, size S, wave W0/W1 — constraints em `androidLintTool` (guava >= 33.7.2, bcprov >= 1.86), regravar locks e `verification-metadata.xml`, `scripts/seguranca.ps1` sair 0; só se a CEO responder B ou C.
- Gotchas sugeridos (já listados pelo developer): comando de regravar metadata e locks, buildscript fora do lock, `osv-scanner` só lê `gradle.lockfile`.
