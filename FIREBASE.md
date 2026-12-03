# Configuração do Firebase

Reserve aproximadamente 10 minutos. Sem esta etapa o app funciona normalmente no modo demonstração.

## 1. Criar o projeto e cadastrar o app

1. Entre em [console.firebase.google.com](https://console.firebase.google.com/) e clique em **Adicionar projeto** (ex.: `conecta-campus`).
2. Na página do projeto, clique no ícone do Android.
3. Em **Nome do pacote Android**, informe exatamente `br.com.conectacampus`.
4. Baixe o `google-services.json` e coloque em `app/google-services.json`.

O Gradle detecta o arquivo sozinho e ativa o Firebase no próximo build. Ele está no `.gitignore` — não use o arquivo de outro projeto.

## 2. Ativar login por e-mail

**Authentication → Começar → Sign-in method → E-mail/senha → Ativar.**
A recuperação de senha ("Esqueci minha senha") usa o template padrão de e-mail do Firebase.

## 3. Criar o Realtime Database

1. **Realtime Database → Criar banco de dados**, região próxima, modo bloqueado.
2. Aba **Regras**: cole todo o conteúdo de [firebase-database-rules.json](firebase-database-rules.json) e clique em **Publicar**.

O que as regras garantem:
- só usuários logados leem o campus;
- só o autor cria, edita, resolve ou exclui a própria publicação;
- qualquer pessoa entra/sai de um item **apenas em seu próprio nome** e respeitando a lotação;
- conversas só são lidas pelos dois participantes, e ninguém envia mensagem em nome de outro;
- favoritos e notificações são privados;
- **carona só é publicada por motorista com `driverStatus = APPROVED`** (e com 1 a 8 vagas);
- **só estudante verificado entra em carona ou squad**, e **carona exige 18+** (pela data de nascimento privada);
- ninguém se autoaprova: o app só grava `NONE` ou `PENDING`; `APPROVED` só pelo console/admin;
- `studentVerified` só vira `true` com e-mail confirmado e terminado em `.edu` ou `.edu.br`;
- a data de nascimento é gravada uma única vez;
- avaliação só por quem estava a bordo, depois da saída, uma vez por carona;
- denúncias só podem ser criadas, nunca lidas pelo app;
- quem foi bloqueado pelo autor não consegue entrar no post dele.

## 4. Aprovar motoristas

1. O estudante envia o cadastro em **Você → Central de segurança → Quero oferecer caronas**.
2. No console, abra **Realtime Database → `driverApplications/{uid}`** e confira os dados da CNH e do carro.
3. Aprovando, mude **`profiles/{uid}/driverStatus`** para `APPROVED` (ou `REJECTED`).

O console ignora as regras, por isso só a equipe consegue aprovar. Em produção isso vira um painel de moderação ou uma Cloud Function ligada a um serviço de verificação de CNH.

## 5. Verificação de estudante

No cadastro o app envia um e-mail de confirmação. Depois de clicar no link, a pessoa toca **Verificar** na Central de segurança. Só e-mails `.edu.br`/`.edu` sobem para o nível 2.

## 6. Executar e demonstrar

1. **File → Sync Project with Gradle Files** e rode o app.
2. Crie duas contas (em dois emuladores ou celulares).
3. Verifique as duas contas como estudante (e-mail institucional) e informe a data de nascimento.
4. Com a conta A envie o cadastro de motorista e aprove pelo console (passo 4).
5. Com a conta A publique uma carona; com a conta B reserve a vaga — o chat abre para os dois e o karma sobe em tempo real no ranking.

## Problemas comuns

- **"Firebase ainda não configurado"**: o arquivo não está em `app/google-services.json` ou o Gradle não sincronizou.
- **Permission denied**: publique as regras novas (a estrutura mudou na versão 2.0). Ao publicar carona, confira se o motorista foi aprovado; ao reservar, se o passageiro é estudante verificado e informou a data de nascimento.
- **Cadastro falha**: confirme que o provedor E-mail/senha está ativo.
- **Package name diferente**: cadastre exatamente `br.com.conectacampus`.

> Produção: mova o cálculo de karma para Cloud Functions (hoje o cliente incrementa o próprio karma) e a chamada ao Grok para um backend.
