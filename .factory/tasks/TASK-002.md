---
id: TASK-002
title: design system — pôr do sol neon anos 80 (tokens, componentes, padrões)
role: designer
phase: 1
status: DONE
worker:
attempts: 0
---

## Objective
Criar o design system do app (`<REPO>/.factory/design-system.md` + `<REPO>/.factory/tokens.json`) para a direção de arte do CEO: festa noturna numa cidade de praia dos anos 80, pôr do sol neon — magenta, laranja-coral, turquesa e roxo profundo, gradientes de céu ao entardecer, brilho de letreiro. Divertido, mas legível.

## Context
- Objetivo e direção de arte: `<REPO>/.factory/PROJECT.md` → `objective:`; produto, vocabulário e regras: `## Product`, `## Domain`; histórias e telas previstas: `<REPO>/docs/product/TASK-001.md`.
- Plataforma: Android, Jetpack Compose + Material 3 (mapeie cada token para `MaterialTheme` colorScheme/typography/shapes + extensões). Mobile first, retrato; celular passado de mão em mão (leitura a um braço de distância, palco social).
- Sem rede: fontes só as embutidas no app ou do sistema (sem Google Fonts remoto); se propuser fonte de letreiro/display, que seja livre (OFL) e embarcável, e diga qual.
- Moldura sugerida: tema escuro como identidade principal (céu noturno de roxo profundo); documente o mapeamento claro/escuro (o design-reviewer exige os dois temas) — o claro também deve ser "pôr do sol", não um branco genérico.
- A raspadinha precisa de um componente próprio (camada a raspar) e a "marquise/letreiro" de brilho neon é componente de destaque; defina brilho/glow como elevação/efeito tokenizado com alternativa sem blur (legibilidade e desempenho em aparelhos modestos).

## Requirements
1. Seguir `design-spec` §2 (cor: passos, auditoria WCAG real com contraste em cada par; texto de corpo AA no mínimo; neon nunca como cor de texto de corpo sobre neon) e §3 (tokens, componentes por atomic design, padrões, acessibilidade, voz e copy em pt-BR, mapeamento Compose).
2. `tokens.json` no formato do skill, em sincronia com `design-system.md`. Entregue também `<REPO>/docs/design/TASK-002/tokens.css`, que a TASK-003 reutiliza no protótipo.
3. Componentes mínimos: botão (primário/secundário/texto/perigo), campo de texto, chip/tag, item de lista de participante, cartão do grupo, app bar, diálogo/bottom sheet, snackbar, indicador de progresso "N de M", estado vazio, **raspadinha**, **letreiro neon** (título), **fundo gradiente de céu**. Todos os estados.
4. Movimento: durações/easings + versão `reduce motion` (a raspadinha e o brilho têm alternativa estática).
5. Acessibilidade: alvo de toque ≥ 48dp, escala de fonte até 200%, contraste auditado, nada comunicado só por cor, TalkBack (a raspadinha precisa de alternativa acessível para revelar).
6. Gaps conscientes em `## Known gaps`.

## Constraints
- Só escreve `<REPO>/.factory/design-system.md`, `<REPO>/.factory/tokens.json` e `<REPO>/docs/design/TASK-002/`. Nenhum código de produto.
- Nenhuma pergunta ao CEO; use `CEO-DECISION:` com recomendação (máx. 3).

## Acceptance Criteria
- [ ] `design-system.md` completo (princípios, cor com auditoria, tokens, componentes e estados, padrões, acessibilidade, voz, mapeamento Compose).
- [ ] `tokens.json` válido, com hex resolvido e `ref`, claro e escuro; `docs/design/TASK-002/tokens.css` em sincronia.
- [ ] Auditoria de contraste sem falhas para os pares de texto.

## Report — designer, 2026-11-26 22:47–23:14

STATUS: DONE
SUMMARY: Design system "Orla Neon" completo para Android/Compose: cor em 11 passos (split-complementar turquesa 196° + magenta 354° + coral 46°, neutros noite 296° e areia 52°, 8 rampas OKLCH com tom = L*), 74 papéis em 3 camadas, claro "entardecer" e escuro "noite" mapeados por tom; auditoria strict 118 pares, 0 FAIL, 0 WARN. Tipo Righteous (letreiro) + Lexend (texto), ambas OFL e embarcáveis; espaço, forma, elevação, brilho tokenizado (aceso/pintado/plano sem blur), estados, movimento com versão reduzida. Componentes por atomic design com todos os estados, incluindo raspadinha (alternativa de um toque, TalkBack sem vazar o nome, onRevealed antes da animação), letreiro neon e fundo de céu (palco, palco compacto, orla) com calçadão para as ações. Galeria navegável com barra Claro/Escuro, Wire, Reduzido, Sem blur e raspadinha interativa.
CHANGES:
- .factory/design-system.md — direção de arte, princípios, cor (§3.1–3.11 com tabela de rampas, de papéis + mapeamento Compose e a auditoria), tokens não cromáticos, componentes e estados, templates, padrões, acessibilidade, voz e copy pt-BR, mapeamento de plataforma, notas de implementação, 15 design acceptance checks, Known gaps, Later slices, perguntas ao PM
- .factory/tokens.json — palette (8 rampas) · color (74 papéis com light/dark, hex + ref, contrast_on, contrast_kind) · component (72) · font · type (16) · space · radius · elevation · glow · state · motion (+ reduce) · breakpoint · layout
- docs/design/TASK-002/tokens.css — gerado do tokens.json (claro :root, escuro [data-theme=dark] + prefers-color-scheme, wire em cinzas, reduced-motion, prefers-contrast, forced-colors)
- docs/design/TASK-002/components.css — CSS de todos os componentes e templates (reutilizável na TASK-003)
- docs/design/TASK-002/proto.js — barra do protótipo (48 linhas), persiste entre páginas, atalhos ?theme= &mode= &motion= &glow=
- docs/design/TASK-002/index.html — galeria: cor, tipo, ritmo, brilho, cada componente em cada estado, sobreposições com movimento real, raspadinha interativa (55 %, Revelar sem raspar, simulação TalkBack), templates Palco/Palco compacto/Orla, demo de transições
- docs/design/TASK-002/palette.html — gerado por color-audit.py --html
- docs/design/TASK-002/fonts/ — Righteous-Regular.ttf, Lexend-Variable.ttf + OFL-*.txt (google/fonts, OFL 1.1)
- docs/design/TASK-002/tools/build.py, ramps.py — gerador canônico: python build.py <tokens.json> <tokens.css>
VALIDATION:
- python color-audit.py .factory/tokens.json --strict --html docs/design/TASK-002/palette.html → PASS (0 FAIL, 0 WARN) · strict — todo par de texto ≥ 4,5:1 e APCA no alvo nos dois temas
- json.load(.factory/tokens.json) → PASS (JSON válido, 74 papéis com light/dark/ref)
- tokens.css regenerado pelo mesmo script do JSON → em sincronia
- Edge headless, index.html em ?theme=light, ?theme=dark e ?theme=dark&mode=wire → renderiza com as fontes locais; ação principal e raspadinha seguem como primeira leitura em wire (autocrítica: corrigidos anel de foco indevido no campo, raspadinha colidindo com o sol → variante palco compacto, dica sobre o texto)
ISSUES:
- CEO-DECISION: Tema do app · opções: A) segue o tema do sistema (claro "entardecer" e escuro "noite", ambos completos) B) sempre escuro, claro só por um ajuste no app C) só escuro · recomendação: A · seguiu: A
- CEO-DECISION: Fontes embutidas no APK (~220 KB, licença OFL) · opções: A) Righteous no letreiro + Lexend no texto B) só Lexend C) só a fonte do sistema (Roboto) · recomendação: A · seguiu: A
- CEO-DECISION: Botão "Revelar sem raspar" na raspadinha · opções: A) visível desde o início (alternativa de um toque exigida pela WCAG 2.5.1) B) aparece só após 3 s raspando, como a S6 diz hoje C) só com TalkBack · recomendação: A · seguiu: A
FOLLOW-UP:
- TASK-003: reutilizar docs/design/TASK-002/{tokens.css, components.css, proto.js, fonts/} por caminho relativo; desenhar o ícone adaptativo (sol retrô) e o texto de cada tela; usar Palco compacto na revelação.
- PM: ajustar o critério da S6 ("revelar tudo após 3 s") ao que a CEO-DECISION 3 decidir.
- Tech-lead/arquiteto: task do tema antes das telas (Color.kt gerado do tokens.json, check 1 compara cada papel); sem cor dinâmica.
- Known gap para o CEO: tela "Sobre/Licenças" (OFL) e esquemas de alto contraste.

