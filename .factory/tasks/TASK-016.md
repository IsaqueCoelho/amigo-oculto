---
id: TASK-016
title: restrições mútuas na tela de participantes e motivo do sorteio impossível
wave: W2
role: developer
repo: .
stack: android
ui: true
design_spec: docs/design/TASK-003/DESIGN.md
security: false
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: []
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged: .@42fcb06
---

## Objective
O organizador marca, em pares mútuos, quem não pode tirar quem (casal, irmãos), vê e desmarca as duplas, e — antes de sortear — o app mostra por que um conjunto de duplas impossibilita o sorteio e o que fazer. Depois do sorteio a mesma lista de duplas continua visível, só leitura (D9 = A).

## Context
- Spec: `docs/design/TASK-003/DESIGN.md` → tela 5 (*Quem não se tira*, inclusive sheet e estados), tela 3 (*Grupo*: item 7 de Montando, "motivo do Sortear", snackbar "Ana saiu do grupo e da dupla com Beto.", Sorteado "linha 'Quem não se tira'"), tela 6 (diálogo *Não deu para sortear* com "Ajustar restrições"), *Falha.motivo* (textos), *Implementation notes* 4, S12–S13, adição `CheckboxItem`. Protótipos: `docs/design/TASK-003/prototype/restricoes.html`, `grupo.html` (`?estado=falha-sorteio`), `estados.html`.
- Arquitetura: `docs/architecture/TASK-004.md` → ADR-4 (`Grupo.restricoes`, `GrupoCompleto`), ADR-5/6 (Sorteador, `Falha.motivo`), ADR-8 (rotas só com ids).
- Segurança (UI CHECKS, bloco **E1**, copiado nos critérios): `docs/security/TASK-005/THREAT-MODEL.md` → T13, T19.
- Código atual: `app/src/main/java/com/cdi/amigooculto/feature/grupo/domain/{Grupo,GrupoCompleto,VerificarViabilidade,RemoverParticipante,RestaurarParticipante,ParticipanteRemovido,RegrasDoSorteio,ErroGrupo}.kt` (`Grupo.restricoes` já existe e vem vazio; `VerificarViabilidade` já devolve só `Possivel | Impossivel(motivo)`), `app/src/main/java/com/cdi/amigooculto/domain/MotivosDoSorteio.kt` (texto do motivo, TASK-009), `feature/grupo/navigation/{GrupoRotas,GrupoGraph}.kt`, `feature/grupo/presentation/participantes/*` (tela do Grupo), `feature/grupo/presentation/Textos.kt`, `app/src/main/res/values/strings_grupo.xml`, `core/designsystem/componentes/{AmigoListItem,InlineBanner,AmigoSheet,AmigoIcons}.kt`, `navigation/AppNavHost.kt`.
- **Decisão do tech-lead (D9 = A, ver `PROJECT.md → ## Decisions`)**: a spec diz que no Grupo sorteado a linha "Quem não se tira" fica sem `chevron`; o CEO decidiu mostrar a lista só-leitura a todos (D9 = A) e o check E1 exige a tela "só-leitura (nenhum `close`, nenhum 'Marcar')" depois do sorteio. Logo: no Grupo Sorteado/Concluído a linha **tem** `chevron` e abre a mesma tela 5 em modo só-leitura (sem "Marcar duas pessoas", sem `close` nas duplas, sem sheet, sem snackbar); o modo vem da `Situacao` do grupo, nunca de argumento da rota. O design-reviewer julga esse modo contra este texto (o protótipo só mostra "N duplas"); o ajuste do protótipo vai para `## Follow-ups`.
- Gotchas (verbatim):
  - `ArquiteturaTest` — mais estrito que o texto de D2: `core` importa só `core` e `R`; feature importa de outra só o pacote `domain`; o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature; `feature/revelacao` proíbe também `Intent` e `TextToSpeech`; exceção da W1 aparece no diff do verificador (TASK-008@ae9b793)
  - `app/src/test/**` Robolectric — `robolectric.properties` fixa `sdk=35` (SDK 36+ exige Java 21, o JDK é 17): testes de `contentSensitivity` (API 35) rodam, nada acima disso (TASK-006@62cefb7)
  - `core/designsystem` testes de diálogo e `ModalBottomSheet` — são outra janela e leem o `fontScale` do sistema: 200 % exige `@Config(fontScale = 2f)`; nunca limitar a altura no `modifier` do sheet (limite o conteúdo); `OutlinedTextFieldDefaults.DecorationBox` não reserva o espaço do rótulo flutuante, o `AmigoTextField` reserva (TASK-010@7b47381)
  - capturas Roborazzi — reuse `BancadaDeGaleria`, `CAPTURAS_NORMAIS`/`CAPTURAS_FONTE_GRANDE` e `TELA_320_DP` em `app/src/test/.../core/designsystem/componentes/BancadaDeGaleria.kt`; `AmigoButton` desabilitado exige `motivoDesabilitado` (TASK-010@7b47381)
  - `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6 é o único que roda com Kotlin 2.4.20; `detekt` depende de `detektMain` (type resolution) (TASK-006@62cefb7)
- **Affected tests**: `app/src/test/java/com/cdi/amigooculto/feature/grupo/presentation/{TelasDoGrupoTest,ViewModelsDoGrupoTest}.kt`, `.../feature/grupo/domain/{VerificarViabilidadeTest,CriarEExcluirGrupoTest,ParticipantesDoGrupoTest,SegredoDoGrupoTest}.kt`, `.../res/StringsTest.kt`, `.../navigation/AppNavHostTest.kt`, `.../architecture/ArquiteturaTest.kt`.
- **Affected e2e**: `.\gradlew.bat connectedDebugAndroidTest "-Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest"` (a spec existente percorre a tela do Grupo; AVD `Pixel_3a_API_34_extension_level_7_x86_64`, se `adb devices` estiver vazio suba-o em segundo plano e espere `sys.boot_completed` = 1). e2e: at most +0 tests (flow 0 + 0 screens): a flow e2e da wave é da TASK-023; esta task prova os `[browser]` com testes de tela (Robolectric/Roborazzi) e deixa a renderização ao design-reviewer.
- Expected files (produção): `feature/grupo/domain/` — `MarcarDupla`, `DesmarcarDupla`, `Duplas` (função pura que agrupa `Restricao` mútuas em duplas A→Z) e o ajuste de `RemoverParticipante`/`RestaurarParticipante`/`ParticipanteRemovido`; `feature/grupo/presentation/restricoes/` (`RestricoesScreen`, `RestricoesViewModel`, `RestricoesUiState`, `EscolherDuplaSheet`); `feature/grupo/presentation/participantes/*` (linha de duplas, motivo do Sortear, diálogo de falha com "Ajustar restrições"); `feature/grupo/navigation/{GrupoRotas,GrupoGraph}.kt` (+`Restricoes(grupoId)`); `feature/grupo/di/GrupoModule.kt`; `navigation/AppNavHost.kt` só se a fiação exigir; `core/designsystem/componentes/CheckboxItem.kt` (+ galeria) e o ícone `Block` em `AmigoIcons.kt`/`res/drawable/ic_block.xml`; `res/values/strings_grupo.xml`, `feature/grupo/presentation/Textos.kt`.

## Requirements
Uma fatia, um commit; ordem: domínio → `CheckboxItem` → tela 5 → Grupo.
1. **Domínio** (tela 5, RN2): `MarcarDupla(grupoId, a, b)` grava as duas `Restricao` (a→b e b→a) numa só `alterar`; idempotente; recusa mesma pessoa, id desconhecido e grupo já sorteado (`GrupoJaSorteado`); `DesmarcarDupla` tira as duas; `duplasDe(restricoes)` devolve as duplas mútuas com os nomes A→Z dentro da dupla e as duplas ordenadas pela inclusão mais recente primeiro. `RemoverParticipante` também tira as duplas dele e informa com quem ele formava dupla; `RestaurarParticipante` devolve nome, posição e duplas (tela 3, snackbar "Desfazer").
2. **Viabilidade ao vivo** (*Implementation notes* 4, tela 5): a cada mudança a tela chama `VerificarViabilidade` e só `Possivel | Impossivel(motivo)` chega ao estado de UI; o `Sucesso` do Sorteador nunca sai do domínio (já garantido; não reabra).
3. **`CheckboxItem`** (adição do DS, molécula em `core/designsystem/componentes`): `AmigoListItem` + `Checkbox` no final, linha inteira `toggleable`, desabilitado a 38 % com o apoio explicando o porquê; anúncio "Ana, marcada, 1 de 2".
4. **Tela 5 `Restricoes(grupoId)`** (template Orla): estados vazio, com duplas, impossível (`InlineBanner` aviso "Do jeito que está, não dá para sortear." + o motivo do domínio), poucos participantes (< 3), sheet com 0/1/2 escolhidas (quem já forma dupla com a 1ª desabilita com "Já não se tiram"; 2 marcadas desabilitam as demais; "Salvar" desabilitado com o motivo "Escolha mais 1 pessoa." / "Escolha 2 pessoas."), desmarcar direto com snackbar "Ana e Beto podem se tirar de novo." + "Desfazer", Voltar → Grupo; copy exata da spec; transição eixo X (Orla → Orla).
5. **Grupo, Montando** (tela 3, item 7): item `block` "Quem não se tira" com apoio "Ninguém marcado" / "Ana e Beto" / "Ana e Beto, Carla e Davi" / "3 duplas" + `chevron_right` → tela 5; com restrição impossível o líder vira `warning` e o apoio "Do jeito que está, não dá para sortear."; o motivo do botão Sortear passa a ser "As restrições travam o sorteio. Ajuste em Quem não se tira." quando impossível; diálogo "Não deu para sortear" (tela 6) com restrições: Texto "Fechar" + Primária "Ajustar restrições" (→ tela 5), sem restrições segue "Entendi"; snackbar de remover com dupla ("Ana saiu do grupo e da dupla com Beto.").
6. **Grupo, Sorteado/Concluído** (D9 = A, ver Context): a linha leva à tela 5 em modo só-leitura (sem "Marcar duas pessoas", sem `close`, sem sheet); nunca mostra pares sorteados.
7. **Rotas e DI**: `GrupoRotas.Restricoes(grupoId)` (só id) no `GrupoGraph`, fábrica do ViewModel no `GrupoModule`; strings em `strings_grupo.xml` com `plurals` para duplas; `StringsTest` continua verde (nenhuma copy desta task contém "rever").
8. **Testes**: domínio (marcar/desmarcar/idempotência/recusas, `duplasDe`, remover+restaurar com dupla, viabilidade com `Sorteador` falso), ViewModels (estado impossível, modo só-leitura por `Situacao`), telas Robolectric (vazio, com duplas, impossível, sheet, poucos participantes, só-leitura; claro/escuro; 200 % em 320 dp com capturas Roborazzi).

## Constraints
- Stack: Kotlin, Compose, Material 3, módulo `:app`. Sem dependência nova (`libs.versions.toml`/`build.gradle.kts`/lockfiles não mudam: faltou algo = `BLOCKED`). Ícone novo: só o `Block` (Material Symbols Rounded, mesmo formato dos `res/drawable/ic_*.xml`); insira em `AmigoIcons.kt` em ordem alfabética (outras tasks da wave também acrescentam ícones).
- Layer placement (`clean-architecture`): regras e tipos em `feature/grupo/domain` (Kotlin puro); telas e ViewModels em `feature/grupo/presentation/restricoes` e `participantes`; `CheckboxItem` em `core/designsystem/componentes` sem conhecer o produto; a apresentação nunca importa `GrupoCompleto`/`SorteioSelado`/`ResultadoSorteio` (`ArquiteturaTest`).
- Sigilo (`PROJECT.md → ## Constraints`): nada de pares, seed ou `Sucesso` na camada de tela; sem `android.util.Log`/`println`; textos só em português do Brasil.
- Várias tasks desta wave mexem na tela do Grupo, em `GrupoRotas`/`GrupoGraph` e em `strings_grupo.xml`: faça commits pequenos e mantenha o seu trecho isolado (funções e blocos de string próprios) para o merge ser limpo.
- Fora do escopo: dados da troca, ⋮, refazer sorteio, lista/excluir grupos, PIN (outras tasks da wave); restrição direcional (W3).
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task; a needed change there is `BLOCKED`, not an edit.
- Dados de teste só com nomes fictícios (Ana, Beto, Carla Souza, Davi).

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug` passa; `.\gradlew.bat lint detekt` → 0 achados (supressão cita TASK-016); `.\gradlew.bat testDebugUnitTest` passa, inclusive `ArquiteturaTest`, `StringsTest` e `AppNavHostTest`.
- [ ] Todo arquivo de *Affected tests* continua verde e cobre o novo comportamento; nenhum teste apagado, ignorado ou afrouxado.
- [ ] Affected e2e verde: `RevelacaoFluxoTest` (comando no Context); e2e: at most +0 tests (flow 0 + 0 screens).
- [ ] Domínio: marcar cria exatamente as duas `Restricao`, idempotente; recusa mesma pessoa/id desconhecido/grupo sorteado; remover + desfazer devolve nome, posição e dupla; `Sorteador` falso com `Falha` → `Impossivel(motivo)` sem gravar nada.
- [ ] Tela 5 e Grupo seguem a copy exata da spec em todos os estados (vazio, com duplas, impossível, sheet, poucos participantes, só-leitura), claro e escuro, 200 % em 320 dp sem cortar texto.
- [ ] No Sorteado/Concluído a tela 5 não tem `close`, "Marcar duas pessoas" nem sheet (teste); o modo vem da `Situacao`.
- [ ] Capturas Roborazzi das telas novas (claro/escuro, fonte normal e 200 %) geradas e conferidas contra `restricoes.html`.
- [ ] Design acceptance checks desta task, verbatim de `docs/design/TASK-003/DESIGN.md` (cada um com sua tag; o design-reviewer julga os `[browser]`, os `[unit]` têm teste):
  - [ ] (check 5) `[unit]` Toda string das telas é igual às tabelas de Copy desta spec (plurais e formatos de *Formatos e plurais*, cada linha de *Falha.motivo*); nenhuma string do W1 nem do caminho sem PIN contém "rever"; as variantes com PIN (telas 3, 7, 9, 10, 11, 13) só aparecem quando a pessoa ou o grupo tem PIN.
  - [ ] (check 9) `[browser]` Quem não se tira: a sheet aceita exatamente 2 pessoas e desabilita quem já forma dupla com a 1ª ("Já não se tiram"); um conjunto impossível mostra o banner de aviso com o motivo e o Grupo desabilita "Sortear" com "As restrições travam o sorteio. Ajuste em Quem não se tira."
  - [ ] (check 11) `[browser]` Com fonte 200 % em 320 dp, Grupo, Passagem, Confirmar (os dois passos), Revelação e Rever não cortam nem sobrepõem texto (só o título da app bar e o rótulo flutuante podem usar reticências): a tela rola, as 4 casas + "Mostrar PIN" cabem na coluna, rótulos e chips quebram linha, nenhuma palavra de nome quebra no meio — como o protótipo em "Fonte 200%" + "320 dp"; em 100 % o nome revelado de 40 caracteres cabe em até 3 linhas (40 → 28 sp).
  - [ ] (check 12) `[browser]` Navegação Orla → Orla = eixo X 220 ms `emphasizedDecelerate`; entrar no palco e passar de Identidade a *Crie um PIN* = fade-through (120 + 220, escala 0,96 → 1); PIN errado = tremor de 3 ciclos em 220 ms; ao esconder, nenhum quadro da saída mostra o nome; com "Remover animações", só fades ≤ 120 ms e nenhum tremor.
- [ ] Security acceptance checks do componente E1 (UI CHECKS), verbatim de `docs/security/TASK-005/THREAT-MODEL.md`:
  - [ ] A tela de duplas lista só nomes de pares **proibidos**, nunca resultado do sorteio; a viabilidade usa o caso de uso de D5 (T19).
  - [ ] Banner de impossível usa o `motivo` do domínio e só nomes; nenhum `Sucesso` na camada de tela (ArquiteturaTest) (T19).
  - [ ] Depois do sorteio a tela fica só-leitura (nenhum `close`, nenhum "Marcar") (T13).

## Report — developer-d3 (retomada do checkpoint de developer-d2), 2026-11-27 18:44–19:05

STATUS: DONE
SUMMARY: Duplas mútuas de ponta a ponta: domínio (`MarcarDupla`, `DesmarcarDupla`, `duplasDe`, remover/restaurar com dupla, viabilidade ao vivo), `CheckboxItem` + ícone `Block`, tela 5 "Quem não se tira" (vazio, com duplas, impossível, poucos, sheet 0/1/2, snackbar com "Desfazer"), linha/motivo/diálogo "Ajustar restrições" no Grupo e o modo só-leitura depois do sorteio (D9 = A, vindo da `Situacao`). Nesta retomada: testes de tela e de ViewModel verdes, dois defeitos de layout a 200 % em 320 dp corrigidos ("Salvar" partido no meio na sheet), lint e detekt sem achados e e2e verde.
CHANGES:
- app/src/main/java/com/cdi/amigooculto/feature/grupo/domain/{Dupla,MarcarDupla,RegrasDeDuplas,ErroGrupo,ParticipanteRemovido,RegrasDeParticipantes,RemoverParticipante,RestaurarParticipante,VerificarViabilidade}.kt — R1/R2 (`Duplas.kt` virou `Dupla.kt` para o detekt `MatchingDeclarationName`)
- app/src/main/java/com/cdi/amigooculto/core/designsystem/componentes/{CheckboxItem,GaleriaDeCheckbox,AmigoIcons,InlineBanner}.kt e res/drawable/ic_block.xml — R3 (`InlineBanner` ganhou o `destaque` em negrito do aviso)
- app/src/main/java/com/cdi/amigooculto/feature/grupo/presentation/restricoes/{RestricoesScreen,RestricoesViewModel,RestricoesUiState,RestricoesAcoes,EscolherDuplaSheet}.kt — R4, R6; nesta retomada: ações da sheet em `FlowRow` (largura intrínseca máxima só em "Salvar")
- app/src/main/java/com/cdi/amigooculto/feature/grupo/presentation/{DuplaUi,TextosDeDuplas}.kt e participantes/{LinhaDeDuplas,ParticipantesAcoes,ParticipantesConteudo,ParticipantesScreen,ParticipantesUiState,ParticipantesViewModel}.kt — R5, R6
- app/src/main/java/com/cdi/amigooculto/feature/grupo/{navigation/GrupoRotas,navigation/GrupoGraph,di/GrupoModule}.kt — R7 (`Restricoes(grupoId)`, só o id)
- app/src/main/res/values/strings_grupo.xml — R7 (plurals das duplas, copy da spec)
- test: app/src/test/.../feature/grupo/presentation/TelasDoGrupoTest.kt — R5/R6 (linha, motivo do Sortear, diálogo, só-leitura; `ALTURA_360` 740 -> 900 porque a linha nova passa de 740 dp)
- test: app/src/test/.../feature/grupo/presentation/ViewModelsDoGrupoTest.kt — R5/R8
- test: app/src/test/.../feature/grupo/domain/{DuplasTest,ParticipantesDoGrupoTest,VerificarViabilidadeTest}.kt — R1/R2/R8
- test: app/src/test/.../feature/grupo/presentation/{RestricoesViewModelTest,RotasDeRestricoesTest,TelasDeRestricoesTest}.kt (novos) — R4/R6/R7/R8
- test: app/src/test/.../core/designsystem/componentes/CheckboxItemTest.kt (novo) — R3
- test: app/src/test/.../feature/grupo/presentation/MovimentoDoGrupoTest.kt — R5 (as duas ações novas de `ParticipantesAcoes`)
- test: app/src/test/.../res/StringsTest.kt — R7 (check 5, nenhuma copy nova com "rever")
- test: app/src/test/.../navigation/AppNavHostTest.kt — R7 (rota `Restricoes`, Orla -> Orla)
- test: app/src/test/.../architecture/ArquiteturaTest.kt — R8 (os arquivos novos entram na lista de "a varredura leu"; as regras existentes já proíbem `GrupoCompleto`/`Sucesso` na apresentação e agora valem para a tela 5)
VALIDATION:
- `.\gradlew.bat assembleDebug lint detekt testDebugUnitTest --continue` -> PASS (lint "no errors or warnings"; detekt debug e release com 0 achados; 745 testes, 0 falhas, 0 ignorados, inclusive ArquiteturaTest, StringsTest, AppNavHostTest e todos os Affected tests). O detekt imprime "There were 1 compiler errors found during analysis" (aviso do analisador, não é achado; não verifiquei se já existia na base).
- `.\gradlew.bat testDebugUnitTest` antes dos ajustes -> FAIL em 8 testes (7 de `TelasDeRestricoesTest`: textos "fora da largura" a 200 % porque a coluna que rola mede 0 x 0 fora da janela, e sobreposição com a tela atrás da sheet em outra janela; 1 de `TelasDoGrupoTest`: o toque na linha caía sob o rodapé) -> depois PASS.
- `.\gradlew.bat connectedDebugAndroidTest -Pandroid.testInstrumentationRunnerArguments.class=com.cdi.amigooculto.RevelacaoFluxoTest` (emulator-5554) -> PASS (4 testes, 0 falhas); e2e +0 testes.
- `.\gradlew.bat recordRoborazziDebug --tests *TelasDeRestricoesTest --tests *TelasDoGrupoTest` -> PASS; capturas em `app/build/outputs/roborazzi/restricoes-*.png` (vazio, com-duplas, impossivel, poucos, so-leitura em claro/escuro/200 %-320 dp; sheet-0 e sheet-2 claro/escuro; sheet-1 nas quatro). Abri impossivel-claro, impossivel-claro-fonte2x-320dp, vazio-escuro, sheet-1-claro, sheet-1-escuro e sheet-1-claro-fonte2x-320dp e comparei com a estrutura e o CSS de `restricoes.html`/`app.js` (copy, ações da sheet em linha, motivo à direita); não renderizei o HTML lado a lado.
- Check 5 `[unit]` (copy da spec, nenhuma com "rever") -> PASS (`StringsTest`). Check 9 `[browser]` -> sheet com exatamente 2, "Já não se tiram", banner de aviso com o motivo e Sortear desabilitado com o motivo da spec provados em `TelasDeRestricoesTest`/`TelasDoGrupoTest` (PASS); renderização para o design-reviewer. Check 11 `[browser]` -> `assertTextosInteiros` + capturas a 200 % em 320 dp da tela 5, da sheet e do Grupo (PASS); a revisão visual fica com o design-reviewer. Check 12 `[browser]` -> a rota `Restricoes` herda a transição global `TransicoesDeTela` do `AppNavHost` (eixo X Orla -> Orla, já coberta por `TransicoesDeTelaTest` desde a W1; não acrescentei transição própria) e a navegação Grupo -> tela 5 -> Voltar está em `AppNavHostTest` (PASS); tempos e curvas ficam para o design-reviewer.
- Segurança E1: duplas só com nomes proibidos e nada de `Sucesso` na apresentação (`ArquiteturaTest` PASS); banner usa o `motivo` do domínio (`RestricoesViewModelTest.conjunto_impossivel_traz_so_o_motivo_do_dominio_sem_gravar_nada` e `TelasDeRestricoesTest.impossivel_*` PASS); depois do sorteio nenhum `close`, nenhum "Marcar" e nenhuma sheet, modo vindo da `Situacao` (`RestricoesViewModelTest.depois_do_sorteio_a_tela_e_so_leitura_*`, `TelasDeRestricoesTest.so_leitura_*` e `AppNavHostTest.depois_do_sorteio_a_linha_abre_a_tela_5_so_leitura_pela_situacao_do_grupo` PASS).
ISSUES: none (no CEO-DECISION). Observação para o design-reviewer: a 200 % em 320 dp o `AmigoListItem` do DS empilha o `final` (caixa/`close`) abaixo do título, e a sheet mostra a lista rolando (Carla/Davi ficam abaixo da dobra) com as ações sempre à vista; é o comportamento do DS, não mudei o `AmigoListItem`.
FOLLOW-UP:
- Ajustar o protótipo/spec (`restricoes.html`, `grupo.html`, tela 3 "Sorteado") para o D9 = A: no Grupo sorteado a linha "Quem não se tira" tem `chevron` e abre a tela 5 só-leitura (hoje o protótipo mostra "N duplas" sem chevron e não tem a tela só-leitura), com a copy "O sorteio já foi feito, então as duplas não mudam." / "Nenhuma dupla foi marcada antes do sorteio." que esta task criou em `strings_grupo.xml`.
- As capturas Roborazzi ficam só em `app/build/outputs/roborazzi` (não versionadas); o design-reviewer deve rodar `recordRoborazziDebug` no worktree.

## Review — reviewer-r1, 2026-11-27 19:08–19:21

VERDICT: APPROVE
CRITERIA:
- [x] assembleDebug, lint, detekt, testDebugUnitTest — MET (rodado no worktree: BUILD SUCCESSFUL; lint e detekt sem achados; 745 testes, 0 falhas, 0 ignorados, inclusive `ArquiteturaTest`, `StringsTest`, `AppNavHostTest`; suppressions novas citam TASK-016; nenhum arquivo de build/lockfile/baseline mudou)
- [x] Affected tests verdes e cobrindo o comportamento novo; nenhum teste apagado/ignorado/afrouxado — MET (o diff de `src/test` só remove `ALTURA_360 = 740` -> 900, altura da janela do teste por causa da linha nova, e um comentário; nenhuma asserção removida)
- [ ] Affected e2e `RevelacaoFluxoTest`; +0 e2e — CANNOT VERIFY aqui, +0 MET (o diff não toca `androidTest`). O emulador único estava sendo usado ao mesmo tempo pelo TASK-017 (logcat: `installPackageLI`/`deletePackageX` de `com.cdi.amigooculto` no meio da minha instrumentação; 4 tentativas, falhas `Process crashed` e `DELETE_FAILED_INTERNAL_ERROR`), então não é defeito desta task. Vale o relatório do developer (4 testes PASS, emulator-5554); o tech-lead pode repetir a spec com o emulador livre, antes do merge.
- [x] Domínio — MET (`DuplasTest`: marcar grava as duas `Restricao`, idempotente em qualquer ordem, recusa mesma pessoa/id desconhecido/grupo sorteado; `ParticipantesDoGrupoTest`: remover+desfazer devolve nome, posição e dupla; `VerificarViabilidadeTest`: `Sorteador` falso com `Falha` -> `Impossivel(motivo)` sem gravar)
- [x] Tela 5 e Grupo com a copy exata da spec em todos os estados — MET (strings conferidas contra `DESIGN.md` tela 3 item 7, tela 5, tela 6 e *Falha.motivo*; `StringsTest`, `TelasDeRestricoesTest`, `TelasDoGrupoTest`; claro/escuro e 200 % em 320 dp com `assertTextosInteiros`)
- [x] Sorteado/Concluído: tela 5 sem `close`, sem "Marcar duas pessoas", sem sheet, modo pela `Situacao` — MET (`RestricoesViewModel.comOGrupo`: `somenteLeitura = situacao !is Montando`, rota só com `grupoId`; `RestricoesViewModelTest.depois_do_sorteio_*`, `TelasDeRestricoesTest.so_leitura_*`, `AppNavHostTest`)
- [x] Capturas Roborazzi geradas — MET (os testes de captura rodam dentro de `testDebugUnitTest`; conferência visual contra `restricoes.html` fica com o design-reviewer, como a task diz)
- design acceptance checks (5 `[unit]` judged by me: MET via `StringsTest`, nenhuma copy nova com "rever"; 9, 11, 12 `[browser]`) — DELEGATED (design-reviewer)
- security acceptance checks E1 — a task é `security: false`, então os julguei aqui: MET (a tela só tem `DuplaUi` com nomes/ids de pares proibidos; o banner usa `Viabilidade.Impossivel.motivo`; `Sucesso` fica dentro de `VerificarViabilidade.paraGrupo` e o `ArquiteturaTest` proíbe `GrupoCompleto`/`Sucesso`/`ResultadoSorteio` na apresentação; só-leitura sem `close`/"Marcar" depois do sorteio; sem `Log`/`println` novos)
FINDINGS:
- MINOR: o relatório diz que o detekt imprime "There were 1 compiler errors found during analysis" e que não verificou se já existia; no meu run tudo veio de cache/UP-TO-DATE e o aviso não apareceu, sem achados. Nada a fazer aqui.
- MINOR (para o design-reviewer): a 200 % em 320 dp o `AmigoListItem` empilha o `final` abaixo do título e a lista da sheet rola, com as ações sempre visíveis; é comportamento do DS, aceito pelo check 11 se a captura estiver legível.
- MINOR (follow-up já registrado pelo developer): ajustar o protótipo/spec (tela 3 "Sorteado" e `restricoes.html`) ao D9 = A e às duas copys novas de só-leitura (`grupo_restricoes_somente_leitura*`).
VERIFIED: no worktree `.worktrees/TASK-016`: `.\gradlew.bat assembleDebug lint detekt testDebugUnitTest --continue` -> BUILD SUCCESSFUL, 745 testes (0 falhas/erros/ignorados) lidos de `app/build/test-results`; `git diff caminho-b...HEAD --name-only` não toca `docs/`, `.factory/`, `libs.versions.toml`, `build.gradle.kts` nem `androidTest`; `git status` do repo principal: só arquivos de `.factory` do tech-lead. `connectedDebugAndroidTest ... RevelacaoFluxoTest` -> não conclusivo (emulador compartilhado, ver acima).
REVIEWED: f4414fb

## Review — design-reviewer, 2026-11-27 19:31–19:34

VERDICT: APPROVE
CHECKS:
- [x] (check 5) `[unit]` copy das telas = tabelas da spec, nenhuma copy nova com "rever" — PASS (`StringsTest` verde no relatório e no run do reviewer; conferi `strings_grupo.xml` linha a linha contra tela 3 item 7, tela 5, tela 6 e *Falha.motivo*; as variantes com PIN não são tocadas por esta task)
- [x] (check 9) `[browser]` sheet aceita exatamente 2 e desabilita quem já forma dupla com a 1ª; impossível mostra banner de aviso com o motivo; Grupo desabilita "Sortear" com o motivo — PASS (capturas `restricoes-sheet-1-*` "Já não se tiram" em Beto, `restricoes-sheet-2-*` com Ana e Beto desabilitados e "Salvar" habilitado, `restricoes-sheet-0-*` "Escolha 2 pessoas.", `restricoes-impossivel-*` banner `warning` com frase em negrito + motivo do domínio, `grupo-restricao-impossivel-*` líder `warning`, apoio "Do jeito que está, não dá para sortear" e motivo "As restrições travam o sorteio. Ajuste em Quem não se tira." sobre "Sortear" desabilitado; claro e escuro)
- [x] (check 11) `[browser]` fonte 200 % em 320 dp sem cortar nem sobrepor texto — PASS para as telas desta task (`restricoes-impossivel-claro-fonte2x-320dp`: título da app bar quebra, banner, dupla e botão quebram em linhas, nada partido no meio; `restricoes-sheet-1-claro-fonte2x-320dp`: lista rola, "Cancelar", motivo e "Salvar" sempre visíveis e inteiros; `assertTextosInteiros` nos testes). Grupo, Passagem, Confirmar, Revelação e Rever fora desta task não foram re-julgados (não mudaram)
- [x] (check 12) `[browser]` Orla → Orla = eixo X — PASS por código: `Restricoes` não declara transição própria e `cena()` a classifica como Orla, então herda `TransicoesDeTela` (EixoX, `base emphasizedDecelerate`); item novo da dupla reutiliza `entradaDoItem()` (fade + 8 dp, só fade com `reduceMotion`); `AppNavHostTest` cobre Grupo → tela 5 → Voltar. Palco/PIN/tremor não são desta task
- [x] D9 = A, só-leitura (Context da task) — PASS: `restricoes-so-leitura-claro/escuro` sem `close`, sem rodapé "Marcar duas pessoas", sem sheet, linha do Grupo Sorteado com `chevron_right`; modo vem da `Situacao` (`RestricoesViewModel`), rota só com `grupoId` (`GrupoRotas.Restricoes`)

FINDINGS:
- MINOR: tela 5 "poucos" — a spec diz "o corpo vira 'Adicione pelo menos 3 pessoas…'"; a implementação troca a frase de introdução (como `restricoes.html`/`app.js`) e mantém o corpo do vazio "Casais costumam preferir…", e o motivo repete a frase acima do botão desabilitado. Igual ao protótipo; nada a corrigir aqui (ver NOTES).
- MINOR: `InlineBanner` ganhou o parâmetro `destaque` (negrito da frase de aviso, como o `<b>` do protótipo): é extensão compatível de um componente do DS, sem literal de cor/medida; registrar no `design-system.md` junto com `CheckboxItem` (ver NOTES).
- Sem BLOCKER/MAJOR: nenhum literal de cor/dp/sp nas telas novas (grep em `restricoes/`, `LinhaDeDuplas`, `CheckboxItem`), nenhum primitivo de `palette`; `warning` vem de `AmigoTheme.colors.warning`; claro e escuro presentes em todos os estados (vazio, com duplas, impossível, poucos, sheet 0/1/2, só-leitura, linha do Grupo, diálogo com "Fechar" + "Ajustar restrições"); `close` com rótulo "Desmarcar Ana e Beto", `CheckboxItem` com papel `Checkbox`, estado e "marcada, N de 2", contador `liveRegion` educado, banner `liveRegion`, alvos de 64 dp nas linhas.
- Nota de leitura das capturas: o pontilhado em volta de alguns botões/linhas no escuro (`close`, "Cancelar", linha do Grupo Sorteado) é o ripple com sparkle do Android 12+ capturado depois do `performClick` do teste, não é desenho do componente.

VERIFIED HOW: rendered preview — conferi as capturas Roborazzi do worktree (`app/build/outputs/roborazzi/restricoes-*`, `grupo-restricao-impossivel-*`, `grupo-sorteado-quem-nao-se-tira-*`, `dialogo-nao-deu-para-sortear-com-restricoes-*`; geradas às 18:51–18:54, depois do commit `8d02f53` da sheet; o commit seguinte `f4414fb` só mexe em nomes/detekt) contra `restricoes.html`/`app.js` e `DESIGN.md` (telas 3, 5, 6); tokens, motion e semântica por code inspection. Não rodei o HTML lado a lado nem o app no aparelho.
REVIEWED: f4414fb
NOTES:
- Excelente: a frase em negrito + motivo do domínio no mesmo parágrafo do banner (lido como um texto só), as ações da sheet em `FlowRow` que nunca partem "Salvar" a 200 %, e o `CheckboxItem` sem conhecer o produto.
- Spec gap (tech-lead, `## Follow-ups`): (1) tela 3 item 7 e o protótipo escrevem o apoio da linha sem ponto ("…não dá para sortear") e a tela 5 com ponto; a task pedia ponto na linha, a implementação seguiu a spec (sem ponto) — correto, só alinhar o texto da task/spec. (2) Protótipo/spec ainda não têm a tela 5 só-leitura nem o `chevron` da linha no Sorteado (D9 = A), nem as duas copys `grupo_restricoes_somente_leitura*`; o `app.js` chega a redirecionar a tela 5 para o Grupo quando não é Montando. (3) "poucos": dizer na spec se é a introdução (protótipo) ou o corpo do vazio que vira a frase. (4) No escuro, os itens da sheet usam `surface-container-low`, o mesmo tom do container da sheet, então as linhas não aparecem como cartões (como no protótipo); se o designer quiser cartões na sheet escura, é decisão de token dele. (5) Registrar `CheckboxItem`, ícone `block` e o `destaque` do `InlineBanner` no `design-system.md`.

## Review — tech-lead, 2026-11-27

VERDICT: REQUEST_CHANGES
rebase onto caminho-b: conflitos em `app/src/test/java/com/cdi/amigooculto/navigation/AppNavHostTest.kt` (a TASK-021 foi mergeada antes e mudou a fiação do container de teste). Seu worktree `.worktrees/TASK-016` segue de pé: `git rebase caminho-b`, resolva mantendo **as duas mudanças** (nenhum teste afrouxado), rode `testDebugUnitTest`, `lint` e `detekt`, e devolva a `REVIEW`. Não mude mais nada. A revisão de design (APPROVE) vale; o revisor de código olha só o delta do rebase.

## Report — developer-d4 (rework: rebase em caminho-b), 2026-11-27 19:40–19:45

STATUS: DONE
SUMMARY: `git rebase caminho-b` no worktree `.worktrees/TASK-016` (branch `feature/TASK-016-restricoes-duplas`, HEAD `1e6ae76`). Um único conflito, em `AppNavHostTest.kt` (imports): mantidas as duas mudanças (`MarcaMonotonica` da TASK-021 + `Restricao`, `ResultadoSorteio`, `SorteadorFalso` desta task). A fusão textual limpa escondia uma quebra de compilação: o teste `conjunto_impossivel_avisa_nas_duas_telas_...` chamava `AppContainer(documentos, sorteador)` e a TASK-021 passou o construtor a 3 argumentos; agora recebe também um `RelogioMonotonicoFalso()`. Nada mais mudou (o `git range-diff` contra o branch anterior só mostra essa resolução e o commit novo).
CHANGES:
- test: app/src/test/java/com/cdi/amigooculto/navigation/AppNavHostTest.kt — resolução do conflito de imports (as duas mudanças) e `AppContainer(..., sorteador, RelogioMonotonicoFalso())` no teste da TASK-016; nenhum teste apagado, ignorado ou afrouxado.
- commits da task reescritos pelo rebase (mesmo conteúdo): `270ed0b`, `ad07f1f`, `5d6a8f8`, `ae72213`, `c7f32d2`, `fb35d86`, mais `1e6ae76` (a correção do construtor).
VALIDATION:
- `.\gradlew.bat assembleDebug lint detekt testDebugUnitTest --continue` (no worktree, depois do rebase) -> PASS (exit 0): lint "no errors or warnings"; detekt sem achados (o aviso do analisador "There were 1 compiler errors found during analysis" continua aparecendo, é aviso e não achado); 853 testes, 0 falhas, 0 erros, 0 ignorados lidos de `app/build/test-results/testDebugUnitTest` (os 745 anteriores + os da TASK-021), `AppNavHostTest` com 20 testes inclusive os dois da TASK-016, `ArquiteturaTest` e `StringsTest` verdes.
- `git diff caminho-b...HEAD --name-only` não toca `docs/`, `.factory/`, `gradle/`, `app/build.gradle.kts` nem `androidTest`.
- Affected e2e `RevelacaoFluxoTest` -> NOT RUN nesta volta: o delta do rebase é só de teste unitário e o tech-lead pediu `testDebugUnitTest`, `lint` e `detekt`; o PASS anterior (4 testes, emulator-5554) é do commit antes do rebase.
ISSUES: none
FOLLOW-UP: none (os follow-ups do relatório anterior, protótipo/spec do D9 = A e capturas Roborazzi só em `app/build/outputs/roborazzi`, continuam valendo)

## Review — reviewer-r2, 2026-11-27 20:06–20:12

VERDICT: APPROVE
CRITERIA:
- [x] Rework do tech-lead (rebase em `caminho-b`, mantendo as duas mudanças do `AppNavHostTest`, nenhum teste afrouxado) — MET (`git range-diff` contra o HEAD revisado `f4414fb`: os commits 1, 2, 3, 5 e 6 são idênticos (`=`); o commit 4 só ganha o import de `MarcaMonotonica` da TASK-021 ao lado de `Restricao`/`ResultadoSorteio`/`SorteadorFalso`; o commit 7 novo (`1e6ae76`) troca uma linha: `AppContainer(..., sorteador)` -> `AppContainer(..., sorteador, RelogioMonotonicoFalso())`, o construtor de 3 argumentos da TASK-021; nenhuma asserção removida)
- [x] assembleDebug, lint, detekt, testDebugUnitTest — MET (no worktree: BUILD SUCCESSFUL, exit 0; 853 testes, 0 falhas, 0 erros, 0 ignorados lidos de `app/build/test-results/testDebugUnitTest`; `AppNavHostTest` com 20 `@Test`, inclusive os dois da TASK-016; o resultado dos testes veio do cache do Gradle do mesmo HEAD, o que vale porque as entradas são idênticas)
- [x] Demais critérios (domínio, copy, só-leitura, capturas, E1, +0 e2e) — MET como na revisão anterior (delta só de teste unitário; nenhum arquivo de produção mudou)
- [ ] Affected e2e `RevelacaoFluxoTest` — CANNOT VERIFY (não rodei; o delta é só de teste unitário e o relatório do developer registra o PASS anterior ao rebase, 4 testes). O tech-lead pode repetir com o emulador livre antes do merge, como já anotado na revisão anterior.
- design acceptance checks — DELEGATED (design-reviewer; o APPROVE de 19:31 vale, o delta não toca tela, estilo, copy, componente nem asset) · security acceptance checks (E1, task `security: false`) — MET na revisão anterior, delta irrelevante
FINDINGS:
- Nenhum BLOCKER/MAJOR. `git diff caminho-b...HEAD --name-only` não toca `docs/`, `.factory/`, `gradle/`, `app/build.gradle.kts` nem `androidTest`; `HEAD` descende de `caminho-b`.
VERIFIED: `git range-diff f4414fb~6..f4414fb caminho-b..HEAD`; `git show 1e6ae76`; `.\gradlew.bat assembleDebug lint detekt testDebugUnitTest --continue` no worktree -> exit 0; soma dos XMLs de resultado = 853/0/0/0.
REVIEWED: 1e6ae76 (delta desde f4414fb: só a resolução do conflito de imports e o construtor de `AppContainer` em `AppNavHostTest`)
