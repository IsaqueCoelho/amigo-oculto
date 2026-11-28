---
id: TASK-018
title: grupos salvos — lista, reabrir (ausente pendente) e excluir apagando os pares
wave: W2
role: developer
repo: .
stack: android
ui: true
design_spec: docs/design/TASK-003/DESIGN.md
security: true
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: [TASK-017]
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged: .@d9c666a
---

## Objective
"Meus grupos" passa a listar todos os grupos guardados no aparelho (o mais recente em cima), com "Novo grupo" sem apagar nada; tocar num cartão reabre o grupo no ponto em que ele está (inclusive sorteado com gente ainda pendente, que revela quando pegar o celular); e "Apagar grupo" (⋮ do Grupo) remove de verdade nomes, pares, seed e credenciais de PIN.

## Context
- Spec: `docs/design/TASK-003/DESIGN.md` → tela 1 (*Meus grupos*: primeira vez, com grupos, `GrupoCard` com chips, `ProgressCount`, linha da troca, snackbar após apagar; a variante **[W1]** com um cartão e "Começar outro grupo" sai), tela 12 (diálogo *Apagar o grupo?* [W2], sem "Desfazer"), tela 3 (⋮ → "Apagar grupo" em `error`), *Abertura (S9)* e *Voltar do sistema em cada ponto*, S15, S17 (ausente pendente), F5. Protótipos: `prototype/inicio.html` (com grupos, snackbar), `grupo.html?estado=apagar`.
- Arquitetura: `docs/architecture/TASK-004.md` → ADR-3 (multi-grupo desde a v1), ADR-4 (`ExcluirGrupo`, `RevelarAmigo` isolado por grupo), ADR-8 (`ListaGrupos` como destino de Meus grupos; só ids).
- Segurança (bloco **E3**, copiado nos critérios): `docs/security/TASK-005/THREAT-MODEL.md` → T3, T14, T17.
- Código atual: `feature/grupo/presentation/inicio/{InicioScreen,InicioViewModel,InicioUiState,InicioAcoes,GrupoCard,GrupoCardDefaults,EntradaDoCartao}.kt` (W1: no máximo um cartão + "Começar outro grupo"), `feature/grupo/domain/{ExcluirGrupo,ObterEtapaInicial,ObservarGrupos}.kt`, `feature/grupo/navigation/{GrupoRotas,GrupoGraph}.kt` (`Inicio` decide a etapa), `navigation/AppNavHost.kt`, o menu ⋮ do Grupo criado pela TASK-017 em `feature/grupo/presentation/participantes/*` e `core/designsystem/componentes/OverflowMenu.kt`, `Grupo.troca` (TASK-017), `feature/revelacao/domain/RevelarAmigo.kt`.
- **Decisão do tech-lead (W2)**: a spec manda o cartão abrir o **Grupo** (tela 3) e o check E3 diz que "reabrir grupo sorteado só leva à Passagem". Vale a spec para o que o usuário vê (o cartão abre o Grupo, de onde "Continuar a passagem" leva à Passagem em um toque) e o check é lido como "nenhuma rota a partir da lista chega à `Vez`/revelação"; o teste `reabrir_sorteado_cai_na_passagem` prova isso (a lista só alcança Grupo → Passagem, nunca `Vez`). Não existe "Começar outro grupo": "Novo grupo" só cria.
- Gotchas (verbatim):
  - `ArquiteturaTest` — mais estrito que o texto de D2: `core` importa só `core` e `R`; feature importa de outra só o pacote `domain`; o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature; `feature/revelacao` proíbe também `Intent` e `TextToSpeech`; exceção da W1 aparece no diff do verificador (TASK-008@ae9b793)
  - `app/src/main/**/navigation/AppNavHost.kt` — os extras de deep link do Navigation são apagados por chaves em texto (`android-support-nav:controller:deepLinkIds/Args/Extras/Intent`) porque `NavController.KEY_DEEP_LINK_*` é `RestrictedApi`; `AppNavHostTest` acusa mudança de chave num upgrade (TASK-008@ae9b793)
  - `MainActivity`/splash — a splash só segura a abertura a frio (`savedInstanceState == null`, teto de 3 s); recriar a Activity com Grupo ou Passagem no topo não espera `Inicio` (TASK-013@fd17b51)
  - `app/src/test/**` Robolectric — `robolectric.properties` fixa `sdk=35` (SDK 36+ exige Java 21, o JDK é 17) (TASK-006@62cefb7)
  - `core/designsystem` testes de diálogo e `ModalBottomSheet` — são outra janela e leem o `fontScale` do sistema: 200 % exige `@Config(fontScale = 2f)` (TASK-010@7b47381)
  - capturas Roborazzi — reuse `BancadaDeGaleria`, `CAPTURAS_NORMAIS`/`CAPTURAS_FONTE_GRANDE` e `TELA_320_DP`; `AmigoButton` desabilitado exige `motivoDesabilitado` (TASK-010@7b47381)
  - `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6; `detekt` depende de `detektMain` (TASK-006@62cefb7)
- **Affected tests**: `app/src/test/java/com/cdi/amigooculto/feature/grupo/presentation/{TelasDoGrupoTest,ViewModelsDoGrupoTest}.kt` (têm os casos do "Começar outro grupo" W1, que **mudam** para o novo comportamento), `.../feature/grupo/domain/{CriarEExcluirGrupoTest,ObterEtapaInicialTest}.kt`, `.../feature/grupo/data/GrupoRepositoryDataStoreTest.kt`, `.../navigation/AppNavHostTest.kt`, `.../res/StringsTest.kt`, `.../architecture/ArquiteturaTest.kt`, `app/src/androidTest/java/com/cdi/amigooculto/RevelacaoFluxoTest.kt`.
- **Affected e2e**: `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest"` (abre pela lista e pelo Grupo; ajuste o que o spec espera de Meus grupos para a tela nova, sem enfraquecer). e2e: at most +0 tests (flow 0 + 0 screens).
- Expected files (produção): `feature/grupo/presentation/inicio/*` (lista de cartões, rodapé "Novo grupo", linha da troca, snackbar), `feature/grupo/presentation/participantes/*` (item "Apagar grupo" no ⋮ e diálogo), `feature/grupo/navigation/{GrupoRotas,GrupoGraph}.kt` (`ListaGrupos`), `feature/grupo/domain/ExcluirGrupo.kt` (só se faltar algo), `navigation/AppNavHost.kt` (Meus grupos como raiz, pilha limpa após apagar), `res/values/strings_grupo.xml`, `feature/grupo/presentation/Textos.kt`.

## Requirements
1. **Meus grupos com grupos** (tela 1, template Orla): lista de `GrupoCard` por `atualizadoEm` desc (gap 12): nome (até 2 linhas) · `CountChip` pessoas + status ("Montando" `edit` contorno · "Sorteado" `shuffle` `tertiary-container` · "Concluído" `celebration` `success-container`) · `ProgressCount` quando Sorteado · linha da troca ("Sáb., 20 de dez. · Casa da vó") quando houver; descrição de acessibilidade "Família 2026, 7 pessoas, sorteado, 2 de 6 revelaram, troca sábado 20 de dezembro" **sem pares**; rodapé Primária L "Novo grupo" (`add`) → Novo grupo; primeira vez e abertura a frio como já estão (S9); a variante W1 (um cartão, "Começar outro grupo") sai, com seus textos e testes.
2. **Reabrir** (S9/S17): o cartão abre o Grupo; sorteado com pendentes continua a passagem a partir dele; o grupo reaberto mostra "ausente pendente" como já faz a Passagem (nenhum caminho da lista chega à `Vez`). Com dois grupos, `RevelarAmigo(grupoA, participanteDeB)` → `NaoEncontrado` (teste).
3. **Apagar grupo** (telas 3 e 12): item "Apagar grupo" (em `error`) no ⋮ do Grupo (menu da TASK-017: acrescente o item, sem refazer o menu); diálogo `AmigoDialog` "Apagar o grupo Família 2026?", corpo "Os nomes, as duplas, a troca, o sorteio e os PINs somem deste aparelho. Não dá para desfazer." + (se houver pendentes) "Ainda tem 4 pessoas sem revelar.", foco inicial em "Cancelar", Perigo "Apagar grupo"; depois: Meus grupos (pilha limpa) + snackbar "Família 2026 foi apagado." **sem Desfazer**; `ExcluirGrupo` apaga grupo, pares, seed, credenciais e tentativas do documento (RN11).
4. **Rotas e Voltar** (*Voltar do sistema em cada ponto*): `ListaGrupos` como destino de Meus grupos (substitui o uso de `Inicio` como tela; `Inicio` segue só decidindo a etapa); Voltar em Meus grupos sai do app; Novo grupo → Grupo; Grupo → Meus grupos.
5. **Testes**: o `arquivo_sem_rastro_apos_excluir` do bloco E3 rodado por `ExcluirGrupo` com `credenciais` e `tentativas` montadas no próprio teste (os tipos já existem; não espere a TASK-021); ViewModel (ordem, status, exclusão, snackbar); telas Robolectric (primeira vez, com grupos, dois estados de cartão, diálogo, claro/escuro, 200 % em 320 dp, capturas Roborazzi); `AppNavHostTest`.

## Constraints
- Stack: Kotlin, Compose, Material 3, módulo `:app`. Sem dependência nova (`libs.versions.toml`/`build.gradle.kts`/lockfiles não mudam: faltou algo = `BLOCKED`).
- Layer placement (`clean-architecture`): regras em `feature/grupo/domain`; telas/ViewModels em `feature/grupo/presentation`; o app só orquestra (`AppNavHost`); a apresentação nunca importa `GrupoCompleto`/`SorteioSelado`.
- Sigilo: cartão, descrição de acessibilidade e snackbar sem pares nem `AmigoRevelado`; sem `Log`/`println`; textos em português do Brasil.
- As tasks 016, 017, 019 e 023 também mexem no Grupo, em `GrupoRotas`/`GrupoGraph` e em `strings_grupo.xml`: commits pequenos, blocos próprios.
- Fora do escopo: refazer sorteio (TASK-019), PIN no Grupo (TASK-023), duplicar grupo e histórico (W3).
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task; a needed change there is `BLOCKED`, not an edit.
- Dados de teste só com nomes fictícios; sentinelas do bloco E3 (nome "Zé Segredo", seed `123456789`).

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug` passa; `.\gradlew.bat lint detekt` → 0 achados (supressão cita TASK-018); `.\gradlew.bat testDebugUnitTest` passa, inclusive `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`.
- [ ] Todo arquivo de *Affected tests* atualizado para R1–R4 (os do "Começar outro grupo" reescritos para o novo comportamento); nenhum apagado, ignorado ou afrouxado.
- [ ] Affected e2e verde: `RevelacaoFluxoTest` (comando no Context); e2e: at most +0 tests (flow 0 + 0 screens).
- [ ] Meus grupos lista 2+ grupos por `atualizadoEm`, cartão abre o Grupo, "Novo grupo" não apaga nada; apagar remove o grupo e o documento não contém nomes, ids, seed, pares, Base64 de hash/sal nem as chaves `pins`/`tentativas`.
- [ ] Telas conferidas com a copy exata da spec, claro e escuro, 200 % em 320 dp; capturas Roborazzi de Meus grupos com grupos, cartão em cada status e diálogo de apagar.
- [ ] Design acceptance checks desta task, verbatim de `docs/design/TASK-003/DESIGN.md` (cada um com sua tag; o design-reviewer julga os `[browser]`, os `[unit]` têm teste):
  - [ ] (check 5) `[unit]` Toda string das telas é igual às tabelas de Copy desta spec (plurais e formatos de *Formatos e plurais*, cada linha de *Falha.motivo*); nenhuma string do W1 nem do caminho sem PIN contém "rever"; as variantes com PIN (telas 3, 7, 9, 10, 11, 13) só aparecem quando a pessoa ou o grupo tem PIN.
  - [ ] (check 10) `[browser]` No **escuro** e no claro, Passagem, Confirmar (os dois passos), Revelação, Rever e Fim, e os diálogos "Sortear agora?", "Não deu para sortear", "Refazer o sorteio…?", "Apagar o grupo…?" e "Esqueceu o PIN?" batem com `estados.html`: texto só na faixa permitida do céu, ações só no calçadão; no escuro o letreiro está aceso e, depois de revelar ou rever, só o cartão brilha — uma luz por tela.
  - [ ] (check 12) `[browser]` Navegação Orla → Orla = eixo X 220 ms `emphasizedDecelerate`; entrar no palco e passar de Identidade a *Crie um PIN* = fade-through (120 + 220, escala 0,96 → 1); PIN errado = tremor de 3 ciclos em 220 ms; ao esconder, nenhum quadro da saída mostra o nome; com "Remover animações", só fades ≤ 120 ms e nenhum tremor.
  - [ ] (check 13) `[unit]` Voltar do sistema em cada tela segue a tabela *Voltar do sistema em cada ponto* (inclusive Novo/Editar grupo com texto → "Descartar…?", passo do PIN → identidade com o PIN apagado, Fim → Meus grupos); abertura a frio vai à etapa do grupo mais recente (Sorteado com pendentes → Passagem; Montando → Grupo; Concluído ou nenhum → Meus grupos); Meus grupos ordena por `atualizadoEm` desc; "Apagar grupo" remove grupo, pares e PINs e mostra "Família 2026 foi apagado.".
- [ ] Security acceptance checks do componente E3, verbatim de `docs/security/TASK-005/THREAT-MODEL.md`:
  - [ ] "Apagar grupo": foco inicial em "Cancelar", botão perigo, sem "Desfazer"; depois de confirmar, o grupo, seus pares, **credenciais de PIN e tentativas** somem: `arquivo_sem_rastro_apos_excluir` rodado pelo caso de uso `ExcluirGrupo` com um grupo cujo `SorteioSelado` já traz `credenciais` e `tentativas` montados no próprio teste (sem esperar E5a); os bytes do arquivo não têm o Base64 do hash e do sal, nem as chaves `pins` e `tentativas` (T14, T17, RN11).
  - [ ] Reabrir grupo sorteado só leva à Passagem; nenhuma rota da lista leva a `Confirmar` ou `Revelacao` (`reabrir_sorteado_cai_na_passagem`) (T3).
  - [ ] Com dois grupos, `RevelarAmigo(grupoA, participanteDeB)` → `NaoEncontrado` (T3).
  - [ ] Cartão e descrição de acessibilidade do grupo não contêm pares (design check 1).

## Report — developer-a1, 2026-11-27 22:04–22:31

STATUS: DONE
SUMMARY: "Meus grupos" (`ListaGrupos`) lista todos os grupos por `atualizadoEm` desc, com cartões de status, progresso, linha da troca e "Novo grupo" que só cria; `Inicio` virou só a abertura (sem UI, sai da pilha), o cartão abre o Grupo (de onde a Passagem está a um toque) e o ⋮ do Grupo ganhou "Apagar grupo" (em `error`) com o diálogo da spec, `ExcluirGrupo`, pilha limpa e o snackbar "Família 2026 foi apagado." sem Desfazer. Os testes do "Começar outro grupo" foram reescritos para o novo comportamento. Retomei o trabalho não commitado da execução anterior (checkpoint do tech-lead), terminei e validei.
CHANGES (branch `feature/TASK-018-grupos-salvos`, worktree `.worktrees/TASK-018`; commits `c9d6bf5`, `3515e78`, `dd40e4b`, `b42f206`):
- app/src/main/.../feature/grupo/presentation/inicio/ListaGruposScreen.kt (renomeada de `InicioScreen`), `ListaGruposUiState.kt`, `ListaGruposViewModel.kt`, `ListaGruposAcoes.kt` — Meus grupos: primeira vez (Palco), com grupos (Orla, cartões, rodapé "Novo grupo"), snackbar do grupo apagado (o nome vem pelo `SavedStateHandle` da entrada da lista, só o nome); R1, R3.
- .../inicio/InicioRoute.kt, `InicioViewModel.kt`, `InicioUiState.kt`, `InicioAcoes.kt` — `Inicio` só decide a etapa do grupo mais recente uma vez, põe a lista como raiz e empilha Grupo/Passagem; sem "Começar outro grupo"; R4.
- .../inicio/GrupoCard.kt, `GrupoCardDefaults.kt` — linha da troca ("Sáb., 20 de dez. · Casa da vó") e descrição "…, troca sábado 20 de dezembro" sem pares; R1.
- .../participantes/ParticipantesScreen.kt, `ParticipantesAcoes.kt`, `ParticipantesUiState.kt`, `ParticipantesViewModel.kt`, `ParticipantesConteudo.kt` — item "Apagar grupo" (`destrutivo`) depois de "Editar grupo" (o menu da TASK-017 só ganhou o item), `DialogoDeApagar` (foco inicial em Cancelar, Perigo, aviso de pendentes), `confirmarApagar` via `ExcluirGrupo`, falha ao gravar mantém o grupo e oferece "Tentar de novo"; o aviso da remoção foi para um composable próprio (detekt); R3.
- .../feature/grupo/navigation/GrupoRotas.kt, `GrupoGraph.kt`, `di/GrupoModule.kt` — rota `ListaGrupos`, destinos `Inicio`/`ListaGrupos` em funções próprias, `aoApagado` faz pop até `ListaGrupos`; R4.
- .../navigation/AppNavHost.kt — a saída do `Inicio` não anima, "Concluir" da revelação volta a `ListaGrupos`; R4.
- .../feature/grupo/domain/ExcluirGrupo.kt — só KDoc (apaga nomes, duplas, troca, pares, seed, credenciais e tentativas, RN11); `Textos.kt` (`textoDePendentes`); `res/values/strings_grupo.xml` (saem `grupo_inicio_comecar_outro` e `grupo_outro_*`; entram `grupo_inicio_novo`, `grupo_apagado`, `grupo_cartao_troca`, `grupo_apagar_*`); `SplashDaAbertura.kt` (só comentário).
- .../core/designsystem/componentes/AmigoDialog.kt — **fora dos "Expected files", mas exigido pelo critério 200 % em 320 dp**: a copy da spec do "Apagar o grupo?" (+ "Ainda tem 4 pessoas sem revelar.") passa da altura da janela e cortava o botão "Apagar grupo" fora da tela; o `Column` do diálogo agora rola (`verticalScroll`, sem efeito quando cabe). Comentário cita TASK-018.
- test: app/src/test/.../feature/grupo/presentation/TelasDoGrupoTest.kt — R1, R3, R5 (primeira vez, com grupos, cada status, troca, 20 grupos, nome de 40 caracteres, snackbar, carregando, menu, diálogo com/sem pendentes, 200 % em 320 dp, capturas Roborazzi claro/escuro).
- test: .../presentation/ViewModelsDoGrupoTest.kt — R1–R3, R5 (abertura uma vez, ordem por `atualizadoEm`, status/progresso/troca, aviso do apagado, apagar/cancelar/falha/segundo grupo intacto).
- test: .../presentation/MovimentoDoGrupoTest.kt, `RotasDeRestricoesTest.kt` — R1/R3 (cascata dos cartões na tela nova; construtores novos).
- test: .../feature/grupo/domain/CriarEExcluirGrupoTest.kt — R3/R5 (exclusão com `credenciais` e `tentativas` montadas, falha ao gravar); `ObterEtapaInicialTest.kt` não precisou mudar (a regra de domínio é a mesma e já cobre Passagem/Grupo/Meus grupos).
- test: .../feature/grupo/data/GrupoRepositoryDataStoreTest.kt — R3/R5, bloco E3 (`arquivo_sem_rastro_apos_excluir` rodado por `ExcluirGrupo`, com hash, sal, `pins` e `tentativas` no documento e depois nenhum rastro; apagar um de dois grupos).
- test: .../feature/revelacao/domain/RevelarAmigoTest.kt — R2 (dois grupos: `RevelarAmigo(grupoA, participanteDeB)` → `NaoEncontrado` nos dois sentidos, nada gravado).
- test: .../navigation/AppNavHostTest.kt — R1–R4 (pilha `ListaGrupos`; dois grupos por `atualizadoEm`, cartão abre o Grupo; `reabrir_sorteado_cai_na_passagem`; Novo grupo sem apagar nada; apagar com pilha limpa, snackbar e sem Desfazer; apagar o único grupo → primeira vez; Voltar em Meus grupos sai do app; abertura a frio com vários grupos); o teste do "Começar outro grupo" saiu. `@Suppress("LargeClass")` com id TASK-018.
- test: .../res/StringsTest.kt — check 5 (copy das telas 1 e 12 da spec; strings do W1 saem).
- test: app/src/androidTest/.../RevelacaoFluxoTest.kt — o rodapé de Meus grupos agora é "Novo grupo" (`grupo_inicio_novo`); mesmo fluxo, sem enfraquecer.
VALIDATION:
- `.\gradlew.bat assembleDebug` → PASS
- `.\gradlew.bat testDebugUnitTest` → PASS (1026 testes, 0 falhas, 0 ignorados; inclui `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`, `TelasDoGrupoTest`, `GrupoRepositoryDataStoreTest`)
- `.\gradlew.bat lint detekt detektDebug detektRelease` → PASS (0 achados; 1 supressão nova: `LargeClass` no `AppNavHostTest`, cita TASK-018)
- `.\gradlew.bat recordRoborazziDebug --tests "*TelasDoGrupoTest"` → PASS (capturas em `app/build/outputs/roborazzi`: `inicio-com-grupos-*`, `inicio-primeira-vez-*`, `inicio-nome-de-40-caracteres-*`, `dialogo-apagar-grupo-montando-*`, `dialogo-apagar-grupo-sorteado-*`, `dialogo-apagar-grupo-*-fonte2x-320dp`; conferi claro e escuro por imagem)
- `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest"` → PASS (4 testes no AVD Pixel_3a_API_34, 0 falhas; e2e +0 testes)
- Design check 5 `[unit]` (copy das telas 1 e 12; nenhuma string do W1 com "rever") → PASS (`StringsTest`)
- Design check 13 `[unit]` (Voltar em Meus grupos sai; Grupo → Meus grupos; abertura Sorteado com pendentes → Passagem, Montando → Grupo, Concluído/nenhum → Meus grupos; ordem por `atualizadoEm`; "Apagar grupo" remove grupo, pares e PINs e mostra "Família 2026 foi apagado.") → PASS (`AppNavHostTest`, `ViewModelsDoGrupoTest`, `ObterEtapaInicialTest`)
- Design checks 10 e 12 `[browser]` → NOT RUN aqui (o design-reviewer julga); o que existe: capturas Roborazzi do diálogo "Apagar o grupo…?" e de Meus grupos em claro e escuro; as transições são as já existentes (Orla → Orla no eixo X; a saída do `Inicio` não anima)
- Segurança E3: `arquivo_sem_rastro_apos_excluir` por `ExcluirGrupo` com credenciais/tentativas → PASS; `reabrir_sorteado_cai_na_passagem` → PASS; `RevelarAmigo` com dois grupos → `NaoEncontrado` → PASS; cartão/descrição sem pares → PASS (`TelasDoGrupoTest`, `ViewModelsDoGrupoTest`)
ISSUES: none
FOLLOW-UP:
- design-reviewer: o `AmigoDialog` agora rola; a 200 % em 320 dp, com a copy da spec do "Apagar o grupo?" + pendentes, o botão "Apagar grupo" fica sob o Cancelar e só aparece inteiro rolando (captura `dialogo-apagar-grupo-claro-fonte2x-320dp.png`). Se a spec quiser os dois botões sempre à vista, é decisão de design (ex.: ações fixas fora da rolagem).
- A spec exemplifica "2 de 6 revelaram" para "7 pessoas"; o app mostra "N de M" com M = pessoas do grupo (2 de 7), como o `ProgressCount` do Grupo. Provável erro de digitação na spec.
- TASK-019 acrescenta "Refazer sorteio" ao menu do Grupo entre "Editar grupo" e "Apagar grupo" (comentário em `itensDoMenuDoGrupo`).
- `AppNavHostTest` passou de 600 linhas (detekt `LargeClass`, suprimido com TASK-018); vale dividir em classes por fluxo com uma bancada compartilhada numa task de testes.

## Review — reviewer-b1, 2026-11-27 22:33–22:36

VERDICT: APPROVE
CRITERIA:
- [x] Build, lint, detekt, testes unitários — MET (`assembleDebug lint detekt detektDebug detektRelease` BUILD SUCCESSFUL, 0 achados; `cleanTestDebugUnitTest testDebugUnitTest` 1026 testes, 0 falhas, 0 ignorados; inclui ArquiteturaTest, StringsTest, AppNavHostTest; única supressão nova com id TASK-018, nenhum baseline/dependência/lockfile mudou)
- [x] Affected tests atualizados para R1–R4, nenhum apagado/ignorado/afrouxado — MET (os testes do "Começar outro grupo" foram reescritos para o novo comportamento; nenhuma string `grupo_outro_*` sobrou; ObterEtapaInicialTest não mudou, a regra de domínio é a mesma)
- [x] Affected e2e `RevelacaoFluxoTest` verde, +0 testes — MET (4 testes no emulador-5554, 0 falhas; só o texto esperado do rodapé mudou para `grupo_inicio_novo`)
- [x] 2+ grupos por `atualizadoEm`, cartão abre o Grupo, "Novo grupo" não apaga, apagar remove tudo — MET (`AppNavHostTest`: dois grupos, `novo_grupo_pela_lista_cria_outro_sem_apagar_nada`, `apagar_grupo_volta_a_meus_grupos...`; `GrupoRepositoryDataStoreTest.arquivo_sem_rastro_apos_excluir` via `ExcluirGrupo`)
- [x] Telas com a copy da spec, claro/escuro, 200 % em 320 dp, capturas Roborazzi — MET por teste (`TelasDoGrupoTest`, `StringsTest` com as linhas das telas 1 e 12); julgamento visual é do design-reviewer
- [x] (check 5) `[unit]` — MET (`StringsTest`; strings W1 removidas)
- (check 10) `[browser]` e (check 12) `[browser]` — DELEGATED (design-reviewer)
- [x] (check 13) `[unit]` — MET (`AppNavHostTest`: Voltar em Meus grupos sai, Grupo → Meus grupos, abertura a frio com vários grupos, ordem por `atualizadoEm`, apagar mostra "Família 2026 foi apagado." sem Desfazer)
- security acceptance checks — DELEGATED (security-analyst). Pela checklist: sem pares no cartão/descrição/snackbar (só o nome do grupo viaja no `SavedStateHandle`), sem Log, `RevelarAmigo` entre grupos → `NaoEncontrado` testado, `reabrir_sorteado_cai_na_passagem` presente.
FINDINGS:
- MINOR: a descrição do cartão usa "N de M" com M = pessoas do grupo (2 de 7), enquanto a spec exemplifica "7 pessoas ... 2 de 6 revelaram". Parece erro de digitação da spec e o app é coerente com o `ProgressCount` do Grupo; só registrar para o design-reviewer.
- MINOR: o `AmigoDialog` passou a rolar (fora dos Expected files, mas justificado pelo critério 200 % em 320 dp, com comentário citando TASK-018 e sem efeito quando cabe). A 200 % em 320 dp o botão "Apagar grupo" só aparece inteiro rolando: decisão de design para o design-reviewer.
- MINOR: `AppNavHostTest` passou de 600 linhas (supressão `LargeClass` com id); dividir por fluxo numa task de testes, como o dev sugeriu.
VERIFIED: gradle assembleDebug/lint/detekt/detektDebug/detektRelease → PASS; cleanTestDebugUnitTest testDebugUnitTest → 1026/0/0 (parte vinda do cache de build); connectedDebugAndroidTest RevelacaoFluxoTest (ANDROID_SERIAL=emulator-5554, para não tocar no aparelho físico) → 4/4 PASS; sem mudanças do developer em `docs/` ou `.factory/`; sem Log/println/@Ignore novos.
REVIEWED: b42f206

## Review — security-analyst, 2026-11-27 23:01–23:03

VERDICT: APPROVE
CHECKS:
- [x] "Apagar grupo": foco inicial em "Cancelar", Perigo, sem "Desfazer"; grupo, pares, credenciais e tentativas somem — PASS (`DialogoDeApagar` usa `AmigoDialog(destrutivo = true)`, cujo foco em "Cancelar" tem teste próprio do design system; `TelasDoGrupoTest.apagar_o_grupo_sorteado_...cancelar_e_o_foco_inicial`, `o_snackbar_do_grupo_apagado_aparece_na_lista_sem_desfazer`; `GrupoRepositoryDataStoreTest.arquivo_sem_rastro_apos_excluir` roda `ExcluirGrupo` com `grupoSecretoCompleto()` já com `credenciais` e `tentativas`, afirma antes que o arquivo tem o Base64 de hash/sal, `"pins"` e `"tentativas"`, e depois nenhum rastro em UTF-8 e UTF-16 e só o documento na pasta; `repositorio.excluir` reescreve o documento inteiro por `atualizar`, sem cópia)
- [x] Reabrir grupo sorteado só leva à Passagem; nenhuma rota da lista chega a Confirmar/Revelação — PASS (`AppNavHostTest.reabrir_sorteado_cai_na_passagem`: pilha ListaGrupos › Participantes › Passagem, sem Vez/Revelacao; o código só liga `aoAbrirPassagem` à Passagem, `InicioRoute` empilha no máximo Grupo e Passagem)
- [x] Com dois grupos, `RevelarAmigo(grupoA, participanteDeB)` → `NaoEncontrado` — PASS (`RevelarAmigoTest.com_dois_grupos_revelar_participante_do_outro_e_nao_encontrado_e_nada_muda`)
- [x] Cartão e descrição de acessibilidade sem pares — PASS (`GrupoResumo` só tem id, nome, contagens, situação, data e local; `descricaoDoCartao` não toca em sorteio; a apresentação não importa `GrupoCompleto`/`SorteioSelado`, `ArquiteturaTest` verde)
FINDINGS:
- MINOR: T17 — `ListaGruposViewModel.kt` (`avisarGrupoApagado`) — o nome do grupo apagado fica no `SavedStateHandle` da entrada de Meus grupos até o snackbar encerrar (`avisoDeApagadoEncerrado`); é só o nome, que a spec manda mostrar, vive em memória/estado salvo do sistema (`allowBackup=false`, nada no documento) e é limpo ao consumir. Sem caminho de dano; nada a fazer.
- MINOR: o `AmigoDialog` (core/designsystem) ganhou `verticalScroll`: é plumbing sem regra de negócio, sem efeito de segurança. Julgamento visual é do design-reviewer.
SCAN: security-scan.sh --since caminho-b → gitleaks 0 · osv SKIPPED (nenhum manifesto/lockfile mudou) · semgrep 0 · trivy SKIPPED (sem IaC/Dockerfile). Manifesto sem mudança: sem INTERNET, `allowBackup=false`; sem `Log`/`println` em `main`.
VERIFIED HOW: ran tests (`testDebugUnitTest` de GrupoRepositoryDataStoreTest, AppNavHostTest, RevelarAmigoTest, CriarEExcluirGrupoTest, ViewModelsDoGrupoTest, TelasDoGrupoTest, ArquiteturaTest, StringsTest no worktree → 166 testes, 0 falhas, 0 ignorados) · ran scanner · code inspection do diff
NOTES: o modelo de ameaças não cobre o nome do grupo em estado de navegação salvo; irrelevante nesta fatia. T3 segue com o residual já aceito (D10).

## Review — design-reviewer-c1, 2026-11-27 23:24–23:40

VERDICT: APPROVE
CHECKS:
- [x] (check 5) `[unit]` copy — PASS (`StringsTest` cobre as linhas das telas 1 e 12; `strings_grupo.xml` traz "Novo grupo", "%1$s foi apagado.", "Apagar o grupo %1$s?", corpo e plural "Ainda tem %d pessoa(s) sem revelar." idênticos à spec e a `app.js:337`; `grupo_inicio_comecar_outro` e `grupo_outro_*` removidos; nenhuma string tocada contém "rever")
- [x] (check 10) `[browser]` diálogo "Apagar o grupo…?" e Meus grupos, claro e escuro — PASS (capturas Roborazzi `dialogo-apagar-grupo-sorteado-{claro,escuro}.png`, `dialogo-apagar-grupo-montando-*`, `inicio-com-grupos-{claro,escuro}.png`: ícone `warning` em `error`, título com o nome do grupo, corpo em um parágrafo como o protótipo, "Cancelar" Texto + Perigo "Apagar grupo" (`error`/`on-error` no claro, tom claro legível no escuro); sem sombra nem borda nos cartões no escuro, borda + elevação no claro, faixa da orla no topo como `.card::before`; chips "Montando" contorno, "Sorteado" tertiary-container, "Concluído" success-container; linha da troca em `onSurfaceVariant`; "Novo grupo" Primária L com `add`; diálogo sem luz nenhuma, cartões sem brilho; foco inicial em "Cancelar" coberto por `TelasDoGrupoTest`)
- [x] (check 12) `[browser]` movimento — PASS por inspeção (`AppNavHost`: Orla → Orla (cartão → Grupo, Novo grupo, Voltar, pós-apagar via `popBackStack<ListaGrupos>`) usa `transicoes.entrar/sair` já existentes, eixo X; só a saída do `Inicio` (sem UI) é `None`, o que não é um frame visível; `EntradaDoCartao`: fade + 8 dp `base decelerate`, cascata 30 ms até o 5º, reduzido = só fade 120 ms; sem tremor nem fade-through novo nesta task)
- [x] (check 13) `[unit]` Voltar/abertura/ordem/apagar — PASS (`AppNavHostTest`: Voltar em Meus grupos sai, Grupo → Meus grupos, abertura a frio Sorteado com pendentes → Passagem, Montando → Grupo, Concluído/nenhum → Meus grupos, `reabrir_sorteado_cai_na_passagem`, apagar com pilha limpa + "Família 2026 foi apagado." sem Desfazer; `ViewModelsDoGrupoTest` ordem por `atualizadoEm` desc)
FINDINGS:
- MINOR: Meus grupos, descrição do cartão — a spec exemplifica "7 pessoas, … 2 de 6 revelaram"; o app diz "2 de 7" (N de M com M = pessoas), coerente com `ProgressCount` do Grupo. É erro de digitação da spec, não do desenvolvedor.
- MINOR: `AmigoDialog.kt:~192` — o `Column` agora rola (`verticalScroll`). A 200 % em 320 dp o "Apagar grupo" fica abaixo da dobra e só aparece inteiro rolando (`dialogo-apagar-grupo-claro-fonte2x-320dp.png`, janela de 640 dp de altura); a ação continua alcançável, nada é cortado nem sobreposto, e sem rolagem quando cabe. Check 11 não cobre diálogos; não é defeito, é decisão de design (ver NOTES).
- MINOR: o snackbar "foi apagado." não tem captura Roborazzi (claro/escuro); julgado por código (`AmigoSnackbarHost` do DS, sem ação) e pelo teste `o_snackbar_do_grupo_apagado_aparece_na_lista_sem_desfazer`.
VERIFIED HOW: rendered preview (capturas Roborazzi da task, claro/escuro/200 % em 320 dp, comparadas com `prototype/inicio.html`, `app.js` e `components.css .card`) + code inspection do diff (`ListaGruposScreen`, `GrupoCard`, `ParticipantesScreen`, `GrupoGraph`, `AppNavHost`, `AmigoDialog`, `strings_grupo.xml`); nenhum literal de cor/forma novo em main (tokens `MaterialTheme.colorScheme`/`AmigoTheme.spacing`; menu destrutivo via `ItemDoMenu.destrutivo` → `error`)
REVIEWED: b42f206
NOTES:
- Para o tech-lead (spec): (1) corrigir "2 de 6 revelaram" para "2 de 7" no exemplo da tela 1; (2) decidir se `AmigoDialog` com copy longa a fonte 200 % deve fixar as ações fora da rolagem (hoje rolam junto com o corpo) — registrar em `PROJECT.md → ## Follow-ups`; (3) a tela 1 e o sitemap ainda citam o `Inicio` como "destino de Meus grupos [W1]"; o desenvolvedor seguiu corretamente o W2 (`ListaGrupos`).
- Excelente: reuso total do `GrupoCard`/`ProgressCount`/`StatusChip`/`OverflowMenu`/`AmigoDialog` do DS (nenhuma cópia local), menu da TASK-017 só ganhou o item, e a fidelidade visual ao protótipo no claro e no escuro.
