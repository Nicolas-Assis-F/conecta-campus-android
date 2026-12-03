# Roteiro de apresentação — 5 minutos

## 1. Problema — 30 s

> "A vida no campus acontece em 30 grupos de WhatsApp. Carona, material, item perdido, evento — tudo se perde. E quem ajuda não ganha nada por isso. O Conecta Campus junta tudo num app só, ao vivo, com IA e reputação."

## 2. Demo — 3 min (modo demonstração, funciona offline)

1. **Onboarding** → **Explorar o campus demo**.
2. **Home**: mostre o anel de nível e o karma, o grid de módulos e o carrossel **Agora no campus** (a carona sai em 25 min, contagem ao vivo).
3. **Copiloto**: toque em "Pergunte ao campus…" → "Tem carona pro campus hoje?". Ele responde com cards reais. Pergunte algo que não existe ("alguém tem violoncelo?") → **Transformar em publicação**.
4. **Compositor com IA**: no **+** → **Escrever com IA**, digite
   `saindo do terminal norte pro campus amanhã 7h, tenho 3 vagas, 5 reais cada` → **Organizar com IA**. Mostre rota, horário, vagas, preço e prévia preenchidos. Publique (+5 karma, conquista "Carona amiga" desbloqueada).
5. **Carona do João** → **Reservar vaga** (+10 karma) → o chat abre e o João responde sozinho; mostre as **respostas rápidas** da IA.
6. Volte para a Home: depois de ~40 s chega um **pedido urgente ao vivo** e o sino de notificações acende.
7. **Perfil**: conquistas, minhas publicações, troca para tema **claro**. **Ranking** com pódio. **Modo foco** com o timer.

## 3. Técnica — 1 min

> "É Android nativo em Kotlin com Jetpack Compose. Um único modelo de dados cobre os 7 tipos de publicação, o que deixa banco, busca e IA unificados. As telas falam com uma interface de repositório que tem duas implementações: Firebase Realtime Database e um campus simulado. O Copiloto também é uma interface: usa o Grok da xAI quando há chave e cai numa IA local em português quando não há — o app nunca fica sem resposta. As regras do banco garantem que só o autor edita o post, que cada um só entra em seu próprio nome respeitando a lotação, e que só os dois participantes leem uma conversa."

Arquivos para mostrar: `model/Models.kt`, `ai/LocalAi.kt`, `ai/GrokAi.kt`, `data/CampusRepository.kt`, `firebase-database-rules.json`, `ui/screens/HomeScreen.kt`.

## 4. Fechamento — 30 s

> "O próximo passo é multi-campus com e-mail institucional verificado, push notifications e karma calculado no servidor. A monetização vem de destaque de eventos para atléticas e parcerias com o comércio do entorno."

## Perguntas prováveis

**Por que um modelo só para tudo?** Sete módulos com uma coleção: uma busca, uma regra de segurança, um contexto para a IA. Novo módulo = novo valor no `enum`.

**E se a IA errar?** Ela só preenche o formulário; a pessoa revisa antes de publicar. No Copiloto, o Grok recebe só os itens reais e o app descarta ids inventados.

**E a chave do Grok?** Fica em `local.properties`, fora do Git. Em produção iria para um backend.

**Funciona offline?** O modo demonstração e a IA local funcionam 100% offline.
