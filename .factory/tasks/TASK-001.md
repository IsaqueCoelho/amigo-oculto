---
id: TASK-001
title: entendimento do produto — outcome, árvore de oportunidades, fatias cupcake/cake/wedding cake, histórias
role: product-analyst
phase: 1
status: DONE
worker:
attempts: 0
---

## Objective
Transformar o objetivo do CEO (PROJECT.md → `objective:`) em outcome, opportunity solution tree, fatias cupcake / cake / wedding cake e histórias com critérios, em `docs/product/TASK-001.md`, e preencher `## Product` do PROJECT.md.

## Context
- `<REPO>/.factory/PROJECT.md` (objective, `## Constraints`). Repo vazio: só `app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt` (contrato fixo: Participante, Restricao, ResultadoSorteio, Sorteador, SorteadorProvider.criar()), `MainActivity.kt`, tema padrão.
- App 100% offline, um celular, Kotlin + Compose + Material 3, módulo único `:app`, textos em pt-BR.
- Jornada: organizador cria grupo (nome, participantes, restrições "quem não pode tirar quem", opcional data/local/valor sugerido) → sorteio → celular passa de mão em mão, cada pessoa vê só quem tirou com revelação tipo raspadinha → ninguém mais, nem o organizador, fica sabendo.
- Direção de arte (para o designer, não para você): festa noturna numa cidade de praia dos anos 80, pôr do sol neon. Divertido, mas legível.

## Requirements
1. Outcome mensurável e a assunção mais arriscada de cada oportunidade (para `validates:` das waves).
2. W1 cupcake = menor fatia que um usuário conclui de ponta a ponta: criar grupo, participantes, sortear, passar o celular e revelar. Diga o que fica para cake (restrições, data/local/valor, grupos salvos/reabrir, refazer sorteio...) e wedding cake.
3. Histórias com critérios de aceite testáveis, incluindo: ninguém tira a si mesmo; restrições respeitadas; sorteio impossível (restrições demais) com mensagem clara; privacidade (organizador não vê resultados; revelar uma vez; o que acontece se a pessoa fecha o app no meio; voltar atrás); mínimo de participantes; nomes duplicados/vazios; persistência local entre aberturas do app.
4. Liste questões abertas que só o CEO responde como linhas `CEO-DECISION:` no Report (máx. 3, cada uma com recomendação), por exemplo: como garantir que o organizador não veja o resultado de outros (o próprio organizador também participa e revela o seu?), o que fazer com participante que quer rever seu amigo (reveal uma só vez vs. com PIN).
5. Termos do domínio em pt-BR (vocabulário).

## Constraints
- `<REPO>/docs/` fora de `docs/product/` e `<REPO>/.factory/` (exceto `## Product` do PROJECT.md) são read-only para você. Nenhum código.

## Acceptance Criteria
- [ ] `docs/product/TASK-001.md` com outcome, árvore, fatias e histórias.
- [ ] `## Product` do PROJECT.md preenchido (outcome, oportunidades mantidas, cupcake/cake/wedding cake).
- [ ] Report com a divisão proposta em fatias (para o PM agrupar em waves).

## Report — product-analyst, 2026-11-26 22:42–22:46

STATUS: DONE
SUMMARY: Outcome: um grupo real termina o amigo oculto inteiro (criar, sortear, todos revelarem) num só celular, numa só rodada, sem papel e sem vazamento — 5+ pessoas em ≤ 10 min, 0 resultados vistos por quem não devia.
Cupcake (W1): um grupo por vez · nome · participantes com validação · sortear via `Sorteador` (contrato completo, com restrições, testado) · passagem "quem revela agora" · revelação única com raspadinha · esconder sem volta · N de M revelaram · persistência que retoma onde parou · começar outro grupo (S1–S11).
Cake (W2): restrições mútuas + motivo de impossível, data/local/valor, grupos salvos, refazer sorteio, ausente pendente (S12–S18). Wedding (W3): PIN para rever, duplicar grupo, direcional, dica de presente, compartilhar troca, som/haptics (S19–S24).
CHANGES:
- docs/product/TASK-001.md — outcome, JTBD, opportunity solution tree (O1–O7 + podadas), story map, blueprint da passagem, fatias IN/OUT, histórias S1–S19 com critérios, regras RN1–RN11, vocabulário, assunções, riscos, divisão de tarefas por wave
- .factory/PROJECT.md — `## Product` preenchido (outcome, job, oportunidades, assunções para `validates:`, cupcake/cake/wedding); `## Domain` criado (vocabulário + RN1–RN11)
VALIDATION:
- Leitura cruzada com `Sorteador.kt` → PASS (histórias usam só `Participante`, `Restricao`, `ResultadoSorteio`, seed; nenhuma mudança de contrato proposta)
- Requisito 3 coberto → PASS (ninguém se tira S4; restrições S12; impossível S4/S13; organizador não vê S11; revelar uma vez + fechar no meio + voltar S7; mínimo 3 S4; nomes duplicados/vazios S2; persistência S9)
- Cupcake cruza toda a espinha do story map (uma história por atividade) → PASS
ISSUES:
- CEO-DECISION: O organizador também participa e revela o seu? · opções: A) sempre participa automaticamente B) participa se quiser (é só mais um nome); revela na vez dele; nunca existe tela de resultados para ninguém C) nunca participa, só media · recomendação: B · seguiu: B
- CEO-DECISION: Participante quer rever quem tirou · opções: A) revela uma só vez, sem rever (W1) B) PIN criado na revelação permite rever (wedding cake) C) rever livre após confirmar o nome · recomendação: A no W1, B no W3 · seguiu: A
- CEO-DECISION: Refazer sorteio depois de revelações já feitas (desistência) · opções: A) proibido após a 1ª revelação, só novo grupo B) permitido com aviso forte, zera todas as revelações C) só antes de qualquer revelação · recomendação: B (W2) · seguiu: B
FOLLOW-UP:
- W1 (cupcake; validates O1, O2, O3): designer — design system neon + specs das 6 telas (grupo, participantes, sortear, quem revela, revelação, fim) + protótipo · arquiteto — features {grupo, sorteio, revelação}, persistência local, navegação tipada, mecanismo de sigilo da tela (S7/S11) · dev D1 `Sorteador` + testes unitários/property (contrato completo, inclui restrições) · dev D2 grupo + participantes + persistência (S1–S3, S9, S10) · dev D3 sortear + passagem + revelação (S4–S8, S11) · QA demo "tentar trapacear" com 5 pessoas
- W2 (cake; validates O4, O5, O7): D4 restrições + impossível (S12, S13) · D5 troca (S14) · D6 grupos salvos + refazer + ausente (S15–S18) · arquiteto: modelo multi-grupo e migração de dados
- W3 (wedding; validates O6): D7 PIN (S19) · D8 duplicar/direcional/compartilhar (S20, S21, S23) · D9 polish som/haptics/dica de presente (S22, S24)
- Assunção a confirmar com o avaliador externo, se possível: `Sorteador` com 2 participantes devolve `Sucesso` (mínimo 3 só na interface) — ajuste de uma linha se a expectativa for `Falha`

## Review — CEO decision D2: B, já na W1/W2 (2026-11-27)
O CEO escolheu B para D2 (PIN criado na revelação permite rever quem tirou) e quer o PIN já no cupcake/cake (W1/W2), não na W3. Hoje as fatias, as histórias (S6/S7/S19), a spec TASK-003 e o protótipo seguem A (revela uma vez só). Reabrir: trazer S19 para o cupcake ou o cake, com critérios, e apontar o que muda no design (TASK-003), na arquitetura (TASK-004, ADR de PIN) e no modelo de ameaças (TASK-005, D10).

## Report — product-analyst (reabertura D2), 2026-11-27 00:51–00:59

STATUS: DONE
SUMMARY: D2 = B absorvido sem crescer o cupcake: o PIN entra **inteiro no cake (W2)**, como uma fatia inseparável (S19 criar PIN · S25 rever · S26 bloqueio); o W1 segue "revela uma vez só" (copy verdadeira no W1) e ganha só ganchos de arquitetura. O PIN nasce na **confirmação da identidade**, antes do 1º toque (opcional, 4 dígitos, "Pular"), e é selado junto do "revelou" na mesma gravação do 1º toque — sem 1º toque, nenhum PIN; não se altera nem redefine (esqueceu → só refazer). Rever: em "Já revelaram", quem tem PIN toca no nome → "Digite seu PIN" em `TelaSegura` → cartão revelado (sem raspadinha) → esconder; 3 erros → 30 s dobrando, persistido, relógio monotônico; rever não muda N de M. RN5/RN7/RN10/RN11 ajustadas, RN12–RN14 novas; S3/S6/S7 reescritas conforme D4/D7/D8 e a spec TASK-003; S27 (PIN do organizador, T14) vai para o wedding.
CHANGES:
- docs/product/TASK-001.md — nota de revisão; outcome (métrica secundária O6); J3 vira fato (D2); O6 com nova solução/assunção/teste; podados "PIN antes do sorteio" e "redefinir PIN"; story map, blueprint (linha Rever), fatias IN/OUT com justificativa W2; histórias S3/S6/S7/S16/S18 reescritas, S19 reescrita (cake), S25–S27 novas; regras RN5/RN7/RN10/RN11 + RN12–RN14; vocabulário PIN/Rever/Bloqueio; assunções, riscos, CEO decisions (D1/D2 decididas, nova linha de wave), task split (ADR de PIN durante W1; E5 na W2; F1 sai da W3)
- .factory/PROJECT.md → `## Product` — assunção O6 para `validates:`; cupcake sem PIN visível; cake com PIN inteiro (S19, S25, S26) e exigência do ADR de PIN na W1; wedding sem PIN para rever, com S27
- .factory/PROJECT.md → `## Domain` — vocabulário (PIN, Rever, Bloqueio; "Revelado" → "Revelou" como na spec); RN5, RN7, RN8, RN10, RN11 ajustadas; RN12–RN14 novas
VALIDATION:
- `## Product` com 8 linhas (≤ 15) → PASS · documento com 128 linhas (< ~150) → PASS
- grep por "S19 (wedding)" / "PIN (W3)" em docs/product e `## Product`/`## Domain` → PASS (nenhuma referência antiga; a única restante é o texto da decisão D10 em `## Decisions`, que não é minha seção)
- Cupcake continua cruzando toda a espinha do story map, uma história por atividade, e nenhuma história do W1 depende de PIN → PASS
- Leitura cruzada com THREAT-MODEL T3/T21 e ADR-7: PIN na confirmação não protege a 1ª revelação (fato registrado em ASSUMPTIONS, não prometido em nenhuma história) → PASS
ISSUES:
- CEO-DECISION: Em que wave entra o PIN para rever (D2 = B, "W1/W2")? · opções: A) inteiro no cake (W2): o cupcake não muda, a demo W1 ainda é "uma vez só" B) inteiro no cupcake (W1): TASK-014 cresce ou ganha uma task irmã e o gate W1 passa a depender do ADR de PIN e de uma tela a mais C) criar PIN no W1 e rever só no W2 (camada, não fatia) · recomendação: A · seguiu: A
- REOPEN: TASK-003 (designer) — antes do gate: tela 8 Confirmar ganha estado [W2] com campo de PIN (4 dígitos, teclado numérico de senha, "Pular", copy "Sem PIN, o nome aparece uma vez só" no lugar de "aparece uma vez só"); tela 7 Passagem: itens de "Já revelaram" com PIN ficam tocáveis ("Revelou · rever com PIN"), sem PIN continuam não tocáveis; nova tela "Digite seu PIN" (Palco compacto, `TelaSegura`, estados: erro com tentativas restantes, bloqueado com contagem, sucesso → cartão revelado sem raspadinha + "Esconder e passar"); tela 9: copy pós-revelação "Decore bem: o nome não aparece de novo" vira condicional (com PIN: "Para rever, use seu PIN"); tela 11 Refazer cita que os PINs deixam de valer; tela 13 banner "interrompida depois do 1º toque" pode mencionar o PIN; Jobs J3 → W2; Known gaps: remover "Rever depois" e "PIN (W3)"; protótipo: confirmar.html (estado PIN), passagem.html (rever), nova rever.html.
- REOPEN: TASK-004 (architect) — ADR de PIN sai de "antes da W3" para **durante a W1, antes da W2**: PBKDF2-HMAC-SHA256 + sal por participante (T21), bloqueio com contador persistido e `elapsedRealtime` via porta `Relogio`, campos aditivos no documento (sem migração, ADR-3), portador do PIN em memória entre Confirmar e Revelação (nunca rota/saved state — RN14; talvez ViewModel do grafo de revelação ou destino único com dois estados), `RevelarAmigo(grupoId, participanteId, pin: Pin?)` grava "revelou" + hash numa só `alterar`, novo `ReverAmigo(grupoId, participanteId, pin) → AmigoRevelado | PinIncorreto(restantes) | Bloqueado(ate) | SemPin`, `Grupo.Sorteado` expõe quem tem PIN (informação pública), `RefazerSorteio`/`ExcluirGrupo` apagam hashes (RN10/RN11). Ganchos a deixar em TASK-012/TASK-014 para o E5 ser aditivo. Divisão: F1 sai da W3; entra E5 "PIN para rever (S19, S25, S26)" na W2 — L, ui:true, security:true, depende de TASK-014 e do ADR.
- REOPEN: TASK-005 (security-analyst) — bloco F1 vira bloco E5 (W2) com os mesmos checks (ADR declara que o PIN **não** protege a 1ª revelação; PBKDF2 ≥ 600k; `MessageDigest.isEqual`; bloqueio não depende do relógio de parede; tela do PIN em `TelaSegura`, teclado de senha sem sugestões; rever passa pelo domínio) + novos: PIN nunca em rota/saved state/log/clipboard/TalkBack (RN14), resposta de PIN errado não distingue "sem PIN" de "PIN errado" para quem não é o participante, `StringsTest.nenhuma_copy_promete_rever` vale só para W1 e vira "copy só promete rever junto do PIN" a partir do E5; risco residual T3 e T14 continuam aceitos (D10) — só o rótulo "PIN (W3)" muda para "PIN de rever (W2) não cobre T3; PIN do organizador (T14) fica no W3 (S27)".
FOLLOW-UP:
- PM (WAVES.md): nova task de arquiteto "ADR de PIN para rever" na W1 (sem dependência de código; antes do gate W2) · nova task dev E5 na W2 "PIN para rever — criar na confirmação, rever a partir de Já revelaram, bloqueio" (depends_on: TASK-014 + ADR) · TASK-020 (QA cake) ganha "adivinhar PIN de outro, mudar relógio, matar app bloqueado, rever em ≤ 30 s" · W2 `validates:` ganha O6 · W3 perde F1 e ganha S27 (depois de ADR T14).
- Critérios de S3/S6/S7 agora batem com D4/D7/D8 e a spec; a nota (3) do PM em `## Decisions` ("vale a spec") pode ser retirada quando convier.
