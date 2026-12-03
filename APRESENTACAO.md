# Roteiro de apresentação — 6 minutos, 3 pessoas

O painel completo, com prints, está em `docs/apresentacao.html`. Use o **modo demonstração**: funciona offline e tem dados prontos.

## Pessoa 1 — Problema e produto (1 min)

> "A vida no campus acontece em 30 grupos de WhatsApp. Carona, material, item perdido, evento: tudo se perde, ninguém sabe quem é confiável e quem ajuda não ganha nada. O Conecta Campus junta tudo num app só, ao vivo, com IA, reputação e verificação de segurança."

1. Onboarding → **Explorar o campus demo**.
2. Home: anel de nível e karma, grade de módulos, carrossel **Agora no campus**.

## Pessoa 2 — Demo das funções (2 min)

1. **Copiloto**: "Tem carona pro campus hoje?" → cards reais.
2. **+ → Escrever com IA**: `saindo do terminal norte pro campus amanhã 7h, tenho 3 vagas, 5 reais cada` → **Organizar com IA**. Mostre o aviso amarelo: **"Só motoristas verificados oferecem carona"**. Toque em Publicar: o app recusa.
3. **Carona do João** → mostre o selo, a nota ★ 4.9, o **Chevrolet Onix prata, placa RIO2A18** e as dicas de segurança → **Reservar vaga** (+10 karma) → o chat abre e o João responde sozinho.
4. Depois de ~40 s chega um pedido urgente e o sino acende.

## Pessoa 3 — Segurança e técnica (2,5 min)

1. **Você → Central de segurança**: os 3 níveis. Alex é nível 2 (estudante verificado, 23 anos).
2. **Quero oferecer caronas**:
   - digite a CNH `12345678901` → "dígitos verificadores não conferem";
   - corrija para `12345678900` → "número válido";
   - categoria **A** → "só moto"; troque para **B**;
   - validade, carro, placa `BRA2E19` (aparece a placa Mercosul) e a declaração;
   - **Enviar** → "em análise" → aprovado em ~4 s.
3. Volte em **+ → Carona**: agora o formulário abre.
4. **Sino → "Como foi a carona com Maria?"** → 5 estrelas → a nota dela muda de 30 para 31 avaliações.
5. Na carona do João, toque na **bandeira** → denúncia com motivo e bloqueio → as publicações dele somem.

> "Tudo isso não é só tela: as regras do Firebase repetem cada verificação no servidor. Só motorista aprovado grava carona, só maior de 18 verificado reserva, ninguém se autoaprova, avaliação só de quem estava a bordo. O número da CNH e a data de nascimento ficam em área privada."

> "Tecnicamente é Android nativo, Kotlin e Jetpack Compose. Um modelo único cobre os 7 tipos de publicação. O repositório tem duas implementações, Firebase e campus simulado, e a IA também: Grok quando há chave, IA local em português quando não há. São 21 testes automatizados, 9 só de segurança."

## Fechamento (30 s, qualquer pessoa)

> "Próximos passos: verificação de CNH automática com a consulta oficial e selfie, localização ao vivo durante a carona, caronas só para mulheres e multi-campus. A receita vem de destaque de eventos para atléticas e parcerias com o comércio do entorno."

## Perguntas prováveis

**Como vocês sabem que a CNH é verdadeira?** O app confere os dígitos verificadores, a categoria, a validade e o tempo de habilitação. A confirmação de que o documento existe é feita por uma pessoa da equipe (no console). Em produção, integração com a consulta oficial (Serpro) e foto + selfie.

**E se a pessoa mentir a idade?** A data de nascimento só pode ser gravada uma vez. Para motorista, ela é conferida com a CNH. Para passageiro, vale o e-mail institucional verificado.

**Menor de idade pode usar?** Pode usar squads, mercado, eventos e pedidos. Carona, não: nem como motorista nem como passageiro.

**O que acontece com quem é denunciado?** A denúncia vai para a moderação (o app só consegue criar, não ler denúncias). Quem denunciou pode bloquear na hora.

**Por que um modelo só para tudo?** Sete módulos numa coleção: uma busca, uma regra de segurança, um contexto para a IA.

**E se a IA errar?** Ela só preenche o formulário; a pessoa revisa. E nem a IA consegue publicar carona por quem não é motorista.

**A chave do Grok?** Fica em `local.properties`, fora do Git. Em produção iria para um backend.
