# Aesthetics Platform — frontend

Aplicação React com Vite. O login encaminha cada conta à área correspondente.

## Desenvolvimento local

Na raiz do repositório, com Docker Desktop e JDK 21:

```powershell
docker compose up -d --wait postgres
.\mvnw.cmd "-Dspring-boot.run.profiles=local-postgres" spring-boot:run
```

O perfil `local-postgres` usa as mesmas variáveis `POSTGRES_DB`, `POSTGRES_USER` e `POSTGRES_PASSWORD` do `.env` usado pelo Compose. Veja a [configuração do banco](../README.md#postgresql-com-docker-compose).

Em outro terminal, na pasta `frontend`:

```powershell
npm.cmd ci
npm.cmd run dev
```

Acesse [http://localhost:3000](http://localhost:3000). A API fica disponível na porta 8080 e usa os dados persistidos no PostgreSQL.

## Fluxo de ponta a ponta

1. Entre com a conta `SUPER_ADMIN`. Na administração, cadastre o estabelecimento e o dono. Copie o link do convite e compartilhe-o em privado. O link vence em 24 horas e é invalidado após o uso ou a emissão de um novo convite.
2. Abra o convite em uma sessão separada, defina a senha e entre como dono. Em **Configuração**, cadastre uma unidade com dias e horários de funcionamento, cadastre um serviço com preço e duração e associe o serviço à unidade.
3. Em outra sessão, crie uma conta de cliente. Abra **Estabelecimentos**, escolha a unidade, serviço, data e horário, e solicite a reserva.
4. Volte à **Agenda** do dono. Abra os detalhes da solicitação para confirmar, reagendar ou cancelar. Após o início do horário confirmado, fica disponível **Concluir atendimento**.
5. Em **Meus agendamentos**, o cliente vê o status e pode reagendar ou cancelar um horário futuro. Um reagendamento feito pelo cliente volta para confirmação.

Cada unidade atende um agendamento por vez. O calendário usa o horário de Brasília, oferece inícios de 30 em 30 minutos e aceita reservas para os próximos 90 dias. A duração do serviço precisa caber até o fechamento e o Spring protege o horário contra reservas concorrentes. A reserva salva o valor e a duração vigentes no momento da solicitação.

Os novos agendamentos entram como pendentes e seguem o fluxo de confirmação do dono.

O Vite encaminha `/api/web/*` ao Java, removendo o prefixo `/api`. Para alterar o destino local copie `.env.example` para `.env.local` e ajuste `API_PROXY_TARGET`.

O Spring mantém a sessão web por 30 minutos de inatividade com um cookie HttpOnly. O navegador restaura a sessão ao recarregar a página. As alterações autenticadas por cookie enviam um token CSRF recebido do Spring.

`npm.cmd run build` gera a versão de produção em `dist/`. Sirva o frontend e o proxy `/api/*` na mesma origem, removendo o prefixo `/api` ao encaminhar ao Spring. Para as rotas do frontend, configure o servidor para retornar `index.html` ao acessar uma URL como `/estabelecimento/agenda` diretamente. No perfil `prod`, o cookie de sessão exige HTTPS.

Para provisionar o primeiro super admin em produção, defina `APP_ADMIN_EMAIL` e `APP_ADMIN_PASSWORD` no ambiente do Spring antes de iniciar. Use uma senha exclusiva com pelo menos 12 caracteres e até 72 bytes. O provisionamento cria a conta se ela ainda não existir. O inicializador local é reservado ao ambiente de desenvolvimento.

## Organização

- `src/components/` reúne a marca e a navegação compartilhadas.
- `src/App.jsx` define as rotas e o acesso conforme a conta autenticada.
- `src/features/auth/` contém a página de login e as telas de estado da sessão.
- `src/features/admin/`, `src/features/owner/` e `src/features/client/` contêm os fluxos por perfil.
- `src/features/agenda/` separa o calendário, o resumo, os filtros, a tabela e o diálogo de detalhes.
- `src/api.js` concentra as chamadas HTTP ao Spring.

A coluna de valor apresenta o preço da reserva. Registros legados usam o preço do serviço enquanto não tiverem um histórico de preço.
