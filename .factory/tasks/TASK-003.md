---
id: TASK-003
title: spec das telas (W1 + W2) + protótipo navegável
role: designer
phase: 1
status: DONE
worker:
attempts: 0
depends_on: [TASK-002]
---

## Objective
Entregar a spec de design (`docs/design/TASK-003/DESIGN.md`) e o protótipo navegável (`docs/design/TASK-003/prototype/index.html`, de onde TODA tela é alcançável) do app de amigo oculto, com o fluxo completo do cupcake (W1) e das camadas do cake (W2) que o objetivo do CEO pede explicitamente: restrições "quem não pode tirar quem", data da troca, local e valor sugerido, vários grupos. O CEO aprova caminhando por esse protótipo no browser.

## Context
- Design system pronto (TASK-002): `<REPO>/.factory/design-system.md`, `<REPO>/.factory/tokens.json`, e reutilizáveis `docs/design/TASK-002/{tokens.css, components.css, proto.js, fonts/}` (referencie por caminho relativo ou copie para `prototype/`; o protótipo deve abrir offline via file://). Use o template "Palco compacto" na revelação (nota do designer do TASK-002). Faça o ícone adaptativo (sol retrô) e a copy de cada tela.
- Produto: `<REPO>/.factory/PROJECT.md` → `## Product`, `## Domain` (RN1–RN11); histórias S1–S24 em `<REPO>/docs/product/TASK-001.md`. W1 = S1–S11, W2 = S12–S18; W3 (PIN, duplicar, direcional, compartilhar, dica, som) vira `## Known gaps`, não desenhe.
- Arquitetura (TASK-004, `docs/architecture/TASK-004.md`, índice em PROJECT.md `## Decisions`): o que a UI pode mostrar e quando. Pontos que a spec deve respeitar (o design é dono do que o usuário vê; a arquitetura é dona de módulos e bytes):
  - ADR-7: a revelação conta como feita no PRIMEIRO TOQUE na raspadinha (D4, `seguiu: B`) — o nome só é carregado depois de gravado. Isso substitui "ao passar do limiar" da S6/S7. Nenhuma copy pode prometer "rever depois" (D2 `seguiu: A`: sem rever no W1); a tela de confirmação antes da raspadinha deve avisar que "só dá pra ver uma vez" e que tocar já conta.
  - `FLAG_SECURE` só na tela de revelação; sair/segundo plano esconde o nome, sem rota de volta (RN7).
  - Botão "Revelar sem raspar" visível desde o início (D7 `seguiu: A`, substitui a S6 "após 3 s") — decida o rótulo e o lugar; TalkBack não vaza o nome antes de revelar.
  - O organizador participa se quiser, revela na sua vez, e não existe NENHUMA tela que liste os pares (D1 `seguiu: B`).
  - Falha do sorteio: o texto de `Falha.motivo` é gerado pelo domínio (ADR-5/6): casos "sem opção para X", "ninguém pode tirar X", "grupo travado por restrições" (nomeia quem travou), "menos de 2 pessoas", nomes repetidos. A spec define a voz/redação de cada caso e como a tela mostra o motivo + a saída (ajustar restrições).
  - Mínimo 3 participantes na interface (RN3); nomes únicos e não vazios (RN4); persistência retoma onde parou (S9); grupos salvos, reabrir, excluir (apaga os pares, RN11), refazer sorteio com aviso forte que zera revelações (D3 `seguiu: B`), bloqueio de edição após sorteio, participante ausente fica pendente.
  - Sem tela de configurações além do necessário; sem rede; tema segue o sistema (D5), fontes embutidas (D6).
- `docs/design/TASK-002/` e `design-system.md` são read-only para você exceto quando a spec exigir um componente novo (nomeie-o na spec e registre em `design-system.md` só a linha de adição).

## Requirements
1. Seguir `design-spec` §4–§6: jornada e telas a partir dos jobs, wire pass, UX rationale, estados de cada tela (vazio, carregando, erro, preenchido, longo/200% de fonte, claro/escuro), microcopy pt-BR, navegação (Voltar do sistema em cada ponto, inclusive durante a passagem) e `## Design acceptance checks` com tags `[unit]`/`[browser]`.
2. Telas mínimas: início/lista de grupos (vazio e com grupos), novo grupo (nome + troca opcional: data, local, valor), participantes (adicionar/editar/remover, validações), restrições (par mútuo, motivo da impossibilidade), sortear (confirmação + resultado da falha), passagem "quem revela agora" (N de M, ausentes pendentes), confirmação "só você pode olhar", revelação com raspadinha (palco compacto, `Revelar sem raspar`, esconder), fim da rodada (resumo da troca sem pares), refazer sorteio, excluir grupo, e o estado "app fechado no meio da revelação".
3. Protótipo navegável: toda tela alcançável a partir de `prototype/index.html`; as interações essenciais funcionam de verdade (adicionar nomes, ver o nome revelado pela raspadinha, mudar de pessoa, esconder, contagem N de M); barra Claro/Escuro e reduzido de `proto.js`; abre via file:// sem rede. Um atalho de "estados" lista telas de erro/vazio.
4. Descrever os gaps conhecidos (`## Known gaps`) — o CEO usa isso para o `/factory redesign`.
5. Fechar com `CEO-DECISION:` só o que o CEO deve decidir (máx. 3, com recomendação); `CONFLICT:` se spec e ADR divergirem; `REOPEN:` não se aplica a você.

## Constraints
- Escreve só em `<REPO>/docs/design/TASK-003/` (e a linha de adição ao design system, se necessária). Nenhum código de produto. Nada de CDN/fonte remota.
- Textos da interface em pt-BR.

## Acceptance Criteria
- [ ] `DESIGN.md` completo (UX rationale, mapa de telas, estados, copy, acessibilidade, Design acceptance checks tagueados, Known gaps).
- [ ] `prototype/index.html` navegável, toda tela alcançável, abre offline.
- [ ] Report com `GAPS: N`, `CEO-DECISION`/`CONFLICT` se houver.

## Report — designer, 2026-11-26 23:14–23:50

STATUS: DONE
SUMMARY: Spec das telas W1+W2 a partir dos jobs (J0–J2, S1–S18): objetos OOUX, sitemap com Voltar do sistema em cada ponto, fluxos F1–F7 com todos os ramos e trace história→tela; 14 telas/estados com copy pt-BR exata, voz de cada `Falha.motivo` (inclusive testemunha de Hall "X e Y só podem tirar Z"), formatos/plurais, movimento, "uma luz por tela", 15 checks tagueados e 10 gaps. Protótipo navegável offline com simulação real (adicionar/validar nomes, sortear com restrições, passagem, raspadinha armada no 1º toque conforme ADR-7, esconder, N de M, fim, refazer, apagar, viabilidade ao vivo), chave W1/W2, Voltar do sistema, Fonte 200 %, 320 dp, Wire, Notas Compose, galeria de 53 estados e ícone adaptativo (sol metade escondido = "oculto").
CHANGES:
- docs/design/TASK-003/DESIGN.md — UX rationale, Jobs, Objects, Sitemap + tabela do Voltar, Flows + trace, templates e adições ao DS, telas 1–14, Falha.motivo, formatos, movimento, uma luz por tela, a11y, implementation notes, 15 design acceptance checks, Known gaps, Later slices, Open questions (PM)
- docs/design/TASK-003/prototype/index.html — sitemap em árvore, 7 jornadas em ordem, abrir/zerar/restaurar dados
- docs/design/TASK-003/prototype/{inicio,novo-grupo,grupo,restricoes,passagem,confirmar,revelacao,fim}.html — uma página por tela, seletor de estados
- docs/design/TASK-003/prototype/estados.html — galeria de 53 estados (iframes, acompanha tema/W1/fonte)
- docs/design/TASK-003/prototype/icone.html + icone/ic_launcher_{background,foreground,monochrome}.svg — camadas, máscaras, temático, splash claro/escuro
- docs/design/TASK-003/prototype/app.js — simulação (dados só no localStorage do protótipo), textos = DESIGN.md
- docs/design/TASK-003/prototype/proto.js (50 linhas) · screens.css — barra do protótipo, transições, peças novas; tokens.css/components.css/fonts copiados sem mudança da TASK-002
- .factory/design-system.md — uma linha "Adições TASK-003" (InlineBanner, CheckboxItem, OverflowMenu, AmigoDatePicker, EmptyState compacto, TrocaResumo, template Palco + lista, 7 ícones, ScratchCard arma no 1º toque)
VALIDATION:
- Edge headless, jornada ao vivo de 26 passos (criar → validar vazio/repetido → remover + desfazer → sortear → passagem → confirmar → revelar → esconder → rota velha volta à passagem com "já revelou" → todos → Fim → abrir retoma → refazer → dupla impossível) → PASS
- Edge headless, capturas de ~35 estados em claro, escuro, wire, W1, fonte 200 % a 320 dp → PASS após corrigir: rótulo do 1º campo cortado, link-botões sublinhados, chip estourando a 200 %, nome quebrando no meio na Confirmação, vazio do Grupo sob o rodapé, ícone temático em branco (mask url bloqueado em file://)
- python color-audit.py .factory/tokens.json --strict → RESULT: PASS (0 FAIL, 0 WARN) · strict (nenhuma cor criada ou mudada)
- grep: nenhuma URL externa no protótipo; todos os links do índice e da galeria existem; abre via file://
ISSUES:
- GAPS: 10 (DESIGN.md → Known gaps: W3 inteiro; rever depois; Revelar sem raspar × O3; teste com gente real; alto contraste/tablet/paisagem/RTL; tela de licenças; importar contatos; editar nome do grupo no W1; desfazer apagar grupo; nota de privacidade só nos nomes)
- CEO-DECISION: "Refazer sorteio" (desistência) deve destravar a lista antes de sortear de novo? · opções: A) refazer volta o grupo para a montagem (dá para tirar/pôr gente) e um toque em Sortear refaz, com seed nova B) refazer sorteia de novo na hora com a mesma lista; para tirar alguém, só começando outro grupo C) duas ações separadas (refazer igual / editar e refazer) · recomendação: A · seguiu: A
- CONFLICT: nenhum. Nota: a rota `Troca(grupoId)` da ADR-8 serve a tela "Editar grupo" (nome + troca); o `ScratchCard` do design system (onRevealed aos 55 %) foi alinhado à ADR-7/D4 (1º toque) pela linha de adição.
FOLLOW-UP:
- Arquiteto/tech-lead: (1) caso de uso de viabilidade das restrições (chama o Sorteador e descarta o Sucesso; só `Possivel`/`Impossivel(motivo)` sobe — DESIGN.md Implementation notes 4); (2) sinal de uma vez "revelação interrompida (participante, tocou?)" da Revelação para a Passagem (notes 5); (3) `Falha.motivo` do caso "grupo travado" precisa de S e N(S) da testemunha de Hall.
- PM: reescrever critérios da S6/S7 (1º toque, D4/D7) e da S3 (remoção pós-sorteio não existe; vale Refazer) — DESIGN.md Open questions.
- Design-system: check 9 do §10 passa a valer pela tabela da tela 9 desta spec (onFirstTouch).

## Review — CEO decision D2 (REOPEN do product-analyst, 2026-11-27)
REOPEN: TASK-003 (designer) — antes do gate, atualizar DESIGN.md e o protótipo (docs/design/TASK-003/prototype/) com o PIN para rever (D2 = B, entra no cake/W2; ver docs/product/TASK-001.md S19, S25, S26, RN12–RN14): tela 8 Confirmar ganha estado [W2] com campo de PIN (4 dígitos, teclado numérico de senha, "Pular", copy "Sem PIN, o nome aparece uma vez só" no lugar de "aparece uma vez só"); tela 7 Passagem: itens de "Já revelaram" com PIN ficam tocáveis ("Revelou · rever com PIN"), sem PIN continuam não tocáveis; nova tela "Digite seu PIN" (Palco compacto, `TelaSegura`, estados: erro com tentativas restantes, bloqueado com contagem, sucesso → cartão revelado sem raspadinha + "Esconder e passar"); tela 9: copy pós-revelação "Decore bem: o nome não aparece de novo" vira condicional (com PIN: "Para rever, use seu PIN"); tela 11 Refazer cita que os PINs deixam de valer; tela 13 banner "interrompida depois do 1º toque" pode mencionar o PIN; Jobs J3 → W2; Known gaps: remover "Rever depois" e "PIN (W3)". Protótipo: confirmar.html (estado PIN), passagem.html (rever), nova rever.html; toda tela W2 marcada [W2]; o fluxo W1 continua sem PIN visível. Conferir o que o protótipo já embute de D4/D7/D8. Não mexer no design system (TASK-002) além de tokens/componentes estritamente necessários ao teclado/campo de PIN, que entram em DESIGN.md como adição. Se algo conflitar com ADR-7/RN6, escreva `CONFLICT:`.

## Report — designer, 2026-11-27 01:00–01:26

STATUS: DONE
SUMMARY: Revisão D2 = B, com o PIN para rever inteiro no W2. O W1 não muda nada do que se vê. A tela 8 Confirmar ganhou o passo "Crie um PIN" depois de "Sou eu", no mesmo destino (alinhado à `Vez` da ADR-14): `PinField` de 4 casas sobre o teclado numérico de senha do sistema, "Mostrar PIN", "Pular" e recusa de PIN fácil de adivinhar. O 1º toque grava "revelou" e o PIN juntos. Nova tela 15 Rever: confere no 4º número; tem "Conferindo…", erro com tentativas restantes, bloqueio de 0:30 que dobra, com contagem, "Esqueci o PIN" e o cartão sem raspadinha. Quem tem PIN aparece como "Revelou · rever com PIN" em "Já revelaram" e no Grupo sorteado ou concluído. A copy de Revelação, Fim, Refazer, Apagar e Revelação interrompida muda conforme haja PIN. O protótipo simula tudo isso de verdade.
CHANGES:
- docs/design/TASK-003/DESIGN.md — aviso da revisão; UX rationale 1, 4, 5 e 9 (novo); J3 passa ao W2; objeto PIN e "tem PIN"; sitemap (passo do PIN, Rever, diálogo); tabela do Voltar; F2, F7 e os novos F8 (criar PIN) e F9 (rever + bloqueio); trace de S19, S25 e S26; adição `PinField`; telas 3, 7, 8 (passo 2 com tabela de estados e regra do PIN fácil), 9, 10, 11, 12 e 13 revisadas; tela 15 Rever nova; formatos (números, tentativas, espera); movimento (tremor, acerto do Rever); "uma luz por tela"; acessibilidade; implementation notes 8–13; 15 design acceptance checks refeitos (7 e 8 do PIN, 14 da TelaSegura); Known gaps sem "Rever depois" nem "PIN (W3)"; Later slices; Open questions.
- docs/design/TASK-003/prototype/app.js — PIN com hash de brinquedo e sal: o PIN em claro nunca vai ao storage. Regra do PIN fácil. Confirmar em 2 passos (Voltar e ON_STOP apagam o PIN). A Revelação sela o PIN com o "revelou" e a frase depois de revelar depende do PIN. Itens de rever na Passagem e no Grupo; linha no status; frase do PIN no Refazer e no Apagar; banner de interrupção com e sem PIN; nota do Fim. Nova `P.rever`: confere, conta tentativas, bloqueio persistente com contagem, diálogo, Esconder, ON_STOP, rota velha depois de refazer. Chave dos dados passa a v2, com PIN de exemplo 1987.
- docs/design/TASK-003/prototype/rever.html — nova, com 11 estados no seletor
- docs/design/TASK-003/prototype/{confirmar,revelacao,passagem,grupo,fim}.html — estados do PIN no seletor
- docs/design/TASK-003/prototype/screens.css — `PinField` (as casas encolhem até 44 dp), tremor, cartão do Rever. Gutter de 16 dp em 320 dp (DS §4.3). Duas correções de defeitos que já existiam, a 200 % em 320 dp: a lista estourava a coluna, e agora o chip "Revelou" desce para baixo do nome.
- docs/design/TASK-003/prototype/estados.html — 19 estados novos, 72 no total
- docs/design/TASK-003/prototype/index.html — sitemap com o passo do PIN e o Rever; jornadas 8 (criar PIN) e 9 (rever e bloqueio)
- .factory/design-system.md — só a linha de adição: `PinField` e os ícones `visibility` e `lock_clock`; o "teclado de PIN" do W3 não vira componente próprio
VALIDATION:
- Edge headless, jornada ao vivo de 33 passos: PASS. Percurso: passo PIN (vazio, parcial, 1234 recusado, Mostrar) → Revelar → revelado com PIN, gravado junto e sem PIN em claro → item de rever → 3 erros → bloqueio que sobrevive a recarregar → fim da espera → acerto (N de M igual) → Esqueci o PIN → Pular sem PIN → Voltar no passo apaga o PIN → interrupção com PIN → Refazer cita os PINs → rota velha → Grupo e Fim da Firma → W1 sem PIN.
- Edge headless, layout em 320 dp com fonte de 100 % e de 200 %, 13 telas no W2: nada sai da coluna nem corta texto (fora o título da app bar, que pode usar reticências); linha do PIN de 288 dp. PASS depois de 2 correções: a lista estourando a 200 % (já existia) e as casas que não limpavam depois de um erro.
- Capturas de ~20 estados novos em claro, escuro, wire, W1 e 200 %, conferidas uma a uma. No wire, "Revelar" continua sendo a 1ª leitura; erro e bloqueio usam ícone + texto, nunca só cor.
- color-audit.py --strict → RESULT: PASS (0 FAIL, 0 WARN) · strict. Nenhuma cor nem token criado.
- grep: nenhuma URL externa; abre via file://.
- D4, D7 e D8 já estão no protótipo: o 1º toque grava antes do nome, "Revelar sem raspar" aparece no 1º quadro, e Refazer volta à montagem.
ISSUES:
- GAPS: 15 (DESIGN.md → Known gaps): W3 inteiro, inclusive o PIN do organizador; esqueci o PIN só com refazer; impostor da 1ª revelação (T3); PIN digitado uma vez só; passo do PIN × O3/O6; PIN fácil depende da CEO-DECISION; teclado de terceiros; Revelar sem raspar × O3; teste com gente real; alto contraste/tablet/paisagem/RTL; licenças; contatos; editar nome no W1; desfazer apagar; nota de privacidade de data/local.
- CEO-DECISION: Recusar PIN fácil de adivinhar (0000, 1111, 1234, 9876, 1212…) na hora de criar? · opções: A) aceitar qualquer PIN de 4 números (RN12 como está) B) recusar as 114 combinações óbvias (4 iguais, sequência de 1 em 1, dois pares) com "Esse PIN é fácil de adivinhar. Tente outro." C) aceitar com um aviso, sem impedir · recomendação: B (os PINs mais comuns cobrem boa parte das escolhas, e quem segura o celular tenta esses antes do 1º bloqueio; custa 3 s a quem escolheu um) · seguiu: B
- CONFLICT: `StringsTest.nenhuma_copy_promete_rever` (THREAT-MODEL TASK-005, lista de checks) — spec: no W2, "rever" aparece nas strings do PIN (telas 3, 7, 8, 9, 10, 13, 15) · threat model: nenhuma string de W1/W2 contém "rever". Proposta: o teste vale para o W1 e para o caminho sem PIN (DESIGN.md → Implementation notes 12).
- Sem CONFLICT com ADR-7/RN6: o PIN é selado na mesma gravação do 1º toque e o nome continua só depois de gravado. A `TelaSegura` passa a cobrir o passo do PIN e o Rever, como a ADR-7 já previa para "cada nova tela secreta".
- ARCH IMPACT: PIN — (1) o `Grupo` de leitura expõe "tem PIN" por participante (público, RN14); (2) se o CEO mantiver B, entra uma regra de domínio "PIN fácil de adivinhar" antes do 1º toque; (3) `ReverAmigo` devolve Certo(AmigoRevelado) | Errado(tentativasRestantes) | Bloqueado(faltamMs) | FalhaAoSalvar, e a tela consulta o bloqueio ao abrir; (4) `Rever(grupoId, participanteId)` também é aberto pelo grafo `grupo` (Participantes sorteado ou concluído), por callback, levando a origem para o Voltar; (5) dentro de `Vez`, a `TelaSegura` vai do passo do PIN até sair do revelado; (6) opcional: calcular o hash ao tocar "Revelar", para o 1º toque não esperar o PBKDF2.
FOLLOW-UP:
- Arquiteto (ADR-13/14, em revisão paralela): os 6 itens do ARCH IMPACT acima; a spec já usa os estados Identidade → Crie um PIN → Raspadinha → Revelado da `Vez`.
- Security-analyst: rever T21/F1 contra a spec: PIN fácil, teclado do sistema (`BasicSecureTextField` + `NumberPassword`), `TelaSegura` no passo do PIN, e o `StringsTest` acima.
- PM: três Open questions novas no DESIGN.md: S19 (o "Pular" fica no passo depois de "Sou eu"), S25 (rever também pelo Grupo depois de "Todos revelaram") e S26 (redação do bloqueio).
