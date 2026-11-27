# WAVES — amigo

## W0 — Fundação: build verde, guardrails e esqueleto navegável
goal: o repo compila com análise estática de zero achados, harness de testes em dois níveis e o esqueleto de features (app como orquestrador, navegação tipada, armazenamento, backup desligado, sem INTERNET) pronto para as waves de feature
validates: a pilha escolhida (AGP 9 + Navigation Compose tipada + DataStore/Okio + detekt + Roborazzi + connectedDebugAndroidTest) compõe sem incompatibilidade e os guardrails travam o repo
depends_on_wave: []
exit: no emulador, o app abre num esqueleto com navegação entre os destinos-placeholder; `check`, `assembleDebug` e `connectedDebugAndroidTest` rodam; o manifesto mesclado não tem INTERNET e o backup está desligado
tasks:
  - id: TASK-006  title: harness de testes em dois níveis, detekt, lint warningsAsErrors e verificação de manifesto sem INTERNET  role: devops  stack: android  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  size: M
  - id: TASK-007  title: supply chain — verification-metadata, lockfiles, distributionSha256Sum, .gitignore de keystore e script de varredura local  role: devops  stack: android  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-006]  size: S
  - id: TASK-008  title: esqueleto — Application, AppContainer, AppNavHost, rotas tipadas por feature (RevelacaoRotas = Passagem, Vez, Fim), DocumentStore, slot de RelogioMonotonico falso no AmigoOcultoTestApplication, TelaSegura, manifesto e ArquiteturaTest  role: developer  stack: android  ui: false  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-006]  size: M

## W1 — Cupcake: um grupo do começo ao fim, num celular
goal: o organizador cria um grupo, coloca os nomes, sorteia e passa o celular; cada pessoa raspa a sua revelação uma única vez, e ninguém (nem o organizador) vê o par dos outros; o app retoma de onde parou
validates: O1 o Sorteador acha solução sempre que existe e falha com motivo claro quando não (testes unitários e por propriedade) · O2 nenhuma rota (Voltar, Recentes, reabrir) mostra um nome de novo (demo "tentar trapacear") · O3 a raspadinha é entendida sem instrução em até 5 s
depends_on_wave: [W0]
exit: no emulador, com 5 nomes, criar o grupo, sortear, passar o celular de mão em mão, cada pessoa revela o seu e termina em "todos revelaram"; fechar o app no meio e reabrir retoma; tentar voltar à revelação não mostra o nome
tasks:
  - id: TASK-009  title: Sorteador por busca (rejeição uniforme + emparelhamento exato, determinismo por seed) e SorteadorProvider.criar()  role: developer  stack: android  ui: false  size: M
  - id: TASK-010  title: design system no Compose — tema claro/escuro, tokens sincronizados, fontes embutidas e componentes base  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-008]  size: M
  - id: TASK-011  title: componentes de destaque — raspadinha (arma no primeiro toque), letreiro neon e céu em gradiente  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-010]  size: M
  - id: TASK-012  title: grupo — domínio e dados (modelo, caso de uso, repositório atômico, sorteio selado com ganchos aditivos do PIN: CredencialPin, TentativasPin, comPin; persistência JSON versionada)  role: developer  stack: android  ui: false  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-008]  size: L
  - id: TASK-013  title: grupo — telas de início, novo grupo, participantes e sortear (com motivo da falha) e começar outro grupo  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-012, TASK-010]  size: L
  - id: TASK-014  title: revelação — passagem, destino único Vez (confirmar + raspadinha, ADR-14; RevelarAmigo com credencial opcional), esconder sem volta e fim da rodada  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-012, TASK-011, TASK-010]  size: L
  - id: TASK-015  title: demo "tentar trapacear" com adb no emulador (Voltar, Recentes, captura, processo morto, rotação, backup)  role: qa  size: S

## W2 — Cake: restrições, dados da troca, grupos salvos e PIN para rever
goal: o organizador marca quem não pode tirar quem (casal), registra data, local e valor sugerido, guarda vários grupos, reabre, exclui e refaz o sorteio quando alguém desiste; cada participante pode criar um PIN na sua vez e rever quem tirou depois (D2 = B)
validates: O4 o usuário pensa em restrição como par mútuo e entende o motivo quando o sorteio é impossível · O5 data, local e valor aparecem onde os participantes precisam · O6 quem quer rever cria o PIN em ≤ 15 s e reve em ≤ 30 s sem que isso mate o clima da raspadinha · O7 grupos salvos servem para repetir todo ano
depends_on_wave: [W1]
exit: no emulador, criar um grupo com um casal que não pode se tirar, preencher data/local/valor, sortear e revelar; forçar um sorteio impossível e ver o motivo; reabrir o grupo da lista; refazer o sorteio após uma desistência; criar um PIN na vez, revelar, rever com o PIN; 3 erros de PIN bloqueiam com contagem
tasks:
  - id: TASK-016  title: restrições mútuas na tela de participantes e motivo do sorteio impossível  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security_spec: docs/security/TASK-005/THREAT-MODEL.md  size: M
  - id: TASK-017  title: dados da troca (data, local, valor sugerido) no grupo, editar grupo e resumo no fim da rodada  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security_spec: docs/security/TASK-005/THREAT-MODEL.md  size: M
  - id: TASK-018  title: grupos salvos — lista, reabrir (ausente pendente) e excluir apagando os pares  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  size: M
  - id: TASK-019  title: refazer sorteio (volta à montagem, nova seed, zera revelações) e bloqueio de edição após sortear  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-016]  size: M
  - id: TASK-021  title: PIN para rever — domínio e dados (PrepararPin, HasherDePin PBKDF2 ≥ 600k, bloqueio por RelogioMonotonico, ReverAmigo, regra de PIN fácil D14, campos aditivos v1) — E5a  role: developer  stack: android  ui: false  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  size: M
  - id: TASK-022  title: PinField no design system (campo de PIN de senha, semântica sem vazar) — E5c  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security_spec: docs/security/TASK-005/THREAT-MODEL.md  size: S
  - id: TASK-023  title: PIN para rever — criar na vez, "rever com PIN" na Passagem e no grupo sorteado/concluído, tela Rever com tentativas e bloqueio — E5b  role: developer  stack: android  ui: true  design_spec: docs/design/TASK-003/DESIGN.md  security: true  security_spec: docs/security/TASK-005/THREAT-MODEL.md  depends_on: [TASK-021, TASK-022, TASK-018]  size: L
  - id: TASK-020  title: demo "tentar trapacear" do cake — excluir, refazer, reabrir, restrições, adivinhar PIN de outro, mover o relógio, matar o app bloqueado, rever em ≤ 30 s  role: qa  depends_on: [TASK-018, TASK-019, TASK-023]  size: M
