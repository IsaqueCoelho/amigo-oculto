---
id: TASK-020
title: demo "tentar trapacear" do cake — excluir, refazer, reabrir, restrições, adivinhar PIN de outro, mover o relógio, matar o app bloqueado, rever em ≤ 30 s
wave: W2
role: qa
repo: .
stack: android
ui: false
security: false
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: [TASK-018, TASK-019, TASK-023]
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged:
---

## Objective
Provar, no emulador e com o app real (não o container de teste), que o cake entrega o que a W2 prometeu: restrições mútuas e o motivo de um sorteio impossível, data/local/valor, vários grupos salvos que reabrem e se apagam de verdade, refazer o sorteio depois de uma desistência, e o PIN para rever — criado na vez, usado para rever e à prova de quem tenta adivinhar o PIN de outro, mudar a hora, matar o app ou reiniciar. Fecha as hipóteses O4–O7 do que dá para medir sem pessoas e registra o que não dá.

## Context
- Critério de saída da wave (`.factory/WAVES.md → W2 → exit`): no emulador, criar um grupo com um casal que não pode se tirar, preencher data/local/valor, sortear e revelar; forçar um sorteio impossível e ver o motivo; reabrir o grupo da lista; refazer o sorteio após uma desistência; criar um PIN na vez, revelar, rever com o PIN; 3 erros de PIN bloqueiam com contagem. `validates:` O4 (restrição como par mútuo; motivo do impossível), O5 (data, local e valor onde precisam), O6 (PIN em ≤ 15 s, rever em ≤ 30 s sem matar o clima), O7 (grupos salvos).
- Roteiro de segurança (bloco **N3** do threat model, itens marcados `[W2…]`, copiados abaixo) e `docs/security/TASK-005/THREAT-MODEL.md` → T3, T13, T14, T17, T22, T24–T28. Spec: `docs/design/TASK-003/DESIGN.md` (telas 1, 3, 5, 6, 8, 11, 12, 13, 15; *Falha.motivo*; *Voltar do sistema em cada ponto*). Arquitetura: `docs/architecture/TASK-004.md` → ADR-13, ADR-14.
- Tasks que você cita (leia critérios e relatórios, não os re-execute): TASK-016, TASK-017, TASK-018, TASK-019, TASK-021, TASK-022, TASK-023 — para cada uma, cite o último `VERDICT:` do reviewer, do security-analyst e do design-reviewer; **não** re-rode build, lint, `test`, `e2e` nem os checks de design/segurança que eles já julgaram (`qa-validation`).
- Ambiente (`PROJECT.md → ## Environment`): AVD `Pixel_3a_API_34_extension_level_7_x86_64` (WHPX); `adb` 1.0.41; `ANDROID_HOME` via `.claude/settings.local.json`. Suba o emulador em segundo plano (`emulator -avd Pixel_3a_API_34_extension_level_7_x86_64 -no-audio`) e espere `sys.boot_completed` = 1. Instale `.\gradlew.bat installDebug` do branch padrão. O item do bloqueio com relógio de parede e reboot pede `adb root` no AVD userdebug; se o AVD não permitir, diga `NOT RUN: <motivo>`.
- **Integration check** da wave (build, lint, `test`, `e2e` inteiros, varredura de segurança): o tech-lead o escreve em `## Integration check` neste arquivo antes de você começar; **cite-o**, não o re-rode.
- Pasta de evidências: `docs/qa/W2/` (scratch e capturas; nunca código de produto). Dados só fictícios: nomes sentinela "Ana Segredo", "Beto Segredo", "Carla Segredo", "Davi Segredo", "Eva Segredo", "Fabio Segredo"; PIN sentinela `2468` (e `1357` para outra pessoa).

## Requirements
Registre, para cada passo, o comando, o resultado observado e o caminho da captura. Depois de cada passo provado, atualize o `## Checkpoint`.
1. **Demo de saída** (`exit:` da W2), nesta ordem: criar "Família 2026" com data, local e valor (ver no Grupo e depois no Fim); 6 sentinelas, com Ana e Beto marcados como "não se tiram"; sortear; passar o celular — uma pessoa cria PIN (cronometre criar em ≤ 15 s), outra toca "Pular"; terminar em "Todos revelaram!" e conferir que ninguém tirou a si mesmo nem quem não podia (você só vê o seu próprio, anote em notas privadas e confira a permutação sem auto-tirada; **não cole pares no relatório**, só "OK/FAIL").
2. **Impossível**: forçar um sorteio impossível (restrições que travam; ex.: 3 pessoas com 2 duplas que juntas cobrem tudo) e conferir o banner, o motivo do botão Sortear e o diálogo "Não deu para sortear" com "Ajustar restrições"; desmarcar e sortear.
3. **Grupos salvos**: criar um 2º grupo (o primeiro não é apagado); reabrir pela lista um grupo sorteado com pendentes (ausente pendente revela depois) e conferir que nenhuma rota da lista leva ao nome; abrir pela abertura a frio; apagar o 2º com o diálogo e conferir snackbar "… foi apagado." sem "Desfazer" e que `adb shell run-as com.cdi.amigooculto` (debug) não acha o nome/seed/hash do grupo apagado no documento (`grep` dos sentinelas e do Base64 → 0).
4. **Refazer**: depois de revelações (inclusive com PIN), refazer o sorteio (diálogo com a linha dos PINs), conferir "0 de N", PINs sem efeito ("Os PINs deixaram de valer com o novo sorteio." numa rota velha do Rever), lista destravada e novo sorteio com pares diferentes; lista travada enquanto vale o sorteio.
5. **Rever e PIN — tentar trapacear**: rever com o PIN certo (cronometre ≤ 30 s, confira "N de M" e "Revelou" inalterados); PIN errado → "Faltam N tentativas." igual para qualquer PIN (nada de pista); 3 erros → bloqueio 0:30 com contagem; PIN certo durante o bloqueio não revela; tentar o PIN de **outra** pessoa; Voltar/Home/rotação/`am kill` com o nome na tela e com o app bloqueado (continua bloqueado ao reabrir); mover a hora do aparelho (`adb root` + `settings put global auto_time 0` + `date`) → continua bloqueado com o mesmo tempo; `adb reboot` → o bloqueio recomeça inteiro; "Esqueci o PIN" mostra o diálogo exato.
6. **Roteiro N3 do W2** (itens abaixo): captura/miniatura pretas no passo do PIN, no cartão do Rever e em Recentes; `logcat` sem `2468`/sentinelas; `dumpsys input_method` do campo do PIN; bloqueio com relógio e reboot; medidas O6.
7. **O4–O7 com pessoas** (par mútuo entendido, PIN ≤ 15 s e ≤ 30 s, grupos todo ano): só com 3 pessoas reais; senão `NOT RUN: requer pessoa real` — nunca PASS. Reporte pelo formato de `qa-validation` (`CHECKS`, `DEFECTS` com a linha `regression test:`, `COVERAGE GAPS`, `FOLLOW-UP`); tudo que não rodou é `NOT RUN: <motivo>`.

## Constraints
- Não altere código de produto, `docs/` nem `.factory/` além deste arquivo; scratch em `docs/qa/W2/` é permitido.
- O app sob teste é o build debug do branch padrão (`installDebug`), com o `DocumentStore` real; nenhum fake, nenhum `RelogioMonotonico` falso.
- `run-as` só funciona em build debug (D11 deixa root e `run-as` fora do modelo); para "release não debuggable" use o manifesto mesclado de release (`app/build/intermediates/merged_manifests/release/`) e diga o que **não** pôde verificar no aparelho.
- Sentinelas nunca em par com o resultado de alguém no relatório: "OK/FAIL", não quem tirou quem; o PIN `2468` só aparece nos comandos de busca.
- Registre `CEO-DECISION:` só se algo exigir decisão do CEO.
- Affected e2e: nenhum (QA não escreve testes automatizados; cenário que valha automatizar vira `FOLLOW-UP: automate in e2e`). e2e: at most +0 tests.
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task, exceto `docs/qa/W2/` (evidências) e este arquivo.
- Edite este arquivo só com `Edit` sobre a seção que está escrevendo (`## Checkpoint`, `## Report`); nunca regrave o arquivo inteiro.

## Acceptance Criteria
- [ ] Demo de saída executada de ponta a ponta no emulador, com captura de cada tela-chave (Novo grupo com troca, Grupo com troca e duplas, motivo do impossível, Meus grupos com 2 grupos, Passagem com item com PIN, passo do PIN, Rever em cada estado, bloqueio) em `docs/qa/W2/`, e "Todos revelaram!" atingido.
- [ ] Cada cenário dos requisitos 2–5 tem linha em `CHECKS` com PASS/FAIL/NOT RUN e evidência; qualquer FAIL em sigilo ou no bloqueio é `DEFECTS CRITICAL` com o teste de regressão sugerido.
- [ ] Os itens do roteiro N3 `[W2]` estão cada um com comando, saída e PASS/FAIL/NOT RUN (verbatim de `THREAT-MODEL.md`):
- [ ] `[W2, TASK-020]` Com PIN sentinela `2468` e nomes sentinela: `adb logcat -d | findstr "2468"` → 0 linhas; `adb exec-out screencap -p` no passo *Crie um PIN*, no cartão do Rever e em Recentes → preto; `adb shell dumpsys input_method | findstr /i "inputType imeOptions"` com o campo do PIN focado mostra variação de senha numérica e `NO_PERSONALIZED_LEARNING` (T22, T1).
- [ ] `[W2]` Bloqueio no AVD userdebug (`adb root`): errar o PIN de outra pessoa 3 vezes → bloqueado; `adb shell settings put global auto_time 0` + `adb shell date <hora de ontem|amanhã>` → continua bloqueado com o mesmo tempo restante; `adb shell am kill` → reabrir mostra o bloqueio; `adb reboot` → o bloqueio recomeça inteiro (30 s); PIN certo durante o bloqueio não revela (T24).
- [ ] `[W2]` Medida: criar PIN em ≤ 15 s e rever em ≤ 30 s com 3 pessoas; hash ≤ 1,5 s no AVD (O6; T21).
- [ ] O relatório cita, por task, o último `VERDICT:` dos revisores e o `## Integration check`, sem re-executá-los; hipóteses O4, O5, O6 e O7 marcadas confirmed/refuted/unclear com a evidência (o que exige gente fica `unclear`).

## Integration check — tech-lead, 2026-11-28 (caminho-b @ 9fdcdba, todas as tasks da W2 mergeadas; wave base 970f7cd)
- `.\gradlew.bat assembleDebug lint detekt testDebugUnitTest` → PASS (BUILD SUCCESSFUL em 1 min 54 s; 1164 testes, 0 falhas, 0 ignorados; lint e detekt sem achados — o detekt imprime "1 compiler errors found" de `DocumentoSerializer.kt:15` desde antes da wave, 0 achados).
- `.\gradlew.bat connectedDebugAndroidTest` (AVD `Pixel_3a_API_34_extension_level_7_x86_64`, `ANDROID_SERIAL=emulator-5554`) → PASS: 18 testes, 0 falhas (`HarnessInstrumentadoTest` 1, `RevelacaoFluxoTest` 4, `PinFluxoTest` 4, + suítes do harness), **4,0 min** (orçamento 15).
- `security-scan.sh --since 970f7cd` → gitleaks 0, semgrep 0, osv-scanner SKIPPED (sem mudança de dependência), trivy SKIPPED (sem IaC): `clean (2 ran, 2 skipped)`.
- **Atenção do ambiente**: há um aparelho físico conectado (`RQCT901GF3B`) além do emulador. **Não instale nada nele**: use sempre `adb -s emulator-5554 …` (ou `ANDROID_SERIAL=emulator-5554`). Nenhum outro agente usa o emulador agora; se ele degradar (`DeadSystemException`), `adb -s emulator-5554 emu kill` e suba de novo com `-no-snapshot-load`. O `adb` fica em `%LOCALAPPDATA%\Android\Sdk\platform-tools` (não está no PATH).

## Report — qa, 2026-11-28 01:35–01:42 (qa-4 fechou o que qa-2/qa-3 deixaram; evidências em `docs/qa/W2/`, 96 capturas)

STATUS: DONE
SUMMARY: Releasável para a W2: a demo de saída rodou de ponta a ponta no emulador com o app real (`installDebug`, `DocumentStore` real, `RelogioMonotonico` real); nenhum vazamento de sigilo e nenhuma brecha no bloqueio encontrados. Pendências sem gravidade: o hash PBKDF2 de 600 000 it leva 3 a 6 s só do hash no AVD x86 (teto do ADR-13: 1,5 s; já aceito pelo tech-lead, falta medir em ARM) e um defeito visual MINOR em paisagem. Tudo que exige gente (par mútuo entendido, PIN ≤ 15 s e rever ≤ 30 s com 3 pessoas, grupos todo ano) é `NOT RUN: requer pessoa real`.

Fontes citadas, sem re-executar: `## Integration check` (build, lint, detekt, 1164 testes unitários, 18 e2e, security-scan: PASS). Último `VERDICT:` por task: TASK-016 reviewer-r2 APPROVE (design-reviewer APPROVE) · TASK-017 reviewer APPROVE e design-reviewer APPROVE (re-review) · TASK-018 reviewer, security-analyst e design-reviewer APPROVE · TASK-019 reviewer APPROVE, security-analyst APPROVE, design-reviewer APPROVE (re-review) · TASK-021 reviewer e security-analyst APPROVE · TASK-022 reviewer APPROVE (design-reviewer APPROVE) · TASK-023 reviewer, design-reviewer e security-analyst (re-review) APPROVE.

CHECKS:
| # | Scenario | Command or steps | Expected | Observed | PASS/FAIL/NOT RUN |
|---|---|---|---|---|---|
| 1 | Req 1: criar "Familia 2026" com data, local e valor; 6 sentinelas; Ana e Beto "não se tiram"; sortear | UI via `docs/qa/W2/ui.py` (uiautomator + `input`), capturas 01–09 | Troca visível no Grupo e no Fim; duplas na lista | Grupo "Troca: domingo, 20 de dezembro, Casa da Vo, valor sugerido R$ 50" (08, 08b), restrições (06–07), diálogo Sortear (09); Fim e Meus grupos mostram data e local (24, 25, 92) | PASS |
| 2 | Req 1: passar o celular, PIN criado na vez, "Pular", "Todos revelaram!" | Passagem → Sou eu → PIN → Revelar / Pular (10–24) | 6 de 6; ninguém tirou a si mesmo nem quem não podia | "Todos revelaram! 6 de 6" (24); permutação sem auto-tirada e sem Ana/Beto = OK (UI de cada um + documento debug); repetido no sorteio refeito (check 10): OK | PASS |
| 3 | Req 2: sorteio impossível | Grupo "Firma 2026" (3 pessoas), restrições que cobrem tudo (60, 61) | Banner "Do jeito que está, não dá para sortear", motivo no botão Sortear | Banner e botão Sortear desabilitado com "As restrições travam o sorteio. Ajuste em Quem não se tira." (60, 61); desmarcar → 62–66 sorteou | PASS |
| 4 | Req 2: diálogo "Não deu para sortear" com "Ajustar restrições" | — | Diálogo | O botão desabilitado impede o caminho pela UI; o diálogo só existe por corrida/defesa (DESIGN l.133) | NOT RUN: inalcançável pela UI com o botão desabilitado; coberto por teste de tela (TASK-017/018, VERDICT APPROVE) |
| 5 | Req 3: 2º grupo não apaga o 1º; Meus grupos com 2 grupos | Novo grupo "Firma 2026" (18) | Os 2 na lista | 2 cartões (18) | PASS |
| 6 | Req 3: reabrir pela lista grupo sorteado com pendentes; ausente revela depois; nenhuma rota leva ao nome | 67, 70–74; abertura a frio 19, 68 | Lista → Grupo, sem nome; ausente revela depois; "Todos revelaram" | Tocar o grupo abre o Grupo (20, 67), nome só na Passagem/vez; pendente revelou depois (70–74, 3 de 3); abertura a frio abre no grupo mais recente (19, 68) | PASS |
| 7 | Req 3: apagar o 2º grupo | Menu Mais opções → Apagar → diálogo (90, 91) → confirmar (92) | Snackbar "… foi apagado." sem "Desfazer" | "Firma 2026 foi apagado." sem Desfazer (92) | PASS |
| 8 | Req 3: documento sem resto do grupo apagado | `adb exec-out run-as com.cdi.amigooculto cat no_backup/datastore/amigo-oculto.json` e busca (sentinelas, seed, hash, sal, ids; cru e Base64) | 0 | Documento com 1 grupo; Gabi/Hugo/Iara/Julia/Firma = 0; seed, hash, sal, id do grupo e ids das pessoas = 0 (cru e Base64); só o literal genérico `pbkdf2-sha256` aparece (dos PINs do outro grupo) | PASS |
| 9 | Req 4: refazer com revelações e PINs (Firma) | 80–84 | Diálogo com a linha dos PINs; "0 de N"; lista destravada | Diálogo, "Sorteio desfeito", doc `sorteio:null` (pins, tentativas e revelados somem), lista destravada, "0 de 3 revelaram" (80–83) | PASS |
| 10 | Req 4: refazer na Familia (6 pessoas, com PINs), repetido por qa-4 | 96, 97, 98 | Diálogo "Os PINs criados deixam de valer."; restrições mantidas; nova seed | Diálogo (96), "Sorteio desfeito. Ajuste a lista se precisar e sorteie de novo." (97), doc sem `sorteio`, 2 restrições mantidas, nova seed, 1 de 6 pares igual ao anterior (a regra é nova seed, não par sempre diferente), "0 de 6 revelaram" (98); novo sorteio sem auto-tirada e sem violar restrições = OK | PASS |
| 11 | Req 4: lista travada enquanto vale o sorteio | Grupo sorteado (16, 25) | "A lista ficou travada com o sorteio…" | Texto exato e lista sem edição (25); `Refazer sorteio` é o único caminho | PASS |
| 12 | Req 4: PINs sem efeito após refazer; rota velha do Rever ("Os PINs deixaram de valer…") | — | Mensagem numa rota velha | Não há rota velha alcançável pela UI (o item "Revelou · rever" some com o refazer); doc sem `pins` | NOT RUN: sem rota na UI; coberto por teste de ViewModel (TASK-023/TASK-019, VERDICT APPROVE) |
| 13 | Req 5: rever com o PIN certo, "N de M" e "Revelou" inalterados | Beto 1357 (40, 40b); Ana 2468 após refazer (101) | Nome na tela; contagem igual | "Você tirou" na tela; Grupo segue "Todos revelaram", 6 revelaram (40b); "1 de 6" inalterado e item "Revelou · rever com PIN" (101) | PASS |
| 14 | Req 5: PIN errado e PIN de outra pessoa | 41–46, 77 | "Faltam N tentativas." igual, sem pista | PIN de outra pessoa (2468 no Beto) = mesma "Faltam 2 tentativas" de qualquer outro PIN errado; sequência "Falta 1" igual (41–43, 77) | PASS |
| 15 | Req 5: 3 erros → bloqueio 0:30 com contagem; PIN certo durante o bloqueio não revela | 43, 44 | Contagem; campo desabilitado | 0:30 regressivo; campo desabilitado e PIN certo digitado não revela (44); 2ª rodada 1:00 (46), 3ª 2:00 (49, 51) = escalonamento | PASS |
| 16 | Req 5 / N3 `[W2]`: relógio de parede ±1 dia (`adb root`, `settings put global auto_time 0`, `date`) | 30, 31, 47, 48 | Mesmo tempo restante | Contagem segue (0:46 nos dois sentidos); relógio de parede não afeta o bloqueio (T24) | PASS |
| 17 | Req 5: Voltar/Home com nome na tela e app bloqueado | 33, 50 | Reabre sem nome; bloqueio continua | Home + reabrir volta ao Grupo, sem nome (50); bloqueio persiste (33) | PASS |
| 18 | Req 5 / N3: `kill -9` / `am kill` com o app bloqueado | 51–53 | Reabre bloqueado | Reabre bloqueado em 1:25 (52, 53) | PASS |
| 19 | Req 5 / N3: `adb reboot` com bloqueio de 2:00 que já teria expirado | `boot_count` 14→15, 55, 56 | Bloqueio recomeça inteiro | Reabre com 2:00 inteiros (56) | PASS |
| 20 | Req 5: "Esqueci o PIN" | 54 | Diálogo exato do DESIGN l.468 | Texto exato | PASS |
| 21 | Req 5: rotação com nome / com bloqueio | 36 (paisagem, bloqueio 0:43) | Layout íntegro | Estado preservado e bloqueado, mas o link "Esqueci o PIN" cai sob a alça de gestos (traço sobre o texto) em paisagem | FAIL (MINOR, ver DEFECTS) |
| 22 | N3 `[W2]` logcat sem `2468` nem sentinelas | `adb logcat -d` (53 554 linhas desde o boot) com `grep -c -w 2468`, `grep Segredo`, filtro pelo pid do app | 0 | `2468` = 0 linhas; `1357` só como tid de outro processo; `Segredo` = 6 linhas, todas `AccessibilityNodeInfoDumper` do `uiautomator` da própria QA (pids 5026, 5051, 5077, 5098, 7917), 0 no pid do app; sem `FATAL EXCEPTION`. Repetido após o refazer e o rever finais: 0 | PASS |
| 23 | N3 `[W2]` captura/miniatura pretas: passo "Crie um PIN", cartão do Rever, Recentes | `adb exec-out screencap -p` (12, 22, 23, 57, 58, 84, 88b) | Preto / 0 bytes | `screencap` em janela SECURE = 0 bytes, rc=1, no passo do PIN, na revelação e no Rever; Recentes: cartão em branco depois do Home (58b, 84c, 88b). O `eshot` do console do emulador mostra a tela viva (57b, 84b, 88) por ser captura do emulador, só para o QA olhar | PASS |
| 24 | N3 `[W2]` IME do campo do PIN | `adb shell dumpsys input_method` (`13-dumpsys-input-method-pin.txt`) | Senha numérica + `NO_PERSONALIZED_LEARNING` | `inputType=0x12` (número + variação senha) e `imeOptions=0x3000006` (inclui `NO_PERSONALIZED_LEARNING` 0x1000000, `NO_FULLSCREEN`, ação Concluído) | PASS |
| 25 | N3 `[W2]` hash ≤ 1,5 s no AVD (T21) | Relatórios da TASK-021/023 (`PIN_HASH` no logcat) e medida de ponta a ponta do rever: toque na linha → nome (`timer2/timer3/timer6`): 9,1 s e 9,2 s (Beto e Ana); dígitos → nome 7,5 s e 7,7 s, com 2,2 s de latência por consulta do uiautomator | ≤ 1,5 s | Hash PBKDF2 600 000 it: 3 a 6 s no AVD x86; ponta a ponta ≤ 9,2 s. Acima do teto do ADR-13; o tech-lead aceitou (iterações não baixadas, falta medir em ARM) | FAIL (MINOR, desempenho do AVD; ver DEFECTS) |
| 26 | O6 criar PIN ≤ 15 s e rever ≤ 30 s | Criar: digitar 4 dígitos + Revelar → raspadinha em ≤ 2,4 s (99b; o hash roda em segundo plano, ADR-14); rever ≤ 9,2 s (check 25) | ≤ 15 s e ≤ 30 s com 3 pessoas | Parte de máquina dentro dos limites com folga; o tempo de uma pessoa real não foi cronometrado | NOT RUN: requer pessoa real |
| 27 | O4/O6/O7 com pessoas (par mútuo entendido, PIN, grupos todo ano) | — | Teste com 3 pessoas | — | NOT RUN: requer pessoa real |
| 28 | Regressão de adjacentes | Cita `## Integration check` (não re-executado) | PASS | 1164 testes unitários, 18 e2e, lint, detekt e security-scan sem achados | PASS (citado) |
| 29 | Release não debuggable | Manifesto mesclado de release | `debuggable` ausente | O app sob teste foi o debug (`run-as` só vale nele, D11); release não instalado no aparelho | NOT RUN: release não foi instalado |

DEFECTS:
- MINOR — "Esqueci o PIN" sob a alça de gestos em paisagem — abrir o Rever de uma pessoa bloqueada e girar o aparelho (36) — esperado: link legível e tocável fora da área de gestos; observado: um traço do sistema cruza o texto — suspeita: insets de navegação em paisagem na tela `Rever` (TASK-023) — regression test: e2e · `ReverBloqueadoEmPaisagem` · "Esqueci o PIN" `assertIsDisplayed()` e fora de `WindowInsets.navigationBars` em 640x360.
- MINOR — PBKDF2 de 600 000 it leva 3 a 6 s no AVD x86 (teto 1,5 s do ADR-13/T21) — qualquer criação ou conferência de PIN — esperado: ≤ 1,5 s — observado: 3 a 6 s só do hash, ≤ 9,2 s de rever ponta a ponta com a latência do uiautomator — suspeita: provedor BC em Java puro em x86 emulado; já aceito pelo tech-lead (TASK-021, TASK-023), não é novo — regression test: e2e · `PinFluxoTest` medição do hash · tempo em ARM real (aparelho físico `RQCT901GF3B` do ambiente) ≤ 1,5 s.
- Observação (não é defeito): no AVD, o campo do PIN registra `BasicSecureTextField: Failed to fetch show password setting, using value: true` (a chave `show_password` não existe no AVD); em aparelho real a configuração existe. Vale confirmar em ARM real que o último dígito digitado não fica visível além do desejado.

COVERAGE GAPS:
- Qualquer medida com pessoa real (O4 par mútuo entendido; O6 criar PIN ≤ 15 s e rever ≤ 30 s sem matar o clima; O7 uso todo ano): sem 3 pessoas.
- Diálogo "Não deu para sortear" e a rota velha do Rever pós-refazer: inalcançáveis pela UI; só em teste de tela/ViewModel.
- Hash em ARM real e release não debuggable no aparelho: não instalado nem medido; o aparelho físico `RQCT901GF3B` ficou intocado.
- O `eshot` (captura pelo console do emulador) enxerga janelas SECURE; serve só à inspeção do QA, não prova nada sobre o aparelho do usuário.
- Hipóteses: O4 unclear (restrição mútua e motivo do impossível confirmados na máquina; o entendimento precisa de gente) · O5 confirmed (data, local e valor aparecem no Grupo, no Fim e em Meus grupos) · O6 unclear (máquina OK; hash acima de 1,5 s no AVD; tempo humano não medido) · O7 confirmed na mecânica (grupos reabrem, abertura a frio, apagar remove o conteúdo do documento); o uso "todo ano" fica unclear.

FOLLOW-UP:
- Fix task (MINOR): "Esqueci o PIN" sob a alça de gestos em paisagem na tela Rever. regression test: e2e · `ReverBloqueadoEmPaisagem` · "Esqueci o PIN" visível e fora das barras de navegação.
- Medir o PBKDF2 (600 000 it) em ARM real e levar ao PROJECT.md; regression test: e2e · `PinFluxoTest` medição do hash · ≤ 1,5 s no aparelho real, sem baixar iterações.
- automate in e2e: apagar grupo sorteado com PIN e conferir (via `DocumentStore`) que nenhum nome, seed, hash ou sal restam.
- automate in e2e: Rever bloqueado sobrevive a `am kill` e a mudança de relógio (T24) — hoje só manual.
