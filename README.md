# Aesthetics API

API REST para gestão de estabelecimentos de estética, filiais, serviços, agendamentos e indicadores financeiros. A aplicação utiliza autenticação JWT, controle de acesso por perfil e uma arquitetura em camadas baseada em Spring Boot.

## Principais funcionalidades

- Autenticação stateless com JWT e senhas protegidas com BCrypt.
- Controle de acesso por perfil: `SUPER_ADMIN`, `OWNER`, `EMPLOYEE` e `CLIENT`.
- Cadastro público de clientes.
- Cadastro de estabelecimentos e criação automática do proprietário pelo `SUPER_ADMIN`.
- Fluxo de primeiro acesso para definição da senha do proprietário.
- Gestão de filiais, serviços e disponibilidade de serviços por filial.
- Página pública do estabelecimento e consulta pública de serviços ativos por slug.
- Criação, consulta e cancelamento de agendamentos.
- Validação de horário futuro, filial, estabelecimento e disponibilidade do serviço no agendamento.
- Criação automática de um pagamento simulado de R$ 0,99 por agendamento.
- Dashboard diário e consulta de faturamento por período.
- Documentação interativa com Swagger UI.

> O pagamento é uma simulação interna. O projeto não possui integração com gateway de pagamento e não realiza cobranças reais.

## Tecnologias

| Tecnologia | Versão | Uso |
|---|---:|---|
| Java | 21 | Linguagem principal |
| Spring Boot | 4.0.3 | Framework da aplicação |
| Spring Web MVC | Gerenciada pelo Spring Boot | API REST |
| Spring Data JPA / Hibernate | Gerenciada pelo Spring Boot | Persistência e ORM |
| Spring Security | Gerenciada pelo Spring Boot | Autenticação e autorização |
| Jakarta Validation | Gerenciada pelo Spring Boot | Validação dos DTOs |
| JJWT | 0.12.6 | Geração e validação dos tokens JWT |
| PostgreSQL | 16 no Docker Compose | Banco do profile `prod` |
| H2 | Gerenciada pelo Spring Boot | Banco em memória para desenvolvimento e testes |
| SpringDoc OpenAPI | 2.8.6 | Swagger UI e especificação OpenAPI |
| Lombok | 1.18.36 | Redução de código repetitivo |
| Maven Wrapper | Maven 3.9.12 | Build e gerenciamento de dependências |
| JUnit 5, Mockito e AssertJ | Gerenciadas pelo Spring Boot | Testes automatizados |
| Docker Compose | - | Execução local do PostgreSQL |
| GitHub Actions | - | Execução dos testes na integração contínua |

## Arquitetura

O projeto segue uma arquitetura em camadas:

```text
Requisição HTTP
      |
      v
Security / JWT Filter
      |
      v
Controller -> Service -> Repository -> Banco de dados
                  |
                  v
            Entidades / DTOs
```

- **Controller:** define os endpoints, valida os dados de entrada e aplica as regras de autorização com `@PreAuthorize`.
- **Service:** concentra as regras de negócio e faz o mapeamento manual entre entidades e DTOs.
- **Repository:** fornece acesso aos dados com Spring Data JPA.
- **Domain:** contém as entidades JPA e os enums do domínio.
- **DTO:** define os contratos de entrada e saída usando Java Records.
- **Security:** extrai e valida o JWT, carrega o usuário e configura o contexto de autenticação.
- **Config:** reúne as configurações de segurança, CORS, OpenAPI e inicialização de dados.
- **Exception:** centraliza o tratamento das exceções da aplicação.

### Estrutura de pacotes

```text
src/main/java/com/gustavo/aestheticsapi
|-- config/          # Segurança, CORS, OpenAPI e carga inicial
|-- controller/      # Endpoints REST
|-- domain/
|   |-- entity/      # Entidades JPA
|   `-- enums/       # Perfis, status e meios de pagamento
|-- dto/             # Records de request e response
|-- exception/       # Exceções e tratamento global
|-- repository/      # Repositórios Spring Data JPA
|-- security/        # Filtro e serviços JWT
`-- service/         # Regras de negócio
```

### Modelo de domínio

- Um `Establishment` possui filiais, serviços e usuários vinculados.
- Uma `Branch` representa uma filial de um estabelecimento.
- `BranchAestheticService` relaciona um serviço a uma filial e controla sua disponibilidade.
- Um `Appointment` relaciona cliente, serviço, estabelecimento, filial e horário.
- Um `Payment` pertence a um agendamento.
- `User` implementa `UserDetails` e usa o e-mail como identificador de autenticação.

## Autenticação e perfis

O login é realizado em `POST /auth/login`. O token retornado deve ser enviado nas rotas protegidas:

```http
Authorization: Bearer <token>
```

O JWT usa o e-mail como subject e possui validade de 24 horas.

| Perfil | Responsabilidades atuais |
|---|---|
| `SUPER_ADMIN` | Cadastrar, listar, consultar e atualizar estabelecimentos |
| `OWNER` | Gerenciar usuários, serviços, filiais, agenda e dashboard |
| `CLIENT` | Consultar serviços, criar e acompanhar agendamentos |
| `EMPLOYEE` | Perfil existente no domínio, ainda sem endpoints específicos |

### Fluxo de primeiro acesso

1. O `SUPER_ADMIN` cria um estabelecimento.
2. A aplicação cria automaticamente um usuário `OWNER` com o e-mail informado e marca seu primeiro acesso como pendente.
3. O proprietário envia seu e-mail e a nova senha para `POST /auth/first-access`.
4. A aplicação salva a senha com BCrypt e retorna um JWT.

## Principais rotas

### Autenticação e usuários

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/auth/login` | Público | Autentica um usuário |
| `POST` | `/auth/first-access` | Público | Define a senha no primeiro acesso |
| `POST` | `/users` | Público | Cadastra um cliente |
| `GET` | `/users` | `OWNER` | Lista usuários |
| `GET` | `/users/{id}` | `OWNER`, `SUPER_ADMIN` | Consulta um usuário |
| `PUT` | `/users/{id}` | `OWNER` | Atualiza um usuário |
| `DELETE` | `/users/{id}` | `OWNER` | Exclui um usuário |

### Estabelecimentos e acesso público

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/admin/establishments` | `SUPER_ADMIN` | Cria estabelecimento e proprietário |
| `GET` | `/admin/establishments` | `SUPER_ADMIN` | Lista estabelecimentos |
| `GET` | `/admin/establishments/{id}` | `SUPER_ADMIN` | Consulta um estabelecimento |
| `PUT` | `/admin/establishments/{id}` | `SUPER_ADMIN` | Atualiza um estabelecimento |
| `GET` | `/{slug}/home` | Público | Consulta dados públicos do estabelecimento |
| `GET` | `/{slug}/services/active` | Público | Lista serviços ativos do estabelecimento |

### Serviços, filiais e disponibilidade

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/services` | `OWNER` | Cria um serviço |
| `GET` | `/services` | `OWNER` | Lista serviços |
| `GET` | `/services/active` | `OWNER`, `CLIENT` | Lista serviços ativos |
| `GET` | `/services/{id}` | `OWNER`, `CLIENT` | Consulta um serviço |
| `PUT` | `/services/{id}` | `OWNER` | Atualiza um serviço |
| `DELETE` | `/services/{id}` | `OWNER` | Desativa um serviço |
| `POST` | `/branches` | `OWNER` | Cria uma filial |
| `GET` | `/branches/{id}` | `OWNER` | Consulta uma filial |
| `GET` | `/branches/establishment/{establishmentId}` | `OWNER` | Lista filiais do estabelecimento |
| `PUT` | `/branches/{id}` | `OWNER` | Atualiza uma filial |
| `POST` | `/branchs-services` | `OWNER` | Disponibiliza um serviço em uma filial |
| `GET` | `/branchs-services/branch/{branchId}` | `OWNER` | Lista serviços disponíveis na filial |
| `PATCH` | `/branchs-services/{id}/deactivate` | `OWNER` | Desativa o vínculo entre filial e serviço |

> A rota `/branchs-services` mantém a grafia utilizada atualmente pelo código.

### Agendamentos, pagamentos e dashboard

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| `POST` | `/appointments` | `CLIENT` | Cria um agendamento |
| `GET` | `/appointments` | `OWNER` | Lista agendamentos |
| `GET` | `/appointments/{id}` | `OWNER`, `CLIENT` | Consulta um agendamento |
| `GET` | `/appointments/client/{clientId}` | `OWNER`, `CLIENT` | Lista agendamentos de um cliente |
| `PATCH` | `/appointments/{id}/cancel` | `OWNER`, `CLIENT` | Cancela um agendamento |
| `POST` | `/payments` | Autenticado | Cria manualmente um pagamento simulado |
| `GET` | `/payments/appointment/{appointmentId}` | Autenticado | Consulta o pagamento do agendamento |
| `GET` | `/dashboard` | `OWNER` | Retorna indicadores do dia |
| `GET` | `/dashboard/billing` | `OWNER` | Retorna o faturamento de um período |

Para o faturamento por período, informe as datas no formato ISO:

```http
GET /dashboard/billing?startDate=2026-08-01&endDate=2026-08-31
```

## Executando o projeto

### Pré-requisitos

- JDK 21.
- Docker e Docker Compose apenas se for utilizar PostgreSQL.
- Não é necessário instalar Maven, pois o projeto inclui o Maven Wrapper.

### Desenvolvimento com H2

O profile `dev` é o padrão e utiliza um banco H2 em memória. Nenhum serviço externo é necessário.

Windows PowerShell:

```powershell
.\mvnw.cmd spring-boot:run
```

Linux ou macOS:

```bash
./mvnw spring-boot:run
```

A aplicação estará disponível em `http://localhost:8080`. O schema e os dados do H2 são descartados quando a aplicação é encerrada.

### PostgreSQL com Docker Compose

O `docker-compose.yml` inicia somente o PostgreSQL. A aplicação continua sendo executada pelo Maven Wrapper.

Crie um arquivo `.env` na raiz do projeto:

```env
POSTGRES_DB=aestheticsdb
POSTGRES_USER=aesthetics
POSTGRES_PASSWORD=altere_esta_senha
```

Suba o banco:

```bash
docker compose up -d
```

O profile `prod` espera as variáveis abaixo:

| Variável | Descrição | Exemplo local |
|---|---|---|
| `SPRING_PROFILES_ACTIVE` | Profile ativo | `prod` |
| `DB_HOST` | Host do PostgreSQL | `localhost` |
| `DB_PORT` | Porta do PostgreSQL | `5432` |
| `DB_NAME` | Nome do banco | `aestheticsdb` |
| `DB_USER` | Usuário do banco | `aesthetics` |
| `DB_PASSWORD` | Senha do banco | mesmo valor de `POSTGRES_PASSWORD` |
| `DDL_AUTO` | Estratégia de schema do Hibernate | `update` para desenvolvimento local |

Windows PowerShell:

```powershell
$env:SPRING_PROFILES_ACTIVE="prod"
$env:DB_HOST="localhost"
$env:DB_PORT="5432"
$env:DB_NAME="aestheticsdb"
$env:DB_USER="aesthetics"
$env:DB_PASSWORD="altere_esta_senha"
$env:DDL_AUTO="update"
.\mvnw.cmd spring-boot:run
```

Linux ou macOS:

```bash
export SPRING_PROFILES_ACTIVE=prod
export DB_HOST=localhost
export DB_PORT=5432
export DB_NAME=aestheticsdb
export DB_USER=aesthetics
export DB_PASSWORD=altere_esta_senha
export DDL_AUTO=update
./mvnw spring-boot:run
```

Para encerrar o PostgreSQL:

```bash
docker compose down
```

Use `docker compose down -v` somente se também quiser remover os dados persistidos no volume.

## Como testar

### Testes automatizados

Windows PowerShell:

```powershell
.\mvnw.cmd test -Dspring.profiles.active=dev
```

Linux ou macOS:

```bash
./mvnw test -Dspring.profiles.active=dev
```

Os testes não exigem PostgreSQL nem Docker. A suíte atual contém testes unitários dos services com JUnit 5, Mockito e AssertJ, além de um teste de carregamento do contexto Spring com H2.

O workflow `.github/workflows/ci.yml` executa o mesmo conjunto de testes em pushes para `main` e `develop` e em pull requests para `main`.

### Teste manual pelo Swagger

Com a aplicação em execução, acesse:

```text
http://localhost:8080/swagger-ui/index.html
```

A especificação OpenAPI também está disponível em:

```text
http://localhost:8080/v3/api-docs
```

O `DataInitializer` cria um administrador na inicialização:

```text
E-mail: admin@aesthetics.app
Senha: admin123
```

Essas credenciais servem somente para desenvolvimento. Altere ou remova essa inicialização antes de disponibilizar a aplicação em um ambiente real.

### Fluxo sugerido de teste

1. Inicie a aplicação com o profile `dev`.
2. Autentique o administrador em `POST /auth/login`:

```json
{
  "email": "admin@aesthetics.app",
  "password": "admin123"
}
```

3. No Swagger, selecione **Authorize** e informe o token retornado.
4. Crie um estabelecimento e seu proprietário em `POST /admin/establishments`:

```json
{
  "name": "Clínica Exemplo",
  "slug": "clinica-exemplo",
  "ownerEmail": "owner@exemplo.com"
}
```

5. Defina a senha do proprietário em `POST /auth/first-access`:

```json
{
  "email": "owner@exemplo.com",
  "password": "owner123"
}
```

6. Use o token do proprietário para criar um serviço em `POST /services`:

```json
{
  "establishmentId": 1,
  "name": "Limpeza de pele",
  "description": "Procedimento facial",
  "category": "Estética facial",
  "price": 120.00,
  "durationMinutes": 60
}
```

7. Crie uma filial em `POST /branches`:

```json
{
  "establishmentId": 1,
  "branchCode": "CENTRO",
  "name": "Unidade Centro",
  "address": "Rua Exemplo, 100",
  "subdomain": "clinica-exemplo-centro"
}
```

8. Vincule o serviço à filial em `POST /branchs-services`:

```json
{
  "branchId": 1,
  "serviceId": 1
}
```

9. Cadastre um cliente em `POST /users`:

```json
{
  "name": "Cliente Exemplo",
  "email": "cliente@exemplo.com",
  "password": "cliente123"
}
```

10. Faça login com o cliente, autorize seu token e crie um agendamento em `POST /appointments` usando uma data futura:

```json
{
  "clientId": 3,
  "serviceId": 1,
  "establishmentId": 1,
  "branchId": 1,
  "scheduledAt": "2026-12-10T14:00:00",
  "paymentMethod": "PIX"
}
```

Substitua os IDs dos exemplos pelos IDs retornados pela API. Depois do agendamento, consulte o pagamento simulado em `GET /payments/appointment/{appointmentId}` e os indicadores com o token do proprietário em `GET /dashboard`.

## Status e limitações atuais

- O isolamento entre estabelecimentos ainda está em evolução; algumas consultas administrativas retornam dados globais.
- O perfil `EMPLOYEE` ainda não possui fluxo próprio.
- O pagamento é simulado, possui taxa fixa de R$ 0,99 e não se comunica com serviços externos.
- O projeto ainda não utiliza Flyway ou Liquibase; o schema é gerenciado por `spring.jpa.hibernate.ddl-auto`.
- O segredo JWT e o administrador inicial estão definidos no código e devem ser externalizados antes de produção.
- O profile `prod` executa uma carga de dados de demonstração por meio do `DataSeeder`; revise essa configuração antes de um deploy real.
- O Docker Compose fornece apenas o PostgreSQL, não uma imagem da aplicação.

## Autor

Gustavo - [Gussffy](https://github.com/Gussffy)
