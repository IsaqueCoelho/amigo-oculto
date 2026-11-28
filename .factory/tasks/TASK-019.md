---
id: TASK-019
title: refazer sorteio (volta à montagem, nova seed, zera revelações) e bloqueio de edição após sortear
wave: W2
role: developer
repo: .
stack: android
ui: true
design_spec: docs/design/TASK-003/DESIGN.md
security: true
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: [TASK-016, TASK-018]
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged: .@9fdcdba
---

## Objective
Quando alguém desiste ou o grupo muda, o organizador pode refazer o sorteio: o grupo volta à montagem (dá para tirar e pôr gente), todas as revelações e PINs deixam de existir e o próximo "Sortear" gera uma seed nova. Enquanto o sorteio vale, a lista fica travada e o texto diz como destravar.

## Context
- Spec: `docs/design/TASK-003/DESIGN.md` → tela 11 (diálogo *Refazer o sorteio?*, três variantes e a linha dos PINs), tela 3 (⋮ "Refazer sorteio" só Sorteado/Concluído; texto de lista travada [W2] com Texto "Refazer sorteio"; banner "Sorteio desfeito. Ajuste a lista se precisar e sorteie de novo."), F6, S16, S18, Design acceptance check 6. Protótipo: `prototype/grupo.html?estado=refazer`. Decisões: D3 = B (permitido com aviso forte), D8 = A (volta à montagem), RN9/RN10.
- Arquitetura: `docs/architecture/TASK-004.md` → ADR-4 (regras puras sobre `GrupoCompleto`, `alterar` atômico), ADR-13 (credenciais e tentativas vivem no `SorteioSelado`: refazer põe o sorteio a nulo e apaga tudo sem código extra).
- Segurança (bloco **E4**, copiado nos critérios): `docs/security/TASK-005/THREAT-MODEL.md` → T13, T14, T17.
- Código atual: `feature/grupo/domain/{SortearGrupo,RegrasDoSorteio,SorteioSelado,GrupoCompleto,ErroGrupo,AdicionarParticipante,EditarParticipante,RemoverParticipante}.kt` (`GrupoJaSorteado` já trava a lista), `feature/grupo/presentation/participantes/*` (tela do Grupo; bloco de status e aviso de lista travada), menu ⋮ criado na TASK-017 (e o item "Apagar grupo" da TASK-018), `feature/revelacao/presentation/{passagem,fim,vez}/*` e `feature/revelacao/domain/ObterPassagem.kt`/`ObterVez.kt` (rotas velhas de um grupo refeito), `navigation/AppNavHost.kt`.
- **Decisão do tech-lead (W2)**: o check E4 diz "na mesma `alterar`, seed nova (≠ anterior)"; o ADR-13 diz que refazer volta o sorteio a nulo (D8 = A) e a seed nasce no próximo `SortearGrupo` (RN9). As duas coisas valem: `RefazerSorteio` põe `sorteio = null` (pares, seed, revelados, credenciais e tentativas somem juntos) e o teste prova que o sorteio seguinte usa seed ≠ da anterior (porta `GeradorDeSeed`, e `seed_vem_de_securerandom` segue valendo).
- Gotchas (verbatim):
  - `ArquiteturaTest` — mais estrito que o texto de D2: `core` importa só `core` e `R`; feature importa de outra só o pacote `domain`; o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature; `feature/revelacao` proíbe também `Intent` e `TextToSpeech`; exceção da W1 aparece no diff do verificador (TASK-008@ae9b793)
  - `app/src/main/**/navigation/AppNavHost.kt` — os extras de deep link do Navigation são apagados por chaves em texto (`android-support-nav:controller:deepLinkIds/Args/Extras/Intent`) porque `NavController.KEY_DEEP_LINK_*` é `RestrictedApi`; `AppNavHostTest` acusa mudança de chave num upgrade (TASK-008@ae9b793)
  - `app/src/test/**` Robolectric — `robolectric.properties` fixa `sdk=35` (SDK 36+ exige Java 21, o JDK é 17) (TASK-006@62cefb7)
  - `core/designsystem` testes de diálogo e `ModalBottomSheet` — são outra janela e leem o `fontScale` do sistema: 200 % exige `@Config(fontScale = 2f)` (TASK-010@7b47381)
  - capturas Roborazzi — reuse `BancadaDeGaleria`, `CAPTURAS_NORMAIS`/`CAPTURAS_FONTE_GRANDE` e `TELA_320_DP`; `AmigoButton` desabilitado exige `motivoDesabilitado` (TASK-010@7b47381)
  - `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6; `detekt` depende de `detektMain` (TASK-006@62cefb7)
- **Affected tests**: `app/src/test/java/com/cdi/amigooculto/feature/grupo/domain/{SortearGrupoTest,SorteioSeladoTest,ParticipantesDoGrupoTest,SegredoDoGrupoTest}.kt`, `.../feature/grupo/data/GrupoRepositoryDataStoreTest.kt`, `.../feature/grupo/presentation/{TelasDoGrupoTest,ViewModelsDoGrupoTest}.kt`, `.../feature/revelacao/presentation/{TelasDaRevelacaoTest,ViewModelsDaRevelacaoTest}.kt`, `.../feature/revelacao/domain/PassagemEVezTest.kt`, `.../res/StringsTest.kt`, `.../navigation/AppNavHostTest.kt`, `.../architecture/ArquiteturaTest.kt`.
- **Affected e2e**: `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest"` (Grupo sorteado e Passagem). e2e: at most +0 tests (flow 0 + 0 screens).
- Expected files (produção): `feature/grupo/domain/{RefazerSorteio,ErroGrupo}.kt`; `feature/grupo/presentation/participantes/*` (diálogo, banner, texto de lista travada, item do menu); `feature/grupo/di/GrupoModule.kt`; `feature/revelacao/presentation/{passagem,fim}/*` e `feature/revelacao/domain/*` só se a rota velha de um grupo refeito precisar sair para o Grupo; `navigation/AppNavHost.kt`; `core/designsystem/componentes/AmigoIcons.kt` + `res/drawable/ic_restart_alt.xml` (`RestartAlt`); `res/values/strings_grupo.xml`, `feature/grupo/presentation/Textos.kt`.

## Requirements
1. **Domínio** (RN9, RN10, D3, D8): `RefazerSorteio(grupoId)` numa só `alterar`: só em Sorteado/Concluído (em Montando é recusado); `sorteio = null` — pares, seed, `revelados`, `credenciais`, `tentativas` e o sinal de vez interrompida somem; `atualizadoEm` avança; o participante e as duplas ficam; depois, adicionar/editar/remover volta a valer e `SortearGrupo` usa seed nova.
2. **Diálogo** (tela 11, `AmigoDialog`, ícone `warning`): título "Refazer o sorteio de Família 2026?"; corpo por caso — com revelações, ninguém revelou, concluído — com os textos exatos da spec; quando o grupo tem ao menos um PIN (`Situacao.comPin`), os corpos *com revelações* e *concluído* terminam com "Os PINs criados deixam de valer."; foco inicial em "Cancelar", Perigo "Refazer sorteio".
3. **Grupo** (tela 3): item "Refazer sorteio" no ⋮ (só Sorteado/Concluído, na ordem "Editar grupo" · "Refazer sorteio" · "Apagar grupo": o menu é da TASK-017, acrescente o item sem refazê-lo); texto de lista travada [W2] "A lista ficou travada com o sorteio. Para mudar alguém, refaça o sorteio." + Texto "Refazer sorteio"; ao confirmar, o Grupo volta a Montando com o banner "Sorteio desfeito. Ajuste a lista se precisar e sorteie de novo." (evento de tela, não persistido); o "Sortear" seguinte faz o fluxo normal; ícone `RestartAlt`.
4. **Rotas velhas**: Passagem, Fim ou qualquer destino de um grupo que foi refeito sai para o Grupo (nunca mostra "N de M" ou nome antigo); depois de sortear de novo a Passagem mostra "0 de N revelaram".
5. **Bloqueio de edição** (S18, check 6): depois do sorteio não há campo, `delete`, edição de nome nem duplas editáveis (a lista de duplas é só-leitura, TASK-016); `GrupoJaSorteado` segue valendo no domínio para adicionar/editar/remover/sortear.
6. **Testes**: os do bloco E4 (abaixo), incluindo `arquivo_sem_rastro_apos_refazer` com `credenciais`/`tentativas` montadas no teste (os tipos já existem; não espere a TASK-021); ViewModel/telas Robolectric (três variantes do diálogo com e sem PIN, banner, lista travada, claro/escuro, 200 % em 320 dp, capturas Roborazzi).

## Constraints
- Stack: Kotlin, Compose, Material 3, módulo `:app`. Sem dependência nova (`libs.versions.toml`/`build.gradle.kts`/lockfiles não mudam: faltou algo = `BLOCKED`). Ícone `RestartAlt` inserido em ordem alfabética em `AmigoIcons.kt`.
- Layer placement: regras em `feature/grupo/domain` (Kotlin puro); telas em `feature/grupo/presentation`; `feature/revelacao` só lê o pacote `domain` do grupo; a apresentação nunca importa `GrupoCompleto`/`SorteioSelado`.
- Sigilo: nada de pares, seed ou nome revelado em diálogo, banner ou log; textos em português do Brasil.
- As tasks 016, 017, 018 e 023 também mexem no Grupo, em `GrupoRotas`/`GrupoGraph` e em `strings_grupo.xml`: commits pequenos, blocos próprios.
- Fora do escopo: PIN do organizador para refazer/apagar (W3, D10); duplicar grupo; apagar (TASK-018).
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task; a needed change there is `BLOCKED`, not an edit.
- Dados de teste só com nomes fictícios.

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug` passa; `.\gradlew.bat lint detekt` → 0 achados (supressão cita TASK-019); `.\gradlew.bat testDebugUnitTest` passa, inclusive `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`.
- [ ] Todo arquivo de *Affected tests* atualizado para R1–R5; nenhum apagado, ignorado ou afrouxado.
- [ ] Affected e2e verde: `RevelacaoFluxoTest` (comando no Context); e2e: at most +0 tests (flow 0 + 0 screens).
- [ ] Refazer em Montando é recusado; refazer após revelações deixa `Montando`, 0 revelados, sem PINs e sem sorteio; o sorteio seguinte tem seed ≠ da anterior e pares novos (teste com `GeradorDeSeed` falso e com o `Sorteador` real).
- [ ] As três variantes do diálogo, o banner e o texto de lista travada seguem a copy exata da spec; com PIN o corpo termina com "Os PINs criados deixam de valer."; claro e escuro, 200 % em 320 dp; capturas Roborazzi geradas.
- [ ] Design acceptance checks desta task, verbatim de `docs/design/TASK-003/DESIGN.md` (cada um com sua tag; o design-reviewer julga os `[browser]`, os `[unit]` têm teste):
  - [ ] (check 5) `[unit]` Toda string das telas é igual às tabelas de Copy desta spec (plurais e formatos de *Formatos e plurais*, cada linha de *Falha.motivo*); nenhuma string do W1 nem do caminho sem PIN contém "rever"; as variantes com PIN (telas 3, 7, 9, 10, 11, 13) só aparecem quando a pessoa ou o grupo tem PIN.
  - [ ] (check 6) `[unit]` Grupo: trim vazio → "Escreva um nome."; repetido ignorando caixa/espaços → "“Ana” já está no grupo." mantendo o texto; máx. 40 caracteres e 50 pessoas; "Sortear" desabilitado com "Faltam N pessoas para sortear." abaixo de 3; depois do sorteio não há campo, `delete`, edição nem duplas editáveis e aparece o aviso de lista travada; "Refazer sorteio" (foco em "Cancelar") volta a Montando com revelações **e PINs** apagados e o banner "Sorteio desfeito…".
  - [ ] (check 10) `[browser]` No **escuro** e no claro, Passagem, Confirmar (os dois passos), Revelação, Rever e Fim, e os diálogos "Sortear agora?", "Não deu para sortear", "Refazer o sorteio…?", "Apagar o grupo…?" e "Esqueceu o PIN?" batem com `estados.html`: texto só na faixa permitida do céu, ações só no calçadão; no escuro o letreiro está aceso e, depois de revelar ou rever, só o cartão brilha — uma luz por tela.
  - [ ] (check 11) `[browser]` Com fonte 200 % em 320 dp, Grupo, Passagem, Confirmar (os dois passos), Revelação e Rever não cortam nem sobrepõem texto (só o título da app bar e o rótulo flutuante podem usar reticências): a tela rola, as 4 casas + "Mostrar PIN" cabem na coluna, rótulos e chips quebram linha, nenhuma palavra de nome quebra no meio — como o protótipo em "Fonte 200%" + "320 dp"; em 100 % o nome revelado de 40 caracteres cabe em até 3 linhas (40 → 28 sp).
  - [ ] (check 12) `[browser]` Navegação Orla → Orla = eixo X 220 ms `emphasizedDecelerate`; entrar no palco e passar de Identidade a *Crie um PIN* = fade-through (120 + 220, escala 0,96 → 1); PIN errado = tremor de 3 ciclos em 220 ms; ao esconder, nenhum quadro da saída mostra o nome; com "Remover animações", só fades ≤ 120 ms e nenhum tremor.
- [ ] Security acceptance checks do componente E4, verbatim de `docs/security/TASK-005/THREAT-MODEL.md`:
  - [ ] `RefazerSorteio`: na mesma `alterar`, seed nova (≠ anterior), pares, `revelados`, **credenciais e tentativas de PIN** zerados; depois, bytes do arquivo sem os pares antigos, sem o Base64 de hash/sal e sem `pins`/`tentativas` (`arquivo_sem_rastro_apos_refazer`, com credencial montada no próprio teste); `comPin` do modelo de leitura volta vazio (T13, T17, RN9, RN10).
  - [ ] Refazer num grupo ainda em Montando é recusado; editar a lista depois do sorteio é recusado (`GrupoJaSorteado`) (T13).
  - [ ] Diálogo em três variantes (com revelações, ninguém revelou, concluído) com os textos exatos da spec, foco inicial em "Cancelar", botão perigo; "Os PINs criados deixam de valer." só aparece quando o grupo tem ao menos um PIN (T14, design check 7).
  - [ ] Depois de refazer, a Passagem mostra "0 de N revelaram" e o Grupo o banner "Sorteio desfeito…" (T13).

## Report — developer-a2, 2026-11-28 00:13–00:21 (fecha o trabalho de uma passada anterior que parou antes do relatório; os quatro commits são dela e foram revalidados aqui)

STATUS: DONE
SUMMARY: `RefazerSorteio(grupoId)` põe `sorteio = null` numa só `alterar` (só Sorteado/Concluído; em Montando é `GrupoNaoSorteado`), então pares, seed, revelados, credenciais, tentativas e vez interrompida somem juntos e o `SortearGrupo` seguinte usa seed nova. A tela Grupo ganhou o item "Refazer sorteio" no ⋮ (entre Editar e Apagar, só com sorteio), o Texto com a lista travada [W2], o diálogo da tela 11 em três variantes (com e sem PIN) e o banner "Sorteio desfeito…". Passagem e Fim de um grupo refeito saem para o Grupo sem mostrar nome nem "N de M" antigos. Todo o gate da escada passa.
CHANGES:
- app/src/main/java/com/cdi/amigooculto/feature/grupo/domain/RefazerSorteio.kt — novo: caso de uso e `GrupoCompleto.refazerSorteio` (R1)
- feature/grupo/domain/ErroGrupo.kt — `GrupoNaoSorteado` (refazer em Montando); `GrupoJaSorteado` segue travando adicionar/editar/remover/sortear (R1, R5)
- feature/grupo/di/GrupoModule.kt — `refazerSorteio` no módulo e nos casos do ViewModel
- feature/grupo/presentation/participantes/{ParticipantesUiState,ParticipantesViewModel,ParticipantesAcoes}.kt — `CasoDoRefazer`, `ParticipanteUi.comPin`, pedir/cancelar/confirmar refazer, evento `sorteioDesfeito` (não persistido), `avisarQueOsPinsSomem` (R2, R3)
- feature/grupo/presentation/participantes/RefazerSorteioUi.kt — novo: diálogo (ícone warning, foco em "Cancelar", Perigo), banner e Texto `RestartAlt` (R2, R3)
- feature/grupo/presentation/participantes/{ParticipantesScreen,ParticipantesConteudo}.kt — item do ⋮ só em Sorteado/Concluído, texto de lista travada [W2] + Texto "Refazer sorteio", banner; corpo de "Sortear agora?" com "é preciso refazer o sorteio" (R3, R5)
- feature/revelacao/presentation/{passagem,fim}/* e feature/revelacao/navigation/RevelacaoGraph.kt — rota velha de grupo refeito sai para o Grupo (`sorteioRefeito` no Fim; `DestinoDaPassagem.Grupo` limpa a passagem exibida) (R4)
- core/designsystem/componentes/AmigoIcons.kt + res/drawable/ic_restart_alt.xml — `RestartAlt` em ordem alfabética; GaleriaDeTroca.kt usa o ícone novo no menu
- res/values/strings_grupo.xml — copy exata da spec (tela 11, tela 3, banner); `grupo_sortear_corpo_w1` virou `grupo_sortear_corpo_refazer`
- test: feature/grupo/domain/RefazerSorteioTest.kt (novo) — R1 (Montando recusado, três casos, seed ≠ com `GeradorDeSeed` falso e com o `Sorteador` real, falha ao gravar)
- test: feature/grupo/data/GrupoRepositoryDataStoreTest.kt — R1/E4 (`arquivo_sem_rastro_apos_refazer` com credenciais, tentativas e vez interrompida montadas no teste; sortear de novo grava só o sorteio novo)
- test: feature/grupo/domain/{SortearGrupoTest,SorteioSeladoTest,ParticipantesDoGrupoTest,SegredoDoGrupoTest}.kt — R1, R5
- test: feature/grupo/presentation/TelasDoRefazerSorteioTest.kt (novo) — R2, R3 (três variantes com e sem PIN, banner, lista travada, menu, claro/escuro, 200 % em 320 dp, capturas Roborazzi)
- test: feature/grupo/presentation/{TelasDoGrupoTest,ViewModelsDoGrupoTest,MovimentoDoGrupoTest,RotasDeRestricoesTest}.kt — R2, R3, R5
- test: feature/revelacao/domain/PassagemEVezTest.kt, feature/revelacao/presentation/{TelasDaRevelacaoTest,ViewModelsDaRevelacaoTest}.kt — R4
- test: navigation/AppNavHostTest.kt — R3, R4 (refazer no Grupo, Passagem "0 de N" depois de sortear de novo, Fim de grupo refeito)
- test: res/StringsTest.kt — R2, R3 (copy da spec; nenhuma string W1 com "rever")
VALIDATION:
- `.\gradlew.bat testDebugUnitTest` → PASS (1085 testes, 0 falhas, 0 ignorados; inclui `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`, `RefazerSorteioTest`, `arquivo_sem_rastro_apos_refazer`, `TelasDoRefazerSorteioTest`)
- `.\gradlew.bat lint detekt assembleDebug` → PASS (lint "no errors or warnings", detekt 0 achados, APK debug montado; nenhuma supressão nova, nenhuma dependência, `libs.versions.toml`/`build.gradle.kts`/lockfiles intocados)
- `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest"` (com `ANDROID_SERIAL=emulator-5554`) → PASS (4 testes no Pixel_3a_API_34; e2e: +0 testes)
- check 5 `[unit]` (copy igual à spec; sem "rever" no W1; variantes com PIN só com PIN) → PASS (`StringsTest`, `TelasDoRefazerSorteioTest`)
- check 6 `[unit]` (lista travada, sem campo/delete/duplas editáveis, "Refazer sorteio" com foco em "Cancelar" volta a Montando com banner, revelações e PINs apagados) → PASS (`TelasDoRefazerSorteioTest`, `ViewModelsDoGrupoTest`, `RefazerSorteioTest`)
- checks 10, 11, 12 `[browser]` → capturas Roborazzi geradas em `app/build/intermediates/roborazzi/` (`dialogo-refazer-{com-revelacoes,ninguem-revelou,concluido,concluido-com-pin,com-pin}-{claro,escuro}`, `dialogo-refazer-200-*-fonte2x-320dp`, `grupo-{sorteado,concluido}-lista-travada-*`, `grupo-sorteio-desfeito-*`); abri duas e batem com a spec. O julgamento é do design-reviewer; o movimento (check 12) não muda nesta task.
- E4 (security): seed nova ≠ anterior e pares novos (falso e `Sorteador` real) PASS; arquivo sem pares antigos, sem Base64 de hash/sal, sem `pins`/`tentativas`/`vezEmAndamento` PASS; `comPin` volta vazio PASS; Refazer em Montando recusado e `GrupoJaSorteado` na lista PASS; diálogo em três variantes com foco em "Cancelar" e "Os PINs criados deixam de valer." só com PIN PASS; Passagem "0 de N revelaram" e banner "Sorteio desfeito…" PASS.
ISSUES: none
FOLLOW-UP:
- A rota velha do Rever (tela 15, "sorteio refeito" → Grupo + "Os PINs deixaram de valer com o novo sorteio.") é da TASK-023, que está em outra worktree; esta task só cobriu Passagem e Fim.
- O e2e da TASK-023 e o desta task dividem o emulador e o aparelho: rodei só no emulador, depois de a outra rodada acabar; os dois não devem rodar `connectedDebugAndroidTest` ao mesmo tempo.

## Review — reviewer, 2026-11-28 00:21–00:33

VERDICT: APPROVE
CRITERIA:
- [x] `assembleDebug`, `lint detekt`, `testDebugUnitTest` (inclui `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`) — MET (rodados na worktree: BUILD SUCCESSFUL; 1085 testes, 0 falhas, 0 ignorados; lint e detekt sem achados; nenhum `@Suppress`/baseline/dependência/lockfile novo no diff)
- [x] Affected tests atualizados para R1–R5, nenhum apagado/ignorado/afrouxado — MET (as únicas linhas removidas nos testes são cópia da spec trocada, `copy(sorteio = null)` trocado por `RefazerSorteio` e uma renomeação; nenhum `@Ignore`)
- [x] Affected e2e `RevelacaoFluxoTest` verde, +0 e2e — MET (4/4 no emulator-5554; o diff não toca `androidTest`)
- [x] Refazer em Montando recusado; após revelações deixa Montando sem revelados/PINs/sorteio; seed seguinte ≠ e pares novos — MET (`RefazerSorteioTest`: `GrupoNaoSorteado` sem gravar, uma `alterar` e uma gravação, `GeradorDeSeed` falso 111→222 e `SorteadorProvider.criar()` real com `assertNotEquals` de seed e de pares)
- [x] Três variantes do diálogo, banner, lista travada com a copy exata; com PIN termina com "Os PINs criados deixam de valer."; claro/escuro, 200 % em 320 dp, capturas — MET (strings conferidas com DESIGN.md linhas 295–299 e 424; `TelasDoRefazerSorteioTest` cobre as variantes com e sem PIN, ninguém revelou ignorando PIN, foco/ordem Cancelar → Perigo, 200 %/320 dp)
- [x] check 5 `[unit]` — MET (`StringsTest`; aviso dos PINs só com `comPin` e com revelação)
- [x] check 6 `[unit]` — MET (lista travada sem campo/delete/duplas editáveis em Sorteado e Concluído; Refazer volta a Montando com banner e revelações/PINs apagados: `ViewModelsDoGrupoTest`, `TelasDoRefazerSorteioTest`, `AppNavHostTest`)
- [ ] checks 10, 11, 12 `[browser]` — DELEGATED (design-reviewer)
- design acceptance checks — DELEGATED (design-reviewer) · security acceptance checks — DELEGATED (security-analyst)
- R4 rotas velhas — MET (Passagem: `passagemExibida = null` e `takeUnless` no destino Grupo; Fim: `sorteioRefeito` sai com `popBackStack`, com o Grupo logo abaixo pelo `popUpTo<Passagem>`; Vez já cai em `Indisponivel` → Passagem → Grupo; testes de ViewModel e de `AppNavHost`)
- R5 bloqueio — MET (`GrupoJaSorteado` segue valendo no domínio; testes em `SortearGrupoTest`, `ParticipantesDoGrupoTest`, `SegredoDoGrupoTest`)
- Camadas — MET (regras em `feature/grupo/domain` puro; a apresentação só usa `Grupo`/`Situacao`, nunca `GrupoCompleto`/`SorteioSelado`; `ArquiteturaTest` passa; nenhum par, seed ou nome em diálogo, banner ou log; nada em `docs/` ou `.factory/` mexido pelo developer)
FINDINGS:
- MINOR: o Concluído passa a mostrar também o aviso de lista travada + Texto "Refazer sorteio" (a spec, linha 280, só descreve "Todos revelaram" + "Agora é guardar segredo" para o Concluído). Defensável: S18 e o check 6 pedem o aviso depois do sorteio, o ⋮ já oferece o mesmo, e a copy da linha 295 vale para o grupo sorteado. Fica para o design-reviewer julgar a hierarquia do bloco.
- MINOR: o Texto "Refazer sorteio" no bloco de status não tem destaque de rótulo próprio em relação ao ⋮ (mesmo texto, dois pontos de entrada, ambos cobertos por teste). Sem ação.
VERIFIED: na worktree `.worktrees/TASK-019` (HEAD 1960b16): `.\gradlew.bat testDebugUnitTest lint detekt assembleDebug` → BUILD SUCCESSFUL (resultados XML somados: 1085 testes, 0 skipped, 0 failures, 0 errors; existem `RefazerSorteioTest`, `TelasDoRefazerSorteioTest`, `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`); `ANDROID_SERIAL=emulator-5554 .\gradlew.bat connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest` → 4/4 PASS; `git status docs .factory` sem mudanças do developer; li o diff de produção inteiro, `RefazerSorteioTest` e o teste `arquivo_sem_rastro_apos_refazer` (confere que o cenário gravou `pins`/`tentativas`/Base64 de hash e sal antes de refazer e que somem em UTF-8 e UTF-16).
REVIEWED: 1960b16

## Review — security-analyst, 2026-11-28 00:24–00:36

VERDICT: APPROVE
CHECKS:
- [x] `RefazerSorteio`: na mesma `alterar`, seed nova ≠ anterior, pares/revelados/credenciais/tentativas zerados; bytes do arquivo sem pares antigos, sem Base64 de hash/sal, sem `pins`/`tentativas`/`vezEmAndamento`; `comPin` volta vazio (T13, T17, RN9, RN10) — PASS (`RefazerSorteio.kt:19-26` faz `copy(sorteio = null)` numa só `alterar`, então tudo que mora no `SorteioSelado` sai junto; `arquivo_sem_rastro_apos_refazer` monta credencial, tentativas e vez interrompida, afirma que o cenário gravou cada rastro antes e que nenhum sobra depois, em UTF-8 e UTF-16; `sortear_de_novo_depois_de_refazer_grava_so_o_sorteio_novo`; `RefazerSorteioTest` com `GeradorDeSeed` falso e `Sorteador` real; rodados por mim: verdes)
- [x] Refazer em Montando recusado e sem regravar o arquivo; editar a lista depois do sorteio → `GrupoJaSorteado` (T13) — PASS (`refazer_um_grupo_em_montagem_e_recusado_e_nao_regrava_o_arquivo`; `GrupoNaoSorteado` em `RefazerSorteio.kt:24`; `SortearGrupoTest`/`ParticipantesDoGrupoTest`/`SegredoDoGrupoTest` com adicionar/editar/remover/sortear)
- [x] Diálogo em três variantes, textos da spec, foco inicial em "Cancelar", botão perigo; "Os PINs criados deixam de valer." só com PIN (T14, check 7) — PASS (`RefazerSorteioUi.kt:34-54`, `avisarQueOsPinsSomem` exige `temAlguemComPin` e revelação; `destrutivo = true`; `TelasDoRefazerSorteioTest`, `StringsTest` rodados: verdes)
- [x] Depois de refazer, Passagem "0 de N revelaram" e Grupo com banner "Sorteio desfeito…" (T13) — PASS (`ViewModelsDoGrupoTest`, `AppNavHostTest`; banner é `sorteioDesfeito` em `ParticipantesUiState`, só em memória, e some ao sortear/adicionar)
FINDINGS:
- Nenhum BLOCKER nem MAJOR.
- MINOR: o diálogo e o `ParticipanteUi.comPin` expõem só a existência de PIN por pessoa (público como "revelou", RN14); sem hash, sal, par ou seed nos modelos de tela (`ParticipantesUiState.kt`). Nenhuma ação.
- MINOR: a rota velha do Rever (tela 15) fica para a TASK-023, como o developer já anotou; esta task cobre Passagem e Fim.
SCAN: security-scan.sh --since caminho-b → gitleaks 0 · osv-scanner SKIPPED (sem mudança de dependência) · semgrep 0 · trivy SKIPPED (sem IaC/Dockerfile no diff)
VERIFIED HOW: li o diff de domínio, apresentação e revelação; conferi que não há `Log.`/`println`/`Timber` em `feature/grupo`; rodei na worktree `testDebugUnitTest` para `RefazerSorteioTest`, `GrupoRepositoryDataStoreTest`, `TelasDoRefazerSorteioTest`, `StringsTest`, `ArquiteturaTest`, `ViewModelsDoGrupoTest`, `AppNavHostTest` → BUILD SUCCESSFUL; rodei o scanner.
NOTES: T14 segue com o residual já modelado (quem pega o celular refaz sem PIN; PIN do organizador é W3/D10); o diálogo cita os PINs como o modelo pede. O check de design 7 citado em E4 é coberto por teste de unidade; o julgamento visual é do design-reviewer.

## Review — design-reviewer, 2026-11-28 00:26–00:41

VERDICT: APPROVE
CHECKS:
- [x] (check 5) `[unit]` copy igual à spec; sem "rever" no W1; variantes com PIN só com PIN — PASS (`strings_grupo.xml` conferido linha a linha com DESIGN.md tela 11 e tela 3: título, três corpos, "Os PINs criados deixam de valer.", banner, lista travada W2, "Refazer sorteio"; `RefazerSorteioUi.kt` só junta o aviso quando `avisarQueOsPinsSomem`; `StringsTest`, `TelasDoRefazerSorteioTest`)
- [x] (check 6) `[unit]` lista travada sem campo/delete/duplas editáveis, "Refazer sorteio" com foco em "Cancelar" volta a Montando com revelações e PINs apagados e banner — PASS (`AmigoDialog(destrutivo = true)` dá ícone `warning`, foco em "Cancelar" e botão Perigo, `AmigoDialog.kt:49,113-128`; `ViewModelsDoGrupoTest`, `TelasDoRefazerSorteioTest`, `AppNavHostTest`)
- [x] (check 10) `[browser]` Refazer o sorteio…? no claro e no escuro — PASS (capturas Roborazzi abertas: `dialogo-refazer-com-pin-escuro`, `grupo-sorteado-lista-travada-claro`, `grupo-sorteio-desfeito-escuro`, e as demais existem em claro/escuro; diálogo é o `AmigoDialog` do design system, só tokens de `MaterialTheme`/`AmigoTheme`, nenhum literal nem primitiva `palette` nos arquivos novos; ordem, ícone e hierarquia batem com `app.js` `ACT.refazer`). Os outros diálogos e telas da lista do check (Passagem, Confirmar, Revelação, Rever, Fim, Sortear, Apagar, Esqueceu o PIN) não mudaram visualmente nesta task: só o corpo de "Sortear agora?" trocou para a copy W2 da spec ("é preciso refazer o sorteio"), conforme tela 6.
- [x] (check 11) `[browser]` 200 % em 320 dp — PASS (`dialogo-refazer-200-{claro,escuro}-fonte2x-320dp` e `grupo-{sorteado,concluido}-lista-travada-*-fonte2x-320dp`: texto quebra por palavra, nada sobreposto; o corpo do diálogo rola, pois `AmigoDialog` usa `verticalScroll` na coluna, então a captura recortada na variante mais longa não é corte de conteúdo; teste `dialogo_de_refazer_a_200_por_cento_em_320_dp_nao_corta_nada_na_variante_mais_longa`). Passagem, Confirmar, Revelação e Rever não foram tocados.
- [x] (check 12) `[browser]` movimento — PASS por não-alteração: o diff não mexe em transições; Passagem/Fim de grupo refeito saem com `popBackStack`/destino Grupo sem animação nova; o banner entra na coluna sem movimento próprio, como no protótipo.
FINDINGS:
- MINOR: Grupo Sorteado/Concluído, aviso de lista travada — o protótipo (`app.js:271`, `.lock` em `screens.css:56`) mostra o ícone `lock` 20 dp antes do texto; `ParticipantesConteudo.kt` (BlocoDeStatus, ~linha 220) mostra só o `Text` `bodySmall`. Já era assim desde a TASK-013 e a spec (linha 279) não pede o ícone para esta linha; só a linha dos PINs é especificada com `lock`. Fica para quando a TASK-023 puser a linha dos PINs: vale pôr o ícone nas duas.
- MINOR: o Texto "Refazer sorteio" no bloco de status tem o recuo do botão (`AmigoButton` Texto M), enquanto o protótipo o alinha à borda do texto com `margin-left` negativo (`screens.css:57`); na captura o ícone fica ~28 px à direita do texto acima. Sem ação obrigatória.
- MINOR (resolve o MINOR do reviewer): o Concluído mostra o aviso de lista travada + Texto "Refazer sorteio". Está no protótipo (`app.js:270-273` vale para Sorteado e Concluído) e é a entrada do check 6/S18; sem ação.
VERIFIED HOW: rendered preview (capturas Roborazzi geradas pelo developer em `app/build/intermediates/roborazzi/`, abri cinco) + code inspection do diff de apresentação, `strings_grupo.xml` e do protótipo `grupo.html?estado=refazer` (`app.js`/`screens.css`); não rodei o app.
REVIEWED: 1960b16
NOTES: banner "Sorteio desfeito…" com ação "Entendi" vem do protótipo (`app.js:266`) mas a tabela de Copy da spec (linha 299) não lista "Entendi" nesse banner; vale o designer acrescentar. Excelente: o diálogo reaproveita o `AmigoDialog` destrutivo sem cópia local, e o aviso dos PINs fica dependente de haver PIN e revelação, igual à regra RN12 da spec.

## Review — tech-lead, 2026-11-28

VERDICT: REQUEST_CHANGES
rebase onto caminho-b: conflitos (TASK-018 e TASK-023 já mergeadas) em `feature/grupo/presentation/participantes/{ParticipantesAcoes,ParticipantesConteudo,ParticipantesScreen,ParticipantesUiState}.kt` e `.../feature/grupo/presentation/{MovimentoDoGrupoTest,TelasDoGrupoTest}.kt`. No seu worktree `.worktrees/TASK-019`: `git rebase caminho-b`, resolva mantendo **os dois lados** (o ⋮ com "Apagar grupo" da TASK-018 e os itens com PIN/linha `lock` da TASK-023 convivem com o "Refazer sorteio", o diálogo, o banner e o texto de lista travada desta task; nenhum teste afrouxado), rode `testDebugUnitTest`, `lint`, `detekt` e `RevelacaoFluxoTest` + `PinFluxoTest` (com `ANDROID_SERIAL=emulator-5554`) e devolva a `REVIEW`. Aproveite e acrescente o ícone `lock` no aviso de lista travada (MINOR do design-reviewer) se for trivial. As revisões de segurança e de design (APPROVE) valem; o revisor de código olha o delta do rebase.

## Report — developer-a3, 2026-11-28 00:27–00:41 (rework do REQUEST_CHANGES do tech-lead: rebase em caminho-b)

STATUS: DONE
SUMMARY: Rebase de `feature/TASK-019-refazer-sorteio` em `caminho-b` (com a TASK-018 e a TASK-023 já mergeadas). Os conflitos de `ParticipantesAcoes/Conteudo/Screen/UiState` e de `MovimentoDoGrupoTest/TelasDoGrupoTest` foram resolvidos mantendo os dois lados: o ⋮ com "Apagar grupo", o `aoRever` e a linha `lock` dos PINs convivem com "Refazer sorteio", o diálogo, o banner e o texto de lista travada. O aviso de lista travada ganhou o ícone `lock` (MINOR do design-reviewer), na mesma `LinhaComCadeado` que a TASK-023 usava só para a linha dos PINs. Nenhum teste afrouxado, nenhuma regra de domínio mexida no rework.
CHANGES:
- rebase dos quatro commits da task sobre `76fb85f` (hashes novos: `14847b3`, `9ebf6c0`, `a5df51c`, `818cdbd`); delta do rebase em dois commits novos, `b34a071` e `7bab909`
- feature/grupo/presentation/participantes/ParticipantesConteudo.kt — `NotaDoRever` virou `LinhaComCadeado(texto)`: o aviso "A lista ficou travada com o sorteio. Para mudar alguém, refaça o sorteio." leva o `lock` antes do texto, como o protótipo (`app.js:271`), e a linha dos PINs segue logo depois, antes do Texto "Refazer sorteio" (R3)
- feature/grupo/presentation/participantes/{ParticipantesAcoes,ParticipantesScreen,ParticipantesUiState}.kt — conflitos resolvidos: `aoRever` e as quatro ações do Refazer juntos
- test: feature/grupo/presentation/{MovimentoDoGrupoTest,TelasDoGrupoTest}.kt — conflitos resolvidos (`aoRever` e as ações do Refazer nas duas fábricas de `ParticipantesAcoes`) (R2, R3)
- test: res/CopyDoPinNasTelasTest.kt — `acoesDoGrupo()` (TASK-023) passa as quatro ações novas do Refazer (R3)
VALIDATION:
- `.\gradlew.bat testDebugUnitTest lint detekt assembleDebug --continue` (worktree, HEAD `7bab909`) → PASS (1164 testes, 0 falhas, 0 ignorados; inclui `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`, `RefazerSorteioTest`, `arquivo_sem_rastro_apos_refazer`, `TelasDoRefazerSorteioTest`, `CopyDoPinNasTelasTest`, `TelasDoReverTest`; lint "no errors or warnings"; detekt 0 achados; APK debug montado; o aviso "1 compiler errors found during analysis" do detekt aparece sem achado nenhum e não é desta task). A primeira rodada de detekt acusou `MaxLineLength` no comentário que eu escrevi na resolução do conflito; encurtado e a rodada acima é a limpa.
- `ANDROID_SERIAL=emulator-5554 .\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest,com.cdi.amigooculto.PinFluxoTest"` → PASS (8 testes no Pixel_3a_API_34: 4 `RevelacaoFluxoTest` + 4 `PinFluxoTest`; e2e: +0 testes)
- `.\gradlew.bat recordRoborazziDebug --tests "...TelasDoRefazerSorteioTest"` → PASS (capturas regeneradas; abri `grupo-sorteado-lista-travada-claro.png`: lista travada com `lock`, linha dos PINs com `lock`, Texto "Refazer sorteio" com `RestartAlt`, na ordem do protótipo)
- Os checks de design 5, 6 `[unit]` e os de segurança E4 seguem como nos relatórios anteriores (PASS no `testDebugUnitTest` acima); checks 10, 11, 12 `[browser]` já aprovados pelo design-reviewer, e o rebase não muda movimento nem copy.
- Sem `@Suppress`/baseline novos; `libs.versions.toml`, `build.gradle.kts` e lockfiles intocados; `docs/` e `.factory/` só tocados por este relatório.
ISSUES: none
FOLLOW-UP:
- A rota velha do Rever de grupo refeito já veio da TASK-023 (`ReverViewModel` sai para a origem com o recado "Os PINs deixaram de valer com o novo sorteio."); não precisou de mudança nesta task.
- O banner "Sorteio desfeito…" tem a ação "Entendi" no protótipo mas a tabela de Copy não a lista (nota do design-reviewer): vale o designer acrescentar na spec.

## Review — reviewer, 2026-11-28 00:40–00:52 (rework: rebase em caminho-b)

VERDICT: APPROVE
CRITERIA:
- [x] `assembleDebug`, `lint detekt`, `testDebugUnitTest` (inclui `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`) — MET (na worktree, HEAD 7bab909: BUILD SUCCESSFUL; XMLs somados: 1164 testes, 0 skipped, 0 failures, 0 errors; lint e detekt sem achados; nenhum `@Suppress`/`@Ignore` novo)
- [x] Affected tests atualizados para R1–R5, nenhum apagado/ignorado/afrouxado — MET (linhas removidas nos testes: só cópia da spec trocada, `copy(sorteio = null)` trocado por `RefazerSorteio`, e as fábricas de `ParticipantesAcoes` ganhando as quatro ações do Refazer; nada de TASK-018/023 perdido nos conflitos)
- [x] Affected e2e verde, +0 e2e — MET (`RevelacaoFluxoTest` + `PinFluxoTest`: 8/8 no emulador; o diff não toca `androidTest`)
- [x] Rebase mantém os dois lados — MET (`ParticipantesAcoes` tem `aoRever` e as 4 ações do Refazer; ⋮ = Editar · Refazer (só Sorteado/Concluído) · Apagar; `BlocoDeStatus`: lista travada com `lock`, linha dos PINs com `lock` só com PIN, Texto "Refazer sorteio"; `DialogoDeApagar` e `DialogoDeRefazer` coexistem; `GrupoModule` com `excluirGrupo` e `refazerSorteio`)
- [x] Refazer em Montando recusado; seed ≠ e pares novos; diálogo/banner/lista travada com a copy da spec; checks 5 e 6 `[unit]` — MET (inalterados desde o APPROVE anterior; testes de domínio, repositório, ViewModel e telas seguem verdes no 1164)
- [ ] checks 10, 11, 12 `[browser]` — DELEGATED (design-reviewer) · security acceptance checks — DELEGATED (security-analyst)
FINDINGS:
- MINOR: `ParticipantesConteudo.kt` `BlocoDeStatus` — a linha de lista travada agora mostra o `lock` (resolve o MINOR do design-reviewer); em Concluído a ordem é "Agora é guardar segredo" · lista travada · PINs · Texto, coerente com o protótipo. Sem ação.
VERIFIED: na worktree `.worktrees/TASK-019` (HEAD 7bab909, base caminho-b 76fb85f): `git diff caminho-b...HEAD` (produção de apresentação/DI lida inteira; delta do rebase = `b34a071` + `7bab909`); `.\gradlew.bat testDebugUnitTest lint detekt assembleDebug --continue` → BUILD SUCCESSFUL (1164/0/0/0); `ANDROID_SERIAL=emulator-5554 .\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest,com.cdi.amigooculto.PinFluxoTest"` → 8/8 PASS; `git status docs .factory` sem mudança de developer; `libs.versions.toml`/`build.gradle.kts`/lockfiles/baseline fora do diff. Nota: `testDebugUnitTest` saiu FROM-CACHE (mesmas entradas da rodada do developer; resultados XML presentes e consistentes).
REVIEWED: 7bab909 (delta since 1960b16: rebase em caminho-b + ícone `lock` na lista travada)
RE-REVIEW: design — o delta toca uma tela (`BlocoDeStatus` ganhou o ícone `lock` no aviso de lista travada, pedido pelo próprio design-reviewer como MINOR); basta confirmar na captura `grupo-sorteado-lista-travada-*`. A segurança não é reaberta: o delta não toca store, log, endpoint nem dependência.

## Review — design-reviewer, 2026-11-28 00:45–00:52 (RE-REVIEW: design, delta 1960b16 → 7bab909)

VERDICT: APPROVE
CHECKS:
- [x] (check 5) `[unit]` — PASS (stands; delta sem copy nova)
- [x] (check 6) `[unit]` — PASS (stands; a lista travada segue sem campo/delete/duplas editáveis; ⋮ com Editar · Refazer · Apagar)
- [x] (check 10) `[browser]` — PASS (delta toca só `BlocoDeStatus`: `LinhaComCadeado` usa `AmigoIcon` `Lock` 20 dp com `onSurfaceVariant` e `bodySmall`, só tokens; capturas de `app/build/outputs/roborazzi/` do HEAD: `grupo-sorteado-lista-travada-escuro` mostra lock + "A lista ficou travada…", lock + linha dos PINs, Texto "Refazer sorteio" com `RestartAlt`, na ordem do protótipo `app.js:270-273`)
- [x] (check 11) `[browser]` — PASS (`grupo-sorteado-lista-travada-claro-fonte2x-320dp`: ícone + texto quebram por palavra, sem sobreposição; a tela rola)
- [x] (check 12) `[browser]` — PASS (sem mudança de movimento no delta)
FINDINGS:
- MINOR (já conhecido, sem ação): o Texto "Refazer sorteio" mantém o recuo do botão; o protótipo o alinha à borda do texto.
VERIFIED HOW: rendered preview (capturas Roborazzi regeneradas no HEAD 7bab909, `outputs/roborazzi`; as de `intermediates/` eram anteriores ao rebase e foram ignoradas) + code inspection de `ParticipantesConteudo.kt:219-253`.
REVIEWED: 7bab909 (delta since 1960b16)
NOTES: o MINOR do `lock` pedido na rodada anterior foi atendido. Spec gap (repetido): o banner "Sorteio desfeito…" tem a ação "Entendi" no protótipo e não na tabela de Copy.
