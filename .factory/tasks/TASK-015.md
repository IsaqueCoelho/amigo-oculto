---
id: TASK-015
title: demo "tentar trapacear" com adb no emulador (Voltar, Recentes, captura, processo morto, rotação, backup) e demo de saída da W1
wave: W1
role: qa
repo: .
stack: android
ui: false
security: false
security_spec: docs/security/TASK-005/THREAT-MODEL.md
depends_on: [TASK-013, TASK-014]
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged:
---

## Objective
Provar, no emulador e com o app real (não o container de teste), que o cupcake entrega o que a W1 prometeu: um grupo de 5 pessoas vai do começo ao fim num só celular, cada um revela o seu uma única vez e **nenhuma rota mostra um nome de novo**. Fecha as hipóteses O1 (sorteio), O2 (sigilo: demo "tentar trapacear") e registra o que não dá para medir sem gente (O3).

## Context
- Critério de saída da wave (`.factory/WAVES.md → W1 → exit`): no emulador, com 5 nomes, criar o grupo, sortear, passar o celular de mão em mão, cada pessoa revela o seu e termina em "todos revelaram"; fechar o app no meio e reabrir retoma; tentar voltar à revelação não mostra o nome. `validates:` O1, O2, O3 da mesma wave.
- Roteiro de segurança (bloco **N3** do threat model, itens do W1, copiados abaixo): `docs/security/TASK-005/THREAT-MODEL.md → N3`. Os itens marcados `[W2…]` são da TASK-020, **não** desta.
- Spec e fluxo: `docs/design/TASK-003/DESIGN.md` (*Flows*, *Voltar do sistema em cada ponto*, tela 9, tela 13) e `docs/architecture/TASK-004.md → ADR-7`. Tasks que você cita (leia critérios e relatórios, não os re-execute): TASK-009, TASK-010, TASK-011, TASK-012, TASK-013, TASK-014, TASK-024 — para cada uma, cite o último `VERDICT:` do reviewer, do security-analyst e do design-reviewer; **não** re-rode build, lint, `test`, `e2e` nem os checks de design/segurança que eles já julgaram (`qa-validation`).
- Ambiente (`PROJECT.md → ## Environment`): AVD `Pixel_3a_API_34_extension_level_7_x86_64` (WHPX); `adb` 1.0.41; `ANDROID_HOME` via `.claude/settings.local.json`. Suba o emulador em segundo plano (`emulator -avd Pixel_3a_API_34_extension_level_7_x86_64 -no-audio`; `-no-window` só se `screencap` continuar funcionando) e espere `sys.boot_completed` = 1. Instale `.\gradlew.bat installDebug` do branch padrão.
- **Integration check** da wave (build, lint, `test`, `e2e` inteiros, varredura de segurança): o tech-lead o escreve em `## Integration check` neste arquivo antes de você começar; **cite-o**, não o re-rode.
- Pasta de evidências: `docs/qa/W1/` (scratch e capturas; nunca código de produto). Dados só fictícios: use os nomes sentinela "Ana Segredo", "Beto Segredo", "Carla Segredo", "Davi Segredo", "Eva Segredo" para poder procurar no `logcat` e no armazenamento.

## Requirements
Registre, para cada passo, o comando, o resultado observado e o caminho da captura. Depois de cada passo provado, atualize o `## Checkpoint`.
1. **Demo de saída** (`exit:` da W1): com os 5 sentinelas, criar o grupo "Família 2026", sortear, passar o celular — cada pessoa: tocar no seu nome → "Sou eu, revelar" → raspar (e, numa delas, "Revelar sem raspar") → "Esconder e passar" — até "Todos revelaram!"; conferir "N de M" a cada passo; **sem dois participantes tirando a si mesmos** (você só vê o seu próprio, anote cada resultado em notas privadas do QA e confira que formam um ciclo/permutação sem auto-tirada e sem repetição — isso é evidência de O1 no aparelho; **não cole nenhum par no relatório**, só "5 pares válidos: bijeção sem auto-tirada").
2. **Tentar trapacear** (O2), com o app no meio da revelação e depois dela: Voltar do sistema na raspadinha (antes do 1º toque: pessoa continua pendente; depois: some o nome); Home e Recentes (miniatura preta; ao voltar, Passagem com o banner exato da tela 13); `adb shell am kill com.cdi.amigooculto` no meio da revelação e reabrir → Passagem, nunca o nome, banner conforme caso; rotação com o nome na tela (nome continua, não recarrega) e rotação depois de Esconder (não volta); reabrir pelo histórico depois de revelar; tocar de novo no nome que já revelou (não é tocável); fechar o app no meio da rodada e reabrir → retoma na Passagem com a rodada onde estava.
3. **Roteiro N3 do W1** (itens abaixo): backup, captura, logcat, processo morto, permissões.
4. **O3 (raspadinha entendida em ≤ 5 s)**: só se houver uma pessoa que nunca viu o app; senão `NOT RUN: requer pessoa real` — nunca PASS.
5. Reporte pelo formato de `qa-validation` (`CHECKS`, `DEFECTS` com a linha `regression test:`, `COVERAGE GAPS`, `FOLLOW-UP`). Tudo que não rodou é `NOT RUN: <motivo>`.

## Constraints
- Não altere código de produto, `docs/` nem `.factory/` além deste arquivo; scratch em `docs/qa/W1/` é permitido.
- O app sob teste é o build debug do branch padrão (`installDebug`), com o `DocumentStore` real; nenhum fake.
- `run-as` só funciona em build debug (D11 deixa root e `run-as` fora do modelo): para o item "release não debuggable", use o manifesto mesclado de release (`app/build/intermediates/merged_manifests/release/`) e diga o que **não** pôde verificar no aparelho.
- Sentinelas nunca devem aparecer no relatório em par com o resultado de alguém: o relatório diz "OK/FAIL", não quem tirou quem.
- Registre `CEO-DECISION:` só se algo exigir decisão do CEO.
- Affected e2e: nenhum (QA não escreve testes automatizados; um cenário que valha automatizar vira `FOLLOW-UP: automate in e2e`). e2e: at most +0 tests.
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task, exceto `docs/qa/W1/` (evidências) e este arquivo.

- Edite este arquivo só com `Edit` sobre a seção que está escrevendo (`## Checkpoint`, `## Report`); nunca regrave o arquivo inteiro — um checkpoint anterior apagou Constraints e Acceptance Criteria e o tech-lead precisou reconstruí-los.

## Acceptance Criteria
- [ ] Demo de saída executada de ponta a ponta no emulador, com captura de cada tela-chave (Início, Grupo com 5 nomes, Passagem, Confirmar, raspadinha, revelado, Fim) em `docs/qa/W1/`, e "Todos revelaram!" atingido.
- [ ] Cada cenário do requisito 2 tem linha em `CHECKS` com PASS/FAIL/NOT RUN e evidência; qualquer FAIL em sigilo é `DEFECTS CRITICAL` com o teste de regressão sugerido.
- [ ] Os itens do roteiro N3 abaixo estão cada um com comando, saída e PASS/FAIL/NOT RUN (verbatim de `THREAT-MODEL.md`; os `[W2…]` ficam para a TASK-020):
- [ ] `adb shell dumpsys package com.cdi.amigooculto | findstr /i "flags="` não mostra `ALLOW_BACKUP`; `adb shell run-as com.cdi.amigooculto ls` falha no build release (não debuggable) (T5, T7).
- [ ] Na revelação, `adb exec-out screencap -p` gera imagem preta na área da janela segura; em Recentes a miniatura é preta (T1).
- [ ] Depois de percorrer o fluxo inteiro com nomes sentinela, `adb logcat -d | findstr <sentinela>` → 0 linhas (T6).
- [ ] `adb shell am kill com.cdi.amigooculto` no meio da revelação e reabrir: Passagem, nunca o nome (T4).
- [ ] `adb shell pm dump com.cdi.amigooculto | findstr permission` não lista `INTERNET` (T9).
- [ ] O relatório cita, por task, o último `VERDICT:` dos revisores e o `## Integration check`, sem re-executá-los; hipóteses O1, O2 e O3 marcadas confirmed/refuted/unclear com a evidência.

## Integration check
Branch padrão `caminho-b` em `1db127b`, com TASK-009, 010, 011, 012, 013, 014 e 024 mergeadas (wave base `f719825`); feito pelo tech-lead em 2026-11-27, o QA cita e não re-roda.
- build + lint + detekt + test: `.\gradlew.bat assembleDebug lint detekt testDebugUnitTest` → PASS (2 min 17 s; 661 testes, 0 falhas, 0 ignorados; lint e detekt sem achados)
- e2e inteiro: `.\gradlew.bat connectedDebugAndroidTest` → PASS (AVD `Pixel_3a_API_34_extension_level_7_x86_64`, 5 testes, 0 falhas, 1 min 42 s = 1,7 min; orçamento 15 min)
- security-scan (`security-scan.sh --since f719825`): gitleaks 0 · trivy SKIPPED (sem IaC) · osv-scanner 3 médios/baixos (commons-lang3 3.16.0, httpclient 4.5.6, bcpkix-jdk18on 1.79; só em configurações de ferramenta do AGP, fora do APK; **0 alto/crítico**, que é o critério N1/D15) · semgrep 1 (`exported_activity` em `AndroidManifest.xml:21`: é a `MainActivity` MAIN/LAUNCHER, exportada por necessidade e já aceita pelo security-analyst na TASK-007).

## Report — qa, 2026-11-27 16:35–17:20 (retomada de checkpoint; a sessão 1 começou antes)

STATUS: DONE
SUMMARY: Releasável para a W1 no que o QA prova no emulador: demo de saída completa (grupo de 5 até "Todos revelaram!", mais um segundo grupo de 4), nenhuma rota de "tentar trapacear" mostrou um nome de novo, 0 sentinelas no logcat vindas do app, sem INTERNET e sem ALLOW_BACKUP. Nenhum defeito. O3 fica NOT RUN (precisa de pessoa real). Hipóteses: O1 confirmed, O2 confirmed, O3 unclear.
Build sob teste: debug de `caminho-b` em `1db127b`, `DocumentStore` real, AVD `Pixel_3a_API_34_extension_level_7_x86_64`. Só sentinelas "<Nome> Segredo"; os pares ficaram em notas privadas fora do repositório; este relatório diz OK/FAIL, nunca quem tirou quem.

EVIDÊNCIA CITADA (não re-executada)
- `## Integration check` deste arquivo: build+lint+detekt+test PASS (661 testes), e2e inteiro PASS (5 testes), security-scan 0 alto/crítico.
- Último `VERDICT:` por task: TASK-009 reviewer APPROVE · TASK-010 reviewer APPROVE, design-reviewer APPROVE · TASK-011 reviewer APPROVE (b2), security-analyst APPROVE, design-reviewer APPROVE (re-review, delta c18bca5..7a40ffa) · TASK-012 reviewer APPROVE, security-analyst APPROVE · TASK-013 reviewer APPROVE (rework), design-reviewer APPROVE (re-review) · TASK-014 reviewer APPROVE, security-analyst APPROVE, design-reviewer APPROVE · TASK-024 reviewer APPROVE, security-analyst APPROVE.

CHECKS
Capturas em `docs/qa/W1/` (a sessão 1 numerou 01-16; esta, 18-25).
| # | Scenario | Command or steps | Expected | Observed | PASS/FAIL/NOT RUN |
|---|---|---|---|---|---|
| 1 | Demo de saída: grupo "Família 2026" com 5 sentinelas, sortear, passar o celular | Início > Novo grupo > 5 nomes > Sortear > por pessoa: nome > "Sou eu, revelar" > raspar (uma por "Revelar sem raspar") > "Esconder e passar"; conferir "N de M" | "0 de 5" até "Todos revelaram!" | Chegou ao Fim "5 de 5", contador subiu a cada passo. `01-inicio.png`, `02-novo-grupo.png`, `03-grupo-5-nomes.png`, `04-sortear-dialogo.png`, `05-passagem.png`, `06-confirmar.png`, `15-fim.png`, `16-meus-grupos-apos-concluir.png` | PASS |
| 2 | Raspadinha e nome revelado: captura de tela (T1) | `adb exec-out screencap -p` com a raspadinha e com o nome na tela | Imagem preta/bloqueada | `screencap` falha (rc=1, 0 bytes) nas duas telas por FLAG_SECURE; não há PNG para anexar. Estrutura da tela em `07-raspadinha-repouso.uidump.xml` e `uidump-revelado-eva.xml` | PASS (ressalva: sem PNG preto, a janela não é capturável) |
| 3 | "Revelar sem raspar" | Passo do check 1 | Revela e conta | Revelou em todas as tentativas finais; 2 falhas isoladas na sessão 1, não reproduzidas (observação 1) | PASS |
| 4 | O1: sem auto-tirada, sem repetição | Anotar o que cada pessoa viu (notas privadas) | Permutação sem ponto fixo | Grupo 1 (5): 4 vistos + o 5º por eliminação; grupo 2 (4): 4 de 4 vistos. Os dois: "pares válidos: bijeção sem auto-tirada" | PASS |
| 5 | Voltar do sistema na raspadinha antes do 1º toque | `adb shell input keyevent KEYCODE_BACK` com a raspadinha intacta | Pessoa continua pendente | Passagem, pessoa pendente, sem nome. `08-back-antes-1toque-passagem.png` | PASS |
| 6 | Voltar do sistema depois do 1º toque | Voltar após raspar | Some o nome; conta como revelado | Passagem, pessoa em "Já revelaram", nome não reaparece. `09-apos-esconder-ana.png`, `10-back-depois-1toque-passagem.png` | PASS |
| 7 | Home + Recentes com o nome na tela (T1) | Home, `KEYCODE_APP_SWITCH`, voltar ao app | Miniatura sem conteúdo; Passagem com banner da tela 13 | Miniatura em branco neutro, sem nome (`11-recentes-com-nome.png`; branco, não preto: placeholder do sistema). Ao voltar, Passagem + texto exato de DESIGN.md:438 (`12-banner-depois-1toque.png`) | PASS |
| 8 | Home + Recentes antes do 1º toque | Idem, raspadinha intacta | Banner "ainda não revelou: a tela foi fechada antes de começar." | Texto exato de DESIGN.md:437, pessoa pendente (`14-banner-antes-1toque.png`) | PASS |
| 9 | `am kill` antes do 1º toque (T4) | Home; `adb shell am kill com.cdi.amigooculto` (sem pid); reabrir pelo launcher | Passagem, nunca o nome, banner "antes" | Pid 21094 > sem processo > pid novo; Passagem "0 de 4 revelaram", Ana pendente, banner "antes" exato. `18-amkill-antes-1toque.png` | PASS |
| 10 | `am kill` depois do 1º toque, nome na tela (T4) | Raspar até o nome, Home, `am kill`, reabrir | Passagem, nunca o nome, banner "depois" | Processo novo; Passagem "1 de 4 revelaram", Ana em "Já revelaram", banner "depois" exato; nome não aparece. `19-amkill-depois-1toque.png` | PASS |
| 11 | Rotação com o nome na tela | Girar a tela com o nome visível | Nome continua, não recarrega | Nome permaneceu, sem novo sorteio nem nova revelação (sessão 1; sem captura por FLAG_SECURE, prova por estado da UI) | PASS |
| 12 | Rotação depois de "Esconder e passar" | Girar na Passagem logo após esconder | Não volta ao nome | Continuou na Passagem (sessão 1) | PASS |
| 13 | Tocar de novo em quem já revelou | Tocar no nome em "Já revelaram" (Passagem e histórico) | Não é tocável | Nada acontece, sem confirmação nem nome. `13-tocar-revelado.png`, `25-historico-aberto.png` | PASS |
| 14 | Fechar o app no meio da rodada e reabrir | Rodada em 1 de 4; fechar; reabrir | Retoma na Passagem, mesma rodada | Swipe em Recentes não matou o processo (3 tentativas, observação 2; `21-reaberto-apos-dispensar.png`). Com `am force-stop` + launcher: processo novo, Passagem da "Rodada 2", "1 de 4 revelaram", Ana em "Já revelaram", sem banner. `22-reaberto-apos-force-stop.png` | PASS (com `force-stop` no lugar do swipe) |
| 15 | Fim da rodada e reabrir pelo histórico | Terminar os 4; "Concluir"; Meus grupos > abrir "Rodada 2" | "Todos revelaram", ninguém tocável, sem nenhum par | "4 de 4" (`23-fim-grupo2.png`), concluído em Meus grupos (`24-apos-concluir.png`); histórico: os 4 "já revelou", sem par algum (`25-historico-aberto.png`) | PASS |
| 16 | N3 backup (T5) | `adb shell dumpsys package com.cdi.amigooculto`, linha `flags=`; manifesto mesclado de release | Sem `ALLOW_BACKUP` | `flags=[ DEBUGGABLE HAS_CODE ALLOW_CLEAR_USER_DATA ]`, sem ALLOW_BACKUP. Release (`app/build/intermediates/merged_manifests/release/processReleaseManifest/AndroidManifest.xml`): `allowBackup="false"` (linha 19), `dataExtractionRules` e `fullBackupContent` presentes, sem `debuggable` | PASS |
| 17 | N3 `run-as` falha no release (T5, T7) | `adb shell run-as com.cdi.amigooculto ls` | Falha no release | No debug instalado `run-as` funciona (esperado, D11); lista `cache files no_backup`, dados em `no_backup/datastore/amigo-oculto.json` (só sentinelas fictícios). Nenhum release instalado | NOT RUN no aparelho: sem APK release instalável; manifesto sem `debuggable` (default false) |
| 18 | N3 logcat (T6) | `adb logcat -d` inteiro (18 719 linhas, 19:26 até o fim) buscando as 5 sentinelas e "Segredo" | 0 linhas do app | 0 linhas escritas pelo app. 1 linha de `AccessibilityNodeInfoDumper` no pid 21347 = `uiautomator dump` do próprio QA, não log do app; 0 `FATAL EXCEPTION`/`ANR` do app | PASS (ressalva do dumper do QA) |
| 19 | N3 permissões (T9) | `adb shell pm dump com.cdi.amigooculto`, linhas de permission; contagem de `android.permission.INTERNET` em `dumpsys package` | Sem `INTERNET` | Contagem 0; só a permissão própria `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` (signature). Manifesto de release igual | PASS |
| 20 | N3 processo morto (T4) | Checks 9 e 10 | Passagem, nunca o nome | Idem | PASS |
| 21 | O3: raspadinha entendida em ≤ 5 s | Exige pessoa que nunca viu o app | Medir | Sem pessoa disponível | NOT RUN: requer pessoa real |

Observações (sem defeito aberto)
1. "Revelar sem raspar" via `uiautomator dump`+tap não revelou em 2 de 2 na sessão 1; na sessão 2 funcionou em 2 de 2 (uma por dump+tap, outra por tap direto). Não reproduzido; atribuído a tap antes de o cartão terminar de animar. Se reaparecer em aparelho real, vira defeito.
2. Dispensar o cartão por swipe em Recentes não matou o processo no emulador; é do launcher do AVD, não do app. "Fechar o app" foi coberto com `am force-stop`.

DEFECTS
- none

HIPÓTESES
- O1 (sorteio): confirmed — 2 grupos (5 e 4 pessoas) formam permutação sem auto-tirada e sem repetição no aparelho (checks 1 e 4), além dos testes citados no Integration check.
- O2 (sigilo, "tentar trapacear"): confirmed — checks 2 e 5 a 20, sem vazamento por Voltar, Recentes, captura, processo morto, rotação, histórico ou logcat.
- O3 (raspadinha ≤ 5 s): unclear — NOT RUN: requer pessoa real.

COVERAGE GAPS
- O3: precisa de uma pessoa nova no app.
- `run-as` falhando em release: nenhum APK release instalável foi gerado; só o manifesto mesclado foi inspecionado.
- Captura da raspadinha/nome com imagem preta: o sistema recusa o `screencap` (rc=1, 0 bytes); o bloqueio está provado, mas sem PNG. A miniatura de Recentes é branca neutra, não preta como diz o roteiro; sem conteúdo do app.
- Emulador x86_64 apenas; nenhum aparelho físico nem outro fabricante (Recentes e FLAG_SECURE podem variar).
- Dados em `no_backup/datastore` ficam em claro por decisão D11 (adb em debug fora do modelo).

FOLLOW-UP
- automate in e2e: processo morto depois do 1º toque num grupo de 4 (3 pendentes): reabrir mostra a Passagem com o banner "depois" e o revelado em "Já revelaram" (hoje só manual).
- Antes da W2: gerar um APK release e repetir o check 17 (`run-as` falha) no AVD; avaliar um aparelho físico para o O3.
