---
id: TASK-022
title: PinField no design system (campo de PIN de senha, semântica sem vazar) — E5c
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
merged: .@79d527b
---

## Objective
Um componente genérico do design system para digitar um PIN de 4 números como senha: quatro casas, teclado numérico de senha, "Mostrar PIN" opcional, estados de erro e desabilitado, linha de apoio, sem nenhum jeito de o número vazar (semântica, autofill, colar, sugestão do teclado, estado salvo). A TASK-023 monta as telas em cima dele.

## Context
- Spec: `docs/design/TASK-003/DESIGN.md` → *Templates e adições ao design system* (linha `PinField(tamanho = 4, mostrar?)`: dimensões, tokens, estados, "Mostrar PIN"/"Esconder PIN", linha de apoio), tela 8 passo 2 (estados do campo e linha de apoio, tremor), tela 15 (estados do campo no Rever, sem "Mostrar"), *Movimento* (tremor ±8 dp, 3 ciclos, `base standard`; reduzido = contorno de erro fixo), *Acessibilidade (transversal)* (um nó `password()`, estado "N de 4 números", nunca os números), *Implementation notes* 9. Protótipos: `prototype/confirmar.html` (`?estado=pin-*`), `prototype/rever.html`, `prototype/components.css`.
- Design system: `.factory/design-system.md` e `.factory/tokens.json` (papéis `textfield.outline*` já auditados; nenhum token novo). Padrões do DS já no código: `core/designsystem/componentes/{AmigoTextField,AnelDeFoco,AnimarPosicao,EscalaDeFonte,InlineBanner,AmigoIcons}.kt`, `core/designsystem/theme/*`, galerias `Galeria*.kt`, `core/ui/`.
- Segurança (UI CHECKS, bloco **E5c**, copiado nos critérios): `docs/security/TASK-005/THREAT-MODEL.md` → T11, T12, T22.
- Gotchas (verbatim):
  - `ArquiteturaTest` — mais estrito que o texto de D2: `core` importa só `core` e `R`; feature importa de outra só o pacote `domain`; o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature; `feature/revelacao` proíbe também `Intent` e `TextToSpeech`; exceção da W1 aparece no diff do verificador (TASK-008@ae9b793)
  - `app/src/test/**` Robolectric — `robolectric.properties` fixa `sdk=35` (SDK 36+ exige Java 21, o JDK é 17): testes de `contentSensitivity` (API 35) rodam, nada acima disso (TASK-006@62cefb7)
  - `core/designsystem` testes de diálogo e `ModalBottomSheet` — são outra janela e leem o `fontScale` do sistema: 200 % exige `@Config(fontScale = 2f)`; nunca limitar a altura no `modifier` do sheet (limite o conteúdo); `OutlinedTextFieldDefaults.DecorationBox` não reserva o espaço do rótulo flutuante, o `AmigoTextField` reserva (TASK-010@7b47381)
  - capturas Roborazzi — reuse `BancadaDeGaleria`, `CAPTURAS_NORMAIS`/`CAPTURAS_FONTE_GRANDE` e `TELA_320_DP` em `app/src/test/.../core/designsystem/componentes/BancadaDeGaleria.kt`; `AmigoButton` desabilitado exige `motivoDesabilitado` (TASK-010@7b47381)
  - `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6 é o único que roda com Kotlin 2.4.20; `detekt` depende de `detektMain` (type resolution) (TASK-006@62cefb7)
- **Affected tests**: `app/src/test/java/com/cdi/amigooculto/core/designsystem/componentes/{CamposTest,VarreduraDosComponentesTest,MoleculasTest,MovimentoReduzidoTest}.kt` (a varredura percorre todos os componentes), `.../architecture/ArquiteturaTest.kt`. **Affected e2e**: nenhum (componente novo, sem tela; nenhuma tela existente o usa). e2e: at most +0 tests.
- Expected files (produção): `core/designsystem/componentes/{PinField,PinFieldDefaults}.kt` (+ entrada na galeria de moléculas, `GaleriaDeMoleculas.kt`), ícone `Visibility` em `AmigoIcons.kt` + `res/drawable/ic_visibility.xml` (o `visibility_off` já existe), strings genéricas do componente em `res/values/strings_designsystem.xml` ("Mostrar PIN", "Esconder PIN", rótulo "PIN para rever, opcional" é do chamador ou parâmetro).

## Requirements
1. **API** (`core/designsystem/componentes/PinField`): recebe o `TextFieldState` **do chamador** (o componente nunca cria nem salva estado; sem `rememberSaveable` nem `rememberTextFieldState`), `tamanho = 4`, `mostrar: Boolean`, `onMostrarChange` (nulo = sem botão "Mostrar", como no Rever), `erro`, `habilitado`, `apoio` (texto da linha de apoio e se é de erro/aviso/neutro), `rotulo` para a semântica, e um gatilho de tremor (contador que o chamador incrementa). Nenhum conceito de produto ("revelar", "rever") no componente.
2. **Campo**: `BasicSecureTextField` com `TextObfuscationMode.RevealLastTyped` (`Visible` quando "Mostrar"), `KeyboardOptions(keyboardType = NumberPassword, autoCorrectEnabled = false, imeAction = Done)`; `InputTransformation` que só aceita dígitos e no máximo 4 (5º número ignorado; colar não altera o campo; sem menu copiar/colar nem `ClipboardManager`); decoração própria das 4 casas (52 × 56 dp, gap 8, raio `md`, container `surface-container-highest`, contorno 1 dp; casa atual 2 dp `textfield.outline-focused` com cursor; preenchida: ponto 12 dp `on-surface`, ou o número em `headlineSmall` com "Mostrar"; erro: contorno 2 dp `textfield.outline-error` nas 4; desabilitado 38 %); encolhe as casas até 44 dp de largura quando a coluna é menor que 288 dp; "Mostrar PIN" ⇄ "Esconder PIN" (`IconButton` 48 dp, `visibility` ⇄ `visibility_off`); linha de apoio centrada logo abaixo (erro: `error` + ícone `error`).
3. **Semântica e privacidade**: um só nó `password()`, `contentDescription`/rótulo do chamador, estado "N de 4 números" — **nunca** os números, nem com "Mostrar"; `importantForAutofill` e `importantForContentCapture` = `NO_EXCLUDE_DESCENDANTS`, sem `contentType`; `IME_FLAG_NO_PERSONALIZED_LEARNING` ligado se o Compose pinado o permitir (senão registre o limite no `## Report` para virar `## Gotchas`; a verificação fica para o QA via `dumpsys input_method`); erro e desabilitado não mudam a semântica; linha de apoio como `liveRegion` educado.
4. **Tremor** (±8 dp, 3 ciclos em 220 ms, `base standard`) no gatilho; com "Remover animações" nenhum tremor (contorno de erro fixo); ver `AmigoMotion`/`MovimentoReduzidoTest` para o jeito do DS de ler isso.
5. **Galeria e testes**: o componente entra na galeria de moléculas e nas capturas Roborazzi (claro/escuro, fonte normal e 200 % em 320 dp, estados vazio/parcial/pronto/erro/mostrar/desabilitado/sem botão "Mostrar").

## Constraints
- Stack: Kotlin, Compose Foundation (`BasicSecureTextField` ≥ 1.7, já no BOM do projeto) e Material 3; sem dependência nova (`libs.versions.toml`/`build.gradle.kts`/lockfiles não mudam: faltou algo = `BLOCKED`).
- Layer placement: só `core/designsystem` (genérico: `core` importa só `core` e `R`); nenhum arquivo de `feature`; o ícone `Visibility` entra em `AmigoIcons.kt` em ordem alfabética (outras tasks acrescentam ícones).
- Segredo: o dígito digitado nunca em `toString`, log, `contentDescription`, semântica ou estado salvo; nada de `Log`/`println`.
- Fora do escopo: as telas (passo "Crie um PIN", Rever), regras do PIN, hash, bloqueio e o texto de apoio/erro específico (TASK-021/023).
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task; a needed change there is `BLOCKED`, not an edit.
- PIN de teste: sentinela `2468`.

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug` passa; `.\gradlew.bat lint detekt` → 0 achados (supressão cita TASK-022); `.\gradlew.bat testDebugUnitTest` passa, inclusive `ArquiteturaTest` e a varredura dos componentes.
- [ ] Todo arquivo de *Affected tests* continua verde; nenhum apagado, ignorado ou afrouxado; e2e: at most +0 tests (nenhum e2e a rodar: nenhuma tela existente muda).
- [ ] `PinField` aparece na galeria de moléculas e nas capturas Roborazzi nos estados do R5, claro e escuro, 320 dp a 100 % e 200 %, conferidas com `confirmar.html` e `rever.html`.
- [ ] Testes: `pinfield_pede_teclado_de_senha`, `pinfield_ignora_colar`, `pinfield_so_4_digitos`, `pinfield_semantica_sem_digitos` (com `Visible` também), `pinfield_fora_do_autofill`, tremor desligado com "Remover animações".
- [ ] Design acceptance checks desta task, verbatim de `docs/design/TASK-003/DESIGN.md` (cada um com sua tag; o design-reviewer julga os `[browser]`, os `[unit]` têm teste):
  - [ ] (check 7) `[unit]` [W2] Passo *Crie um PIN*: aceita só dígitos, no máximo 4, sem colar; "Revelar" só habilita com 4 números que não sejam fáceis de adivinhar (regra da tela 8) e a linha de apoio segue a tabela de estados; "Pular" segue sem PIN; o campo é `password()` com estado "N de 4 números", teclado `NumberPassword`, sem autocorreção, sugestão, autofill nem menu de texto; o PIN não aparece em rota, saved state nem semântica.
  - [ ] (check 11) `[browser]` Com fonte 200 % em 320 dp, Grupo, Passagem, Confirmar (os dois passos), Revelação e Rever não cortam nem sobrepõem texto (só o título da app bar e o rótulo flutuante podem usar reticências): a tela rola, as 4 casas + "Mostrar PIN" cabem na coluna, rótulos e chips quebram linha, nenhuma palavra de nome quebra no meio — como o protótipo em "Fonte 200%" + "320 dp"; em 100 % o nome revelado de 40 caracteres cabe em até 3 linhas (40 → 28 sp).
  - [ ] (check 12) `[browser]` Navegação Orla → Orla = eixo X 220 ms `emphasizedDecelerate`; entrar no palco e passar de Identidade a *Crie um PIN* = fade-through (120 + 220, escala 0,96 → 1); PIN errado = tremor de 3 ciclos em 220 ms; ao esconder, nenhum quadro da saída mostra o nome; com "Remover animações", só fades ≤ 120 ms e nenhum tremor.
- [ ] Security acceptance checks do componente E5c (UI CHECKS), verbatim de `docs/security/TASK-005/THREAT-MODEL.md`:
  - [ ] `BasicSecureTextField` com `KeyboardOptions(keyboardType = NumberPassword, autoCorrectEnabled = false, imeAction = Done)`; o `EditorInfo` do campo focado (Robolectric: `onCreateInputConnection`) tem variação `TYPE_NUMBER_VARIATION_PASSWORD` e `IME_FLAG_NO_PERSONALIZED_LEARNING` ligado; se a versão pinada do Compose não permitir o flag, registrar em `## Gotchas` e cobrir por `adb shell dumpsys input_method` no N3 (`pinfield_pede_teclado_de_senha`) (T22).
  - [ ] `InputTransformation`: só dígitos, no máximo 4; colar não altera o campo e não há menu copiar/colar nem `ClipboardManager` (`pinfield_ignora_colar`, `pinfield_so_4_digitos`) (T22).
  - [ ] Semântica: um só nó com `password()`, rótulo "PIN para rever, opcional", estado "2 de 4 números"; a árvore impressa (`printToString`) não contém nenhum dígito digitado, **nem com** `TextObfuscationMode.Visible` ("Mostrar PIN"); nenhum `contentDescription` com dígitos (`pinfield_semantica_sem_digitos`) (T22, T12).
  - [ ] Fora do autofill e do content capture (`importantForAutofill` e `importantForContentCapture` = `NO_EXCLUDE_DESCENDANTS`); sem `contentType` (`pinfield_fora_do_autofill`) (T22, T11).
  - [ ] `PinField` não usa `rememberSaveable` nem `rememberTextFieldState`: recebe o `TextFieldState` do chamador (`ArquiteturaTest`) (T22).
  - [ ] Estados de erro e desabilitado não alteram a semântica nem anunciam dígitos; tremor desligado com "Remover animações" (T22).

## Report — developer, 2026-11-27 18:16–18:28

STATUS: DONE
SUMMARY: `PinField` (campo de PIN de senha de 4 casas) entra no design system em `core/designsystem/componentes`, sem dependência nova nem arquivo de feature. O `TextFieldState` é do chamador; a semântica é um nó `password()` com rótulo e "N de 4 números" (nunca os números, nem com "Mostrar"); sem colar, sem menu de texto, sem autofill; tremor ±8 dp em 3 ciclos que some com "Remover animações". Está na galeria de moléculas e nas capturas Roborazzi (claro/escuro, 100 % e 200 % em 320 dp). Retomado de um checkpoint: o código estava em `dfcd9fb`/`56ffdb9`; nesta passada rodei a escada de validação inteira e conferi as capturas.
CHANGES:
- app/src/main/java/com/cdi/amigooculto/core/designsystem/componentes/PinField.kt — o componente (API do R1, campo `BasicSecureTextField` `RevealLastTyped`/`Visible`, 4 casas desenhadas, "Mostrar PIN", linha de apoio, tremor, semântica, sem colar/menu), `SoDigitos` (InputTransformation), `SemColarNemMenu`
- app/src/main/java/com/cdi/amigooculto/core/designsystem/componentes/PinFieldDefaults.kt — medidas, cores (papéis `textfield.*` existentes), `TecladoDeSenhaNumerica`, `larguraDaCasa` (52 dp, encolhe até 44 dp)
- app/src/main/java/com/cdi/amigooculto/core/designsystem/componentes/GaleriaDeMoleculas.kt — `GaleriaDePin` (sete amostras: vazio, parcial, pronto, erro, mostrar, desabilitado com aviso, sem botão "Mostrar") e preview
- app/src/main/java/com/cdi/amigooculto/core/designsystem/componentes/AmigoIcons.kt — `Visibility` em ordem alfabética
- app/src/main/res/drawable/ic_visibility.xml — o olho aberto (par do `visibility_off`)
- app/src/main/res/values/strings_designsystem.xml — `ds_pin_mostrar`, `ds_pin_esconder`, plural `ds_pin_estado`
- app/src/test/java/com/cdi/amigooculto/core/designsystem/componentes/PinFieldTest.kt — 19 testes (R1-R5 e os seis do critério)
- test: app/src/test/java/com/cdi/amigooculto/architecture/ArquiteturaTest.kt — T22 (`o_pinfield_recebe_o_estado_do_chamador_e_nao_o_salva_nem_copia`; `PinField*.kt` entram na lista de arquivos que a verificação lê)
- test: app/src/test/java/com/cdi/amigooculto/architecture/VerificadorDeArquitetura.kt e VerificadorDeArquiteturaTest.kt — regra por palavra só nos `PinField*.kt` (`rememberSaveable`, `rememberTextFieldState`, `Saver`, `SavedStateHandle`, `Parcelize`, `ClipboardManager`, `ClipData`, `SelectionContainer`) com os testes que a exercitam; é a "exceção" que aparece no diff do verificador
- `CamposTest`, `VarreduraDosComponentesTest`, `MoleculasTest`, `MovimentoReduzidoTest`: não precisaram mudar (verdes, nenhum apagado, ignorado ou afrouxado)
VALIDATION:
- `.\gradlew.bat lint detekt assembleDebug` → PASS (lint "no errors or warnings", detekt 0 achados, APK debug montado; as supressões `LongParameterList` citam TASK-022)
- `.\gradlew.bat testDebugUnitTest` → PASS (683 testes, 0 falhas, 0 ignorados; `PinFieldTest` 19, `ArquiteturaTest` 3, `VerificadorDeArquiteturaTest` 22, `CamposTest` 7, `MoleculasTest` 15, `MovimentoReduzidoTest` 4, `VarreduraDosComponentesTest` 5)
- e2e → NOT RUN: Affected e2e = nenhum (componente novo, nenhuma tela o usa); +0 testes e2e
- Critérios de teste nomeados → PASS: `pinfield_pede_teclado_de_senha` (EditorInfo com `TYPE_NUMBER_VARIATION_PASSWORD`, `IME_ACTION_DONE` e `IME_FLAG_NO_PERSONALIZED_LEARNING` ligado), `pinfield_ignora_colar`, `pinfield_so_4_digitos`, `pinfield_semantica_sem_digitos` (árvore impressa sem dígitos, também com `Visible`), `pinfield_fora_do_autofill`, `tremor_desligado_com_remover_animacoes`
- Capturas Roborazzi (`app/build/outputs/roborazzi/pin-field-{claro,escuro}{,-fonte2x-320dp}.png`), vistas: casas de 52 × 56 dp com raio `md`, ponto de 12 dp, casa atual com cursor, contorno de erro nas quatro, número com "Mostrar" e `visibility_off`, desabilitado a 38 %, linha de apoio centrada com ícone `error`/`lock`, sem botão no último; a 200 % em 320 dp as quatro casas e o botão cabem na coluna e o apoio quebra linha → PASS (estruturas conferidas no teste `galeria_do_pin_...` e na comparação visual com `confirmar.html`/`rever.html`)
- Design check 7 `[unit]`, parte do componente (só dígitos, no máximo 4, sem colar; `password()` com "N de 4 números"; `NumberPassword`, sem autocorreção, sugestão, autofill nem menu de texto; o número não está na semântica nem em estado salvo) → PASS. A parte da tela (regra do PIN fácil, "Revelar" habilita, "Pular", rota sem PIN) → NOT RUN: é da tela 8 (TASK-023)
- Design check 11 `[browser]`, parte do componente (4 casas + "Mostrar PIN" cabem na coluna a 200 % em 320 dp, rótulos quebram linha, sem texto cortado) → PASS no nível unitário/captura (`assertCasasNaColuna`, `assertTextosInteiros`, alvos de 48 dp); as telas inteiras → NOT RUN (TASK-023, e e2e dela)
- Design check 12 `[browser]`, parte do componente (tremor de 3 ciclos em 220 ms; nenhum tremor com "Remover animações") → PASS em `tremor_de_8dp_nos_dois_lados_em_tres_ciclos_com_animacoes` e `tremor_desligado_com_remover_animacoes`; as transições entre telas → NOT RUN (TASK-023)
ISSUES: none. Notas para virar `## Gotchas` (nenhum critério deixou de ser atendido):
- `IME_FLAG_NO_PERSONALIZED_LEARNING` é possível com o Compose pinado: o `PinField` usa o mesmo interceptador `SemAprendizadoPersonalizado` do `AmigoTextField`, e o teste confere o flag no `EditorInfo`; não precisa do plano B do `dumpsys input_method`, que fica só como conferência opcional no N3.
- `PinField` troca a semântica do `BasicSecureTextField` por `clearAndSetSemantics` (o campo seguro publica o texto digitado, `contentType` de senha e dados de preenchimento do autofill): o nó não tem `SetText` de propósito, então `performTextInput` não digita nele nos testes; digite pela `InputConnection` do `InterceptPlatformTextInput` (como `PinFieldTest.digitar`) e cole pela ação `PasteText`. O Ctrl+V do harness Robolectric digita "v" em vez de colar.
- A semântica leva `editableText` com um "•" por número (nunca o número) para o leitor de tela tratar o nó como campo de texto; um teste futuro que procure o texto digitado na árvore não vai achar nada, e é o desejado.
- O anel de foco (teclado, D-pad) é desenhado 4 dp para fora das casas: quem monta a tela deixa essa folga em volta do campo.
FOLLOW-UP: none

## Review — reviewer, 2026-11-27 18:44–18:50

VERDICT: APPROVE
CRITERIA:
- [x] assembleDebug, `lint detekt`, `testDebugUnitTest` verdes, inclusive `ArquiteturaTest` e varredura — MET (BUILD SUCCESSFUL no worktree; 683 testes, 0 falhas, 0 ignorados nos XML; lint/detekt sem achados; supressões `LongParameterList` citam TASK-022)
- [x] Affected tests verdes, nenhum apagado/ignorado/afrouxado; e2e +0 — MET (diff só acrescenta em `ArquiteturaTest`/`VerificadorDeArquitetura*`; `CamposTest` 7, `MoleculasTest`, `MovimentoReduzidoTest`, `VarreduraDosComponentesTest` 5 verdes; nenhum arquivo em androidTest no diff)
- [x] `PinField` na galeria de moléculas e nas capturas Roborazzi (claro/escuro, 100 % e 200 % em 320 dp, sete estados) — MET (vi `pin-field-claro.png` e `pin-field-escuro-fonte2x-320dp.png`: casas 52 × 56, ponto, cursor, erro nas quatro, número com "Mostrar", desabilitado 38 %, sem botão no último, apoio quebra linha a 200 %). A comparação lado a lado com o HTML do protótipo fica com o design-reviewer
- [x] Testes nomeados — MET (`pinfield_pede_teclado_de_senha` confere `TYPE_NUMBER_VARIATION_PASSWORD`, `IME_ACTION_DONE` e `IME_FLAG_NO_PERSONALIZED_LEARNING` no `EditorInfo`; `pinfield_ignora_colar` com controle positivo `a_colagem_de_teste_funciona_no_campo_comum`; `pinfield_so_4_digitos`; `pinfield_semantica_sem_digitos` com `Visible` e árvore mesclada e não mesclada; `pinfield_fora_do_autofill`; `tremor_desligado_com_remover_animacoes`)
- design acceptance checks (7, 11, 12) — DELEGATED (design-reviewer)
- [x] Security checks E5c (a task é `security: false`, julgados aqui) — MET: teclado `NumberPassword`/sem autocorreção/`Done` + flag de aprendizado; `SoDigitos` só `0-9` ASCII, máx. 4, cursor no fim; `SemColar`/`SemMenuDeTexto` e sem `PasteText`/`SetText` na semântica; nó único `password()` com rótulo, "N de 4 números" e `editableText` só de "•"; `isSensitiveData`; sem `contentType`/dados de preenchimento; `TelaSegura` põe `NO_EXCLUDE_DESCENDANTS` e solta ao sair; sem `rememberSaveable`/`rememberTextFieldState` (regra por palavra em `VerificadorDeArquitetura` com teste e `ArquiteturaTest`); sem `Log`/`println`; erro e desabilitado com a mesma semântica
FINDINGS:
- MINOR: um teclado que "cole" por `commitText` (sugestão de área de transferência do IME) passa pelo `SoDigitos` e entra truncado em 4 dígitos, em vez de "não alterar o campo". Não há como distinguir isso de digitar no nível do campo; o requisito está atendido para o colar do Compose (menu, Ctrl+V, `PasteText`). Vale uma linha em `## Gotchas` e conferência manual no N3 (`dumpsys input_method`), sem mudar o código.
- MINOR: o `PinField` embute `TelaSegura` (FLAG_SECURE e autofill da janela), o que o torna menos "genérico" do que o texto do R1, mas é o que cumpre o check de `importantForAutofill`/content capture e a contagem de referências evita conflito com as telas. Aceito; a TASK-023 deve deixar a folga de 4 dp do anel de foco (nota do developer).
- Gotchas sugeridos (do `## Report`): `clearAndSetSemantics` sem `SetText` implica digitar nos testes pela `InputConnection`; Ctrl+V do Robolectric digita "v".
VERIFIED: no worktree `.worktrees/TASK-022`: `gradlew lint detekt assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL (tarefas em cache do mesmo HEAD; contagens conferidas nos XML: 683/0/0, PinFieldTest 19, ArquiteturaTest 3, VerificadorDeArquiteturaTest 22); `git diff caminho-b...HEAD --name-only` sem `docs/`, `.factory/`, `build.gradle*`, lockfiles ou e2e; sem `Log`/`println` nos arquivos novos; e2e NOT RUN (nenhum afetado).
REVIEWED: 56ffdb9

## Review — design-reviewer, 2026-11-27 19:08–19:20

VERDICT: APPROVE
CHECKS:
- [x] (check 7) `[unit]` Passo *Crie um PIN*, parte do componente — PASS: só dígitos, no máximo 4, sem colar (`pinfield_so_4_digitos`, `pinfield_ignora_colar`); nó único `password()` com "N de 4 números" (`pinfield_semantica_sem_digitos`, também com `Visible`); teclado `NumberPassword`/sem autocorreção/sem aprendizado (`pinfield_pede_teclado_de_senha`); sem autofill (`pinfield_fora_do_autofill`); sem menu de texto (`a_area_de_transferencia_e_o_menu_do_pinfield_nao_fazem_nada`); sem `rememberSaveable`/`rememberTextFieldState` (`ArquiteturaTest`). A parte de tela (regra do PIN fácil, "Revelar", "Pular", rota/saved state) é da tela 8: fica para o design-review da TASK-023.
- [x] (check 11) `[browser]` parte do componente — PASS: capturas `pin-field-{claro,escuro}-fonte2x-320dp.png` vistas: 4 casas + "Mostrar PIN" cabem na coluna de 320 dp a 200 %, apoio quebra linha sem corte, alvo do botão 48 dp (`galeria_do_pin_...`, `mostrar_pin_alterna_...`). Telas inteiras (Grupo, Passagem, Confirmar, Revelação, Rever) → re-julgar na TASK-023.
- [x] (check 12) `[browser]` parte do componente — PASS: `PinField.kt:335-342` reproduz o `@keyframes pin-shake` de `screens.css:254` (0/16/33/50/66/83/100 %, ±8 dp, `base` 220 ms, `standard`); `tremor_de_8dp_nos_dois_lados_em_tres_ciclos_com_animacoes` mede 3 ciclos, `tremor_desligado_com_remover_animacoes` e `a_primeira_composicao_nao_treme` cobrem o reduzido. Transições entre telas e "esconder" → TASK-023.
FINDINGS:
- (nenhum BLOCKER ou MAJOR)
- Tokens: sem literal onde há token; cores via `PinFieldDefaults.cores()` (`surfaceContainerHighest`, `textfield.outline*`, `textfield.input/supporting`), desabilitado por `AmigoTheme.state.disabledContent` (0,38); nenhum `palette`. As dimensões 52 × 56, ponto 12, contorno 1/2, tremor 8 dp são literais da linha `PinField` do spec e não têm token. Claro e escuro conferidos nas capturas, em todos os estados (vazio com foco e cursor, parcial, pronto, erro, mostrar, desabilitado com aviso, sem botão).
- MINOR: `PinField.kt:471-491` com 200 % o ícone de erro/aviso fica na borda esquerda e o texto centrado fica distante. É o comportamento do protótipo (`.pin__help` flex centrado, `align-items:flex-start`), então fica como está.
- Copy: "Mostrar PIN"/"Esconder PIN" e "N de 4 números" (plural) verbatim do spec; textos de apoio são do chamador.
VERIFIED HOW: rendered preview (capturas Roborazzi do worktree, 4 imagens vistas) + code inspection de `PinField.kt`/`PinFieldDefaults.kt` contra `DESIGN.md` linha `PinField` e `prototype/screens.css` 234-271; testes lidos, execução conferida pelo `## Review` do reviewer (683 testes verdes)
REVIEWED: 56ffdb9
NOTES: ótimo: a semântica é desenhada à mão (`clearAndSetSemantics`) para o campo seguro não vazar texto/contentType, e o desenho das casas é só `drawBehind`. Spec gap para o tech-lead: o spec não diz como o ícone da linha de apoio se alinha quando o texto quebra a 200 % (hoje: topo, à esquerda). Para a TASK-023: deixar a folga de 4 dp do anel de foco em volta do campo, e re-julgar na tela os checks 7, 11 e 12 (transições, esconder, telas inteiras).

## Review — tech-lead, 2026-11-27

VERDICT: REQUEST_CHANGES
rebase onto caminho-b: conflitos em `app/src/test/java/com/cdi/amigooculto/architecture/ArquiteturaTest.kt` e `.../architecture/VerificadorDeArquitetura.kt` (a TASK-021 foi mergeada antes e acrescentou regras nos dois). O branch `feature/TASK-022-pinfield` existe, mas o worktree foi removido: recrie-o com `git worktree add .worktrees/TASK-022 feature/TASK-022-pinfield`, faça `git rebase caminho-b`, mantenha **as regras das duas tasks** (nenhuma afrouxada), rode `testDebugUnitTest`, `lint`, `detekt` e devolva a `REVIEW`. Não mude mais nada.

## Report — developer (rework do tech-lead: rebase), 2026-11-27 19:31–19:40

STATUS: DONE
SUMMARY: Rebase de `feature/TASK-022-pinfield` sobre `caminho-b` (que já traz a TASK-021). O worktree foi recriado em `.worktrees/TASK-022`; os dois conflitos (`ArquiteturaTest.kt`, `VerificadorDeArquitetura.kt`) foram resolvidos mantendo **as regras das duas tasks**, nenhuma afrouxada. Nada mais mudou: o código do `PinField` é o mesmo da aprovação (`56ffdb9`), agora em `cf7460a` + `21494e0` sobre `2ff8b33`.
CHANGES:
- test: app/src/test/java/com/cdi/amigooculto/architecture/ArquiteturaTest.kt — conflito resolvido: ficam `release_nao_traz_biblioteca_de_criptografia_nem_de_hash_de_senha` (TASK-021) e `o_pinfield_recebe_o_estado_do_chamador_e_nao_o_salva_nem_copia` (TASK-022); a lista de `a_varredura_enxerga_o_codigo_de_producao` mantém os dois `PinField*.kt`
- test: app/src/test/java/com/cdi/amigooculto/architecture/VerificadorDeArquitetura.kt — conflito resolvido: `regrasDoPin` (relógio monotônico, hash, template/format, TASK-021) e `regrasDoPinField` (rememberSaveable, rememberTextFieldState, Saver, SavedStateHandle, Parcelize, ClipboardManager, ClipData, SelectionContainer só em `PinField*.kt`, TASK-022) são duas listas separadas; `violacoes` aplica as duas (`regrasDeTexto + regrasDoPinField`, com `regrasDoPin` dentro de `regrasDeTexto`)
- `VerificadorDeArquiteturaTest.kt` e o resto do diff: o git juntou sozinho, sem conflito; diff contra `caminho-b` = 10 arquivos, nenhum em `docs/`, `.factory/`, `build.gradle*`, lockfiles ou e2e
VALIDATION (em `.worktrees/TASK-022`, depois do rebase):
- `.\gradlew.bat lint detekt assembleDebug testDebugUnitTest` → PASS (exit 0; "Lint found no errors or warnings"; detekt 0 achados; APK debug montado)
- `testDebugUnitTest` → PASS: 791 testes, 0 falhas, 0 erros, 0 ignorados; `PinFieldTest` 19, `ArquiteturaTest` 4 (3 + a de cripto da TASK-021), `VerificadorDeArquiteturaTest` 26 (as das duas tasks), `CamposTest` 7, `MoleculasTest` 15, `MovimentoReduzidoTest` 4, `VarreduraDosComponentesTest` 5
- e2e → NOT RUN: Affected e2e = nenhum; +0 testes e2e
ISSUES: none. Observação (não é achado): o detekt com type resolution (`detektDebug`/`detektRelease`) imprime "1 compiler errors found during analysis"; com `debug = true` (alteração temporária e revertida em `app/build.gradle.kts`) o erro é `feature/grupo/data/DocumentoSerializer.kt:15:93: unresolved reference 'serializer'` (plugin do kotlinx.serialization fora da análise do detekt), anterior à TASK-022 e fora do escopo dela; o build e o detekt saem com 0 achados.
FOLLOW-UP: Para o tech-lead (opcional): o aviso do detekt acima reduz a precisão da type resolution em todo o repo; vale uma task para dar ao detekt o plugin de serialização. Gotchas já sugeridos no `## Report` anterior e no `## Review` do reviewer (digitar nos testes pela `InputConnection`; Ctrl+V do Robolectric digita "v"; colar por `commitText` do IME entra truncado em 4 dígitos, conferir no N3; folga de 4 dp do anel de foco) continuam valendo.

## Review — reviewer, 2026-11-27 19:40–19:46

VERDICT: APPROVE
CRITERIA:
- [x] assembleDebug, `lint detekt`, `testDebugUnitTest` verdes, inclusive `ArquiteturaTest` e a varredura — MET (BUILD SUCCESSFUL no worktree recriado; 791 testes, 0 falhas, 0 erros, 0 ignorados nos XML)
- [x] Affected tests verdes, nenhum apagado/ignorado/afrouxado; e2e +0 — MET (diff contra `caminho-b` só acrescenta nos testes de arquitetura; nada em androidTest)
- [x] `PinField` na galeria e nas capturas, estados do R5 — MET (código de produção e `PinFieldTest` idênticos ao aprovado em `56ffdb9`: `git diff 56ffdb9 HEAD` vazio nesses 7 arquivos)
- [x] Testes nomeados — MET (inalterados; `PinFieldTest` 19 verdes)
- [x] Rework do tech-lead (rebase, manter as regras das duas tasks) — MET: `ArquiteturaTest` traz `release_nao_traz_biblioteca_de_criptografia...` (TASK-021) e `o_pinfield_recebe_o_estado_do_chamador...` (TASK-022), com os dois `PinField*.kt` na lista da varredura; `VerificadorDeArquitetura` mantém `regrasDoPin` (dentro de `regrasDeTexto`) e `regrasDoPinField`, aplicadas juntas em `violacoes`, e `exigenciasDoPin`; `VerificadorDeArquiteturaTest` 26 (as duas séries). Nenhuma regra afrouxada.
- design acceptance checks (7, 11, 12) — DELEGATED (design-reviewer), APPROVE vigente em `56ffdb9`; o delta não toca tela, estilo, texto, componente nem asset
- Security checks E5c (task `security: false`, julgados por mim) — MET, o código não mudou desde o APPROVE anterior
FINDINGS:
- (nenhum BLOCKER ou MAJOR; os dois MINOR da revisão anterior seguem valendo: colar por `commitText` do IME entra truncado em 4 dígitos, conferir no N3; `TelaSegura` embutida; os Gotchas sugeridos continuam válidos)
- Observação do developer (detekt type resolution com "1 compiler errors" por `DocumentoSerializer.kt:15` sem o plugin de serialização) é anterior à task e fora do escopo; vale a task de follow-up que ele sugere.
VERIFIED: no worktree `.worktrees/TASK-022`: `gradlew lint detekt assembleDebug testDebugUnitTest` → BUILD SUCCESSFUL; XML de resultados somados 791/0/0/0; `git diff 56ffdb9 HEAD` dos arquivos de produção e do `PinFieldTest` vazio; `git diff caminho-b...HEAD --name-only` sem `docs/`, `.factory/`, `build.gradle*`, lockfiles ou e2e; e2e NOT RUN (nenhum afetado).
REVIEWED: 21494e0 (delta since 56ffdb9)
