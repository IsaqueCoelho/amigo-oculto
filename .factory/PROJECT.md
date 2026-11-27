# amigo — PROJECT

objective: (2026-11-26) "Quero um app Android de amigo oculto que funcione 100% offline, num celular só. O organizador cria um grupo (por exemplo, "Família 2026" ou "Firma"), coloca o nome dos participantes e, se quiser, quem não pode tirar quem (por exemplo, um casal não deve se tirar). O app faz o sorteio. Ninguém pode tirar a si mesmo. Depois o celular passa de mão em mão: cada pessoa vê só quem ela tirou, com uma revelação divertida, tipo raspadinha. Ninguém mais pode ficar sabendo, nem o organizador. O grupo pode ter também a data da troca, o local e um valor sugerido para o presente. Sem conta, sem internet, sem anúncio. Tudo fica só no aparelho. Direção de arte: clima de festa noturna numa cidade de praia dos anos 80. Pôr do sol neon: magenta, laranja-coral, turquesa e roxo profundo, gradientes de céu ao entardecer, brilho de letreiro. Tem que ser divertido, mas legível. Restrição técnica: o contrato Sorteador em domain/ já existe; implemente-o sem mudar assinatura, pacote nem nomes, e faça SorteadorProvider.criar() devolver a implementação."
product: App Android de amigo oculto (Kotlin, Jetpack Compose, Material 3), 100% offline — sem backend e sem permissão de internet.
users: o organizador de um amigo oculto (família, firma) e os participantes, que usam o mesmo celular passado de mão em mão.
repo_path: C:\Users\Isaque\Projects\amigo-b
design_approved: 2026-11-27 · tag: factory/approved-2026-11-27
waves_done: W0
push_after_wave: false

## Repos

| repo | stack | default_branch | runner | build | lint | test | e2e |
|------|-------|----------------|--------|-------|------|------|-----|
| . | android | caminho-b | local | `.\gradlew.bat assembleDebug` | `.\gradlew.bat lint detekt` | `.\gradlew.bat testDebugUnitTest` | `.\gradlew.bat connectedDebugAndroidTest` |

## Environment

| tool | found | version | status |
|------|-------|---------|--------|
| git | yes | 2.55.0.windows.5 | OK |
| gh | yes | logged in | OK (opcional) |
| JDK | yes | 17.0.8 | OK |
| Android SDK | yes | %LOCALAPPDATA%\Android\Sdk (platforms até android-37.0, build-tools 37.0.0) | OK — ANDROID_HOME via settings.local.json |
| adb | yes | 1.0.41 (37.0.0) | OK |
| AVD | yes | Pixel_3a_API_30, Pixel_3a_API_34_extension_level_7_x86_64 | OK |
| emulator accel | yes | WHPX | OK |

## Product
- Outcome: um grupo real termina o amigo oculto inteiro (criar, sortear, todos revelarem) num só celular, numa só rodada, sem papel e sem vazamento — 5+ pessoas em ≤ 10 min sem ajuda, 0 resultados vistos por quem não devia (demo "tentar trapacear").
- Job principal: "Quando reúno família ou colegas para um amigo oculto, quero sortear e distribuir quem tirou quem na hora, com um só celular, para todo mundo sair sabendo o seu sem que ninguém (nem eu) saiba dos outros."
- Oportunidades mantidas: O1 sorteio justo sem papel · O2 sigilo total no aparelho compartilhado · O3 revelação divertida (raspadinha) · O4 pares proibidos (casais) · O5 combinar a troca (data/local/valor) · O6 rever/revelar depois · O7 vários grupos, repetir todo ano. Podadas: histórico de pares entre anos, compartilhar resultado, contatos, contas, multi-aparelho, avatares.
- Assunções mais arriscadas (para `validates:`): O1 `Sorteador` acha solução sempre que existe e falha claro quando não (unit/property tests) · O2 nenhuma rota (Voltar, recentes, reabrir) mostra o nome de novo sem o PIN do próprio participante (demo W1) · O3 raspadinha entendida sem instrução em ≤ 5 s (protótipo) · O4 usuário pensa em par mútuo (protótipo W2) · O6 PIN opcional antes da raspadinha é criado pela maioria, em ≤ 15 s, sem matar o clima; rever em ≤ 30 s sem vazamento (protótipo + demo W2).
- Cupcake (W1): um grupo por vez; nome; participantes com validação; sortear via `Sorteador` (contrato completo, com restrições, testado); passagem "quem revela agora"; revelação única com raspadinha (conta no 1º toque); esconder sem volta; N de M revelaram; persistência local que retoma onde parou; começar outro grupo. Sem PIN visível ao usuário (copy "uma vez só" é verdadeira no W1). Histórias S1–S11.
- Cake (W2): restrições mútuas na UI + motivo de impossível; data/local/valor; grupos salvos (reabrir, excluir); refazer sorteio (zera revelações e PINs); ausente pendente; lista travada após sorteio; **PIN para rever, inteiro** (D2 = B): nasce na confirmação da revelação (opcional, 4 dígitos, selado com o "revelou" no 1º toque), rever a partir de "Já revelaram", bloqueio por tentativas. S12–S19, S25, S26. Exige o ADR de PIN durante a W1.
- Wedding cake (W3): duplicar grupo p/ próximo ano; restrição direcional; dica de presente; compartilhar detalhes da troca (texto, sem resultado); som/haptics/animação rica; PIN do organizador para refazer/apagar (T14). S20–S24, S27.
- Documento: `docs/product/TASK-001.md`.

## Domain
- Vocabulário: Grupo (um amigo oculto: nome + participantes + troca) · Organizador (quem cria; pode ser participante) · Participante · Restrição ("X não pode tirar Y") · Par (quem tira → tirado) · Sorteio · Seu amigo / amigo oculto (quem você tirou) · Passagem (celular de mão em mão) · Revelação / Raspadinha · Pendente / Revelou · PIN (4 dígitos que o participante cria na sua revelação para rever) · Rever (ver de novo o seu amigo com o PIN) · Bloqueio (espera após erros de PIN) · Refazer sorteio · Troca (data, local, valor sugerido).
- RN1 ninguém tira a si mesmo. RN2 restrição é direcional no contrato; na interface o padrão é o par mútuo (gera 2 `Restricao`). RN3 mínimo de 3 participantes na interface; o `Sorteador` só devolve `Falha` quando não existe atribuição válida. RN4 nome não vazio e único no grupo (ignorando caixa/espaços); `id` gerado pelo app.
- RN5 um par só aparece ao próprio participante: na sua revelação (uma vez) e, se ele criou um PIN, ao rever com esse PIN; sem PIN, uma vez só (D2 = B, 2026-11-27). RN6 revelação conta como feita no primeiro toque na raspadinha, persistida antes de qualquer pixel do nome aparecer (D4, ADR-7). RN7 sair da tela de revelação ou de rever (Esconder, Voltar, segundo plano) esconde o nome no mesmo quadro; não há rota de volta ao nome sem o PIN do próprio participante. RN8 ordem de passagem livre; quem já revelou não revela de novo (só revê, com PIN).
- RN9 seed aleatória gerada no sorteio e guardada no grupo; refazer gera nova seed. RN10 refazer sorteio zera todas as revelações e apaga todos os PINs. RN11 tudo só no aparelho; excluir grupo apaga pares e PINs.
- RN12 o PIN nasce na confirmação da identidade, antes do primeiro toque; opcional, exatamente 4 dígitos; selado junto do "revelou" na mesma gravação do primeiro toque (sem primeiro toque, nenhum PIN é guardado); não se altera nem se redefine depois (esqueceu → só refazer sorteio). RN13 rever exige o PIN do próprio participante; 3 erros seguidos bloqueiam por 30 s, dobrando a cada 3 erros; acerto zera; contador e bloqueio persistem e não dependem do relógio de parede; rever não altera "Revelou" nem o N de M. RN14 o PIN é segredo como o par: só hash e sal persistem; nunca em rota, saved state, log, clipboard, sugestão de teclado ou voz; se alguém criou PIN ou não é informação pública.

## Decisions
- **ADR-1 Pacotes e features** (TASK-004, 2026-11-26) — em `:app`: app = `AmigoOcultoApplication`, `MainActivity`, `di/AppContainer`, `navigation/AppNavHost` (só orquestração); `domain/` = contrato fixo + `SorteadorPorBusca`; `core/{storage,ui,designsystem}` genéricos; `feature/grupo/{domain,data,presentation,navigation,di}` dono do agregado; `feature/revelacao/{domain,presentation,navigation,di}` usa só o contrato `GrupoRepository` → docs/architecture/TASK-004.md
- **ADR-2 Sem contrato de API** (TASK-004, 2026-11-26) — não há backend nem `docs/contracts/`; nenhuma task cria cliente HTTP → docs/architecture/TASK-004.md
- **ADR-3 Persistência** (TASK-004, 2026-11-26) — um documento JSON versionado (kotlinx.serialization) em DataStore com OkioStorage, multi-grupo desde a v1; campos novos opcionais sem migração, mudança de forma = versão + migração encadeada + fixture imutável; corrupção → documento vazio → docs/architecture/TASK-004.md
- **ADR-4 Modelo e fronteira do segredo** (TASK-004, 2026-11-26) — `Grupo` (leitura) não tem pares nem seed; pares só em `GrupoCompleto`/`SorteioSelado` dentro de `GrupoRepository.alterar` atômico; regras são funções puras do domínio; à apresentação só chega `AmigoRevelado` → docs/architecture/TASK-004.md
- **ADR-5 Algoritmo do Sorteador** (TASK-004, 2026-11-26) — entrada canonizada por id, `Random(seed)`, até 200 permutações por rejeição (uniforme) e depois emparelhamento de Kuhn (exato); Falha nomeia quem travou (testemunha de Hall); texto do motivo vem da spec → docs/architecture/TASK-004.md
- **ADR-6 Entradas do Sorteador** (TASK-004, 2026-11-26) — 0/1 participante e ids repetidos → Falha; 2 → Sucesso (mínimo 3 é RN3 do domínio de grupo); restrição com id desconhecido, auto-restrição ou duplicada → ignorada → docs/architecture/TASK-004.md
- **ADR-7 Sigilo da revelação** (TASK-004, 2026-11-26) — nome só em memória depois de persistido (primeiro toque na raspadinha); `FLAG_SECURE` só no destino de revelação; ON_STOP esconde; nada secreto em saved state/rota/log; backup e transferência desligados; pares em claro no armazenamento privado → docs/architecture/TASK-004.md
- **ADR-8 Navegação tipada** (TASK-004, 2026-11-26) — Navigation Compose com rotas `@Serializable` só com ids; cada feature expõe `*Graph` com callbacks e o `AppNavHost` liga as features (rotas da revelação: ADR-14) → docs/architecture/TASK-004.md
- **ADR-9 DI manual** (TASK-004, 2026-11-26) — uma composition root `AppContainer` + um `*Module` por feature com fábricas de ViewModel; sem Hilt/Koin → docs/architecture/TASK-004.md
- **ADR-10 Tema** (TASK-004, 2026-11-26) — `.factory/tokens.json` mapeado à mão em `core/designsystem/theme` (`AmigoOcultoTheme` + `AmigoTokens`), guardado por `TokensSincronizadosTest`; fontes OFL embarcadas → docs/architecture/TASK-004.md
- **ADR-11 Testes** (TASK-004, 2026-11-26) — `test`: domínio puro com propriedades e oráculo força-bruta, data com okio FakeFileSystem, apresentação com Robolectric + Roborazzi, `ArquiteturaTest`; `e2e`: `connectedDebugAndroidTest` no AVD API 34 com `DocumentStoreEmMemoria` via test runner, um fluxo por feature → docs/architecture/TASK-004.md
- **ADR-12 Análise estática** (TASK-004, 2026-11-26) — Lint `warningsAsErrors`, detekt `maxIssues: 0` no `check`, proibido `android.util.Log`/`println` no main, checagem de manifesto sem INTERNET → docs/architecture/TASK-004.md
- **ADR-13 PIN para rever** (TASK-004, 2026-11-27) — PIN opcional de 4 dígitos selado com o "revelou" no mesmo `alterar` como `CredencialPin` PBKDF2-HMAC-SHA256 (600 000 it., sal 16 B) dentro do `SorteioSelado` (refazer/excluir apagam), bloqueio puro `PoliticaDeBloqueio` com contagem pessimista e `elapsedRealtime` + `BOOT_COUNT`, campos aditivos no documento v1; não protege a 1ª revelação → docs/architecture/TASK-004.md
- **ADR-14 Portador do PIN e destinos da revelação** (TASK-004, 2026-11-27) — `ConfirmarIdentidade` + `Revelacao` viram um destino `Vez(grupoId, participanteId)` cujo ViewModel é o único portador do PIN; `Rever(grupoId, participanteId)` destino único em `TelaSegura`; Esconder/Voltar/ON_STOP/`onCleared` limpam PIN e nome; nada saveable na apresentação da revelação → docs/architecture/TASK-004.md

- **Notas do PM para os tech-leads** (2026-11-27): (1) `docs/design/TASK-003/DESIGN.md → Implementation notes 4-5` pedem um caso de uso de viabilidade das restrições (chama o Sorteador, só `Possivel`/`Impossivel(motivo)` sobe) e um sinal persistente de "revelação interrompida" da Revelação para a Passagem; `Falha.motivo` de "grupo travado" precisa da testemunha de Hall → entram nos tasks de TASK-012/013/014/016 · (2) `THREAT-MODEL.md` (nota ao tech-lead): ADR-7 "ON_STOP esconde" × rotação resolve-se com `isChangingConfigurations` em `AoSairDoPrimeiroPlano`; documento preferencialmente em `noBackupFilesDir` → TASK-008/012 · (3) os critérios de S3/S6/S7 em `docs/product/TASK-001.md` foram superados por D4, D7 e D8 e pela spec TASK-003; vale a spec.
- **Plano** (2026-11-27): sem researcher (repo vazio, mapeado pelo PM); `docs/contracts/` não existe (sem backend); W3 (PIN, duplicar, direcional, compartilhar, dica, som) fica fora do `WAVES.md` até o ADR de PIN e os aprendizados da W2 (`/factory replan`).
- **Replanejamento D2** (2026-11-27): PIN para rever entra inteiro na W2 (D13, seguiu A) como TASK-021 (domínio/dados, E5a), TASK-022 (`PinField`, E5c) e TASK-023 (telas, E5b); ADR-13/14 e ganchos aditivos em TASK-008/012/014 (W1); W2 tem 7 tasks de dev + 1 de qa. Reabertura serviu produto → design (TASK-003) → arquitetura (TASK-004) → segurança (TASK-005); sem `REOPEN`/`CONFLICT` pendentes.
- **D2 — Participante quer rever quem tirou** (CEO, 2026-11-27) — Decision: B (PIN criado na revelação permite rever), e já na W1/W2, não na W3. Palavras do CEO: "D2: B"; ao ser perguntado quando o PIN deve existir: "Já na W1/W2". Diverge de seguiu: A → TASK-001 reaberta; o PM refaz análise, design e arquitetura do que depende disso.
- **D1 — O organizador também participa e revela o seu?** (CEO, 2026-11-27) — Decision: B (recomendação aceita; CEO: "sim").
- **D4 — Quando a revelação conta como feita?** (CEO, 2026-11-27) — Decision: B (recomendação aceita; CEO: "sim").
- **D5 — Tema do app** (CEO, 2026-11-27) — Decision: A (recomendação aceita; CEO: "sim").
- **D6 — Fontes embutidas no APK (~220 KB, licença OFL)** (CEO, 2026-11-27) — Decision: A (recomendação aceita; CEO: "sim").
- **D7 — Botão "Revelar sem raspar" na raspadinha** (CEO, 2026-11-27) — Decision: A (recomendação aceita; CEO: "sim").
- **D10 — Aceitar nos W1/W2 os riscos que só um PIN (W3) previne ou que são físicos: espiar por cima do ombro, TalkBack falando o nome, outra pessoa revelando o par de um ausente, e qualquer um refazer/apagar o grupo depois de "Concluído"** (CEO, 2026-11-27) — Decision: A (recomendação aceita; CEO: "sim").
- **D11 — Pares e seed ficam em claro no armazenamento privado do app; root, adb em build debug, serviço de acessibilidade malicioso e perda de grupos ao trocar de aparelho (backup desligado) ficam fora do modelo** (CEO, 2026-11-27) — Decision: A (recomendação aceita; CEO: "sim").
- **D13 — Em que wave entra o PIN para rever (D2 = B, "W1/W2")?** (CEO, 2026-11-27) — Decision: A (inteiro no cake, W2; o cupcake não muda). CEO: "A) Tudo na W2".
- (tech-lead, W0) O documento do app fica em `noBackupFilesDir/datastore/amigo-oculto.json` (não `files/` do ADR-3) e o `AppContainer` do W0 não instancia store de produto → TASK-008
- (tech-lead, W0) O "slot de `RelogioMonotonico` falso" é `AmigoOcultoApplication.criarContainer()` aberto, sobrescrito por `AmigoOcultoTestApplication`; o tipo `RelogioMonotonico` nasce no E5a (W2) → TASK-008
- (tech-lead, W0) `ManifestoMescladoTest` nasce na TASK-006 sem a asserção `allowBackup="false"`; a TASK-008 a acrescenta ao trocar o manifesto; `AmigoOcultoTestRunner` nasce na TASK-006 e a TASK-008 só acrescenta `newApplication` → TASK-006, TASK-008
- Design spec, prototype, tokens.json and wave plan frozen as of 2026-11-27 (tag factory/approved-2026-11-27).

## Open decisions
- D3 · Refazer sorteio depois de revelações já feitas (desistência) · opções: A) proibido após a 1ª revelação, só novo grupo B) permitido com aviso forte, zera todas as revelações C) só antes de qualquer revelação · recomendação: B (W2) · seguiu: B · origem: TASK-001 (product-analyst) · precisa-até: W2
- D8 · "Refazer sorteio" (desistência) deve destravar a lista antes de sortear de novo? · opções: A) refazer volta o grupo para a montagem (dá para tirar/pôr gente) e um toque em Sortear refaz, com seed nova B) refazer sorteia de novo na hora com a mesma lista; para tirar alguém, só começando outro grupo C) duas ações separadas (refazer igual / editar e refazer) · recomendação: A · seguiu: A · origem: TASK-003 (designer) · precisa-até: W2
- D9 · Depois do sorteio, mostrar a lista (só leitura) das duplas que NÃO podem se tirar, para o grupo conferir que o organizador não manipulou o sorteio? (nunca os pares sorteados; hoje a spec mostra só "N duplas") · opções: A) sim, lista visível a todos B) não, só a contagem (como o protótipo) · recomendação: A (W2, ajuste de design antes de TASK-016) · seguiu: B · origem: TASK-005 (security-analyst, N2) · precisa-até: W2
- D12 · Distribuição: política de privacidade curta e declaração "nenhum dado coletado" no canal escolhido, e guarda da chave de assinatura fora do repositório · opções: A) publicar política + declaração e guardar a chave só com o CEO B) distribuir APK sem política · recomendação: A · seguiu: A · origem: TASK-005 (security-analyst) · precisa-até: W2
- D14 · Recusar PIN fácil de adivinhar (0000, 1111, 1234, 9876, 1212…) na hora de criar? · opções: A) aceitar qualquer PIN de 4 números B) recusar as 114 combinações óbvias (4 iguais, sequência de 1 em 1, dois pares) com "Esse PIN é fácil de adivinhar. Tente outro." C) aceitar com um aviso, sem impedir · recomendação: B · seguiu: B · origem: TASK-003 (designer) · precisa-até: W2
- D15 · osv-scanner acha 5 avisos alto/crítico (guava 33.4.0-jre, bcprov 1.79; 9 achados no total) só na configuração `androidLintTool` do AGP (ferramenta de lint, fora do APK) — o critério N1 "0 alto/crítico com correção" não fecha · opções: A) aceitar e documentar até o próximo AGP B) constraint em `androidLintTool` (guava ≥ 33.7.2, bcprov ≥ 1.86) numa task devops C) subir o AGP · recomendação: B · seguiu: A · origem: TASK-007 (devops, security-analyst) · precisa-até: W1

## Constraints
- 100% offline: sem backend e sem permissão de internet.
- `app/src/main/java/com/cdi/amigooculto/domain/Sorteador.kt` é contrato fixo: não mudar assinaturas, nomes nem o pacote.
- Textos da interface em português do Brasil.
- AGP 9 com Kotlin embutido: não aplicar o plugin `kotlin-android`; versões em `gradle/libs.versions.toml`.
- Módulo único `:app`; namespace `com.cdi.amigooculto`; minSdk 26, compile/targetSdk 37; JDK 17.
- Sigilo (ADR-4/ADR-7): pares, seed e nome revelado nunca em log, `toString`, `SavedStateHandle`/`rememberSaveable`, argumento de rota, notificação, clipboard, intent ou modelo de leitura `Grupo`; toda tela que mostra segredo fica dentro de `TelaSegura` (`FLAG_SECURE`) e o nome só é carregado depois de a revelação ser persistida.
- Backup em nuvem e transferência entre aparelhos desligados (`allowBackup=false` + regras que excluem tudo).
- Dependências e configuração de build mudam só em task de devops ou de esqueleto, nunca numa task de feature.
- Segurança (TASK-005, `docs/security/TASK-005/THREAT-MODEL.md`): `src/main` sem `android.util.Log`, `println`, `printStackTrace`, `java.net`/`android.net`, WebView, TTS nem fonte baixável; `toString` e mensagem de exceção de tipo secreto (pares, seed, `AmigoRevelado`) são redigidos; `ResultadoSorteio.Sucesso` nunca sai de `alterar`/viabilidade.
- `TelaSegura` conta referências, desliga content capture/autofill e só solta `FLAG_SECURE` depois de o nome sair da composição; ON_STOP esconde, exceto em mudança de configuração; sem `SelectionContainer`, clipboard, compartilhar, `Toast` ou notificação com nome sorteado.
- Nomes (grupo, participante) são normalizados no domínio (NFC, sem caracteres Cc/Cf, 1–40) e comparados pela chave normalizada; campos de nome sem autocorreção nem autofill.
- Manifesto mesclado de release: nenhuma permissão além da `DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION` própria, só `MainActivity` exportada, sem deep link nem `navDeepLink`, não debuggable; dependências com `verification-metadata.xml` e lockfile.
- Dados de teste, fixtures e screenshots só com nomes fictícios; keystore e senhas nunca no repositório.
- PIN (ADR-13/14): só `CredencialPin` (hash + sal + iterações) persiste, dentro do `SorteioSelado`; o PIN em claro vive só no ViewModel do destino `Vez`/`Rever` (nunca rota, `SavedStateHandle`, `rememberSaveable`, `rememberTextFieldState`, log ou `toString`); bloqueio só com relógio monotônico, nunca relógio de parede.
- PIN, segurança (TASK-005 E5a/E5b/E5c): PBKDF2-HMAC-SHA256 ≥ 600 000 it., sal 16 B de `SecureRandom`, `MessageDigest.isEqual`; PIN fácil (114) recusado no domínio, não só na tela; erro de PIN conta antes de conferir e não distingue nada além de "restantes"/"bloqueado até"; o nome do Rever só depois do acerto gravado; `PinField` e o Rever em `TelaSegura`, campo `password()` sem autofill, colar, sugestão nem dígitos na semântica; `StringsTest` só deixa "rever" em copy com PIN (lista fechada).

## Gotchas
- build/verificação — regravar `verification-metadata.xml`: `.\gradlew.bat --write-verification-metadata sha256 --no-build-cache --no-configuration-cache assembleDebug assembleRelease assembleDebugAndroidTest testDebugUnitTest lint detekt check`; regravar locks: os mesmos alvos com `--write-locks`; o `buildscript` classpath fica fora do lock (Gradle 9.8 reprova junit/hamcrest do plugin roborazzi) e `osv-scanner` só lê arquivos `gradle.lockfile` (TASK-007@327ce4b)
- `app/src/main/**/navigation/AppNavHost.kt` — os extras de deep link do Navigation são apagados por chaves em texto (`android-support-nav:controller:deepLinkIds/Args/Extras/Intent`) porque `NavController.KEY_DEEP_LINK_*` é `RestrictedApi`; `AppNavHostTest` acusa mudança de chave num upgrade (TASK-008@ae9b793)
- `ArquiteturaTest` — mais estrito que o texto de D2: `core` importa só `core` e `R`; feature importa de outra só o pacote `domain`; o app (`MainActivity`, `di`, `navigation`) não importa `data`/`presentation` de feature; `feature/revelacao` proíbe também `Intent` e `TextToSpeech`; exceção da W1 aparece no diff do verificador (TASK-008@ae9b793)
- `AppContainer`/`AmigoOcultoTestApplication` — TASK-012 passa o `DocumentStore` ao `AppContainer`, remove o `@Suppress("UnusedParameter")` de `AppNavHost` (id TASK-008) e troca o container de teste por um com `DocumentStoreEmMemoria` (TASK-008@ae9b793)
- `TelaSegura` — falha aberta se não achar a Activity e sem `securePolicy` nos diálogos: W1 (TASK-011/013/014) deve cobrir diálogos que mostrem segredo (TASK-008@ae9b793)
- `app/src/test/**` Robolectric — `robolectric.properties` fixa `sdk=35` (SDK 36+ exige Java 21, o JDK é 17): testes de `contentSensitivity` (API 35) rodam, nada acima disso (TASK-006@62cefb7)
- `app/build.gradle.kts`/detekt — `dev.detekt` 2.0.0-alpha.6 é o único que roda com Kotlin 2.4.20; `detekt` depende de `detektMain` (type resolution); `app/lint-baseline.xml` tem 1 entrada (`MissingApplicationIcon`) que sai quando o manifesto ganhar `android:icon` (TASK-006@62cefb7)
- `.gitignore` — `build/` virou `/build/` e `/app/build/` para não ignorar o pacote `build` dos testes (TASK-006@62cefb7)

## Follow-ups
- W0 (TASK-006): trocar detekt para 2.0 estável quando sair; remover `app/lint-baseline.xml` ao dar ícone ao launcher (design/W1); osv-scanner só vale com os lockfiles da TASK-007

## Learnings
- W0 (2026-11-27) — validates: AGP 9 + Navigation Compose tipada + DataStore/Okio + detekt + Roborazzi + connectedDebugAndroidTest compõem → confirmed com ressalvas (`check`, `assembleDebug`, `lint`, `detekt` verdes; 2 testes instrumentados no AVD; detekt só na 2.0.0-alpha.6 e Robolectric limitado a sdk=35 pelo JDK 17) · surprises: o `gradle-wrapper.jar` do repo era de outro Gradle (regenerado para 9.8.0); osv-scanner acusa avisos na `androidLintTool` do AGP (D15); DataStore 1.3.0 troca o cache antes do `atomicMove` (o `DataStoreDocumentStore` guarda o último valor gravado)
- W0 tempos (min, transcripts) — TASK-006: devops 23 (2×) · revisões 4 (2) | TASK-007: devops 15 · revisões 4 (2) | TASK-008: dev 86 (2×) · revisões 5 (2) · e2e no dev 4 | tech-lead 125 · regressão . 2
- W0 tokens — developer 26,5M · devops 9,0M · tech-lead 3,3M · reviewer 1,8M · security-analyst 1,3M · total 41,8M entrada (95% cache lido) · saída 0,4M
- e2e_minutes: 0.3 (W0, 2026-11-27)
