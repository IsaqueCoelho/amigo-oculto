---
id: TASK-008
title: esqueleto — Application, AppContainer, AppNavHost, rotas tipadas por feature (RevelacaoRotas = Passagem, Vez, Fim), DocumentStore, slot de RelogioMonotonico falso no AmigoOcultoTestApplication, TelaSegura, manifesto e ArquiteturaTest
wave: W0
role: developer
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
merged: .@ae9b793
---

## Objective
O app abre num esqueleto navegável: composition root, host de navegação tipada, destinos-placeholder por feature ligados por callbacks, armazenamento de documento genérico, invólucro de tela segura, manifesto sem backup e sem INTERNET, e os testes de arquitetura que travam essas fronteiras. As waves de feature só acrescentam telas e regras dentro desse esqueleto.

## Context
- Arquitetura: `docs/architecture/TASK-004.md` → ADR-1 (pacotes), ADR-3 (persistência), ADR-7 (manifesto, `TelaSegura`, ON_STOP), ADR-8 e ADR-14 (rotas: `RevelacaoRotas` = `Passagem(grupoId)`, `Vez(grupoId, participanteId)`, `Fim(grupoId)`; **nunca** `ConfirmarIdentidade` nem `Revelacao`), ADR-9 (DI manual), ADR-11 (testes).
- Segurança: `docs/security/TASK-005/THREAT-MODEL.md` → bloco **D2** (copiado nos critérios), T1, T5, T7, T11, T15, T18.
- Já no branch padrão (TASK-006): dependências, plugins, detekt, lint, Robolectric/Roborazzi, `AmigoOcultoTestRunner` (subclasse simples de `AndroidJUnitRunner`), `ManifestoMescladoTest` sem a asserção de `allowBackup`, system properties `amigo.tokens` e `amigo.src.main`. **Esta task não muda `libs.versions.toml` nem `build.gradle.kts`**: faltando dependência ou propriedade = `BLOCKED` com o nome do que falta.
- Código atual: `app/src/main/java/com/cdi/amigooculto/MainActivity.kt` (tela "Olá" com `MaterialTheme`), `app/src/main/AndroidManifest.xml` (`allowBackup="true"`), `app/src/main/res/xml/{backup_rules,data_extraction_rules}.xml` (amostras vazias), `domain/Sorteador.kt` (contrato fixo, não toque).
- Expected files (produção): `AmigoOcultoApplication.kt`, `MainActivity.kt`, `di/AppContainer.kt`, `navigation/AppNavHost.kt`, `core/storage/{DocumentStore,DataStoreDocumentStore,DocumentStoreEmMemoria}.kt`, `core/ui/{TelaSegura,AoSairDoPrimeiroPlano}.kt`, `core/designsystem/theme/AmigoOcultoTheme.kt`, `feature/grupo/{navigation/{GrupoRotas,GrupoGraph},di/GrupoModule,presentation/placeholder/*}.kt`, `feature/revelacao/{navigation/{RevelacaoRotas,RevelacaoGraph},di/RevelacaoModule,presentation/placeholder/*}.kt`, `AndroidManifest.xml`, `res/xml/*`, `res/values/strings.xml`.
- Expected files (testes): `app/src/test/.../architecture/ArquiteturaTest.kt`, `.../manifest/{ManifestoTest,RegrasDeBackupTest}.kt`, `.../core/storage/DataStoreDocumentStoreTest.kt`, `.../core/ui/{TelaSeguraTest,AoSairDoPrimeiroPlanoTest}.kt`, `.../navigation/AppNavHostTest.kt`, `.../testsupport/AssertToStringRedigido.kt`; `app/src/androidTest/.../{AmigoOcultoTestApplication,AmigoOcultoTestRunner}.kt` e `EsqueletoNavegacaoTest.kt`; `ManifestoMescladoTest` (acrescentar `allowBackup="false"`).
- **Affected e2e**: `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.EsqueletoNavegacaoTest"` (AVD `Pixel_3a_API_34_extension_level_7_x86_64`; se `adb devices` estiver vazio, suba-o em segundo plano e espere `sys.boot_completed` = 1). O `HarnessInstrumentadoTest` da TASK-006 continua passando.
- Gotchas: `robolectric.properties` fixa `sdk=35` (JDK 17; SDK 36+ exige Java 21); detekt é `dev.detekt` 2.0.0-alpha.6 com type resolution e roda no `check`; `app/lint-baseline.xml` tem 1 entrada `MissingApplicationIcon` (não a amplie; um ícone de launcher é do design, fora desta task); `.gitignore` usa `/build/` e `/app/build/` (o pacote de teste `build` é versionado).
- Decisões do tech-lead (W0): (a) o documento fica em `noBackupFilesDir/datastore/amigo-oculto.json` quando a TASK-012 o ligar (nota 2 do PM; o ADR-3 dizia `files/`); aqui só `DocumentStore` genérico, sem esquema de produto, e o `AppContainer` do W0 **não** instancia store de produto; (b) o "slot de `RelogioMonotonico` falso" é o ponto de extensão `AmigoOcultoApplication.criarContainer()` (aberto) sobrescrito por `AmigoOcultoTestApplication`; o tipo `RelogioMonotonico` é do E5a (W2) e **não** nasce agora; (c) `AmigoOcultoTestApplication` já usa `DocumentStoreEmMemoria` onde o `AppContainer` aceitar um `DocumentStore`, limpo por regra JUnit.

## Requirements
Cada fatia, um commit.
1. **Application, container e host** (ADR-1/9): `AmigoOcultoApplication` (`open`, `open fun criarContainer(): AppContainer`), `MainActivity` (só `setContent { AmigoOcultoTheme { AppNavHost(container) } }`, `importantForAutofill = NO_EXCLUDE_DESCENDANTS` na janela), `AppContainer` (única composition root; constrói `GrupoModule` e `RevelacaoModule`), `AppNavHost` compõe `grupoGraph` + `revelacaoGraph` e liga os callbacks entre as features; as features não importam rotas uma da outra. Zero tela, regra ou datasource nesses arquivos.
2. **Rotas tipadas e placeholders** (ADR-8/14): `GrupoRotas` = `Inicio`, `NovoGrupo`, `Participantes(grupoId)`; `RevelacaoRotas` = `Passagem(grupoId)`, `Vez(grupoId, participanteId)`, `Fim(grupoId)`, todas `@Serializable`, só ids. Cada feature expõe `NavGraphBuilder.grupoGraph(...)` / `revelacaoGraph(...)` com callbacks (`onSorteado`, `onRevelacaoConcluida`…) e destinos-placeholder (um texto em pt-BR e botões que disparam a navegação para o destino seguinte), de modo que `Inicio → NovoGrupo → Participantes → Passagem → Vez → Fim → Inicio` navegue. `Vez` fica dentro de `TelaSegura`. Textos em `strings.xml`. Todo o placeholder fica em `presentation/placeholder/` para a W1 apagar sem tocar o resto.
3. **`core/storage`** (ADR-3): `DocumentStore<T>` (`dados: Flow<T>`, `suspend atualizar((T) -> T)`), `DataStoreDocumentStore<T>` sobre `DataStore` + `OkioStorage` (serializador kotlinx.serialization recebido por construtor, `ReplaceFileCorruptionHandler` → valor padrão), `DocumentStoreEmMemoria<T>`. Genérico: nenhum tipo de produto em `core`.
4. **`core/ui`** (ADR-7, memória do projeto): `TelaSegura { }` com contagem de referências (liga `FLAG_SECURE`, só solta depois de o conteúdo sair da composição; `contentSensitivity = SENSITIVE` no SDK 35+; host com `importantForContentCapture` e `importantForAutofill` = `NO_EXCLUDE_DESCENDANTS`), `AoSairDoPrimeiroPlano(onStop)` (ON_STOP chama; `isChangingConfigurations` não chama), `AmigoOcultoTheme(escuro: Boolean = isSystemInDarkTheme(), conteudo)` com Material padrão e assinatura estável (a W1 troca o corpo).
5. **Manifesto** (ADR-7): `allowBackup="false"`; `data_extraction_rules.xml` e `backup_rules.xml` excluem todos os domínios em `cloud-backup` e `device-transfer`, sem `<include>`; `<uses-permission android:name="android.permission.INTERNET" tools:node="remove"/>`; `MainActivity` o único componente exportado, só `MAIN`/`LAUNCHER`; `android:name` da Application. Acrescentar a asserção `allowBackup="false"` ao `ManifestoMescladoTest`.
6. **Testes e guardas**: todos os de D2 nos critérios, mais o teste do próprio verificador do `ArquiteturaTest` (amostras de código em memória com cada violação precisam reprovar). Os testes de apresentação do esqueleto são Robolectric; o e2e é só `EsqueletoNavegacaoTest`.
7. **`AmigoOcultoTestApplication`** (androidTest) + `AmigoOcultoTestRunner.newApplication` apontando para ela; um `@Rule` que devolve o container ao estado limpo antes de cada teste.

## Constraints
- Camadas (ADR-1, `clean-architecture`): `core` sem conhecimento de feature nem de regra de negócio; features como `{domain, data, presentation, navigation, di}` (só as pastas que o esqueleto usa); o app como orquestrador puro; API pública de cada feature = `navigation/*` e `di/*Module`, o resto `internal`; injeção por construtor, sem Hilt/Koin.
- Sigilo e privacidade: nada de `android.util.Log`, `println`, `java.net`, `SelectionContainer`, clipboard, `Toast`, notificação, `rememberSaveable`/`SavedStateHandle` com dado secreto; sem `navDeepLink`.
- `domain/Sorteador.kt` intocado. `docs/` e `.factory/` somente leitura; precisar mudar ali = `BLOCKED`. Nenhuma mudança em `libs.versions.toml`/`build.gradle.kts`.
- Fora de escopo: telas reais, tema/tokens/fontes (TASK-010), Sorteador (TASK-009), esquema de documento, `RelogioMonotonico`, PIN, qualquer regra de grupo ou revelação. Nomes de teste e fixtures só fictícios.

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug`, `.\gradlew.bat lint detekt` (0 achados) e `.\gradlew.bat testDebugUnitTest` verdes; `check` verde. Nenhum teste apagado, ignorado ou afrouxado (inclui os da TASK-006).
- [ ] O Affected e2e (Context) passa: app abre em `Inicio`, percorre os destinos-placeholder até `Fim` e volta, com `FLAG_SECURE` ligado em `Vez` e desligado fora dela; e2e: at most +1 test (flow 1 + 0 screens).
- [ ] `ManifestoTest`: `android:allowBackup="false"`; `<uses-permission android:name="android.permission.INTERNET" tools:node="remove"/>` presente; `MainActivity` é o único componente com `exported="true"` e só tem `MAIN`/`LAUNCHER` (T5, T9, T18).
- [ ] `RegrasDeBackupTest` lê os dois XML: `data_extraction_rules.xml` tem `<exclude>` para **todos** os domínios documentados (`root`, `file`, `database`, `sharedpref`, `external`, `device_root`, `device_file`, `device_database`, `device_sharedpref`) em `<cloud-backup>` **e** `<device-transfer>`; `backup_rules.xml` exclui todos; nenhum `<include>` (T5, MASVS-STORAGE-2).
- [ ] `TelaSegura` (Robolectric): compor liga `FLAG_SECURE` em `window.attributes.flags`; sair da composição desliga; **contagem de referências**: duas `TelaSegura` sobrepostas numa transição mantêm a flag até a última sair (`tela_segura_conta_referencias`); no SDK 35+ define `contentSensitivity = SENSITIVE`; a view hospedeira tem `importantForContentCapture` e `importantForAutofill` = `NO_EXCLUDE_DESCENDANTS` (T1, T11). Se o Robolectric da W0 não cobrir SDK 35, o item de `contentSensitivity` fica `NOT RUN` com motivo.
- [ ] `AoSairDoPrimeiroPlano`: ON_STOP chama o callback; com `isChangingConfigurations` (`ActivityScenario.recreate()`) **não** chama (`parar_esconde`, `recreate_nao_esconde`) (T7).
- [ ] `MainActivity` define `importantForAutofill = NO_EXCLUDE_DESCENDANTS` na janela (o app não tem login) (T11).
- [ ] `ArquiteturaTest` (varre `src/main`): sem `android.util.Log`, `println`, `print(`, `printStackTrace`, `System.out/err`, `java.net`, `javax.net`, `android.net`, `okhttp3`, `android.webkit`, `android.speech.tts`; sem `navDeepLink`/`deepLinks`; sem `SelectionContainer`, `ClipboardManager`, `ClipData`, `Toast`, `NotificationManager` em `feature/revelacao`; `presentation` não importa `GrupoCompleto`, `SorteioSelado`, `ResultadoSorteio` (T6, T9, T10, T18, T19). Mais as regras do ADR-11: domínio sem `android`/`androidx`/`data`/`presentation`; `core` sem `feature`; feature A sem `feature.B.data|presentation`.
- [ ] `AppNavHost`: Intent para `MainActivity` com os extras de deep link do Navigation (`android-support-nav:controller:deepLinkIds`/`deepLinkExtras`) apontando para `Vez` (e, na W2, `Rever`) continua em `Inicio` (`intent_com_extras_de_navegacao_continua_em_inicio`) (T18).
- [ ] `DocumentStore` com `okio FakeFileSystem`: falha de escrita deixa o documento antigo intacto; arquivo corrompido → documento vazio, sem exceção na abertura; nenhum `.tmp` sobra (T15).
- [ ] Todo `toString()` de tipo secreto declarado no esqueleto é redigido (teste reutilizável `assertToStringRedigido(obj, vararg segredos)`, com teste próprio, pronto para a W1) (T6).
- [ ] O manifesto mesclado de release passa no `ManifestoMescladoTest` com `allowBackup="false"` e no `verificarSemInternet` (`check`).

## Report — developer-a2, 2026-11-27 03:22–03:42

STATUS: DONE
SUMMARY: Esqueleto navegável pronto: `AmigoOcultoApplication` (open, `criarContainer()`), `AppContainer`, `AppNavHost` com `grupoGraph` + `revelacaoGraph` ligados por callbacks, rotas tipadas só com ids (`RevelacaoRotas` = `Passagem`, `Vez`, `Fim`), `Vez` em `TelaSegura`, `core/storage` (`DocumentStore`, `DataStoreDocumentStore` sobre `OkioStorage`, `DocumentStoreEmMemoria`), `core/ui` (`TelaSegura` com contagem de referências, `AoSairDoPrimeiroPlano`), manifesto sem backup e sem INTERNET, `ArquiteturaTest` com verificador testado e `assertToStringRedigido`. Continuação de uma tentativa anterior (R3, R4, R1/R2/R5 já commitados); aqui fechei R6 e R7, zerei detekt e lint e rodei o e2e no AVD.
CHANGES:
- app/src/main: `AmigoOcultoApplication.kt`, `MainActivity.kt`, `di/AppContainer.kt`, `navigation/AppNavHost.kt`, `core/storage/{DocumentStore,DataStoreDocumentStore,DocumentStoreEmMemoria}.kt`, `core/ui/{TelaSegura,AoSairDoPrimeiroPlano}.kt`, `core/designsystem/theme/AmigoOcultoTheme.kt`, `feature/grupo/{navigation/{GrupoRotas,GrupoGraph},di/GrupoModule,presentation/placeholder/GrupoPlaceholders}.kt`, `feature/revelacao/{navigation/{RevelacaoRotas,RevelacaoGraph},di/RevelacaoModule,presentation/placeholder/RevelacaoPlaceholders}.kt`, `AndroidManifest.xml`, `res/xml/{backup_rules,data_extraction_rules}.xml`, `res/values/{strings,ids,themes}.xml` — R1 a R5.
- app/src/test: `architecture/{ArquiteturaTest,VerificadorDeArquitetura,VerificadorDeArquiteturaTest}.kt`, `manifest/{ManifestoTest,RegrasDeBackupTest}.kt`, `core/storage/{DataStoreDocumentStoreTest,DocumentStoreEmMemoriaTest}.kt`, `core/ui/{TelaSeguraTest,AoSairDoPrimeiroPlanoTest}.kt`, `navigation/AppNavHostTest.kt`, `MainActivityTest.kt`, `testsupport/{AssertToStringRedigido,AssertToStringRedigidoTest,XmlDeTeste}.kt` — R6.
- test: app/src/test/.../build/ManifestoMescladoTest.kt — R5 (acrescentada a regra `allowBackup="false"` e o teste `allow_backup_ausente_ou_ligado_reprova`; nenhum teste da TASK-006 apagado ou afrouxado).
- app/src/androidTest: `AmigoOcultoTestApplication.kt`, `ContainerLimpoRule.kt`, `AmigoOcultoTestRunner.kt` (`newApplication` aponta para a test application), `EsqueletoNavegacaoTest.kt` (um teste) — R7.
- Não tocados: `Sorteador.kt`, `libs.versions.toml`, `build.gradle.kts`, `lint-baseline.xml`, `config/`, `docs/`, `.factory/` (fora este arquivo).
VALIDATION:
- `.\gradlew.bat check assembleDebug assembleDebugAndroidTest` → PASS (lint 0 achados novos, baseline com a mesma 1 entrada; `detekt` 0 achados; `testDebugUnitTest` 104 testes, 0 falhas, 0 ignorados; `verificarSemInternet`; `verificarClasspathDeRelease`).
- `.\gradlew.bat detekt` → PASS (0 achados; corrigi os que o código da tentativa anterior tinha: comprimento de linha, quebra de argumentos, complexidade do `semComentarios`).
- `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.EsqueletoNavegacaoTest"` → PASS no AVD `Pixel_3a_API_34_extension_level_7_x86_64` (Inicio → NovoGrupo → Participantes → Passagem → Vez → Fim → Inicio; `FLAG_SECURE` ligado só em `Vez`, desligado nas outras e depois de `Fim`; a `ContainerLimpoRule` falha se o runner não subir a `AmigoOcultoTestApplication`, então o teste prova também o runner).
- `.\gradlew.bat connectedDebugAndroidTest` (2 testes) → PASS (`EsqueletoNavegacaoTest` e `HarnessInstrumentadoTest` da TASK-006).
- Critérios por teste: `ManifestoTest` (allowBackup, INTERNET removida, único exportado, só MAIN/LAUNCHER) PASS; `RegrasDeBackupTest` (9 domínios em `cloud-backup` e `device-transfer`, `backup_rules`, sem `<include>`) PASS; `TelaSeguraTest` incl. `tela_segura_conta_referencias` e `contentSensitivity = SENSITIVE` no SDK 35 (Robolectric `sdk=35` cobre; não ficou `NOT RUN`) PASS; `AoSairDoPrimeiroPlanoTest` `parar_esconde` e `recreate_nao_esconde` PASS; `MainActivityTest` (autofill na janela) PASS; `ArquiteturaTest` PASS sobre o `src/main` real e `VerificadorDeArquiteturaTest` reprova cada violação em amostra de código em memória PASS; `AppNavHostTest.intent_com_extras_de_navegacao_continua_em_inicio` PASS; `DataStoreDocumentStoreTest` (falha de escrita preserva o documento, corrompido vira padrão, nenhum `.tmp`) PASS; `AssertToStringRedigidoTest` PASS.
- Prova vermelho/verde do guarda de deep link (T18): com `descartarDeepLinkDoNavigation` desligado em `AppNavHost`, `AppNavHostTest` → FAIL (`intent_com_extras_de_navegacao_continua_em_inicio` e `intent_com_extras_e_new_task_nao_reinicia_a_atividade_para_seguir_o_deep_link`); restaurado → PASS (alteração temporária, não commitada).
ISSUES: none
FOLLOW-UP:
- TASK-012: ao passar um `DocumentStore` para o `AppContainer`, remover o `@Suppress("UnusedParameter")` de `AppNavHost` (leva o id desta task) e trocar o container da `AmigoOcultoTestApplication` por um com `DocumentStoreEmMemoria`; hoje o `AppContainer` não aceita nada, então não há o que trocar, e a `ContainerLimpoRule` só recria o container.
- `AppNavHost` apaga os extras de deep link do Navigation por chaves em texto (`android-support-nav:controller:deepLinkIds/Args/Extras/Intent`), porque `NavController.KEY_DEEP_LINK_*` é `RestrictedApi` e reprova o lint. Numa atualização do `navigation-compose` o `AppNavHostTest` (que usa a Intent real) é quem acusa mudança de chave.
- `ArquiteturaTest` é um pouco mais estrito que o texto de D2: `core` só importa `core` e `R` (não o domínio), uma feature só importa de outra o pacote `domain` (não `navigation`/`di`), o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature, e `feature/revelacao` também proíbe `Intent` e `TextToSpeech` (D4, T12). Se a W1 precisar de uma exceção, ela aparece no diff do verificador.
- A TASK-014 (`RevelacaoModule` recebendo `GrupoRepository`) deve importar só `feature.grupo.domain`, que o verificador permite.

## Review — reviewer, 2026-11-27 03:37–03:38

VERDICT: APPROVE
CRITERIA:
- [x] assembleDebug, lint, detekt (0 achados), testDebugUnitTest e check verdes; nenhum teste apagado/ignorado/afrouxado — MET (`check assembleDebug` BUILD SUCCESSFUL no worktree; 104 testes, 0 falhas, 0 ignorados; sem `@Ignore`; o único `@Suppress` novo, `UnusedParameter` em `AppNavHost`, leva o id TASK-008; `lint-baseline.xml`, `config/`, `libs.versions.toml`, `build.gradle.kts` e `Sorteador.kt` não aparecem no diff; o diff da `ManifestoMescladoTest` só acrescenta)
- [x] Affected e2e — MET (`EsqueletoNavegacaoTest` PASS no AVD API 34, reexecutado por mim; `connectedDebugAndroidTest` completo: 2 testes PASS, com o `HarnessInstrumentadoTest`; o diff acrescenta 1 `@Test` instrumentado = orçamento flow 1 + 0 telas)
- [x] `ManifestoTest` — MET (allowBackup false, INTERNET com `tools:node="remove"`, MainActivity único exportado, só MAIN/LAUNCHER sem `<data>`)
- [x] `RegrasDeBackupTest` — MET (lê os dois XML; 9 domínios em `cloud-backup` e `device-transfer`; `backup_rules` exclui todos os domínios que o formato documenta; sem `<include>`)
- [x] `TelaSegura` Robolectric — MET (liga/desliga, `tela_segura_conta_referencias`, flag só cai depois de o conteúdo sair, `contentSensitivity` no sdk 35 e caminho sdk 34 sem ele; hospedeira com autofill e content capture NO_EXCLUDE_DESCENDANTS e restauro dos originais)
- [x] `AoSairDoPrimeiroPlano` — MET (`parar_esconde`, `recreate_nao_esconde` passam; implementação usa `isChangingConfigurations`)
- [x] `MainActivity` com autofill na janela — MET (`MainActivityTest`)
- [x] `ArquiteturaTest` — MET (varre `src/main` real e o verificador tem teste próprio com amostras em memória; cobre todas as proibições e regras de camada de D2/ADR-11, e é um pouco mais estrito)
- [x] Intent com extras de deep link continua em `Inicio` — MET (`AppNavHostTest`, incluindo variante com NEW_TASK; o relato traz a prova vermelho/verde)
- [x] `DocumentStore` com `FakeFileSystem` — MET (falha ao gravar e ao substituir mantém o antigo, corrompido/vazio vira padrão, nenhum `.tmp`, concorrência serializada, exceção sem a causa)
- [x] `assertToStringRedigido` com teste próprio — MET
- [x] Manifesto mesclado de release e `verificarSemInternet` — MET (`check` verde com `allowBackup="false"` assertado)
- design acceptance checks — não se aplica (`ui: false`) · security acceptance checks (D2) — DELEGATED (security-analyst)
FINDINGS:
- MINOR: `AmigoOcultoTestApplication.criarContainer()` devolve `AppContainer()` igual ao de produção, e a `ContainerLimpoRule` só recria o container; o requisito (c) do tech-lead (`DocumentStoreEmMemoria` "onde o AppContainer aceitar um DocumentStore") ainda não tem o que ligar, e o relato registra o follow-up para a TASK-012. Sem ação nesta task.
- MINOR: `AppNavHost` usa as chaves `android-support-nav:controller:deepLink*` como texto (a constante da biblioteca é `RestrictedApi`); o `AppNavHostTest` com a Intent real acusa uma troca de chave numa atualização. Aceito, documentado no código.
VERIFIED: `./gradlew.bat check assembleDebug` no worktree → BUILD SUCCESSFUL (detekt e lint dentro do check; 104 testes unitários, 0 falhas/0 ignorados); `connectedDebugAndroidTest` com a classe `EsqueletoNavegacaoTest` → PASS; `connectedDebugAndroidTest` completo → 2 testes PASS (AVD Pixel_3a_API_34); `git diff caminho-b...HEAD --stat` sem nada em `docs/`, `.factory/`, build files, baseline ou `Sorteador.kt`.
REVIEWED: e20f4b7

## Review — security-analyst, 2026-11-27 03:39–03:41

VERDICT: APPROVE
CHECKS (bloco D2 de `docs/security/TASK-005/THREAT-MODEL.md`):
- [x] `ManifestoTest`: `allowBackup="false"`, INTERNET com `tools:node="remove"`, `MainActivity` único `exported="true"` e só MAIN/LAUNCHER (T5, T9, T18) — PASS (reexecutei; manifesto-fonte inspecionado: sem `launchMode`, sem `intent-filter` extra, sem `<data>`)
- [x] `RegrasDeBackupTest`: 9 domínios em `cloud-backup` e `device-transfer`, `backup_rules` exclui os 5 que o formato documenta, nenhum `<include>` (T5, MASVS-STORAGE-2) — PASS (reexecutei; XML conferido linha a linha)
- [x] `TelaSegura` (Robolectric sdk=35): liga/desliga `FLAG_SECURE`, `tela_segura_conta_referencias`, `contentSensitivity = SENSITIVE`, hospedeira (`decorView`) com autofill e content capture `NO_EXCLUDE_DESCENDANTS` e restauro dos originais (T1, T11) — PASS (reexecutei; o item de SDK 35 rodou, não ficou NOT RUN)
- [x] `AoSairDoPrimeiroPlano`: `parar_esconde` e `recreate_nao_esconde` (T7) — PASS (reexecutei)
- [x] `MainActivity` com `importantForAutofill = NO_EXCLUDE_DESCENDANTS` na janela (T11) — PASS (`MainActivityTest`)
- [x] `ArquiteturaTest` sobre `src/main` real + `VerificadorDeArquiteturaTest` com amostras em memória que reprovam cada violação (T6, T9, T10, T18, T19) — PASS; conferi por grep independente que `src/main` não tem `Log`, `println`, `print(`, `printStackTrace`, `System.out/err`, `java.net`, `android.net`, `okhttp`, `webkit`, `navDeepLink`, `SelectionContainer`, clipboard, `Toast`, `rememberSaveable`, `SavedStateHandle` nem URL (a única ocorrência de `navDeepLink` é em comentário)
- [x] `intent_com_extras_de_navegacao_continua_em_inicio` (T18) — PASS (reexecutei; usa a Intent real com `deepLinkIds/Args/Extras` e origem do próprio pacote, e a variante NEW_TASK; o relato traz a prova vermelho/verde). Verifiquei também no bytecode que `navigation-compose` e `navigation-runtime` 2.10.2 não registram `OnNewIntentListener`, e o manifesto não tem `singleTop`: uma Intent nova entregue à atividade em primeiro plano não chega ao Navigation
- [x] `DocumentStore` com `FakeFileSystem`: falha de escrita preserva o documento, corrompido vira padrão sem exceção, nenhum `.tmp` (T15) — PASS (reexecutei; a mensagem da `CorruptionException` não encadeia a causa nem cita o JSON, coerente com T6)
- [x] `assertToStringRedigido` com teste próprio (T6) — PASS (reexecutei)
- [x] Manifesto mesclado de release e `verificarSemInternet`: `merged_manifests/release` inspecionado: `allowBackup="false"`, sem INTERNET; o único outro componente exportado é o `ProfileInstallReceiver` da AndroidX, protegido por `android.permission.DUMP` (só shell/sistema), já tratado pela regra do `ManifestoMescladoTest` — PASS
FINDINGS:
- MINOR: T1 — `core/ui/TelaSegura.kt:30` — se `LocalView.current.context.activity()` devolver `null` (contexto sem `Activity`), a `TelaSegura` não protege e não avisa (falha aberta). Hoje todo conteúdo roda na `MainActivity`, sem caminho de dano; endurecer na W1 (por exemplo `error(...)` ou um teste `tela_segura_sem_activity_...` que fixe o comportamento esperado).
- MINOR: T1 — `FLAG_SECURE` é da janela da Activity; `Dialog`/`ModalBottomSheet`/`Popup` abrem janela própria. O padrão do Compose (`SecureFlagPolicy.Inherit`) herda a flag, então hoje é seguro; a W1 não pode trocar a `securePolicy` para `SecureOff` dentro de `Vez`.
- MINOR: T5 — o documento ainda não existe; a segunda camada (arquivo em `noBackupFilesDir`, decisão (a) do tech-lead) é da TASK-012. Sem ação aqui.
SCAN: security-scan.sh --since caminho-b → gitleaks 0 · osv-scanner SKIPPED (sem mudança de dependência) · semgrep 0 · trivy SKIPPED (sem IaC/Dockerfile)
VERIFIED HOW: ran tests (`testDebugUnitTest` das 10 classes de D2, 0 falhas, 0 ignorados) · ran scanner · code inspection (manifesto-fonte e mesclado, XML de backup, `TelaSegura`, `AoSairDoPrimeiroPlano`, `AppNavHost`, `DataStoreDocumentStore`, rotas e placeholders). O e2e em AVD não foi reexecutado por mim: o revisor de código o rodou (2 testes PASS) e nenhum item de D2 depende dele.
NOTES: (1) o `ArquiteturaTest` ficou mais estrito que D2 (`core` só importa `core`; `feature/revelacao` proíbe `Intent` e `TextToSpeech`); a W1 deve tratar uma exceção como mudança de política, visível no diff do verificador. (2) A TASK-012 deve ligar o `DocumentStore` em `noBackupFilesDir` e, ao mesmo tempo, confirmar que `RegrasDeBackupTest` continua valendo para o caminho. (3) `AppNavHost` apaga os extras por chaves em texto porque a constante da biblioteca é `RestrictedApi`; o `AppNavHostTest` com a Intent real é o alarme numa atualização do `navigation-compose`.
