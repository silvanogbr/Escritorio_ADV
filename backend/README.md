# API local de demonstração

Este módulo define os caminhos e as responsabilidades que poderão ser conectados ao site em outra etapa. Ele é executável localmente, mas **não está conectado ao frontend**, a banco de dados ou a serviços externos.

## Execução

1. É necessário ter um JDK 8 ou superior.
2. Execute `iniciar-api.bat`.
3. A API escuta somente em `http://127.0.0.1:8787/api/v1`.
4. Mantenha a janela aberta enquanto usa a API; `Ctrl+C` encerra o servidor.

O servidor é vinculado ao endereço de loopback (`127.0.0.1`), portanto não aceita conexões de outros computadores da rede. Nenhum pacote ou dependência externa é baixado.

## Rotas

| Método | Caminho | Acesso | Responsabilidade |
| --- | --- | --- | --- |
| GET | `/status` | Público local | Informa estado e modo de armazenamento. |
| GET | `/areas` | Público local | Lista áreas de atuação. |
| GET | `/equipe` | Público local | Retorna perfis profissionais do protótipo. |
| POST | `/auth/login` | Público local | Cria sessão demonstrativa em memória. |
| GET | `/auth/session` | Bearer | Verifica sessão administrativa. |
| POST | `/auth/logout` | Bearer opcional | Encerra a sessão demonstrativa. |
| POST | `/contatos` | Público local | Valida e registra solicitação em memória; não envia e-mail. |
| GET | `/admin/resumo` | Bearer | Retorna contagens de contatos, compromissos e perfis em memória. |
| GET | `/admin/contatos` | Bearer | Lista mensagens recebidas durante a execução. |
| DELETE | `/admin/contatos/{id}` | Bearer | Remove uma mensagem da memória. |
| GET | `/admin/agenda` | Bearer | Lista compromissos em memória. |
| POST | `/admin/agenda` | Bearer | Valida e cria um compromisso demonstrativo. |
| DELETE | `/admin/agenda/{id}` | Bearer | Remove um compromisso da memória. |
| GET | `/admin/equipe` | Bearer | Lista perfis da equipe. |
| POST | `/admin/equipe` | Bearer | Cria perfil em memória. |
| DELETE | `/admin/equipe/{id}` | Bearer | Remove perfil da memória. |

Os caminhos acima usam o prefixo completo `/api/v1`; por exemplo: `GET http://127.0.0.1:8787/api/v1/status`.

## Formato dos dados

Todos os corpos de requisição são JSON. Por exemplo, entrar no painel:

```json
{
  "usuario": "admin",
  "senha": "demo2026"
}
```

A resposta traz um token demonstrativo. Envie-o nas rotas administrativas pelo cabeçalho `Authorization: Bearer <token>`.

Criar contato:

```json
{
  "nome": "Pessoa de demonstração",
  "email": "pessoa@example.com",
  "telefone": "",
  "assunto": "Direito Civil",
  "mensagem": "Solicitação de exemplo",
  "consentimento": true
}
```

Criar compromisso:

```json
{
  "titulo": "Reunião de demonstração",
  "data": "2026-11-20",
  "hora": "10:30",
  "responsavel": "Ícaro Simão"
}
```

## Limites desta versão

- Os registros existem apenas na memória do processo e são apagados quando o servidor é encerrado.
- A conta `admin` / `demo2026` é fixa e serve apenas para a demonstração. Não representa autenticação segura.
- Não há banco de dados, envio de e-mail, notificações, integração com WhatsApp, consulta de processos ou conexão externa.
- O formulário de contato registra a mensagem somente na memória da API e informa que nenhum e-mail foi enviado.
- O backend ainda não foi conectado ao site. As telas atuais continuam usando o comportamento local do navegador.
- Não use dados reais de clientes nesta API.

Os arquivos Java definem rotas, validação básica e respostas JSON como ponto de partida para substituir a memória por armazenamento e autenticação reais após a definição do escopo.
