# Guia de testes e administração

Como instalar o app, criar contas, administrar pelo console do Firebase e testar o fluxo completo de caronas com o banco real.

- **Projeto Firebase:** `conecta-campus-d2a0c`
- **Console:** https://console.firebase.google.com/project/conecta-campus-d2a0c

> Para só apresentar, use **Explorar o campus demo** na tela de login. O modo demo funciona offline, já tem dados prontos e não precisa de nada deste guia.

---

## 1. Instalar o app

### Pelo Firebase App Distribution (recomendado)

1. No console, abra **App Distribution → Testers & Groups** e adicione os e-mails de quem vai testar (o seu também).
2. Em **Releases**, abra a versão **2.0 (2)** e clique em **Distribute** para essas pessoas.
3. Cada pessoa recebe um e-mail, aceita o convite e instala o app pelo link no celular. Na primeira vez, o Android pede para permitir instalar apps de fontes desconhecidas.

### Pelo cabo, no computador

```bash
./gradlew assembleDebug
adb install -r app/build/outputs/apk/debug/app-debug.apk
```

### Mandar nova versão

```bash
./gradlew assembleDebug
npx -y firebase-tools@14 appdistribution:distribute app/build/outputs/apk/debug/app-debug.apk \
  --app 1:447758022170:android:2ed3ce69ac54b5e3a303a3 --release-notes "o que mudou" --groups "equipe"
```

Para usar `--groups "equipe"`, crie antes um grupo chamado `equipe` no console. Aumente `versionCode` em `app/build.gradle.kts` a cada versão nova.

---

## 2. Criar conta

1. Abra o app, toque em **Pular** e depois em **Criar conta**.
2. Preencha nome, curso, e-mail e senha (mínimo 6 caracteres). O app já entra no campus real. Ele começa vazio e vai enchendo conforme vocês publicam.
3. O Firebase manda um e-mail de confirmação. Ele pode cair no spam e vem em inglês: "Verify your email".

Toda conta começa no **nível 1 (Conta básica)**, que já permite pedir ajuda, oferecer coisas, vender no mercado, criar eventos e postar achados e perdidos.

### Subir para o nível 2 (Estudante verificado)

Exige e-mail confirmado + data de nascimento.

- **Com e-mail da faculdade (`.edu.br`):**
  1. Clique no link do e-mail.
  2. No app, abra **Você → Central de segurança** e toque em **Verificar**.
  3. Toque em **Informar** e escolha a data de nascimento. Ela não pode ser alterada depois.
- **Com Gmail ou outro e-mail (testes):** o app não deixa a própria pessoa se verificar, então o admin marca no console. Veja o passo 3.2. A data de nascimento é informada no app, igual ao caso anterior.

### Subir para o nível 3 (Motorista verificado)

1. Abra **Você → Central de segurança → Quero oferecer caronas**. Tocar em **+ → Carona** leva para o mesmo lugar.
2. Preencha o cadastro. Para testes, use a CNH `12345678900`, que passa na conferência dos dígitos, a categoria **B**, uma validade futura, carro, cor e a placa `BRA2E19`.
3. Toque em **Enviar para análise**. O status fica **Em análise** até o admin aprovar (passo 3.3).

---

## 3. Console de admin (Firebase)

O console do Firebase é o painel de administração. Ele ignora as regras de segurança, então só quem tem acesso ao projeto consegue aprovar, editar ou apagar.

- **Authentication → Users:** contas, e-mails e o **User UID** de cada pessoa.
- **Realtime Database → Dados:** tudo o que o app grava.

### 3.1 Achar o UID de alguém

Em **Authentication → Users**, a coluna **User UID** tem o código da pessoa. Ele é o `{uid}` usado em todos os caminhos abaixo.

### 3.2 Marcar estudante verificado (contas de teste sem `.edu.br`)

1. Abra **Realtime Database → `profiles` → `{uid}`** e clique no **+** ao lado do uid.
2. Crie a chave `studentVerified` com o valor `true` (booleano, sem aspas).
3. O app atualiza sozinho em poucos segundos. A Central de segurança passa a mostrar o nível 2, desde que a data de nascimento já tenha sido informada.

### 3.3 Aprovar ou recusar motorista

1. Abra **Realtime Database → `driverApplications` → `{uid}`** e confira CNH, categoria, validade, carro e placa.
2. Em **`profiles` → `{uid}` → `driverStatus`**, troque `PENDING` por:
   - `APPROVED` para aprovar. A pessoa vê **Aprovado** e já pode publicar carona.
   - `REJECTED` para recusar.
3. Para manter o registro, mude também **`driverApplications/{uid}/status`** para o mesmo valor.

### 3.4 Ver denúncias

**Realtime Database → `reports`.** Cada denúncia tem quem denunciou (`reporterId`), quem foi denunciado (`targetId`), o motivo, o post (`itemId`) e os detalhes. O app só cria denúncias; só o admin lê.

### 3.5 Punir ou banir

- **Tirar o selo de motorista:** mude `profiles/{uid}/driverStatus` para `REJECTED`.
- **Suspender a conta:** em **Authentication → Users**, abra o menu **⋮** da pessoa e escolha **Disable account**. Ela não consegue mais entrar.
- **Apagar um post:** em **Realtime Database → `items` → `{id}`**, clique no lixo.

### 3.6 Onde fica cada coisa no banco

| Caminho | O que é | Quem lê |
|---|---|---|
| `items/{id}` | publicações (7 tipos), com `participants` | qualquer usuário logado |
| `profiles/{uid}` | nome, curso, karma, nível, motorista, carro, placa | qualquer usuário logado |
| `users/{uid}` | data de nascimento, favoritos, bloqueados | só a pessoa |
| `driverApplications/{uid}` | CNH completa para análise | só a pessoa |
| `ratings/{motorista}/{carona_passageiro}` | avaliações de 1 a 5 | qualquer usuário logado |
| `reports/{id}` | denúncias | só o admin |
| `messages/{conversa}` e `userThreads/{uid}` | chat | só os dois participantes |
| `notices/{uid}` | notificações do sino | só a pessoa |

> `posts` e `users/*/...` antigos, de antes da versão 2.0, podem estar no banco. O app novo não usa `posts` e eles podem ser apagados.

---

## 4. Roteiro de teste completo (2 celulares ou 2 contas)

| # | Quem | Faz | Esperado |
|---|---|---|---|
| 1 | A e B | Criam conta | Entram no campus vazio, nível 1 |
| 2 | A | Toca **+ → Carona** | Vai para o cadastro de motorista (bloqueado) |
| 3 | B | Publica um **Pedido de ajuda** | Aparece na hora no celular de A; B ganha +5 karma |
| 4 | A | Abre o pedido e toca **Eu ajudo** | O chat abre para os dois; B recebe notificação no sino |
| 5 | B | Abre um **Squad** de A sem estar verificado | Botão bloqueado: "Verifique sua conta de estudante" |
| 6 | admin | Marca `studentVerified = true` para A e B (3.2) | Os dois viram nível 2 depois de informar o nascimento |
| 7 | A | Envia o cadastro de motorista | "Em análise" |
| 8 | admin | Aprova A (3.3) | A vê "Aprovado" e o selo 🛡️ |
| 9 | A | Publica uma carona com 3 vagas | O card mostra "🛡️ Verificado"; aparece para B |
| 10 | B | Abre a carona | Vê carro, placa, dicas, compartilhar viagem e 190; toca **Reservar vaga** |
| 11 | A | Toca **Marcar resolvido** na carona (ou espera passar o horário de saída) | B passa a ver o card de avaliação |
| 12 | B | Dá 5 estrelas | A nota de A aparece nos cards; não deixa avaliar de novo |
| 13 | B | Toca a bandeira num post de A e denuncia com bloqueio | Os posts de A somem para B; a denúncia aparece em `reports` |
| 14 | B | Desbloqueia em **Central de segurança → Pessoas bloqueadas** | Os posts voltam |

Teste também uma conta com nascimento abaixo de 18 anos: ela não consegue reservar carona nem enviar o cadastro de motorista.

---

## 5. Problemas comuns

| Sintoma | Causa e solução |
|---|---|
| "Permission denied" ao publicar carona | Motorista não aprovado: veja 3.3 |
| "Permission denied" ao reservar | Passageiro sem `studentVerified` (3.2), sem data de nascimento ou menor de 18 |
| **Verificar** não aparece na Central | O botão só aparece para e-mail `.edu`/`.edu.br`; para outros, use 3.2 |
| Fica em "Em análise" para sempre | Fora do modo demo a aprovação é manual (3.3) |
| Não chega o e-mail de confirmação | Olhe o spam; ele vem de `noreply@conecta-campus-d2a0c.firebaseapp.com` |
| Copiloto mostra "IA local" | O APK foi gerado sem `XAI_API_KEY`; a IA local funciona sem internet |
| Mudei as regras e quero publicar | `npx -y firebase-tools@14 deploy --only database` (precisa de `firebase login`) |
