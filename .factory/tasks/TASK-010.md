---
id: TASK-010
title: design system no Compose — tema claro/escuro, tokens sincronizados, fontes embutidas e componentes base
wave: W1
role: developer
repo: .
stack: android
ui: true
design_spec: docs/design/TASK-003/DESIGN.md
security: false
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: [TASK-008]
status: DONE
worker:
attempts: 1
escalated: false
blocked_on:
merged: .@7b47381
---

## Objective
O app ganha a identidade "Orla Neon" em Compose: tema claro e escuro a partir do `tokens.json` (sem cor dinâmica), fontes Righteous e Lexend embutidas, e os componentes base que todas as telas do cupcake vão reusar — botão, campo de texto, chips, progresso, app bar, item de lista, snackbar, nota de privacidade, estado vazio, banner, diálogo e sheet. As telas (TASK-013/014) só compõem estas peças; nenhuma cor, tamanho ou duração nasce nelas.

## Context
- Design system: `.factory/design-system.md` → §3.7 (papéis de cor), §3.8, §4 (tipografia, forma, elevação, brilho, estado, movimento), §5.1–§5.2 e os organismos genéricos `AmigoDialog`/`AmigoSheet` de §5.3, §9 (mapeamento Compose) e **§9 → Notas de implementação (ordem de construção)**, §10 (checks). Tokens: `.factory/tokens.json` (fonte da verdade; a nota de arquitetura ADR-10 manda **mapear à mão** em Kotlin e guardar com `TokensSincronizadosTest`).
- Spec de telas: `docs/design/TASK-003/DESIGN.md → Templates e adições ao design system` (tabela de adições: `InlineBanner`, `EmptyState` compacto; as demais — `CheckboxItem`, `OverflowMenu`, `AmigoDatePicker`, `TrocaResumo`, `PinField` — são do W2 e **não** entram aqui). Os componentes de destaque (`NeonSign`, `SkyBackdrop`, `ScratchCard`, templates Orla/Palco) são da TASK-011, que depende desta.
- Arquitetura: `docs/architecture/TASK-004.md` → ADR-1 (`core/designsystem/{theme,componentes}`, genérico, sem conhecer "amigo", "grupo" nem "participante"), ADR-10 (tema), ADR-11 (testes).
- Segurança (`security_spec`, bloco **D3**, UI CHECKS — copiado nos critérios; o reviewer o julga): `docs/security/TASK-005/THREAT-MODEL.md`.
- Assets de origem (copiar, não redesenhar): `docs/design/TASK-002/fonts/{Righteous-Regular.ttf,Lexend-Variable.ttf,OFL-Righteous.txt,OFL-Lexend.txt}`; arte de linha `ic_sol_retro` e `ic_palmeira` do §5.2 *Estado vazio* e a galeria `docs/design/TASK-002/index.html`/`palette.html` como referência visual dos componentes.
- Código atual: `app/src/main/java/com/cdi/amigooculto/core/designsystem/theme/AmigoOcultoTheme.kt` (esqueleto com Material padrão: a assinatura `AmigoOcultoTheme(escuro: Boolean = isSystemInDarkTheme(), conteudo)` **não muda**), `app/src/main/res/values/themes.xml` (pai `android:Theme.Material.Light.NoActionBar`), `app/src/test/.../harness/ComposeRoborazziHarnessTest.kt` (modelo de teste Robolectric + Roborazzi).
- Expected files (produção): `core/designsystem/theme/{AmigoOcultoTheme,Cores,Tipografia,Formas,Espacamento,Movimento,Brilho,Estados,Layout}.kt` (nomes livres, um tema por responsabilidade); `core/designsystem/componentes/{AmigoButton,AmigoTextField,Chips,ProgressoBarra,ProgressCount,AmigoTopBar,AmigoListItem,AmigoSnackbar,PrivacyNote,EmptyState,InlineBanner,AmigoDialog,AmigoSheet}.kt`; `app/src/main/res/font/{righteous_regular,lexend_variable}.ttf`; `app/src/main/assets/licenses/{OFL-Righteous,OFL-Lexend}.txt`; `res/drawable/` com os ícones e `ic_sol_retro`/`ic_palmeira`; `res/values/themes.xml` e `res/values-night/themes.xml`; `res/values/strings.xml` (só descrições de acessibilidade genéricas dos componentes, se houver).
- Expected files (testes): `app/src/test/java/com/cdi/amigooculto/core/designsystem/` — `TokensSincronizadosTest`, `TipografiaTest`, `FormasTest`, `TemaTest` (sem cor dinâmica), e um teste Robolectric por grupo de componentes (alvos ≥ 48 dp, `fontScale = 2f` em 320 dp, claro e escuro, semântica) com capturas Roborazzi.
- **Affected e2e**: nenhum — nenhuma tela nem fluxo muda e nada é navegável ainda; as verificações visuais (`[browser]`) ficam nas capturas Roborazzi e no render do design-reviewer. e2e: at most +0 tests.
- **Affected tests**: `app/src/test/java/com/cdi/amigooculto/MainActivityTest.kt` e `harness/ComposeRoborazziHarnessTest.kt` (usam o tema/`MaterialTheme`); `.\gradlew.bat testDebugUnitTest` inteiro precisa continuar verde.
- Gotchas:
  - `app/src/test/**` Robolectric — `robolectric.properties` fixa `sdk=35` (SDK 36+ exige Java 21, o JDK é 17): testes de `contentSensitivity` (API 35) rodam, nada acima disso (TASK-006@62cefb7).
  - `ArquiteturaTest` — mais estrito que o texto de D2: `core` importa só `core` e `R`; feature importa de outra só o pacote `domain`; o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature (TASK-008@ae9b793). Aqui importa: `core/designsystem` não importa nada de `feature`.
  - `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6 com type resolution; `app/lint-baseline.xml` tem 1 entrada (`MissingApplicationIcon`) que **não** sai nesta task (o ícone é da TASK-013) (TASK-006@62cefb7).

## Requirements
Cada fatia, um commit. Ordem do DS §9: fontes e cores → tipografia → formas → locals → tema → átomos → moléculas → previews.
1. **Fontes e licenças** (ADR-10, D6): cópias renomeadas em minúsculas de `docs/design/TASK-002/fonts/` em `res/font/righteous_regular.ttf` e `res/font/lexend_variable.ttf` (mesmo SHA-256 dos originais); textos OFL em `app/src/main/assets/licenses/`; `FontFamily` com `Font(R.font…, variationSettings = FontVariation.Settings(FontVariation.weight(...)))` nos pesos 400/500/600/700/800 do §9; nenhuma fonte baixável (`fontProviderAuthority`, `ui-text-google-fonts`).
2. **Cores** (DS §3.7–§3.8, ADR-10): `AmigoLightColors` e `AmigoDarkColors` com **cada** papel do `tokens.json` (inclusive `*-fixed`, superfícies, `inverse-*`, `outline`, `scrim`), sem nenhum parâmetro do `ColorScheme` no padrão do Material; papéis de marca/feedback extra (`success`, `warning`, `info`, `on-sky`, `sky-*`, `letreiro-*`, `glow-*`, `scratch-*`…) em `AmigoTheme.colors` (`CompositionLocal`), e os `component.*` do JSON como valores de cor consumidos pelos componentes. `TokensSincronizadosTest` lê `.factory/tokens.json` (system property `amigo.tokens`) e compara cada hex, claro e escuro; um token novo no JSON sem binding quebra o teste.
3. **Tipografia, formas e locals** (DS §4): `Typography` com os 15 estilos do §4.1 + `AmigoTheme.type.revealName` (família, sp, altura de linha, peso, tracking idênticos à tabela); `Shapes` = 6/10/16/24/32 dp (`CircleShape` para `full`; botões e chips pílula; diálogo e sheet `extraLarge`); `AmigoTheme.spacing` (`s0…s16`), `.glow` (níveis e modo `Lit/Painted/Flat`), `.state`, `.motion` (durações `Int`, `CubicBezierEasing`, `spring`, `reduceMotion` lido de `ANIMATOR_DURATION_SCALE == 0f`), `.layout` (`touchTarget`, `buttonHeight`, `contentMax` 560…). Elevação: `shadowElevation` no claro; no escuro container por tom, nunca sombra (§4.5).
4. **`AmigoOcultoTheme`** (ADR-10): mesma assinatura do esqueleto; escolhe claro/escuro por `isSystemInDarkTheme()` e **nunca** usa `dynamicLightColorScheme`/`dynamicDarkColorScheme`; provê todos os locals. `themes.xml` passa a herdar de um pai DayNight sem action bar e `android:windowBackground` = `surface` do tema (claro em `values/`, escuro em `values-night/`), para o arranque não piscar branco; status bar e barra de gestos transparentes (edge-to-edge já é da `MainActivity` — não mude o que a TASK-008 entregou além do necessário).
5. **Ícones** (DS §5.1 *Ícone*, spec *Templates e adições → Ícones novos*): vetores Material Symbols Rounded em `res/drawable` (nunca `material-icons-extended`) para a lista do §5.1 + `person`; mais `ic_sol_retro` e `ic_palmeira` (arte de linha do estado vazio, decorativa). Os ícones do W2 (`event`, `location_on`, `payments`, `more_vert`, `block`, `restart_alt`, `visibility`, `lock_clock`) **não** entram.
6. **Átomos** (DS §5.1): `AmigoButton(variant = Primario | Secundario | Texto | Perigo, size = L | M, icon?, loading)` com os estados do §5.1 (hover, foco com anel `focus-ring` 2 dp + folga 2 dp, pressionado com escala 0,98 `spring.press`, desabilitado, carregando com "Sorteando…" só após 150 ms) e a regra de que o desabilitado recebe o **motivo em texto logo acima** (parâmetro ou slot, definido por você e documentado no KDoc); `AmigoTextField` (M3 `OutlinedTextField`, raio `md`, 56 dp, contador a partir de 30 caracteres, botão limpar 48 dp, erro com ícone + mensagem, texto mantido) com o **preset de campo de nome** do bloco D3 (`KeyboardOptions(autoCorrectEnabled = false, capitalization = Words)`, sem `contentType`/autofill, `IME_FLAG_NO_PERSONALIZED_LEARNING` se a versão do Compose fixada permitir — senão uma linha em `## Report → ISSUES` para o tech-lead registrar em `## Gotchas`); `StatusChip`/`CountChip` genéricos (ícone 18 + `labelMedium`, 32 dp, tons para as variantes Pendente/Revelou/Contagem/Montando/Sorteado/Concluído do §5.1 — as features só escolhem o tom); barra de progresso (8 dp, segmentada até 12, contínua acima).
7. **Moléculas e organismos genéricos** (DS §5.2, §5.3): `AmigoTopBar` (64 dp, container transparente → `surface-container` ao rolar, nunca letreiro), `AmigoListItem` (≥ 64 dp, slots líder/título/apoio/final, estados do §5.2), estilo do `Snackbar` (`inverse-surface`, ação "Desfazer", duração 4 s / 10 s com ação, sem sumir sozinho com TalkBack e ação — `AccessibilityManager.getRecommendedTimeoutMillis`), `ProgressCount(n, m)` (rótulo "N de M revelaram" via parâmetro de texto, `progressBarRangeInfo` e `stateDescription`; N = M mostra `check_circle` + texto de conclusão passado pelo chamador), `PrivacyNote` (ícone `lock` 20 dp + `bodySmall`), `EmptyState(art, title, body, action?)` com a variante **compacta** da spec (arte 72 dp, padding 16/24), `InlineBanner(tom, ícone, texto, ação?)` da spec (info/warning/error, `liveRegion = Polite` quando aparece por evento), `AmigoDialog` (container `surface-container-high`, raio `xl`, ícone opcional, ações à direita; **destrutivo**: botão Perigo `error`/`on-error`, título nomeia o objeto, foco inicial em "Cancelar"; Voltar/scrim = cancelar) e `AmigoSheet` (`ModalBottomSheet`, `surface-container-low`, alça, até 90 %, `imePadding()`).
8. **Previews e capturas** (DS §5.4 final): cada componente com preview claro, escuro, `fontScale = 2f` e largura 320 dp; capturas Roborazzi geradas por `.\gradlew.bat recordRoborazziDebug` em `app/build/outputs/roborazzi/` (não versionadas) para o design-reviewer abrir, nomeadas `<componente>-<claro|escuro>[-fonte2x-320dp].png`.

## Constraints
- Stack: Kotlin + Compose + Material 3, `core/designsystem/{theme,componentes}`; sem dependência nova (`libs.versions.toml`/`build.gradle.kts`/lockfiles não mudam: faltou algo = `BLOCKED` com o nome).
- Layer placement: tudo em `core/designsystem` — **nada** de `grupo`, `participante`, `revelou` nos nomes de tipos públicos, só nas strings que o chamador passa; organismos de objeto (`ParticipanteItem`, `GrupoCard`) são das features (TASK-013/014), não daqui. Nenhum `SelectionContainer` em componente algum.
- Nenhuma cor/tamanho/duração literal onde existe token; `palette` primitivo só como fonte privada do tema (nenhuma tela o liga): cada entrada de `.factory/tokens.json` tem binding no tema, claro e escuro.
- Textos genéricos: o componente recebe strings do chamador; strings próprias (descrição de acessibilidade, "Voltar") ficam em `res/values/strings_designsystem.xml` (um arquivo por área, para não colidir em merge).
- Fora do escopo: `NeonSign`, `SkyBackdrop`, `ScratchCard`, templates Orla/Palco (TASK-011); `PinField`, `CheckboxItem`, `OverflowMenu`, `AmigoDatePicker`, `TrocaResumo` (W2); telas; ícone do launcher e splash (TASK-013).
- Dados de teste, capturas e previews só com nomes fictícios (Ana, Beto, Carla Souza).
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task; a needed change there is `BLOCKED`, not an edit (a linha em `design-system.md` das adições é do tech-lead).

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug` passa; `.\gradlew.bat lint detekt` → 0 achados (supressão cita TASK-010); `.\gradlew.bat testDebugUnitTest` passa (inclui `ArquiteturaTest`, `MainActivityTest` e o harness do Roborazzi).
- [ ] `TokensSincronizadosTest` verde: cada entrada de `.factory/tokens.json` tem binding no tema, claro e escuro; os papéis cromáticos do `ColorScheme` nunca ficam no padrão do Material; `palette` primitivo nunca é referenciado fora do arquivo privado do tema.
- [ ] `AmigoOcultoTheme` mantém a assinatura do esqueleto; `MainActivity` e o app continuam abrindo (`assembleDebug`); `themes.xml` e `values-night/themes.xml` definem `windowBackground` = `surface`.
- [ ] Capturas de cada componente geradas em claro, escuro e `fontScale = 2f`/320 dp (`recordRoborazziDebug`), listadas no `## Report`; e2e: at most +0 tests.
- [ ] Design acceptance checks do design system aplicáveis a esta task (do `design-system.md §10`, copiados verbatim; os checks 8, 9, 10 e 13 — letreiro, raspadinha, Palco — são da TASK-011), light e dark obrigatórios:
- [ ] 1. `[unit]` `AmigoLightColors` e `AmigoDarkColors` têm cada papel do §3.7 igual ao hex do `tokens.json` (claro e escuro), incluindo os `*-fixed`; nenhum parâmetro do `ColorScheme` fica no padrão do Material.
- [ ] 2. `[unit]` O tema não usa `dynamicLightColorScheme`/`dynamicDarkColorScheme` e escolhe claro/escuro por `isSystemInDarkTheme()`.
- [ ] 3. `[unit]` Cada estilo de `Typography` (e `revealName`) bate com a tabela do §4.1 (família, sp, altura de linha, peso, tracking); as fontes vêm de `res/font/righteous_regular.ttf` e `lexend_variable.ttf`, sem provedor de fontes por download.
- [ ] 4. `[unit]` `Shapes` = 6/10/16/24/32 dp; botões e chips usam `CircleShape`; diálogo e sheet usam `extraLarge`.
- [ ] 5. `[browser]` Todos os alvos tocáveis (botões, `IconButton`, itens de lista, "Revelar sem raspar") medem ≥ 48 × 48 dp numa tela de 360 dp.
- [ ] 6. `[browser]` Com escala de fonte 200 % numa tela de 320 dp, nenhum texto de componente é cortado ou sobreposto; botões crescem em altura; o letreiro quebra em até 2 linhas.
- [ ] 7. `[browser]` Foco visível por teclado/D-pad mostra o anel `focus-ring` de 2 dp com 2 dp de folga em todos os componentes interativos, no claro e no escuro.
- [ ] 11. `[browser]` Com "Remover animações" ligado: sem cintilação do letreiro, sem deslize/escala nas transições, sem dica animada na raspadinha; só fades ≤ 120 ms — como a galeria com "Movimento reduzido".
- [ ] 12. `[browser]` Status nunca só por cor: chips Pendente/Revelou, erro de campo e progresso mostram ícone ou texto além da cor; numa captura em escala de cinza, Pendente e Revelou se distinguem.
- [ ] 14. `[browser]` No tema escuro, nenhum container usa sombra: cartão, diálogo e raspadinha se separam pelo tom do container (§4.5) — compare com a galeria no escuro.
- [ ] 15. `[unit]` O diálogo destrutivo usa `error`/`on-error` no botão Perigo, o título nomeia o objeto e "Cancelar" recebe o foco inicial.
- [ ] Security acceptance checks do componente D3 (UI CHECKS — o reviewer os julga), verbatim de `THREAT-MODEL.md`:
- [ ] Preset de campo de nome (`AmigoTextField` para nome de grupo, participante, editar nome): `KeyboardOptions(autoCorrectEnabled = false, capitalization = Words)`; o campo não define `contentType`/autofill; aplicar `IME_FLAG_NO_PERSONALIZED_LEARNING` se a versão do Compose fixada permitir, senão registrar em `## Gotchas` (T-privacidade do teclado; MASVS-STORAGE-2). Teste: `campo_de_nome_desliga_autocorrecao`.
- [ ] Fontes Righteous e Lexend em `res/font/` com SHA-256 igual ao de `docs/design/TASK-002/fonts/`, textos OFL em `app/src/main/assets/licenses/`; sem `fontProviderAuthority`/`ui-text-google-fonts` (fonte baixável = rede) (T9, T20).
- [ ] Nenhum componente do design system usa `SelectionContainer` (T10).
- [ ] Snapshots/screenshots e fixtures usam só nomes fictícios (Ana, Beto, Carla Souza).

## Report — developer, 2026-11-27 11:16–11:36

STATUS: DONE
SUMMARY: Design system "Orla Neon" em `core/designsystem/{theme,componentes}`: tema claro/escuro direto do `tokens.json` (sem cor dinâmica), Righteous e Lexend embutidas, 22 ícones vetoriais e os 13 grupos de componentes pedidos (botão, campo com o preset de nome, chips, barra e contagem de progresso, app bar, item de lista, snackbar, nota de privacidade, estado vazio, banner, diálogo, folha) com galerias/previews e 58 capturas Roborazzi. Branch `feature/TASK-010-design-system` (9 commits, último `fbb1f98`), worktree `.worktrees/TASK-010`. Na última passada, as capturas revelaram três defeitos que corrigi: folha descolada do rodapé, rótulo do campo invadindo o que vem antes, diálogo e folha não conferidos de fato a 200 %.
CHANGES:
- `app/src/main/res/font/{righteous_regular,lexend_variable}.ttf` e `app/src/main/assets/licenses/OFL-{Righteous,Lexend}.txt` — R1; SHA-256 idêntico ao de `docs/design/TASK-002/fonts/` (conferido com `sha256sum`); nenhuma fonte baixável.
- `core/designsystem/theme/{Paleta,Cores,Tipografia,Formas,AmigoSpacing,AmigoState,AmigoMotion,AmigoLayout,AmigoElevation,Brilho,AmigoOcultoTheme}.kt` — R2–R4; `Paleta.kt` é a única fonte de primitivos; `AmigoOcultoTheme` mantém a assinatura `(escuro = isSystemInDarkTheme(), conteudo)`.
- `res/values{,-night}/themes.xml` e `colors_designsystem.xml` — R4: pai DayNight sem action bar, `windowBackground` = `surface`, barras transparentes.
- `res/drawable/ic_*.xml` (22 vetores Material Symbols Rounded, incluindo `ic_sol_retro` e `ic_palmeira`) e `res/values/strings_designsystem.xml` — R5.
- `core/designsystem/componentes/*.kt` — R6–R7 (AmigoButton, AmigoTextField, Chips, ProgressoBarra, ProgressCount, AmigoTopBar, AmigoListItem, AmigoSnackbar, PrivacyNote, EmptyState, InlineBanner, AmigoDialog, AmigoSheet, AnelDeFoco, AmigoIcons e os `*Defaults`) e R8 (`GaleriaDe*.kt`, `PreviewsDoSistema.kt`).
- `AmigoSheet.kt` e `AmigoSheetDefaults.kt` — o teto de 90 % foi para o conteúdo (`alturaDaAlca()` desconta a alça); antes estava no `modifier` da folha, que a deixava 10 % acima do rodapé (visto na captura).
- `AmigoTextField.kt` — reserva acima do campo a metade da altura do rótulo flutuante (`bodySmall`), como o `OutlinedTextField` do Material faz com 8 dp; sem isso o rótulo cobria o elemento anterior a 200 %.
- `app/src/test/.../core/designsystem/`: `TokensSincronizadosTest`, `TemaTest`, `TipografiaTest`, `FormasTest`, `TokensJson`; em `componentes/`: `BotoesTest`, `CamposTest`, `ChipsEProgressoTest`, `MoleculasTest`, `OrganismosTest`, `AnelDeFocoTest`, `MovimentoReduzidoTest`, `VarreduraDosComponentesTest`, `BancadaDeGaleria` (bancada comum).
- Nenhum teste existente mudou de comportamento: `MainActivityTest` e `harness/ComposeRoborazziHarnessTest` não foram tocados e continuam verdes. Nenhum arquivo de `gradle/`, `build.gradle.kts`, lockfile, `lint-baseline.xml`, `docs/` ou `.factory/` (fora este relatório) mudou.
VALIDATION:
- `.\gradlew.bat detekt lint assembleDebug testDebugUnitTest recordRoborazziDebug` (na worktree) → PASS: BUILD SUCCESSFUL; 194 testes em 27 classes, 0 falhas, 0 ignorados (inclui `ArquiteturaTest`, `MainActivityTest`, harness Roborazzi); detekt 0 achados (as supressões novas são `@Suppress("LongParameterList")` com `TASK-010`); lint 0 (a entrada `MissingApplicationIcon` do baseline continua, como pedido); `assembleDebug` compila e a `MainActivity` abre no teste.
- `.\gradlew.bat testDebugUnitTest --tests '*OrganismosTest.folha_encosta*'` com o teto de altura de volta no `modifier` da folha → FAIL (reproduz o defeito: o pixel do rodapé era o scrim); com a correção → PASS.
- `OrganismosTest.folha_com_fonte_a_200_por_cento_em_320dp_nao_corta_texto` antes da reserva do rótulo no campo → FAIL (textos sobrepostos: "Adicionar pessoa" e "Nome", 13 px); depois → PASS.
- Check 1 `[unit]` → PASS (`TokensSincronizadosTest`: cada papel, os `*-fixed`, os `component.*` e a `palette`, claro e escuro; token novo sem binding quebra o teste; nenhum parâmetro do `ColorScheme` fica no padrão).
- Check 2 `[unit]` → PASS (`TemaTest`: sem `dynamic*ColorScheme`, escolha por `isSystemInDarkTheme()`; `windowBackground` = `surface` nos dois `themes.xml`).
- Check 3 `[unit]` → PASS (`TipografiaTest`: 15 estilos + `revealName`; fontes de `R.font`, sem provedor por download).
- Check 4 `[unit]` → PASS (`FormasTest`: 6/10/16/24/32 dp; pílula nos botões e chips; `extraLarge` no diálogo e na folha).
- Check 5 `[browser]` → PASS (`assertAlvosTocaveis`: todo alvo tocável ≥ 48 × 48 dp em cada galeria, a 360 dp; item de lista ≥ 64 dp em `MoleculasTest`).
- Check 6 `[browser]` → PASS (`assertTextosInteiros` nas 4 configurações de cada galeria; diálogo e folha rodam sob `@Config(qualifiers = "w320dp-h800dp-xhdpi", fontScale = 2f)`, porque a janela deles lê a escala da configuração do sistema e ignora o `LocalDensity` da galeria; botões crescem em altura). O letreiro é da TASK-011.
- Check 7 `[browser]` → PASS (`AnelDeFocoTest`: anel de 2 dp com folga de 2 dp em botão, botão de ícone e item de lista, claro e escuro; capturas `foco-*`).
- Check 11 `[browser]` → PASS (`MovimentoReduzidoTest`: com `ANIMATOR_DURATION_SCALE = 0` o botão pressionado não escala e o diálogo entra só com fade de 120 ms; com animações ligadas escala 0,98 e 0,92 → 1). Letreiro e raspadinha são da TASK-011.
- Check 12 `[browser]` → PASS (`ChipsEProgressoTest`: Pendente e Revelou têm ícone + texto e se distinguem em escala de cinza; erro de campo com ícone + mensagem; progresso com rótulo e ícone ao concluir).
- Check 14 `[browser]` → PASS (`TokensSincronizadosTest.elevation_*`: sombra 0 no escuro e container por tom; capturas `dialogo-*-escuro` sem sombra, as `-claro` com).
- Check 15 `[unit]` → PASS (`OrganismosTest`: botão Perigo `error`/`on-error` medido nos pixels, título nomeia o objeto, "Cancelar" com o foco inicial; Voltar e scrim cancelam).
- D3 preset de campo de nome → PASS (`CamposTest.campo_de_nome_desliga_autocorrecao`: `autoCorrectEnabled = false`, `Words`; `IME_FLAG_NO_PERSONALIZED_LEARNING` aplicado via `InterceptPlatformTextInput` e conferido no `EditorInfo`; sem `contentType`/autofill).
- D3 fontes e licenças → PASS (SHA-256 igual; nenhum `fontProviderAuthority`/`ui-text-google-fonts`).
- D3 `SelectionContainer` → PASS (`VarreduraDosComponentesTest`: nenhum em `core/designsystem`; a varredura também cobre autofill, nomes de domínio em tipos públicos e imports de `feature`/`domain`/`di`/`navigation`).
- D3 fixtures → PASS (só Ana, Beto, Carla Souza e Família 2026).
- E2E: nenhum (+0 testes); nada é navegável ainda.
- Capturas, não versionadas, em `C:\Users\Isaque\Projects\amigo-b\.worktrees\TASK-010\app\build\outputs\roborazzi\`, geradas por `recordRoborazziDebug`, 4 variantes cada (`<nome>-claro.png`, `-escuro.png`, `-claro-fonte2x-320dp.png`, `-escuro-fonte2x-320dp.png`): `botoes`, `campos`, `chips`, `progresso`, `app-bar`, `item-de-lista`, `snackbar`, `nota-de-privacidade`, `estado-vazio`, `banner`, `dialogo`, `dialogo-destrutivo`, `folha`; mais `foco-botao`, `foco-botao-de-icone`, `foco-item-de-lista` (só `-claro.png` e `-escuro.png`). São 58 PNG, mais 2 do harness. Abri e conferi botões, campos, banner, item de lista, progresso, snackbar, diálogo e folha, claro e escuro, em 2x/320 dp.
ISSUES:
- Nenhum critério de aceite descumprido. `IME_FLAG_NO_PERSONALIZED_LEARNING` foi possível com o Compose fixado (BOM 2026.02.01), então não há linha de `## Gotchas` pendente sobre ele.
- Artefatos das capturas no Robolectric, não do código: nas janelas de diálogo e folha aparece uma faixa escura de 32 dp no topo (a janela principal, por baixo, sem cobertura) e o spinner de "Sorteando…" sai quase só um ponto (primeiro quadro da animação indeterminada). O design-reviewer deve olhar o resto da imagem.
- Gotchas para o tech-lead registrar: (1) diálogo e `ModalBottomSheet` são outra janela e leem o `fontScale` da configuração do sistema, não do `LocalDensity` do teste: conferir 200 % neles exige `@Config(fontScale = 2f)`; (2) nunca pôr limite de altura no `modifier` do `ModalBottomSheet` (a folha para acima do rodapé): limitar o conteúdo; (3) `OutlinedTextFieldDefaults.DecorationBox` não reserva o espaço em que o rótulo flutuante invade o que vem acima: o `AmigoTextField` reserva.
- Decisão de API do desabilitado com motivo (R6): `AmigoButton` recebe `motivoDesabilitado: String?`, obrigatório quando `enabled = false`, e o escreve logo acima do botão; documentado no KDoc do componente.
- CEO-DECISION: none
FOLLOW-UP:
- TASK-011/013/014 reutilizam `BancadaDeGaleria`, `CAPTURAS_NORMAIS`/`CAPTURAS_FONTE_GRANDE` e `TELA_320_DP` (em `app/src/test/.../componentes/BancadaDeGaleria.kt`) nas capturas deles; componentes em janela própria seguem o padrão de `@Config(fontScale = 2f)` de `OrganismosTest`.
- Quando a TASK-013 entregar o ícone do launcher, tirar a entrada `MissingApplicationIcon` do `lint-baseline.xml`.

## Review — reviewer, 2026-11-27 11:36–11:48

VERDICT: APPROVE
CRITERIA:
- [x] assembleDebug, lint, detekt, testDebugUnitTest — MET (rodado na worktree: BUILD SUCCESSFUL; 194 testes, 0 falhas, 0 ignorados, inclui ArquiteturaTest, MainActivityTest e o harness Roborazzi; `lint-baseline.xml` e `build.gradle.kts`/`gradle/` sem mudança; supressões novas são só `LongParameterList` com TASK-010)
- [x] TokensSincronizadosTest / sem papel padrão do Material / palette só no tema — MET (teste verde; `Paleta.kt` é a única fonte)
- [x] Assinatura de AmigoOcultoTheme preservada; windowBackground = surface em values e values-night — MET (diff de themes.xml e colors_designsystem.xml conferido; TemaTest cobre)
- [x] Capturas claro/escuro/fonte2x-320dp de cada componente — MET (60 PNG em `app/build/outputs/roborazzi/`: 13 grupos x 4 + 3 de foco x 2 + 2 do harness; abri `botoes-escuro.png`, sem defeito)
- [x] Checks 1, 2, 3, 4, 15 [unit] — MET (testes Tema/Tipografia/Formas/Tokens/Organismos verdes; dialogo destrutivo: Perigo, título nomeia o objeto, foco inicial em Cancelar, visto em AmigoDialog.kt)
- [x] Checks 5, 6, 7, 11, 12, 14 [browser] — MET na parte automatizável (assertAlvosTocaveis, assertTextosInteiros a 2x/320 dp, AnelDeFocoTest, MovimentoReduzidoTest, ChipsEProgressoTest, elevação 0 no escuro). O sinal visual final é do design-reviewer.
- [x] D3 preset de campo de nome — MET (`campoDeNome()` com `autoCorrectEnabled=false` e `Words`, sem contentType/autofill, `IME_FLAG_NO_PERSONALIZED_LEARNING` via InterceptPlatformTextInput; teste `campo_de_nome_desliga_autocorrecao` existe e passa)
- [x] D3 fontes e licenças — MET (SHA-256 de `res/font/*.ttf` idêntico ao de `docs/design/TASK-002/fonts/`, OFL idênticos por diff; nenhum `fontProviderAuthority`/`google-fonts` em `app/src/main`)
- [x] D3 sem SelectionContainer — MET (grep em `app/src/main` vazio; VarreduraDosComponentesTest)
- [x] D3 só nomes fictícios — MET (Ana, Beto, Carla Souza, Família 2026)
- [x] e2e: at most +0 tests — MET (nenhum arquivo e2e no diff)
- design acceptance checks (visual) — DELEGATED (design-reviewer)
- `docs/` e `.factory/` — sem mudança de developer na branch (só os untracked/PROJECT.md do tech-lead no tree principal)
FINDINGS:
- MINOR: `AmigoSnackbar.kt:77-78` decide "leitor ligado" por `isTouchExplorationEnabled`; o R7 citava `getRecommendedTimeoutMillis`. O comportamento pedido (não sumir com TalkBack e ação) está atendido; considerar o recommended timeout numa passada futura. Não bloqueia.
- MINOR: relatório lista como artefatos de Robolectric a faixa de 32 dp nas janelas de diálogo/folha e o spinner "Sorteando…" quase invisível (visto em `botoes-escuro.png`); o design-reviewer deve olhar o resto da imagem.
- NOTA ao tech-lead: os 3 gotchas do relatório (fontScale em janelas de diálogo/folha, sem limite de altura no modifier do ModalBottomSheet, reserva do rótulo flutuante no campo) vale registrar em `## Gotchas`.
VERIFIED: `.\gradlew.bat detekt lint assembleDebug testDebugUnitTest` na worktree → BUILD SUCCESSFUL (194 testes, 0 falhas); sha256sum das fontes; diff das licenças; grep de fontProvider/dynamic*/SelectionContainer/contentType; leitura de AmigoTextField, AmigoDialog, AmigoSnackbar, AmigoOcultoTheme, themes.xml.
REVIEWED: fbb1f98

## Review — design-reviewer, 2026-11-27 11:38–11:40

VERDICT: APPROVE
CHECKS:
- [x] 1. `[unit]` Light/Dark colors == tokens.json — PASS (`TokensSincronizadosTest`, verde na rodada do reviewer; `Paleta.kt` e `Cores.kt` são os únicos arquivos com `Color(0x…)`; grep em `core/designsystem` não acha primitivo nem hex fora deles).
- [x] 2. `[unit]` Sem cor dinâmica; `isSystemInDarkTheme()` — PASS (`TemaTest`; `AmigoOcultoTheme` preserva a assinatura).
- [x] 3. `[unit]` Tipografia (15 + revealName) e fontes de `res/font` — PASS (`TipografiaTest`; texto renderizado nas capturas em Lexend; reviewer conferiu SHA-256 das fontes).
- [x] 4. `[unit]` Shapes 6/10/16/24/32; pílula em botões e chips; `extraLarge` em diálogo e folha — PASS (`FormasTest`; `Chips.kt` `AmigoChipDefaults.Shape = CircleShape`; capturas: pílulas em botões/chips, cantos de 32 dp em diálogo e folha).
- [x] 5. `[browser]` Alvos ≥ 48 × 48 dp a 360 dp — PASS (`assertAlvosTocaveis` em cada galeria; item de lista ≥ 64 dp em `MoleculasTest`; capturas `botoes`, `item-de-lista`, `app-bar` consistentes).
- [x] 6. `[browser]` 200 % em 320 dp sem corte/sobreposição — PASS (abri as 13 capturas `-fonte2x-320dp`, claro e escuro: botões crescem em altura, "Apagar grupo" quebra em 2 linhas no diálogo, ações do banner/snackbar/item de lista empilham sem corte, rótulo do campo não invade o item anterior; texto digitado de uma linha do campo é rolável, não é rótulo). O letreiro é da TASK-011.
- [x] 7. `[browser]` Anel `focus-ring` 2 dp + folga 2 dp — PASS (`AnelDeFocoTest`; capturas `foco-botao`, `foco-botao-de-icone`, `foco-item-de-lista` nos dois temas mostram anel turquesa/teal com folga visível).
- [x] 11. `[browser]` Remover animações — PASS (`MovimentoReduzidoTest`: botão não escala, diálogo só com fade 120 ms; `AmigoMotion.reduceMotion` lê `ANIMATOR_DURATION_SCALE == 0f`, snackbar sem slide em `AmigoSnackbar.kt:99-103`).
- [x] 12. `[browser]` Status nunca só por cor — PASS (`chips-*.png`: Pendente = contorno + ampulheta, Revelou = preenchido + check; erro de campo com ícone `error` + mensagem; progresso com rótulo "N de M revelaram" e `check_circle` + "Todos revelaram").
- [x] 14. `[browser]` Escuro sem sombra — PASS (`dialogo-*-escuro`, `snackbar-escuro`, `item-de-lista-escuro`, `app-bar-escuro`: nenhuma sombra, separação por tom de container; no claro há sombra/elevação, como o §4.5).
- [x] 15. `[unit]` Diálogo destrutivo — PASS (`OrganismosTest`; `dialogo-destrutivo-*`: botão Perigo `error`/`on-error`, título "Apagar o grupo Família 2026?", ícone `warning`, "Cancelar" com foco inicial).
- Contraste que o color audit não vê (ação Texto sobre `error-container`/`secondary-container`, "Cancelar" sobre `surface-container-high`, ação do snackbar): calculei com os hex do `tokens.json` — claro 5,01 / 5,02 / 5,29 / 7,75; escuro 5,50 / 5,53 / 8,45 / 5,02. Todos ≥ 4,5:1.
- Estados: botão (padrão, desabilitado com motivo acima, carregando "Sorteando…", Perigo, Texto), campo (vazio, preenchido com limpar, contador 32/40, erro, desabilitado), chips (6 variantes), progresso (segmentado, contínuo, concluído), app bar (repouso, rolada, com ação), item de lista (3 formas), snackbar, banner info/warning/error, vazio normal e compacto, diálogo normal e destrutivo, folha: todos presentes, claro e escuro.
- Segurança D3 (UI) — fora do meu escopo; o reviewer já julgou. Fixtures nas capturas: só Ana, Beto, Carla Souza e Família 2026.
FINDINGS:
- MINOR: `AmigoTextField` com erro — o ícone `error` fica ~12 dp acima do × de limpar (visível em `campos-claro.png` e `campos-escuro-fonte2x-320dp.png`). Esperado: ícones alinhados ao centro, à direita (DS §5.1 Campo, "ícone `error` à direita"). Observado: `AmigoTextField.kt` (função `FimDoCampo`) usa `Row { … }` sem `verticalAlignment = Alignment.CenterVertically`, e o ícone de 24 dp fica no topo ao lado do botão de 48 dp. Corrigir com `Row(verticalAlignment = Alignment.CenterVertically)`.
- MINOR: `GaleriaDeAtomos.kt:78` mostra o chip "Revelou" com `AmigoIcons.CheckCircle`; o DS §5.1 e o protótipo (`TASK-002/index.html:234`, `#i-check`) pedem `check`. É só a galeria/captura; a feature escolhe o ícone, mas o exemplo deve seguir o DS para não induzir as telas (TASK-013/014) ao erro. Trocar para `AmigoIcons.Check`.
- MINOR (reportado pelo developer, confirmado, não é defeito do código): faixa escura de 32 dp no topo das janelas de diálogo/folha e spinner de "Sorteando…" quase só um ponto nas capturas do Robolectric (primeiro quadro da animação). A parte de layout ("Sorteando…" com largura travada e texto centralizado) está correta.
VERIFIED HOW: rendered preview (abri 28 capturas Roborazzi da worktree: botões, campos, chips, progresso, app bar, item de lista, snackbar, banner, estado vazio, nota de privacidade, diálogo, diálogo destrutivo, folha, foco; claro, escuro e 2x/320 dp) + code inspection (`Chips.kt`, `AmigoTextField.kt`, `AmigoSnackbar.kt`, `AmigoButton.kt`, `AmigoMotion.kt`, `AmigoLayout.kt`, `*Defaults.kt`) + cálculo de contraste com `tokens.json`. Não rodei o app em aparelho: foco por D-pad real, TalkBack e o brilho em tempo real ficam para o QA/TASK-013.
REVIEWED: fbb1f98
NOTES:
- Excelente: a tradução dos tokens (nenhum literal de cor fora de `Paleta.kt`/`Cores.kt`, medidas dos componentes em `*Defaults`), o tratamento de 200 % (empilhar ação lateral em vez de cortar) e o catálogo de capturas por componente nos quatro modos.
- Lacuna de spec para o tech-lead (`## Follow-ups`): o DS §5.1 diz "Revelou: `check` (preenchido)", sem dizer se é o glifo `check` solto ou `check_circle`; os dois aparecem no DS (§5.2 item usa `check_circle` como líder, o chip usa `check`). Vale uma frase deixando claro que o chip usa o `check` simples, para o líder e o chip não repetirem o mesmo ícone no mesmo item.
- Lacuna: o DS §5.2 EmptyState pede "ancorado a 40 % da altura livre"; isso é composição de tela, não do componente (as galerias mostram o componente centrado). Quem aplica é a TASK-013/014.
- Os dois MINOR acima podem ir num follow-up ou junto da TASK-013; não bloqueiam.
