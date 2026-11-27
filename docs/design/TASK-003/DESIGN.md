# TASK-003 — Telas do Amigo Oculto · W1 (cupcake) + W2 (cake)

Plataforma: Android, Jetpack Compose + Material 3, retrato, mobile first (compacto = fonte da verdade). Design system: "Orla Neon" (`.factory/design-system.md`, `.factory/tokens.json`), que esta spec **cita e nunca redefine**: nenhuma cor, tamanho ou duração nova; as poucas peças novas estão em *Adições ao design system*.

| O quê | Onde |
|---|---|
| Protótipo navegável (abrir no navegador, funciona offline via `file://`) | `docs/design/TASK-003/prototype/index.html` |
| Galeria de estados | `prototype/estados.html` |
| Ícone adaptativo + splash | `prototype/icone.html` · vetores em `prototype/icone/` |
| Produto (jobs, histórias S1–S27, RN1–RN14) | `docs/product/TASK-001.md` · `PROJECT.md → ## Product, ## Domain` |
| Arquitetura (o que a UI pode mostrar e quando) | `docs/architecture/TASK-004.md` (ADR-4, ADR-7, ADR-8; PIN: ADR-13, ADR-14) |

Legenda: **[W1]** entra no cupcake · **[W2]** entra no cake. Sem marca = os dois. Cada tela diz o que muda entre W1 e W2. No protótipo, a chave **W2 cake / W1 cupcake** da barra mostra cada wave.

**Revisão 2026-11-27 — PIN para rever (D2 = B, D13 = A).** O PIN entra **inteiro no cake (W2)**: passo *Crie um PIN* na vez de cada um (tela 8), selado no 1º toque (tela 9), *Rever* a partir de "Já revelaram" e do Grupo (telas 7, 3 e a nova **15**), bloqueio por tentativas, e a copy de Fim, Refazer, Apagar e Revelação interrompida (telas 10–13). O **W1 não muda**: nenhum PIN visível, copy "uma vez só".

---

## UX rationale

1. **Uma noite, um celular, uma fila de gente.** A jornada é: organizador monta o grupo (≈ 2 min) → sorteia → o celular circula e cada pessoa faz 3 toques (seu nome → "Sou eu, revelar" → raspar) → "Esconder e passar"; no W2, + o passo do PIN, que se pula com um toque. Tudo que não serve a essa fila foi cortado ou virou gap.
2. **Duas vozes, dois cenários.** Telas do organizador usam o template *Orla* (lista e formulário, calmas). Telas da passagem usam o *Palco* (céu, letra grande, uma ação no calçadão): quando a luz muda, todo mundo entende que "agora é com quem segura o celular".
3. **Prevenir antes de avisar.** Sortear fica desabilitado com o motivo ("Faltam 2 pessoas"); a restrição impossível é avisada **na hora em que é criada**, com o nome de quem travou, antes do botão Sortear; nome repetido é recusado no campo, sem perder o texto.
4. **O segredo tem um lugar só.** O nome sorteado existe apenas dentro da raspadinha, e só depois de gravado (ADR-7) — e, [W2], no cartão do Rever, só depois de o PIN da própria pessoa conferir. Nenhuma tela lista quem tirou quem — nem para o organizador (D1). Sair da revelação (ou do Rever) por qualquer caminho esconde o nome; sem PIN, sem volta.
5. **Honestidade sobre o "uma vez só".** W1: antes da raspadinha, a tela avisa que o nome aparece uma vez e que tocar já conta (D4). W2: cada um escolhe — cria um PIN para rever ou pula, e quem pula lê "Sem PIN, o nome aparece uma vez só.". Nenhuma copy promete rever a quem não tem PIN, e o PIN é descrito como ele é: só vale a partir do 1º toque, não se troca, esquecer = refazer o sorteio (RN12).
6. **Recuperação no lugar.** Falha do sorteio leva direto ao ajuste ("Ajustar restrições"); revelação interrompida explica na lista o que aconteceu; desistência tem "Refazer sorteio" com aviso forte que destrava a lista (D3).
7. **Status sempre visível**: "3 de 7 revelaram" no cartão, no grupo e na passagem; ausentes ficam pendentes sem travar ninguém (S17).
8. **Retomar onde parou**: ao abrir o app, ele vai direto para a etapa do grupo mais recente (montagem ou passagem), porque o celular pode ter apagado no meio da festa.
9. **PIN sem matar o clima** [W2]: um passo curto **depois** de "Sou eu" (o celular já está na mão certa e ninguém vê o PIN nascer), teclado numérico do sistema já aberto, 4 casas, "Pular" a um toque. Rever é digitar 4 números — confere sozinho, sem botão — e o bloqueio se explica com contagem regressiva, nunca com um erro seco. Metas O6: criar em ≤ 15 s, rever em ≤ 30 s.

---

## Jobs

| id | Job | Wave | Histórias |
|---|---|---|---|
| J0 | Quando reúno família ou colegas para um amigo oculto, quero sortear e distribuir quem tirou quem na hora, com um só celular, para todo mundo sair sabendo o seu sem que ninguém (nem eu) saiba dos outros. | W1 | S1–S11 |
| J1 | Quando há casais ou pessoas que não devem se tirar, quero impedir esses pares, para evitar constrangimento. | W2 | S12, S13 |
| J2 | Quando combinamos a troca, quero data, local e valor guardados no grupo, para todo mundo ter a mesma referência. | W2 | S14 |
| J0′ | Quando faço amigo oculto em mais de um lugar no ano, quero guardar e reabrir cada grupo, e lidar com desistência e ausente. | W2 | S15–S18 |
| J3 | Quando esqueci quem tirei, quero ver meu amigo depois sem que outros vejam, para não estragar o segredo. | W2 | S19, S25, S26 |

Histórias cobertas: **W1** S1 nome do grupo · S2 adicionar · S3 editar/remover · S4 sortear · S5 escolher quem revela · S6 confirmar + raspadinha · S7 esconder · S8 N de M e fim · S9 retomar · S10 começar outro grupo · S11 nada lista pares. **W2** S12 dupla que não se tira · S13 motivo do impossível · S14 troca · S15 grupos salvos · S16 refazer sorteio · S17 ausente pendente · S18 lista travada após sorteio · S19 criar PIN na sua vez · S25 rever com PIN · S26 bloqueio por tentativas.

## Objects

| Objeto (`## Domain`) | Atributos — conteúdo · metadado | Contém | CTAs (quem) | Representações |
|---|---|---|---|---|
| **Grupo** | nome (1–40) · situação (Montando / Sorteado / Concluído), contagem, N de M, `atualizadoEm` | Participantes, Restrições, Troca, Sorteio (oculto) | criar, abrir, editar nome/troca [W2], sortear, refazer [W2], apagar [W2], começar outro [W1] (organizador) | cartão em Meus grupos · tela Grupo · formulário Novo/Editar grupo |
| **Participante** | nome (1–40) · status no sorteio: Pendente / Revelou · [W2] tem PIN (sim/não — público, RN14) | PIN [W2] | adicionar, editar, remover — só em Montando (organizador); escolher o próprio nome e revelar; [W2] criar PIN na sua vez, rever com PIN (participante) | item na montagem · item na passagem · manchete na confirmação · [W2] item "Revelou · rever com PIN" |
| **Restrição** (dupla mútua, RN2) | as duas pessoas | — | marcar, desmarcar — só em Montando [W2] | item "Ana e Beto · não se tiram" · resumo na tela Grupo |
| **Troca** | data, local, valor sugerido — todos opcionais | — | editar a qualquer momento [W2] | `TrocaResumo` no Grupo e no Fim · linha no cartão |
| **Sorteio** | (pares e seed **nunca** representados) · existe / N de M | — | sortear, refazer [W2] | só status: chips, `ProgressCount` |
| **Seu amigo oculto** (`AmigoRevelado`) | nome | — | revelar uma vez; [W2] rever com o próprio PIN (o próprio participante) | **somente** dentro da raspadinha e, [W2], no cartão do Rever |
| **PIN** [W2] | 4 números — nunca representados (só pontos; só hash e sal persistem, RN14) · erros seguidos, bloqueado até | — | criar uma vez, na sua vez, antes do 1º toque; digitar para rever (o próprio participante); não se troca nem se redefine (RN12) | `PinField` no passo *Crie um PIN* e no *Rever* |

Sem `CONFLICT`: todo atributo e CTA acima existe no modelo da ADR-3/ADR-4 (`troca.data/local/valorCentavos`, `restricoes`, `sorteio.revelados`). O que a apresentação recebe é `Grupo` (sem pares) e, na revelação, `AmigoRevelado`. [W2] "tem PIN" (público) chega no `Grupo`; o PIN digitado e o resultado da conferência (certo · errado com tentativas restantes · bloqueado com tempo restante) são do ADR-13/14 — a spec só define o que se vê.

## Sitemap

Agrupamento pelo vocabulário de quem organiza: "meus grupos" → "o grupo" (gente, quem não se tira, a troca) → "a passagem" (palco). Hipótese a testar (ver *Known gaps*): a pessoa procura "casal" dentro do grupo, não numa área de configurações.

```
Nível 1  Meus grupos ............................ rota ListaGrupos [W2] / Inicio decide [W1]   (sem barra de navegação: 1 destino)
          ├─ ◇ diálogo Começar outro grupo [W1]
          ├─ Novo grupo ......................... NovoGrupo
Nível 2  ├─ Grupo .............................. Participantes(grupoId)
          │    ├─ ▭ sheet Editar nome
          │    ├─ ▤ menu ⋮ [W2]: Editar grupo · Refazer sorteio · Apagar grupo
          │    ├─ ◇ diálogo Sortear agora? · ◇ Não deu para sortear
          │    ├─ ◇ diálogo Refazer o sorteio? [W2] · ◇ Apagar o grupo? [W2]
          │    ├─ Editar grupo [W2] ............. Troca(grupoId)   (mesmo formulário do Novo grupo)
          │    ├─ Quem não se tira [W2] ......... Restricoes(grupoId)
          │    │    └─ ▭ sheet Quem não deve se tirar?
          │    └─ Rever [W2] .................... tocar num nome com PIN (Sorteado/Concluído) → mesmo destino Rever abaixo
Palco    └─ Passagem ........................... Passagem(grupoId)
               ├─ A vez de quem revela ......... ConfirmarIdentidade + Revelacao (ADR-8) → um destino Vez(grupoId, participanteId) (ADR-14)
               │    ├─ Confirmar · identidade
               │    ├─ Confirmar · Crie um PIN [W2] ... TelaSegura daqui em diante
               │    └─ Revelação ................ TelaSegura (FLAG_SECURE)
               ├─ Rever [W2] ................... Rever(grupoId, participanteId) · TelaSegura
               │    └─ ◇ diálogo Esqueceu o PIN?
               └─ Fim ........................... Fim(grupoId)
Abertura  SplashScreen → Inicio (sem UI) → etapa atual
```

**Abertura (S9)** — `Inicio` olha o grupo de `atualizadoEm` mais recente: *Sorteado* com pendentes → **Passagem** (pilha: Meus grupos › Grupo › Passagem) · *Montando* → **Grupo** (pilha: Meus grupos › Grupo) · *Concluído* ou nenhum grupo → **Meus grupos**. Processo morto no meio da revelação: o destino restaurado vê "revelado" e sai para a Passagem (ADR-7), com o aviso de *Revelação interrompida*. [W2] Processo morto no passo do PIN ou no Rever: nada a restaurar (PIN e nome só existem na memória) — volta ao passo de identidade / à origem.

### Voltar do sistema em cada ponto

| Onde | Voltar do sistema / seta / ✕ | Resultado |
|---|---|---|
| Meus grupos | sai do app | — |
| Novo grupo · Editar grupo — sem nada digitado/alterado | fecha | Meus grupos · Grupo |
| Novo grupo · Editar grupo — com texto/mudança | diálogo "Descartar…?" | fica ou sai sem guardar |
| Grupo | volta | Meus grupos |
| Quem não se tira | volta (tudo já foi guardado) | Grupo |
| Sheet, diálogo ou menu aberto | fecha a sobreposição | mesma tela |
| Passagem | volta | Grupo (estado Sorteado) |
| Confirmar | volta | Passagem |
| Confirmar · passo *Crie um PIN* [W2] | volta ao passo de identidade; o PIN digitado é apagado | Confirmar |
| Revelação, antes do primeiro toque | sai sem revelar; a pessoa segue **pendente**; [W2] o PIN digitado é descartado | Passagem |
| Revelação, depois do primeiro toque | = **Esconder** (nome some no mesmo quadro; **sem** animação de Voltar preditivo) | Passagem, ou Fim se era a última pessoa |
| Rever [W2], antes de acertar o PIN | volta | Passagem ou Grupo (de onde veio) |
| Rever [W2], com o nome à mostra | = **Esconder** (nome some no mesmo quadro; sem prévia preditiva) | Passagem ou Grupo |
| Fim | volta | Meus grupos |

Voltar preditivo ligado em todas as telas **menos a Revelação e o Rever [W2]**, onde um `BackHandler` intercepta sem prévia (a prévia encolheria a tela com o nome à mostra). "Esconder" e Voltar fazem `popUpTo(Passagem)` (ADR-7): Confirmar e Revelação saem da pilha. No Rever, Esconder/Voltar voltam à origem (Passagem ou Grupo).

## Flows

**F1 · Primeira vez: montar e sortear (S1, S2, S3, S4, S10) [W1]**
1. Meus grupos (primeira vez) → "Criar grupo" → Novo grupo.
2. Digita o nome → "Criar grupo" → Grupo (vazio). ↳ *nome vazio*: botão desabilitado com "Escreva o nome do grupo para continuar." ↳ *Voltar com texto*: "Descartar o novo grupo?".
3. Digita nomes, "Adicionar" no teclado (o foco fica no campo). ↳ *vazio*: "Escreva um nome." ↳ *repetido*: "“Ana” já está no grupo." + o item existente pisca. ↳ *51º nome*: campo desabilitado, "O grupo chegou a 50 pessoas, o máximo." ↳ *remover*: some + snackbar "Ana saiu do grupo · Desfazer". ↳ *tocar no nome*: sheet Editar nome.
4. Com < 3: Sortear desabilitado com "Faltam N pessoas para sortear.". Com ≥ 3: "Sortear" → diálogo "Sortear agora?" ↳ "Revisar" volta.
5. "Sortear" → (> 150 ms: "Sorteando…") → Passagem com "Sorteio feito!". ↳ *Falha* (W1 só por defesa): diálogo "Não deu para sortear" com o motivo. ↳ *falha ao salvar*: aviso "Não deu para guardar…" + "Tentar de novo".
6. **S10** [W1]: em Meus grupos com um grupo, "Começar outro grupo" → diálogo destrutivo → apaga grupo e pares → Novo grupo.

**F2 · A passagem (S5–S8, S11, S17)**
1. Passagem: "Quem revela agora?", "N de M revelaram", pendentes A→Z, "Já revelaram" embaixo (não tocáveis; [W2] quem tem PIN é tocável → Rever, F9).
2. Pessoa toca no próprio nome → Confirmar ("Passe o celular para Carla Souza", aviso "aparece uma vez só, tocar já conta"). ↳ "Escolher outro nome" / Voltar → Passagem.
3. "Sou eu, revelar" → Revelação (película inteira, "Revelar sem raspar" visível). **[W2]**: "Sou eu" → passo *Crie um PIN* → "Revelar" ou "Pular" → Revelação (F8). ↳ ✕ / Voltar antes de tocar → Passagem, segue pendente.
4. Primeiro toque (raspar, "Revelar sem raspar" ou ação do TalkBack) → grava "revelou" → o nome entra sob a película → raspa → aos 55 % a película some. ↳ *> 150 ms*: "Só um instante…". ↳ *falha ao gravar*: nome nunca aparece, "Tentar de novo" / "Voltar à lista". ↳ *já revelado* (rota velha): volta à Passagem + "Carla já revelou.".
5. "Esconder e passar" (ou Voltar) → Passagem, Carla desce para "Já revelaram", barra avança. ↳ *app sai da frente* (Home, recentes, tela apaga) → nome some, Passagem com aviso *Revelação interrompida* (2 variantes).
6. Quando N = M, "Esconder e passar" leva ao **Fim**: "Todos revelaram!" + resumo da troca [W2] → "Concluir" → Meus grupos.
7. **Ausente (S17)**: ninguém faz nada; o nome fica pendente. Organizador sai pelo ✕ → Grupo ("Continuar a passagem" depois, mesmo em outro dia).

**F3 · Quem não se tira (S12, S13) [W2]**
1. Grupo → linha "Quem não se tira" → tela (vazia ensina) → "Marcar duas pessoas" → sheet.
2. Escolhe 2 (quem já forma dupla com a 1ª aparece "Já não se tiram" e desabilitado) → "Salvar" → item aparece com destaque.
3. ↳ *impossível*: aviso no topo com o motivo ("Com essas restrições, Ana não tem ninguém para tirar…") e Sortear desabilitado com "As restrições travam o sorteio…". Desmarcar (✕ no item, snackbar com Desfazer) tira o aviso na hora.
4. ↳ *corrida/defesa*: se mesmo assim o sorteio falhar, diálogo "Não deu para sortear" → "Ajustar restrições" → esta tela.

**F4 · Troca (S14) [W2]** — Novo grupo já pede data/local/valor (opcionais) · depois: Grupo → `TrocaResumo` ou "Combinar data, local e valor" → Editar grupo → "Salvar". ↳ *data passada*: "Essa data já passou." (não bloqueia). Aparece no Grupo, no cartão e no Fim.

**F5 · Vários grupos (S15) [W2]** — Meus grupos (por recente, chip de situação, N de M) → toca no cartão → Grupo. "Novo grupo" cria outro sem apagar nada. Apagar: Grupo → ⋮ → "Apagar grupo" → diálogo → Meus grupos + snackbar "Família 2026 foi apagado.".

**F6 · Desistência e lista travada (S16, S18) [W2]** — Grupo (Sorteado): lista só leitura + "A lista ficou travada com o sorteio. Para mudar alguém, refaça o sorteio." → "Refazer sorteio" (ou ⋮) → diálogo forte ("quem já revelou perde o que viu") → Grupo volta a Montando, aviso "Sorteio desfeito…" → remove/ajusta → Sortear (nova seed, RN9/RN10). ↳ "Cancelar" mantém tudo.

**F7 · Tentar trapacear (S7, S11)** — na Revelação: Voltar, Home/recentes, girar, fechar e reabrir, voltar pelo histórico → nenhuma rota mostra o nome de novo; recentes e captura mostram tela preta (`FLAG_SECURE`). [W2] O mesmo vale para o passo do PIN e o Rever; e tentar o PIN de outra pessoa esbarra no bloqueio (F9.3).

**F8 · Criar PIN na sua vez (S19) [W2]**
1. Confirmar → "Sou eu" → passo *Crie um PIN* (teclado numérico do sistema já aberto, 4 casas, "Opcional. Sem PIN, o nome aparece uma vez só.").
2. Digita 4 números → "Revelar" (ou "Concluído" no teclado) → Revelação. ↳ *1–3 números*: "Revelar" desabilitado, "Faltam N números." ↳ *fácil de adivinhar* (1111, 1234, 1212…): "Esse PIN é fácil de adivinhar. Tente outro." ↳ *"Pular"* → Revelação sem PIN. ↳ *"Mostrar PIN"* → os números aparecem até tocar de novo. ↳ *Voltar* → identidade, PIN apagado. ↳ *app sai da frente* → PIN apagado, volta ao passo de identidade.
3. 1º toque na raspadinha grava "revelou" + o PIN numa só gravação (RN12). ↳ *sai antes do 1º toque* (✕, Voltar, app sai da frente) → nenhum PIN guardado, segue pendente. ↳ *falha ao gravar* → nada guardado (nem o PIN); "Tentar de novo" usa o mesmo PIN, ainda na memória.
4. Revelado: "Se esquecer, dá para rever com o seu PIN." → "Esconder e passar" → Passagem; a pessoa aparece em "Já revelaram" como "Revelou · rever com PIN".

**F9 · Rever com PIN (S25, S26) [W2]**
1. Passagem → "Já revelaram" → item "Revelou · rever com PIN" — ou Grupo sorteado/concluído → o mesmo item (depois de "Todos revelaram" a Passagem não existe mais) → Rever.
2. Digita 4 números → confere sozinho no 4º (sem botão) → "Conferindo…" se passar de 150 ms → cartão com o nome, sem raspadinha → "Esconder e passar" → de onde veio. N de M e "Revelou" não mudam.
3. ↳ *PIN errado*: casas tremem e limpam, "PIN incorreto. Faltam 2 tentativas." → "PIN incorreto. Falta 1 tentativa." ↳ *3º erro seguido*: "Muitas tentativas. Tente de novo em 0:30." com contagem e campo travado; cada 3 erros seguintes dobram (1:00, 2:00…); fechar o app ou mudar a hora não zera; acerto zera (RN13). ↳ *"Esqueci o PIN"* → diálogo: não há como recuperar; só refazendo o sorteio. ↳ *falha ao conferir* → "Não deu para conferir agora. Tente de novo.", nada aparece. ↳ *app sai da frente / Voltar* → nome some, volta à origem. ↳ *sorteio refeito* (rota velha) → Grupo + "Os PINs deixaram de valer com o novo sorteio."

### Trace — história → fluxo → telas/estados

| História | Fluxo | Telas · estados |
|---|---|---|
| S1 | F1.2 | Novo grupo · vazio, preenchido, descartar |
| S2 | F1.3 | Grupo · vazio, montando, erro repetido, limite 50 |
| S3 | F1.3 | Grupo · remover + snackbar · sheet Editar nome |
| S4 | F1.4–5 | Grupo · poucos (desabilitado) · diálogo Sortear · Sorteando · Não deu para sortear |
| S5 | F2.1 | Passagem · padrão, primeira vez, um pendente |
| S6 | F2.2–4 | Confirmar · padrão, TalkBack, nome longo · Revelação · repouso, salvando, raspando, revelado, erro |
| S7 | F2.5, F7 | Revelação → Passagem · Revelação interrompida |
| S8 | F2.6 | Passagem (N de M) · Fim |
| S9 | Abertura | Inicio → Grupo / Passagem / Meus grupos |
| S10 [W1] | F1.6 | Meus grupos · um grupo · diálogo Começar outro grupo |
| S11 | F7 | nenhuma tela lista pares (verificado por check 1) |
| S12 | F3 | Quem não se tira · vazio, com duplas · sheet |
| S13 | F3.3–4 | Quem não se tira · impossível · Não deu para sortear |
| S14 | F4 | Novo/Editar grupo · Grupo (`TrocaResumo`) · Fim com troca · cartão |
| S15 | F5 | Meus grupos · com grupos · diálogo Apagar |
| S16 | F6 | diálogo Refazer · Grupo · sorteio desfeito |
| S17 | F2.7 | Passagem (nota do ausente) · Grupo sorteado |
| S18 | F6 | Grupo · sorteado (travado), concluído |
| S19 [W2] | F8 | Confirmar · passo Crie um PIN: vazio, parcial, pronto, fácil de adivinhar, mostrar · Revelação · revelado com PIN |
| S25 [W2] | F9.1–2 | Passagem e Grupo · item com PIN · Rever: digitando, conferindo, errado, revisto, falha ao conferir · diálogo Esqueceu o PIN? |
| S26 [W2] | F9.3 | Rever · bloqueado (contagem), fim da espera |

Nenhuma tela sem história. Cortadas: tela de configurações, "Sobre", qualquer tela de resultados.

---

## Templates e adições ao design system

| Template | Onde | Definição |
|---|---|---|
| **Orla** (DS §5.4) | Meus grupos, Novo/Editar grupo, Grupo, Quem não se tira | faixa de céu 200 dp atrás da app bar · coluna rolável (gutter 20, máx. 560) · rodapé de ação fixo |
| **Palco** (DS §5.4) | Meus grupos — primeira vez, Confirmar, Fim | céu inteiro (texto nos 58 % de cima) + calçadão com uma Primária L + no máx. uma Texto |
| **Palco compacto** (DS §5.4) | Revelação, [W2] Confirmar · Crie um PIN, [W2] Rever | piso de 20 %; texto e raspadinha nos 80 % de cima |
| **Palco + lista** (novo, composição) | Passagem | cabeçalho `SkyBackdrop(palco compacto)` com altura do conteúdo (mín. 280 dp) + calçadão que contém a lista; a tela inteira rola (`LazyColumn`, cabeçalho = 1º item) |

**Adições** (registradas em uma linha no `design-system.md`; todas usam só papéis e tokens existentes):

| Peça | Nível | Anatomia e tokens |
|---|---|---|
| `InlineBanner(tom, ícone, texto, ação?)` | molécula (core) | container `{tom}-container` (info = `secondary-container`), texto `bodySmall on-{tom}-container`, ícone 20 dp (`info`/`warning`/`error`), raio `md`, padding 12/16, ação Texto 48 dp; `liveRegion = Polite` quando aparece por evento |
| `CheckboxItem` | molécula (core) | `AmigoListItem` + M3 `Checkbox` no final; a linha inteira é o alvo (`toggleable`), desabilitado = 38 %, apoio explica o porquê |
| `OverflowMenu` | molécula (core) | M3 `DropdownMenu`, container `surface-container-high`, itens 48 dp com ícone 24 + `bodyLarge`; item destrutivo com ícone e texto `error` |
| `AmigoDatePicker` | organismo (core) | M3 `DatePickerDialog` com as cores do tema (seleção `primary`/`on-primary`, hoje com contorno `primary`), botões "Cancelar" / "Ok", localidade pt-BR, semana começando no domingo |
| `EmptyState` compacto | variante da molécula (core) | arte 72 dp e padding 16/24, para quando o campo que resolve o vazio está logo acima (Grupo) |
| `TrocaResumo` | organismo (`feature/grupo`) | até 3 linhas ícone 20 + `bodyMedium` (`event` data · `location_on` local · `payments` valor), container `surface-container-low`, raio `md`, padding 12/16; tocável só no Grupo |
| `ScratchCard` — armar no 1º toque | ajuste do organismo (core) | ver *Revelação → Raspadinha e ADR-7*: `onFirstTouch` substitui `onRevealed` aos 55 % (DS §5.3 e check 9 do DS) |
| `PinField(tamanho = 4, mostrar?)` [W2] | molécula (core) | 4 casas 52 × 56 dp, gap 8 (`space-2`), raio `md`, container `surface-container-highest`, contorno 1 dp `textfield.outline`; casa atual: contorno 2 dp `textfield.outline-focused` + cursor; preenchida: ponto 12 dp `on-surface` (com "Mostrar": o número em `headlineSmall on-surface`); erro: contorno 2 dp `textfield.outline-error` nas 4 + tremor; desabilitado (conferindo, bloqueado): 38 %. À direita, só ao criar, `IconButton` 48 `visibility` "Mostrar PIN" ⇄ `visibility_off` "Esconder PIN" (linha de 288 dp = a coluna de 320 dp; se a coluna for menor, as casas encolhem até 44 dp de largura). Linha de apoio logo abaixo, centrada, `bodySmall on-surface-variant` (erro: `error` + ícone `error`). Por baixo, `BasicSecureTextField` (*Implementation notes* 9). Nenhum token novo; todos os papéis já auditados |
| Ícones novos (Material Symbols Rounded) | átomo | `person`, `event`, `location_on`, `payments`, `more_vert`, `block`, `restart_alt` · [W2] `visibility`, `lock_clock` |

---

## Telas

Moldura de todas: status bar e barra de gestos do sistema transparentes (edge-to-edge, insets aplicados); 1 px do protótipo = 1 dp.

### 1. Meus grupos  (`ListaGrupos` [W2] / destino de `Inicio` [W1] · nível 1 · S10, S15 · compacto 320–599 dp)

**Propósito**: ponto de partida e de volta; reabrir um grupo ou criar outro. **Ação principal**: "Novo grupo" [W2] / o cartão do grupo [W1].

**Primeira vez (nenhum grupo) — template Palco**
- Céu: letreiro `NeonSign(displayLarge, primary)` "Amigo Oculto" (2 linhas em 320 dp), abaixo `bodyLarge on-sky` "Sorteie, passe o celular e cada um raspa o seu. Ninguém fica sabendo dos outros."
- Calçadão: Primária L "Criar grupo" (`add`) + `bodySmall on-surface-variant` com `lock` 20: "Sem conta e sem internet: tudo fica só neste aparelho."
- Hierarquia (wire): 1º letreiro, 2º "Criar grupo", 3º frase. Em escala de cinza o botão é o único bloco cheio da tela.

**Com grupos — template Orla**
- App bar sem navegação: título `headlineMedium` "Meus grupos" na faixa de céu (rola junto).
- Lista de `GrupoCard`, gap 12, ordenada por `atualizadoEm` (mais recente em cima). Cartão: nome `headlineSmall` (até 2 linhas) · chips `CountChip` "7 pessoas" + status ("Montando" `edit` contorno · "Sorteado" `shuffle` `tertiary-container` · "Concluído" `celebration` `success-container`) · `ProgressCount` quando Sorteado ("2 de 6 revelaram") · linha `bodySmall on-surface-variant` da troca [W2] "Sáb., 20 de dez. · Casa da vó". Toque no cartão → Grupo.
- Rodapé: Primária L "Novo grupo" (`add`) [W2]. **[W1]**: um cartão no máximo; o rodapé vira Secundário L "Começar outro grupo" → diálogo (tela 12).
- Hierarquia: 1º cartão mais recente, 2º "Novo grupo", 3º demais cartões.

**Objeto**: Grupo · cartão — mostrado: nome, contagem, situação, N de M, data e local · sob demanda (Grupo): participantes, quem não se tira, valor · avançado: —.

**Copy**: "Amigo Oculto" · "Sorteie, passe o celular e cada um raspa o seu. Ninguém fica sabendo dos outros." · "Criar grupo" · "Sem conta e sem internet: tudo fica só neste aparelho." · "Meus grupos" · "Novo grupo" · "Começar outro grupo" [W1] · chips "Montando" / "Sorteado" / "Concluído" · snackbar "Família 2026 foi apagado."

**Estados**: primeira vez · com grupos [W2] · um grupo [W1] · snackbar após apagar · carregando = SplashScreen (sem skeleton: dados locais) · documento corrompido = primeira vez (ADR-3; nenhuma mensagem promete recuperação).
**Temas**: escuro — letreiro aceso (`glow.hero`), cartões sem borda nem sombra (tom `surface-container`); claro — letreiro pintado, cartão com borda 1 dp `outline-variant` + `elevation.2`.
**Interações**: cartão → Grupo (eixo X); "Criar grupo"/"Novo grupo" → Novo grupo (eixo X); Voltar → sai do app.
**Movimento**: primeira vez — letreiro acende (`flicker`, escuro) / pinta (claro), sol sobe 12 dp (`slow decelerate`), uma vez por abertura. Cartões entram com fade + 8 dp em cascata de 30 ms (máx. 5). Reduzido: só fade 120.
**Responsivo**: ≥ 600 dp coluna de 560 centralizada; cartões continuam em uma coluna. 200 %: cartão cresce, chips quebram linha.
**Acessibilidade**: cartão = um alvo com descrição "Família 2026, 7 pessoas, sorteado, 2 de 6 revelaram, troca sábado 20 de dezembro"; "Meus grupos" é `heading`.
**Bordas**: nome de 40 caracteres em 2 linhas; 20 grupos rolam (ADR-3: ≤ ~20).
**Protótipo**: `prototype/inicio.html`

### 2. Novo grupo · Editar grupo  (`NovoGrupo` · `Troca(grupoId)` [W2] · nível 2 · S1, S14)

**Propósito**: dar nome ao grupo e, se quiser, combinar a troca. **Ação principal**: "Criar grupo" / "Salvar".
**Layout (Orla)**: app bar `close` + "Novo grupo" ("Editar grupo"); coluna: campo Nome; espaço 32; `titleSmall` "A troca" [W2] + `bodySmall` "Opcional. Dá para combinar depois."; campos Data, Local, Valor (gap 16); rodapé fixo com motivo + Primária L.
**Hierarquia**: 1º campo Nome (foco automático, teclado aberto), 2º botão, 3º bloco da troca.
**Objeto**: Grupo (formulário) — mostrado: nome, data, local, valor · sob demanda: — · avançado: —.

| Campo | Componente | Regras | Copy |
|---|---|---|---|
| Nome | `AmigoTextField`, `Words`, IME "Próximo" (W1: "Concluído" = Criar) | trim; 1–40; contador a partir de 30 | rótulo "Nome do grupo" · apoio "Ex.: Família 2026, Firma" · erro ao sair do campo só com espaços: "Dá um nome para o grupo." |
| Data [W2] | campo só leitura com `event` à direita → `AmigoDatePicker` | qualquer data; se no passado, aviso não bloqueante | rótulo "Data" · apoio "Toque para escolher" · valor "Sáb., 20 de dez. de 2026" · aviso "Essa data já passou." · limpar (×) "Tirar a data" |
| Local [W2] | `AmigoTextField`, `Sentences` | trim; 0–60 | rótulo "Local" · apoio "Ex.: casa da vó" |
| Valor [W2] | `AmigoTextField`, teclado numérico, prefixo "R$" | dígitos e uma vírgula, até 2 casas; 0 < valor ≤ 99.999 | rótulo "Valor sugerido" · apoio "Por presente" · erro "Use só números, como 50 ou 49,90." |

Rodapé: motivo `reason` "Escreva o nome do grupo para continuar." enquanto o nome (trim) estiver vazio; botão "Criar grupo" / "Salvar".
**Estados**: vazio (botão desabilitado com motivo) · preenchido · erro do nome · data no passado · valor inválido · descartar (diálogo) · modo editar (pré-preenchido; "Salvar" desabilitado até haver mudança, com o motivo "Nada mudou ainda.") · salvando > 150 ms ("Salvando…") · falha ao salvar (`InlineBanner` erro acima do botão: "Não deu para guardar. Tente de novo." + "Tentar de novo").
**Diálogo descartar**: título "Descartar o novo grupo?" / "Descartar as mudanças?" · corpo "O que você escreveu não vai ser guardado." / "O grupo continua como estava." · "Continuar editando" (foco) · Perigo "Descartar".
**Interações**: "Criar grupo" → grava → Grupo, substituindo Novo grupo na pilha (Voltar do Grupo vai a Meus grupos). "Salvar" → Grupo. ✕/Voltar → ver tabela do Voltar. Datepicker: "Ok" grava no campo, "Cancelar" mantém.
**Movimento**: entra por eixo X; datepicker = diálogo (fade + escala 0,92 → 1, `base`).
**Responsivo / a11y**: teclado empurra só o rodapé (`imePadding`); 200 %: rótulos quebram, rodapé cresce; foco inicial no Nome; erro anunciado; prefixo "R$" faz parte do rótulo acessível ("Valor sugerido, em reais").
**W1**: só o campo Nome; não existe Editar grupo.
**Protótipo**: `prototype/novo-grupo.html` (modo editar: `?estado=editar`)

### 3. Grupo  (`Participantes(grupoId)` · nível 2 · S2, S3, S4, S14, S16, S17, S18)

**Propósito**: montar a lista (Montando) e acompanhar o sorteio (Sorteado/Concluído). **Ação principal**: "Sortear" → "Começar/Continuar a passagem" → nenhuma (Concluído).
**Layout (Orla)**: app bar `arrow_back` + nome do grupo (`titleLarge`, reticências) + ⋮ [W2]; coluna rolável; rodapé fixo.

**Montando** (de cima para baixo):
1. `InlineBanner` de evento, quando houver (sorteio desfeito, falha ao salvar).
2. [W2] `TrocaResumo` tocável → Editar grupo; sem troca: botão Texto `event` "Combinar data, local e valor".
3. Cabeçalho `titleSmall` "Participantes" + `CountChip` "7 pessoas".
4. Campo "Nome de quem participa" + `IconButton add` "Adicionar" à direita; IME "Adicionar" (o foco e o teclado ficam no campo).
5. `PrivacyNote`: "Os nomes ficam só neste aparelho. Ninguém, nem quem organiza, vê quem tirou quem."
6. Lista `ParticipanteItem(montagem)` — **mais recente em cima**; toque no nome → sheet Editar nome; `delete` → remove.
7. [W2] `AmigoListItem` "Quem não se tira" (`block`) com apoio "Ninguém marcado" / "Ana e Beto" / "Ana e Beto, Carla e Davi" / "3 duplas" + `chevron_right` → tela 5. Com restrição impossível: líder `warning` em `warning` e apoio "Do jeito que está, não dá para sortear".
8. Rodapé: motivo + Primária L `shuffle` "Sortear".

**Sorteado**: some o campo, a nota e os `delete`; a lista vira A→Z, só leitura, com `StatusChip` Pendente/Revelou; bloco de status no topo (container `surface-container`, raio `lg`): `titleMedium` "Sorteio feito" + `ProgressCount` + aviso de lista travada; linha "Quem não se tira" sem `chevron` (só leitura); rodapé "Começar a passagem" (0 revelaram) / "Continuar a passagem". [W2] Quem tem PIN aparece tocável, como na Passagem (`ParticipanteItem · revelado com PIN`: apoio "Revelou · rever com PIN", `chevron_right`) → Rever (tela 15); com ≥ 1 PIN o bloco de status ganha a linha `lock` "Quem criou PIN pode rever o seu amigo: toque no nome."
**Concluído**: bloco de status com `ProgressCount` em "Todos revelaram" (`check_circle`) + `bodyMedium` "Agora é guardar segredo até a troca."; sem rodapé de ação. [W2] Os mesmos itens com PIN tocáveis e a mesma linha — é por aqui que se revê depois da festa.

**Hierarquia (wire)**: Montando — 1º campo, 2º "Sortear", 3º lista; Sorteado — 1º "Continuar a passagem", 2º N de M, 3º lista.
**Objeto**: Grupo · detalhe — mostrado: nome, troca, participantes, situação, N de M, quem não se tira (resumo) · sob demanda: editar nome (sheet), duplas (tela 5), troca (Editar grupo) · avançado: refazer, apagar (⋮). **Nunca**: pares.

**Copy**
| Elemento | Texto |
|---|---|
| contagem | "1 pessoa" · "7 pessoas" |
| campo | rótulo "Nome de quem participa" · apoio "Toque em Adicionar no teclado" |
| erros do campo | vazio: "Escreva um nome." · repetido (RN4): "“Ana” já está no grupo." · limite: "O grupo chegou a 50 pessoas, o máximo." |
| vazio | `EmptyState` compacto (arte 72 dp, para caber acima do rodapé): título "Quem vai participar?" · corpo "Adicione pelo menos 3 nomes. Você também pode entrar na lista." |
| motivo do Sortear | "Faltam 3 pessoas para sortear." · "Faltam 2 pessoas para sortear." · "Falta 1 pessoa para sortear." · [W2] "As restrições travam o sorteio. Ajuste em Quem não se tira." |
| snackbar remover | "Ana saiu do grupo." · [W2] com dupla: "Ana saiu do grupo e da dupla com Beto." · ação "Desfazer" (10 s) |
| status | "Sorteio feito" · "3 de 7 revelaram" · "Todos revelaram" · "Agora é guardar segredo até a troca." |
| lista travada | [W1] "A lista ficou travada com o sorteio." · [W2] "A lista ficou travada com o sorteio. Para mudar alguém, refaça o sorteio." + Texto "Refazer sorteio" |
| rodapé | "Sortear" · "Começar a passagem" · "Continuar a passagem" |
| rever [W2] | item: "Revelou · rever com PIN" · linha do status: "Quem criou PIN pode rever o seu amigo: toque no nome." |
| menu ⋮ [W2] | "Editar grupo" · "Refazer sorteio" (só Sorteado/Concluído) · "Apagar grupo" (em `error`) |
| banners | sorteio desfeito: "Sorteio desfeito. Ajuste a lista se precisar e sorteie de novo." · falha ao salvar: "Não deu para guardar a última mudança. Confira se o aparelho tem espaço." + "Tentar de novo" |

**Estados**: vazio (0) · poucos (1–2, Sortear desabilitado) · pronto (≥ 3) · erro repetido · limite 50 · sorteando (botão carregando "Sorteando…") · sorteado (travado) · concluído · [W2] com quem pode rever · sorteio desfeito (banner) · restrição impossível [W2] · falha ao salvar.
**Temas**: escuro — bloco de status por tom, chips com o mesmo contraste auditado; claro — bordas `outline-variant` nos cartões. Nada além da troca de token.
**Interações**: adicionar → item entra no topo, campo limpa e mantém foco, `CountChip` atualiza (anunciado "4 pessoas"); repetido → texto fica, item existente pisca (DS) e a lista rola até ele; remover → snackbar com Desfazer (restaura nome, posição e dupla); "Sortear" → diálogo (tela 6); "Começar/Continuar a passagem" → Passagem (fade-through, entra no palco); ⋮ → menu; [W2] item com PIN → Rever (fade-through, entra no palco); Voltar → Meus grupos.
**Movimento**: item novo: fade + desce 8 dp (`base decelerate`); remover: fade + recolhe (`base`); troca Montando → Sorteado: o campo e os `delete` saem em fade `fast`, a lista reordena com `animateItem` (`base standard`).
**Responsivo**: ≥ 600 dp coluna 560; 200 %: itens crescem até 2 linhas + reticências, motivo quebra acima do botão.
**Acessibilidade**: ordem de foco app bar → banner → troca → campo → lista → linha de duplas → motivo → botão; `delete` = "Remover Ana"; item sorteado "Ana, pendente" / "Ana, já revelou" / [W2] com PIN "Ana, já revelou. Toque duas vezes para rever com PIN."; motivo do botão desabilitado ligado ao botão (`stateDescription`).
**Bordas**: 50 nomes (contagem fixa no cabeçalho rolando junto; botão sempre visível); nomes de 40 caracteres em 2 linhas; "ana " e "Ana" são o mesmo nome (RN4), "Lúcia" e "Lucia" são diferentes.
**W1**: sem `TrocaResumo`, sem linha de duplas, sem ⋮, sem "Refazer sorteio"; lista travada com o texto W1.
**Protótipo**: `prototype/grupo.html`

### 4. Editar nome  (sheet sobre o Grupo · S3)
`AmigoSheet`: título `headlineSmall` "Editar nome"; campo pré-preenchido com o texto selecionado e teclado aberto; ações "Cancelar" (Texto) + Primária M "Salvar" (desabilitada sem mudança). Mesmas regras e erros do campo do Grupo (o próprio nome não conta como repetido). Mantém o `id` (S3). Voltar/arrastar para baixo = cancelar. Sobe em `slow emphasizedDecelerate`, `imePadding`. **Protótipo**: `grupo.html?estado=editar-nome`.

### 5. Quem não se tira  (`Restricoes(grupoId)` · nível 2 · [W2] · S12, S13)

**Propósito**: marcar duplas que não podem se tirar (RN2 mútua → duas `Restricao`). **Ação principal**: "Marcar duas pessoas".
**Layout (Orla)**: app bar `arrow_back` + "Quem não se tira"; `bodyMedium on-surface-variant` "Casal, irmãos, quem mora junto: marque duas pessoas e uma não vai tirar a outra."; `InlineBanner` de aviso (se impossível); lista de duplas; rodapé Primária L `add` "Marcar duas pessoas".
**Item**: `AmigoListItem` líder `block`, título "Ana e Beto" (A→Z dentro da dupla), apoio "não se tiram", final `IconButton close` "Desmarcar Ana e Beto". Desmarcar = direto + snackbar "Ana e Beto podem se tirar de novo." + "Desfazer".
**Sheet "Quem não deve se tirar?"**: apoio "Uma não vai tirar a outra." + contador `labelMedium` "1 de 2" (anunciado); lista de `CheckboxItem` com todos os participantes A→Z; ao marcar a 1ª, quem já forma dupla com ela fica desabilitado com apoio "Já não se tiram"; com 2 marcadas as demais desabilitam; Primária M "Salvar" (desabilitada com motivo "Escolha mais 1 pessoa." / "Escolha 2 pessoas.") + "Cancelar".
**Viabilidade ao vivo (S13, prevenir)**: a cada mudança, o domínio testa as restrições com o `Sorteador` (resultado descartado; só `Possível`/`Impossível(motivo)` chega à tela — ver *Implementation notes*). Impossível → `InlineBanner` aviso (`warning`): **"Do jeito que está, não dá para sortear."** + o motivo (tabela *Falha.motivo*); o Grupo mostra a linha com `warning` e o motivo do Sortear.
**Copy**: "Quem não se tira" · "Casal, irmãos, quem mora junto: marque duas pessoas e uma não vai tirar a outra." · vazio: título "Ninguém marcado ainda" · corpo "Casais costumam preferir não se tirar. Marque duas pessoas e o sorteio respeita." · "Marcar duas pessoas" · "Quem não deve se tirar?" · "Uma não vai tirar a outra." · "1 de 2" · "Escolha 2 pessoas." · "Já não se tiram" · "Escolha mais 1 pessoa." · "Salvar" · "Cancelar" · "não se tiram" · "Ana e Beto podem se tirar de novo."
**Estados**: vazio · com duplas · impossível · sheet (0, 1, 2 escolhidas; dupla já marcada) · poucos participantes (< 3: corpo vira "Adicione pelo menos 3 pessoas antes de marcar quem não se tira." e o botão desabilita com esse motivo).
**Interações**: salvar → sheet desce, a dupla entra no topo com o mesmo destaque do item novo; Voltar → Grupo (tudo já gravado).
**Acessibilidade**: `CheckboxItem` anuncia "Ana, marcada, 1 de 2"; desabilitado anuncia o apoio; banner de aviso é `liveRegion` educado.
**Bordas**: 50 pessoas na sheet (rola, altura até 90 %); dupla com nomes longos quebra em 2 linhas.
**Protótipo**: `prototype/restricoes.html`

### 6. Sortear agora? · Não deu para sortear  (diálogos sobre o Grupo · S4, S13)

| Diálogo | Ícone | Título | Corpo | Ações |
|---|---|---|---|---|
| Confirmar | `shuffle` | "Sortear agora?" | "7 pessoas entram no sorteio. Depois dele, a lista fica travada." + [W1] "Para mudar alguém, só começando outro grupo." / [W2] "Para mudar alguém, é preciso refazer o sorteio." | Texto "Revisar" · Primária "Sortear" (foco inicial em "Sortear": não é destrutivo) |
| Falha | `info` | "Não deu para sortear" | o `Falha.motivo` (uma frase com causa e saída) | [W2] com restrições: Texto "Fechar" · Primária "Ajustar restrições" (→ tela 5) · sem restrições / [W1]: Primária "Entendi" |

"Sortear" mostra "Sorteando…" no botão se passar de 150 ms; sucesso → Passagem (estado "primeira vez"). O diálogo nunca mostra pares. **Protótipo**: `grupo.html?estado=confirmar-sorteio` · `?estado=falha-sorteio`.

### 7. Passagem — "Quem revela agora?"  (`Passagem(grupoId)` · palco · S5, S8, S17)

**Propósito**: quem pegou o celular acha o próprio nome. **Ação principal**: tocar no próprio nome (a lista é a ação; sem botão no rodapé).
**Layout (Palco + lista)**: cabeçalho de céu (mín. 280 dp): `close` 48 dp `on-sky` "Voltar ao grupo" · kicker `titleSmall on-sky-variant` "Família 2026" (primeira vez: "Sorteio feito! · Família 2026") · `NeonSign(displaySmall, primary)` "Quem revela agora?" · `bodyLarge on-sky` "Pegou o celular? Toque no seu nome." · piso 20 % (sol pequeno + mar). Calçadão: `InlineBanner` de evento (se houver) · `ProgressCount` "2 de 7 revelaram" (segmentada até 12) · pendentes A→Z (`ParticipanteItem` passagem pendente: `hourglass_empty`, nome, `chevron_right`) · cabeçalho `titleSmall on-surface-variant` "Já revelaram" · revelados A→Z (`check_circle`, chip "Revelou", não tocáveis; [W2] quem tem PIN: `ParticipanteItem · revelado com PIN` — apoio `bodySmall` "Revelou · rever com PIN" no lugar do chip, `chevron_right`, tocável) · nota `info` `bodySmall` (S17).
**Hierarquia (wire)**: 1º letreiro, 2º primeiro nome pendente, 3º N de M.
**Objeto**: Participante · item de passagem — mostrado: nome, status, [W2] se pode rever · nunca: quem tirou quem.
**Copy**: "Quem revela agora?" · "Pegou o celular? Toque no seu nome." · "Sorteio feito!" · "2 de 7 revelaram" · "Já revelaram" · "Revelou" · [W2] "Revelou · rever com PIN" · nota: "Alguém não veio? Tudo bem: o nome fica pendente e a pessoa revela quando pegar o celular, mesmo em outro dia." · snackbar "Carla já revelou." · banners em *Revelação interrompida* (tela 13).
**Estados**: padrão · primeira vez (após sortear) · um pendente · revelação interrompida (antes / depois; [W2] depois com PIN) · já revelado (snackbar) · [W2] com quem pode rever. Vazio não existe: com N = M o destino é o Fim.
**Temas**: escuro — noite com letreiro aceso; claro — entardecer, letreiro pintado. O calçadão é `surface` nos dois.
**Interações**: nome pendente → Confirmar (fade-through, "a luz muda"); [W2] revelado com PIN → Rever (fade-through); ✕/Voltar → Grupo; ao voltar de uma revelação, a pessoa desce para "Já revelaram" e a barra avança.
**Movimento**: primeira vez: letreiro acende (`flicker`)/pinta + sol sobe; retorno da revelação: o item sai dos pendentes e entra em "Já revelaram" (`animateItem`, `base standard`), número troca em fade 120, segmento acende (`base`). Reduzido: troca direta, fade 120.
**Responsivo**: a tela inteira rola; 200 %: o chip "Revelou" desce para a linha de baixo do nome (o nome nunca fica espremido), cabeçalho cresce (letreiro até 2 linhas, limitado a 1,5×), piso fica em 48 dp mín.
**Acessibilidade**: ordem letreiro → N de M → pendentes → revelados → nota; item pendente "Carla Souza, pendente. Toque duas vezes para revelar."; revelado "Ana, já revelou" sem ação; [W2] com PIN "Ana, já revelou. Toque duas vezes para rever com PIN."; mudança de N de M anunciada uma vez.
**Bordas**: 50 nomes; nome de 40 caracteres em 2 linhas; dois "Ana" impossíveis (RN4).
**Protótipo**: `prototype/passagem.html`

### 8. Confirmar — "Só você pode olhar"  (`ConfirmarIdentidade(grupoId, participanteId)` → estados do destino `Vez` na ADR-14 · palco · S6, [W2] S19)

**Propósito**: garantir que o celular está com a pessoa certa e avisar a regra antes do segredo. **Ação principal**: "Sou eu, revelar".
**Layout (Palco)**: céu: `arrow_back` 48 dp "Voltar à lista" · kicker `titleSmall on-sky-variant` "Passe o celular para" · `headlineLarge on-sky` nome (até 3 linhas; nome com mais de 20 caracteres desce para `headlineSmall` para nenhuma palavra quebrar no meio) · `bodyLarge on-sky` "Só você pode olhar a próxima tela." · `bodyMedium on-sky` com `visibility_off` 20: "O nome aparece uma vez só, e tocar na raspadinha já conta como revelado." · com TalkBack ligado, + "O leitor de tela vai falar o nome. Use fone se tiver gente perto." Calçadão: Primária L `glow.soft` (escuro) "Sou eu, revelar" + Texto "Escolher outro nome".
**Hierarquia (wire)**: 1º nome, 2º "Sou eu, revelar", 3º aviso.
**Estados**: padrão · TalkBack ligado · nome longo.
**Interações**: "Sou eu, revelar" → Revelação (fade-through); "Escolher outro nome"/Voltar → Passagem.
**Movimento**: entra em fade-through; o nome sobe 8 dp + fade (`base decelerate`). Reduzido: fade 120.
**Acessibilidade**: foco inicial no nome (`heading`); o botão é o último da ordem; o aviso nunca contém o nome sorteado (ainda não existe na memória).
**[W2] Dois passos no mesmo destino** (ADR-14: a vez vai de Confirmar à Revelação sem trocar de rota; a troca de passo usa o mesmo fade-through "a luz muda").

*Passo 1 · Identidade* — o layout do W1 com duas trocas de copy: o botão vira **"Sou eu"** (o próximo passo ainda não é a raspadinha) e o aviso vira **"Tocar na raspadinha já conta como revelado."** (o "uma vez só" passa para o passo 2, onde só vale para quem pula).

*Passo 2 · Crie um PIN* — template **Palco compacto**, dentro de `TelaSegura` daqui até sair do revelado.
- Céu: `arrow_back` 48 dp "Voltar" (ao passo 1) · kicker `titleSmall on-sky-variant` = nome de quem revela · `headlineSmall on-sky` **"Crie um PIN para rever depois"** · `bodyMedium on-sky` com `visibility_off` 20: **"Opcional. Sem PIN, o nome aparece uma vez só."** · piso 20 %.
- Calçadão: `PinField` centrado (4 casas + "Mostrar PIN") · linha de apoio `bodySmall on-surface-variant` centrada logo abaixo — é também o motivo do botão desabilitado (DS §5.1) · Primária L **"Revelar"** (`glow.soft` no escuro, só habilitada) · Texto **"Pular"**.
- Teclado: o do sistema, numérico de senha, aberto sozinho com o foco no campo ao entrar no passo; a ação "Concluído" do teclado = "Revelar" quando há 4 números válidos. O calçadão sobe com o teclado (`imePadding`) e o céu encolhe e rola: em 360 × 780 com o teclado aberto, título, campo e "Revelar" ficam visíveis.
- Hierarquia (wire): 1º título, 2º campo, 3º "Revelar"; "Pular" é a ação de texto.

| Estado | Campo | Linha de apoio | "Revelar" |
|---|---|---|---|
| vazio (entrada) | 4 casas vazias, foco na 1ª | "4 números que só você sabe. Não dá para trocar depois." | desabilitado |
| parcial (1–3) | pontos nas preenchidas, foco na próxima | "Faltam 3 números." · "Faltam 2 números." · "Falta 1 número." | desabilitado |
| pronto (4) | 4 pontos; o teclado fecha | "Pronto. O PIN passa a valer no primeiro toque na raspadinha." | habilitado |
| fácil de adivinhar (4) | contorno `error` nas 4 casas + tremor | `error` + ícone: "Esse PIN é fácil de adivinhar. Tente outro." | desabilitado |
| mostrar (com qualquer estado acima) | os números em `headlineSmall` no lugar dos pontos, até tocar de novo ("Esconder PIN") | a do estado | a do estado |

*Fácil de adivinhar* (regra proposta ao CEO, ver report; o protótipo já a segue): 4 iguais (0000, 1111…), 4 em sequência de 1 em 1 subindo ou descendo (0123 … 6789, 9876 … 3210) ou dois pares repetidos (1212, 3434…) — 114 de 10 000. O erro aparece no 4º número e some ao apagar um.

- **Interações**: "Revelar" → Revelação com o PIN só na memória (fade-through); "Pular" → Revelação sem PIN, sem diálogo (a consequência está no céu); Voltar/← → passo 1, PIN apagado; app sai da frente → PIN apagado e, ao voltar, passo 1 (nada aconteceu: segue pendente). Colar desligado; 5º número ignorado; o apagar do teclado tira o último.
- **Movimento**: passo 1 → 2 = fade-through (`fast` + `base`, escala 0,96 → 1); o teclado entra pelo sistema; "fácil de adivinhar" = tremor das casas (*Movimento*). Reduzido: fade 120, sem tremor.
- **Acessibilidade**: o campo é um nó só, `password()`, rótulo "PIN para rever, opcional", estado "2 de 4 números" — **nunca** os números, nem com "Mostrar"; a linha de apoio é `liveRegion` educado; ordem de foco título → campo → "Mostrar PIN" → "Revelar" → "Pular"; o aviso do fone (TalkBack) já veio no passo 1.
- **Sigilo** (RN14): o PIN não vai a rota, saved state, log, clipboard, autofill nem sugestão do teclado; sem miniatura em recentes nem captura a partir deste passo.
- **W1**: o passo 2 não existe; "Sou eu, revelar" leva direto à raspadinha.

**Protótipo**: `prototype/confirmar.html` (W2: "Sou eu" abre o passo do PIN; estados `pin`, `pin-parcial`, `pin-pronto`, `pin-facil`, `pin-mostrar`)

### 9. Revelação — raspadinha  (`Revelacao(grupoId, participanteId)` → estado do destino `Vez` na ADR-14 · palco compacto · `TelaSegura` · S6, S7, S11, [W2] S19)

**Propósito**: descobrir o amigo oculto, sozinho, uma vez. **Ação principal**: raspar (a raspadinha); depois "Esconder e passar".
**Layout (Palco compacto)**: céu (80 % úteis): `close` 48 dp "Sair sem revelar" (só antes do 1º toque) · `NeonSign(displaySmall, tertiary)` "Raspe e descubra" · `ScratchCard` (largura da coluna, máx. 360, 4:3 mín.) · depois de revelar, `bodyLarge on-sky`: W1 e [W2] sem PIN "Decore bem: o nome não aparece de novo." · [W2] com PIN "Se esquecer, dá para rever com o seu PIN." · piso 20 %. Calçadão: antes — Texto "Revelar sem raspar" (visível desde o 1º quadro, D7); depois — Primária L "Esconder e passar".
**Hierarquia (wire)**: 1º raspadinha (película com "Raspe aqui"), 2º "Revelar sem raspar", 3º letreiro; depois: 1º nome, 2º "Esconder e passar".
**Objeto**: Seu amigo oculto — mostrado só aqui, só depois de gravado.

**Raspadinha e ADR-7 (D4)** — o que o usuário vê, quadro a quadro:
| Momento | Película | Conteúdo sob a película | Calçadão |
|---|---|---|---|
| Repouso | 100 % opaca, "Raspe aqui" / "Use o dedo", dica `swipe` após 1,5 s | **vazio** (o nome não existe na memória nem na semântica) | "Revelar sem raspar" |
| 1º toque (raspar, "Revelar sem raspar" ou ação "Revelar" do TalkBack) | `onFirstTouch()` uma vez → `RevelarAmigo` grava "revelou" e, [W2] se houver, o PIN (hash + sal) **na mesma gravação** (RN12); película **não apaga** ainda | vazio | igual |
| Gravando > 150 ms | indicador 20 dp + "Só um instante…" no lugar de "Raspe aqui" | vazio | igual |
| Gravado | o mesmo traço passa a apagar; pincel 44 dp | "Você tirou" + nome (`revealName`, 40 → 28 sp, até 3 linhas) | igual |
| 55 % raspado ou veio de "Revelar sem raspar" | some (`reveal` 480 ms) e o nome salta (`spring.reveal`); cartão ganha `glow.hero`; o letreiro **apaga o brilho** (uma luz por tela) | visível | "Esconder e passar" |
| Falha ao gravar | intacta | vazio — o nome nunca aparece | `InlineBanner` erro "Não deu para guardar a revelação, então o nome continua escondido." + Primária "Tentar de novo" + Texto "Voltar à lista"; a pessoa segue pendente; [W2] o PIN também não é guardado e "Tentar de novo" usa o mesmo, ainda na memória |
| Já revelado (rota velha, recriação) | — | — | sai na hora para a Passagem + snackbar "Carla já revelou." |

**Esconder** ("Esconder e passar", Voltar, ON_STOP): o nome sai da composição **no mesmo quadro** (sem fade do nome); só então a tela sai em fade-through para a Passagem (ou Fim). Nenhuma transição compartilhada leva o nome.
**Copy**: "Raspe e descubra" · "Raspe aqui" · "Use o dedo" · "Revelar sem raspar" · "Só um instante…" · "Você tirou" · "Decore bem: o nome não aparece de novo." · [W2] com PIN "Se esquecer, dá para rever com o seu PIN." · "Esconder e passar" · "Sair sem revelar" (a11y do ✕) · TalkBack: "Toque duas vezes para revelar" · erro acima.
**Estados**: repouso · gravando · raspando · revelado · erro ao gravar · TalkBack · reduzido · nome longo · já revelado (redireciona) · [W2] revelado com PIN.
**Temas**: escuro — noite, letreiro turquesa aceso, cartão revelado com halo `glow.hero`; claro — entardecer, letreiro pintado, revelado com sombra pintada 3/3 dp. A película é a mesma nos dois (material físico).
**Movimento**: entra em fade-through; película e nome como na tabela; dica `hint` até 3 ciclos. Reduzido: sem dica animada, película some em fade 120, sem salto.
**Responsivo**: 320 dp: cartão 280 × 210; 200 %: a tela rola, cartão cresce com o texto, letreiro limitado a 1,5×, piso mín. 48 dp; paisagem: coluna 560, cartão máx. 360.
**Acessibilidade**: antes do 1º toque o cartão é `Role.Button` "Raspadinha. Raspe com o dedo ou use Revelar sem raspar" + ação "Revelar"; depois, foco em "Você tirou Ana" (lido uma vez); "Revelar sem raspar" ≥ 48 dp; TalkBack não lê o nome antes (o nome nem está carregado).
**Sigilo** (ADR-7, só o que se vê): sem miniatura em recentes nem captura (`TelaSegura`); girar a tela mantém o nome (ViewModel); sair por qualquer caminho esconde.
**Protótipo**: `prototype/revelacao.html`

### 10. Fim — "Todos revelaram!"  (`Fim(grupoId)` · palco · S8, S14)
**Propósito**: fechar a rodada com festa e lembrar a troca. **Ação principal**: "Concluir".
**Layout (Palco)**: céu: kicker "Família 2026" · `NeonSign(displayMedium, primary)` "Todos revelaram!" · `titleMedium on-sky` "7 de 7" · `bodyLarge on-sky` "Agora é guardar segredo até a troca." Calçadão: [W2] `TrocaResumo` (não tocável, versão por extenso "Sábado, 20 de dezembro") · [W2] com ≥ 1 PIN, nota `lock` `bodySmall on-surface-variant` "Esqueceu quem tirou? Com o PIN, dá para rever no grupo." · Primária L "Concluir".
**Estados**: com troca [W2] · sem troca · [W2] com PIN (nota). **Interações**: "Concluir"/Voltar → Meus grupos (pilha limpa até lá). **Movimento**: letreiro acende uma vez + sol sobe; reduzido: fade. **A11y**: o letreiro é o `heading` e o foco inicial. **Nunca**: lista de quem tirou quem. **Protótipo**: `prototype/fim.html`

### 11. Refazer o sorteio?  (diálogo destrutivo sobre o Grupo · [W2] · S16, D3)
Ícone `warning`; título "Refazer o sorteio de Família 2026?"; corpo por caso: **com revelações** "Quem já revelou (3 de 7) perde o que viu: todo mundo volta para pendente e quem tirou quem vai mudar. O grupo volta para a montagem e você sorteia de novo." · **ninguém revelou** "Ninguém revelou ainda. O grupo volta para a montagem e você sorteia de novo." · **concluído** "Todo mundo já revelou. Refazendo, cada um vai raspar de novo e quem tirou quem vai mudar." [W2] Com ≥ 1 PIN, os corpos *com revelações* e *concluído* terminam com "Os PINs criados deixam de valer." (se ninguém revelou, nenhum PIN existe — RN12). Ações: "Cancelar" (foco inicial) · Perigo "Refazer sorteio". Resultado: pares, revelações e PINs apagados (RN10), Grupo em Montando com banner "Sorteio desfeito…"; o próximo "Sortear" gera seed nova (RN9). **Protótipo**: `grupo.html?estado=refazer`.

### 12. Apagar o grupo? · Começar outro grupo?  (diálogos destrutivos · S15 [W2] · S10 [W1])
| | Título | Corpo | Ações | Depois |
|---|---|---|---|---|
| Apagar [W2] | "Apagar o grupo Família 2026?" | "Os nomes, as duplas, a troca, o sorteio e os PINs somem deste aparelho. Não dá para desfazer." + se houver pendentes: "Ainda tem 4 pessoas sem revelar." | "Cancelar" (foco) · Perigo "Apagar grupo" | Meus grupos + snackbar "Família 2026 foi apagado." (sem Desfazer: pares e PINs são apagados de verdade, RN11) |
| Começar outro [W1] | "Começar outro grupo?" | "Família 2026 vai ser apagado deste aparelho, com os nomes e o sorteio. Não dá para desfazer." | "Cancelar" (foco) · Perigo "Apagar e começar" | Novo grupo |
**Protótipo**: `grupo.html?estado=apagar` · `inicio.html?estado=w1`.

### 13. Revelação interrompida — "app fechado no meio"  (estado transversal da Passagem · S7, S9)
Quando a revelação termina **sem** "Esconder"/Voltar (ON_STOP: Home, recentes, tela apagada, ligação; ou processo morto e restaurado), o nome some e a Passagem abre com um `InlineBanner` info, dispensável ("Entendi"), uma vez:
| Caso | Texto | Lista |
|---|---|---|
| saiu antes do 1º toque | "Carla Souza ainda não revelou: a tela foi fechada antes de começar." | Carla em pendentes |
| saiu depois do 1º toque | "A tela de Carla Souza foi escondida porque o app saiu da frente. Como a raspadinha já tinha sido tocada, conta como revelado." · [W2] sem PIN + " Se não deu tempo de ver, só refazendo o sorteio." · [W2] com PIN + " Para ver o nome, use o PIN em Já revelaram." | Carla em "Já revelaram" ([W2] tocável se tiver PIN) |
O aviso só usa o nome de quem revela (público), nunca o sorteado; a redação é neutra de gênero. [W2] Sair no passo *Crie um PIN* ou no Rever não gera aviso: nada foi guardado (PIN) ou nada mudou (Rever). Ao reabrir do zero (S9), `Inicio` leva à Passagem e o mesmo aviso aparece se a última revelação foi interrompida. **Protótipo**: `passagem.html?estado=interrompida-antes` · `?estado=interrompida-depois` · `?estado=interrompida-depois-pin`; e de verdade: na Revelação, troque de aba do navegador (simula sair do app).

### 14. Ícone adaptativo e abertura
- **Conceito**: o sol retrô **metade escondido** atrás do horizonte — o amigo que está oculto. Três cortes horizontais no sol (assinatura synthwave), linha do horizonte turquesa e três ondas do mar que encurtam (perspectiva da orla).
- **Camadas** (108 × 108 dp, zona segura círculo de 66 dp): fundo = degradê vertical `noite.6 #180C2E` → `noite.17 #321E58` → `magenta.20 #64003A`; frente = sol r 24 dp centrado em (54, 60), degradê `sun-top #FF8C53` → `sun-bottom #FF44A4` em cima do horizonte, horizonte `turquesa.80 #59D9DA` 1,5 dp, ondas `turquesa.70 #00BEC0` 2 dp; **monocromático** (ícones temáticos Android 13+) = mesma silhueta em uma cor. Tudo dentro da zona segura: sobrevive a círculo, squircle, quadrado arredondado e gota.
- **Splash** (SplashScreen API): fundo `surface` do tema (claro areia / escuro noite), ícone = camada da frente, sem animação (o app abre direto na etapa atual).
- Arquivos: `prototype/icone/ic_launcher_background.svg`, `ic_launcher_foreground.svg`, `ic_launcher_monochrome.svg` (para `res/drawable/*.xml` via Vector Asset); hex aqui porque é arte de launcher, fora do tema. **Protótipo**: `prototype/icone.html`.

### 15. Rever — "Digite seu PIN"  (`Rever(grupoId, participanteId)` · palco compacto · `TelaSegura` · [W2] · S25, S26)

**Propósito**: quem esqueceu vê o seu amigo de novo, sozinho, com o próprio PIN. **Ação principal**: digitar o PIN (confere sozinho no 4º número); depois "Esconder e passar".
**Entrada**: item "Revelou · rever com PIN" na Passagem ("Já revelaram") ou no Grupo sorteado/concluído. Sem PIN não há entrada (o item não é tocável). **Saída**: sempre para a origem.
**Layout (Palco compacto)**: céu: `close` 48 dp "Voltar" · kicker `titleSmall on-sky-variant` = nome de quem revê · `headlineSmall on-sky` **"Digite seu PIN"** · `bodyMedium on-sky` "Para ver de novo quem você tirou." · com TalkBack, + `info` "O leitor de tela vai falar o nome. Use fone se tiver gente perto." · piso 20 %. Calçadão: `PinField` (sem "Mostrar") · linha de apoio centrada · Texto **"Esqueci o PIN"**. Teclado numérico do sistema aberto sozinho; sem botão de confirmar.
**Depois de acertar**: no céu, título e texto dão lugar ao cartão da raspadinha **já revelado** — sem película: "Você tirou" + nome (`revealName`, 40 → 28 sp, até 3 linhas), `glow.hero` no escuro / sombra pintada no claro — e `bodyLarge on-sky` "Esconda antes de passar o celular."; no calçadão, o campo dá lugar à Primária L **"Esconder e passar"**; o teclado fecha.
**Hierarquia (wire)**: 1º título, 2º campo, 3º "Esqueci o PIN"; depois: 1º nome, 2º "Esconder e passar".
**Objeto**: Seu amigo oculto — mostrado só aqui e na Revelação, e só depois de o PIN conferir.

| Estado | Campo | Linha de apoio | Teclado e ações |
|---|---|---|---|
| digitando (0–3) | como no passo do PIN | "O PIN que você criou na sua vez." | teclado aberto · "Esqueci o PIN" |
| conferindo (> 150 ms; o hash leva até ~1,5 s, ADR-13) | 4 pontos, 38 % | indicador 20 dp + "Conferindo…" | campo e "Esqueci o PIN" desabilitados |
| errado | as casas tremem e limpam; contorno `error` até o próximo número | `error` + ícone: "PIN incorreto. Faltam 2 tentativas." · "PIN incorreto. Falta 1 tentativa." | teclado continua aberto |
| bloqueado | 4 casas a 38 %, campo desabilitado | `lock_clock` + "Muitas tentativas. Tente de novo em 0:30." (conta a cada segundo, tnum) | teclado fecha · "Esqueci o PIN" ativo |
| fim da espera | volta a digitando | "Pode tentar de novo." (anunciado) | teclado abre no toque |
| revisto | — (sai) | — | "Esconder e passar" |
| falha ao conferir | limpo | `InlineBanner` erro "Não deu para conferir agora. Tente de novo." | o nome nunca aparece sem a conferência gravada |
| sorteio refeito (rota velha) | — | sai na hora para o Grupo + snackbar "Os PINs deixaram de valer com o novo sorteio." | — |

**Bloqueio (RN13)**: o 3º erro seguido bloqueia por 0:30; cada 3 erros seguintes dobram (1:00, 2:00, 4:00…); acerto zera; é por pessoa; fechar o app, reiniciar ou mudar a hora nunca encurta (ADR-13). Ao abrir o Rever durante um bloqueio, a tela já entra bloqueada com o tempo que falta. "Faltam N tentativas" conta só até o próximo bloqueio (depois de cada espera, de novo 3).
**Diálogo "Esqueceu o PIN?"** (`AmigoDialog`, ícone `info`): corpo "O PIN não pode ser trocado nem recuperado, nem por quem organiza. Se você não lembra quem tirou, o jeito é refazer o sorteio no grupo, e aí todo mundo revela de novo." · Primária "Entendi". Não leva a Refazer: é ação destrutiva do grupo, com o próprio aviso (tela 11).
**Copy**: "Digite seu PIN" · "Para ver de novo quem você tirou." · "O PIN que você criou na sua vez." · "Conferindo…" · "PIN incorreto. Faltam 2 tentativas." · "PIN incorreto. Falta 1 tentativa." · "Muitas tentativas. Tente de novo em 0:30." · "Pode tentar de novo." · "Esqueci o PIN" · "Esqueceu o PIN?" · corpo acima · "Entendi" · "Você tirou" · "Esconda antes de passar o celular." · "Esconder e passar" · "Não deu para conferir agora. Tente de novo." · "Os PINs deixaram de valer com o novo sorteio." · a11y do ✕: "Voltar".
**Temas**: como a Revelação — escuro noite com o cartão em `glow.hero`; claro entardecer com sombra pintada; antes de acertar, nada brilha.
**Interações**: números → confere no 4º; apagar do teclado tira o último; ✕/Voltar antes de acertar → origem; depois de acertar, Voltar = Esconder; ON_STOP → nome some no mesmo quadro e volta à origem, sem aviso (nada mudou); girar mantém o estado (ViewModel), nunca o PIN em saved state.
**Movimento**: entra em fade-through; errado = tremor (*Movimento*); acerto = casas somem em fade `fast` e o cartão entra com `spring.reveal` (0,92 → 1) + brilho; Esconder = nome some (`instant`), depois fade-through. Reduzido: fade 120, sem tremor nem salto.
**Responsivo**: 320 dp e 200 % como a Revelação (a tela rola, cartão cresce com o texto, piso mín. 48 dp).
**Acessibilidade**: campo "PIN, senha, 2 de 4 números"; erro e bloqueio anunciados uma vez (início e fim da espera, nunca a cada segundo); depois de acertar, o foco vai a "Você tirou Ana" (lido uma vez); "Esqueci o PIN" ≥ 48 dp.
**Sigilo**: `TelaSegura` na rota inteira; o nome só é carregado depois de o PIN conferir; o PIN digitado some da memória ao conferir.
**N de M**: não muda (RN13). **W1**: não existe.
**Protótipo**: `prototype/rever.html` (PIN dos dados de exemplo: **1987** — Bia, em Turma da praia; Vó Lurdes, nos estados)

---

## Falha.motivo — voz e redação (ADR-5/ADR-6)

Uma frase de causa + uma de saída, voz do anfitrião, sem culpa, ≤ 160 caracteres com nomes curtos. O domínio monta o texto com `Participante.nome`; a tela só exibe. Listas de nomes: "Ana" · "Ana e Beto" · "Ana, Beto e Carla" · 4+: "Ana, Beto, Carla e mais 2 pessoas"; em N(S) a conjunção é "ou" ("Carla ou Davi").

| Caso (ADR-5/6) | Texto exato |
|---|---|
| alguém sem opção | "Com essas restrições, {X} não tem ninguém para tirar. Desmarque uma dupla de {X} ou chame mais gente." |
| ninguém pode tirar alguém | "Com essas restrições, ninguém pode tirar {X}. Desmarque uma dupla de {X} ou chame mais gente." |
| grupo travado (testemunha de Hall: o conjunto S e quem eles ainda podem tirar, N(S), com \|N(S)\| < \|S\|) | "{S} só podem tirar {N(S)}, e cada pessoa só pode ser tirada uma vez. Desmarque uma dupla de um deles ou chame mais gente." — ex.: "Ana e Beto só podem tirar Carla, e cada pessoa só pode ser tirada uma vez. Desmarque uma dupla de um deles ou chame mais gente." |
| menos de 2 pessoas (0 ou 1) | "Precisa de pelo menos 2 pessoas para sortear." (a interface nunca chega aqui: RN3 bloqueia antes com "Faltam N pessoas para sortear.") |
| ids repetidos | "Tem alguém repetido na lista. Confira os nomes e tente de novo." (a interface nunca chega aqui: RN4) |

## Formatos e plurais
| Dado | Regra | Exemplos |
|---|---|---|
| contagem | singular/plural | "1 pessoa" · "7 pessoas" · "1 dupla" · "3 duplas" |
| progresso | tnum, "N de M revelaram"; N = M → "Todos revelaram" | "0 de 7 revelaram" · "3 de 7 revelaram" |
| faltam | "Falta 1 pessoa…" · "Faltam N pessoas…" | |
| data curta (cartão, Grupo, campo) | `EEE., d 'de' MMM.` pt-BR, inicial maiúscula | "Sáb., 20 de dez." (campo: + " de 2026") |
| data longa (Fim) | `EEEE, d 'de' MMMM` | "Sábado, 20 de dezembro" |
| valor | `NumberFormat` pt-BR moeda, sem centavos quando inteiro | "R$ 100" · "R$ 49,90" · "R$ 1.200" |
| nomes | como digitados (trim, espaços internos colapsados) | "Tio Beto" |
| números do PIN [W2] | "Falta 1 número." · "Faltam N números." | "Faltam 2 números." |
| tentativas [W2] | "Falta 1 tentativa." · "Faltam N tentativas." | "PIN incorreto. Faltam 2 tentativas." |
| espera do bloqueio [W2] | `m:ss` tnum até 59:59; depois `H h MM min` | "0:30" · "1:00" · "4:00" · "1 h 04 min" |

## Movimento — coreografia geral
| Transição | Como | Token |
|---|---|---|
| Orla → Orla (para frente / voltar) | eixo X compartilhado: entra 8 % + fade, sai fade | `base emphasizedDecelerate` / saída `fast` |
| entrar no palco (Grupo → Passagem → Confirmar → Revelação) | fade-through "a luz muda": sai 120, entra 220 com escala 0,96 → 1 | `fast` + `base` |
| sair do palco | espelho | |
| Esconder | nome some no mesmo quadro (`instant`), depois fade-through | `instant` → `fast`/`base` |
| letreiro | acende (escuro, `flicker`) / pinta (claro, `base decelerate`) uma vez por entrada em Passagem (1ª vez), Fim e Meus grupos (1ª vez) | |
| sheet · diálogo · snackbar · item | DS §4.8 | |
| passo Identidade → Crie um PIN [W2] | fade-through dentro do destino da vez | `fast` + `base` |
| PIN errado / fácil de adivinhar [W2] | as 4 casas tremem ±8 dp, 3 ciclos, e (só o errado) limpam no fim | `base standard` |
| Rever: acerto [W2] | casas somem; cartão entra sem película, salta e brilha | `fast` + `spring.reveal` |
Interrupção: reversível do ponto atual. **Reduzido**: só fades ≤ 120 ms em tudo; letreiro sem cintilar, sol parado, dica parada; [W2] PIN sem tremor (contorno de erro fixo), cartão do Rever em fade 120.

### Uma luz por tela (DS princípio 2)
| Tela | O que brilha (escuro aceso / claro pintado) | O que nunca brilha junto |
|---|---|---|
| Meus grupos — primeira vez | letreiro "Amigo Oculto" | "Criar grupo" |
| Passagem | letreiro "Quem revela agora?" | itens da lista |
| Confirmar | botão "Sou eu, revelar" (`glow.soft`) | — (sem letreiro) |
| Revelação | antes: letreiro "Raspe e descubra" · depois: o cartão (`glow.hero`), e o letreiro apaga | "Esconder e passar" |
| Fim | letreiro "Todos revelaram!" | "Concluir" |
| Confirmar · Crie um PIN [W2] | "Revelar" (`glow.soft`), só quando habilitado | — (sem letreiro) |
| Rever [W2] | antes: nada · depois: o cartão (`glow.hero`) | "Esconder e passar" |
| Telas Orla | nada | — |

## Acessibilidade (transversal)
Alvos ≥ 48 dp; texto em `sp` até 200 % em 320 dp (palco rola, letreiro ≤ 1,5×); cor nunca sozinha (status = ícone + texto; aviso = ícone + texto); foco visível `focus-ring`; ordem de foco = ordem visual com a ação principal por último; títulos com `heading()`; nenhum anúncio de acessibilidade contém o nome sorteado fora da raspadinha; TalkBack recebe o aviso do fone na Confirmação. [W2] PIN: um nó `password()` com estado "N de 4 números", nunca os números (nem com "Mostrar"); erro e bloqueio anunciados uma vez (início e fim da espera, nunca a cada segundo); o aviso do fone também no Rever.

---

## Implementation notes
1. **Ordem de construção** (depois do tema): templates Orla/Palco/Palco + lista → Meus grupos e Novo grupo [W1] → Grupo (montagem, sheet, diálogo Sortear) → Passagem → Confirmar → Revelação (com `TelaSegura` e o `ScratchCard` armado no 1º toque) → Fim → revelação interrompida. W2: Editar grupo + `AmigoDatePicker` → `TrocaResumo` → Quem não se tira + sheet + viabilidade → Refazer/Apagar → Meus grupos multi-grupo → PIN: `PinField` → passo *Crie um PIN* → selar no 1º toque → itens com PIN (Passagem, Grupo) → Rever + bloqueio + diálogo.
2. **Reusar** do DS: `AmigoTopBar`, `AmigoTextField`, `AmigoButton`, `StatusChip`, `CountChip`, `ProgressCount`, `PrivacyNote`, `EmptyState`, `ParticipanteItem`, `GrupoCard`, `AmigoDialog`, `AmigoSheet`, `NeonSign`, `SkyBackdrop`, `ScratchCard`. **Criar**: as peças de *Adições* (6 + [W2] `PinField`) + 9 ícones.
3. **ScratchCard (ajuste ADR-7)**: API do core `ScratchCard(armed: Boolean, content: (@Composable () -> Unit)?, onFirstTouch: () -> Unit, onRevealAnimationEnd: () -> Unit)`; `onFirstTouch` dispara uma vez no 1º `pointerDown` da película, no "Revelar sem raspar" ou na ação de acessibilidade; enquanto `content == null` a película não apaga. Os nomes de parâmetros são sugestão; o contrato visível é a tabela da tela 9.
4. **Viabilidade das restrições** (tela 5): um caso de uso do domínio chama o `Sorteador` com uma seed qualquer e devolve só `Possivel | Impossivel(motivo)` — o `Sucesso` (pares) é descartado ali e nunca sobe à apresentação nem é gravado (ADR-4). Custo ≤ 50 ms (ADR-5).
5. **Revelação interrompida**: a Passagem precisa saber "quem saiu e se já tinha tocado" (não é segredo) — sinal de uma vez para a tela anterior; o mecanismo é da arquitetura.
6. **Assets**: ícones Material Symbols Rounded (`person`, `event`, `location_on`, `payments`, `more_vert`, `block`, `restart_alt` + os do DS); vetores do launcher de `prototype/icone/`; `ic_sol_retro`/`ic_palmeira` do DS para o vazio.
7. Strings em `res/values/strings.xml` com `plurals` para pessoas, duplas, faltam, "N de M" e [W2] números e tentativas.
8. **Destino da vez** [W2] (ADR-14): Identidade → Crie um PIN → Raspadinha → Revelado são estados de um destino; o PIN vive no ViewModel desse destino do 1º número ao 1º toque e some com ele (pop, ON_STOP, Voltar ao passo 1). `TelaSegura` cobre pelo menos de *Crie um PIN* até sair do revelado.
9. **`PinField`** = `BasicSecureTextField` (Foundation ≥ 1.7, já no BOM 2026.02) com `TextObfuscationMode.RevealLastTyped` ("Mostrar" = `Visible`), `KeyboardOptions(keyboardType = NumberPassword, autoCorrectEnabled = false, imeAction = Done)`, `InputTransformation` que aceita só dígitos e no máximo 4, decoração própria das 4 casas; sem menu de texto (copiar/colar), fora do autofill e do content capture. Sem teclado próprio: o do sistema é o "teclado numérico de senha" da S19, com a leitura de teclas que o Android já faz em campo de senha.
10. **Tempo do hash** (ADR-13, 0,5–1,5 s): para o 1º toque não esperar o PBKDF2, o hash pode ser calculado ao tocar "Revelar" (enquanto a raspadinha entra) e só o resultado ser selado no 1º toque; se ainda não terminou, a película mostra "Só um instante…" (tela 9). No Rever, "Conferindo…" cobre a espera.
11. **Bloqueio**: a tela recebe do domínio "faltam N tentativas" ou "bloqueado, faltam X ms" (relógio monotônico, ADR-13) e só faz a contagem visual a cada segundo; o tempo exibido nunca vem do relógio de parede.
12. **Strings × THREAT-MODEL** (`StringsTest.nenhuma_copy_promete_rever`): passa a valer para o W1 e para o caminho sem PIN; as únicas strings com "rever" são as do PIN (telas 3, 7, 8 passo 2, 9 com PIN, 10, 13 com PIN, 15).
13. **Rever pelo Grupo**: o item com PIN do Grupo (feature `grupo`) abre o mesmo destino `Rever` da feature `revelacao` por callback do `AppNavHost` (ADR-8), levando a origem para o Voltar.

## Design acceptance checks
1. `[unit]` Sigilo: nenhuma tela, ViewModel de lista ou estado de UI fora da Revelação e do Rever recebe pares ou `AmigoRevelado`; a Passagem lista pendentes A→Z e depois "Já revelaram" A→Z — sem PIN não tocável ("{nome}, já revelou"), [W2] com PIN tocável ("Revelou · rever com PIN"); Fim e Grupo Concluído não mostram quem tirou quem.
2. `[unit]` Revelação: o 1º toque na película, "Revelar sem raspar" ou a ação "Revelar" chama `RevelarAmigo` uma única vez — [W2] levando o PIN do passo 2, gravado na mesma operação do "revelou"; até a resposta a película tem alfa 1 e o nome não está na composição nem na semântica; com `FalhaAoSalvar` o nome nunca aparece (estado de `estados.html#revelacao-erro`) e nenhum PIN fica guardado; sair antes do 1º toque não guarda PIN.
3. `[unit]` "Esconder e passar", Voltar e ON_STOP — na Revelação e no Rever — tiram o nome da composição no mesmo quadro e voltam à origem (`popUpTo(Passagem)`, Fim se N = M; Rever → Passagem ou Grupo), sem prévia de Voltar preditivo; depois de ON_STOP na Revelação a Passagem mostra o banner exato da tela 13 (antes/depois do 1º toque; [W2] depois com e sem PIN).
4. `[browser]` "Revelar sem raspar" aparece no 1º quadro, abaixo da raspadinha, com alvo ≥ 48 × 48 dp, e some depois de revelar; com TalkBack o cartão é anunciado "Raspadinha. Raspe com o dedo ou use Revelar sem raspar" e nenhum nome é lido antes de revelar.
5. `[unit]` Toda string das telas é igual às tabelas de Copy desta spec (plurais e formatos de *Formatos e plurais*, cada linha de *Falha.motivo*); nenhuma string do W1 nem do caminho sem PIN contém "rever"; as variantes com PIN (telas 3, 7, 9, 10, 11, 13) só aparecem quando a pessoa ou o grupo tem PIN.
6. `[unit]` Grupo: trim vazio → "Escreva um nome."; repetido ignorando caixa/espaços → "“Ana” já está no grupo." mantendo o texto; máx. 40 caracteres e 50 pessoas; "Sortear" desabilitado com "Faltam N pessoas para sortear." abaixo de 3; depois do sorteio não há campo, `delete`, edição nem duplas editáveis e aparece o aviso de lista travada; "Refazer sorteio" (foco em "Cancelar") volta a Montando com revelações **e PINs** apagados e o banner "Sorteio desfeito…".
7. `[unit]` [W2] Passo *Crie um PIN*: aceita só dígitos, no máximo 4, sem colar; "Revelar" só habilita com 4 números que não sejam fáceis de adivinhar (regra da tela 8) e a linha de apoio segue a tabela de estados; "Pular" segue sem PIN; o campo é `password()` com estado "N de 4 números", teclado `NumberPassword`, sem autocorreção, sugestão, autofill nem menu de texto; o PIN não aparece em rota, saved state nem semântica.
8. `[unit]` [W2] Rever: PIN certo mostra o nome sem raspadinha e não muda "N de M" nem "Revelou"; errado mostra "PIN incorreto. Faltam 2 tentativas." / "PIN incorreto. Falta 1 tentativa."; o 3º erro seguido bloqueia 30 s e cada 3 erros seguintes dobram (1:00, 2:00…), com "Muitas tentativas. Tente de novo em m:ss"; contador e bloqueio sobrevivem a fechar o app e não usam o relógio de parede; acerto zera; "Esqueci o PIN" abre o diálogo exato da tela 15.
9. `[browser]` Quem não se tira: a sheet aceita exatamente 2 pessoas e desabilita quem já forma dupla com a 1ª ("Já não se tiram"); um conjunto impossível mostra o banner de aviso com o motivo e o Grupo desabilita "Sortear" com "As restrições travam o sorteio. Ajuste em Quem não se tira."
10. `[browser]` No **escuro** e no claro, Passagem, Confirmar (os dois passos), Revelação, Rever e Fim, e os diálogos "Sortear agora?", "Não deu para sortear", "Refazer o sorteio…?", "Apagar o grupo…?" e "Esqueceu o PIN?" batem com `estados.html`: texto só na faixa permitida do céu, ações só no calçadão; no escuro o letreiro está aceso e, depois de revelar ou rever, só o cartão brilha — uma luz por tela.
11. `[browser]` Com fonte 200 % em 320 dp, Grupo, Passagem, Confirmar (os dois passos), Revelação e Rever não cortam nem sobrepõem texto (só o título da app bar e o rótulo flutuante podem usar reticências): a tela rola, as 4 casas + "Mostrar PIN" cabem na coluna, rótulos e chips quebram linha, nenhuma palavra de nome quebra no meio — como o protótipo em "Fonte 200%" + "320 dp"; em 100 % o nome revelado de 40 caracteres cabe em até 3 linhas (40 → 28 sp).
12. `[browser]` Navegação Orla → Orla = eixo X 220 ms `emphasizedDecelerate`; entrar no palco e passar de Identidade a *Crie um PIN* = fade-through (120 + 220, escala 0,96 → 1); PIN errado = tremor de 3 ciclos em 220 ms; ao esconder, nenhum quadro da saída mostra o nome; com "Remover animações", só fades ≤ 120 ms e nenhum tremor.
13. `[unit]` Voltar do sistema em cada tela segue a tabela *Voltar do sistema em cada ponto* (inclusive Novo/Editar grupo com texto → "Descartar…?", passo do PIN → identidade com o PIN apagado, Fim → Meus grupos); abertura a frio vai à etapa do grupo mais recente (Sorteado com pendentes → Passagem; Montando → Grupo; Concluído ou nenhum → Meus grupos); Meus grupos ordena por `atualizadoEm` desc; "Apagar grupo" remove grupo, pares e PINs e mostra "Família 2026 foi apagado.".
14. `[browser]` [W2] Com o passo *Crie um PIN*, a Revelação ou o Rever na tela, a miniatura de recentes e a captura (`adb exec-out screencap`) saem pretas (`TelaSegura`); em Meus grupos, Grupo, Passagem e Fim, não.
15. `[browser]` Ícone adaptativo: frente inteira dentro da zona segura de 66 dp, camada monocromática presente; nas máscaras círculo e squircle bate com `icone.html`; a splash usa `surface` do tema + a frente do ícone.

## Known gaps
- **W3 (não desenhado)**: duplicar grupo para o próximo ano (S20); restrição direcional (S21); som, haptics e animação rica (S22) — inclusive vibração de tecla e de erro do PIN; compartilhar detalhes da troca por texto (S23); dica de presente (S24); PIN do organizador para refazer/apagar (S27, T14).
- **Esqueci o PIN**: não tem saída individual (RN12: não se troca nem se redefine); só "Refazer sorteio", que zera todos. O diálogo da tela 15 diz isso com todas as letras.
- **Impostor da 1ª revelação** (T3): o PIN nasce na vez, então não impede que outra pessoa revele — e crie um PIN — no lugar de um ausente; risco aceito em D10. Só um PIN definido antes do sorteio preveniria (podado: duas voltas do celular).
- **Confirmar o PIN digitando duas vezes**: cortado para caber em ≤ 15 s (O6); "Mostrar PIN" e o último número visível por instantes cobrem o erro de digitação. Medir no teste de corredor se alguém cria um PIN que não consegue repetir.
- **Passo do PIN ↔ O3/O6**: no W2 todo mundo dá um toque a mais ("Sou eu" → "Pular" ou o PIN). Medir se mata o clima e se a maioria cria; se ninguém criar, tornar obrigatório (W3) ou mover para depois do nome (ASSUMPTIONS do produto).
- **PIN fácil de adivinhar**: a regra da tela 8 (114 combinações) depende da CEO-DECISION do report; sem ela, um curioso acerta os PINs mais comuns em poucas tentativas antes do primeiro bloqueio.
- **Teclado do PIN**: é o do sistema; o campo pede "senha, sem aprendizado", mas um teclado de terceiros que o dono instalou continua sendo o teclado — fora do modelo, como D11.
- **Revelar sem raspar ↔ O3**: com o botão visível desde o início (D7), parte das pessoas pode pular a raspadinha; medir no teste de corredor.
- **Teste com gente real** do agrupamento e dos rótulos ("Quem não se tira", "Passe o celular", "rever com PIN") — tree test com 5–15 pessoas; raspadinha entendida em ≤ 5 s (O3), PIN criado em ≤ 15 s e revisto em ≤ 30 s (O6) com 3 pessoas no protótipo.
- **Alto contraste**, tablet/dobrável com layout próprio, paisagem com layout próprio, RTL: fora (herdado do DS).
- **Tela "Sobre/Licenças"** (OFL): sem tela; licenças em `assets/licenses/`.
- **Importar nomes de contatos**: podado (permissão + privacidade).
- **Editar o nome do grupo no W1**: não existe; entra com Editar grupo no W2.
- **Desfazer o apagar grupo**: não existe (apaga pares e PINs de verdade).
- **Nota de privacidade de data/local**: só a nota dos nomes; data/local/valor também ficam só no aparelho e a frase da primeira vez cobre.

## Later slices
- **Cake (W2)**: nesta spec, marcado [W2] — inclusive o PIN para rever (S19, S25, S26).
- **Wedding cake (W3)**: duplicar, direcional, compartilhar, dica, som/haptics e o PIN do organizador para refazer/apagar (S27) — que reaproveita o `PinField` e o Palco compacto do Rever.

## Open questions (PM)
- O critério da S6 ("revelar tudo após 3 s") e o da S7 ("ao nome ficar visível") devem ser reescritos com a tabela da tela 9 (1º toque, D4/D7).
- A S3 diz "remover pede confirmação só se já houver sorteio": com a lista travada (S18) a remoção pós-sorteio não existe; vale "Refazer sorteio" (F6).
- S19 põe o campo de PIN "na confirmação"; a spec o põe num passo logo depois de "Sou eu", no mesmo destino (ADR-14), para o PIN nascer já na mão certa — o "Pular" da S19 fica nesse passo.
- S25 cita só "Já revelaram" (Passagem); depois de "Todos revelaram" a Passagem dá lugar ao Fim, então a spec abre o mesmo Rever pelo Grupo sorteado/concluído — é a mesma história, não um recurso novo.
- S26 diz "Bloqueado. Tente em 0:29"; a spec usa "Muitas tentativas. Tente de novo em 0:29." (diz o porquê, voz do DS §8).
