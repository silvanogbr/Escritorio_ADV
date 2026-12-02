# Ícaro Simão Advocacia — protótipo local

Protótipo navegável do site institucional de Ícaro Simão Advocacia e de um painel demonstrativo. O frontend é HTML, CSS e JavaScript; há também uma API de demonstração em Java, separada do site e sem banco de dados ou integrações externas.

## Abrir no Windows

1. Extraia ou abra a pasta do projeto.
2. Dê duplo clique em `index.html` para abrir no navegador. Não é necessário instalar Java, Node.js, banco de dados ou dependências.
3. Para testar o painel, selecione **Área restrita** no cabeçalho.

**Acesso de demonstração:** usuário `admin` · senha `demo2026`.

A navegação e o formulário local funcionam sem conexão. Os links de WhatsApp e e-mail abrem os aplicativos/serviços correspondentes e precisam de internet ou de um aplicativo configurado; nenhuma mensagem é enviada automaticamente pelo protótipo. Os dados de demonstração ficam no armazenamento local do navegador. Limpe-os nas configurações do navegador para reiniciar a experiência.

## API backend local

O backend é opcional e não está conectado ao frontend. Para executar os endpoints, é necessário um JDK 8 ou superior: dê duplo clique em `backend/iniciar-api.bat`. A API escuta somente em `127.0.0.1:8787`, não acessa a internet e guarda contatos, sessões, agenda e perfis apenas na memória. Os registros são apagados ao encerrar o processo.

Rotas principais: `GET /api/v1/status`, `GET /api/v1/areas`, `GET /api/v1/equipe`, `POST /api/v1/auth/login`, `POST /api/v1/contatos`, `GET /api/v1/admin/resumo` e rotas administrativas para listar, criar e remover contatos, agenda e perfis. Consulte [backend/README.md](backend/README.md) para os métodos, corpos JSON e regras de acesso.

## O que dá para demonstrar

- Página institucional responsiva, com a logo enviada, perfil de Ícaro Simão (OAB/SC 8.090), áreas de atuação informadas e canais de contato.
- Atalhos para WhatsApp e e-mail usando os contatos fornecidos.
- Seletor de tema claro/escuro no cabeçalho e no painel; a preferência fica salva no navegador.
- Formulário com validação de campos e consentimento demonstrativo. O envio registra a mensagem apenas no navegador e permite visualizá-la no painel; não envia e-mail.
- Painel com resumo de contatos, caixa de entrada, agenda com compromissos explicitamente identificados como exemplos e lista de perfis.
- Inclusão e remoção local de compromissos e perfis; os registros não são compartilhados entre dispositivos.
- Aviso de privacidade explicando o comportamento desta demonstração.

## Limites e cuidados antes de qualquer uso real

Este projeto é demonstrativo, não um sistema de produção. A senha está visível no código e serve somente para percorrer a demonstração. A API local tem autenticação demonstrativa em memória, sem persistência, e não implementa controle de acesso seguro, envio de e-mail, agendamento confirmado, backup ou proteção de dados em trânsito e repouso. Os dados do frontend e da API são independentes e não sincronizam entre si.

O nome, número da OAB, contatos, logotipo e áreas de atuação da página pública foram enviados pelo usuário com autorização do responsável para esta demonstração. Confirme os textos finais com o advogado antes de publicar. Os compromissos da agenda são exemplos e não representam agendamentos reais. Não insira dados de clientes nem detalhes de processos nesta demonstração.

Os documentos do projeto divergem sobre o escopo: o DOCX menciona processos abertos e gestão de usuários, enquanto o PDF atualizado enfatiza site institucional, contato e painel administrativo. A consulta de processos foi deixada de fora por envolver dados jurídicos sensíveis e exigir escopo, controles e validação próprios. Confirme com o escritório se ela pertence ao produto.

## Decisão de tecnologia

O frontend segue HTML, CSS e JavaScript para abrir diretamente no Windows. O backend usa Java 8 e o servidor HTTP incluído no JDK, sem bibliotecas externas. A API foi deixada separada para definir as rotas e validar o fluxo sem conectar o site, banco de dados ou serviços externos.

## Próximas decisões com o escritório

1. Revisar a redação final das áreas e do perfil profissional.
2. Definir como, por quem e por quanto tempo os contatos recebidos seriam tratados num sistema real.
3. Confirmar se agenda e painel são necessários e quem pode acessar cada função.
4. Se acompanhamento de processos está no escopo e quais sistemas oficiais e requisitos de segurança seriam aplicáveis.
5. Preparar aviso de privacidade, termos e textos jurídicos para revisão do escritório antes de qualquer publicação.

## Estrutura

- `index.html` — conteúdo e telas do site/painel.
- `styles.css` — identidade visual, responsividade e estados de interação.
- `app.js` — navegação, validação, dados locais e interações demonstrativas.
- `backend/src/.../LocalApiServer.java` — rotas locais e armazenamento temporário em memória.
- `backend/iniciar-api.bat` — compila e inicia a API local.
- `backend/README.md` — contrato das rotas e exemplos de requisição.
- `assets/logo-icaro-simao.png` — logotipo fornecido para o site.
- Ilustração vetorial da balança da Justiça desenhada diretamente em `index.html` para combinar com a identidade visual do destaque.
- `iniciar-demo.bat` — atalho opcional para abrir o site no navegador padrão do Windows.

## Licença

Consulte o arquivo `LICENSE` antes de reutilizar ou distribuir o material.
