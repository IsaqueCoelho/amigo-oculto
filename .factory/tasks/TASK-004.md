---
id: TASK-004
title: arquitetura — features, Sorteador, persistência local, sigilo, navegação, divisão de tasks
role: architect
phase: 1
status: DONE
worker:
attempts: 0
---

## Objective
Decidir a arquitetura do app offline de amigo oculto antes de qualquer código: limites de pacotes/features dentro do módulo `:app`, algoritmo do `Sorteador`, modelo de dados e persistência local, mecanismo de sigilo dos resultados, navegação tipada, estratégia de testes, e propor a divisão de tasks (stubs) por wave.

## Context
- `<REPO>/.factory/PROJECT.md` (`## Constraints`, `## Product`, `## Domain` RN1–RN11); `<REPO>/docs/product/TASK-001.md` (histórias S1–S24, divisão por wave sugerida).
- Contrato fixo, não mudar: `<REPO>/app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt` (Participante, Restricao, ResultadoSorteio.Sucesso/Falha, Sorteador.sortear(participantes, restricoes, seed), SorteadorProvider.criar()). Mesmo seed + mesma entrada = mesmo resultado; ninguém tira a si mesmo; falha só com motivo em pt-BR quando não existe atribuição válida.
- Repo: módulo único `:app` (AGP 9 com Kotlin embutido, sem plugin kotlin-android; versões em `gradle/libs.versions.toml`), namespace `com.cdi.amigooculto`, minSdk 26, targetSdk 37. 100% offline, SEM permissão de internet. Estrutura `clean-architecture`: features como `{domain, data, presentation}` dentro de `:app`, app como orquestrador puro (composition root + nav host), `core` sem regra de negócio, injeção por construtor (sem framework de DI pesado a não ser que justifique), navegação tipada, pirâmide de testes (unit em `test`, um fluxo e2e por feature em `e2e`). A coluna `e2e` do `## Repos` está `—`: decida o harness de testes (Compose UI test / instrumentado em emulador) e proponha o stub devops de W0.
- Aparelho compartilhado: o resultado do sorteio é segredo até a revelação de cada pessoa; nem o organizador pode ver. Considere: `android:allowBackup` e os arquivos `app/src/main/res/xml/data_extraction_rules.xml` e `backup_rules.xml` existentes, `FLAG_SECURE` (captura de tela e miniatura de recentes) na revelação, o que sobrevive a processo morto/rotação, como a revelação única é persistida (RN5–RN7), se os pares ficam em claro no armazenamento local ou protegidos (custo/benefício honesto: o organizador não é um adversário com root).

## Requirements
1. ADRs em `docs/architecture/TASK-004.md` + uma linha-índice por decisão em `PROJECT.md → ## Decisions`: pacotes/features, persistência (Room vs DataStore/arquivo; justifique o peso da dependência para um app offline pequeno), modelo, esquema e estratégia de migração (W2 traz multi-grupo, troca, refazer sorteio), algoritmo do Sorteador (correção, determinismo por seed, falha quando não há solução, desempenho para ~30 participantes e restrições densas; teste por propriedade), `SorteadorProvider.criar()`, sigilo/ciclo de vida da revelação, navegação tipada, tema (como consumir `.factory/tokens.json` quando o design system sair), testes e análise estática.
2. Decidir o comportamento do `Sorteador` com 2 participantes (o produto exige mínimo 3 só na interface; o contrato devolve `Sucesso` quando existe atribuição válida) e entradas inválidas (ids repetidos, restrição com id desconhecido).
3. PROPOSED TASK SPLIT por wave (W0 devops se precisar de harness/lint/detekt; W1 cupcake; W2 cake; W3 wedding), cada task com título, feature, camada, arquivos principais, tamanho S/M/L, `ui`, independência dentro da wave (sem tocar os mesmos arquivos — nav host, tema e composition root são pontos de colisão: crie uma task de "esqueleto" que os cria antes e as demais só acrescentam). Máx. 7 tasks de dev por wave. Marque quais tasks tocam dados pessoais/segredo (candidatas a `security: true`).
4. Sem contrato de API (não há backend). Registre em `## Decisions` que não há `docs/contracts/`.
5. `CEO-DECISION:` só para o que o CEO deve decidir (máx. 3), com recomendação.

## Constraints
- Só escreve `<REPO>/docs/architecture/TASK-004.md` e `## Decisions`/`## Constraints` de PROJECT.md. Nenhum código de produto. Não altere `Sorteador.kt`.
- A parte visual (telas) é do designer (TASK-002/003); você decide módulos, dados e bytes. Conflitos viram uma linha `CONFLICT:` no Report.

## Acceptance Criteria
- [ ] ADRs + índice em `## Decisions`.
- [ ] Divisão de tasks por wave no Report, com marcações `security`/`ui`/`size`.
- [ ] Estratégia de testes e de análise estática definida.

## Report — architect, 2026-11-26 22:47–22:58

STATUS: DONE
SUMMARY: 12 ADRs em `docs/architecture/TASK-004.md` com índice em `PROJECT.md → ## Decisions` e 3 regras novas em `## Constraints`. Decidido: pacotes `core/{storage,ui,designsystem}` + `feature/grupo` (dono do agregado) + `feature/revelacao` (só o contrato `GrupoRepository`); um documento JSON versionado em DataStore/Okio, multi-grupo desde a v1 (W2 sem migração); `Grupo` de leitura sem pares/seed, pares só dentro de `alterar` atômico; Sorteador = rejeição uniforme + emparelhamento de Kuhn (exato, Falha nomeia quem travou); 2 participantes → Sucesso; sigilo por persistir-antes-de-mostrar, `FLAG_SECURE` escopado, ON_STOP esconde, backup desligado; Navigation Compose tipada; DI manual; tokens mapeados à mão com teste de sincronia; harness e2e `connectedDebugAndroidTest` com store em memória; Lint + detekt + `ArquiteturaTest`.
CHANGES:
- docs/architecture/TASK-004.md — novo: ADR-1 a ADR-12 (opções, decisão, consequências, riscos).
- .factory/PROJECT.md — `## Decisions`: 12 linhas-índice (inclui ADR-2 "sem docs/contracts/"); `## Constraints`: sigilo, backup desligado, build só em devops/esqueleto.
VALIDATION:
- Revisão manual contra `Sorteador.kt`, `AndroidManifest.xml`, `backup_rules.xml`, `data_extraction_rules.xml`, `app/build.gradle.kts`, `libs.versions.toml`, `MainActivity.kt`, `themes.xml`, `docs/product/TASK-001.md` → PASS (nenhum código de produto alterado; nenhuma assinatura do contrato tocada).
ISSUES:
- CEO-DECISION: Quando a revelação conta como feita (RN6)? · opções: A) quando a raspadinha passa do limiar (texto atual da S6) B) no primeiro toque na raspadinha, antes de qualquer pixel do nome aparecer (quem espia parcialmente deixa a pessoa marcada como "revelada") C) só ao tocar "Esconder" · recomendação: B · seguiu: B
- CONFLICT: momento da revelação — produto/S6: "persistido ao raspar ≥ limiar" · note (ADR-7): persistido no primeiro toque, nome só carregado depois de gravado; a spec da TASK-003 deve avisar que tocar já conta, e nenhuma copy de W1 pode prometer "rever depois". RN6 em `## Domain` precisa ser reescrita pelo PM se o CEO confirmar B.
- CONFLICT: texto de `Falha.motivo` — o Sorteador (domínio) gera a mensagem; os casos (sem opção para X, ninguém pode tirar X, grupo travado por restrições com nomes, menos de 2 pessoas, repetidos) são do ADR-5/6; a redação deve vir da voz da TASK-003.
FOLLOW-UP:
- Atualizar `## Repos`: lint `.\gradlew.bat lint detekt` · e2e `.\gradlew.bat connectedDebugAndroidTest` (AVD `Pixel_3a_API_34_extension_level_7_x86_64` ligado) — depois da W0.
- Antes da W3: task de arquiteto "ADR PIN/rever" (muda RN5; hash PBKDF2 + sal, bloqueio com `Relogio`, esquema aditivo).
- PROPOSED TASK SPLIT (repo `.`, stack `android`; arquivos sob `app/src/main/java/com/cdi/amigooculto/`):
  - **W0 (devops)**
    - O1 Harness e análise estática — M · ui:false · security:false. `libs.versions.toml`, `app/build.gradle.kts`, `build.gradle.kts`: plugin `kotlin.plugin.serialization`; navigation-compose (≥2.8), lifecycle-viewmodel-compose/runtime-compose, coroutines, kotlinx-serialization-json, datastore-core-okio, okio (+ fakefilesystem em test); test: Robolectric, compose ui-test-junit4 (+ ui-test-manifest debug), coroutines-test, Roborazzi; androidTest: runner, compose ui-test, `testInstrumentationRunner = com.cdi.amigooculto.AmigoOcultoTestRunner` (classe criada na D2); detekt + `config/detekt/detekt.yml` no `check`; lint `warningsAsErrors`; task `verificarSemInternet`; system properties de teste (`amigo.tokens` → `.factory/tokens.json`, raiz de fontes para `ArquiteturaTest`). Aceite: `check` e `assembleDebug` verdes, `connectedDebugAndroidTest` roda, versões registradas; fallback de cada ferramenta incompatível registrado (RISKS da nota).
  - **W1 cupcake** (7 dev)
    - D1 Sorteador — `domain/SorteadorPorBusca.kt`, corpo de `criar()` em `domain/Sorteador.kt`, `test/.../domain/SorteadorPorBuscaTest.kt` + `SorteadorPropriedadesTest.kt` — M · ui:false · security:false. ADR-5/6. Só JUnit: pode rodar junto com O1.
    - D2 Esqueleto — `AmigoOcultoApplication`, `MainActivity`, `di/AppContainer`, `navigation/AppNavHost`, `feature/*/navigation/*Rotas.kt` + `*Graph.kt` com telas-placeholder e callbacks já ligados, `feature/*/di/*Module.kt` vazios, `core/storage/*`, `core/ui/TelaSegura.kt` + `AoSairDoPrimeiroPlano.kt`, `core/designsystem/theme/AmigoOcultoTheme.kt` (assinatura estável, Material padrão), manifesto + `res/xml/*` (ADR-7), `androidTest/.../AmigoOcultoTestRunner` + `AmigoOcultoTestApplication`, `test/.../architecture/ArquiteturaTest.kt`, testes do `DocumentStore` — M · ui:false · **security:true** (backup, FLAG_SECURE). Depende de O1.
    - D3 Design system: tema e componentes base — `core/designsystem/theme/**`, `core/designsystem/componentes/{Botoes,CampoTexto,Chip,ItemParticipante,CartaoGrupo,BarraApp,Dialogo,Snackbar,ProgressoNdeM,EstadoVazio}.kt`, `res/values/themes.xml`, `res/font/`, `TokensSincronizadosTest`, screenshots — M · **ui:true** · security:false. Depende de D2 + design-system aprovado.
    - D4 Componentes de destaque — `core/designsystem/componentes/{Raspadinha,Letreiro,CeuGradiente}.kt` (Raspadinha genérica: `onPrimeiroToque`, conteúdo só composto quando fornecido, sem semântica antes de revelar, reduce-motion) + testes/screenshots — M · **ui:true** · **security:true** (semântica do segredo). Depende de D3.
    - D5 Grupo: domínio e dados — `feature/grupo/domain/**` (Grupo, GrupoCompleto, SorteioSelado, Alteracao, ErroGrupo, GrupoRepository, portas, use cases CriarGrupo/AdicionarParticipante/EditarParticipante/RemoverParticipante/SortearGrupo/ExcluirGrupo/ObterEtapaAtual), `feature/grupo/data/**` (DTO v1, mapeadores, `GrupoRepositoryImpl`, adaptadores de id/seed/relógio, fixture `test/resources/documento/v1.json`), `feature/grupo/di/GrupoModule.kt` — L · ui:false · **security:true** (grava pares e seed). Depende de D2; paralela a D3 (usa Sorteador falso nos testes).
    - D6 Grupo: telas — `feature/grupo/presentation/{inicio,novogrupo,participantes}/**` (ViewModel + UiState + tela; sortear com motivo da Falha; começar outro grupo), `feature/grupo/navigation/GrupoGraph.kt`, `androidTest/.../GrupoFluxoTest.kt` — L · **ui:true** · security:false. S1–S4, S9, S10. Depende de D5, D3.
    - D7 Revelação — `feature/revelacao/domain/**` (Passagem, ObservarPassagem, RevelarAmigo, AmigoRevelado), `feature/revelacao/presentation/{passagem,confirmar,revelacao,fim}/**`, `feature/revelacao/navigation/RevelacaoGraph.kt`, `feature/revelacao/di/RevelacaoModule.kt`, uma linha em `di/AppContainer.kt`, `androidTest/.../RevelacaoFluxoTest.kt` (fluxo de saída W1) — L · **ui:true** · **security:true**. S5–S8, S11. Depende de D5, D4, D3; paralela a D6 (arquivos disjuntos).
    - Ordem: {O1, D1} → {D2} → {D3, D5} → {D4, D6} → {D7}. Pontos de colisão (AppContainer, AppNavHost, tema, build) são criados só por O1/D2; D3 é a única a preencher o tema; D7 a única a tocar o AppContainer depois.
  - **W2 cake**
    - E1 Restrições mútuas + motivo — `feature/grupo/domain` (par mútuo → 2 `Restricao`, remover), `presentation/restricoes/**`, entrada na tela de participantes, rota `Restricoes` — M · ui:true · security:false. S12, S13.
    - E2 Troca — `feature/grupo/domain/Troca` (validação data/valor ≥ 0), `presentation/troca/**`, resumo em `feature/revelacao/presentation/fim/**` — M · ui:true · security:false. S14. Única W2 que toca `fim/`.
    - E3 Grupos salvos — `presentation/lista/**`, `ObterEtapaAtual`/`Inicio` → lista, excluir com confirmação, reabrir sorteado cai na passagem (ausente pendente, S17), `AppNavHost` (única W2 que o toca) — M · ui:true · **security:true** (excluir apaga pares, RN11). S15, S17.
    - E4 Refazer sorteio + bloqueio de edição — `RefazerSorteio` (nova seed, zera revelados), diálogos em `presentation/participantes/**` — M · ui:true · **security:true**. S16, S18. Depende de E1 (mesma tela).
    - Paralelas: E1, E2, E3; E4 depois de E1. Sem migração de esquema (ADR-3).
  - **W3 wedding** (precedida pelo ADR de PIN)
    - F1 PIN para rever — revelacao domain/data/presentation, campos opcionais no participante (hash + sal) — L · ui:true · **security:true**. S19.
    - F2 Duplicar grupo — grupo domain + lista — S · ui:true · security:false. S20.
    - F3 Restrição direcional — `presentation/restricoes/**` — S · ui:true · security:false. S21.
    - F4 Compartilhar detalhes da troca (ACTION_SEND, texto montado no domínio sem pares) — S · ui:true · **security:true**. S23.
    - F5 Dica de presente — campo opcional no participante, exibida junto de `AmigoRevelado` — M · ui:true · **security:true**. S24. Depois de F1 (mesma tela de revelação).
    - F6 Som, haptics e animação rica — `core/designsystem` + `revelacao/presentation/revelacao/**`, assets em `res/raw` — M · ui:true · security:false. S22. Depois de F5.
    - Paralelas: F1, F2, F3, F4; F5 → F6 em sequência.

## Review — CEO decision D2 (REOPEN do product-analyst, 2026-11-27)
REOPEN: TASK-004 (architect) — ler docs/product/TASK-001.md (S19, S25, S26, RN5, RN7, RN10–RN14). ADR de PIN sai de "antes da W3" para **durante a W1, antes da W2** e entra já no docs/architecture/TASK-004.md como ADR-13 (+ linha em PROJECT.md → ## Decisions): PBKDF2-HMAC-SHA256 + sal por participante (T21 do THREAT-MODEL), bloqueio com contador persistido e `elapsedRealtime` via porta `Relogio` (3 erros → 30 s dobrando, não depende do relógio de parede), campos aditivos no documento (sem migração, ADR-3), portador do PIN em memória entre Confirmar e Revelação (nunca rota/saved state — RN14; ViewModel do grafo de revelação ou destino único com dois estados), `RevelarAmigo(grupoId, participanteId, pin: Pin?)` grava "revelou" + hash numa só `alterar`, novo `ReverAmigo(grupoId, participanteId, pin) → AmigoRevelado | PinIncorreto(restantes) | Bloqueado(ate) | SemPin`, `Grupo.Sorteado` expõe quem tem PIN (informação pública), `RefazerSorteio`/`ExcluirGrupo` apagam hashes (RN10/RN11); o PIN não protege a 1ª revelação. Rever muda a navegação/ADR-7? (TelaSegura, ON_STOP). Atualize a PROPOSED TASK SPLIT: ganchos aditivos em TASK-012/TASK-014 (W1), F1 sai da W3, entra E5 "PIN para rever (S19, S25, S26)" na W2 — L ou dividida em fatias paralelas, ui:true, security:true, depende de TASK-014 e do ADR. A spec de design do PIN está sendo atualizada em paralelo por TASK-003 (docs/design/TASK-003/DESIGN.md); não dependa dela para o ADR, e escreva `CONFLICT:` se divergirem ao fim. Mantenha o resto das decisões ADR-1..12 como estão.

## Report — architect, 2026-11-27 01:00–01:08

STATUS: DONE
SUMMARY: Reabertura D2 = B atendida. Escrevi ADR-13 (PIN para rever) e ADR-14 (quem guarda o PIN, destinos da revelação, Rever) em `docs/architecture/TASK-004.md`, com as opções na tabela (hash, relógio do bloqueio, portador). A credencial PBKDF2-HMAC-SHA256 (600 000 iterações, sal de 16 B) fica dentro do `SorteioSelado`, então refazer e excluir apagam tudo. Bloqueio por função pura com contagem pessimista e `elapsedRealtime` + `BOOT_COUNT`. Campos aditivos no documento v1. `ConfirmarIdentidade` + `Revelacao` viram um destino só, `Vez`, com um ViewModel que é o único portador do PIN. `Rever` é um destino em `TelaSegura`. O PIN não protege a 1ª revelação. ADR-1..12 continuam valendo; só ADR-8 (rotas da revelação) tem um ponteiro para o ADR-14.
CHANGES:
- docs/architecture/TASK-004.md — ADR-13, ADR-14, 3 linhas de opções, evidência (THREAT-MODEL, spec), ponteiros em ADR-7/ADR-8, CONSEQUENCES (testes do PIN, ganchos W1), 3 riscos, OPEN QUESTIONS atualizadas.
- .factory/PROJECT.md — `## Decisions`: ADR-13 e ADR-14 + ponteiro na linha do ADR-8; `## Constraints`: regra do PIN (só a credencial persiste, nada saveable, relógio monotônico).
VALIDATION:
- Revisão manual contra `docs/product/TASK-001.md` (S19, S25, S26, RN5, RN7, RN10–RN14), `docs/security/TASK-005/THREAT-MODEL.md` (T3, T21, F1), `docs/design/TASK-003/DESIGN.md` (sitemap, tabela de Voltar, telas 8, 9, 13), `.factory/WAVES.md` → PASS: cada exigência de T21 e da nota de reabertura tem destino no ADR-13/14. Nenhum código de produto alterado e `Sorteador.kt` não foi tocado.
ISSUES:
- CONFLICT: rotas da revelação — spec (sitemap, títulos das telas 8 e 9, nota "Confirmar e Revelação saem da pilha"): `ConfirmarIdentidade(grupoId, participanteId)` + `Revelacao(grupoId, participanteId)` · note (ADR-14): um destino `Vez(grupoId, participanteId)`, em que Confirmar e Revelação são estados. Os resultados da tabela de Voltar não mudam. O fade-through entre as duas telas vira transição dentro do destino. Para a spec, basta renomear as rotas.
- CONFLICT: rever depois — spec (Known gaps "não existe em W1/W2 (D2 = A)", J3 = W3, Later slices "PIN em W3") · note (ADR-13/14): Rever entra na W2. A copy da W1 continua "uma vez só". A TASK-003 já está revendo isso em paralelo.
- CONFLICT (lacuna): rever num grupo `Concluido` — spec: a abertura leva a Meus grupos e só a Passagem tem "Já revelaram" · note: o modelo de leitura já expõe `Concluido(comPin)`. Por onde se chega ao Rever depois de "Todos revelaram" fica para a spec decidir. É justamente o caso de quem esqueceu dias depois da festa.
FOLLOW-UP:
- Ganchos na W0/W1 (aditivos, sem mudar o tamanho das tasks):
  - TASK-008: `RevelacaoRotas` = `Passagem`, `Vez`, `Fim`. Não criar `ConfirmarIdentidade` nem `Revelacao`.
  - TASK-012: `CredencialPin`, `TentativasPin` e `MarcaMonotonica` com `toString` redigido. `SorteioSelado.credenciais` e `tentativas` existem e ficam vazios. `revelar(id, credencial: CredencialPin?)`. `Sorteado(revelados, comPin)` e `Concluido(comPin)`. DTO com `sorteio.pins?` e `sorteio.tentativas?`, mais os mapeadores. Testes: ida e volta com credencial, e "modelo de leitura sem hash/sal/tentativas".
  - TASK-014: destino único `Vez` com os estados Confirmando, Raspadinha, Gravando, Revelado e FalhaAoGravar. `RevelarAmigo(grupoId, participanteId, credencial: CredencialPin? = null)`. `SigiloDaRevelacaoTest`, que proíbe `rememberSaveable`, `SavedStateHandle`, `rememberTextFieldState` e `TextFieldState.Saver` em `feature/revelacao/presentation/**`.
- W2 (repo `.`, stack `android`), entram duas tasks:
  - **E5a PIN — domínio e dados** (S19, S25, S26) — M · ui:false · **security:true**. Arquivos: `feature/revelacao/domain/{Pin,HasherDePin,RelogioMonotonico,PrepararPin,ConsultarRever,ReverAmigo}.kt`; `feature/grupo/domain/{PoliticaDeBloqueio,TentativasDePin}.kt` (arquivos novos, funções de extensão sobre `SorteioSelado`); `feature/revelacao/data/{HasherDePinPbkdf2,RelogioMonotonicoAndroid}.kt`; `feature/revelacao/di/RevelacaoModule.kt`; testes de domínio e de dados (ver CONSEQUENCES da nota); `test/resources/documento/v1-com-pin.json`; `androidTest/.../HasherDePinMedicaoTest.kt` (≤ 1,5 s no AVD). Depende de TASK-012 e TASK-014. Roda em paralelo com TASK-016, 017, 018 e 019, porque os arquivos são disjuntos.
  - **E5b PIN — criar na vez, rever e bloqueio na tela** (S19, S25, S26) — L · **ui:true** · **security:true**. Arquivos: `feature/revelacao/presentation/{vez,passagem,rever}/**`; `feature/revelacao/navigation/RevelacaoGraph.kt` (rota `Rever`); slot de `RelogioMonotonico` falso em `androidTest/.../AmigoOcultoTestApplication`; `androidTest/.../PinFluxoTest.kt`. Depende de E5a e da spec do PIN aprovada (TASK-003). Se TASK-018 também mexer em `passagem/**` (ausente pendente), roda depois dela. Dica: o 1º toque pode esperar o hash; a spec já cobre isso com "Só um instante…".
  - Briefings que crescem: TASK-018 ganha um teste de que excluir apaga a credencial, e TASK-019 um de que refazer apaga credenciais e tentativas. Os dois montam o `SorteioSelado` com credencial no próprio teste e não dependem de E5a.
  - W2 fica com 6 tasks de dev (016, 017, 018, 019, E5a, E5b).
  - O `exit:` da W2 deve incluir "criar PIN → revelar → rever com o PIN; 3 erros → bloqueado". Quem atualiza o WAVES.md é o PM.
- W3: F1 sai. F5 (dica de presente) passa a depender de E5b, porque usa as mesmas telas `Vez`/`Rever`, e não mais de F1. Antes da W3 entra uma task de arquiteto: ADR do PIN do organizador para refazer/apagar (S27, T14).
