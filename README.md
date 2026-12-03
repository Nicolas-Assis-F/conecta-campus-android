# Conecta Campus 2.0

**O super-app da vida universitária.** Caronas, squads de estudo, mercado, eventos, achados e perdidos e pedidos de ajuda — tudo ao vivo, num só lugar, com um **Copiloto de IA** que escreve seus posts e busca no campus por você, e um sistema de **reputação (karma)** que transforma ajudar em status.

<p>
<img src="docs/screens/onboarding.png" width="200"/>
<img src="docs/screens/home.png" width="200"/>
<img src="docs/screens/carona.png" width="200"/>
<img src="docs/screens/chat.png" width="200"/>
</p>
<p>
<img src="docs/screens/compositor-ia.png" width="200"/>
<img src="docs/screens/copiloto.png" width="200"/>
<img src="docs/screens/perfil.png" width="200"/>
<img src="docs/screens/ranking.png" width="200"/>
</p>
<p>
<img src="docs/screens/seguranca-central.png" width="200"/>
<img src="docs/screens/seguranca-cadastro-motorista.png" width="200"/>
<img src="docs/screens/seguranca-carona-motorista.png" width="200"/>
<img src="docs/screens/seguranca-denuncia.png" width="200"/>
</p>

## O problema

A vida no campus acontece espalhada em dezenas de grupos de WhatsApp: "alguém de carona pro centro?", "vendo calculadora", "perdi minha chave", "quem topa estudar cálculo?". As mensagens se perdem, ninguém sabe quem é confiável e quem ajuda não ganha nada por isso.

## A proposta

Um app nativo Android que organiza **tudo que circula no campus** em módulos com regras próprias, conversa direta entre as pessoas e uma camada de inteligência e gamificação por cima.

| Módulo | O que faz |
|---|---|
| 🙋 **Pedidos de ajuda** | Pedidos com urgência (normal / hoje / urgente), destacados ao vivo para quem pode ajudar |
| 🤝 **Ofertas** | Monitorias, doações, empréstimos |
| 🚗 **Caronas** | Origem → destino, horário de saída com contagem regressiva, vagas, valor por vaga, reserva com 1 toque |
| 📚 **Squads de estudo** | Grupos com lotação, horário e local; vinculados ao modo foco |
| 🛍️ **Mercado** | Venda ou doação de livros, calculadoras, jalecos… |
| 🎉 **Eventos** | Confirmação de presença, lotação, contagem regressiva |
| 🔎 **Achados e perdidos** | Quem achou e quem perdeu se encontram |
| 💬 **Chat** | Conversa 1:1 aberta automaticamente ao responder um post, com respostas rápidas sugeridas pela IA |
| ✨ **Copiloto IA** | Pergunte "tem carona pro centro hoje?" e ele responde com cards reais do campus; se nada servir, transforma a pergunta em publicação |
| ✍️ **Compositor com IA** | Escreva "saindo do terminal norte pro campus amanhã 7h, 3 vagas, 5 reais" → vira uma carona completa (rota, horário, vagas, preço, título, tags) |
| 🏆 **Karma, níveis e ranking** | Calouro → Veterano → Mentor → Lenda do campus, 9 conquistas, pódio dos heróis do campus |
| 🧠 **Modo foco** | Pomodoro (15/25/50/90 min) que rende karma ao concluir |
| 🔔 **Notificações** | Alguém entrou no seu squad, mensagem nova, pedido urgente perto de você |
| 🛡️ **Central de segurança** | 3 níveis de verificação, cadastro de motorista com CNH e veículo, avaliação, denúncia, bloqueio e botão de emergência |

### Segurança: quem dirige e quem embarca é verificado

| Nível | Exige | Libera |
|---|---|---|
| 1 · Conta básica | Conta com e-mail | Ver o campus, pedir ajuda, mercado, eventos, achados |
| 2 · Estudante verificado | E-mail institucional (.edu.br) confirmado + data de nascimento | Entrar em squads e reservar caronas (18+) |
| 3 · Motorista verificado | 18+, CNH válida (dígitos verificadores), categoria B ou superior, dentro da validade, 1+ ano de habilitação, carro e placa | Oferecer caronas |

- **Carona só com motorista verificado**: o botão leva ao cadastro, o compositor (inclusive o da IA) recusa, e as regras do Firebase rejeitam a gravação.
- **Passageiro de carona precisa ser estudante verificado e maior de 18.**
- **Carro e placa na tela** (placa no padrão Mercosul) para conferir antes de entrar, com nota média do motorista.
- **Compartilhar viagem** (motorista, carro, placa, trajeto e horário) e atalho para **190 / 192**.
- **Avaliação de 1 a 5 estrelas**: só quem estava a bordo, depois da saída, uma vez por carona.
- **Denúncia** com motivo (direção perigosa, placa diferente, assédio…) e **bloqueio**: a pessoa some do feed e das conversas e não entra nos seus posts.
- **Dados sensíveis privados**: número da CNH e data de nascimento ficam fora do perfil público; a data de nascimento não pode ser alterada pelo app.

### Diferenciais de produto
- **"Agora no campus"**: carrossel ao vivo com o que é urgente ou começa nas próximas horas.
- **Busca tolerante**: ignora acentos e maiúsculas e ranqueia por relevância (título > tags > corpo).
- **IA que nunca falha**: com chave do Grok usa o modelo da xAI; sem chave ou sem internet cai automaticamente numa IA local em português (regras + regex) que roda no aparelho.
- **Modo demonstração vivo**: dados realistas, chat que responde sozinho e um pedido urgente que "chega" 40 s depois de entrar — perfeito para apresentar sem internet.
- **Design próprio**: tema escuro "midnight + lime" (e tema claro), tipografia Space Grotesk + Plus Jakarta Sans, fundo aurora animado, anéis de progresso, microinterações de toque, cores por módulo.

## Executar

1. Abra a pasta no Android Studio e aguarde o Gradle sincronizar.
2. Rode num emulador/aparelho Android 7.0+ (API 24).
3. Na tela de entrada, toque em **Explorar o campus demo**.

```bash
./gradlew testDebugUnitTest   # testes da IA local, busca, validação e níveis
./gradlew assembleDebug       # APK em app/build/outputs/apk/debug/
```

### Ligar o Grok (opcional)

Crie uma chave em [console.x.ai](https://console.x.ai) e adicione ao `local.properties` (que **não** vai para o Git):

```properties
XAI_API_KEY=xai-...
XAI_MODEL=grok-4.6
```

Sincronize o Gradle e rode de novo. O Perfil e o Copiloto passam a mostrar **Grok · xAI**. Se a API falhar, o app volta para a IA local sem o usuário perceber.

> Para produção, a chave deve ficar num backend (ex.: Cloud Function) que faz a chamada ao Grok — chave embutida no APK pode ser extraída.

### Ligar o Firebase (opcional)

Siga [FIREBASE.md](FIREBASE.md) para configurar e [GUIA_TESTES.md](GUIA_TESTES.md) para instalar, criar contas, administrar pelo console e testar. Sem `app/google-services.json` o app compila e funciona no modo demonstração.

## Arquitetura

```text
app/src/main/java/br/com/conectacampus/
├── model/
│   ├── Models.kt          # CampusItem (modelo único p/ os 7 tipos), Profile, Level, Chat, Notice
│   ├── Rules.kt           # validação, karma, conquistas, busca com relevância
│   └── Safety.kt          # níveis de confiança, CNH, placa, idade, regras de carona
├── ai/
│   ├── CampusAi.kt        # contrato do copiloto: compose / ask / replies
│   ├── LocalAi.kt         # IA offline em português (fallback e modo demo)
│   └── GrokAi.kt          # xAI chat/completions com saída JSON + RAG nos itens do campus
├── data/
│   ├── CampusRepository.kt
│   ├── DemoRepository.kt  # campus simulado e "vivo"
│   └── FirebaseRepository.kt  # Realtime Database com mapeamento manual
└── ui/
    ├── AppViewModel.kt    # sessão, auth, ações, copiloto, foco, preferências
    ├── ConectaCampusApp.kt# navegação, barra flutuante, sheet de criação
    ├── components/        # design system: cards, anéis, aurora, botões, pílulas
    ├── screens/           # Home, Explorar, Detalhe, Compositor, Copiloto, Chat, Perfil, Ranking, Foco…
    └── theme/             # cores, tipografia e formas
```

**Decisões principais**
- **Um modelo para tudo** (`CampusItem` + `ItemKind`): uma coleção no banco, busca e IA unificadas, e novos módulos custam um `enum`.
- **Repositório como contrato**: as telas não sabem se é Firebase ou demo.
- **IA plugável**: `CampusAi` com duas implementações e fallback automático.
- **Estado em `StateFlow`** + Compose; nada de regra de negócio nas telas.

### Dados no Firebase

```text
items/{itemId}                     publicações (participants/{uid} escrito pelo próprio participante)
profiles/{uid}                     perfil público e karma (ranking)
users/{uid}/favorites/{itemId}     salvos (privado)
userThreads/{uid}/{threadId}       caixa de conversas de cada pessoa
messages/{threadId}/{msgId}        mensagens (threadId contém os uids dos dois membros)
notices/{uid}/{noticeId}           notificações
users/{uid}/birthDate              data de nascimento (privada, gravada uma vez)
users/{uid}/blocked/{otherUid}     bloqueios (privado)
driverApplications/{uid}           CNH e carro para análise (privado; aprovação só pelo admin)
ratings/{driverUid}/{itemId_uid}   avaliações de carona
reports/{id}                       denúncias (só escrita; leitura pelo admin)
```

As regras em [firebase-database-rules.json](firebase-database-rules.json) garantem que só motorista aprovado publica carona, que só estudante verificado e maior de 18 reserva vaga, que ninguém se autoaprova como motorista, que só o autor edita o post, que cada pessoa só entra/sai em seu próprio nome (respeitando a lotação), que só os dois membros leem uma conversa e que mensagens não podem ser forjadas.

## Roadmap para o mercado
- Login com e-mail institucional e selo de verificação por universidade (multi-campus).
- Push notifications (FCM) e lembrete de saída de carona.
- Karma calculado no servidor (Cloud Functions) para impedir fraude; painel de moderação para denúncias.
- Verificação de CNH automática (consulta oficial / OCR da foto + selfie) e reconhecimento facial do motorista antes de cada viagem.
- Caronas "só para mulheres" e localização ao vivo durante o trajeto.
- Mapa do campus com pins ao vivo; avaliação após carona/troca.
- Monetização: destaque de eventos para atléticas/CAs, parcerias com cantinas e livrarias.
