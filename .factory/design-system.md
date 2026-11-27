# Design system — Amigo Oculto · "Orla Neon"

Versão 1.0 · TASK-002 · plataforma Android (Jetpack Compose + Material 3), retrato, mobile first.

| Fonte da verdade | Caminho |
|---|---|
| Tokens (máquina) | `.factory/tokens.json` — cada papel com hex resolvido + `ref` claro/escuro |
| Tokens para protótipo | `docs/design/TASK-002/tokens.css` (gerado do JSON; nunca editar à mão) |
| Componentes para protótipo | `docs/design/TASK-002/components.css` (TASK-003 reutiliza) |
| Galeria navegável | `docs/design/TASK-002/index.html` — todos os componentes, estados, temas, modos de brilho e movimento; barra do protótipo (Claro/Escuro · Cor/Wire · Movimento/Reduzido · Brilho/Sem blur) e atalhos `?theme=dark&mode=wire&motion=reduce&glow=flat` |
| Barra do protótipo | `docs/design/TASK-002/proto.js` (reutilizável na TASK-003) |
| Auditoria de cor | `docs/design/TASK-002/palette.html` (gerada por `color-audit.py --html`) |
| Gerador | `docs/design/TASK-002/tools/build.py` + `ramps.py` → `python build.py <tokens.json> <tokens.css>` |
| Fontes (OFL) | `docs/design/TASK-002/fonts/` — Righteous + Lexend (variável), com `OFL-*.txt` |

Regra de ouro para quem implementa: tela usa **papel semântico** (`colorScheme.primary`, `AmigoTheme.colors.onSky`) ou **token de componente**; nunca hex, nunca `palette.*` direto. Um literal onde existe token é defeito.

---

## 1. Direção de arte

**Personalidade: Festivo · Luminoso · Cúmplice.**
- *Festivo* — é uma festa na orla: cor quente, letreiro, sol se pondo. Nada de formulário corporativo.
- *Luminoso* — a luz é o material: o neon brilha no escuro e vira letreiro pintado de dia. A luz marca **um** ponto focal por tela.
- *Cúmplice* — o app guarda um segredo de cada pessoa. Nos momentos de passagem a interface baixa a voz: palco limpo, letra grande, nada sobrando na tela.

**Referências e o que cada uma empresta**

| Referência | Empresta |
|---|---|
| Material 3 — color system e tonal palettes (m3.material.io/styles/color/system/overview) | papéis, tons 0–100, mapeamento claro/escuro por tom |
| WCAG 2.2 (w3.org/TR/WCAG22) + APCA (git.apcacontrast.com) | o portão de contraste e o critério de legibilidade no escuro |
| Synthwave / Outrun (en.wikipedia.org/wiki/Synthwave) | sol listrado no horizonte, degradê roxo→magenta→laranja |
| Abertura de *Miami Vice* (en.wikipedia.org/wiki/Miami_Vice) | rosa-choque + turquesa sobre noite, tipografia limpa e grande |
| Calçadão de Copacabana, Burle Marx (pt.wikipedia.org/wiki/Calçadão_de_Copacabana) — imagem não digital | o padrão de ondas como textura da raspadinha e da faixa da orla |
| Raspadinha de loteria (en.wikipedia.org/wiki/Scratchcard) — objeto físico | a película prateada que todo mundo reconhece; "raspe aqui" |
| Spotify Wrapped (newsroom.spotify.com) — produto comparável | degradê saturado com texto enorme e legível; um número/nome por tela |
| Elfster / apps de amigo secreto — produto comparável | o fluxo "quem tirou quem" e o que evitar (listas de pares, contas) |

Hexes amostrados do painel: `#FF44A4` (rosa neon) · `#FF8C53` (coral do poente) · `#59D9DA` (turquesa do letreiro) · `#180C2E` (céu noturno) · `#FFF8F4` (areia ao entardecer).

**Escolhas resultantes**

| Área | Decisão |
|---|---|
| Tipo | **Righteous** (display, OFL, curvas de tubo de neon) só para letreiro e títulos fixos; **Lexend** (texto, OFL, desenhada para leitura, letra larga — boa a um braço de distância). Nome digitado nunca em Righteous. |
| Escala | razão ≈ 1,2 (terça menor): 12 · 14 · 16 · 18 · 22 · 24 · 28 · 32 · 36 · 44 · 56 |
| Ritmo | base 4 dp, passos 8; margem lateral 20 dp (16 abaixo de 360 dp); seções separadas por 24/32 |
| Densidade | baixa: linhas de 64 dp, botões de 56 dp no rodapé, uma coluna |
| Cantos | curvas de tubo: botões e chips em pílula; cartões 24; campos 16; diálogos e sheets 32 |
| Elevação | claro: sombra curta tingida de roxo; escuro: sem sombra, a altura vem do tom do container + brilho só no foco |
| Luz | brilho é token (`glow.*`) com três modos: aceso (escuro), pintado (claro), plano (sem blur) |
| Ícones | Material Symbols **Rounded**, peso 400, preenchimento 0 (1 = estado concluído) |
| Imagem | nenhuma foto. Arte vetorial de linha: sol retrô listrado, palmeira, ondas do calçadão |
| Vazio | ilustração de linha neon (sol + palmeira) com 120 dp, traço `letreiro-primary`, brilho `soft` |

## 2. Princípios

1. **Legível a um braço de distância.** O celular passa de mão em mão: texto que importa ≥ 18 sp nos momentos de passagem, contraste AA auditado, neon nunca é cor de texto de corpo nem fundo de texto.
2. **Uma luz por tela.** Só um elemento brilha (o letreiro ou a ação principal). Dois brilhos = nenhum foco.
3. **O segredo não deixa rastro.** O nome sorteado existe em um único componente (raspadinha), nunca em título, snackbar, anúncio de acessibilidade fora dele, nem em transição compartilhada.
4. **Festa com freio.** Movimento explica (de onde veio, para onde vai); toda animação tem versão estática; brilho tem versão sem blur para aparelho modesto.
5. **Duas luzes, um sistema.** Noite (escuro) e entardecer (claro) usam os mesmos papéis; o claro também é pôr do sol, nunca um branco genérico.

---

## 3. Cor (`design-spec` §2a)

### 3.1 Painel semântico
Referências e hexes no §1. A noite (roxo profundo) é o chão; o poente (magenta → coral) é a emoção; o turquesa é o letreiro que contrasta e o foco.

### 3.2 Psicologia e público
Público: família e colegas de 8 a 80 anos, num celular só, à noite, em festa — inclui gente mais velha e telas com brilho baixo.

| Matiz | Significado aqui | Por que serve |
|---|---|---|
| Magenta 354° (`primary`) | ação, festa, o "agora" | é o neon-símbolo dos anos 80; aparece em ~10 % da tela, só no que se toca |
| Coral 46° (`secondary`) | calor, acolhimento, poente | apoio tonal (botão secundário, contagem); nunca alerta |
| Turquesa 196° (`tertiary`) | letreiro frio, foco, mar | complemento do coral; anel de foco distinto do magenta das ações |
| Noite 296° (neutro de escuro + tinta de texto no claro) | céu, discrição, segredo | roxo profundo pedido pelo CEO; tinta roxa no claro mantém a identidade |
| Areia 52° (neutro do claro) | areia ao entardecer | superfícies quentes no claro em vez de branco puro |
| Erro 27° · Sucesso 152° · Aviso 80° | convenções: vermelho = erro/destrutivo, verde = concluído, âmbar = atenção | aparecem só por evento e **sempre com ícone + texto** |

Colisão consciente: erro (27°) fica entre magenta (354°, 33° de distância) e coral (46°, 19°). Regras: erro é o único vermelho em texto/contorno; marca nunca usa ícone de erro/aviso; todo estado de erro tem ícone `error` + texto; o coral nunca aparece como texto de alerta.

### 3.3 Harmonia cromática
**Split-complementar** com chave no turquesa 196°: complementos divididos em 196 + 150 = 346° (magenta, medido 354°) e 196 + 210 = 46° (coral, medido 46°). Neutros: `noite` 296° (−58° do magenta, análogo ao poente) e `areia` 52° (tinta do coral). Status nos mesmos tons da marca (40 claro / 80 escuro).
Auditoria: `Chromatic hues (OKLCH, C>0.04, light): 46° (13), 80° (3), 152° (3), 197° (10), 296° (10), 354° (14)`.
Exceção justificada: o neutro `noite` passa de C 0,02 (chega a 0,105 nos tons 17–30) porque o CEO pediu "roxo profundo" como cor da paleta; texto e contornos continuam neutros o bastante (C ≤ 0,05 nos tons 70–90).

### 3.4 Proporção 60-30-10

| Papel | Parte | O que é |
|---|---|---|
| Superfícies (`surface`, `sky-*` no palco) | ~60 % | areia (claro) / noite (escuro); no palco o céu ocupa a tela, mas é fundo |
| Estrutura (`surface-container-*`, `on-surface*`, `outline*`, `secondary-container`) | ~30 % | cartões, linhas da lista, texto, botões secundários |
| Acento (`primary`, `letreiro-*`, `glow-*`, `focus-ring`) | ~10 % | a ação principal, o letreiro, o foco — **um ponto focal brilhante por tela** |
| Status (`error/success/warning*`) | fora do orçamento | só quando o evento acontece |

### 3.5 Escalas tonais (primitivas)
Geradas em OKLCH com matiz fixo; **tom = L\* CIELAB** (como o tom HCT do Material: 40 de diferença ≈ 3:1, 50 ≈ 4,5:1); croma afunila nas pontas e é cortado pelo gamut sRGB. Lightness monotônico em todas (auditado).

| ramp | hue | tons (tone:hex) |
|---|---|---|
| `magenta` | 354° | 0 `#000000` · 10 `#3E0022` · 20 `#64003A` · 30 `#8C0053` · 40 `#B7006E` · 50 `#E4008B` · 60 `#FF44A4` · 70 `#FF82B9` · 80 `#FFB0CF` · 90 `#FFD8E7` · 95 `#FFECF3` · 99 `#FFFBFD` · 100 `#FFFFFF` |
| `coral` | 46° | 0 `#000000` · 10 `#341100` · 20 `#562000` · 30 `#793000` · 40 `#9F4200` · 50 `#C75400` · 60 `#F06700` · 70 `#FF8C53` · 80 `#FFB693` · 90 `#FFDBCB` · 95 `#FFEDE5` · 99 `#FFFBFA` · 100 `#FFFFFF` |
| `turquesa` | 196° | 0 `#000000` · 10 `#002020` · 20 `#003737` · 30 `#004F50` · 40 `#00696B` · 50 `#008586` · 60 `#00A1A3` · 70 `#00BEC0` · 80 `#59D9DA` · 90 `#B1EDED` · 95 `#D5F7F7` · 99 `#F5FEFE` · 100 `#FFFFFF` |
| `noite` | 296° | 0 `#000000` · 4 `#120922` · 6 `#180C2E` · 10 `#221140` · 12 `#271547` · 17 `#321E58` · 20 `#392460` · 22 `#3D2966` · 24 `#422D6C` · 30 `#4F3C79` · 40 `#65558E` · 50 `#7D70A0` · 60 `#958BB3` · 70 `#AFA6C9` · 80 `#C9C3DF` · 87 `#DCD7EF` · 90 `#E4E0F6` · 92 `#EAE6F8` · 94 `#EFECFB` · 95 `#F2EFFC` · 96 `#F5F2FD` · 98 `#FAF8FF` · 99 `#FCFCFF` · 100 `#FFFFFF` |
| `areia` | 52° | 0 `#000000` · 4 `#100E0C` · 6 `#171210` · 10 `#221A15` · 12 `#261E19` · 17 `#322822` · 20 `#392E28` · 22 `#3E322B` · 24 `#43372F` · 30 `#53443B` · 40 `#6C5B51` · 50 `#867369` · 60 `#A18D81` · 70 `#BBA79C` · 80 `#D6C3B8` · 87 `#E9D6CB` · 90 `#F1DFD5` · 92 `#F5E5DC` · 94 `#FAEBE2` · 95 `#FCEEE6` · 96 `#FDF1EA` · 98 `#FFF8F4` · 99 `#FFFBFA` · 100 `#FFFFFF` |
| `erro` | 27° | 0 `#000000` · 10 `#410002` · 20 `#690006` · 30 `#93000C` · 40 `#C00013` · 50 `#E03230` · 60 `#FF544C` · 70 `#FF897E` · 80 `#FFB4AA` · 90 `#FFDAD5` · 95 `#FFEDEA` · 99 `#FFFBFB` · 100 `#FFFFFF` |
| `sucesso` | 152° | 0 `#000000` · 10 `#00210C` · 20 `#003919` · 30 `#005227` · 40 `#006D35` · 50 `#008945` · 60 `#1BA658` · 70 `#51C077` · 80 `#89D89F` · 90 `#C3EDCD` · 95 `#DFF7E4` · 99 `#F7FEF9` · 100 `#FFFFFF` |
| `aviso` | 80° | 0 `#000000` · 10 `#271900` · 20 `#422C00` · 30 `#5E4100` · 40 `#7D5800` · 50 `#9C6F00` · 60 `#BD8700` · 70 `#DFA000` · 80 `#F0BF68` · 90 `#FADFB3` · 95 `#FEEFD5` · 99 `#FFFCF7` · 100 `#FFFFFF` |

### 3.6 Arquitetura de tokens
Três camadas, no `tokens.json`:
1. **Primitiva** `palette.<matiz>.<tom>` — só os papéis apontam para ela.
2. **Semântica** `color.<papel>` com `light`, `dark` e `ref` por tema — nomes por função (`primary`, `on-surface`, `outline`), nunca por aparência.
3. **Componente** `component.<nome>.<parte>` → papel, onde o componente precisa de nome próprio (ex.: `raspadinha.foil → scratch-foil`, `chip.revelou.container → success-container`).
Telas ligam camada 2 ou 3. Primitiva em tela = defeito MAJOR, igual a literal.

### 3.7 Papéis funcionais
Categorias: **action** (primary/secondary/tertiary + container + fixed) · **surface** (surface, níveis de container, inverse, tint) · **content** (on-surface, variant, disabled) · **structure** (outline 3:1, outline-variant decorativo) · **feedback** (error, success, warning + containers) · **interaction** (focus-ring, scrim; camadas de estado no §4.7) · **brand** (letreiro, brilho, céu, raspadinha). Sem paleta de dados (o app não tem gráficos).

| role | cat. | light (ref · hex) | dark (ref · hex) | contrast_on · kind | Compose |
|---|---|---|---|---|---|
| `primary` | action | magenta.40 `#B7006E` | magenta.80 `#FFB0CF` | surface, surface-bright, surface-container-lowest, surfac… · text | `colorScheme.primary` |
| `on-primary` | action | magenta.100 `#FFFFFF` | magenta.20 `#64003A` | primary · text | `colorScheme.onPrimary` |
| `primary-container` | action | magenta.90 `#FFD8E7` | magenta.30 `#8C0053` | — · — | `colorScheme.primaryContainer` |
| `on-primary-container` | action | magenta.10 `#3E0022` | magenta.90 `#FFD8E7` | primary-container · body | `colorScheme.onPrimaryContainer` |
| `inverse-primary` | action | magenta.80 `#FFB0CF` | magenta.40 `#B7006E` | inverse-surface · text | `colorScheme.inversePrimary` |
| `secondary` | action | coral.40 `#9F4200` | coral.80 `#FFB693` | surface, surface-bright, surface-container-lowest, surfac… · text | `colorScheme.secondary` |
| `on-secondary` | action | coral.100 `#FFFFFF` | coral.20 `#562000` | secondary · text | `colorScheme.onSecondary` |
| `secondary-container` | action | coral.90 `#FFDBCB` | coral.30 `#793000` | — · — | `colorScheme.secondaryContainer` |
| `on-secondary-container` | action | coral.10 `#341100` | coral.90 `#FFDBCB` | secondary-container · body | `colorScheme.onSecondaryContainer` |
| `tertiary` | action | turquesa.40 `#00696B` | turquesa.80 `#59D9DA` | surface, surface-bright, surface-container-lowest, surfac… · text | `colorScheme.tertiary` |
| `on-tertiary` | action | turquesa.100 `#FFFFFF` | turquesa.20 `#003737` | tertiary · text | `colorScheme.onTertiary` |
| `tertiary-container` | action | turquesa.90 `#B1EDED` | turquesa.30 `#004F50` | — · — | `colorScheme.tertiaryContainer` |
| `on-tertiary-container` | action | turquesa.10 `#002020` | turquesa.90 `#B1EDED` | tertiary-container · body | `colorScheme.onTertiaryContainer` |
| `primary-fixed` | action | magenta.90 `#FFD8E7` | magenta.90 `#FFD8E7` | — · — | `colorScheme.primaryFixed` |
| `primary-fixed-dim` | action | magenta.80 `#FFB0CF` | magenta.80 `#FFB0CF` | — · — | `colorScheme.primaryFixedDim` |
| `on-primary-fixed` | action | magenta.10 `#3E0022` | magenta.10 `#3E0022` | primary-fixed, primary-fixed-dim · text | `colorScheme.onPrimaryFixed` |
| `on-primary-fixed-variant` | action | magenta.30 `#8C0053` | magenta.30 `#8C0053` | primary-fixed · text | `colorScheme.onPrimaryFixedVariant` |
| `secondary-fixed` | action | coral.90 `#FFDBCB` | coral.90 `#FFDBCB` | — · — | `colorScheme.secondaryFixed` |
| `secondary-fixed-dim` | action | coral.80 `#FFB693` | coral.80 `#FFB693` | — · — | `colorScheme.secondaryFixedDim` |
| `on-secondary-fixed` | action | coral.10 `#341100` | coral.10 `#341100` | secondary-fixed, secondary-fixed-dim · text | `colorScheme.onSecondaryFixed` |
| `on-secondary-fixed-variant` | action | coral.30 `#793000` | coral.30 `#793000` | secondary-fixed · text | `colorScheme.onSecondaryFixedVariant` |
| `tertiary-fixed` | action | turquesa.90 `#B1EDED` | turquesa.90 `#B1EDED` | — · — | `colorScheme.tertiaryFixed` |
| `tertiary-fixed-dim` | action | turquesa.80 `#59D9DA` | turquesa.80 `#59D9DA` | — · — | `colorScheme.tertiaryFixedDim` |
| `on-tertiary-fixed` | action | turquesa.10 `#002020` | turquesa.10 `#002020` | tertiary-fixed, tertiary-fixed-dim · text | `colorScheme.onTertiaryFixed` |
| `on-tertiary-fixed-variant` | action | turquesa.30 `#004F50` | turquesa.30 `#004F50` | tertiary-fixed · text | `colorScheme.onTertiaryFixedVariant` |
| `surface` | surface | areia.98 `#FFF8F4` | noite.6 `#180C2E` | — · — | `colorScheme.surface + background` |
| `surface-dim` | surface | areia.87 `#E9D6CB` | noite.6 `#180C2E` | — · — | `colorScheme.surfaceDim` |
| `surface-bright` | surface | areia.98 `#FFF8F4` | noite.24 `#422D6C` | — · — | `colorScheme.surfaceBright` |
| `surface-container-lowest` | surface | areia.100 `#FFFFFF` | noite.4 `#120922` | — · — | `colorScheme.surfaceContainerLowest` |
| `surface-container-low` | surface | areia.96 `#FDF1EA` | noite.10 `#221140` | — · — | `colorScheme.surfaceContainerLow` |
| `surface-container` | surface | areia.94 `#FAEBE2` | noite.12 `#271547` | — · — | `colorScheme.surfaceContainer` |
| `surface-container-high` | surface | areia.92 `#F5E5DC` | noite.17 `#321E58` | — · — | `colorScheme.surfaceContainerHigh` |
| `surface-container-highest` | surface | areia.90 `#F1DFD5` | noite.22 `#3D2966` | — · — | `colorScheme.surfaceContainerHighest` |
| `surface-variant` | surface | noite.90 `#E4E0F6` | noite.30 `#4F3C79` | — · — | `colorScheme.surfaceVariant` |
| `inverse-surface` | surface | noite.20 `#392460` | areia.90 `#F1DFD5` | — · — | `colorScheme.inverseSurface` |
| `surface-tint` | surface | magenta.40 `#B7006E` | magenta.80 `#FFB0CF` | — · — | `colorScheme.surfaceTint` |
| `on-surface` | content | noite.10 `#221140` | areia.90 `#F1DFD5` | surface, surface-dim, surface-bright, surface-container-l… · body | `colorScheme.onSurface + onBackground` |
| `on-surface-variant` | content | noite.30 `#4F3C79` | noite.80 `#C9C3DF` | surface, surface-dim, surface-bright, surface-container-l… · text | `colorScheme.onSurfaceVariant` |
| `inverse-on-surface` | content | areia.95 `#FCEEE6` | noite.20 `#392460` | inverse-surface · text | `colorScheme.inverseOnSurface` |
| `disabled-content` | content | noite.10 `#221140` α0.38 | areia.90 `#F1DFD5` α0.38 | surface · exempt | `AmigoTheme.colors.disabledContent` |
| `disabled-container` | content | noite.10 `#221140` α0.12 | areia.90 `#F1DFD5` α0.12 | — · — | `AmigoTheme.colors.disabledContainer` |
| `outline` | structure | noite.50 `#7D70A0` | noite.60 `#958BB3` | surface, surface-dim, surface-bright, surface-container-l… · ui | `colorScheme.outline` |
| `outline-variant` | structure | noite.80 `#C9C3DF` | noite.30 `#4F3C79` | surface · exempt | `colorScheme.outlineVariant` |
| `error` | feedback | erro.40 `#C00013` | erro.80 `#FFB4AA` | surface, surface-bright, surface-container-lowest, surfac… · text | `colorScheme.error` |
| `on-error` | feedback | erro.100 `#FFFFFF` | erro.20 `#690006` | error · text | `colorScheme.onError` |
| `error-container` | feedback | erro.90 `#FFDAD5` | erro.30 `#93000C` | — · — | `colorScheme.errorContainer` |
| `on-error-container` | feedback | erro.10 `#410002` | erro.90 `#FFDAD5` | error-container · body | `colorScheme.onErrorContainer` |
| `success` | feedback | sucesso.40 `#006D35` | sucesso.80 `#89D89F` | surface, surface-bright, surface-container-lowest, surfac… · text | `AmigoTheme.colors.success` |
| `on-success` | feedback | sucesso.100 `#FFFFFF` | sucesso.20 `#003919` | success · text | `AmigoTheme.colors.onSuccess` |
| `success-container` | feedback | sucesso.90 `#C3EDCD` | sucesso.30 `#005227` | — · — | `AmigoTheme.colors.successContainer` |
| `on-success-container` | feedback | sucesso.10 `#00210C` | sucesso.90 `#C3EDCD` | success-container · body | `AmigoTheme.colors.onSuccessContainer` |
| `warning` | feedback | aviso.40 `#7D5800` | aviso.80 `#F0BF68` | surface, surface-bright, surface-container-lowest, surfac… · text | `AmigoTheme.colors.warning` |
| `on-warning` | feedback | aviso.100 `#FFFFFF` | aviso.20 `#422C00` | warning · text | `AmigoTheme.colors.onWarning` |
| `warning-container` | feedback | aviso.90 `#FADFB3` | aviso.30 `#5E4100` | — · — | `AmigoTheme.colors.warningContainer` |
| `on-warning-container` | feedback | aviso.10 `#271900` | aviso.90 `#FADFB3` | warning-container · body | `AmigoTheme.colors.onWarningContainer` |
| `focus-ring` | interaction | turquesa.40 `#00696B` | turquesa.80 `#59D9DA` | surface, surface-dim, surface-bright, surface-container-l… · ui | `AmigoTheme.colors.focusRing` |
| `scrim` | interaction | noite.4 `#120922` α0.56 | noite.4 `#120922` α0.56 | — · — | `colorScheme.scrim` |
| `letreiro-primary` | brand | magenta.40 `#B7006E` | magenta.90 `#FFD8E7` | surface, surface-container-low, sky-zenith, sky-high, sky… · large | `AmigoTheme.colors.letreiroPrimary` |
| `letreiro-tertiary` | brand | turquesa.40 `#00696B` | turquesa.90 `#B1EDED` | surface, surface-container-low, sky-zenith, sky-high, sky… · large | `AmigoTheme.colors.letreiroTertiary` |
| `glow-primary` | brand | turquesa.80 `#59D9DA` | magenta.60 `#FF44A4` | — · — | `AmigoTheme.colors.glowPrimary` |
| `glow-tertiary` | brand | magenta.80 `#FFB0CF` | turquesa.70 `#00BEC0` | — · — | `AmigoTheme.colors.glowTertiary` |
| `sky-zenith` | brand | noite.90 `#E4E0F6` | noite.4 `#120922` | — · — | `AmigoTheme.colors.skyZenith` |
| `sky-high` | brand | magenta.90 `#FFD8E7` | noite.17 `#321E58` | — · — | `AmigoTheme.colors.skyHigh` |
| `sky-low` | brand | coral.90 `#FFDBCB` | magenta.20 `#64003A` | — · — | `AmigoTheme.colors.skyLow` |
| `sky-horizon` | brand | coral.80 `#FFB693` | coral.40 `#9F4200` | — · — | `AmigoTheme.colors.skyHorizon` |
| `sun-top` | brand | coral.70 `#FF8C53` | coral.80 `#FFB693` | — · — | `AmigoTheme.colors.sunTop` |
| `sun-bottom` | brand | magenta.60 `#FF44A4` | magenta.60 `#FF44A4` | — · — | `AmigoTheme.colors.sunBottom` |
| `sea` | brand | turquesa.70 `#00BEC0` | turquesa.60 `#00A1A3` | — · — | `AmigoTheme.colors.sea` |
| `on-sky` | brand | noite.10 `#221140` | areia.95 `#FCEEE6` | sky-zenith, sky-high, sky-low · body | `AmigoTheme.colors.onSky` |
| `on-sky-variant` | brand | noite.30 `#4F3C79` | noite.80 `#C9C3DF` | sky-zenith, sky-high · text | `AmigoTheme.colors.onSkyVariant` |
| `scratch-foil` | brand | noite.80 `#C9C3DF` | noite.80 `#C9C3DF` | — · — | `AmigoTheme.colors.scratchFoil` |
| `scratch-sheen-a` | brand | magenta.90 `#FFD8E7` α0.55 | magenta.90 `#FFD8E7` α0.55 | — · — | `AmigoTheme.colors.scratchSheenA` |
| `scratch-sheen-b` | brand | turquesa.90 `#B1EDED` α0.55 | turquesa.90 `#B1EDED` α0.55 | — · — | `AmigoTheme.colors.scratchSheenB` |
| `on-scratch-foil` | brand | noite.10 `#221140` | noite.10 `#221140` | scratch-foil · text | `AmigoTheme.colors.onScratchFoil` |

`kind` pertence ao papel desenhado por cima (fg). `surface-dim` existe para completar o `ColorScheme` e **não recebe texto de acento** (só `on-surface`).

### 3.8 Mapeamento claro ↔ escuro
Por tom, nunca invertido: acentos 40 → 80; `on-` 100 → 20; containers 90 → 30; `on-*-container` 10 → 90; superfícies areia 98 → noite 6; containers sobem de tom no escuro (4 · 10 · 12 · 17 · 22) em vez de sombra; texto noite 10 → areia 90 (branco quente sobre roxo frio, como luz de letreiro).

| Além da troca de token | Claro — "Entardecer" | Escuro — "Noite na orla" |
|---|---|---|
| Céu | lilás → rosa → pêssego → coral | noite → roxo → magenta escuro → laranja no horizonte |
| Brilho | **pintado**: sombra dura deslocada 2–3 dp, sem blur (letreiro de dia) | **aceso**: 2–3 camadas de blur na cor `glow-*` |
| Elevação | sombra curta tingida `noite.10` a 22 % | sem sombra; tom do container (`elevation.N.dark`) |
| Bordas | cartões com 1 dp `outline-variant` | sem borda; só o tom separa |
| Película da raspadinha | `noite.80` prateada | a mesma — é material físico, igual nos dois temas |
| Ilustração | traço `letreiro-primary` magenta 40 | traço magenta 90 com brilho `soft` |

Sem preto puro (a superfície mais escura é `noite.4 #120922`); nenhum preenchimento grande saturado no escuro — o magenta 80 do botão é pastel, a saturação fica no brilho.

### 3.9 Acessibilidade e contraste
- **Portão WCAG 2.2 AA**: corpo e texto 4,5:1; texto grande (letreiro ≥ 24 sp) 3:1; não-texto com significado (contorno de campo, anel de foco, barra de progresso) 3:1. Resultado: **118 pares, 0 falhas, 0 avisos APCA** (tabela no §3.11). Todos os pares de texto passam 4,5:1 nos dois temas, inclusive `on-sky` sobre as três faixas de céu onde texto é permitido.
- **APCA** (consultivo) atingido em todos os pares: corpo Lc ≥ 75, texto ≥ 60, grande ≥ 45, UI ≥ 30.
- **Neon nunca é texto de corpo sobre neon**: os tons vivos (`magenta.60`, `turquesa.70`) só existem como `glow-*` (decorativo, sem texto em cima). O letreiro usa magenta 40 (claro) / 90 (escuro) — passa até como texto de corpo.
- **Cor nunca é o único sinal (1.4.1)**: Pendente = contorno + ampulheta + "Pendente"; Revelou = preenchido + check + "Revelou"; erro = contorno 2 dp + ícone + mensagem; progresso = barra + "3 de 7 revelaram".
- **CVD**: protan/deutan confundem `error` (27°) com `success` (152°) — por isso ícone e texto em todo status; tritan aproxima `tertiary` e `success` — o turquesa nunca indica status. Em escala de cinza os pares de status diferem por forma (contorno × preenchido) e ícone.
- **Alto contraste**: esquemas `lightHigh/darkHigh` ficam para depois (Known gaps); a base já usa `on-surface-variant` ≥ 7:1 no claro.

### 3.10 Plataforma (Android)
- `lightColorScheme(...)` / `darkColorScheme(...)` com **todos** os papéis da coluna Compose — nenhum parâmetro fica no padrão roxo do Material.
- **Cor dinâmica (Material You) desligada**: produto guiado por marca; o papel de parede do usuário não pode trocar o pôr do sol. Decisão de design, sem fallback dinâmico.
- Tema segue o sistema (`isSystemInDarkTheme()`); ver CEO-DECISION no relatório da TASK-002.
- Papéis fora do `ColorScheme` em `AmigoTheme.colors` (`@Immutable data class AmigoColors` + `staticCompositionLocalOf`), um valor por tema, mesmo hex do JSON.
- Barras do sistema: edge-to-edge transparente; ícones escuros no claro, claros no escuro (`SystemBarStyle.auto`).
- Web (protótipo): variáveis CSS, claro em `:root`, escuro em `[data-theme="dark"]` e `prefers-color-scheme`, `color-scheme` declarado, `prefers-contrast: more` e `forced-colors` tratados em `tokens.css`.

### 3.11 Color audit

`python color-audit.py .factory/tokens.json --strict --html docs/design/TASK-002/palette.html`

Themes: light, dark · roles: 74 · pairs: 118 · palette ramps: 8
Chromatic hues (OKLCH, C>0.04, light): 46° (13), 80° (3), 152° (3), 197° (10), 296° (10), 354° (14)
Targets: body 4.5:1 · Lc 75 | text 4.5:1 · Lc 60 | large 3:1 · Lc 45 | ui 3:1 · Lc 30 | exempt —  (~ = orientation guessed: APCA takes the weaker polarity)

| pair (fg / bg) | kind | light | dark | result |
|---|---|---|---|---|
| primary / surface | text | 6.17 · Lc 76 | 10.93 · Lc 72 | PASS |
| primary / surface-bright | text | 6.17 · Lc 76 | 6.78 · Lc 65 | PASS |
| primary / surface-container-lowest | text | 6.48 · Lc 80 | 11.36 · Lc 72 | PASS |
| primary / surface-container-low | text | 5.85 · Lc 73 | 10.12 · Lc 71 | PASS |
| primary / surface-container | text | 5.57 · Lc 69 | 9.62 · Lc 70 | PASS |
| primary / surface-container-high | text | 5.29 · Lc 66 | 8.45 · Lc 69 | PASS |
| primary / surface-container-highest | text | 5.02 · Lc 63 | 7.24 · Lc 66 | PASS |
| on-primary / primary | text | 6.48 · Lc 85 | 7.71 · Lc 65 | PASS |
| on-primary-container / primary-container | body | 13.22 · Lc 86 | 7.24 · Lc 75 | PASS |
| inverse-primary / inverse-surface | text | 7.75 · Lc 67 | 5.02 · Lc 63 | PASS |
| secondary / surface | text | 6.14 · Lc 78 | 10.93 · Lc 72 | PASS |
| secondary / surface-bright | text | 6.14 · Lc 78 | 6.78 · Lc 65 | PASS |
| secondary / surface-container-lowest | text | 6.45 · Lc 81 | 11.37 · Lc 72 | PASS |
| secondary / surface-container-low | text | 5.82 · Lc 74 | 10.12 · Lc 71 | PASS |
| secondary / surface-container | text | 5.55 · Lc 71 | 9.63 · Lc 70 | PASS |
| secondary / surface-container-high | text | 5.26 · Lc 68 | 8.46 · Lc 69 | PASS |
| secondary / surface-container-highest | text | 5.00 · Lc 64 | 7.24 · Lc 66 | PASS |
| on-secondary / secondary | text | 6.45 · Lc 86 | 7.72 · Lc 66 | PASS |
| on-secondary-container / secondary-container | body | 13.25 · Lc 87 | 7.27 · Lc 77 | PASS |
| tertiary / surface | text | 6.18 · Lc 78 | 10.93 · Lc 72 | PASS |
| tertiary / surface-bright | text | 6.18 · Lc 78 | 6.78 · Lc 65 | PASS |
| tertiary / surface-container-lowest | text | 6.50 · Lc 82 | 11.36 · Lc 72 | PASS |
| tertiary / surface-container-low | text | 5.86 · Lc 75 | 10.11 · Lc 71 | PASS |
| tertiary / surface-container | text | 5.58 · Lc 71 | 9.62 · Lc 70 | PASS |
| tertiary / surface-container-high | text | 5.30 · Lc 68 | 8.45 · Lc 69 | PASS |
| tertiary / surface-container-highest | text | 5.03 · Lc 65 | 7.24 · Lc 66 | PASS |
| on-tertiary / tertiary | text | 6.50 · Lc 87 | 7.72 · Lc 67 | PASS |
| on-tertiary-container / tertiary-container | body | 13.20 · Lc 87 | 7.25 · Lc 77 | PASS |
| on-primary-fixed / primary-fixed | text | 13.22 · Lc 86 | 13.22 · Lc 86 | PASS |
| on-primary-fixed / primary-fixed-dim | text | 10.07 · Lc 71 | 10.07 · Lc 71 | PASS |
| on-primary-fixed-variant / primary-fixed | text | 7.24 · Lc 72 | 7.24 · Lc 72 | PASS |
| on-secondary-fixed / secondary-fixed | text | 13.25 · Lc 87 | 13.25 · Lc 87 | PASS |
| on-secondary-fixed / secondary-fixed-dim | text | 10.08 · Lc 71 | 10.08 · Lc 71 | PASS |
| on-secondary-fixed-variant / secondary-fixed | text | 7.27 · Lc 74 | 7.27 · Lc 74 | PASS |
| on-tertiary-fixed / tertiary-fixed | text | 13.20 · Lc 87 | 13.20 · Lc 87 | PASS |
| on-tertiary-fixed / tertiary-fixed-dim | text | 10.07 · Lc 72 | 10.07 · Lc 72 | PASS |
| on-tertiary-fixed-variant / tertiary-fixed | text | 7.25 · Lc 74 | 7.25 · Lc 74 | PASS |
| on-surface / surface | body | 16.35 · Lc 100 | 14.37 · Lc 89 | PASS |
| on-surface / surface-dim | body | 12.23 · Lc 82 | 14.37 · Lc 89 | PASS |
| on-surface / surface-bright | body | 16.35 · Lc 100 | 8.91 · Lc 81 | PASS |
| on-surface / surface-container-lowest | body | 17.18 · Lc 104 | 14.94 · Lc 89 | PASS |
| on-surface / surface-container-low | body | 15.50 · Lc 97 | 13.30 · Lc 88 | PASS |
| on-surface / surface-container | body | 14.77 · Lc 94 | 12.66 · Lc 87 | PASS |
| on-surface / surface-container-high | body | 14.01 · Lc 90 | 11.12 · Lc 85 | PASS |
| on-surface / surface-container-highest | body | 13.30 · Lc 87 | 9.52 · Lc 83 | PASS |
| on-surface / surface-variant | body | 13.33 · Lc 87 | 7.21 · Lc 77 | PASS |
| on-surface-variant / surface | text | 8.86 · Lc 88 | 10.93 · Lc 72 | PASS |
| on-surface-variant / surface-dim | text | 6.63 · Lc 69 | 10.93 · Lc 72 | PASS |
| on-surface-variant / surface-bright | text | 8.86 · Lc 88 | 6.78 · Lc 65 | PASS |
| on-surface-variant / surface-container-lowest | text | 9.31 · Lc 91 | 11.36 · Lc 72 | PASS |
| on-surface-variant / surface-container-low | text | 8.40 · Lc 84 | 10.11 · Lc 71 | PASS |
| on-surface-variant / surface-container | text | 8.00 · Lc 81 | 9.62 · Lc 70 | PASS |
| on-surface-variant / surface-container-high | text | 7.59 · Lc 78 | 8.45 · Lc 68 | PASS |
| on-surface-variant / surface-container-highest | text | 7.21 · Lc 74 | 7.24 · Lc 66 | PASS |
| on-surface-variant / surface-variant | text | 7.23 · Lc 75 | 5.48 · Lc 60 | PASS |
| inverse-on-surface / inverse-surface | text | 11.60 · Lc 91~ | 10.19 · Lc 82~ | PASS |
| disabled-content / surface | exempt | 2.38 · Lc 46 | 2.99 · Lc 20 | PASS |
| outline / surface | ui | 4.25 · Lc 68 | 5.86 · Lc 42 | PASS |
| outline / surface-dim | ui | 3.18 · Lc 49 | 5.86 · Lc 42 | PASS |
| outline / surface-bright | ui | 4.25 · Lc 68 | 3.63 · Lc 35 | PASS |
| outline / surface-container-lowest | ui | 4.47 · Lc 71 | 6.09 · Lc 42 | PASS |
| outline / surface-container-low | ui | 4.03 · Lc 64 | 5.42 · Lc 41 | PASS |
| outline / surface-container | ui | 3.84 · Lc 61 | 5.16 · Lc 41 | PASS |
| outline / surface-container-high | ui | 3.65 · Lc 57 | 4.53 · Lc 39 | PASS |
| outline / surface-container-highest | ui | 3.46 · Lc 54 | 3.88 · Lc 36 | PASS |
| outline-variant / surface | exempt | 1.62 · Lc 27 | 1.99 · Lc 10 | PASS |
| error / surface | text | 6.15 · Lc 76 | 10.93 · Lc 72 | PASS |
| error / surface-bright | text | 6.15 · Lc 76 | 6.78 · Lc 65 | PASS |
| error / surface-container-lowest | text | 6.46 · Lc 79 | 11.36 · Lc 72 | PASS |
| error / surface-container-low | text | 5.83 · Lc 72 | 10.11 · Lc 71 | PASS |
| error / surface-container | text | 5.55 · Lc 69 | 9.62 · Lc 70 | PASS |
| error / surface-container-high | text | 5.27 · Lc 66 | 8.45 · Lc 69 | PASS |
| error / surface-container-highest | text | 5.00 · Lc 62 | 7.24 · Lc 66 | PASS |
| on-error / error | text | 6.46 · Lc 85 | 7.71 · Lc 65 | PASS |
| on-error-container / error-container | body | 13.25 · Lc 86 | 7.23 · Lc 75 | PASS |
| success / surface | text | 6.17 · Lc 78 | 10.95 · Lc 72 | PASS |
| success / surface-bright | text | 6.17 · Lc 78 | 6.79 · Lc 65 | PASS |
| success / surface-container-lowest | text | 6.48 · Lc 82 | 11.39 · Lc 72 | PASS |
| success / surface-container-low | text | 5.85 · Lc 74 | 10.13 · Lc 71 | PASS |
| success / surface-container | text | 5.57 · Lc 71 | 9.64 · Lc 70 | PASS |
| success / surface-container-high | text | 5.29 · Lc 68 | 8.47 · Lc 69 | PASS |
| success / surface-container-highest | text | 5.02 · Lc 65 | 7.25 · Lc 66 | PASS |
| on-success / success | text | 6.48 · Lc 87 | 7.75 · Lc 67 | PASS |
| on-success-container / success-container | body | 13.34 · Lc 87 | 7.30 · Lc 77 | PASS |
| warning / surface | text | 6.12 · Lc 78 | 10.93 · Lc 72 | PASS |
| warning / surface-bright | text | 6.12 · Lc 78 | 6.78 · Lc 65 | PASS |
| warning / surface-container-lowest | text | 6.43 · Lc 82 | 11.36 · Lc 72 | PASS |
| warning / surface-container-low | text | 5.80 · Lc 75 | 10.11 · Lc 71 | PASS |
| warning / surface-container | text | 5.52 · Lc 71 | 9.62 · Lc 70 | PASS |
| warning / surface-container-high | text | 5.24 · Lc 68 | 8.45 · Lc 68 | PASS |
| warning / surface-container-highest | text | 4.97 · Lc 65 | 7.24 · Lc 66 | PASS |
| on-warning / warning | text | 6.43 · Lc 87 | 7.76 · Lc 67 | PASS |
| on-warning-container / warning-container | body | 13.28 · Lc 87 | 7.29 · Lc 77 | PASS |
| focus-ring / surface | ui | 6.18 · Lc 78 | 10.93 · Lc 72 | PASS |
| focus-ring / surface-dim | ui | 4.62 · Lc 60 | 10.93 · Lc 72 | PASS |
| focus-ring / surface-bright | ui | 6.18 · Lc 78 | 6.78 · Lc 65 | PASS |
| focus-ring / surface-container-lowest | ui | 6.50 · Lc 82 | 11.36 · Lc 72 | PASS |
| focus-ring / surface-container-low | ui | 5.86 · Lc 75 | 10.11 · Lc 71 | PASS |
| focus-ring / surface-container | ui | 5.58 · Lc 71 | 9.62 · Lc 70 | PASS |
| focus-ring / surface-container-high | ui | 5.30 · Lc 68 | 8.45 · Lc 69 | PASS |
| focus-ring / surface-container-highest | ui | 5.03 · Lc 65 | 7.24 · Lc 66 | PASS |
| focus-ring / primary-container | ui | 5.02 · Lc 65 | 5.52 · Lc 59 | PASS |
| letreiro-primary / surface | large | 6.17 · Lc 76 | 14.35 · Lc 88 | PASS |
| letreiro-primary / surface-container-low | large | 5.85 · Lc 73 | 13.28 · Lc 88 | PASS |
| letreiro-primary / sky-zenith | large | 5.03 · Lc 63~ | 14.92 · Lc 89~ | PASS |
| letreiro-primary / sky-high | large | 5.01 · Lc 63~ | 11.10 · Lc 84~ | PASS |
| letreiro-primary / sky-low | large | 5.02 · Lc 63~ | 10.12 · Lc 81~ | PASS |
| letreiro-tertiary / surface | large | 6.18 · Lc 78 | 14.33 · Lc 88 | PASS |
| letreiro-tertiary / surface-container-low | large | 5.86 · Lc 75 | 13.26 · Lc 87 | PASS |
| letreiro-tertiary / sky-zenith | large | 5.04 · Lc 65~ | 14.90 · Lc 88~ | PASS |
| letreiro-tertiary / sky-high | large | 5.02 · Lc 65~ | 11.08 · Lc 84~ | PASS |
| letreiro-tertiary / sky-low | large | 5.03 · Lc 65~ | 10.11 · Lc 80~ | PASS |
| on-sky / sky-zenith | body | 13.33 · Lc 87 | 17.02 · Lc 98 | PASS |
| on-sky / sky-high | body | 13.28 · Lc 87 | 12.66 · Lc 94 | PASS |
| on-sky / sky-low | body | 13.29 · Lc 87 | 11.55 · Lc 92 | PASS |
| on-sky-variant / sky-zenith | text | 7.23 · Lc 75 | 11.36 · Lc 72 | PASS |
| on-sky-variant / sky-high | text | 7.20 · Lc 74 | 8.45 · Lc 68 | PASS |
| on-scratch-foil / scratch-foil | text | 10.11 · Lc 71 | 10.11 · Lc 71 | PASS |

RESULT: PASS (0 FAIL, 0 WARN) · strict

---

## 4. Tokens não cromáticos

### 4.1 Tipografia
Fontes embarcadas em `res/font/` (sem Google Fonts por download — app offline): `righteous_regular.ttf` (43 KB) e `lexend_variable.ttf` (176 KB, eixo `wght`, `FontVariation` API 26+). Licença SIL OFL 1.1: os arquivos `OFL-*.txt` vão junto do APK (`assets/licenses/`). Glifos latin + latin-ext (ã, õ, ç, é ok).

| Papel M3 | Família | Tamanho/linha (sp) | Peso | Tracking | Uso |
|---|---|---|---|---|---|
| displayLarge | Righteous | 56/64 | 400 | −0,5 | wordmark "Amigo Oculto" |
| displayMedium | Righteous | 44/52 | 400 | 0 | letreiro do palco ("Sua vez", "Todos revelaram") |
| displaySmall | Righteous | 36/44 | 400 | 0 | letreiro menor, título de estado vazio grande |
| headlineLarge | Lexend | 32/40 | 700 | 0 | nome na confirmação de identidade |
| headlineMedium | Lexend | 28/36 | 700 | 0 | título de tela de palco em texto |
| headlineSmall | Lexend | 24/32 | 700 | 0 | título de diálogo, nome do grupo no cartão |
| titleLarge | Lexend | 22/28 | 600 | 0 | título da app bar, "Raspe aqui" |
| titleMedium | Lexend | 18/24 | 600 | 0,1 | nome no item da lista, rótulo do progresso |
| titleSmall | Lexend | 16/22 | 600 | 0,1 | subtítulo de seção |
| bodyLarge | Lexend | 18/28 | 400 | 0 | instrução no palco (leitura a um braço) |
| bodyMedium | Lexend | 16/24 | 400 | 0 | corpo padrão, texto digitado, snackbar |
| bodySmall | Lexend | 14/20 | 400 | 0,1 | texto de apoio, nota de privacidade |
| labelLarge | Lexend | 16/20 | 600 | 0,1 | rótulo de botão |
| labelMedium | Lexend | 14/18 | 600 | 0,2 | chip |
| labelSmall | Lexend | 12/16 | 600 | 0,4 | contador de caracteres; menor tamanho permitido |
| **revealName** (extensão) | Lexend | 40/48 | 800 | −0,25 | o nome revelado na raspadinha |

Regras: sentence case (sem CAIXA ALTA corrida); números de progresso com `fontFeatureSettings = "tnum"`; Righteous só para texto fixo de até 4 palavras; `revealName` usa auto-ajuste 40 → 28 sp e até 3 linhas (nomes de até 40 caracteres); tudo em `sp`, escala até 200 % sem corte (ver §7). Display segue a escala não linear do Android 14+; abaixo da API 34, o letreiro limita a escala em 1,5× (só ele).

### 4.2 Espaçamento (base 4 dp)
`space.0 0 · 1 4 · 2 8 · 3 12 · 4 16 · 5 20 · 6 24 · 8 32 · 10 40 · 12 48 · 16 64`.
Uso: dentro de componente 4–12; entre itens de lista 8; entre grupos de conteúdo 24; antes do rodapé de ação 32; padding de cartão 20; padding de diálogo 24.

### 4.3 Layout e tamanhos de tela
| Token | Valor | Nota |
|---|---|---|
| `breakpoint.compact / medium / expanded` | 0 / 600 / 840 dp | uma coluna em todos |
| `layout.gutter` | 20 dp (16 dp abaixo de 360 dp; 24 dp ≥ 600 dp) | margem lateral |
| `layout.contentMax` | 560 dp | coluna centralizada em medium/expanded e paisagem |
| `layout.touchTarget` | 48 dp | mínimo de qualquer alvo |
| `layout.buttonHeight` | 56 dp (rodapé, palco) · 48 dp (inline, diálogo) | |
| `layout.appBar` | 64 dp | |
| `layout.raspadinhaMaxWidth` · aspecto | 360 dp · 4:3 mínimo (cresce com o texto) | |

Paisagem e tablet: mesma coluna de 560 dp, céu estica; sem layout de duas colunas neste slice.

### 4.4 Forma
`radius.none 0 · xs 6 · sm 10 · md 16 · lg 24 · xl 32 · full 999`.
Compose `Shapes(extraSmall = 6, small = 10, medium = 16, large = 24, extraLarge = 32)`; botões e chips usam `CircleShape` (pílula). Campo 16 · item de lista 16 · cartão e raspadinha 24 · diálogo e sheet 32 · snackbar 10.

### 4.5 Elevação
| Nível | Claro (sombra) | Escuro (tom) | Uso |
|---|---|---|---|
| 0 | nenhuma | `surface` | tela |
| 1 | 1 dp | `surface-container-low` | item de lista, sheet |
| 2 | 3 dp | `surface-container` | cartão do grupo, app bar rolada |
| 3 | 6 dp | `surface-container-high` | diálogo |
| 4 | 8 dp | `surface-container-highest` | raspadinha, snackbar (inverse) |
Sombra no claro: `noite.10` a 22 % + 18 % de contato. No escuro, nenhuma sombra (Compose: `tonalElevation` via tom fixo, `shadowElevation = 0`).

### 4.6 Brilho (glow) — efeito tokenizado
| Nível | Escuro — aceso | Claro — pintado | Uso |
|---|---|---|---|
| `glow.soft` | 1 camada blur 8 dp, α 0,55 | deslocamento 0/2 dp, sem blur | ação principal do palco, ilustração |
| `glow.sign` | blur 2 · 10 · 24 dp, α 0,9 · 0,6 · 0,35 | deslocamento 2/2 dp | letreiro M/S |
| `glow.hero` | blur 3 · 16 · 40 dp, α 0,95 · 0,65 · 0,4 | deslocamento 3/3 dp | wordmark, raspadinha revelada |
| `glow.flat` (sem blur, os dois temas) | contorno 2 dp na cor `glow-*` atrás do texto + halo radial (raio 1,4× o elemento, α 0,35 escuro / 0,5 claro) | idem | aparelho modesto, economia de bateria |

Cores: `glow-primary` (escuro magenta 60 / claro turquesa 80 — a sombra pintada turquesa atrás do magenta é o "letreiro de dia") e `glow-tertiary` (escuro turquesa 70 / claro magenta 80).
**Quando usar `flat`**: `ActivityManager.isLowRamDevice()` ou `PowerManager.isPowerSaveMode` — calculado uma vez no tema (`AmigoTheme.glow.mode`). Brilho em caixa (botão, cartão) é **sempre** halo radial desenhado em `drawBehind` (sem `Modifier.blur`, que só existe na API 31+); blur só em texto (`TextStyle.shadow`, todas as APIs). Brilho nunca pisca em repouso.

### 4.7 Camadas de estado
Opacidade da cor do conteúdo sobre o container: hover 8 % · foco 10 % · pressionado 10 % · arrastado 16 %; desabilitado = conteúdo `on-surface` 38 %, container `on-surface` 12 % (`disabled-content`, `disabled-container`). Ripple do Material 3 com a cor do conteúdo. Foco visível é **sempre** o anel `focus-ring` 2 dp com 2 dp de folga — a camada de 10 % sozinha não basta.

### 4.8 Movimento
| Duração | ms | Uso |
|---|---|---|
| `instant` | 0 | mudança sem transição |
| `fade` / `fast` | 120 | esmaecer, saída, troca de estado pequeno |
| `base` | 220 | entrada de componente, troca de tela, diálogo |
| `slow` | 360 | bottom sheet, sol subindo, superfície grande |
| `reveal` | 480 | película sumindo + nome aparecendo |
| `flicker` | 900 | letreiro "acendendo" (só escuro, só na entrada) |
| `hint` | 1600 | ciclo da dica "raspe" (máx. 3 ciclos) |

Easings: `standard (.2,0,0,1)` · `decelerate (0,0,0,1)` entrando · `accelerate (.3,0,1,1)` saindo · `emphasizedDecelerate (.05,.7,.1,1)` · `emphasizedAccelerate (.3,0,.8,.15)`. Springs: `reveal` (amortecimento 0,6, rigidez 380 — o nome "salta" de 0,92 → 1) · `press` (1,0 / 1500 — botão 0,98 ao pressionar). Anima só `alpha`, `translation`, `scale` (`graphicsLayer`), nunca layout.

Coreografia: navegação para frente = eixo X compartilhado (entra deslizando 8 % + fade em `base emphasizedDecelerate`; sai fade `fast`); voltar = espelho; entrar no **palco** = "a luz muda": fade-through (sai 120, entra 220 com escala 0,96 → 1). Diálogo = fade + escala 0,92 → 1 em `base`; sheet = sobe em `slow emphasizedDecelerate`, desce em `base emphasizedAccelerate`; snackbar = sobe 16 dp + fade em `base`. Interrupção: toda transição é reversível a partir do ponto atual (`Animatable`/`updateTransition`), nunca salta para o início.

**Reduzir movimento** (`Settings.Global.ANIMATOR_DURATION_SCALE == 0` ou "Remover animações"): restam só fades de opacidade ≤ 120 ms; `fast/base/slow/reveal/flicker/hint` → 0; sem deslize, escala, cintilação ou dica animada; brilho estático; a raspadinha continua raspável (gesto direto, não animação) e some num fade de 120 ms; o sol não sobe.

---

## 5. Componentes (atomic design)

Átomos, moléculas e templates não conhecem o produto e ficam no pacote de design system (`core`); organismos que mostram um objeto do domínio (Participante, Grupo) ficam na `presentation` da sua feature. Pacotes exatos: nota de arquitetura TASK-004.
Estados padrão de todo componente interativo (salvo nota): **padrão · hover · foco visível · pressionado · desabilitado**; os extras de cada um estão na sua tabela. Todo alvo ≥ 48 × 48 dp.

### 5.1 Átomos

#### Botão — `AmigoButton(variant, size, icon?, loading)`
Anatomia: container pílula · ícone opcional 20 dp à esquerda (gap 8) · rótulo `labelLarge`. Alturas 56 dp (`L`, rodapé/palco, largura total da coluna) e 48 dp (`M`, inline/diálogo); padding horizontal 24 / 20; largura mínima 88 dp.

| Variante | Container | Rótulo | Compose | Uso |
|---|---|---|---|---|
| **Primário** | `primary` (+ `glow.soft` só se for o foco do palco no escuro) | `on-primary` | `Button` | a única ação principal da tela |
| **Secundário** | `secondary-container` | `on-secondary-container` | `FilledTonalButton` | alternativa ao lado ou abaixo da principal |
| **Texto** | nenhum | `primary` | `TextButton` (padding 12, alvo 48) | cancelar, ação terciária, "Revelar sem raspar" |
| **Perigo** | `error` | `on-error` | `Button(colors = error)` | confirmar ação destrutiva, só dentro de diálogo |

| Estado | Visual |
|---|---|
| hover / pressionado | camada da cor do rótulo 8 % / 10 %; pressionado escala 0,98 (`spring.press`) |
| foco visível | anel `focus-ring` 2 dp, folga 2 dp, mesmo raio + 2 |
| desabilitado | container `disabled-container`, rótulo `disabled-content`, sem brilho, **sempre com o motivo em texto logo acima** (`bodySmall on-surface-variant`) |
| carregando | rótulo dá lugar a indicador circular 20 dp na cor do rótulo + texto "Sorteando…"; largura travada; não clicável; anunciado (`stateDescription`). Só aparece se a operação passar de 150 ms |

Faça: uma primária por tela; verbo no rótulo. Não faça: dois brilhos; perigo fora de diálogo; botão desabilitado sem motivo.

#### Ícone
Material Symbols Rounded (Apache 2.0) importados como vetores em `res/drawable` (sem `material-icons-extended`). Tamanhos 18 (chip) · 20 (botão) · 24 (padrão) · 48 (selo de estado vazio). Cor herda do conteúdo. Lista: `add` `arrow_back` `close` `edit` `delete` `check` `check_circle` `hourglass_empty` `group` `shuffle` `visibility_off` `lock` `swipe` `celebration` `error` `warning` `info` `undo` `chevron_right`. Ícone sozinho = `IconButton` 48 dp com `contentDescription`.

#### Campo de texto — `AmigoTextField`
M3 `OutlinedTextField`, raio `md 16`, altura mín. 56 dp, texto `bodyMedium on-surface`, rótulo flutuante `on-surface-variant`, apoio `bodySmall`. Teclado de nome: `capitalization = Words`, `autoCorrectEnabled = false`, ação do IME = a ação da tela (ex.: "Adicionar").

| Estado | Visual |
|---|---|
| vazio | contorno 1 dp `outline`, rótulo no lugar do placeholder |
| foco | contorno 2 dp `primary`, rótulo sobe em `primary`, cursor `primary` |
| preenchido | contorno `outline`; botão limpar (×, 48 dp) à direita |
| erro | contorno 2 dp `error`, ícone `error` à direita, apoio vira a mensagem em `error` (anunciada como erro) — o texto digitado é mantido |
| desabilitado | 38 % / 12 % |
| contador | `labelSmall` "32/40" aparece a partir de 30 caracteres |

Validação: no envio e ao sair do campo, nunca a cada tecla; o erro some assim que o valor fica válido.

#### Chip / Tag — `StatusChip`, `CountChip`
Pílula 32 dp de altura, padding 12, ícone 18 + `labelMedium`. Não interativo (sem alvo de toque); se um dia for interativo, alvo 48.

| Variante | Container | Conteúdo | Ícone + texto |
|---|---|---|---|
| Pendente | transparente, contorno 1 dp `outline` | `on-surface-variant` | `hourglass_empty` "Pendente" |
| Revelou | `success-container` | `on-success-container` | `check` (preenchido) "Revelou" |
| Contagem | `secondary-container` | `on-secondary-container` | `group` "7 pessoas" / "1 pessoa" |
| Status do grupo | Montando: contorno · Sorteado: `tertiary-container` · Concluído: `success-container` | o `on-` do container | `edit` / `shuffle` / `celebration` + texto |

#### Indicador de progresso (barra)
Altura 8 dp, raio total, trilho `surface-container-highest`, indicador `primary` (3:1 sobre o trilho auditado). Até 12 participantes: segmentado (M segmentos, folga 4 dp); acima: contínuo. Animação de preenchimento `base standard`; reduzido: instantâneo. Circular indeterminado só dentro de botão.

#### Letreiro neon — `NeonSign(text, size, tone)`
Anatomia: texto em Righteous (`displayLarge/Medium/Small`) · "tubo" opcional: linha 3 dp arredondada abaixo, 40 % da largura do texto, cor `glow-*` · rótulo opcional acima (`titleSmall on-sky-variant`).
Tons: `primary` (texto `letreiro-primary`, brilho `glow-primary`) e `tertiary` (texto `letreiro-tertiary`, brilho `glow-tertiary`). Até 4 palavras, centralizado, até 2 linhas, só texto fixo do app.

| Estado / modo | Visual |
|---|---|
| aceso (escuro) | camadas `glow.sign` (ou `hero` no wordmark) |
| pintado (claro) | sombra dura deslocada 2/2 dp em `glow-*` |
| plano (`glow.flat`) | contorno 2 dp + halo radial, sem blur |
| acendendo (entrada, escuro) | cintila em `flicker` 900 ms: α 0 → 1 (60) → 0,35 (120) → 1 (200) → 0,6 (300) → 1 (420), uma vez; claro: fade + sobe 8 dp em `base decelerate` |
| reduzido | aparece direto (fade 120), sem cintilar |

Acessibilidade: é um título (`semantics { heading() }`); o tubo e o brilho são decorativos.

### 5.2 Moléculas

#### App bar — `AmigoTopBar`
M3 `TopAppBar` pequena, 64 dp, título `titleLarge on-surface` alinhado à esquerda, ícone de navegação `arrow_back` (ou `close`) 48 dp, até 2 ações + menu. Container transparente sobre a faixa de céu; ao rolar vira `surface-container` (`appbar.container-scrolled`) em `fast`. Respeita o inset da status bar. Nunca letreiro na app bar (o letreiro é do palco).

#### Item de lista (base) — `AmigoListItem`
Mín. 64 dp, container `surface-container-low`, raio `md 16`, padding 16/12, gap entre itens 8. Slots: líder 24 dp · título `titleMedium` (até 2 linhas, depois reticências) · apoio `bodySmall` · final (chip, ícone 48 dp ou `chevron_right`). Estados: padrão, pressionado (10 %), foco visível (anel), desabilitado (não clicável, título continua `on-surface` legível; o chip carrega o estado), arrastado n/a.

#### Snackbar
Container `inverse-surface`, texto `bodyMedium inverse-on-surface`, ação `labelLarge inverse-primary` ("Desfazer"), raio `sm 10`, largura até 560 dp, 16 dp acima do rodapé de ação e da barra de navegação. Duração: 4 s sem ação, 10 s com ação; com TalkBack ligado e ação presente, não some sozinho (`AccessibilityManager.getRecommendedTimeoutMillis`). Entra subindo 16 dp + fade (`base decelerate`), sai em fade `fast`. Um de cada vez. Nunca com conteúdo do sorteio.

#### Progresso "N de M" — `ProgressCount(n, m)`
Rótulo `titleMedium` "3 de 7 revelaram" (tnum) + barra (átomo acima) + quando N = M: ícone `check_circle` e "Todos revelaram". Semântica: `progressBarRangeInfo(n / m)` + `stateDescription = "3 de 7 revelaram"`. Ao mudar, a barra anima e o número troca com fade 120 ms.

#### Nota de privacidade — `PrivacyNote`
Linha com ícone `lock` 20 dp + `bodySmall on-surface-variant` sobre `surface-container-low`, raio `md`, padding 12. Fica **no passo que coleta o dado**, antes da confirmação. Texto padrão: "Os nomes ficam só neste aparelho." (texto de cada tela: TASK-003).

#### Estado vazio — `EmptyState(art, title, body, action?)`
Arte 120 dp (vetor de linha: sol retrô + palmeira; traço 3 dp `letreiro-primary`, brilho `soft`), título `headlineSmall on-surface`, corpo `bodyMedium on-surface-variant` (até 2 linhas, ensina o próximo passo), ação opcional (primário ou secundário). Centralizado, ancorado a 40 % da altura livre. A arte é decorativa (`contentDescription = null`). Reduzido: sem brilho pulsante (o brilho nunca pulsa mesmo).

### 5.3 Organismos

#### Item de participante (feature `grupo`/`revelacao`) — `ParticipanteItem`
Compõe `AmigoListItem`.

| Variante | Líder | Título | Final | Toque |
|---|---|---|---|---|
| Montagem | `person` | nome | `IconButton` remover (`delete`, "Remover Ana") | tocar no nome edita |
| Passagem · pendente | `hourglass_empty` | nome | `chevron_right` | escolhe quem revela |
| Passagem · revelado | `check_circle` | nome | chip "Revelou" | não clicável; TalkBack: "Ana, já revelou" |
| Erro (nome repetido) | — | o item existente pisca o contorno `error` 2 dp por 2 × `base` ao tentar repetir (reduzido: contorno fixo 1 s) | — | — |

Remover antes do sorteio: some com fade + recolhe (`base`), snackbar "Ana saiu do grupo · Desfazer". Lista longa: `LazyColumn`, contagem fixa no topo.

#### Cartão do grupo (feature `grupo`) — `GrupoCard`
Container `surface-container`, raio `lg 24`, padding 20, borda 1 dp `outline-variant` só no claro. Faixa da orla no topo: 4 dp de degradê `primary → secondary → tertiary` (decorativa). Conteúdo: nome `headlineSmall` (até 2 linhas) · linha de chips (contagem + status) · `ProgressCount` quando sorteado. Se tocável: alvo inteiro, pressionado 10 %, foco visível. Não mostra par nenhum, em nenhum estado.

#### Diálogo — `AmigoDialog`
M3 `AlertDialog`: container `surface-container-high`, raio `xl 32`, padding 24, largura 280–560 dp, ícone opcional 24 dp (`warning` para destrutivo), título `headlineSmall`, corpo `bodyMedium on-surface-variant`, ações alinhadas à direita (Texto "Cancelar" + Primário ou Perigo). Scrim `scrim` 56 %. Foco inicial em "Cancelar" quando destrutivo. Voltar/scrim = cancelar. Entra fade + escala 0,92 → 1 (`base emphasizedDecelerate`), sai fade `fast`; reduzido: só fade.
Destrutivo: o título nomeia o objeto e a consequência ("Apagar o grupo Família 2026?"), o corpo diz o que some e se dá para desfazer, o botão repete o verbo ("Apagar grupo").

#### Bottom sheet — `AmigoSheet`
M3 `ModalBottomSheet`: container `surface-container-low`, cantos de cima `xl 32`, alça 32 × 4 dp `on-surface-variant` α 40 %, altura até 90 %, `imePadding()` (o campo sobe com o teclado), Voltar preditivo fecha. Sobe em `slow emphasizedDecelerate`, desce em `base emphasizedAccelerate`; reduzido: fade 120.

#### Raspadinha (core, genérica) — `ScratchCard(onRevealed, content)`
O componente não conhece o domínio: raspa uma película sobre qualquer conteúdo. A feature `revelacao` coloca o nome dentro.

Anatomia (de baixo para cima):
1. **Bilhete**: `surface-container-highest`, raio `lg 24`, dois entalhes semicirculares de 10 dp nas laterais (forma de bilhete, `GenericShape`; sem entalhe se a forma custar caro), borda 1 dp `outline-variant`. Largura = coluna (máx. 360 dp), aspecto mínimo 4:3, cresce com o texto.
2. **Conteúdo**: legenda "Você tirou" `titleMedium on-surface-variant` + nome `revealName on-surface` (auto-ajuste 40 → 28 sp, até 3 linhas).
3. **Película** (100 % opaca): `scratch-foil` + brilho holográfico diagonal `scratch-sheen-a → scratch-sheen-b` a 55 % + padrão de ondas do calçadão a 8 % `on-scratch-foil` + ícone `swipe` 32 dp + "Raspe aqui" `titleLarge on-scratch-foil` + "Use o dedo" `bodyMedium on-scratch-foil`.
4. **Fora do cartão**, logo abaixo: botão Texto **"Revelar sem raspar"**, visível desde o primeiro quadro (alternativa de um toque, WCAG 2.5.1).

Comportamento: pincel redondo de 44 dp apaga a película (camada offscreen + `BlendMode.Clear`); a fração raspada é medida numa grade 24 × 18; ao passar de **55 %**, ou ao tocar "Revelar sem raspar", o componente chama `onRevealed()` **uma única vez e antes de qualquer animação** (RN6: a feature persiste nesse instante); depois a película some (`reveal` 480 ms: fade + o brilho holográfico corre) e o nome salta (`spring.reveal`, 0,92 → 1), cartão ganha `glow.hero`.

| Estado | Visual |
|---|---|
| repouso | película inteira; após 1,5 s sem toque, a dica: o ícone `swipe` desliza na diagonal (`hint` 1600 ms, até 3 ciclos) |
| raspando | película com rastro apagado; dica parada; brilho holográfico para |
| revelado | sem película; nome + `glow.hero` (escuro) / sombra pintada (claro); "Revelar sem raspar" some |
| TalkBack ligado | película mostra "Toque duas vezes para revelar"; toque duplo = revelar com fade |
| reduzido | sem dica animada (ícone e texto estáticos); revela com fade 120 ms, sem salto |
| plano (aparelho modesto) | sem brilho holográfico animado; `glow.flat` no revelado |

Acessibilidade e sigilo: antes da revelação, o conteúdo fica **fora da árvore de semântica** (`clearAndSetSemantics`) — o TalkBack não pode ler o nome sob a película; o cartão expõe `role = Button`, descrição "Raspadinha. Raspe com o dedo ou use Revelar sem raspar" e ação personalizada "Revelar"; depois da revelação o foco vai para "Você tirou Ana" (lido uma vez, sem live region repetida). O nome não aparece em nenhum outro lugar do sistema.

#### Fundo de céu — `SkyBackdrop(variant)`
| Variante | Composição | Onde |
|---|---|---|
| `palco` | ocupa a área acima do calçadão; degradê vertical `sky-zenith` 0 % → `sky-high` 45 % → `sky-low` 70 % → `sky-horizon` 80 %; horizonte a 80 % da altura do céu; sol retrô (diâmetro 40 % da altura do céu, máx. 240 dp, metade acima do horizonte, degradê `sun-top → sun-bottom`, 5 cortes horizontais de 2 → 6 dp); mar abaixo do horizonte com linhas `sea` a 60 % a cada 11 dp; palmeiras opcionais nas laterais. Embaixo, o **calçadão**: faixa `surface` com borda superior de ondas (semicírculos de 10 dp, referência ao calçadão de Copacabana) onde ficam as ações | telas de passagem, confirmação, revelação, fim |
| `palco compacto` | mesmo céu com piso de 20 %: degradê zênite 0 % → alto 50 % → baixo 80 % → horizonte 90 %; horizonte a 90 %; sol com altura de 20 % do céu (máx. 120 dp). Texto permitido nos 80 % de cima | revelação (a raspadinha precisa de altura) |
| `orla` | faixa de 200 dp `sky-zenith → surface` atrás da app bar; o resto é `surface` | formulários e listas |
| `nenhum` | `surface` | diálogos, sheets |

Regras (`palco`; no compacto leia 80 % / 20 %): texto só nos 58 % de cima do céu (zênite/alto/baixo — auditado: `on-sky` ≥ 4,5:1 nas três); **os 42 % de baixo do céu (sol, horizonte, mar) são decorativos, sem texto nem botão**; as ações ficam no calçadão (`surface`, pares auditados). Com fonte em 200 % o calçadão cresce e o céu encolhe; o sol acompanha a altura do céu. Desenho em `drawWithCache` (degradê e sol cacheados, sem recomposição). Movimento: no palco o sol sobe 12 dp uma vez (`slow decelerate`); reduzido: estático. Arte é decorativa para acessibilidade.

### 5.4 Templates
- **Orla** (listas e formulários): edge-to-edge · `SkyBackdrop(orla)` · `AmigoTopBar` · coluna rolável (gutter 20, máx. 560) · **rodapé de ação fixo**: padding 16 + inset da navegação, `surface` com degradê de 24 dp por cima (o conteúdo rola por baixo), motivo de desabilitado acima do botão, botão Primário L largura total, `imePadding()`.
- **Palco** (passagem, confirmação, revelação, fim): coluna = `SkyBackdrop(palco)` (peso 1) + calçadão. No céu: só `close`/`arrow_back` 48 dp em `on-sky`, conteúdo centrado nos 58 % de cima (um letreiro ou headline + uma instrução `bodyLarge on-sky`), embaixo o piso decorativo de 42 % (sol, mar); na revelação, `palco compacto` (piso de 20 %). No calçadão: uma ação Primária L + no máximo uma ação Texto. Letra grande, nada mais na tela.
- **Sobreposição**: diálogo ou sheet com `scrim`.

Previews obrigatórios de cada componente em Compose: claro, escuro, `fontScale = 2f`, largura 320 dp.

**Adições TASK-003** (`docs/design/TASK-003/DESIGN.md` → *Templates e adições*): `InlineBanner`, `CheckboxItem`, `OverflowMenu`, `AmigoDatePicker`, `EmptyState` compacto, `TrocaResumo` (feature `grupo`), template **Palco + lista**, ícones `person` `event` `location_on` `payments` `more_vert` `block` `restart_alt`; e o `ScratchCard` passa a armar no 1º toque (`onFirstTouch`, ADR-7/D4), substituindo o `onRevealed` aos 55 % do §5.3 e o check 9 do §10. **Revisão D2 (PIN no W2)**: `PinField` (molécula: 4 casas 52 × 56 dp sobre `BasicSecureTextField` com o teclado `NumberPassword` do sistema, "Mostrar PIN" só ao criar; só papéis já auditados, nenhum token novo) e ícones `visibility` `lock_clock` — o "teclado de PIN" do §12 sai do W3 e não vira componente próprio.

---

## 6. Padrões

**Navegação (Android)** — uma pilha (`NavHost`, rotas tipadas: nota TASK-004); app bar com Voltar nas telas de nível 2; sem barra de navegação inferior (o cupcake não tem 3 destinos de nível 1 — sitemap na TASK-003); Voltar preditivo ligado (`enableOnBackInvokedCallback`); edge-to-edge com insets; teclado empurra só o rodapé de ação. No palco, o Voltar do sistema faz o que a tela define (na revelação: esconder — RN7).

**Formulários e validação** — prevenir antes de avisar (botão desabilitado com motivo; IME "Adicionar"); validar ao enviar/sair do campo; mensagem diz como resolver; nunca apagar o que a pessoa digitou; foco volta ao campo com erro.

**Feedback** — erro de campo: inline; ação reversível concluída: snackbar com "Desfazer"; irreversível: diálogo antes; sucesso grande (todos revelaram): palco com letreiro; sem toast. Carregamento: dados locais → sem skeleton; operação > 150 ms → estado carregando do botão; abertura do app → SplashScreen API (fundo `surface`, ícone do app) e direto na tela onde parou.

**Listas, vazio, carregando, erro** — lista vazia = `EmptyState` que ensina; erro de sistema (falha ao salvar) = mensagem inline com "Tentar de novo", nunca perda silenciosa; listas longas rolam com contagem fixa.

**Ações destrutivas** — remover algo barato e reversível: direto + snackbar "Desfazer"; apagar grupo/sorteio: `AmigoDialog` destrutivo, foco em "Cancelar", botão Perigo com o verbo.

**Passagem e sigilo (palco)** — o nome sorteado só existe dentro do `ScratchCard`; nenhuma transição compartilhada leva o nome; a tela seguinte à revelação tem texto neutro; nada de nome de par em snackbar, título, notificação, log ou anúncio de acessibilidade. Antes de revelar com TalkBack ligado, a tela avisa: "O leitor de tela vai falar o nome. Use fone se tiver gente perto." Bloqueio de captura e de miniatura em recentes: mecanismo da nota TASK-004.

**Haptics e som** — nenhum no cupcake (W3, S22).

## 7. Regras de acessibilidade
1. Alvo ≥ 48 × 48 dp em tudo que se toca; espaço ≥ 8 dp entre alvos.
2. Texto em `sp`; layout aguenta escala 200 % em 320 dp: sem altura fixa em contêiner de texto, botões crescem em altura, rótulos quebram linha, rodapé vira coluna se preciso, letreiro quebra em até 2 linhas.
3. Contraste: todos os pares do §3.11; texto sobre céu só nas faixas auditadas; brilho nunca é necessário para ler.
4. Cor nunca sozinha: status = ícone + texto; erro = ícone + mensagem + contorno.
5. TalkBack: todo ícone tocável com `contentDescription` no verbo ("Remover Ana"); títulos com `heading()`; ordem de foco = ordem visual (de cima para baixo, ação principal por último); estados anunciados (`stateDescription`); raspadinha com ação personalizada e sem vazar o nome antes da hora.
6. Gestos: todo gesto de caminho tem alternativa de um toque (raspadinha → "Revelar sem raspar").
7. Movimento: reduzir movimento respeitado (§4.8); nada pisca mais de 3 vezes por segundo (a cintilação do letreiro tem 3 apagões em 420 ms, uma única vez — e some no modo reduzido).
8. Foco visível: anel `focus-ring` em teclado/D-pad/switch access.

## 8. Voz e copy (pt-BR)

Voz: **o anfitrião da festa** — caloroso, rápido, cúmplice. Fala "você", frases curtas, sem jargão técnico.

| Regra | Exemplo bom | Evitar |
|---|---|---|
| Botão = verbo no infinitivo, ≤ 3 palavras | "Sortear", "Adicionar", "Esconder e passar" | "OK", "Confirmar operação" |
| Sentence case | "Revelar sem raspar" | "REVELAR SEM RASPAR", "Revelar Sem Raspar" |
| Erro = o que houve + como resolver, sem culpa | "Dá um nome para o grupo." · "“Ana” já está no grupo." | "Nome inválido." · "Erro 23" |
| Neutro de gênero | "“Ana” já está no grupo" | "Já tem um(a) Ana" |
| Número + unidade no singular/plural certo | "1 pessoa" · "7 pessoas" · "3 de 7 revelaram" | "7 participante(s)" |
| No máximo uma exclamação por tela, só em celebração | "Todos revelaram!" | "Atenção!!" |
| Sem emoji (o TalkBack lê em voz alta) | — | "🎉" |
| Prometer só o que o app faz | "Os nomes ficam só neste aparelho." | "Seus dados estão 100% seguros" |

Glossário (de `PROJECT.md → ## Domain`): **grupo**, **participante**, **sorteio / sortear**, **seu amigo oculto**, **passar o celular**, **revelar / raspadinha**, **pendente**, **revelou**. Evitar: "usuário", "match", "par" na interface (par é termo interno), "deletar" (use "remover"/"apagar"), "resultado".

Biblioteca de microcopy do sistema: "Cancelar" · "Desfazer" · "Voltar" · "Fechar" · "Salvar" · "Remover" · "Tentar de novo" · "Raspe aqui" · "Use o dedo" · "Revelar sem raspar" · "Toque duas vezes para revelar" · "Você tirou" · "Pendente" · "Revelou" · "N de M revelaram" · "Todos revelaram" · "Sorteando…". O texto de cada tela é da TASK-003.

---

## 9. Mapeamento de plataforma

| Token / componente | CSS (protótipo) | Compose |
|---|---|---|
| `color.<papel>` do `ColorScheme` | `var(--color-<papel>)` | `MaterialTheme.colorScheme.<camelCase>` (coluna Compose do §3.7) |
| `color.<papel>` de marca/feedback extra | `var(--color-<papel>)` | `AmigoTheme.colors.<camelCase>` |
| `component.<nome>.<parte>` | `var(--<nome>-<parte>)` | parâmetro `colors` do composable do DS (ex.: `AmigoButtonDefaults.primary()`) |
| `type.<papel>` | `font: var(--type-<papel>)` + `letter-spacing: var(--track-<papel>)` | `MaterialTheme.typography.<papel>`; `revealName` em `AmigoTheme.type.revealName` |
| fontes | `@font-face` local `./fonts/` | `FontFamily(Font(R.font.righteous_regular))`; `FontFamily(Font(R.font.lexend_variable, FontWeight.W400, variationSettings = FontVariation.Settings(FontVariation.weight(400))), … 500, 600, 700, 800)` |
| `space.N` | `var(--space-N)` | `AmigoTheme.spacing.sN` (`Dp`) |
| `radius.*` | `var(--radius-*)` | `MaterialTheme.shapes.*` + `CircleShape` para `full` |
| `elevation.N` | `var(--elevation-N)` (escuro = `none`) | `shadowElevation` no claro; container por tom no escuro |
| `glow.*` | `text-shadow: var(--glow-<nível>-<tom>)`; `[data-glow="flat"]` | `AmigoTheme.glow` (`mode: Lit/Painted/Flat`, níveis) → `TextStyle.shadow` (camadas) e halo em `drawBehind` |
| `state.*` | `var(--state-*)` | ripple/`interactionSource` do M3 + `AmigoTheme.state` |
| `motion.duration.*` / `easing.*` / `spring.*` | `var(--dur-*)`, `var(--ease-*)` | `AmigoTheme.motion` (`Int` ms, `CubicBezierEasing`, `spring()`), `reduceMotion: Boolean` |
| `breakpoint`, `layout` | comentários + `var(--layout-*)` | `WindowSizeClass` + `AmigoTheme.layout` |
| tema | `[data-theme]` + `prefers-color-scheme` | `AmigoTheme(darkTheme = isSystemInDarkTheme())`, sem cor dinâmica |
| reduzir movimento | `prefers-reduced-motion` / `[data-motion="reduce"]` | `ANIMATOR_DURATION_SCALE == 0f` lido no tema |

### Notas de implementação (TASK do tema, antes das telas)
1. **Ordem**: fontes + `Color.kt` (claro/escuro do JSON) → `Type.kt` → `Shape.kt` → locals (`AmigoColors`, spacing, motion, glow, layout) → `AmigoTheme` → átomos (botão, campo, chip, ícones, barra, letreiro) → moléculas → `SkyBackdrop` e `ScratchCard` → templates Orla/Palco → previews (claro, escuro, 200 %, 320 dp).
2. **Gerar, não digitar**: `Color.kt` sai do `tokens.json` (script ou cópia conferida); o teste unitário do tema compara cada papel com o JSON (check 1).
3. **Reusar** M3 (`Button`, `FilledTonalButton`, `TextButton`, `OutlinedTextField`, `TopAppBar`, `AlertDialog`, `ModalBottomSheet`, `SnackbarHost`, `LinearProgressIndicator`) com cores/formas do tema; **criar** `NeonSign`, `SkyBackdrop`, `ScratchCard`, `StatusChip`, `ProgressCount`, `PrivacyNote`, `EmptyState`.
4. **Assets**: `res/font/righteous_regular.ttf`, `res/font/lexend_variable.ttf` (cópias renomeadas em minúsculas de `docs/design/TASK-002/fonts/Righteous-Regular.ttf` e `Lexend-Variable.ttf`); `assets/licenses/OFL-Righteous.txt`, `OFL-Lexend.txt`; vetores Material Symbols Rounded da lista do §5.1; vetores `ic_sol_retro`, `ic_palmeira`, `pattern_ondas_calcadao` (desenho de referência na galeria); ícone adaptativo do app (sol retrô listrado sobre `noite.6`, camada monocromática para ícones temáticos) — desenho final na TASK-003.
5. **Tema XML**: hoje `Theme.AmigoOculto` herda de `android:Theme.Material.Light.NoActionBar`; trocar por um pai DayNight sem action bar e definir `android:windowBackground` = `surface` (claro em `values/`, escuro em `values-night/`) para o arranque não piscar branco. Compose continua a única fonte de estilo das telas.

---

## 10. Design acceptance checks (para a task do tema/componentes)

1. `[unit]` `AmigoLightColors` e `AmigoDarkColors` têm cada papel do §3.7 igual ao hex do `tokens.json` (claro e escuro), incluindo os `*-fixed`; nenhum parâmetro do `ColorScheme` fica no padrão do Material.
2. `[unit]` O tema não usa `dynamicLightColorScheme`/`dynamicDarkColorScheme` e escolhe claro/escuro por `isSystemInDarkTheme()`.
3. `[unit]` Cada estilo de `Typography` (e `revealName`) bate com a tabela do §4.1 (família, sp, altura de linha, peso, tracking); as fontes vêm de `res/font/righteous_regular.ttf` e `lexend_variable.ttf`, sem provedor de fontes por download.
4. `[unit]` `Shapes` = 6/10/16/24/32 dp; botões e chips usam `CircleShape`; diálogo e sheet usam `extraLarge`.
5. `[browser]` Todos os alvos tocáveis (botões, `IconButton`, itens de lista, "Revelar sem raspar") medem ≥ 48 × 48 dp numa tela de 360 dp.
6. `[browser]` Com escala de fonte 200 % numa tela de 320 dp, nenhum texto de componente é cortado ou sobreposto; botões crescem em altura; o letreiro quebra em até 2 linhas.
7. `[browser]` Foco visível por teclado/D-pad mostra o anel `focus-ring` de 2 dp com 2 dp de folga em todos os componentes interativos, no claro e no escuro.
8. `[browser]` O letreiro aparece aceso (blur `glow.sign`) no escuro, pintado (deslocamento 2/2 dp, sem blur) no claro e plano (contorno + halo, sem blur) com economia de bateria ligada — como `index.html#letreiro` em cada modo.
9. `[unit]` `ScratchCard` chama `onRevealed` exatamente uma vez, ao passar de 55 % raspado ou ao tocar "Revelar sem raspar", antes de iniciar a animação de conclusão; a película tem alfa 1 antes da revelação.
10. `[unit]` Antes da revelação o conteúdo do `ScratchCard` não está na árvore de semântica; o cartão expõe `Role.Button` e a ação personalizada "Revelar"; após revelar, o foco de acessibilidade vai para "Você tirou {nome}".
11. `[browser]` Com "Remover animações" ligado: sem cintilação do letreiro, sem deslize/escala nas transições, sem dica animada na raspadinha; só fades ≤ 120 ms — como a galeria com "Movimento reduzido".
12. `[browser]` Status nunca só por cor: chips Pendente/Revelou, erro de campo e progresso mostram ícone ou texto além da cor; numa captura em escala de cinza, Pendente e Revelou se distinguem.
13. `[browser]` O template Palco no claro e no escuro bate com `index.html#ceu`: nenhum texto ou botão sobre o piso decorativo do céu (42 % inferiores no `palco`, 20 % no `palco compacto`: sol, horizonte, mar); as ações ficam no calçadão.
14. `[browser]` No tema escuro, nenhum container usa sombra: cartão, diálogo e raspadinha se separam pelo tom do container (§4.5) — compare com a galeria no escuro.
15. `[unit]` O diálogo destrutivo usa `error`/`on-error` no botão Perigo, o título nomeia o objeto e "Cancelar" recebe o foco inicial.

## 11. Known gaps
- **Alto contraste** (`lightHigh`/`darkHigh`, níveis de contraste do Android 14): não neste slice; a base já passa AA com folga.
- **Validação com pessoas**: legibilidade do letreiro Righteous a um braço de distância e a raspadinha entendida em ≤ 5 s (O3) — teste de corredor com 3 pessoas no protótipo da TASK-003.
- **Haptics e som** na raspadinha e no fim: W3 (S22).
- **Tablet, dobrável e paisagem**: só coluna de 560 dp centrada; sem layout próprio.
- **Ilustração**: só o conjunto de linha (sol, palmeira, ondas); sem personagens; o ícone adaptativo final fica com a TASK-003.
- **Tela de licenças** (OFL): os textos vão em `assets/licenses/`; uma tela "Sobre/Licenças" visível é decisão futura.
- **Wear/TV, RTL**: fora do escopo (só pt-BR, retrato).

## 12. Later slices
- **Cake (W2)**: chip de restrição "Ana e Beto não se tiram" (par mútuo, removível), campos de data/local/valor (date picker com o tema), cartão do grupo na lista de grupos salvos (status montando/sorteado/concluído), aviso forte de refazer sorteio (`warning-container`).
- **Wedding cake (W3)**: teclado de PIN, tokens de haptics/som, confete/brilho rico na revelação, folha de compartilhar detalhes da troca.

## 13. Perguntas abertas (para o PM)
- O cupcake tem só um grupo: o `GrupoCard` aparece na primeira tela ou o app abre direto no grupo? (sitemap da TASK-003).
- S6 diz "revelar tudo após 3 s de gesto"; o sistema deixa "Revelar sem raspar" visível desde o início (WCAG 2.5.1) — ver CEO-DECISION da TASK-002.
