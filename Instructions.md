# Aesthetics API — Instructions & Documentation

**Versão:** 1.0
**Tipo:** Backend REST API (Java + Spring Boot)
**Front-end:** Separado, em React (consumindo esta API)

---

## 1. Visão Geral

A **Aesthetics API** é o backend de uma plataforma SaaS de agendamento para estabelecimentos de beleza e estética (salões, barbearias, clínicas). O sistema permite que clientes agendem serviços online e que estabelecimentos gerenciem sua agenda, serviços e faturamento.

### 1.1 Modelo de Negócio

O SaaS lucra através de uma **taxa de serviço de R$ 0,99** cobrada do **cliente final** no momento do agendamento — não do estabelecimento.

```
Cliente agenda um serviço
    → paga R$ 0,99 de taxa de agendamento (para a plataforma)
    → o valor do serviço em si (ex: R$ 50,00 do corte de cabelo)
       é pago PRESENCIALMENTE no estabelecimento, diretamente ao dono
```

| Quem paga | O quê | Para quem | Quando |
|---|---|---|---|
| Cliente | Taxa de agendamento (R$ 0,99) | Plataforma (SaaS) | No momento de agendar |
| Cliente | Valor do serviço (ex: R$ 50,00) | Estabelecimento | Presencialmente, no dia do atendimento |

Esse modelo é vantajoso porque a plataforma monetiza por volume de agendamentos sem precisar processar o pagamento do serviço em si — reduzindo complexidade de integração com gateways de pagamento e risco de chargeback.

### 1.2 Modelo de Onboarding

A plataforma tem **dois fluxos de cadastro completamente diferentes** para OWNER e CLIENT:

```
┌──────────────────────────────────────────────────────────┐
│ OWNER (dono do estabelecimento)                            │
│   → Cadastro CONTROLADO — feito manualmente pelo admin     │
│      da plataforma após contato comercial                  │
│   → Primeiro acesso define a senha → login email/senha     │
└──────────────────────────────────────────────────────────┘

┌──────────────────────────────────────────────────────────┐
│ CLIENT (cliente final)                                      │
│   → Cadastro LIVRE — qualquer pessoa pode se cadastrar      │
│   → Um único cadastro serve para agendar em QUALQUER         │
│      estabelecimento da plataforma                          │
│   → Só é obrigado a cadastrar no momento de agendar,          │
│      pode navegar livremente sem conta                       │
└──────────────────────────────────────────────────────────┘
```

**Por que o cadastro de OWNER é controlado?**
Evita fraude, garante qualidade dos estabelecimentos na plataforma e permite negociação comercial (ex: período de teste, condições especiais) antes da liberação de acesso.

### 1.3 Modelo Multi-Tenant (Estabelecimentos)

Cada estabelecimento tem sua própria URL pública dentro da plataforma, identificada por um **slug** único:

```
https://aesthetics.app/joaobarber/home     → estabelecimento "João Barber"
https://aesthetics.app/mariamanicure/home  → estabelecimento "Maria Manicure"
```

- O **slug** é definido no cadastro do estabelecimento (feito pelo admin da plataforma)
- Cada estabelecimento é um **tenant** isolado — serviços e agendamentos pertencem exclusivamente a ele
- O **CLIENT não pertence a um tenant** — sua conta é única e global, podendo agendar em quantos estabelecimentos quiser
- O **OWNER pertence a exatamente um estabelecimento**

### 1.4 Fluxo de Navegação do Cliente

```
1. Cliente acessa https://aesthetics.app/joaobarber/home
2. Vê a lista de serviços e preços do estabelecimento
   → SEM PRECISAR DE LOGIN (rota pública)
3. Cliente pode:
   a) Continuar navegando livremente
   b) Clicar em "Cadastrar" (ícone visível) → tela de cadastro
   c) Tentar agendar um serviço → é REDIRECIONADO para cadastro
      se ainda não tiver conta, depois retorna ao agendamento
4. Após cadastro/login, agenda o serviço e paga a taxa de R$ 0,99
```

---

## 2. Arquitetura do Projeto

### 2.1 Separação Backend / Frontend

```
┌─────────────────────┐         ┌──────────────────────┐
│   React Frontend      │  HTTP   │   Aesthetics API       │
│  (aplicação separada) │ ──────► │  (Spring Boot REST)   │
│                        │  JSON   │                        │
└─────────────────────┘         └──────────────────────┘
                                            │
                                            ▼
                                   ┌─────────────────┐
                                   │  PostgreSQL 16   │
                                   └─────────────────┘
```

- O backend **não renderiza HTML** — expõe apenas endpoints REST retornando JSON
- Autenticação via **JWT Bearer Token**, stateless
- CORS deve ser configurado para aceitar requisições do domínio do React
- O frontend é responsável por toda a experiência visual

### 2.2 Stack Técnica

| Camada | Tecnologia |
|---|---|
| Linguagem | Java 21 |
| Framework | Spring Boot 4.0.3 |
| Segurança | Spring Security + JWT (jjwt 0.12.6) |
| Persistência | Spring Data JPA + Hibernate 7 |
| Banco (produção) | PostgreSQL 16 |
| Banco (testes) | H2 (in-memory) |
| Documentação | SpringDoc OpenAPI (Swagger UI) |
| Testes | JUnit 5 + Mockito |
| Build | Maven |
| Containerização | Docker + docker-compose |

### 2.3 Estrutura de Pacotes

```
com.gustavo.aestheticsapi
├── config/          → SecurityConfig, OpenApiConfig, CorsConfig, DataInitializer
├── controller/       → Endpoints REST
├── service/          → Regras de negócio
├── repository/       → Acesso a dados (Spring Data JPA)
├── security/         → JwtService, JwtAuthenticationFilter, CustomUserDetailService
├── domain/
│   ├── entity/       → Entidades JPA (incluindo Establishment)
│   └── enums/        → Enumerações (roles, status)
├── dto/              → Records de request/response
└── exception/        → Exceções customizadas e handler global
```

### 2.4 Fluxos de Autenticação

A API suporta **login por email/senha para todos os perfis** (SUPER_ADMIN, OWNER e CLIENT), com fluxos de cadastro distintos por role.

**Fluxo CLIENT (email/senha) — já implementado:**
```
1. Cliente faz POST /users com nome, email e senha
   → Backend cria o usuário com role = CLIENT (fixo)
2. Cliente faz POST /auth/login com email e senha
3. Backend valida credenciais via AuthenticationManager
4. Backend gera JWT contendo o email como subject
5. Cliente armazena o token e envia em todas as requisições:
   Authorization: Bearer <token>
6. JwtAuthenticationFilter intercepta a requisição,
   valida o token e popula o SecurityContext
7. @PreAuthorize valida se o usuário tem a role necessária
```

**Fluxo OWNER (primeiro acesso + email/senha) — já implementado:**
```
1. SUPER_ADMIN faz POST /admin/establishments informando o email do OWNER
   → Backend cria o Establishment + um User com role=OWNER,
     vinculado ao establishment, com firstAccess = true
     (senha placeholder aleatória — o OWNER ainda NÃO consegue logar)
2. OWNER acessa a tela de "Primeiro acesso" no frontend
   → Envia POST /auth/first-access com email e nova senha
3. Backend valida que o email existe e firstAccess = true
   → Se sim: define a senha (BCrypt), marca firstAccess = false
     e retorna um JWT (o OWNER já entra logado)
   → Se não: retorna 404 (email não cadastrado) ou 409
     (primeiro acesso já foi realizado)
4. A partir daí o OWNER faz login normalmente com POST /auth/login
```

> ⚠️ O OWNER **não pode se cadastrar livremente** — sua conta só existe se o email for cadastrado pelo SUPER_ADMIN no `ownerEmail` do estabelecimento. O primeiro acesso é a única forma de definir a senha.

---

## 3. Perfis de Usuário (Roles)

| Role | Descrição | Cadastro | Login |
|---|---|---|---|
| `SUPER_ADMIN` | Você — administra a plataforma, cadastra estabelecimentos e OWNERs | Único, fixo (seed inicial) | Email/senha |
| `OWNER` | Dono do estabelecimento — gerencia serviços, agenda e faturamento | Controlado — feito pelo SUPER_ADMIN | Email/senha (primeiro acesso define a senha) |
| `CLIENT` | Cliente final — agenda serviços e paga a taxa de R$ 0,99 | Livre — qualquer pessoa | Email/senha |

> O `SUPER_ADMIN` é criado automaticamente no seed inicial (`DataInitializer`) e é a única role capaz de cadastrar estabelecimentos e OWNERs.

---

## 4. User Stories

### 4.0 Onboarding de Estabelecimentos (SUPER_ADMIN)

**US-00a** — Como SUPER_ADMIN, quero cadastrar um novo estabelecimento com nome, slug único e email do OWNER, para liberar o acesso dele à plataforma.
> Critério de aceite: `POST /admin/establishments` cria o `Establishment` com `slug` único e vincula o `ownerEmail` informado.

**US-00b** — Como SUPER_ADMIN, quero que o slug do estabelecimento seja único na plataforma, para evitar conflito de URLs públicas.
> Critério de aceite: tentativa de criar um slug já existente retorna `409 Conflict`.

**US-00c** — Como OWNER recém-cadastrado, quero realizar meu primeiro acesso definindo uma senha, para então entrar na plataforma.
> Critério de aceite: `POST /auth/first-access` com o email cadastrado pelo SUPER_ADMIN define a senha, marca o primeiro acesso como concluído e retorna um JWT. `POST /auth/login` passa a funcionar a partir de então. Novas tentativas de primeiro acesso retornam `409 Conflict`.

---

### 4.1 Autenticação

**US-01** — Como visitante, quero me cadastrar como CLIENT para acessar a plataforma e agendar em qualquer estabelecimento.
> Critério de aceite: `POST /users` cria o usuário com senha criptografada (BCrypt) e `role = CLIENT` fixo — **não é mais possível se autocadastrar como OWNER por essa rota**.

**US-02** — Como CLIENT cadastrado, quero fazer login com email e senha para receber um token de acesso.
> Critério de aceite: `POST /auth/login` retorna um JWT válido por 24 horas.

**US-02b** — Como visitante navegando no site de um estabelecimento, quero ver os serviços e preços sem precisar estar logado.
> Critério de aceite: `GET /{slug}/services/active` é uma rota **pública**, sem exigência de autenticação.

**US-02c** — Como CLIENT sem conta, ao tentar agendar um serviço, quero ser direcionado ao cadastro e retornar automaticamente ao agendamento após concluir.
> Nota: esse redirecionamento é responsabilidade do **frontend**. A API só precisa garantir que `POST /appointments` exige autenticação — a UX de retorno ao fluxo é tratada no React.

---

### 4.2 Gestão de Serviços (OWNER)

**US-03** — Como OWNER, quero cadastrar um serviço com nome, descrição, categoria, preço e duração, para que clientes possam agendá-lo.
> Critério de aceite: `POST /services` cria o serviço com `active = true` por padrão.

**US-04** — Como OWNER, quero editar um serviço existente para atualizar preço ou informações.
> Critério de aceite: `PUT /services/{id}` atualiza os dados sem alterar o status `active`.

**US-05** — Como OWNER, quero desativar um serviço sem apagá-lo do histórico, para que ele não apareça mais para novos agendamentos.
> Critério de aceite: `DELETE /services/{id}` realiza soft delete (`active = false`).

**US-06** — Como OWNER, quero listar todos os meus serviços (ativos e inativos) para ter visão completa do catálogo.
> Critério de aceite: `GET /services` retorna todos, incluindo inativos.

---

### 4.3 Agendamento (CLIENT)

**US-07** — Como CLIENT, quero visualizar os serviços ativos disponíveis para escolher o que desejo agendar.
> Critério de aceite: `GET /services/active` retorna apenas serviços com `active = true`.

**US-08** — Como CLIENT, quero agendar um serviço escolhendo data e horário, pagando a taxa de agendamento de R$ 0,99.
> Critério de aceite: `POST /appointments` cria o agendamento com status `PENDING` e automaticamente gera um `Payment` de R$ 0,99 vinculado.

**US-09** — Como CLIENT, quero visualizar meu histórico de agendamentos para acompanhar o que já agendei.
> Critério de aceite: `GET /appointments/client/{clientId}` retorna todos os agendamentos do cliente autenticado.

**US-10** — Como CLIENT, quero cancelar um agendamento que não poderei comparecer.
> Critério de aceite: `PATCH /appointments/{id}/cancel` altera o status para `CANCELLED`.

---

### 4.4 Gestão de Agenda (OWNER)

**US-11** — Como OWNER, quero visualizar todos os agendamentos do meu estabelecimento para organizar minha agenda.
> Critério de aceite: `GET /appointments` retorna todos os agendamentos.

**US-12** — Como OWNER, quero cancelar um agendamento em caso de imprevisto.
> Critério de aceite: `PATCH /appointments/{id}/cancel` também disponível para OWNER.

---

### 4.5 Pagamento da Taxa de Agendamento

**US-13** — Como CLIENT, ao agendar um serviço, quero que a taxa de R$ 0,99 seja cobrada automaticamente, sem etapas manuais adicionais.
> Critério de aceite: O `Payment` é criado automaticamente dentro do fluxo de `POST /appointments`, com `amount = 0.99` fixo, independente do preço do serviço.

**US-14** — Como CLIENT ou OWNER, quero consultar o pagamento de um agendamento específico.
> Critério de aceite: `GET /payments/appointment/{appointmentId}` retorna os dados do pagamento da taxa.

> Nota importante: o valor do serviço em si (ex: 50,00 de um corte de cabelo) **não é processado pela plataforma**. Esse valor é acertado presencialmente entre cliente e estabelecimento. O campo `Payment.amount` representa exclusivamente a taxa de 0,99.

---

### 4.6 Dashboard de Faturamento (OWNER)

**US-15** — Como OWNER, quero visualizar quantos agendamentos tenho hoje e em quais status, para me organizar.
> Critério de aceite: `GET /dashboard` retorna contagem por status (PENDING, CONFIRMED, COMPLETED, CANCELLED).

**US-16** — Como OWNER, quero visualizar o valor total que meus clientes vão pagar presencialmente hoje (faturamento previsto), para saber quanto esperar em caixa.
> Critério de aceite: `projectedRevenueToday` soma o `price` dos serviços dos agendamentos `PENDING`/`CONFIRMED` do dia — esse valor é referência para o OWNER, não é processado pela plataforma.

---

## 5. Endpoints da API

### 5.0 Establishments (Admin)

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/admin/establishments` | SUPER_ADMIN | Cadastra novo estabelecimento e vincula email do OWNER |
| GET | `/admin/establishments` | SUPER_ADMIN | Lista todos os estabelecimentos |
| GET | `/admin/establishments/{id}` | SUPER_ADMIN | Detalhe de um estabelecimento |
| PUT | `/admin/establishments/{id}` | SUPER_ADMIN | Atualiza dados do estabelecimento |

**Request (`POST /admin/establishments`):**
```json
{
  "name": "João Barber",
  "slug": "joaobarber",
  "ownerEmail": "joao@gmail.com"
}
```

**Response:**
```json
{
  "id": 1,
  "name": "João Barber",
  "slug": "joaobarber",
  "ownerEmail": "joao@gmail.com",
  "active": true
}
```

### 5.0b Establishment — Rota Pública

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| GET | `/{slug}/home` | Público | Dados públicos do estabelecimento (nome, logo, etc.) |
| GET | `/{slug}/services/active` | Público | Lista serviços ativos — **sem necessidade de login** |

> Essas rotas usam o `slug` na URL para resolver qual estabelecimento (tenant) está sendo consultado, antes de qualquer autenticação.

---

### 5.1 Auth

**Login (email/senha — todos os perfis):**

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/auth/login` | Público | Autentica e retorna JWT |

**Request:**
```json
{
  "email": "cliente@email.com",
  "password": "123456"
}
```

**Response `200 OK`:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

**Primeiro acesso do OWNER:**

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/auth/first-access` | Público | Define a senha do OWNER cadastrado pelo SUPER_ADMIN e retorna JWT |

**Request:**
```json
{
  "email": "joao@gmail.com",
  "password": "novaSenha123"
}
```

**Response `200 OK`:**
```json
{
  "token": "eyJhbGciOiJIUzI1NiJ9..."
}
```

> Erros possíveis: `404` (email não cadastrado como OWNER) e `409 Conflict` (primeiro acesso já foi realizado).

---

### 5.2 Users

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/users` | Público | Cria novo usuário |
| GET | `/users` | OWNER | Lista todos os usuários |
| GET | `/users/{id}` | OWNER | Busca usuário por ID |
| PUT | `/users/{id}` | OWNER | Atualiza usuário |
| DELETE | `/users/{id}` | OWNER | Remove usuário |

**Request (`POST /users`):**
```json
{
  "name": "Maria Silva",
  "email": "maria@email.com",
  "password": "senha123"
}
```

> O campo `role` não é aceito — a rota cria **sempre** um `CLIENT`.

---

### 5.3 Services

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/services` | OWNER | Cria serviço |
| GET | `/services` | OWNER | Lista todos (ativos + inativos) |
| GET | `/services/active` | OWNER, CLIENT | Lista apenas ativos |
| GET | `/services/{id}` | OWNER, CLIENT | Busca por ID |
| PUT | `/services/{id}` | OWNER | Atualiza serviço |
| DELETE | `/services/{id}` | OWNER | Soft delete (desativa) |

**Request (`POST /services`):**
```json
{
  "name": "Corte de Cabelo",
  "description": "Corte masculino moderno",
  "category": "Cabelo",
  "price": 50.00,
  "durationMinutes": 30
}
```

**Response:**
```json
{
  "id": 1,
  "name": "Corte de Cabelo",
  "description": "Corte masculino moderno",
  "category": "Cabelo",
  "price": 50.00,
  "durationMinutes": 30,
  "active": true
}
```

---

### 5.4 Appointments

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | `/appointments` | CLIENT | Cria agendamento + gera taxa de R$0,99 |
| GET | `/appointments` | OWNER | Lista todos |
| GET | `/appointments/{id}` | OWNER, CLIENT | Busca por ID |
| GET | `/appointments/client/{clientId}` | OWNER, CLIENT | Histórico do cliente |
| PATCH | `/appointments/{id}/cancel` | OWNER, CLIENT | Cancela agendamento |

**Request (`POST /appointments`):**
```json
{
  "clientId": 1,
  "serviceId": 1,
  "scheduledAt": "2026-05-10T14:00:00"
}
```

**Response:**
```json
{
  "id": 1,
  "clientName": "Maria Silva",
  "serviceName": "Corte de Cabelo",
  "scheduledAt": "2026-05-10T14:00:00",
  "status": "PENDING"
}
```

> Ao criar o agendamento, o backend automaticamente gera um `Payment` de R$ 0,99 vinculado — o cliente não precisa chamar `/payments` manualmente.

---

### 5.5 Payments

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| GET | `/payments/appointment/{appointmentId}` | OWNER, CLIENT | Consulta taxa paga |

**Response:**
```json
{
  "id": 1,
  "appointmentId": 1,
  "paymentMethod": "PIX",
  "paymentStatus": "PAID",
  "amount": 0.99,
  "paidAt": "2026-05-08T10:15:00"
}
```

---

### 5.6 Dashboard

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| GET | `/dashboard` | OWNER | Resumo do dia |

**Response:**
```json
{
  "revenueToday": 4.95,
  "projectedRevenueToday": 250.00,
  "appointmentsToday": 5,
  "pendingAppointments": 2,
  "confirmedAppointments": 2,
  "completedAppointments": 1,
  "cancelledAppointments": 0
}
```

> `revenueToday` = soma das taxas de R$ 0,99 pagas hoje (receita real da plataforma)
> `projectedRevenueToday` = soma do valor dos serviços agendados hoje (referência para o OWNER, não é receita da plataforma)

---

## 6. Regras de Negócio

### 6.1 Taxa de Agendamento

- Valor fixo: **R$ 0,99**
- Cobrada automaticamente na criação do agendamento
- Independe do valor do serviço escolhido
- É a única receita direta da plataforma

### 6.2 Pagamento do Serviço

- **Não é processado pela API**
- Ocorre presencialmente, no estabelecimento, no momento do atendimento
- O campo `AestheticService.price` serve apenas como **referência de valor** para o cliente ver antes de agendar, e para o OWNER estimar faturamento previsto

### 6.3 Status do Agendamento

```
PENDING → CONFIRMED → COMPLETED
    ↓
CANCELLED (de qualquer status)
```

### 6.4 Soft Delete de Serviços

- Serviços nunca são removidos do banco
- `DELETE /services/{id}` apenas seta `active = false`
- Preserva histórico de agendamentos antigos vinculados a esse serviço

---

## 7. Modelo de Dados (Resumo)

```
Establishment (id, name, slug, ownerEmail, active)
    └── possui → AestheticService (N)
    └── possui → User com role=OWNER (1)

User (id, name, email, password, role)
    ├── CLIENT → cria Appointment em QUALQUER Establishment
    └── OWNER  → vinculado a UM Establishment (via ownerEmail)

AestheticService (id, establishment, name, description, category, price, durationMinutes, active)
    └── é usado em → Appointment

Appointment (id, client, service, scheduledAt, status)
    └── gera → Payment (taxa de R$ 0,99)

Payment (id, appointment, amount=0.99, paymentMethod, paymentStatus, paidAt)
```

> **Mudança importante em relação ao modelo anterior:** `AestheticService` agora pertence a um `Establishment` — hoje no código atual os serviços não têm esse vínculo, o que precisa ser corrigido antes de suportar múltiplos estabelecimentos.

---

## 8. Considerações para o Frontend (React)

- Todas as respostas são JSON
- Autenticação via header `Authorization: Bearer <token>`
- CORS deve estar liberado para o domínio do React (configurar em `SecurityConfig` ou `WebMvcConfigurer`)
- Ao criar um agendamento, o frontend deve informar ao cliente que:
1. Será cobrada a taxa de R$ 0,99 na hora
2. O valor do serviço (`price`) será pago presencialmente no estabelecimento
- O dashboard deve deixar claro visualmente a diferença entre `revenueToday` (receita real da plataforma) e `projectedRevenueToday` (estimativa de caixa do estabelecimento)

---

## 9. Próximos Passos (Roadmap)

### ✅ Fundação Multi-Tenant (implementado)
- [x] Criar entidade `Establishment` (id, name, slug, ownerEmail, active)
- [x] Adicionar `establishment_id` em `AestheticService`
- [x] Adicionar role `SUPER_ADMIN` no enum `UserRole`
- [x] Endpoints `/admin/establishments` (cadastro controlado)
- [x] Rotas públicas por slug: `/{slug}/home`, `/{slug}/services/active`
- [x] Remover `role` do `POST /users` — sempre forçar `CLIENT`

### ✅ Autenticação (implementado)
- [x] Login email/senha para todos os perfis (SUPER_ADMIN, OWNER e CLIENT)
- [x] `POST /auth/first-access` — primeiro acesso do OWNER define a senha
- [x] Campo `firstAccess` na entidade `User` para controlar o fluxo
- [x] Seed inicial do SUPER_ADMIN (`DataInitializer`)

### 🟢 Prioridade normal — Funcionalidades já planejadas
- [ ] Confirmar agendamento (`PENDING → CONFIRMED`)
- [ ] Completar agendamento (`CONFIRMED → COMPLETED`)
- [ ] Configuração CORS explícita para o domínio do React
- [ ] Endpoint de faturamento por período (`GET /dashboard/billing`)
- [ ] Testes automatizados para `AppointmentService` e `PaymentService`
- [ ] Documentação Swagger atualizada com os novos fluxos