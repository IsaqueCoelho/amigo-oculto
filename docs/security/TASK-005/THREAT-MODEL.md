# Threat model — Amigo Oculto offline, sigilo do sorteio num aparelho compartilhado (TASK-005, 2026-11-26; revisão 2026-11-27: PIN para rever na W2)

REVISÃO 2026-11-27 (D2 = B, D13 = A, D14 = B; ADR-13/14): o PIN para rever entra **inteiro na W2**. O bloco F1 virou os blocos **E5a** (domínio e dados), **E5b** (telas) e **E5c** (`PinField`); T21 foi reescrita para a W2 e entraram T22–T28; T3, T4, T7, T12, T14, T17 e T18 ganharam o efeito do PIN; o conflito do `StringsTest` foi resolvido em D6/E5b (teste em duas partes). O PIN de rever **não** protege a 1ª revelação (T3); o PIN do organizador (S27, T14) fica na W3.

SCOPE: in — app Android `:app` (W1 cupcake + W2 cake desenhados, inclusive o PIN para rever; W3 só requisitos para os ADRs futuros), manifesto/backup, armazenamento local, ciclo de vida da tela de revelação e do Rever, teclado/acessibilidade, build e dependências · out — organizador ou curioso com root, `adb`, build debug com `run-as`, ou malware já instalado (serviço de acessibilidade, overlay); distribuição em loja e assinatura (ver CEO-DECISION 3); servidor (não existe, ADR-2)
ASSURANCE: **ASVS L1** (só por analogia: sem servidor, sem conta, sem login; V5 validação de entrada e V14 proteção de dados aplicados ao app; com o PIN, V6 só para o armazenamento do segredo e o limite de tentativas) · **MASVS L2** (STORAGE-2 e PLATFORM-3: o produto inteiro promete que um segredo não vaza num aparelho que passa de mão em mão; os dados não são sensíveis no sentido do art. 11 da LGPD, mas o vazamento acaba com o produto; com o PIN, também CRYPTO-1 e AUTH-2/3 no que valem para uma credencial local de 4 dígitos). Sem +R: quem adultera o aparelho tem root, está fora do modelo e não há dinheiro em jogo.

Adversário realista: uma pessoa fisicamente presente que segura o celular desbloqueado (o organizador, um participante curioso ou mal-intencionado). Capacidades: tocar em qualquer coisa, apertar Voltar/Home/Recentes, girar, olhar a tela, tirar captura ou gravar a tela, ligar espelhamento, usar o teclado, apagar ou refazer. Sem root, sem `adb`, sem outro app instalado.

## Data inventory

| Data | Class | Legal basis | Purpose | Lives in | Retention | Access | Shared with |
|---|---|---|---|---|---|---|---|
| Nome do grupo ("Família 2026") | personal (baixo) | fora da LGPD para o usuário (art. 4º I); desenho segue art. 6º III e art. 46 §2 | identificar o grupo | documento JSON em `files/datastore/` (ADR-3) | até excluir o grupo / "Começar outro grupo" / limpar dados / desinstalar | o app, quem segura o celular | ninguém |
| Nomes dos participantes (terceiros, podem ser crianças) | personal; criança/adolescente possível em grupo de família | idem; art. 14 não dispara porque nada é coletado nem sai do aparelho | montar o sorteio, chamar quem revela | documento JSON | idem | o app; **visíveis a quem segura o celular por desenho** (a lista não é segredo) | ninguém |
| `id` de grupo/participante (UUID) | técnico (pseudônimo) | idem | chaves do documento e das rotas | documento; argumentos de rota | idem | idem | ninguém |
| Restrições "X não pode tirar Y" | personal (relações: casal, irmãos; inferência) | idem | O4, sorteio | documento | idem | visíveis na tela de duplas por desenho | ninguém |
| **Pares do sorteio** (quem tirou quem) | **segredo do produto** (não é art. 5º II, mas é o ativo mais sensível aqui) | idem; necessidade: precisa existir até o último participante revelar | RN5, revelação | documento (`sorteio.pares`), em claro (ADR-7 opção A) | até refazer / excluir grupo | **só** o domínio, dentro de `GrupoRepository.alterar`; à tela chega apenas `AmigoRevelado(nome)` ao `RevelarAmigo` | ninguém |
| **Seed** do sorteio | segredo (reproduz os pares: ADR-5 diz que o resultado depende só de ids, restrições e seed) | idem | RN9 reprodutibilidade | documento (`sorteio.seed`) | igual aos pares | igual aos pares | ninguém |
| Estado de revelação (`revelados`, "interrompida") | personal (baixo), público na passagem | idem | RN5, RN6, N de M | documento; sinal efêmero da interrupção | igual ao sorteio | quem segura o celular, por desenho | ninguém |
| Troca: data, local, valor | personal (local pode ser a casa de alguém) | idem | O5 | documento | até excluir | quem segura o celular | W3 F4: texto compartilhado pelo usuário |
| minimize: **seed** | — | — | — | — | — | — | Guardada por RN9, mas os pares já estão no mesmo arquivo; não adiciona exposição. Nunca fora de `SorteioSelado`; `toString` redigido. |
| **PIN em claro** (4 dígitos) [W2] | credential (RN14: segredo como o par) | idem; só existe para o participante rever o próprio par | S19, S25 | **só memória**: `TextFieldState` criado no ViewModel do destino `Vez`/`Rever`; some ao derivar a credencial, em Esconder/Voltar/ON_STOP e em `onCleared` | do 1º dígito até `PrepararPin` terminar (criar) ou até a conferência (rever); nunca persiste | só a pessoa que digita; **nunca** rota, `SavedStateHandle`, `rememberSaveable`, log, `toString`, clipboard, autofill, semântica/TalkBack | ninguém |
| **`CredencialPin`** (hash PBKDF2 32 B + sal 16 B + `it`) [W2] | credential | idem | S19, S25 | documento, `sorteio.pins[id]` (Base64), dentro do `SorteioSelado` | igual ao sorteio: refazer e excluir apagam (RN10, RN11) | só o domínio, dentro de `alterar`; o modelo de leitura expõe apenas `comPin: Set<id>` | ninguém |
| **`TentativasPin`** (`erros`, `boot`, `ms` monotônicos) [W2] | técnico, por participante | idem | S26 (bloqueio) | documento, `sorteio.tentativas[id]` | igual ao sorteio | só o domínio; a tela vê só "restantes" e "bloqueado até" | ninguém |
| "Tem PIN" (booleano por participante) [W2] | personal (baixo), **público por desenho** (RN14) | idem | decidir se o item da lista é tocável | derivado de `credenciais.keys` → `Grupo.Sorteado.comPin` | igual | quem segura o celular | ninguém |
| (W3) dica de presente (texto livre, pode conter dado sensível por acidente) | personal | idem | S24 | documento | até excluir | só o domínio | F4 não pode incluir |
| minimize: **PIN** | — | — | — | — | — | Guarda-se só hash + sal + `it`; nunca o PIN, nunca uma dica do PIN, pergunta de recuperação, e-mail ou "PIN de backup"; não há "esqueci" individual (RN12: só refazer). Tentativas erradas **não** guardam o PIN digitado nem o instante de parede. |
| Logs, notificações, analytics, crash report, clipboard, intents, backup | — | — | — | **nenhum** destes pode conter nome sorteado, par, seed ou PIN | — | — | — |

Minimização: o app não pede conta, contatos, localização, permissões, e-mail nem telefone; não existe campo para sobrenome, foto ou e-mail. Nada a remover (o PIN entra só como hash + sal e some junto do sorteio). A LGPD não se aplica ao uso doméstico (art. 4º I) e o desenvolvedor não recebe nenhum dado (não é controlador nem operador); mesmo assim o desenho cumpre privacidade por padrão: tudo local, sem rede, backup desligado, exclusão real.

## Data flow

```mermaid
flowchart LR
  subgraph Pessoa["Fronteira 1: pessoa fisicamente presente (organizador, curioso)"]
    U[Quem segura o celular]
  end
  subgraph Device["Aparelho Android (processo do app)"]
    subgraph UI["presentation (Compose)"]
      PA[Passagem / Confirmar]
      RV[Vez: raspadinha e nome, dentro de TelaSegura]
      PV[Vez passo PIN e Rever, dentro de TelaSegura]
      GR[Grupo / Participantes / Restricoes]
    end
    subgraph DOM["domain (puro)"]
      UC[Casos de uso + SorteioSelado]
      SO[Sorteador]
      PW[PrepararPin / ReverAmigo / PoliticaDeBloqueio]
    end
    subgraph DATAPIN["revelacao/data"]
      HP[HasherDePinPbkdf2 + RelogioMonotonicoAndroid]
    end
    subgraph DATA["data + core/storage"]
      REP[GrupoRepositoryImpl]
      DS[(DataStore/Okio: amigo-oculto.json em claro)]
    end
  end
  subgraph OS["Fronteira 2: sistema e outros apps"]
    REC[Recentes / captura / espelhamento]
    IME[Teclado, autofill, content capture]
    BK[Backup nuvem / device-transfer]
    LOG[logcat / relatório de falha]
    A11Y[TalkBack, fala em voz alta]
  end
  U -- "nomes, restricoes, troca (personal)" --> GR
  U -- "toque: quem sou eu (id publico)" --> PA
  GR -- "alterar(Grupo): nomes, seed, pares (segredo)" --> UC
  UC -- "participantes, restricoes, seed" --> SO
  SO -- "pares (segredo, so em memoria)" --> UC
  UC -- "GrupoCompleto (segredo)" --> REP
  REP <--> DS
  UC -- "AmigoRevelado(nome) APOS gravar" --> RV
  RV -- "nome na tela (segredo)" --> U
  U -- "4 digitos do PIN (credential, so memoria do ViewModel)" --> PV
  PV -- "PIN em claro (credential)" --> PW
  PW -- "PIN em claro, so durante o hash" --> HP
  HP -- "CredencialPin (hash+sal) / MarcaMonotonica" --> PW
  PW -- "alterar: credencial, tentativas (credential)" --> REP
  PW -- "AmigoRevelado(nome) APOS gravar o acerto" --> PV
  PV -- "nome na tela (segredo)" --> U
  PV -. "FLAG_SECURE: bloqueado; PIN nunca em rota, saved state, log, clipboard" .-> REC
  RV -. "FLAG_SECURE: bloqueado" .-> REC
  GR -. "nomes digitados" .-> IME
  PV -. "campo password(): sem autofill, sem colar, sem sugestao; TalkBack nao le digitos" .-> IME
  PV -. "so o nome ao rever (aviso do fone)" .-> A11Y
  DS -. "excluido por regras e allowBackup=false" .-> BK
  UC -. "toString/mensagens redigidos; sem Log" .-> LOG
  RV -. "fala o nome se TalkBack ligado (aviso na confirmacao)" .-> A11Y
```

Fronteiras: (1) pessoa ↔ tela, (2) app ↔ sistema/outros apps (recentes, backup, log, IME, acessibilidade), (3) apresentação ↔ domínio (só `Grupo` sem pares/credenciais e `AmigoRevelado` cruzam; o PIN em claro cruza uma vez, do ViewModel para `PrepararPin`/`ReverAmigo`, e morre ali; ADR-4, ADR-13), (4) build/dependências ↔ código do app. Não há fronteira de rede (ADR-2).

## Threats

Escala: L (probabilidade) × I (impacto) 1–3; High ≥ 6, Medium 3–4, Low ≤ 2. Linhas Low e fora do modelo estão em *Assumptions*. "Risco" é o inerente (antes do controle).

| T# | Element / flow | STRIDE · LINDDUN | Concrete path | L×I | Risk | Control | Standard | Repo · layer | Verified by |
|---|---|---|---|---|---|---|---|---|---|
| T1 | Vez/Rever → sistema | I · Disclosure | Quem segura o celular faz captura ou gravação, liga espelhamento/Cast, ou olha a miniatura em Recentes depois de o nome aparecer (e, na W2, enquanto o PIN é digitado ou o cartão do Rever está à mostra) | 2×3=6 | High | `TelaSegura` aplica `FLAG_SECURE` só na revelação (W1: da raspadinha em diante; **W2: desde o passo *Crie um PIN* e em todo o destino `Rever`**), com contagem de referências; limpa só depois de o nome sair da composição; API 35+: `setContentSensitivity(SENSITIVE)`; `importantForContentCapture`/autofill desligados na janela segura | MASVS-PLATFORM-3, MASVS-STORAGE-2 | `core/ui` + destino `Revelacao` | unit Robolectric + e2e `flag_secure_so_na_revelacao` + QA `screencap` |
| T2 | Revelação, espiar parcial | I · Detectability | Alguém olha por cima do ombro ou o participante aperta a raspadinha de um ausente e fecha | 3×2=6 | High | Inerente ao celular compartilhado. Detecção: D4 grava "revelado" no primeiro toque, antes de qualquer pixel; "Passe o celular para X", aviso "tocar já conta"; letra grande só depois de raspar | MASVS-PLATFORM-3 (limite) | `feature/revelacao` (domain+presentation) | unit `RevelarAmigo` persiste antes; residual → CEO-DECISION 1 |
| T3 | Passagem → Confirmar → Revelação | S · Spoofing | Outra pessoa toca no nome de Carla (ausente ou distraída) e revela o par dela; Carla vê "Revelou" e nunca mais vê o par (D2=A) | 3×3=9 | High | Prevenção real exige credencial por pessoa (PIN, W3). W1/W2: Confirmar nomeia a pessoa e avisa; status "Revelou" e banner tornam o ato detectável; `RevelarAmigo(grupoId, participanteId)` valida que o participante pertence ao grupo e ainda não revelou (`JaRevelado`/`NaoEncontrado`); **W2 (ADR-13): o PIN nasce na própria vez e portanto não protege a 1ª revelação; pior, o impostor que revela no lugar de Carla pode criar um PIN dele e passar a rever o par dela para sempre**. Efeito colateral bom: Carla toca em "Revelou · rever com PIN", o PIN dela não funciona e o ato fica evidente; o conserto é refazer o sorteio | ASVS V8 (analogia), MASVS-AUTH-2 (limite) | `feature/revelacao/domain`; E5a/E5b | unit `revelar_participante_de_outro_grupo_nao_encontrado`, `revelar_duas_vezes_devolve_ja_revelado`; residual aceito em D10 |
| T4 | Vez/Rever → estado persistente | I · Disclosure | Nome (ou PIN, ver T22) parar em `SavedStateHandle`/`rememberSaveable`/argumento de rota/ViewModel que sobrevive ao "Esconder": Voltar, reabrir ou processo morto mostram de novo | 2×3=6 | High | ADR-7/14: nome só em memória, só depois de gravado; rotas só com ids (`Passagem`, `Vez`, `Rever`, `Fim`); `popUpTo(Passagem)` remove destino e ViewModel; ON_STOP limpa o estado do nome; restaurado vê "revelado" e sai | MASVS-STORAGE-2 | `feature/revelacao/presentation` | unit: Bundle serializado sem o nome; e2e Voltar/recreate; unit pilha sem Revelacao |
| T5 | Documento em `files/` | I · Disclosure (backup) | Hoje `allowBackup="true"` com regras vazias: pares e seed seguem para backup na nuvem e para a transferência entre aparelhos | 3×3=9 | High (estado atual do repo) | `allowBackup="false"`, `data_extraction_rules.xml` e `backup_rules.xml` excluem todos os domínios (nuvem e device-transfer); recomendado: documento em `noBackupFilesDir` como segunda camada | MASVS-STORAGE-2 | `app/src/main/AndroidManifest.xml`, `res/xml` (D2) | unit `ManifestoTest`, `RegrasDeBackupTest`; QA `adb shell dumpsys package` sem `ALLOW_BACKUP` |
| T6 | Código → log e relatório de falha | I · Disclosure | `Log`, `println`, `printStackTrace`, `toString` de data class, mensagem de exceção ou `$nome` num `error()` imprimem nome sorteado/par/seed no logcat ou num relatório de falha | 2×3=6 | High | Proibidos no `main` (detekt + `ArquiteturaTest`); tipos secretos com `toString` redigido; `ResultadoSorteio.Sucesso` (contrato fixo, `toString` imprime os pares) nunca guardado fora de `alterar`/caso de viabilidade; mensagens de exceção sem dado do grupo | MASVS-STORAGE-2 | `core`, `feature/*/domain`, config detekt (O1) | `ArquiteturaTest.main_nao_usa_log_println_nem_rede`; unit `toString_redigido`; unit falha de gravação sem nome na mensagem |
| T7 | Ciclo de vida: ON_STOP × rotação | T/I · Tampering | `AoSairDoPrimeiroPlano` dispara ON_STOP também quando a Activity recria por rotação: ou o nome some e a revelação única é perdida, ou o implementador remove o gancho e Home deixa de esconder | 2×2=4 | Medium | ON_STOP esconde e volta à Passagem **exceto** quando `isChangingConfigurations`; a rotação mantém o nome (e, na W2, o PIN digitado) no ViewModel; ON_STOP sem rotação apaga nome, PIN e credencial pendente | MASVS-PLATFORM-3 | `core/ui/AoSairDoPrimeiroPlano` (D2), uso em D7 e E5b | unit `recreate_mantem_nome`, `parar_esconde_nome`; e2e |
| T8 | Entrada de nomes → participantes | T/S · Spoofing | Nomes com caracteres invisíveis ou de controle (U+200B, bidi U+202E) criam dois "Ana" iguais na tela; alguém toca no errado e revela o par de outra pessoa | 2×2=4 | Medium | Domínio normaliza (NFC, remove Cc/Cf, colapsa espaços) e compara pela chave normalizada; limite 40 no domínio, não só na UI | ASVS V5.1 | `feature/grupo/domain` (D5) | unit `nome_com_invisivel_repete_nome_limpo` |
| T9 | Dependência/manifesto → rede | I · Disclosure | Biblioteca nova, fonte baixável, WebView ou SDK de métrica traz `INTERNET` ou envia dados | 1×3=3 | Medium | `INTERNET` removido (`tools:node="remove"`); `verificarSemInternet` em `check` (debug e release); permissões do manifesto mesclado em lista fechada; `main` sem `java.net`/`android.net`/WebView/fontes baixáveis; dependências só por O1/N1 | MASVS-NETWORK-1, MASVS-PRIVACY-1 | O1, D2 | task Gradle + `ManifestoMescladoTest`; `ArquiteturaTest` |
| T10 | Revelacao → clipboard/compartilhar/notificação | I · Disclosure | Selecionar e copiar o nome, compartilhar, `Toast`/notificação com o nome | 1×3=3 | Medium | Nenhum `SelectionContainer`, `ClipboardManager`, `Toast`, notificação ou `Intent` na revelação; F4 compartilha só texto montado de `Grupo` | MASVS-STORAGE-2, MASVS-PLATFORM | `feature/revelacao/presentation`, F4 | `ArquiteturaTest` + unit F4 |
| T11 | Revelacao → autofill, content capture, assistente | I · Disclosure | Serviço de autofill/ContentCapture/assist lê o texto da tela do nome (só quem for do sistema, mas com `FLAG_SECURE` ausente do contorno) | 1×3=3 | Medium | Janela segura com `importantForContentCapture` e `importantForAutofill` = `NO_EXCLUDE_DESCENDANTS`; app inteiro sem autofill (não há login) | MASVS-PLATFORM-3 | `core/ui/TelaSegura`, `MainActivity` | unit Robolectric de atributos de view |
| T12 | Acessibilidade → TalkBack | I · Disclosure | Antes de raspar, o leitor de tela lê o nome (bug de semântica); depois de raspar, TalkBack fala o nome em voz alta para a sala | 2×2=4 | Medium | Antes do 1º toque o nome não existe na composição nem na semântica; na Confirmação, aviso do fone só com TalkBack ligado; depois: residual por desenho; **o Rever fala o nome com TalkBack: aviso do fone no céu da tela 15, só com TalkBack ligado; o campo do PIN é um nó `password()` que nunca expõe os dígitos** | MASVS-STORAGE-2 | `core/designsystem` (Raspadinha D4, PinField E5c) + D7 + E5b | unit `semantica_sem_nome_antes_do_toque`, `aviso_de_fone_so_com_talkback`; residual → CEO-DECISION 1 |
| T13 | Organizador → sorteio | T · Tampering | Organizador força o próprio alvo: monta restrições a seu favor, refaz até gostar, ou edita a lista depois do sorteio, ou sorteia duas vezes com toque duplo | 2×2=4 | Medium | Nenhuma UI escolhe par; seed de `SecureRandom`; lista travada após o sorteio (`GrupoJaSorteado`); sorteio idempotente; "Refazer" zera as revelações, usa seed nova, aparece como "0 de N" e banner. Restrições seguem visíveis; **GAP**: lista completa de duplas só-leitura depois do sorteio (N2) | ASVS V11 (lógica de negócio) | `feature/grupo/domain` (D5, E4) | unit `sortear_grupo_ja_sorteado_nao_muda_pares`, `seed_vem_de_securerandom`, `refazer_troca_seed_e_zera` |
| T14 | Grupo → refazer / apagar / começar outro | T/D · Tampering | Qualquer um que pegue o celular refaz o sorteio (inclusive depois de "Concluído": todos ficam com o par errado) ou apaga o grupo | 2×2=4 | Medium | Diálogo destrutivo com foco em "Cancelar", texto por caso, sem desfazer; o PIN do organizador (S27) fica para a W3 e o PIN de rever **não** o substitui: quem refaz ou apaga não precisa de PIN algum; o diálogo de Refazer/Apagar cita os PINs que deixam de valer | ASVS V8, MASVS-AUTH-3 (limite) | `feature/grupo/presentation` (E3, E4) | unit de diálogo; residual → CEO-DECISION 1 |
| T15 | Persistência | T/D · Tampering | Falha de gravação, corrupção ou bug de migração apaga o documento ou deixa "revelado" sem gravar; app em loop de crash na abertura | 2×2=4 | Medium | Escrita atômica do DataStore; `ReplaceFileCorruptionHandler` → vazio sem crash; `RevelarAmigo` devolve erro e **nunca** o nome se a gravação falhar; fixtures `v<n>.json` | MASVS-STORAGE-1, ASVS V14 | `core/storage`, `feature/grupo/data` (D2, D5) | unit `FakeFileSystem` (falha de escrita, corrupção), fixtures |
| T16 | Revelacao → toque duplo / duas janelas | T · Tampering | Dois `onFirstToque` ou duas janelas chamam `RevelarAmigo` ao mesmo tempo; a segunda resposta (`JaRevelado`) esconde o nome já mostrado, ou as duas mostram | 2×2=4 | Medium | `alterar` atômico no DataStore; ViewModel dispara uma vez e ignora `JaRevelado` tardio | ASVS V11 | `feature/revelacao/presentation`, `feature/grupo/data` | unit `toque_duplo_chama_uma_vez`, `alterar_concorrente_revela_uma_vez` |
| T17 | Exclusão (RN11) | I · Non-compliance | Excluir/refazer deixa par ou seed em arquivo antigo, `.tmp` ou cópia | 2×3=6 | High | `DataStore` reescreve o documento inteiro (temp + rename); nenhuma cópia extra do documento; credenciais e tentativas vivem dentro do `sorteio` e somem com ele (RN10/RN11); teste olha os bytes do arquivo, inclusive hash, sal e `tentativas` | LGPD art. 6º III; MASVS-STORAGE-1 | `core/storage`, `feature/grupo/data` | unit `arquivo_sem_rastro_apos_excluir`, `_apos_refazer` |
| T18 | MainActivity exportada | E · Elevation | Outro app envia Intent explícito (extras de deep link do Navigation) e pula para `Vez(grupoId, participanteId)` ou `Rever(grupoId, participanteId)` (W2) | 1×3=3 | Medium | Sem `navDeepLink`, sem `intent-filter` além de LAUNCHER, `Inicio` decide o destino; extras de navegação ignorados | MASVS-PLATFORM-1 | `MainActivity`, `AppNavHost` (D2) | unit/e2e `intent_com_extras_de_navegacao_continua_em_inicio`; grep `navDeepLink` |
| T19 | Viabilidade (tela Quem não se tira) | I · Disclosure | O caso de uso que testa restrições chama o `Sorteador` real e deixa os pares em estado de tela ou no documento | 1×3=3 | Medium | Devolve só `Possivel`/`Impossivel(motivo)`; descarta `Sucesso`; seed constante fixa que não é a do grupo; não chama `alterar` | ADR-4, MASVS-STORAGE-2 | `feature/grupo/domain` (D5) | unit `viabilidade_nao_expoe_pares_nem_grava` |
| T20 | Supply chain e segredos | T · Tampering | Dependência vulnerável ou trocada, wrapper do Gradle adulterado, fonte embutida de origem desconhecida, keystore de assinatura ou senha commitados | 1×3=3 | Medium | `verification-metadata.xml` (SHA-256), lockfiles para o osv-scanner, `distributionSha256Sum`, fontes OFL com hash e licença, `.gitignore` de keystore, gitleaks | MASVS-CODE-3, SLSA | O1, N1 | `osv-scanner` por lockfile, `gitleaks detect`, `gradlew --dependency-verification=strict` |
| T21 | PIN guardado (`CredencialPin`) [W2] | S/I · Spoofing | PIN curto em hash rápido; comparação não constante; sal repetido; credencial gravada separada do "revelou" (PIN órfão ou "revelou" sem PIN); PIN trocável depois ("redefinir") | 2×3=6 | High | `HasherDePinPbkdf2`: PBKDF2-HMAC-SHA256, **600 000** iterações, sal 16 B de `SecureRandom` injetado por credencial, saída 32 B, `MessageDigest.isEqual`; `RevelarAmigo` grava revelado + credencial no mesmo `Aplicar`; `JaRevelado` nunca troca credencial; nenhuma API "definir PIN depois" | MASVS-CRYPTO-1, MASVS-AUTH-2, ASVS V6 (analogia) | `feature/revelacao/data` + `feature/revelacao/domain` + `feature/grupo/domain` (E5a) | bloco E5a |
| T22 | PIN em claro → canais laterais [W2] | I · Disclosure | O PIN digitado vai parar em `rememberSaveable`/`rememberTextFieldState`/`SavedStateHandle`/rota, no Bundle de processo morto, no log, em `toString` (de `Pin`, UiState, exceção do hasher), no clipboard (colar/copiar), no autofill/sugestão do teclado, na árvore de semântica ou na fala do TalkBack, ou numa captura da tela do PIN | 2×3=6 | High | `TextFieldState()` só no ViewModel; `SigiloDaRevelacaoTest` proíbe `rememberSaveable`, `SavedStateHandle`, `rememberTextFieldState`, `TextFieldState.Saver` em `feature/revelacao/presentation/**`; `Pin` com `toString` redigido; `PinField` = `BasicSecureTextField` com `NumberPassword`, sem autocorreção, sem colar/copiar, fora do autofill e do content capture, semântica `password()` sem dígitos (nem com "Mostrar"); passo do PIN e Rever dentro de `TelaSegura`; PIN em claro apagado ao derivar a credencial e em Esconder/Voltar/ON_STOP/`onCleared` | MASVS-STORAGE-2, MASVS-PLATFORM-3, MASVS-AUTH-2 | `feature/revelacao/presentation` (E5b), `core/designsystem` (E5c) | `SigiloDaRevelacaoTest`; unit `estado_salvo_nao_contem_o_pin`, `pinfield_semantica_sem_digitos`; e2e `flag_secure_no_passo_do_pin` |
| T23 | Selagem do PIN [W2] | T · Tampering | Segunda pessoa "revela" de novo Carla (toque duplo, outra janela, bug) e a credencial do atacante **substitui** a de Carla; ou o app grava o PIN antes do 1º toque e o PIN fica órfão | 2×3=6 | High | `SorteioSelado.revelar(id, credencial)`: já revelado → `JaRevelado`, credencial e estado inalterados; credencial e "revelou" na mesma `alterar`; sem 1º toque, nenhum PIN gravado; `PrepararPin` só deriva (não grava) | ASVS V11, MASVS-AUTH-2 | `feature/grupo/domain` + `feature/revelacao/domain` (E5a) | unit `revelar_ja_revelado_nao_troca_credencial`, `revelar_sela_credencial_na_mesma_gravacao`, `sem_primeiro_toque_nenhum_pin` |
| T24 | Bloqueio de tentativas [W2] | T/E · Tampering | Quem segura o celular tenta PINs de outra pessoa e zera o contador: mudando a hora do sistema, matando o app (no meio do hash ou do bloqueio), reiniciando o aparelho, girando a tela (VM novo), abrindo duas tentativas em paralelo, ou acertando o PIN **durante** o bloqueio | 3×3=9 | High | `PoliticaDeBloqueio` pura (3 erros → 30 s, dobra a cada 3, teto contra overflow); contagem **pessimista** dentro de `alterar` **antes** de conferir; relógio = `elapsedRealtime` + `BOOT_COUNT` (outro boot → bloqueio recomeça inteiro), nunca relógio de parede; contador e `ultimoErro` persistentes; durante o bloqueio o domínio responde `Bloqueado` sem conferir (nem com o PIN certo); campo desabilitado em `Verificando` | MASVS-AUTH-3, ASVS V6 (analogia), API4 (analogia) | `feature/grupo/domain` (`PoliticaDeBloqueio`), `feature/revelacao/domain|data` (E5a) | bloco E5a (tabela de política, relógio falso, concorrência) |
| T25 | Rever → nome sem PIN válido [W2] | I · Disclosure | O nome aparece sem o PIN certo: durante o bloqueio, para id sem PIN (`SemPin`), para participante de outro grupo, por rota velha depois de refazer, ou antes de o acerto ser gravado (e a gravação falha) | 2×3=6 | High | `ReverAmigo` só devolve `Revisto(AmigoRevelado)` depois de `alterar` zerar o contador com sucesso; `SemPin`/`NaoEncontrado`/`Bloqueado`/`FalhaAoSalvar` nunca carregam nome; `Rever` só abre para ids em `comPin` e sai para a origem se o sorteio foi refeito; nome só carregado depois do acerto | MASVS-AUTH-2, MASVS-STORAGE-2 | `feature/revelacao/domain`, `presentation/rever` (E5a, E5b) | unit `rever_acerto_grava_antes_de_devolver`, `rever_falha_ao_gravar_nao_devolve_nome`, `rever_de_outro_grupo_nao_encontrado`; e2e `PinFluxoTest` |
| T26 | Rever → resposta de erro [W2] | I · Detectability (oráculo) | A resposta de PIN errado diz mais que "incorreto, restam N": avisa dígitos certos, distingue "sem PIN" de "PIN errado" para um id sem PIN, ou muda de tempo conforme a posição do erro | 2×2=4 | Medium | Um único formato de erro (`PinIncorreto(restantes)`); confere só com os 4 dígitos (sem feedback por casa); "tem PIN" é público (RN14) e só vem do modelo de leitura; id sem PIN não é tocável na UI, e se a rota for forçada o `Rever` sai para a origem **sem** campo, sem contar tentativa e sem gravar; comparação com `MessageDigest.isEqual` | MASVS-AUTH-2, ASVS V6 (analogia) | `feature/revelacao/domain|presentation` (E5a, E5b) | unit `pin_errado_resposta_unica`, `rever_sem_pin_nao_conta_nem_grava`, `item_sem_pin_nao_e_tocavel` |
| T27 | Criar PIN → palpite informado [W2] | S · Spoofing | PIN previsível (0000, 1234, 1212) ou de data (ano de nascimento, DDMM): quem conhece a pessoa acerta nas primeiras tentativas antes de o bloqueio crescer | 3×2=6 | High (inerente; residual Medium) | D14 = B: o **domínio** recusa os 114 PINs óbvios (4 iguais, sequência de 1 em 1 subindo ou descendo, dois pares repetidos), a UI só mostra a mensagem; o bloqueio (T24) limita a ~21 palpites na 1ª hora; datas e anos **não** são recusados (residual) | MASVS-AUTH-2, ASVS V6.2 (analogia) | `feature/revelacao/domain` (E5a), UI em E5b | unit `pin_facil_recusa_exatamente_114`, `prepararpin_recusa_pin_facil` |
| T28 | Bloqueio como arma [W2] | D · Denial | Um curioso erra de propósito o PIN de Carla até o teto (≈ 8,5 h) e ela não consegue rever na festa | 2×2=4 | Medium | Bloqueio por participante (o de Carla não bloqueia ninguém mais); tempo restante sempre visível; teto contra overflow; o único atalho é refazer o sorteio, com diálogo próprio; erros no PIN de **outra** pessoa (fraude) não se distinguem do esquecimento | MASVS-AUTH-3 (limite) | `feature/grupo/domain` (E5a) | unit `bloqueio_e_por_participante`, `politica_teto_sem_overflow`; residual aceito (RN13) |

## Privacy & security UX — prototype check

| Requirement | Prototype page | OK · GAP |
|---|---|---|
| Aviso na coleta: onde ficam os dados | `inicio.html` ("Sem conta e sem internet: tudo fica só neste aparelho"), `grupo.html` (PrivacyNote dos nomes) | OK |
| Consentimento só onde é a base legal | nenhuma tela de consentimento; correto (art. 4º I, nada coletado) | OK |
| Exclusão dentro do app | `inicio.html?estado=w1` (Começar outro grupo, W1), `grupo.html?estado=apagar` (W2), texto "pares são apagados de verdade" | OK |
| Acesso/exportação de dados | não existe; o dado é do usuário e fica no aparelho | OK (n/a) |
| Racional de permissão | o app não pede permissão | OK (n/a) |
| Login e recuperação sem enumeração | não há conta | OK (n/a) |
| Impostor: quem recebe o celular sabe de quem é a vez | `confirmar.html` ("Passe o celular para Carla Souza", "tocar já conta") | OK |
| Detecção de revelação indevida | `passagem.html` ("Revelou", N de M), `passagem.html?estado=interrompida-*` | OK |
| Nada promete "rever depois" a quem não tem PIN (W1 e caminho sem PIN); só a copy do PIN promete, e sempre junto dele | todas as telas; Known gaps; DESIGN.md nota 12 | OK (vira `StringsTest` em duas partes, ver D6 e E5b) |
| Fone com TalkBack | `confirmar.html` (variante TalkBack) | OK |
| Saída da revelação sem prévia de Voltar, nome some no mesmo quadro | `revelacao.html`, tabela do Voltar na spec | OK |
| Ação destrutiva com foco em Cancelar e texto por caso | `grupo.html?estado=refazer`, `?estado=apagar`, `inicio.html?estado=w1` | OK |
| Restrições auditáveis depois do sorteio (anti-manipulação do organizador) | `grupo.html` mostra só "N duplas" sem abrir a lista (sem chevron) | GAP (não bloqueante) → N2 |
| "Refazer" depois de Concluído exige só um diálogo | `grupo.html?estado=refazer` | GAP (não bloqueante): aceito em D10; o PIN do organizador (S27) é W3 e o PIN de rever da W2 não o substitui |
| Aviso de que sem backup trocar de celular perde os grupos | não há tela de configurações ("tudo fica só neste aparelho" cobre) | OK |
| [W2] Passo *Crie um PIN* opcional, com "Pular" a um toque e consequência dita ("Sem PIN, o nome aparece uma vez só.") | `confirmar.html` (estados `pin`, `pin-parcial`, `pin-pronto`, `pin-facil`, `pin-mostrar`), DESIGN.md tela 8 passo 2 | OK |
| [W2] Campo do PIN: teclado numérico de senha, `password()`, "N de 4 números" sem dígitos, colar desligado, fora do autofill, sem miniatura nem captura | DESIGN.md tela 8 (A11y, Sigilo), nota de implementação 9 (`BasicSecureTextField`) | OK (vira E5c) |
| [W2] PIN fácil de adivinhar recusado (D14 = B, 114 combinações) com mensagem sem culpa | DESIGN.md tela 8, "Esse PIN é fácil de adivinhar. Tente outro." | OK (a regra mora no domínio, E5a; a tela só mostra a mensagem) |
| [W2] Anos e datas (1987, 0512) **não** são recusados | DESIGN.md tela 8 e o exemplo "1987" do protótipo `rever.html` | GAP (não bloqueante): ver residual T27; sugestão ao designer: trocar o PIN de exemplo do protótipo por um não datável e acrescentar à linha de apoio "Evite datas." (copy, sem custo) |
| [W2] Rever: errado com "Faltam N tentativas", bloqueio com contagem, "Esqueci o PIN" explica que só refazer resolve, sem pista sobre o PIN | DESIGN.md tela 15 e `rever.html` | OK |
| [W2] Rever abre por "Revelou · rever com PIN" (Passagem, Grupo sorteado e **Concluído**) e não existe item tocável sem PIN | DESIGN.md telas 3, 7, 15 | OK |
| [W2] Refazer e Apagar avisam que os PINs deixam de valer / somem | DESIGN.md tela 11 e tela de Apagar | OK |
| [W2] `TelaSegura` cobre o passo do PIN e o Rever inteiro; sair no passo do PIN não deixa nada guardado e sem aviso | DESIGN.md tela 8, 13, 15; Voltar do sistema | OK |
| [W2] Item "Revelou · rever com PIN" torna público quem criou PIN (RN14) | DESIGN.md tela 7 | OK (por desenho; ver Assumptions) |

Nenhum BLOCKER no design nem na arquitetura: nenhuma rota reexibe o nome, nenhuma copy promete rever, nenhum dado vai a log. As lacunas abaixo da linha de BLOCKER viraram checks e stubs.

## Security acceptance checks

Cada bloco é copiado pelo tech-lead para os tasks do componente. Ids de componente = ids do split do architect (TASK-004 Report), mais N1–N3 propostos aqui. Testes em `app/src/test/...` (unit) ou `app/src/androidTest/...` (e2e).

### O1 Harness e análise estática (repo `.`) — security: true (muda a marca do architect: toca dependências)
- [ ] `gradlew check` falha se o manifesto mesclado de **debug ou release** declarar `INTERNET`: tarefa `verificarSemInternet` + `VerificarSemInternetTest` com manifesto de fixture que contém a permissão e precisa reprovar (T9, MASVS-NETWORK-1).
- [ ] Teste do manifesto mesclado de release (`ManifestoMescladoTest`, lê `build/intermediates/merged_manifests/release/**`): só `uses-permission` = `${applicationId}.DYNAMIC_RECEIVER_NOT_EXPORTED_PERMISSION`; só `MainActivity` exportada (mais o receiver do `profileinstaller` protegido por `DUMP`, se existir); sem `<data>`/`VIEW`/`SEND` em intent-filter; sem `android:debuggable="true"`; `allowBackup="false"` (T5, T9, T18, MASVS-PLATFORM-1).
- [ ] detekt em `config/detekt/detekt.yml` com `ForbiddenImport`/`ForbiddenMethodCall` para `android.util.Log`, `println`, `print`, `printStackTrace`, `System.out`, `System.err`, `java.net.*`, `javax.net.*`, `android.net.*`, `android.webkit.*`, `android.speech.tts.*` em `src/main`; `.\gradlew.bat detekt` verde (T6, T9).
- [ ] Lint com `warningsAsErrors` e **sem** `disable` das checagens de segurança (`AllowBackup`, `ExportedContentProvider`, `ExportedReceiver`, `ExportedService`, `UnsafeIntentLaunch`, `HardcodedDebugMode`, `SetJavaScriptEnabled`, `TrustAllX509TrustManager`, `UnspecifiedImmutableFlag`); toda supressão cita o id da task: `.\gradlew.bat lint` → 0 (MASVS-PLATFORM-1).
- [ ] Robolectric, Roborazzi, ui-test, junit e detekt só em `testImplementation`/`androidTestImplementation`/`debugImplementation`: `.\gradlew.bat :app:dependencies --configuration releaseRuntimeClasspath` não lista nenhum deles nem biblioteca de rede, analytics, crash reporting ou anúncio (T9, T20).
- [ ] `build.gradle.kts` não define `signingConfigs` com senha literal; leitura só de `local.properties`/ambiente (T20).

### N1 Cadeia de suprimentos e varredura local (repo `.`, devops, depois de O1)
- [ ] `gradle/verification-metadata.xml` com SHA-256 commitado; `.\gradlew.bat --dependency-verification=strict assembleDebug` passa e falha se um hash for alterado em fixture (T20, MASVS-CODE-3).
- [ ] Lockfiles do Gradle (`dependencyLocking`) commitados; `osv-scanner` sobre eles roda com **0** vulnerabilidades altas/críticas com correção disponível (hoje: `SKIPPED (no lockfile found)`) (T20).
- [ ] `gradle-wrapper.properties` com `distributionSha256Sum`; `gradle/wrapper/gradle-wrapper.jar` com hash registrado (T20).
- [ ] `.gitignore` cobre `*.jks`, `*.keystore`, `*.p12`, `keystore.properties`; `gitleaks detect` (histórico inteiro) → 0 (T20).
- [ ] Script `scripts/seguranca.ps1` (ou documento no repo) roda `gitleaks`, `osv-scanner` e `semgrep --config p/default` localmente e imprime uma linha por ferramenta; ferramenta ausente = `NOT RUN (ausente)`, nunca verde.
- [ ] SBOM CycloneDX gerado pelo build se o plugin for compatível com AGP 9 e configuration cache; senão o lockfile é o inventário e a incompatibilidade é registrada em `## Gotchas`.

### D2 Esqueleto: manifesto, `core/ui`, `core/storage`, `ArquiteturaTest` (repo `.`) — security: true
- [ ] `ManifestoTest`: `android:allowBackup="false"`; `<uses-permission android:name="android.permission.INTERNET" tools:node="remove"/>` presente; `MainActivity` é o único componente com `exported="true"` e só tem `MAIN`/`LAUNCHER` (T5, T9, T18).
- [ ] `RegrasDeBackupTest` lê os dois XML: `data_extraction_rules.xml` tem `<exclude>` para **todos** os domínios documentados (`root`, `file`, `database`, `sharedpref`, `external`, `device_root`, `device_file`, `device_database`, `device_sharedpref`) em `<cloud-backup>` **e** `<device-transfer>`; `backup_rules.xml` exclui todos; nenhum `<include>` (T5, MASVS-STORAGE-2).
- [ ] `TelaSegura` (Robolectric): compor liga `FLAG_SECURE` em `window.attributes.flags`; sair da composição desliga; **contagem de referências**: duas `TelaSegura` sobrepostas numa transição mantêm a flag até a última sair (`tela_segura_conta_referencias`); no SDK 35+ define `contentSensitivity = SENSITIVE`; a view hospedeira tem `importantForContentCapture` e `importantForAutofill` = `NO_EXCLUDE_DESCENDANTS` (T1, T11). Se o Robolectric da W0 não cobrir SDK 35, o item de `contentSensitivity` fica `NOT RUN` com motivo.
- [ ] `AoSairDoPrimeiroPlano`: ON_STOP chama o callback; com `isChangingConfigurations` (`ActivityScenario.recreate()`) **não** chama (`parar_esconde`, `recreate_nao_esconde`) (T7).
- [ ] `MainActivity` define `importantForAutofill = NO_EXCLUDE_DESCENDANTS` na janela (o app não tem login) (T11).
- [ ] `ArquiteturaTest` (varre `src/main`): sem `android.util.Log`, `println`, `print(`, `printStackTrace`, `System.out/err`, `java.net`, `javax.net`, `android.net`, `okhttp3`, `android.webkit`, `android.speech.tts`; sem `navDeepLink`/`deepLinks`; sem `SelectionContainer`, `ClipboardManager`, `ClipData`, `Toast`, `NotificationManager` em `feature/revelacao`; `presentation` não importa `GrupoCompleto`, `SorteioSelado`, `ResultadoSorteio` (T6, T9, T10, T18, T19).
- [ ] `AppNavHost`: Intent para `MainActivity` com os extras de deep link do Navigation (`android-support-nav:controller:deepLinkIds`/`deepLinkExtras`) apontando para `Vez` (e, na W2, `Rever`) continua em `Inicio` (`intent_com_extras_de_navegacao_continua_em_inicio`) (T18).
- [ ] `DocumentStore` com `okio FakeFileSystem`: falha de escrita deixa o documento antigo intacto; arquivo corrompido → documento vazio, sem exceção na abertura; nenhum `.tmp` sobra (T15).
- [ ] Todo `toString()` de tipo secreto declarado no esqueleto é redigido (teste reutilizável `assertToStringRedigido(obj, vararg segredos)`) (T6).

### D3 Design system: tema e componentes base (repo `.`) — UI CHECKS (`security_spec`), sem `security: true`
- [ ] Preset de campo de nome (`AmigoTextField` para nome de grupo, participante, editar nome): `KeyboardOptions(autoCorrectEnabled = false, capitalization = Words)`; o campo não define `contentType`/autofill; aplicar `IME_FLAG_NO_PERSONALIZED_LEARNING` se a versão do Compose fixada permitir, senão registrar em `## Gotchas` (T-privacidade do teclado; MASVS-STORAGE-2). Teste: `campo_de_nome_desliga_autocorrecao`.
- [ ] Fontes Righteous e Lexend em `res/font/` com SHA-256 igual ao de `docs/design/TASK-002/fonts/`, textos OFL em `app/src/main/assets/licenses/`; sem `fontProviderAuthority`/`ui-text-google-fonts` (fonte baixável = rede) (T9, T20).
- [ ] Nenhum componente do design system usa `SelectionContainer` (T10).
- [ ] Snapshots/screenshots e fixtures usam só nomes fictícios (Ana, Beto, Carla Souza).

### D4 Componentes de destaque: `Raspadinha` (repo `.`) — security: true
- [ ] Com `content == null`: `onAllNodesWithText(sentinela).assertCountEquals(0)` e a árvore de semântica impressa (`printToString`) não contém o texto, `contentDescription` nem `stateDescription` do conteúdo (`raspadinha_sem_conteudo_nao_expoe_nada`) (T12).
- [ ] `onFirstTouch` dispara **exatamente uma vez** para N `pointerDown`, para N toques em "Revelar sem raspar" e para a ação de acessibilidade, em qualquer combinação (`primeiro_toque_dispara_uma_vez`) (T16).
- [ ] Película com alfa 1 e sem apagar enquanto `content == null` (teste de pixels com `captureToImage` ou Roborazzi: nenhum pixel do conteúdo-sentinela antes de `content` existir) (T2, T12).
- [ ] O componente não usa `rememberSaveable` nem recebe o texto do segredo como parâmetro de estado; só `content: @Composable` (T4).

### D5 Grupo: domínio e dados (repo `.`) — security: true
- [ ] `GrupoModeloDeLeituraTest`: por reflexão, `Grupo` e todos os tipos alcançáveis a partir dele não têm campo de pares, seed, `SorteioSelado`, `CredencialPin`, `TentativasPin`, `MarcaMonotonica` nem `ByteArray`; `Sorteado(revelados, comPin)` e `Concluido(comPin)` só carregam ids; `observarGrupos`/`observar` só devolvem `Grupo` (T4, T21, ADR-4, ADR-13).
- [ ] `toString()` redigido: `SorteioSelado`, `GrupoCompleto` (inclusive aninhado), `CredencialPin`, `TentativasPin`, `MarcaMonotonica` e o DTO do documento com nome sentinela "Zé Segredo", seed `123456789` e credencial de bytes sentinela não contêm nome, id, seed, par, hash, sal nem Base64 (`toString_nao_vaza`); `equals` de `CredencialPin` é por conteúdo (T6, T21).
- [ ] Falha de gravação (`IOException` injetada) vira `FalhaAoSalvar`; `toString()` e `stackTraceToString()` do erro não contêm nomes, seed nem pares (T6, T15).
- [ ] `GeradorDeSeed` usa `java.security.SecureRandom` (`ArquiteturaTest`: `feature/grupo/data` sem `kotlin.random.Random(`, `Random.Default`, `System.currentTimeMillis` para seed); duas seeds seguidas diferem (T13).
- [ ] `SortearGrupo` em grupo já sorteado → `GrupoJaSorteado` e pares/seed inalterados; `AdicionarParticipante`/`EditarParticipante`/`RemoverParticipante` depois do sorteio → `GrupoJaSorteado` (T13).
- [ ] Nome do participante e do grupo: NFC, remove Cc/Cf (U+200B–U+200F, U+202A–U+202E, U+2066–U+2069, `\u0000`), colapsa espaços, 1–40 no domínio; chave de unicidade normalizada ("Ana", "ana ", "Ana​" colidem; "Lúcia" e "Lucia" não) (`nome_com_invisivel_repete_nome_limpo`) (T8, ASVS V5.1).
- [ ] Caso de uso de viabilidade devolve só `Possivel`/`Impossivel(motivo)`, usa seed constante que não é a do grupo, não chama `alterar` (fake repo conta chamadas = 0) e com `Sorteador` falso que devolve `Sucesso` o resultado não carrega pares (`viabilidade_nao_expoe_pares_nem_grava`) (T19).
- [ ] `alterar` concorrente: duas `revelar(mesmoId)` em paralelo → uma `Aplicar` e uma `JaRevelado` (`alterar_concorrente_revela_uma_vez`); falha de gravação deixa `revelados` inalterado (T15, T16).
- [ ] Exclusão (RN11): depois de `excluir(id)` os bytes do arquivo do documento não contêm nomes, ids, seed nem pares do grupo, e nenhum arquivo irmão (`.tmp`) sobra (`arquivo_sem_rastro_apos_excluir`); mesmo teste depois de "Começar outro grupo" (S10) (T17).
- [ ] Ganchos do PIN (W1, só tipos): `SorteioSelado.credenciais`/`tentativas` existem e vêm vazios; `revelar(id, credencial: CredencialPin?)` com `null` grava só o "revelou"; o DTO com `sorteio.pins?`/`tentativas?` faz ida e volta e `v1.json` (sem esses campos) ainda decodifica (T21, T23).
- [ ] Fixture `documento/v1.json` com dados fictícios; documento fora dos domínios de backup: ou em `noBackupFilesDir` ou coberto pelo `RegrasDeBackupTest` (T5).

### D6 Grupo: telas (repo `.`) — UI CHECKS (`security_spec`), sem `security: true`
- [ ] Nenhuma tela/ViewModel/UiState de `grupo.presentation` tem tipo de par, seed ou `AmigoRevelado` (já coberto pelo `ArquiteturaTest`; o revisor confere o diff) (T4).
- [ ] Os três campos de nome (nome do grupo, participante, editar nome) usam o preset de D3; nenhum campo define autofill (T-teclado).
- [ ] `StringsTest.nenhuma_copy_do_w1_promete_rever` (resolve o CONFLICT da spec): varre `res/values/strings.xml`; **nenhuma** string cujo valor, sem acentos e em minúsculas, contenha `rever`, `ver de novo`, `ver novamente`, `ver outra vez`, `consultar depois` ou `voltar a ver` pode existir fora da lista fechada `COPY_COM_PIN` (nomes de recurso, vazia no W1); a lista é um `Set` literal no próprio teste, então acrescentar nela aparece no diff do revisor; na W1 o teste passa com a lista vazia (D2/ADR-7; T3).
- [ ] Diálogo "Sortear agora?" e "Não deu para sortear" nunca mostram par; o motivo da falha só usa nomes (públicos) (design check 1, 5).
- [ ] Diálogo "Começar outro grupo" com foco inicial em "Cancelar" e botão perigo; depois de confirmar, o documento não contém o grupo anterior (usa o teste de D5) (T14, T17).

### D7 Revelação (repo `.`) — security: true
(Atualizado para ADR-14: o destino da vez é `Vez`, com estados Confirmando → Raspadinha → Gravando → Revelado → FalhaAoGravar; `Revelacao` e `ConfirmarIdentidade` não existem como rotas. Onde se lê "destino Revelacao" abaixo, leia o estado Raspadinha em diante do destino `Vez`.)
- [ ] `RevelarAmigo` grava **antes** de devolver `AmigoRevelado`: repositório falso registra a ordem `gravou` → `devolveu`; com gravação falhando devolve `FalhaAoSalvar` e nenhum nome (`revelar_grava_antes_de_devolver`, `falha_ao_gravar_nao_devolve_nome`) (T2, T15, RN6).
- [ ] Segunda chamada para o mesmo participante → `JaRevelado` sem nome; participante de outro grupo ou inexistente → `NaoEncontrado` (`revelar_participante_de_outro_grupo_nao_encontrado`, `revelar_duas_vezes_devolve_ja_revelado`) (T3).
- [ ] ViewModel: dois `onFirstTouch` seguidos chamam `RevelarAmigo` uma vez; um `JaRevelado` tardio não apaga o nome já mostrado (`toque_duplo_chama_uma_vez`) (T16).
- [ ] Antes do primeiro toque o nome não está na composição nem na semântica (`onAllNodesWithText(nome)` = 0; árvore impressa sem o nome) (T12).
- [ ] O destino `Vez` fica dentro de `TelaSegura` a partir da raspadinha: e2e `RevelacaoFluxoTest.flag_secure_so_na_revelacao` — `FLAG_SECURE` ligada em repouso/gravando/revelado e **desligada** em Passagem, no estado Confirmando (W1), Grupo e Fim; a flag só cai depois de o nome sair da composição (ordem verificada com `mainClock.autoAdvance = false`) (T1).
- [ ] "Esconder e passar", Voltar e ON_STOP (`moveToState(CREATED)`): no primeiro quadro seguinte o nome já não está na composição; a pilha não tem `Vez` (`popUpTo(Passagem)`; Fim se N = M); Voltar do sistema nunca devolve o nome (`esconder_voltar_e_parar_removem_nome`) (T4, T7).
- [ ] Rotação (`recreate()`): o nome continua visível e não é recarregado; Home/Recentes e reabertura depois de processo morto simulado (restaurar com `SavedStateHandle` limpo) mostram a Passagem com o banner exato da tela 13 e `Carla já revelou.` quando aplicável, sem compor o nome (T4, T7).
- [ ] Estado salvo: depois de revelar, `onSaveInstanceState` → `Parcel` → bytes não contêm o nome sentinela em UTF-8 nem UTF-16; argumentos de rota (`arguments` e `route`) só têm ids (`estado_salvo_nao_contem_o_nome`) (T4).
- [ ] `AmigoRevelado` e o UiState da revelação têm `toString` redigido; `feature/revelacao` sem `Log`, `Toast`, notificação, `ClipboardManager`, `SelectionContainer`, `Intent` (ArquiteturaTest de D2) (T6, T10).
- [ ] Banner de revelação interrompida só contém o nome de **quem** revelava, nunca o sorteado (teste com sentinela nos dois) e usa o texto exato da spec (T3).
- [ ] Na Confirmação o aviso do fone aparece **só** com TalkBack/exploração por toque ligada (`ShadowAccessibilityManager`) e o aviso "tocar já conta" está sempre presente (T3, T12).
- [ ] Voltar na Revelação tem `BackHandler` sem prévia preditiva (design check 3).
- [ ] `SigiloDaRevelacaoTest` (arquivo próprio, ao lado do `ArquiteturaTest`; ADR-14): `feature/revelacao/presentation/**` não usa `rememberSaveable`, `SavedStateHandle`, `rememberTextFieldState`, `TextFieldState.Saver`, `mutableStateOf` com `Saver` nem `@Parcelize`; `RevelacaoRotas` só tem `Passagem`, `Vez`, `Fim` (e `Rever` na W2) e cada uma só com ids; `RevelarAmigo(..., credencial = null)` é o único caminho da W1 (T4, T22).
- [ ] Demo "tentar trapacear" (F7) como `RevelacaoFluxoTest`: Voltar, Home, girar, fechar e reabrir, voltar pelo histórico → nome nunca reaparece.

### E1 Restrições mútuas + motivo (repo `.`) — UI CHECKS (`security_spec`)
- [ ] A tela de duplas lista só nomes de pares **proibidos**, nunca resultado do sorteio; a viabilidade usa o caso de uso de D5 (T19).
- [ ] Banner de impossível usa o `motivo` do domínio e só nomes; nenhum `Sucesso` na camada de tela (ArquiteturaTest) (T19).
- [ ] Depois do sorteio a tela fica só-leitura (nenhum `close`, nenhum "Marcar") (T13).

### E2 Troca (repo `.`) — UI CHECKS (`security_spec`)
- [ ] Campo "Local" usa o preset de teclado de D3 (o local pode ser um endereço); data, local e valor nunca entram em log nem em `toString` do estado (T6).
- [ ] O resumo do Fim mostra só troca, sem participantes sorteados.

### E3 Grupos salvos (repo `.`) — security: true
- [ ] "Apagar grupo": foco inicial em "Cancelar", botão perigo, sem "Desfazer"; depois de confirmar, o grupo, seus pares, **credenciais de PIN e tentativas** somem: `arquivo_sem_rastro_apos_excluir` rodado pelo caso de uso `ExcluirGrupo` com um grupo cujo `SorteioSelado` já traz `credenciais` e `tentativas` montados no próprio teste (sem esperar E5a); os bytes do arquivo não têm o Base64 do hash e do sal, nem as chaves `pins` e `tentativas` (T14, T17, RN11).
- [ ] Reabrir grupo sorteado só leva à Passagem; nenhuma rota da lista leva a `Confirmar` ou `Revelacao` (`reabrir_sorteado_cai_na_passagem`) (T3).
- [ ] Com dois grupos, `RevelarAmigo(grupoA, participanteDeB)` → `NaoEncontrado` (T3).
- [ ] Cartão e descrição de acessibilidade do grupo não contêm pares (design check 1).

### E4 Refazer sorteio + bloqueio de edição (repo `.`) — security: true
- [ ] `RefazerSorteio`: na mesma `alterar`, seed nova (≠ anterior), pares, `revelados`, **credenciais e tentativas de PIN** zerados; depois, bytes do arquivo sem os pares antigos, sem o Base64 de hash/sal e sem `pins`/`tentativas` (`arquivo_sem_rastro_apos_refazer`, com credencial montada no próprio teste); `comPin` do modelo de leitura volta vazio (T13, T17, RN9, RN10).
- [ ] Refazer num grupo ainda em Montando é recusado; editar a lista depois do sorteio é recusado (`GrupoJaSorteado`) (T13).
- [ ] Diálogo em três variantes (com revelações, ninguém revelou, concluído) com os textos exatos da spec, foco inicial em "Cancelar", botão perigo; "Os PINs criados deixam de valer." só aparece quando o grupo tem ao menos um PIN (T14, design check 7).
- [ ] Depois de refazer, a Passagem mostra "0 de N revelaram" e o Grupo o banner "Sorteio desfeito…" (T13).

### E5a PIN para rever — domínio e dados (repo `.`, W2) — security: true
(Substitui o antigo F1. D2 = B, D14 = B; ADR-13. Tipos de `feature/grupo/domain` e `feature/revelacao/{domain,data}`; sem tela.)
- [ ] **O PIN não protege a 1ª revelação**: o ADR-13 e `SorteioSelado.revelar` nunca exigem PIN para revelar; o teste `pin_nao_e_exigido_na_primeira_revelacao` chama `RevelarAmigo(..., credencial = null)` e tem sucesso (T3, T21).
- [ ] `HasherDePinPbkdf2`: PBKDF2-HMAC-SHA256 com `it = 600_000` (o teste afirma o **padrão**, não só o parâmetro), sal de 16 B vindo de um `SecureRandom` injetado, saída 32 B, `it` gravado na credencial; vetor da RFC 7914 §11 com `it = 1`; dois hashes do mesmo PIN diferem (`sal_unico_por_credencial`); se o laço próprio sobre `Mac("HmacSHA256")` for usado, mesmo resultado e **nunca** menos iterações (T21, MASVS-CRYPTO-1).
- [ ] `ArquiteturaTest` (arquivo em `feature/revelacao/data`): `HasherDePinPbkdf2` contém `MessageDigest.isEqual` e não contém `contentEquals`, `==` entre `ByteArray`s nem `kotlin.random`/`java.util.Random`; nenhuma biblioteca de criptografia nova no `releaseRuntimeClasspath` (sem Bouncy Castle, Argon2, Tink, `security-crypto`) (T21, T20).
- [ ] `Pin.de(texto)`: só 4 dígitos ASCII (`"12 4"`, `"١٢٣٤"` árabe-índico, `"12345"`, `""` → `null`); `toString` e `"$pin"` não contêm os dígitos; `PrepararPin` devolve só a `CredencialPin`; exceções do hasher não carregam o PIN (`stackTraceToString()` sem os dígitos sentinela) (T22).
- [ ] **PIN fácil de adivinhar mora no domínio** (D14): `pin_facil_recusa_exatamente_114` percorre `0000..9999`: recusa exatamente 114 (`0000..9999` de 4 iguais, `0123..6789`, `9876..3210`, `abab` com a ≠ b) e aceita `1987`, `1122`, `1235`, `0102`; `PrepararPin` devolve `PinFacil` e **não** chama o hasher (fake conta 0) (T27).
- [ ] Selagem (RN12): `revelar_sela_credencial_na_mesma_gravacao` (um só `alterar`, repositório falso registra uma gravação); `sem_primeiro_toque_nenhum_pin` (cancelar o `Deferred`/sair antes do 1º toque deixa o documento sem `pins`); `revelar_ja_revelado_nao_troca_credencial` (segunda chamada com outra credencial → `JaRevelado`, hash e sal antigos intactos); não existe função que grave credencial sem `revelar` (reflexão em `SorteioSelado`/`GrupoRepository`) (T23).
- [ ] `PoliticaDeBloqueio` (função pura, tabela de teste): 0, 1, 2 erros → livre com restantes 3, 2, 1; 3 → bloqueado 30 s e, expirado, livre com restantes 3; 4 e 5 → livre com restantes 2 e 1 (só múltiplos de 3 bloqueiam); 6 → 60 s; 9 → 120 s; 12 → 240 s; 33, 36, 300 e `Int.MAX_VALUE` → no teto (30 s × 2^10) sem exceção nem overflow; `agora` = `ultimoErro + espera` → livre; um ms antes → bloqueado (`politica_*`, `politica_teto_sem_overflow`) (T24, T28).
- [ ] Relógio: `ReverAmigo`, `ConsultarRever` e `PoliticaDeBloqueio` só dependem de `RelogioMonotonico`; `ArquiteturaTest`: `feature/revelacao/**` e os arquivos `PoliticaDeBloqueio`/`TentativasDePin` sem `System.currentTimeMillis`, `Instant.now`, `Clock.`, `LocalDateTime`, `ZonedDateTime`, `Date(`, nem a porta `Relogio` (a de parede); `bloqueio_nao_depende_do_relogio_de_parede` com relógio de parede falso saltando ±1 dia: tempo restante igual (T24).
- [ ] `RelogioMonotonicoAndroid` (Robolectric/`ShadowSystemClock`): usa `elapsedRealtime` + `Settings.Global.BOOT_COUNT`; `boot_diferente_recomeca_o_bloqueio_inteiro`: marca de outro boot (ou `BOOT_COUNT` ilegível) com contagem bloqueante → `Bloqueado` com a espera **inteira** a partir de `agora`, regravado em `alterar`; marca de outro boot com contagem não bloqueante (erros 1, 2, 4, 5) não bloqueia (T24).
- [ ] Contagem pessimista: `rever_conta_antes_de_conferir` (o fake do hasher, ao ser chamado, já encontra `erros + 1` persistido); `rever_concorrente_conta_cada_tentativa` (5 `ReverAmigo` errados em paralelo → no máximo 3 chegam a conferir, as demais `Bloqueado`, `erros` final = 3); matar o processo durante o hash (cancelar a coroutine) deixa o erro contado (`rever_morto_no_hash_conta_erro`) (T24).
- [ ] Durante o bloqueio: `pin_certo_durante_bloqueio_continua_bloqueado` (PIN certo → `Bloqueado`, sem nome, hasher com 0 chamadas, `erros` inalterado); tentativa durante o bloqueio não incrementa (T24, T25).
- [ ] Acerto: `rever_acerto_grava_antes_de_devolver` (ordem `zerou erros` → `devolveu Revisto`); `rever_falha_ao_gravar_nao_devolve_nome` (`IOException` no acerto → `FalhaAoSalvar`, sem `AmigoRevelado`, `toString` sem nome); `rever_nao_muda_revelados` (`revelados`, N de M e `atualizadoEm` iguais antes e depois); `AmigoRevelado` e `Revisto` com `toString` redigido (T25, RN13).
- [ ] Isolamento: `rever_de_outro_grupo_nao_encontrado` (grupo A + participante de B); `rever_sem_pin_nao_conta_nem_grava` (id sem credencial → `SemPin`, `tentativas` sem entrada nova, **0** chamadas ao hasher, documento byte a byte igual); `bloqueio_e_por_participante` (erros de A não bloqueiam B); `pin_errado_resposta_unica` (todo PIN errado, inclusive os que acertam 3 dígitos, devolve o mesmo `PinIncorreto(restantes)`; nenhuma API devolve posição ou quantidade de dígitos certos) (T25, T26, T28).
- [ ] `refazer_e_excluir_apagam_pins` (com `credenciais` e `tentativas` montadas no teste; ver E3/E4); fixture imutável `documento/v1-com-pin.json` decodifica e faz ida e volta, `v1.json` continua decodificando; documento depois de revelar com PIN sentinela `2468` (hasher falso devolve bytes fixos) não contém `2468` em UTF-8 nem UTF-16 (`documento_nao_contem_o_pin`) (T17, T21, T22).
- [ ] `HasherDePinMedicaoTest` (androidTest, AVD API 34): hash ≤ 1,5 s; falhar é achado de desempenho, nunca motivo para baixar `it` (T21).
- [ ] `ArquiteturaTest`: `feature/revelacao/domain|data` sem `Log`, `println`, `printStackTrace`; `Pin`/`CredencialPin` fora de qualquer `String.format`/template (grep por `$pin`, `${pin`) (T22).

### E5b PIN para rever — criar na vez, rever e bloqueio na tela (repo `.`, W2) — security: true
(Depende de E5a e E5c. Toca `feature/revelacao/presentation/{vez,passagem,rever}/**`, `RevelacaoGraph.kt` e o slot de relógio falso do `androidTest`.)
- [ ] **O PIN não vive em estado salvável**: `estado_salvo_nao_contem_o_pin` — depois de digitar o sentinela `2468` no passo *Crie um PIN* e no Rever, `onSaveInstanceState` → `Parcel` → bytes não contêm `2468` em UTF-8, UTF-16 nem como `Int`/`CharArray`; `route`/`arguments` só com ids; `SigiloDaRevelacaoTest` (D7) verde com `TextFieldState()` criado no ViewModel (T22).
- [ ] **FLAG_SECURE**: `flag_secure_no_passo_do_pin` (e2e `PinFluxoTest`): ligada no passo *Crie um PIN*, na raspadinha, no cartão revelado e em **todo** o destino `Rever` (digitando, conferindo, errado, bloqueado, revisto); desligada em Passagem, Grupo, Fim e no passo de identidade; ao voltar do passo do PIN para a identidade, a flag só cai depois de o PIN sair da composição (`mainClock.autoAdvance = false`) (T1, T22).
- [ ] **Limpeza**: `pin_apagado_ao_sair` — Voltar para a identidade, ✕, Esconder, ON_STOP (`moveToState(CREATED)`, **não** na rotação) e `onCleared` deixam o `TextFieldState` vazio, a credencial pendente descartada e o `Deferred` cancelado; `pin_em_claro_some_ao_derivar_credencial`: assim que `PrepararPin` termina, o texto do campo é limpo e o ViewModel guarda só a `CredencialPin`; "Tentar de novo" após `FalhaAoGravar` reusa a credencial, não o texto; rotação mantém o estado e **não** zera o contador de erros (que mora no documento) (T7, T22, T24).
- [ ] **Rever só para quem tem PIN**: `item_sem_pin_nao_e_tocavel` (nó "Revelou" sem `onClick`; com PIN: "Revelou · rever com PIN" com `onClick` e rótulo "Ana, já revelou. Toque duas vezes para rever com PIN."); `rever_de_id_sem_pin_sai_para_a_origem` (rota forçada para um id fora de `comPin`: nenhum campo, nenhuma tentativa contada, volta à Passagem ou ao Grupo); `rever_apos_refazer_sai_com_snackbar` ("Os PINs deixaram de valer com o novo sorteio.") (T25, T26).
- [ ] Resposta de erro única: `mensagem_de_pin_errado_igual_para_qualquer_pin` — só "PIN incorreto. Faltam 2 tentativas."/"Falta 1 tentativa."; o campo confere no 4º número, sem cor, vibração ou texto por casa; bloqueado: campo desabilitado, `lock_clock`, "Muitas tentativas. Tente de novo em m:ss", contagem anunciada só no início e no fim (T26, T24).
- [ ] Bloqueio na tela: ao abrir o Rever durante um bloqueio a tela já entra bloqueada com o tempo restante calculado pelo domínio (`RelogioMonotonico` falso no `AmigoOcultoTestApplication`); a contagem usa `delay` virtual e não consulta relógio de parede; `PinFluxoTest`: criar PIN → revelar → rever certo; 3 erros → bloqueado; relógio de parede movido ±1 dia → continua bloqueado; processo "morto" (novo container sobre o mesmo store) → continua bloqueado (T24).
- [ ] Nome do Rever: só depois do acerto gravado; `FalhaAoSalvar` mostra "Não deu para conferir agora. Tente de novo." sem nome; Esconder, Voltar e ON_STOP tiram o nome no mesmo quadro e voltam à origem (Passagem ou Grupo); sem prévia preditiva (`BackHandler`); só com TalkBack ligado aparece o aviso do fone no céu da tela 15 (T25, T12, T1).
- [ ] Nenhum texto de UI, log, `toString` ou `contentDescription` contém o PIN; `feature/revelacao/presentation/**` sem `Log`, `Toast`, `ClipboardManager`, `SelectionContainer`, `Intent` (ArquiteturaTest de D2) (T22).
- [ ] **StringsTest, parte 2 (copy do PIN)**: `copy_de_rever_so_junto_do_pin` — toda string que tem um dos termos de `nenhuma_copy_do_w1_promete_rever` precisa estar em `COPY_COM_PIN` (lista fechada, nomes de recurso) e, exceto as da tela 15 (já dentro do Rever: `rever_subtitulo`, `rever_apoio`), conter a palavra `PIN` (ex.: "Se esquecer, dá para rever com o seu PIN."); e `copy_sem_pin_nao_promete_rever` renderiza Passagem, Grupo sorteado, Fim, a revelação e o banner de interrupção para um grupo **sem** `comPin` e para uma pessoa que tocou em "Pular", e a árvore de semântica inteira não tem nenhum termo (as variantes "com PIN" só aparecem quando a pessoa ou o grupo tem PIN: `variantes_com_pin_so_com_pin`) (T3; resolve o CONFLICT da spec).

### E5c `PinField` no design system (repo `.`, W2, **NEW STUB**) — UI CHECKS (`security_spec`), sem `security: true`
(Componente genérico em `core/designsystem/componentes/`, sem saber de PIN do produto; o design o lista em "Adições" mas nenhuma task do split o possui.)
- [ ] `BasicSecureTextField` com `KeyboardOptions(keyboardType = NumberPassword, autoCorrectEnabled = false, imeAction = Done)`; o `EditorInfo` do campo focado (Robolectric: `onCreateInputConnection`) tem variação `TYPE_NUMBER_VARIATION_PASSWORD` e `IME_FLAG_NO_PERSONALIZED_LEARNING` ligado; se a versão pinada do Compose não permitir o flag, registrar em `## Gotchas` e cobrir por `adb shell dumpsys input_method` no N3 (`pinfield_pede_teclado_de_senha`) (T22).
- [ ] `InputTransformation`: só dígitos, no máximo 4; colar não altera o campo e não há menu copiar/colar nem `ClipboardManager` (`pinfield_ignora_colar`, `pinfield_so_4_digitos`) (T22).
- [ ] Semântica: um só nó com `password()`, rótulo "PIN para rever, opcional", estado "2 de 4 números"; a árvore impressa (`printToString`) não contém nenhum dígito digitado, **nem com** `TextObfuscationMode.Visible` ("Mostrar PIN"); nenhum `contentDescription` com dígitos (`pinfield_semantica_sem_digitos`) (T22, T12).
- [ ] Fora do autofill e do content capture (`importantForAutofill` e `importantForContentCapture` = `NO_EXCLUDE_DESCENDANTS`); sem `contentType` (`pinfield_fora_do_autofill`) (T22, T11).
- [ ] `PinField` não usa `rememberSaveable` nem `rememberTextFieldState`: recebe o `TextFieldState` do chamador (`ArquiteturaTest`) (T22).
- [ ] Estados de erro e desabilitado não alteram a semântica nem anunciam dígitos; tremor desligado com "Remover animações" (T22).

### F2 Duplicar grupo (repo `.`) — UI CHECKS (`security_spec`; o teste é de domínio)
- [ ] `duplicar_nao_copia_sorteio`: o grupo novo não tem pares, seed nem revelados, mesmo se o original estava sorteado (T13).

### F4 Compartilhar detalhes da troca (W3) — security: true
- [ ] O texto é montado no domínio a partir de `Grupo` (sem pares, sem seed, sem revelados, sem lista de participantes) e o teste com sentinelas confirma (`texto_de_compartilhar_nao_contem_segredos`) (T10).
- [ ] `ACTION_SEND` `text/plain` via `createChooser`, sem `EXTRA_STREAM`, sem `FileProvider`, sem extras com ids; o botão só existe na tela do Grupo, nunca na Revelação (T10, MASVS-PLATFORM-1).

### F5 Dica de presente (W3) — security: true
- [ ] Texto livre limitado (≤ 140), com o preset de teclado sem aprendizado; aparece só junto de `AmigoRevelado` (na Revelação e no Rever) dentro de `TelaSegura`, com `toString` redigido e fora de F4 e de logs (T1, T6, T10).

### F6 Som, haptics e animação rica (W3) — UI CHECKS (`security_spec`)
- [ ] Som e haptics não recebem o nome nem o par como parâmetro (mesmo padrão para todos); nenhum `TextToSpeech` (`ArquiteturaTest` de D2) (T12).

### N3 QA: roteiro "tentar trapacear" e evidências no AVD (repo `.`, qa, no fim de W1 e de W2)
- [ ] `adb shell dumpsys package com.cdi.amigooculto | findstr /i "flags="` não mostra `ALLOW_BACKUP`; `adb shell run-as com.cdi.amigooculto ls` falha no build release (não debuggable) (T5, T7).
- [ ] Na revelação, `adb exec-out screencap -p` gera imagem preta na área da janela segura; em Recentes a miniatura é preta (T1).
- [ ] Depois de percorrer o fluxo inteiro com nomes sentinela, `adb logcat -d | findstr <sentinela>` → 0 linhas (T6).
- [ ] `adb shell am kill com.cdi.amigooculto` no meio da revelação e reabrir: Passagem, nunca o nome (T4).
- [ ] `adb shell pm dump com.cdi.amigooculto | findstr permission` não lista `INTERNET` (T9).
- [ ] [W2, TASK-020] Com PIN sentinela `2468` e nomes sentinela: `adb logcat -d | findstr "2468"` → 0 linhas; `adb exec-out screencap -p` no passo *Crie um PIN*, no cartão do Rever e em Recentes → preto; `adb shell dumpsys input_method | findstr /i "inputType imeOptions"` com o campo do PIN focado mostra variação de senha numérica e `NO_PERSONALIZED_LEARNING` (T22, T1).
- [ ] [W2] Bloqueio no AVD userdebug (`adb root`): errar o PIN de outra pessoa 3 vezes → bloqueado; `adb shell settings put global auto_time 0` + `adb shell date <hora de ontem|amanhã>` → continua bloqueado com o mesmo tempo restante; `adb shell am kill` → reabrir mostra o bloqueio; `adb reboot` → o bloqueio recomeça inteiro (30 s); PIN certo durante o bloqueio não revela (T24).
- [ ] [W2] Medida: criar PIN em ≤ 15 s e rever em ≤ 30 s com 3 pessoas; hash ≤ 1,5 s no AVD (O6; T21).

## Residual risk

| T# | Risk left | Why acceptable for this slice | Accepted by (CEO-DECISION) |
|---|---|---|---|
| T2, T12 | Espiar por cima do ombro; TalkBack fala o nome em voz alta | Inerente a um celular que passa de mão em mão; mitigado por aviso e por "tocar já conta" (a espiada fica marcada) | CEO-DECISION 1 |
| T3 | Outra pessoa revela o par de um ausente ou distraído (e, na W2, cria o próprio PIN e passa a rever o par dele); a vítima só descobre porque "Revelou · rever com PIN" não abre com o PIN dela | O PIN de rever nasce na vez e não protege a 1ª revelação (ADR-13); só um PIN antes do sorteio preveniria (podado: duas voltas do celular); detecção existe; refazer conserta ao custo de zerar todos | D10 (já aceito pelo CEO) |
| T14 | Quem segura o celular refaz ou apaga o grupo (inclusive depois de "Concluído") | Diálogo forte e sem desfazer; o PIN do organizador (S27) é W3 e precisa de ADR próprio que leia T14; o PIN de rever da W2 não cobre isto | D10 |
| T13 | Organizador mexe nas restrições ou refaz até gostar do próprio par | Auditoria parcial (contagem de duplas, "0 de N" ao refazer); a lista só-leitura (N2) depende de D9, hoje B (só a contagem) | D9 |
| — | Pares e seed em claro; root, `adb` ou `run-as` num build debug leem o arquivo | ADR-7 opção A: cifrar com Keystore não muda nada para o adversário sem root e acrescenta perda de grupos por invalidação de chave | CEO-DECISION 2 |
| T5 | Trocar de celular ou reinstalar perde os grupos | Consequência assumida do "tudo só no aparelho" | CEO-DECISION 2 |
| — | Serviço de acessibilidade ou overlay malicioso lê/atrapalha a tela mesmo com `FLAG_SECURE` | Malware instalado está fora do modelo | CEO-DECISION 2 |
| T27 | PIN de data (ano de nascimento, DDMM) ou outro palpite que quem conhece a pessoa faria | D14 = B recusa os 114 óbvios; o bloqueio limita a ~21 palpites na 1ª hora (6 rodadas: 30 + 60 + 120 + 240 + 480 + 960 s), ~0,2 % de chance para um PIN uniforme, mais para PIN de data; ampliar a lista para anos (200 combinações) é uma linha no domínio se o CEO quiser | D14 (já decidido) |
| T28 | Curioso trava o PIN de Carla por até ≈ 8,5 h errando de propósito | RN13: bloqueio por pessoa e o tempo aparece; o atalho é refazer o sorteio | aceito pelo produto (RN13, S26) |
| T21 | PIN de 4 dígitos com hash lento (600 k) só atrasa quem copia o arquivo (10⁴ combinações caem rápido em GPU) | Quem lê `files/` (root, `run-as` em debug) já lê os pares em claro: o hash não é a barreira, o armazenamento privado e o backup desligado são | CEO-DECISION 2 (D11) |
| T22 | Espiar o PIN ao digitar (o último dígito aparece por instantes, "Mostrar PIN" é opcional) ou ver por cima do ombro o cartão do Rever | Equivale a T2: quem vê o dedo vê o PIN; o PIN só abre o par dessa pessoa; `FLAG_SECURE` cobre captura | D10 |
| T15 | Processo morto logo depois do primeiro toque: a pessoa fica "revelada" sem ter lido | Janela de milissegundos; W2 "Refazer" resolve | aceito pelo ADR-7 (RN6/D4) |

## Assumptions

- O produto é de uso doméstico e não econômico, sem acesso do desenvolvedor aos dados: LGPD art. 4º I afasta a aplicação ao usuário e o desenvolvedor não é controlador nem operador. Se o CEO distribuir em loja, valem política de privacidade e formulário "nenhum dado coletado" (CEO-DECISION 3).
- Builds debug não são distribuídos. Distribuição, assinatura de release e o nome do canal ficam fora deste modelo e são do CEO; a chave de assinatura nunca entra no repositório.
- Android com minSdk 26: aparelhos com Android 8 a 10 não recebem mais patches; `FLAG_SECURE` funciona desde a API 1, `setContentSensitivity` só da 35.
- Linhas descartadas por Low (≤ 2): auto-complete do teclado aprendendo nomes de terceiros (T-teclado, impacto 1 porque a lista de nomes não é segredo); inferência de relações pela lista de duplas (por desenho do produto O4); alvo de screenshots do repositório com nomes reais (cobertos por regra de nomes fictícios).
- Varredura feita em 2026-11-26 sobre o repo como está: `gitleaks` 0 achados; `osv-scanner` SKIPPED (sem lockfile; N1 resolve); `semgrep` 4 achados, todos sem ação: `exported_activity` na `MainActivity` launcher (falso positivo, exige `exported="true"`) e `insecure-object-assign` em `docs/design/**/proto.js` (protótipo, não vai no APK); `trivy` 0.
- Sorteio com seed de 64 bits: não é um oráculo para quem só conhece o próprio par (2^60 candidatos restantes); para n ≥ 21 nem toda permutação é alcançável por uma seed de 64 bits, o que é questão de equidade, não de sigilo.
- A tela de revelação interrompida precisa de um sinal persistente ("quem saiu e se já tinha tocado") que o ADR-3 não descreve; não é segredo (id público + booleano) e não vira check de segurança, mas o architect deve registrar onde mora.
- PIN (ADR-13/14): 4 dígitos têm 10 000 combinações; o que o protege é o bloqueio (T24) e o armazenamento privado, não o custo do hash. Por isso a avaliação de força é **por tentativas permitidas**, não por entropia: ~3 palpites por rodada, rodadas de 30 s dobrando até ≈ 8,5 h. Mudar para 6 dígitos é troca de um parâmetro (ASSUMPTIONS do produto).
- "Quem tem PIN" é público (RN14, lista "Revelou · rever com PIN"): revela só quem escolheu não criar um; não é segredo e não há como esconder sem tirar a função da lista. O PIN em si e a existência de tentativas erradas além de "restantes"/"bloqueado até" não são mostrados.
- `Settings.Global.BOOT_COUNT` (API 24+, sem permissão) não é alterável pelo usuário sem root; leitura ilegível é tratada como "outro boot" (bloqueio recomeça inteiro). Reiniciar o aparelho nunca encurta um bloqueio.
- O revisor e o QA usam PINs sentinela fictícios (`2468`); o protótipo usa `1987` como exemplo, que é um ano e não um PIN recomendável (ver GAP na tabela de UX).
