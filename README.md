# Sistema de Pedidos API

[![CI](https://github.com/lfillipebf-ai/sistema-pedidos-api/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/lfillipebf-ai/sistema-pedidos-api/actions/workflows/ci.yml)
[![Java 17](https://img.shields.io/badge/Java-17-blue)](https://adoptium.net/)
[![Spring Boot 3.5.16](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F)](https://spring.io/projects/spring-boot)
[![PostgreSQL 16](https://img.shields.io/badge/PostgreSQL-16-4169E1)](https://www.postgresql.org/)
[![OpenAPI 3.1](https://img.shields.io/badge/OpenAPI-3.1-6BA539)](docs/openapi.yaml)

API REST para gestão de clientes, catálogo, estoque, pedidos e pagamentos. Projeto de portfólio desenvolvido com Java e Spring Boot, com autenticação JWT, autorização por papéis, persistência relacional, migrações versionadas, paginação e ambiente de pagamento sandbox.

## Funcionalidades

- Cadastro e login com senha armazenada usando BCrypt.
- Tokens JWT stateless com expiração configurável.
- Papéis ADMIN e OPERATOR, com autorização por endpoint.
- Provisionamento seguro do primeiro administrador por variáveis de ambiente.
- CRUD de clientes e produtos, com validação.
- Criação de pedidos com cálculo de valores no servidor.
- Consolidação de linhas repetidas do mesmo produto.
- Reserva e devolução de estoque transacionais, com bloqueios pessimistas.
- Paginação de clientes, produtos e pedidos, com limite máximo de 100 itens por página.
- Pagamento sandbox com PIX e cartão, estados, chave de idempotência e aprovação/rejeição simuladas.
- Migrações SQL com Flyway e validação do esquema pelo Hibernate.
- Contrato HTTP documentado em OpenAPI 3.1.
- Testes automatizados em H2 e PostgreSQL 16.
- Build de imagem Docker e validação do Docker Compose na CI.

## Tecnologias

Java 17 · Spring Boot 3.5.16 · Spring Security · JWT (JJWT) · BCrypt · Spring Data JPA · Hibernate · PostgreSQL 16 · Flyway · Maven · Docker Compose · JUnit 5 · MockMvc · H2 · GitHub Actions.

## Perfis e permissões

| Operação | ADMIN | OPERATOR |
|---|:---:|:---:|
| Registrar conta / login | Público | Público |
| Consultar clientes e produtos | Sim | Sim |
| Consultar pedidos | Sim | Sim |
| Criar pedidos | Sim | Sim |
| Consultar pagamentos | Sim | Sim |
| Criar pagamento sandbox | Sim | Sim |
| Cadastrar/alterar clientes | Sim | Não |
| Cadastrar/alterar produtos | Sim | Não |
| Alterar status manualmente do pedido | Sim | Não |
| Simular decisão de pagamento | Sim | Não |

O cadastro público sempre cria um usuário OPERATOR; não existe endpoint público para escolher o papel ADMIN. O administrador inicial é provisionado apenas na inicialização, quando `ADMIN_EMAIL` e `ADMIN_PASSWORD` são fornecidos. Uma conta ADMIN já existente não tem sua senha sobrescrita automaticamente.

## Executar com Docker Compose

Requer Docker Desktop com Compose.

~~~bash
docker compose up --build
~~~

A API ficará em http://localhost:8080 e o PostgreSQL em localhost:5432 (vinculado ao loopback). O banco é criado e migrado pelo Flyway.

Para configurar o administrador inicial no PowerShell:

~~~powershell
$env:ADMIN_EMAIL = 'admin@example.com'
$env:ADMIN_PASSWORD = 'Use-uma-senha-forte-com-12-ou-mais'
$env:JWT_SECRET = 'substitua-por-um-segredo-aleatorio-com-32-bytes-ou-mais'
docker compose up --build
~~~

No Linux/macOS, exporte as mesmas variáveis antes de iniciar o Compose. Em ambientes compartilhados ou produção, configure sempre um segredo JWT aleatório com pelo menos 32 bytes e credenciais fortes; nunca use o segredo padrão de desenvolvimento. As credenciais padrão do Compose são exclusivamente para execução local.

Para encerrar: `docker compose down`. Os dados persistem no volume `pedidos_data`. Para remover também o banco local: `docker compose down -v`.

## Fluxo rápido de autenticação

1. Crie uma conta OPERATOR:

~~~bash
curl -X POST http://localhost:8080/api/auth/register -H "Content-Type: application/json" -d '{"email":"operador@example.com","password":"Senha-forte-123!"}'
~~~

2. A resposta contém `accessToken`. Envie-o nas rotas protegidas:

~~~bash
curl http://localhost:8080/api/products -H "Authorization: Bearer SEU_TOKEN"
~~~

3. Para login, use `POST /api/auth/login` com e-mail e senha. O token expira conforme `JWT_EXPIRATION_MINUTES` (padrão: 60 minutos).

O administrador inicial pode usar as mesmas rotas, mas tem permissões de gestão. Não há endpoint público para promover usuários.

## Paginação

As listagens retornam o formato de página do Spring Data:

~~~http
GET /api/products?page=0&size=20&sort=name,asc
~~~

Parâmetros: `page` (começa em zero), `size` (padrão 20, máximo 100) e `sort` (propriedade e direção). A resposta contém `content`, `totalElements`, `totalPages`, `number`, `size` e `first/last`.

A paginação está disponível em:
- `GET /api/customers`
- `GET /api/products`
- `GET /api/orders`
- `GET /api/orders/customer/{customerId}`

## Fluxo de pedidos e pagamentos sandbox

1. Um ADMIN cadastra clientes e produtos.
2. Um OPERATOR autenticado cria um pedido; o servidor calcula o total e reserva o estoque.
3. O OPERATOR inicia o pagamento em `POST /api/payments/orders/{orderId}`, enviando `Idempotency-Key` e `{"method":"PIX"}` ou `{"method":"CARD"}`.
4. A API cria uma intenção sandbox com estado PENDING. Repetir a mesma chave para o mesmo pedido retorna o mesmo pagamento; reutilizá-la em outro pedido gera conflito.
5. Um ADMIN simula a decisão em `POST /api/payments/{id}/sandbox/decision?approve=true` ou `approve=false`. A aprovação muda o pagamento para APPROVED e o pedido para CONFIRMED; a rejeição muda o pagamento para REJECTED.

**Importante:** o gateway atual é intencionalmente sandbox e não movimenta dinheiro, não processa cartões e não se conecta a um adquirente real. A interface `PaymentGateway` isola o provedor para permitir futura implementação de um adaptador real (por exemplo, Mercado Pago) com credenciais próprias, webhooks assinados e homologação. Nunca envie dados reais de cartão para este projeto.

## Regras de negócio e integridade

- Pedido deve referenciar cliente existente e conter pelo menos um item.
- Preços e totais são calculados no servidor com BigDecimal; nunca são aceitos do cliente.
- Produtos são bloqueados em ordem crescente de ID durante a reserva para reduzir deadlocks.
- Falta de estoque reverte a transação inteira.
- Linhas repetidas do mesmo produto são consolidadas.
- Cancelamento permitido apenas antes do envio; estoque reservado é devolvido uma única vez.
- Um pedido pode ter tentativas de pagamento sequenciais; só pode existir uma tentativa pendente ou aprovada por vez, e cada chave de idempotência é única. Uma tentativa rejeitada pode ser refeita com uma nova chave.
- Apenas pagamento pendente pode receber decisão sandbox.
- Migrações aplicadas são imutáveis; novas mudanças no esquema devem criar novos arquivos Flyway.

## Endpoints

| Método | Rota | Acesso | Descrição |
|---|---|---|---|
| POST | /api/auth/register | Público | Registra OPERATOR |
| POST | /api/auth/login | Público | Autentica e emite JWT |
| GET | /api/customers | ADMIN/OPERATOR | Lista clientes paginados |
| GET | /api/customers/{id} | ADMIN/OPERATOR | Consulta cliente |\n| POST | /api/customers | ADMIN | Cadastra cliente |
| GET | /api/products | ADMIN/OPERATOR | Lista produtos paginados |
| GET/POST | /api/products/{id} / /api/products | ADMIN (GET também OPERATOR) | Consulta/cadastra produto |
| PUT | /api/products/{id} | ADMIN | Atualiza produto |
| GET | /api/orders | ADMIN/OPERATOR | Lista pedidos paginados |
| GET | /api/orders/{id} | ADMIN/OPERATOR | Consulta pedido |
| GET | /api/orders/customer/{customerId} | ADMIN/OPERATOR | Lista pedidos do cliente |
| POST | /api/orders | ADMIN/OPERATOR | Cria pedido |
| PATCH | /api/orders/{id}/status | ADMIN | Altera status manualmente |
| POST | /api/payments/orders/{orderId} | ADMIN/OPERATOR | Inicia pagamento sandbox |
| GET | /api/payments/{id} | ADMIN/OPERATOR | Consulta pagamento |
| POST | /api/payments/{id}/sandbox/decision | ADMIN | Simula aprovação/rejeição |

Contrato completo: [docs/openapi.yaml](docs/openapi.yaml).

## Executar testes localmente

Requer Java 17, Maven e PostgreSQL 16 para a suíte completa de banco:

~~~bash
cd backend
mvn clean verify
~~~

Os testes automatizados cobrem regras de pedidos/estoque, transições de status, autenticação, autorização, registro duplicado, login inválido, paginação, idempotência e aprovação de pagamentos sandbox. A CI executa:
- H2 em memória para testes de aplicação.
- PostgreSQL 16 com migrações Flyway e validação de esquema.
- Validação de configuração Compose e build da imagem Docker.

## Estrutura

~~~text
backend/src/main/java/br/com/luisfillipe/pedidos/
  config/       Configuração de paginação
  controller/   Endpoints REST
  dto/          Contratos de entrada e saída
  exception/    Tratamento padronizado de erros
  model/        Entidades e enums
  repository/   Persistência e consultas
  security/     JWT e Spring Security
  service/      Regras de negócio e gateway de pagamento

backend/src/main/resources/db/migration/
  V1__create_order_management_schema.sql
  V2__authentication_and_payments.sql

docs/openapi.yaml
docker-compose.yml
~~~

## Escopo

Projeto de portfólio com autenticação, RBAC, pedidos, estoque, paginação e pagamentos simulados. O adaptador sandbox permite demonstrar o ciclo de pagamento sem credenciais externas. Antes de uso comercial/produção, é necessário integrar um provedor homologado, validar webhooks e políticas de fraude, adicionar observabilidade, gestão de segredos, rate limiting e políticas operacionais adequadas.

**Autor:** Luis Fillipe Backer Faria  
**GitHub:** [lfillipebf-ai](https://github.com/lfillipebf-ai)
