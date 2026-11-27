# TASK-004 — Arquitetura do Amigo Oculto offline (ADR-1 a ADR-14)

Revisão 2026-11-27 (reabertura, D2 = B, D13 = A): ADR-13 (PIN para rever) e ADR-14 (portador do PIN, destino da vez, Rever) entram antes da W2; ADR-1..12 seguem válidos, salvo os pontos que ADR-13/14 nomeiam.

## DECISION NEEDED
Antes de qualquer código: pacotes/features no módulo único `:app`, persistência local e migração até W3, modelo de dados, algoritmo do `Sorteador` e suas entradas-limite, sigilo da revelação num aparelho compartilhado, navegação tipada, DI, tema a partir de tokens, testes (incl. harness e2e, hoje `—`) e análise estática. Fora de escopo: aparência, textos, gestos e tempos (design-system da TASK-002 e spec de telas da TASK-003 — este documento só cita).

## CONTEXT & FORCES
- 100% offline, sem permissão INTERNET, módulo único `:app`, AGP 9 com Kotlin embutido, minSdk 26 / target 37, JDK 17 (`PROJECT.md → ## Constraints`).
- Contrato fixo `domain/Sorteador.kt`: única fonte de pares; mesmo seed + mesma entrada = mesmo resultado; `Falha.motivo` em pt-BR.
- Sigilo (O2, RN5–RN7, S7, S11): nem o organizador vê pares; nenhuma rota (Voltar, recentes, reabrir, girar) mostra o nome de novo. O adversário é social (quem segura o celular), não root.
- W2 traz multi-grupo, troca, refazer sorteio; W3 traz PIN, dica de presente, duplicar. O esquema de W1 não pode exigir migração destrutiva.
- Dados pequenos: ≤ ~20 grupos × ≤ 50 participantes, sempre lidos como agregado inteiro.

## CURRENT STATE (evidence)
- `app/build.gradle.kts`: só Compose BOM, activity-compose, material3, core-ktx; `testImplementation(junit)`; sem androidTest, sem serialization, sem navigation; release com `optimization.enable = false` (sem R8).
- `gradle/libs.versions.toml`: AGP 9.3.3, Kotlin 2.4.20, plugin `kotlin-compose` apenas.
- `app/src/main/AndroidManifest.xml`: `allowBackup="true"` com `backup_rules.xml` e `data_extraction_rules.xml` vazios (amostras) — hoje o arquivo de pares iria para backup em nuvem e transferência entre aparelhos.
- `MainActivity.kt`: tela "Olá" com `MaterialTheme` padrão; `themes.xml` herda `Theme.Material.Light.NoActionBar`.
- `domain/Sorteador.kt`: `SorteadorProvider.criar() = TODO(...)`. `.factory/tokens.json` = `{}` e `design-system.md` vazio (TASK-002 em andamento).
- `docs/product/TASK-001.md`: S1–S27, blueprint da passagem (linha "Rever (W2)"), RN12–RN14, divisão por wave.
- `docs/security/TASK-005/THREAT-MODEL.md`: T3 (impostor da 1ª revelação), T21 (exigências do PIN), bloco F1. `docs/design/TASK-003/DESIGN.md`: sitemap com `ConfirmarIdentidade` + `Revelacao` separados, tabela de Voltar, telas 8, 9, 13 (spec do PIN em revisão paralela).

## OPTIONS
| Tema | Opção | Prós | Contras | Escolha |
|---|---|---|---|---|
| Persistência | A) Room (SQLite + KSP) | migrações e consultas maduras, transações | KSP + AGP 9 com Kotlin embutido é risco de build; modelo relacional para um agregado lido inteiro; mais código (DAO, entidades) | — |
| | B) DataStore (`datastore-core-okio`) + JSON kotlinx.serialization, um documento versionado | escrita atômica (temp + rename + fsync) e read-modify-write serializado = "persistir imediatamente" grátis; `Flow`; sem KSP; o plugin de serialization já é exigido pela navegação tipada; testável com `okio FakeFileSystem` | reescreve o arquivo inteiro (KB, irrelevante); migração manual por versão | **B** |
| | C) Arquivo + `AtomicFile` + org.json | zero dependência | org.json é stub em teste JVM; reinventa fila de escrita e Flow | — |
| Sorteio | A) embaralhar e tentar de novo | uniforme, simples | não prova impossibilidade; pode não achar solução existente | — |
| | B) backtracking com MRV | exato | exponencial no pior caso | — |
| | C) amostragem por rejeição (uniforme) + emparelhamento bipartido (Kuhn) como garantia | uniforme no caso comum, exato e polinomial sempre, testemunha de Hall para o motivo | dois caminhos para testar | **C** |
| Sigilo da tela | A) `FLAG_SECURE` no app inteiro | nada esquecido | bloqueia `screencap` do design-review, do QA e dos e2e; impede o usuário de capturar dados da troca | — |
| | B) `FLAG_SECURE` só enquanto o destino de revelação está composto + nome desenhado só depois de persistido | protege exatamente o segredo; o resto do app é inspecionável | cada nova tela secreta (PIN W3) precisa usar o mesmo invólucro | **B** |
| Pares em repouso | A) claro no armazenamento privado + backup desligado | simples, sem risco de chave perdida | root/`run-as` em build debug lê | **A** |
| | B) AES-GCM com chave no Android Keystore | protege contra cópia do arquivo | root também usa a chave pelo processo; invalidação do Keystore apaga grupos; não muda nada para o adversário real (sem root) | — |
| Navegação | A) Navigation Compose ≥ 2.8 rotas `@Serializable` | tipada, documentada, `popUpTo` explícito, `TestNavHostController` | back stack é do framework | **A** |
| | B) Navigation 3 (back stack próprio) | controle total da pilha | API mais nova, menos referência para os devs | — |
| DI | A) manual (composition root + módulo por feature) | ~20 classes, zero dependência, construtor puro | fiação escrita à mão | **A** |
| | B) Hilt / Koin | menos fiação | KSP/kapt (Hilt) ou service locator (Koin) contra a regra | — |
| Tema | A) mapeamento manual de tokens em Kotlin + teste de sincronia com `.factory/tokens.json` | tipado, sem plugin de build | dois lugares, guardados pelo teste | **A** |
| | B) geração de código Gradle a partir do JSON | fonte única | task customizada + configuration cache; custo alto para ~40 tokens | — |
| Hash do PIN | A) PBKDF2-HMAC-SHA256 600 000 it. + sal 16 B (JCA, API 26+) | sem dependência; exigência de T21; parâmetros por credencial | ~0,5–1,5 s por hash no aparelho | **A** |
| | B) Argon2id / scrypt (lib nativa) | mais caro em GPU | +APK nativo, supply chain; contra 10⁴ PINs o ganho é marginal | — |
| | C) HMAC com chave não exportável do Keystore | cópia do arquivo não permite força bruta | cópia do arquivo já está fora do modelo (D11); invalidação da chave apaga credenciais | — |
| Relógio do bloqueio | A) `elapsedRealtime` + `Settings.Global.BOOT_COUNT`; outro boot → bloqueio recomeça inteiro | relógio de parede não entra; reiniciar nunca encurta | quem reinicia espera de novo (a favor da regra) | **A** |
| | B) relógio de parede | trivial | mudar a hora zera (RN13 proíbe) | — |
| | C) só `elapsedRealtime` | simples | reboot volta o contador a 0 e libera | — |
| Portador do PIN | A) ViewModel do grafo aninhado `Confirmar`+`Revelacao` | mantém as duas rotas | `getBackStackEntry` em saída de animação quebra; dois donos do segredo | — |
| | B) destino único `Vez` com estados Confirmando → Raspadinha → Revelado | um ViewModel do 1º dígito ao nome; pop = limpeza; Voltar por estado | transição Confirmar → Revelação vira animação interna | **B** |
| | C) objeto em memória no `AppContainer` | trivial | estado global mutável, sobrevive à tela | — |

## DECISION
**ADR-1 Pacotes.** Raiz `app/src/main/java/com/cdi/amigooculto/`:
- `AmigoOcultoApplication.kt` (cria o container; `open` para o e2e), `MainActivity.kt` (só `setContent { AmigoOcultoTheme { AppNavHost(container) } }`), `di/AppContainer.kt` (**única** composition root), `navigation/AppNavHost.kt` (compõe `grupoGraph` + `revelacaoGraph` e liga os callbacks entre features). Zero telas, regras ou datasources aqui.
- `domain/` — pacote do contrato fixo: `Sorteador.kt` (só o corpo de `criar()` muda) + `SorteadorPorBusca.kt` (`internal`). Kotlin puro.
- `core/storage/` — `DocumentStore<T>` (interface: `dados: Flow<T>`, `suspend atualizar((T) -> T)`), `DataStoreDocumentStore<T>` (okio), `DocumentStoreEmMemoria<T>`; genérico, nenhum esquema de produto.
- `core/ui/` — `TelaSegura { }` (aplica/remove `FLAG_SECURE` na janela), `AoSairDoPrimeiroPlano(onStop)`. `core/designsystem/{theme,componentes}` — tema e componentes genéricos (inclusive `Raspadinha`, `Letreiro`, `CeuGradiente`, sem conhecer "amigo").
- `feature/grupo/{domain,data,presentation,navigation,di}` — dono do agregado Grupo (montagem, sorteio, W2 restrições/troca/lista/refazer).
- `feature/revelacao/{domain,presentation,navigation,di}` — passagem, confirmação, revelação, fim. Sem `data`: o domínio usa o contrato `GrupoRepository` de `feature/grupo/domain` (contrato público, nunca `grupo.data`/`grupo.presentation`).
- API pública de cada feature: `navigation/*Rotas.kt` + `*Graph.kt` e `di/*Module.kt`; o resto é `internal`.

**ADR-2 Sem backend.** Não existe `docs/contracts/`; nenhuma task cria cliente HTTP.

**ADR-3 Persistência.** Um arquivo `files/datastore/amigo-oculto.json` via `DataStore` + `OkioStorage`, uma instância por processo (criada no `AppContainer`). Documento v1 já multi-grupo: `{versao:1, grupos:[{id, nome, criadoEm, atualizadoEm, participantes:[{id,nome}], restricoes:[{quem,naoPodeTirar}], troca:{data?:"yyyy-MM-dd", local?, valorCentavos?}?, sorteio:{seed, pares:{idQuemTira:idTirado}, revelados:[id], realizadoEm}?}]}`. Json: `ignoreUnknownKeys`, `explicitNulls=false`, `encodeDefaults=true`. Migração: campo novo = opcional com default (sem bump); mudança de forma = `versao+1` + função `migrarDeVn(JsonObject)` encadeada antes de decodificar; cada versão publicada tem fixture imutável em `app/src/test/resources/documento/v<n>.json` que precisa decodificar na versão atual. W1 limita a UI a um grupo (S10 apaga); W2 multi-grupo, troca e refazer **não migram**. Arquivo corrompido: `ReplaceFileCorruptionHandler` → documento vazio (tela inicial sem grupo; nenhuma mensagem promete recuperação). Orçamento: documento ≤ 256 KB; APK release ≤ 12 MB com fontes.

**ADR-4 Modelo e fronteira do segredo.** Em `feature/grupo/domain`: `Grupo` (modelo de leitura: id, nome, `participantes: List<Participante>`, `restricoes: List<Restricao>` — tipos do contrato —, `troca: Troca?`, `situacao: Montando | Sorteado(revelados: Set<String>) | Concluido`, `atualizadoEm`) **sem pares e sem seed**. `GrupoCompleto` = dados do grupo + `SorteioSelado?` (seed, pares, revelados; `toString()` redigido) existe só dentro de uma alteração. `GrupoRepository`: `observarGrupos(): Flow<List<Grupo>>`, `observar(id): Flow<Grupo?>`, `criar(GrupoCompleto)`, `alterar(id, (GrupoCompleto) -> Alteracao<R>): ResultadoGrupo<R>` (atômico, dentro de `updateData`), `excluir(id)`. `Alteracao` = `Aplicar(novo, retorno)` | `Recusar(ErroGrupo)`. Todas as regras são funções puras sobre `GrupoCompleto` (RN3 mínimo 3 para sortear, RN4 nome trim/único sem caixa, bloqueio de edição após sorteio, RN5 `SorteioSelado.revelar(id)` só uma vez, RN9 seed via porta, RN10 refazer zera). Portas: `Relogio`, `GeradorDeId` (UUID), `GeradorDeSeed` (`SecureRandom`) — implementações em `feature/grupo/data`. `SortearGrupo` chama o `Sorteador` injetado dentro da alteração. O único dado secreto que chega à apresentação é `AmigoRevelado(nome)`, devolvido por `RevelarAmigo` (`feature/revelacao/domain`). Erros: `ErroGrupo` selado (NomeVazio, NomeRepetido, GrupoJaSorteado, ParticipantesInsuficientes, SorteioImpossivel(motivo), NaoEncontrado, JaRevelado, FalhaAoSalvar); `IOException`/`SerializationException` viram `FalhaAoSalvar` só no `DocumentStore`.

**ADR-5 Algoritmo do Sorteador** (`SorteadorPorBusca`, sem estado; `criar()` devolve uma instância nova). 1) Validar (ADR-6). 2) Canonizar: participantes ordenados por id, restrições num conjunto → o resultado depende só de {ids, restrições, seed}, não da ordem da lista. 3) `permitidos[i] = todos − i − restritos`. Diagnóstico rápido: alguém sem opção → Falha nomeando-o; alguém que ninguém pode tirar → Falha nomeando-o. 4) RNG = `kotlin.random.Random(seed)`, Fisher–Yates próprio (não `shuffled`). Fase A: até 200 permutações; a primeira válida é devolvida (uniforme entre as atribuições válidas). Fase B: emparelhamento bipartido de Kuhn com ordem de doadores e de listas embaralhada pelo mesmo RNG; perfeito → Sucesso; senão Falha com a testemunha de Hall (conjunto de doadores cujos permitidos são menos que eles), nomeando-os. Correto e completo por Hall; O(n·E) ≈ 125 k passos para n=50 denso; orçamento ≤ 50 ms. Os **casos** de falha são deste ADR; o **texto** de cada `motivo` (com `nome` do participante) vem da spec/voz da TASK-003; até ela existir, texto provisório marcado `TASK-00N` no teste.

**ADR-6 Entradas do Sorteador.** 0 participantes → Falha; 1 → Falha; **2 sem restrição → Sucesso** (A→B, B→A; o mínimo de 3 é RN3, regra do `feature/grupo/domain`, nunca do Sorteador); ids repetidos → Falha (um `Map` não representa a atribuição); restrição com id desconhecido, `quem == naoPodeTirar` ou duplicada → ignorada (não impede atribuição válida). Nomes não influenciam o sorteio; id é qualquer string.

**ADR-7 Sigilo e ciclo de vida da revelação.**
- O nome só entra na memória **depois** de persistido: no primeiro toque na raspadinha a tela chama `RevelarAmigo` (marca revelado e grava; JaRevelado → volta à passagem); até a resposta a camada fica 100% opaca. Logo, falha de gravação nunca mostra o nome e espiar parcialmente deixa rastro ("já revelado"). Ver CEO-DECISION no Report da TASK-004 (RN6: "visível" = primeiro toque).
- O destino de revelação fica dentro de `TelaSegura` (`FLAG_SECURE`: sem captura, gravação, espelhamento nem miniatura em recentes). `AoSairDoPrimeiroPlano` (ON_STOP: Home, recentes, tela apagada) esconde o nome e volta à passagem. Rotação: o nome fica só no `ViewModel` (sobrevive à rotação na mesma tela). Processo morto: nada a restaurar — o nome nunca vai a `SavedStateHandle`, `rememberSaveable`, argumento de rota, log, notificação, clipboard ou intent; o destino restaurado vê "revelado" e sai.
- "Esconder" e Voltar fazem `popUpTo(Passagem)` removendo confirmação e revelação da pilha.
- Antes do primeiro toque o nome não existe na árvore de semântica (TalkBack não pode lê-lo); a alternativa acessível de revelar é do design-system (TASK-002).
- Manifesto: `allowBackup="false"`; `data_extraction_rules.xml` exclui todos os domínios em `cloud-backup` e `device-transfer`; `backup_rules.xml` exclui todos; `<uses-permission android:name="android.permission.INTERNET" tools:node="remove"/>`.
- Pares e seed em claro no armazenamento privado (Option A): o adversário sem root não lê; quem tem root/`run-as` (build debug) já está fora do modelo. A tela nunca promete "rever depois" em W1 (S19 é W2 desde a revisão: ADR-13/14).

**ADR-8 Navegação.** *(Rotas da revelação substituídas por ADR-14: `ConfirmarIdentidade` + `Revelacao` → `Vez`; + `Rever`.)* Navigation Compose com rotas `@Serializable` (só ids como argumento). grupo: `Inicio` (sem UI: `ObterEtapaAtual` decide e chama callback), `NovoGrupo`, `Participantes(grupoId)`; W2 `ListaGrupos`, `Restricoes(grupoId)`, `Troca(grupoId)`. revelacao: `Passagem(grupoId)`, `ConfirmarIdentidade(grupoId, participanteId)`, `Revelacao(grupoId, participanteId)`, `Fim(grupoId)`. Features não importam rotas uma da outra: expõem `NavGraphBuilder.grupoGraph(navController, onSorteado = …, …)` e o `AppNavHost` traduz callback → rota. Quais telas existem e o que o Voltar mostra fora da revelação: spec da TASK-003.

**ADR-9 DI manual.** `AppContainer(context)` cria `DocumentStore`, `Sorteador = SorteadorProvider.criar()`, `GrupoModule`, `RevelacaoModule(grupoModule.repositorio)`. Cada `*Module` monta use cases e expõe `ViewModelProvider.Factory` (`viewModelFactory { initializer { … } }`). Sem Hilt/Koin, sem singletons estáticos.

**ADR-10 Tema.** `core/designsystem/theme/`: `AmigoOcultoTheme(escuro)` com `ColorScheme` claro/escuro, tipografia (fontes OFL em `res/font/`, nunca fontes baixáveis), formas e `AmigoTokens` (brilho, gradientes, espaçamento, movimento) via `CompositionLocal`. Mapeamento manual de `.factory/tokens.json`; `TokensSincronizadosTest` lê o JSON (caminho por system property do Gradle) e compara cada hex. `themes.xml`/fundo da janela seguem o token de fundo (sem flash branco).

**ADR-11 Testes.** `test` (JUnit4, rápido): domínio puro — Sorteador por propriedade feita à mão (laços sobre seeds fixas, sem lib): oráculo força-bruta n ≤ 7 (Sucesso ⇔ existe permutação válida), validade (bijeção, sem auto, sem restrito), determinismo e independência de ordem, distribuição n=4 (9 desarranjos × 9 000 seeds, cada contagem em [800, 1200]), n=30 denso e n=50; use cases com `GrupoRepository` falso; data — `DataStoreDocumentStore` com `okio FakeFileSystem` (sucesso, corrupção, falha de escrita), fixtures `v<n>.json`, mapeador ida-e-volta, "modelo de leitura não tem pares", `alterar` concorrente; apresentação — ViewModels com `kotlinx-coroutines-test`, telas com Robolectric + `compose-ui-test` (nome ausente da semântica antes de revelar, ON_STOP esconde), screenshots claro/escuro com Roborazzi; `ArquiteturaTest` (varre imports de `src/main/java`: domínio sem `android`/`androidx`/`data`/`presentation`; `core` sem `feature`; feature A sem `feature.B.data|presentation`; `presentation` sem `GrupoCompleto`/`SorteioSelado`; sem `android.util.Log`/`println` no main). `e2e` = `androidTest` instrumentado, Compose UI test em `MainActivity`, AVD `Pixel_3a_API_34_extension_level_7_x86_64`, `.\gradlew.bat connectedDebugAndroidTest` (um teste: `-Pandroid.testInstrumentationRunnerArguments.class=…`); hermético: `AmigoOcultoTestRunner` sobe `AmigoOcultoTestApplication`, cujo container usa `DocumentStoreEmMemoria` limpo por regra JUnit antes de cada teste. Um fluxo por feature: `GrupoFluxoTest` (criar → 3+ participantes → sortear → passagem) e `RevelacaoFluxoTest` (saída W1: todos revelam, Voltar/recreate nunca mostram o nome, `FLAG_SECURE` ativo na revelação, N de M, fim). Sem sleeps: `waitUntil`.

**ADR-12 Análise estática.** Android Lint com `warningsAsErrors` + `abortOnError`; detekt (+ regras de formatação) em `config/detekt/detekt.yml`, `maxIssues: 0`, ligado ao `check`; `ForbiddenMethodCall`/`ForbiddenImport` para `android.util.Log` e `println` em `main`; checagem Gradle `verificarSemInternet` no manifesto mesclado ligada ao `check`. Supressão carrega o id da task. Se a versão do detekt não rodar com Kotlin 2.4, o `ArquiteturaTest` cobre as regras de sigilo e a devops registra o bloqueio.

**ADR-13 PIN para rever** (D2 = B, W2; estende ADR-4 e ADR-3). O PIN **não protege a 1ª revelação** (nasce nela, T3): protege só o rever.
- Tipos em `feature/grupo/domain` (o agregado é do grupo): `CredencialPin(hash, sal, iteracoes)`, `TentativasPin(erros, ultimoErro: MarcaMonotonica?)`, `MarcaMonotonica(boot: Int, ms: Long)`; `toString` redigido, `equals` por conteúdo. `SorteioSelado` ganha `credenciais: Map<id, CredencialPin>` e `tentativas: Map<id, TentativasPin>`: por viverem dentro do sorteio, refazer (sorteio volta a nulo, D8 = A) e excluir apagam tudo (RN10/RN11) sem código extra. Modelo de leitura: `Sorteado(revelados, comPin: Set<String>)` e `Concluido(comPin)` — quem tem PIN é público (RN14); hash, sal e tentativas nunca saem de `alterar`.
- Selagem (RN12): `SorteioSelado.revelar(id, credencial: CredencialPin?)` grava revelado + credencial no mesmo `Aplicar`; já revelado → `JaRevelado` (não há "definir PIN depois").
- `feature/revelacao/domain`: `Pin` (value class, exatamente 4 dígitos ASCII, `Pin.de(texto): Pin?`, `toString` redigido); portas `HasherDePin { suspend criar(pin): CredencialPin; suspend confere(pin, credencial): Boolean }` e `RelogioMonotonico { agora(): MarcaMonotonica }`. Casos de uso: `PrepararPin(pin): CredencialPin` (hash fora do lock do DataStore); `RevelarAmigo(grupoId, participanteId, credencial: CredencialPin? = null)` — W1 sempre nulo; `ConsultarRever(grupoId, participanteId) → Livre(restantes) | Bloqueado(ate) | SemPin`; `ReverAmigo(grupoId, participanteId, pin) → Revisto(AmigoRevelado) | PinIncorreto(restantes) | Bloqueado(ate) | SemPin` (+ `NaoEncontrado`, `FalhaAoSalvar`). Diferença deliberada da nota de reabertura: `RevelarAmigo` recebe a credencial já derivada, não o `Pin`, para o hash correr enquanto a pessoa lê a raspadinha e o PIN em claro morrer antes do 1º toque.
- Rever com contagem pessimista: (1) `alterar`: bloqueado → `Bloqueado`; senão `erros+1`, `ultimoErro = agora`, devolve a credencial ao caso de uso; (2) `confere` fora do lock; (3) acerto → `alterar` zera `erros` e só então devolve `Revisto` (persistir antes de mostrar, como ADR-7); erro → nada a gravar, `PinIncorreto` ou `Bloqueado`. Matar o app durante o hash conta como erro. Rever não toca `revelados`, N de M nem `atualizadoEm`.
- Bloqueio (RN13), função pura `PoliticaDeBloqueio` em `feature/grupo/domain`: bloqueado ⇔ `erros ≥ 3 ∧ erros % 3 = 0 ∧ agora < ultimoErro + 30 s × 2^(min(erros/3, 11) − 1)` (teto ≈ 8,5 h só contra overflow/bloqueio eterno); `restantes = 3 − erros % 3`. `RelogioMonotonico` = `SystemClock.elapsedRealtime()` + `Settings.Global.BOOT_COUNT` (sem permissão); marca de outro boot (ou boot ilegível) com contagem bloqueante → o bloqueio recomeça inteiro em `agora`, regravado por `ConsultarRever`/`ReverAmigo` dentro de `alterar` (DataStore não regrava documento igual). Relógio de parede não entra.
- Hash: `feature/revelacao/data/HasherDePinPbkdf2` (`internal`): `SecretKeyFactory("PBKDF2WithHmacSHA256")`, 600 000 iterações, sal 16 B de `SecureRandom` injetado, saída 32 B, `MessageDigest.isEqual`, `PBEKeySpec.clearPassword()`, `CoroutineDispatcher` injetado. `RelogioMonotonicoAndroid` no mesmo pacote. `RevelacaoModule` passa a receber `Context` só para o relógio. Orçamento: hash ≤ 1,5 s no AVD API 34; se o provedor do aparelho for mais lento, laço PBKDF2 próprio sobre `Mac("HmacSHA256")` (mesmo resultado, provado pelo vetor da RFC 7914 §11) — nunca menos iterações.
- Documento (ADR-3, aditivo, sem nova versão): `sorteio.pins?: {id: {alg: "pbkdf2-sha256", it, sal, hash}}` (Base64) e `sorteio.tentativas?: {id: {erros, boot?, ms?}}`; ~150 B por pessoa (20 grupos × 50 cabem nos 256 KB). `it` gravado por credencial: subir parâmetros depois não migra. Fixture nova `documento/v1-com-pin.json`; `v1.json` fica imutável.

**ADR-14 Portador do PIN, destino da vez e Rever** (substitui as rotas da revelação do ADR-8; estende ADR-7).
- Rotas de `revelacao`: `Passagem(grupoId)`, `Vez(grupoId, participanteId)` (substitui `ConfirmarIdentidade` + `Revelacao`), `Rever(grupoId, participanteId)` [W2], `Fim(grupoId)`; só ids. `Rever` é interna à feature (Passagem → Rever), sem tocar `AppNavHost`.
- `Vez`: um ViewModel, estados `Confirmando` → `Raspadinha` → `Gravando` → `Revelado` (+ `FalhaAoGravar`); telas 8 e 9 da spec são estados, não destinos; a tabela de Voltar da spec vale por estado (`BackHandler` só depois do 1º toque). O PIN mora só nesse ViewModel (`TextFieldState()` criado no VM, sem Saver) do 1º dígito até `PrepararPin` terminar; o `Deferred<CredencialPin>` é aguardado no 1º toque e entregue a `RevelarAmigo`.
- `Rever`: destino único, estados `DigitandoPin` → `Verificando` → `Revisto` | `Bloqueado(ate)`; contagem regressiva no VM com `RelogioMonotonico` + `delay` (virtual nos testes). Só alcançável para ids em `comPin`; sempre abre em `DigitandoPin` com campo vazio.
- Ciclo de vida (RN7, RN14): Esconder, Voltar, ON_STOP (exceto `isChangingConfigurations`) e `onCleared` limpam PIN, credencial pendente e nome; os três primeiros fazem `popBackStack(Passagem)`. Rotação: VM. Processo morto: nada restaurável; destino restaurado sem estado em memória volta à Passagem.
- `TelaSegura` envolve `Vez` desde o estado que mostra o campo de PIN (W2) e o destino `Rever` inteiro.
- Proibido em `feature/revelacao/presentation/**`: `rememberSaveable`, `SavedStateHandle`, `rememberTextFieldState` (salva o texto no Bundle), `TextFieldState.Saver` — guardado por `SigiloDaRevelacaoTest` (arquivo novo ao lado do `ArquiteturaTest`, sem colidir com ele).
- Atributos do campo (teclado numérico de senha, sem sugestão nem autofill, anúncio como senha), textos e tempos: spec TASK-003 e THREAT-MODEL T21 — esta nota não os define.

## CONSEQUENCES
- Todo uso de pares passa por `GrupoRepository.alterar` + uma função de domínio; nenhuma leitura de tela consegue listá-los (garantido por tipo e pelo `ArquiteturaTest`).
- W2/W3 acrescentam campos opcionais ao documento sem migração; o PIN (ADR-13) também, já na W2.
- Testes do PIN (ADR-11): domínio com `HasherDePin` falso e `RelogioMonotonico` falso — tabela de `PoliticaDeBloqueio` (2, 3, 5, 6, 9 erros; expirado; outro boot), `revelar_sela_credencial_na_mesma_gravacao`, `sem_primeiro_toque_nenhum_pin`, `rever_conta_antes_de_conferir`, `rever_nao_muda_revelados`, `refazer_e_excluir_apagam_pins`, `bloqueio_nao_depende_do_relogio_de_parede`; data — vetor RFC 7914 com `it = 1`, padrão 600 000/16 B afirmado, ida-e-volta `v1-com-pin.json`, `v1.json` ainda decodifica; e2e — `PinFluxoTest` (criar PIN → revelar → rever certo; 3 erros → bloqueado, com `RelogioMonotonico` falso no `AmigoOcultoTestApplication`, sem esperar 30 s) e uma medição do hash no AVD (≤ 1,5 s).
- Para a W1 isso custa só ganchos (FOLLOW-UP do Report): tipos e campos vazios em TASK-012, destino `Vez` e `RevelarAmigo(…, credencial = null)` em TASK-014.
- Desligar backup: trocar de celular ou reinstalar perde os grupos — coerente com "tudo só no aparelho".

## ROLLOUT
W0 devops (dependências, lint, detekt, harness) → W1 esqueleto + Sorteador → features. Dependências entram só pela W0 para nenhuma task de feature tocar `libs.versions.toml`/`build.gradle.kts`.

## RISKS & MITIGATIONS
| Risco | Mitigação |
|---|---|
| Plugin `kotlin.plugin.serialization`, detekt ou Roborazzi incompatível com AGP 9 / Kotlin 2.4.20 | W0 prova cada um com `check` verde; fallback registrado (serialization é obrigatório; detekt → `ArquiteturaTest`; Roborazzi → screenshots adiados como follow-up) |
| Robolectric sem SDK 37 | `@Config(sdk = [<maior suportado>])` no `robolectric.properties`, fixado na W0 |
| Primeiro toque persiste e o app morre antes de a pessoa ler | janela de ms; W2 "refazer" e PIN (ADR-13) cobrem |
| PBKDF2 lento no aparelho (provedor Java) | hash começa ao sair da confirmação; medição no AVD; fallback `Mac` nativo, nunca menos iterações |
| PIN parar no Bundle por `rememberTextFieldState`/`rememberSaveable` | `SigiloDaRevelacaoTest`; `TextFieldState` só no VM |
| Tentativas paralelas burlarem o contador | contagem pessimista dentro de `alterar` antes de conferir; UI desabilita durante `Verificando` |
| Esquecer `TelaSegura` numa tela secreta nova | e2e verifica `FLAG_SECURE`; checklist do revisor |

## PROPOSED TASK SPLIT
No Report da TASK-004 (FOLLOW-UP), com `ui`/`security`/tamanho e dependências; a revisão de 2026-11-27 (segundo Report) substitui o split de W2/W3 e acrescenta ganchos a TASK-012/014.

## OPEN QUESTIONS
- RN6 "visível" = primeiro toque — resolvida (D4 = B).
- PIN/rever — resolvida por ADR-13/14.
- Onde se chega ao Rever num grupo `Concluido` (a abertura leva a Meus grupos; S25 só cita "Já revelaram" da Passagem): o modelo já expõe `Concluido(comPin)`; a entrada é da spec TASK-003.
- PIN do organizador para refazer/apagar (S27, T14): ADR próprio antes da W3.
