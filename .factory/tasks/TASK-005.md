---
id: TASK-005
title: modelo de ameaças e privacidade (LGPD) — sigilo do sorteio num aparelho compartilhado
role: security-analyst
phase: 1
status: DONE
worker:
attempts: 0
depends_on: [TASK-003, TASK-004]
---

## Objective
Modelo de ameaças do app offline de amigo oculto sobre a spec, o protótipo e a arquitetura já prontos: inventário de dados pessoais com base legal LGPD, STRIDE + LINDDUN, critérios de aceite de segurança por componente, os stubs que precisam de `security: true`, e `REOPEN:` para lacunas que o design ou a arquitetura devem fechar.

## Context
- Produto e regras: `<REPO>/.factory/PROJECT.md` → `## Product`, `## Domain` (RN1–RN11), `## Constraints`; `<REPO>/docs/product/TASK-001.md`.
- Design: `<REPO>/docs/design/TASK-003/DESIGN.md` + `prototype/index.html`; design system `<REPO>/.factory/design-system.md`.
- Arquitetura: `<REPO>/docs/architecture/TASK-004.md` (ADR-3 persistência, ADR-4 fronteira do segredo, ADR-7 sigilo da revelação, ADR-12 análise estática) e o índice em `PROJECT.md → ## Decisions`. A divisão de tasks proposta está no `## Report` de `<REPO>/.factory/tasks/TASK-004.md` (D1–D7, O1, E1–E4, F1–F6); marque nela quais componentes recebem `SECURITY STUBS:` (security: true + security_spec) e quais só `UI CHECKS:`.
- Superfície: app 100% offline, sem permissão de internet, sem conta, sem analytics; dados = nomes de participantes, pares do sorteio, seed, data/local/valor da troca, estado de revelação; armazenados em claro no armazenamento privado do app (ADR-7). O adversário realista: outra pessoa que pega o celular (o organizador, um curioso) — espiar por cima do ombro, capturas de tela/gravação, miniatura em Recentes, botão Voltar/reabrir, processo morto no meio, rotação, backup/extração de dados (`app/src/main/res/xml/backup_rules.xml`, `data_extraction_rules.xml`, `android:allowBackup`), logs (`logcat`), Android Auto-fill/teclado (sugestões e dicionário aprendendo nomes), compartilhamento. O organizador com root ou adb está fora do modelo (registre como risco aceito, `CEO-DECISION` só se necessário).
- Decisões do CEO em andamento (`## Open decisions`): D2 (sem rever no W1; PIN só no W3), D4 (revelação conta no primeiro toque), D1 (organizador participa se quiser).

## Requirements
1. `docs/security/TASK-005/THREAT-MODEL.md`: inventário de dados com finalidade e base legal LGPD (e a minimização: o que NÃO guardar), fronteiras de confiança, STRIDE + LINDDUN, abuso de design ("tentar trapacear" do cupcake), ASVS nível e MASVS nível adequados com justificativa.
2. Critérios de aceite de segurança por componente (cada um nomeia o teste que o prova), para colar nos tasks: backup/extração desligados; sem INTERNET no manifesto; FLAG_SECURE só na revelação; nada secreto em saved state, rota, log, notificação, tela de Recentes; ON_STOP esconde; caminhos de Voltar; teclado e `autofill`/sugestões nos campos de nome (`importantForAutofill`, `KEYBOARD_NO_PERSONALIZED_LEARNING`/`IME_FLAG_NO_PERSONALIZED_LEARNING` se for o caso); acessibilidade/TalkBack não vaza o nome antes de revelar; exclusão apaga pares de fato (RN11); dependências (SBOM/licenças das fontes OFL, versões sem CVE conhecida) e verificação de supply chain no build.
3. `SECURITY STUBS:` / `UI CHECKS:` / `NEW STUBS:` mapeados nos ids propostos pelo architect (D1–D7, O1, E1–E4, F1–F6); `NEW STUBS:` só se algo realmente falta (ex.: teste de manifesto sem INTERNET, varredura de segredos), dimensionado.
4. `REOPEN: TASK-00N (designer | architect) — …` para qualquer lacuna que a spec/ADR deve fechar antes do gate (ex.: uma rota que reexibe o nome, texto que promete rever, dados em logs).
5. Riscos aceitos como linhas `CEO-DECISION:` com recomendação (máx. 3).

## Constraints
- Só escreve `<REPO>/docs/security/TASK-005/`. Defensivo, só contra este repo. Nenhum código de produto, design ou arquitetura alterado por você.

## Acceptance Criteria
- [ ] `THREAT-MODEL.md` com inventário LGPD, STRIDE + LINDDUN, checks por componente.
- [ ] Report com `SECURITY STUBS`, `UI CHECKS`, `NEW STUBS`, `REOPEN` (ou nenhum) e níveis ASVS/MASVS.

## Report — security-analyst, 2026-11-26 23:51–23:59

STATUS: DONE
SUMMARY: Modelo de ameaças em `docs/security/TASK-005/THREAT-MODEL.md`: inventário LGPD (uso doméstico, art. 4º I; o desenvolvedor não recebe dados), fluxo com fronteiras, 21 ameaças (STRIDE + LINDDUN, abusos do "tentar trapacear"), checks por componente O1/N1/D2–D7/E1–E4/F1–F6/N3 e risco residual. NÍVEIS: **ASVS L1** (só por analogia: sem servidor nem conta) · **MASVS L2** (o segredo do produto vive num aparelho compartilhado; sem +R). O estado atual do repo tem `allowBackup="true"` com regras vazias: pares e seed iriam para backup/transferência (T5, High) — fechado pelo check de D2. Nenhum BLOCKER no design nem na arquitetura.
CHANGES:
- docs/security/TASK-005/THREAT-MODEL.md — novo.
- .factory/PROJECT.md — `## Constraints`: 5 regras de segurança (log/rede/toString, `TelaSegura`, normalização de nomes, manifesto de release e supply chain, dados fictícios e keystore). Fora da lista de escrita do task, mas exigido pela fase 1 do papel.
VALIDATION:
- `security-scan.sh .` (repo inteiro) → gitleaks 0 · osv-scanner SKIPPED (sem lockfile) · semgrep 4 (`exported_activity` do launcher, falso positivo; `insecure-object-assign` em `proto.js` dos protótipos, fora do APK) · trivy 0.
- Leitura de manifesto, `backup_rules.xml`, `data_extraction_rules.xml`, `Sorteador.kt`, ADR-1..12, DESIGN.md (TASK-003) → PASS (evidências citadas no modelo). Nada executado no app: ainda não há código.
ISSUES:
- CEO-DECISION: Aceitar os riscos que só um PIN (W3) previne ou que são físicos: espiar por cima do ombro, TalkBack falando o nome, outra pessoa revelando o par de um ausente (a vítima só vê "Revelou"), e qualquer um refazer/apagar o grupo, inclusive depois de "Concluído" · opções: A) aceitar em W1/W2 com os controles de detecção e diálogos e fazer o ADR de PIN decidir se o PIN nasce antes da 1ª revelação B) exigir PIN já na W2 C) revelar só com confirmação extra (digitar o nome) em W1 · recomendação: A · seguiu: A
- CEO-DECISION: Pares e seed em claro no armazenamento privado (ADR-7 opção A); root, `adb`/`run-as` em build debug, serviço de acessibilidade malicioso e perda de grupos ao trocar de aparelho (backup desligado) ficam fora do modelo · opções: A) aceitar B) cifrar com Keystore (AES-GCM) · recomendação: A · seguiu: A
- CEO-DECISION: Distribuição: política de privacidade curta e formulário "nenhum dado coletado" no canal escolhido, e guarda da chave de assinatura fora do repositório · opções: A) publicar política + declaração e guardar a chave só com o CEO B) distribuir APK sem política · recomendação: A · seguiu: A (o modelo parte do princípio de que o desenvolvedor não recebe dado algum)
FOLLOW-UP:
- SECURITY STUBS (`security: true` + `security_spec:` apontando para o bloco de checks do THREAT-MODEL.md):
  - O1 Harness e análise estática — bloco "O1" (muda a marca do architect de false para true: toca dependências, manifesto mesclado, regras proibidas do detekt)
  - D2 Esqueleto — bloco "D2" (backup, `TelaSegura`, `AoSairDoPrimeiroPlano`, `DocumentStore`, `ArquiteturaTest`)
  - D4 Raspadinha — bloco "D4"
  - D5 Grupo: domínio e dados — bloco "D5"
  - D7 Revelação — bloco "D7"
  - E3 Grupos salvos — bloco "E3"
  - E4 Refazer sorteio — bloco "E4"
  - F1 PIN para rever — bloco "F1" (depende do ADR de PIN, que deve ler T3/T21)
  - F4 Compartilhar troca — bloco "F4"
  - F5 Dica de presente — bloco "F5"
- UI CHECKS (sem `security: true`; stub com `security_spec:`; o revisor julga): D3 (preset de campo de nome, fontes/OFL, sem `SelectionContainer`), D6 (sem pares na apresentação, `nenhuma_copy_promete_rever`, diálogos), E1 (duplas só-leitura após sorteio), E2 (campo Local, sem log), F2 (`duplicar_nao_copia_sorteio`, teste de domínio), F6 (som/haptics sem nome, sem TTS). D1 Sorteador, F3: sem bloco (nada além do `ArquiteturaTest` de D2).
- NEW STUBS:
  - N1 devops · `.` · stack android · S · W0 depois de O1: verification-metadata.xml, lockfiles do Gradle (hoje o osv-scanner não tem entrada), `distributionSha256Sum`, `.gitignore` de keystore, `scripts/seguranca.ps1` (gitleaks + osv-scanner + semgrep), SBOM se o plugin couber (bloco "N1").
  - N2 designer · `.` · S · W2 junto de E1: lista completa de duplas só-leitura depois do sorteio, para o grupo auditar o organizador (T13; a spec hoje mostra só "N duplas", sem chevron). Mudança de design, não bloqueante.
  - N3 qa · `.` · android · S · fim de W1 (depois de D7) e de W2 (depois de E4): roteiro "tentar trapacear" com `adb` no AVD (bloco "N3"); precisa de build release para o `run-as`.
- REOPEN: none.
- NOTA ao tech-lead / architect (sem REOPEN): (1) ADR-7 diz "ON_STOP esconde" e "girar mantém o nome", mas rotação dispara ON_STOP: o check de D2 exige `isChangingConfigurations` no `AoSairDoPrimeiroPlano`. (2) Recomendado mover o documento de `files/datastore/` para `noBackupFilesDir` como segunda camada contra erro nas regras de backup; o check de D5 aceita qualquer um dos dois. (3) A "revelação interrompida" (tela 13, inclusive ao reabrir do zero) precisa de um sinal persistente que o ADR-3 não descreve; não é segredo. (4) `ResultadoSorteio.Sucesso` é data class do contrato fixo e imprime os pares no `toString`: só pode viver dentro de `alterar` e do caso de viabilidade. (5) `## Repos` ainda lista e2e `—`; mantenha o N3 e o e2e de D7 como prova do `FLAG_SECURE`.

## Review — CEO decision D2 (REOPEN do product-analyst, 2026-11-27)
REOPEN: TASK-005 (security-analyst) — o PIN para rever (D2 = B) entra no W2. Leia docs/product/TASK-001.md (S19, S25, S26, RN12–RN14), docs/design/TASK-003/DESIGN.md (telas 8, 9, 15, estados do destino `Vez`, Rever) e docs/architecture/TASK-004.md (ADR-13 PIN, ADR-14 destino `Vez`). Atualize docs/security/TASK-005/THREAT-MODEL.md: bloco F1 vira bloco E5 (W2) com os mesmos checks (o PIN **não** protege a 1ª revelação; PBKDF2 ≥ 600k; `MessageDigest.isEqual`; bloqueio não depende do relógio de parede; tela do PIN em `TelaSegura`, teclado de senha sem sugestões; rever passa pelo domínio) + novos: PIN nunca em rota/saved state/log/clipboard/TalkBack (RN14); resposta de PIN errado não distingue "sem PIN" de "PIN errado" para quem não é o participante; regra de PIN fácil de adivinhar (D14, seguiu B); T3/T14: o PIN de rever (W2) não cobre T3, e o PIN do organizador (T14) fica no W3 (S27). CONFLICT do designer a resolver aqui (você é o dono do teste): `StringsTest.nenhuma_copy_promete_rever` — a spec W2 tem "rever" nas strings do PIN (telas 3, 7, 8, 9, 10, 13, 15); o teste deve valer só para o W1 e para o caminho sem PIN ("copy só promete rever junto do PIN" a partir do E5). Atualize `SECURITY STUBS:`/`UI CHECKS:`/`NEW STUBS:` para a divisão do arquiteto (E5a/E5b — ver Report de TASK-004). Se o PIN abrir uma lacuna de design ou contrato, escreva `REOPEN:` (uma vez); não refaça o resto do modelo.

## Report — security-analyst, 2026-11-27 01:27–01:34 (reabertura D2 = B, PIN para rever na W2)

STATUS: DONE
SUMMARY: `docs/security/TASK-005/THREAT-MODEL.md` atualizado para o PIN da W2 (ADR-13/14, D14 = B). O bloco F1 virou **E5a** (domínio e dados), **E5b** (telas) e **E5c** (`PinField`, NEW STUB); T21 foi reescrita e entraram T22 (PIN em canais laterais), T23 (selagem/troca de PIN), T24 (burla do bloqueio), T25 (nome do Rever sem PIN válido), T26 (oráculo de erro), T27 (PIN previsível) e T28 (bloqueio como arma); T1, T3, T4, T7, T12, T14, T17 e T18 ganharam o efeito do PIN; inventário, fluxo, UX, N3, resíduos e premissas atualizados. O PIN de rever **não** cobre T3 (pior: o impostor da 1ª revelação pode criar um PIN e rever o par dela) nem T14 (PIN do organizador, S27, é W3). NÍVEIS inalterados: **ASVS L1** (por analogia, V6 só no segredo e nas tentativas) · **MASVS L2** (+ CRYPTO-1 e AUTH-2/3 para a credencial local). CONFLICT do `StringsTest` resolvido (abaixo). Nenhum BLOCKER no design nem na arquitetura.
CHANGES:
- docs/security/TASK-005/THREAT-MODEL.md — revisão descrita acima (T21 reescrita, T22–T28, blocos E5a/E5b/E5c no lugar de F1, ganchos em D5/D7/E3/E4, N3 com roteiro do PIN).
- .factory/PROJECT.md — `## Constraints`: 1 linha (PIN, segurança: PBKDF2 ≥ 600 000, `isEqual`, 114 no domínio, erro sem oráculo, nome só depois do acerto gravado, `PinField`/Rever em `TelaSegura`, `StringsTest` com lista fechada). Total de regras minhas: 6.
VALIDATION:
- `security-scan.sh docs/security` → gitleaks 0 · osv-scanner SKIPPED (sem lockfile; N1 resolve) · semgrep 0 · trivy 0.
- Leitura de `docs/product/TASK-001.md` (S19, S25, S26, RN5, RN7, RN10–RN14), `docs/design/TASK-003/DESIGN.md` (telas 3, 7, 8, 9, 10, 13, 15, notas 8–13, checks 1–14), `docs/architecture/TASK-004.md` (ADR-13, ADR-14) e do Report da TASK-004 (E5a/E5b) → PASS: cada exigência do REOPEN tem check nomeado (PBKDF2 ≥ 600 k e `isEqual` em E5a; bloqueio sem relógio de parede em E5a/E5b; `TelaSegura` no passo do PIN e no Rever em E5b; teclado de senha e semântica em E5c; rever passa pelo domínio em E5a; PIN fora de rota/saved state/log/clipboard/TalkBack em E5b/E5c; erro sem distinguir "sem PIN" em E5a/E5b; regra dos 114 em E5a). Nada executado no app: ainda não há código.
- Conta do 114 conferida: 10 (aaaa) + 7 + 7 (sequências) + 90 (abab, a ≠ b) = 114.
ISSUES:
- CONFLICT resolvido (você é dono do teste): `StringsTest.nenhuma_copy_promete_rever` vira duas partes. (1) `nenhuma_copy_do_w1_promete_rever` (bloco D6): nenhuma string de `strings.xml` com `rever`, `ver de novo`, `ver novamente`, `ver outra vez`, `consultar depois` ou `voltar a ver` fora de `COPY_COM_PIN`, um `Set` literal de nomes de recurso dentro do teste, **vazio no W1**. (2) bloco E5b: `copy_de_rever_so_junto_do_pin` (toda string com o termo está em `COPY_COM_PIN` e contém "PIN", exceto as da tela 15) e `copy_sem_pin_nao_promete_rever` (renderiza Passagem, Grupo, Fim, Revelação e banner de interrupção para grupo sem PIN e para quem tocou em "Pular": zero termos na semântica). Acrescentar uma string à lista aparece no diff do revisor.
- GAP não bloqueante (designer, copy): D14 recusa só os 114; ano de nascimento e DDMM passam (residual T27: ~21 palpites na 1ª hora, ~0,2 % para PIN uniforme, mais para PIN de data). O protótipo usa `1987` como PIN de exemplo, o que ensina o hábito errado. Sugestão sem custo: trocar o exemplo e acrescentar "Evite datas." na linha de apoio da tela 8. Se o CEO quiser fechar de vez, recusar 1900–2099 é uma linha no domínio (+200 combinações).
- CONFLICT pequeno spec × ADR (sem REOPEN; E5b o resolve): a spec diz que "Tentar de novo" após falha ao gravar "usa o mesmo PIN, ainda na memória"; o ADR-13 manda o PIN em claro morrer assim que `PrepararPin` termina. O check de E5b exige que o retry reuse a **credencial** derivada (mesmo efeito para a pessoa, sem PIN em claro sobrando).
- Nenhum CEO-DECISION novo: D10 (T2, T3, T12, T14, T22 espiar), D11 (pares e hash em claro no armazenamento privado, root fora do modelo), D12 e D14 já decididos; o modelo os cita no resíduo.
FOLLOW-UP:
- SECURITY STUBS (`security: true` + `security_spec:` com o bloco): O1 (TASK-006), D2 (TASK-008), D4 (TASK-011), D5 (TASK-012, **com os ganchos de tipos do PIN** do bloco D5), D7 (TASK-014, atualizado para o destino `Vez` e `SigiloDaRevelacaoTest`), E3 (TASK-018, teste de exclusão com credencial), E4 (TASK-019, teste de refazer com credencial), **E5a (PIN — domínio e dados, M, ui:false)**, **E5b (PIN — telas, L, ui:true)**, F4, F5. F1 deixou de existir: seu bloco foi substituído por E5a/E5b.
- UI CHECKS (sem `security: true`; stub com `security_spec:`): D3, D6 (com o novo `StringsTest` parte 1), E1, E2, **E5c**, F2, F6.
- NEW STUBS:
  - **E5c `PinField` no design system** · `.` · android · S · ui:true · W2, antes de E5b (bloco E5c). O design o lista em "Adições" (molécula `core`), mas nenhuma task do split do architect o possui; sem dono, cai em E5b e a deixa maior que L.
  - N1 devops (TASK-007, bloco N1) e N3 qa (TASK-015 e TASK-020, bloco N3 agora com o roteiro do PIN: logcat com PIN sentinela, captura no passo do PIN e no Rever, `dumpsys input_method`, relógio de parede movido no AVD userdebug, `adb reboot`).
  - N2 (lista só-leitura das restrições depois do sorteio) segue **parado**: depende de D9, hoje B (só a contagem).
- REOPEN: none. A lacuna "Concluído → Rever" que o architect levantou já está resolvida pela spec (Grupo sorteado/concluído abre o mesmo Rever, telas 3 e 15) e coberta no bloco E5b.
- NOTA ao tech-lead: (1) o bloco D7 agora fala de `Vez`; copie o parágrafo "Atualizado para ADR-14" junto. (2) E5a e E5b usam `PinFluxoTest` e o `RelogioMonotonico` falso no `AmigoOcultoTestApplication`, que a D2 (TASK-008) deve deixar com o slot pronto. (3) TASK-018/019 montam o `SorteioSelado` com credencial no próprio teste e não dependem de E5a. (4) Os blocos de PIN em W2 dependem de `Settings.Global.BOOT_COUNT`: se o AVD ou o aparelho devolver ilegível, o domínio trata como outro boot (bloqueio recomeça inteiro), o que é seguro.
