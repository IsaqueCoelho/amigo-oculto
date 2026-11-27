---
id: TASK-009
title: Sorteador por busca (rejeição uniforme + emparelhamento exato, determinismo por seed) e SorteadorProvider.criar()
wave: W1
role: developer
repo: .
stack: android
ui: false
security: false
security_spec:
depends_on: []
status: DONE
worker:
attempts: 0
escalated: false
blocked_on:
merged: .@64dc8b8
---

## Objective
`SorteadorProvider.criar()` devolve uma implementação real do contrato `Sorteador`: acha uma atribuição válida sempre que ela existe (uniforme no caso comum, exata sempre) e, quando não existe, falha com um motivo em português que nomeia quem travou. Com isso o app deixa de ter `TODO` no coração do produto, e a hipótese O1 do cupcake fica provada por testes unitários e por propriedade.

## Context
- Arquitetura: `docs/architecture/TASK-004.md` → ADR-5 (algoritmo), ADR-6 (entradas-limite), ADR-11 (testes do Sorteador). O **texto** de cada `motivo` e as listas de nomes vêm de `docs/design/TASK-003/DESIGN.md → Falha.motivo — voz e redação` e `→ Formatos e plurais`.
- Contrato fixo: `app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt` (`Participante`, `Restricao`, `ResultadoSorteio.Sucesso/Falha`, `Sorteador.sortear(participantes, restricoes, seed)`, `SorteadorProvider.criar()`). **Só o corpo de `criar()` muda**; nenhuma assinatura, nome ou pacote.
- Nada a consumir ainda: esta task não depende de nenhuma outra; a TASK-012 chama o `Sorteador` por injeção.
- Expected files (produção): `app/src/main/java/com/cdi/amigooculto/domain/SorteadorPorBusca.kt` (`internal`), no máximo mais um arquivo `internal` no mesmo pacote para a redação dos motivos, e o corpo de `criar()` em `domain/Sorteador.kt`.
- Expected files (testes): `app/src/test/java/com/cdi/amigooculto/domain/` — `SorteadorPorBuscaTest.kt` (casos), `SorteadorPropriedadesTest.kt` (propriedades e oráculo), `SorteadorMotivosTest.kt` (textos exatos), `SorteadorDesempenhoTest.kt` (n = 30 denso e n = 50).
- Gotchas:
  - `ArquiteturaTest` — mais estrito que o texto de D2: `core` importa só `core` e `R`; feature importa de outra só o pacote `domain`; o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature; `feature/revelacao` proíbe também `Intent` e `TextToSpeech`; exceção da W1 aparece no diff do verificador (TASK-008@ae9b793). Aqui importa: o pacote `domain` é Kotlin puro (sem `android`/`androidx`, sem `data`/`presentation`).
  - `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6 é o único que roda com Kotlin 2.4.20; `detekt` depende de `detektMain` (type resolution) (TASK-006@62cefb7).

## Requirements
Um commit por fatia.
1. **Entradas-limite** (ADR-6): 0 ou 1 participante → `Falha` ("Precisa de pelo menos 2 pessoas para sortear."); ids repetidos → `Falha` ("Tem alguém repetido na lista. Confira os nomes e tente de novo."); 2 participantes sem restrição → `Sucesso` (A→B, B→A) — o mínimo de 3 é regra do domínio de grupo (TASK-012), nunca do `Sorteador`; restrição com id desconhecido, `quem == naoPodeTirar` ou duplicada → ignorada, sem impedir uma atribuição válida. Nomes não influenciam o sorteio; id é qualquer string.
2. **Canonização e determinismo** (ADR-5 passos 2–4): participantes ordenados por id e restrições num conjunto antes de qualquer sorteio, de modo que o resultado dependa só de {ids, restrições, seed} — nunca da ordem das listas; RNG = `kotlin.random.Random(seed)` com Fisher–Yates próprio (nunca `shuffled`).
3. **Fase A — rejeição uniforme** (ADR-5): até 200 permutações; a primeira atribuição válida (bijeção sem auto-tirada e sem restrito) é devolvida. **Fase B — emparelhamento exato** (ADR-5): emparelhamento bipartido de Kuhn, com ordem de doadores e de listas embaralhada pelo mesmo RNG; perfeito → `Sucesso`; senão `Falha` com a testemunha de Hall (conjunto S de doadores cujos permitidos N(S) são menos que eles). Diagnóstico rápido antes: alguém sem opção, ou alguém que ninguém pode tirar, → `Falha` nomeando-o.
4. **Motivos** (`DESIGN.md → Falha.motivo`): os cinco textos exatos da tabela, com `{X}`, `{S}` e `{N(S)}` preenchidos; listas de nomes "Ana" · "Ana e Beto" · "Ana, Beto e Carla" · 4+ "Ana, Beto, Carla e mais 2 pessoas"; em N(S) a conjunção é "ou". Decisão do tech-lead (a spec não fixa): quando há mais de um candidato a `{X}`, `{S}` ou `{N(S)}`, a lista sai ordenada pelo nome A→Z sem diferenciar caixa (desempate por id), para o texto não depender da ordem da lista nem do RNG.
5. **`SorteadorProvider.criar()`** devolve uma instância nova de `SorteadorPorBusca` (sem estado compartilhado; seguro para chamar de qualquer thread).
6. **Testes** (ADR-11, propriedade feita à mão, sem biblioteca, laços sobre seeds fixas): oráculo força-bruta para n ≤ 7 com restrições variadas (`Sucesso` ⇔ existe permutação válida; quando `Falha`, nenhuma permutação válida existe); validade do `Sucesso` (bijeção, ninguém tira a si, ninguém tira um restrito); mesmo seed e mesma entrada = mesmo resultado; mesma entrada com participantes e restrições embaralhados = mesmo resultado; distribuição para n = 4 sem restrição (os 9 desarranjos × 9 000 seeds, cada contagem em [800, 1 200]); n = 30 denso e n = 50, cada um ≤ 50 ms por chamada (média de várias, sem flakiness: orçamento folgado no assert, medida exata no Report); uma `Falha` por caso da tabela de motivos, com texto exato.

## Constraints
- Stack: Kotlin puro em `app/src/main/java/com/cdi/amigooculto/domain/` (ADR-1); sem `android`/`androidx`, sem `data`/`presentation`, sem estado global, sem `Random.Default`/`System.currentTimeMillis`. `SorteadorPorBusca` é `internal`.
- Layer placement: tudo em `domain/` (o contrato fixo). Nenhum tipo novo público.
- Fora do escopo: regras de grupo (mínimo de 3, nome único, lista travada) — TASK-012; qualquer tela; viabilidade de restrições (TASK-012 chama este `Sorteador`); mexer em `Sorteador.kt` além do corpo de `criar()`.
- `<REPO>/docs/` and `<REPO>/.factory/` are read-only for this task; a needed change there is `BLOCKED`, not an edit. `libs.versions.toml`, `build.gradle.kts` e os lockfiles também não mudam: dependência faltando = `BLOCKED` com o nome dela.
- Dados de teste só com nomes fictícios (Ana, Beto, Carla, Davi…).

## Acceptance Criteria
- [ ] `.\gradlew.bat assembleDebug` passa.
- [ ] `.\gradlew.bat lint detekt` → 0 achados (supressão, se houver, cita TASK-009).
- [ ] `.\gradlew.bat testDebugUnitTest` passa, com todos os testes do requisito 6 e o `ArquiteturaTest` verde.
- [ ] `git diff` de `domain/Sorteador.kt` mostra só o corpo de `criar()` mudando (assinaturas, nomes e pacote intactos).
- [ ] Os cinco textos de `Falha.motivo` são iguais aos da tabela de `DESIGN.md → Falha.motivo`, cada um provado por um teste com nomes fictícios.
- [ ] Oráculo n ≤ 7: `Sucesso` ⇔ existe atribuição válida, em todas as combinações testadas; distribuição n = 4 dentro de [800, 1 200] para os 9 desarranjos.
- [ ] Domínio puro: `domain/` sem import de `android`/`androidx` (`ArquiteturaTest`).
- [ ] Affected e2e: nenhum (domínio puro; nenhuma tela nem fluxo muda). e2e: at most +0 tests.

## Report — developer, 2026-11-27 10:13–10:32

STATUS: DONE
SUMMARY: `SorteadorProvider.criar()` agora devolve um `SorteadorPorBusca` novo: valida (ADR-6), canoniza por id, tenta até 200 permutações (fase A, uniforme) e cai no emparelhamento exato de Kuhn (fase B); quando não há atribuição, o motivo vem da testemunha de Hall e nomeia quem travou. A testemunha é canônica (mesmo texto para qualquer seed e ordem de lista) e mostra só a menor componente travada. A hipótese O1 está provada por oráculo força-bruta (n ≤ 7), oráculo por máscara (n 8–12), distribuição n = 4 e desempenho n = 30/50 (≤ 0,4 ms por chamada). Branch `feature/TASK-009-sorteador-por-busca`, worktree `.worktrees/TASK-009`, 3 commits (`af1ddbd`, `11e697f`, `71eb922`).
CHANGES:
- app/src/main/java/com/cdi/amigooculto/domain/SorteadorPorBusca.kt — novo, `internal`: `SorteadorPorBusca` (validação, canonização, tradução do resultado em `Sucesso`/`Falha`), `ResultadoDaBusca` (selada, sobre índices) e `BuscaDeAtribuicao` (fase A, fase B com Kuhn, testemunha de Hall com união-busca); `tentativasUniformes` (padrão 200) é parâmetro `internal` só para os testes isolarem a fase B
- app/src/main/java/com/cdi/amigooculto/domain/MotivosDoSorteio.kt — novo, `internal`: os cinco textos da tabela, `listaDeNomes` ("e"/"ou", "e mais N pessoas") e a ordem A→Z
- app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt — só o corpo de `criar()`: `SorteadorPorBusca()`; `git diff` = 1 linha trocada
- test: app/src/test/java/com/cdi/amigooculto/domain/SorteadorPorBuscaTest.kt — R1, R2, R3, R5 (16 casos: limites, restrição ignorada, fases A e B, `criar()`, threads)
- test: app/src/test/java/com/cdi/amigooculto/domain/SorteadorMotivosTest.kt — R4 (18 casos: os cinco textos, listas 1/2/3/4/5+, "ou", ordem A→Z, componente menor)
- test: app/src/test/java/com/cdi/amigooculto/domain/SorteadorPropriedadesTest.kt — R6 (11 propriedades: oráculo, validade, determinismo, ordem, distribuição, testemunha de Hall)
- test: app/src/test/java/com/cdi/amigooculto/domain/SorteadorDesempenhoTest.kt — R6 (7 casos n = 30 e n = 50)
- test: app/src/test/java/com/cdi/amigooculto/domain/DadosDeSorteio.kt — apoio dos testes (`pessoas`, `naoPodeTirar`, `assertSucessoValido`, `circulante`)
- Nenhum teste existente afirmava o comportamento antigo (`criar()` era `TODO`); nenhum foi alterado.
VALIDATION:
- `.\gradlew.bat assembleDebug` → PASS
- `.\gradlew.bat lint detekt` → PASS (0 achados novos; lint: "no new issues" com a 1 entrada antiga do baseline `MissingApplicationIcon`; detekt: main e testes, sem supressão nova)
- `.\gradlew.bat testDebugUnitTest` → PASS (156 testes, 0 falhas, 0 pulados; 52 novos nesta task; `ArquiteturaTest` 2/2 verde, domínio sem `android`/`androidx`)
- Oráculo n ≤ 7 (1 440 instâncias × 3 seeds × {padrão, só fase B}; 6 densidades de restrição) → PASS: `Sucesso` ⇔ existe permutação válida, todo `Sucesso` é bijeção sem auto-tirada e sem restrito; ≥ 300 instâncias com e ≥ 300 sem solução (não é vazio). Oráculo por máscara n = 8–12 (500 instâncias) → PASS
- Distribuição n = 4 sem restrição, 9 desarranjos × 9 000 seeds → PASS: contagens `[938, 968, 990, 994, 995, 1008, 1027, 1032, 1048]` (limite [800, 1 200]). Extra: com 1 restrição, 6 atribuições `[1423, 1468, 1517, 1522, 1533, 1537]` (limite [1 300, 1 700])
- Desempenho (média de 100 chamadas após 30 de aquecimento; assert ≤ 50 ms): n = 30 denso 4 opções/pessoa (fase B) 0,13 ms · n = 30 travado (Falha) 0,12 ms · n = 30 aleatório 85 % restrito 0,12 ms · n = 50 sem restrição 0,17 ms · n = 50 denso 3 opções/pessoa (fase B) 0,34 ms · n = 50 travado (Falha) 0,35 ms · n = 50 aleatório 90 % restrito 0,26 ms (JVM do Gradle no Windows; faixa de 0,07 a 0,37 ms nas 3 execuções)
- Prova de que o oráculo pega defeito: com `acharPar` sem recursão (emparelhamento guloso) 6 de 11 propriedades falharam; código revertido (`git checkout`)
- Cinco textos de `Falha.motivo` iguais aos da tabela de `DESIGN.md`, cada um por teste com nomes fictícios (`SorteadorMotivosTest`: `alguem_sem_opcao`, `ninguem_pode_tirar_alguem`, `grupo_travado_exemplo_da_spec`, `menos_de_duas_pessoas`, `ids_repetidos`) → PASS
- `git diff caminho-b -- domain/Sorteador.kt` → só o corpo de `criar()` mudou → PASS
- Affected e2e: nenhum (domínio puro) → NOT RUN, por escolha da task (e2e: +0 testes)
ISSUES: none. Interpretações onde a spec/ADR deixa margem (ver abaixo, nenhuma exige decisão do CEO):
- `{X}` é uma pessoa só: a tabela diz "{X} não tem" e "ninguém pode tirar {X}"; com vários candidatos entra o primeiro por nome A→Z (sem caixa, desempate por id). `{S}` e `{N(S)}` são listas ordenadas do mesmo jeito.
- A ordem A→Z também ignora acento ("Álvaro" fica antes de "Beto", não depois de "Zé"): chave = NFD sem marcas, minúscula, via `java.text.Normalizer` (JDK puro, sem locale). Um nome só difere de outro por acento/caixa → desempate por id.
- Em N(S) com 4+ nomes o "e mais N pessoas" vira "ou mais N pessoas" ("só podem tirar Gabi, Helena, Iara ou mais 1 pessoa"): a spec fixa "ou" para N(S) e dá "e mais 2 pessoas" só para S. "mais 1 pessoa" no singular.
- Testemunha de Hall escolhida para o texto ser canônico: `D` = doadores alcançáveis por caminho alternante a partir de quem ficou sem par é o mesmo para qualquer emparelhamento máximo (Gallai–Edmonds), então o motivo não depende do RNG nem da ordem; dentro de `D` devolve a menor componente conexa (empate: menor índice por id). Testado: mesmo texto para 5 seeds × embaralhamentos × fase padrão e só fase B (≥ 100 falhas), e `N(S)` = exatamente o que S pode tirar com `|N(S)| < |S|`.
- Ordem das verificações da entrada: menos de 2 pessoas → ids repetidos → restrições; no diagnóstico rápido, "sem opção" antes de "ninguém pode tirar".
FOLLOW-UP:
- TASK-012: `ResultadoSorteio.Sucesso` é `data class` do contrato fixo e seu `toString()` imprime os pares; a regra de sigilo do PROJECT (toString redigido, nunca em log) tem de ser cumprida por quem guarda/repassa o resultado (nunca logar nem concatenar um `ResultadoSorteio`); `SorteadorPorBusca` não loga nada.
- O orçamento `ORCAMENTO_MS = 50` do `SorteadorDesempenhoTest` é a média de 100 chamadas; a medida real é ~100× menor, então não é flaky; se um dia o CI ficar muito lento, o valor é a única coisa a mexer.

## Review — reviewer, 2026-11-27 10:45–10:46

VERDICT: APPROVE
CRITERIA:
- [x] assembleDebug passa — MET (BUILD SUCCESSFUL no worktree)
- [x] lint detekt 0 achados — MET (lint e detekt/detektMain SUCCESSFUL; nenhuma supressão nova no domain)
- [x] testDebugUnitTest com os testes do R6 e ArquiteturaTest verde — MET (cleanTest + test: Desempenho 7, Motivos 18, PorBusca 16, Propriedades 11, ArquiteturaTest 2, todos 0 falhas/0 pulados)
- [x] diff de Sorteador.kt só no corpo de criar() — MET (1 linha: TODO -> SorteadorPorBusca())
- [x] cinco textos de Falha.motivo iguais à tabela do DESIGN.md — MET (comparados linha a linha com DESIGN.md:487-491; cada um com teste de texto exato, nomes fictícios)
- [x] oráculo n<=7 (Sucesso <=> existe permutação válida) e distribuição n=4 em [800,1200] — MET (oráculo força-bruta + máscara n 8-12, ambos com piso de casos com/sem solução; distribuição no relatório [938..1048], teste passa)
- [x] domínio puro — MET (ArquiteturaTest verde; só kotlin.random e java.text.Normalizer, sem android/androidx)
- [x] Affected e2e nenhum, +0 testes — MET (diff só em domain/ e src/test)
- design acceptance checks — n/a (ui: false) · security acceptance checks — n/a (security: false)
FINDINGS:
- MINOR: MotivosDoSorteio.listaDeNomes usa "ou mais N pessoas" em N(S) com 4+ nomes; a spec só dá o exemplo "e mais 2 pessoas" para S, então a interpretação é razoável e está documentada no Report. Sem ação.
- Conferido: Kotlin puro e internal, sem Random.Default/currentTimeMillis/shuffled; canonização por id; Fisher-Yates próprio; nenhuma mudança em docs/ ou .factory/ pelo developer (a modificação de PROJECT.md e os TASK-0xx não rastreados são do tech-lead, anteriores à task); sem toString/log com pares em SorteadorPorBusca.
VERIFIED: ./gradlew.bat assembleDebug lint detekt testDebugUnitTest e cleanTestDebugUnitTest testDebugUnitTest no worktree .worktrees/TASK-009 -> BUILD SUCCESSFUL; XMLs de resultado conferidos; leitura integral de SorteadorPorBusca.kt e MotivosDoSorteio.kt e dos oráculos de SorteadorPropriedadesTest.
REVIEWED: 71eb922
