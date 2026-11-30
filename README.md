# Sistema de Pedidos API

API REST para gerenciamento de clientes, catálogo, estoque e pedidos, desenvolvida como projeto acadêmico de portfólio.

## Visão geral

A aplicação permite cadastrar clientes e produtos, criar pedidos com vários itens, calcular os valores usando os preços persistidos no banco e acompanhar o ciclo de vida de cada pedido. A reserva de estoque é transacional e utiliza bloqueios pessimistas nos produtos; alterações de status também bloqueiam o pedido para impedir devolução duplicada de estoque em cancelamentos concorrentes.

## Tecnologias

- Java 17
- Spring Boot 3.5.6
- Spring Web e Bean Validation
- Spring Data JPA / Hibernate
- PostgreSQL 16
- Maven
- Docker e Docker Compose
- JUnit 5, MockMvc, H2 e PostgreSQL 16 para testes de integração
- GitHub Actions

## Funcionalidades

- Cadastro e consulta de clientes.
- Cadastro, consulta e atualização de produtos.
- Validação de campos e quantidades.
- Criação de pedidos com múltiplos itens.
- Cálculo do total no servidor com BigDecimal.
- Reserva de estoque dentro de transação.
- Consulta de pedidos por ID, lista e cliente.
- Fluxo de status: PENDING → CONFIRMED → SHIPPED → DELIVERED.
- Cancelamento permitido antes do envio, com devolução do estoque.
- DTOs para separar contratos HTTP das entidades JPA.
- Tratamento padronizado de erros de validação, dados inválidos e conflitos de integridade.

## Regras de negócio

1. Um pedido precisa pertencer a um cliente existente e conter ao menos um item.
2. Quantidades devem ser positivas; o cliente não informa preço nem total.
3. O preço unitário é copiado do cadastro do produto no momento da compra.
4. Se qualquer item não tiver estoque, a transação inteira é revertida.
5. Transições permitidas: PENDING → CONFIRMED/CANCELLED, CONFIRMED → SHIPPED/CANCELLED e SHIPPED → DELIVERED.
6. Pedidos entregues ou cancelados são estados finais.
7. Cancelar um pedido pendente ou confirmado devolve as quantidades reservadas ao estoque.
8. Bloqueios de linha no banco serializam operações concorrentes sobre estoque e status do pedido.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| GET | /api/customers | Lista clientes |
| GET | /api/customers/{id} | Consulta cliente |
| POST | /api/customers | Cadastra cliente |
| GET | /api/products | Lista produtos |
| GET | /api/products/{id} | Consulta produto |
| POST | /api/products | Cadastra produto |
| PUT | /api/products/{id} | Atualiza produto |
| GET | /api/orders | Lista pedidos |
| GET | /api/orders/{id} | Consulta pedido |
| GET | /api/orders/customer/{customerId} | Lista pedidos do cliente |
| POST | /api/orders | Cria pedido |
| PATCH | /api/orders/{id}/status | Atualiza status |

## Exemplos de requisição

Cliente:

~~~json
{"name":"Ana Souza","email":"ana@example.com"}
~~~

Produto:

~~~json
{"name":"Teclado mecânico","price":249.90,"stock":15}
~~~

Pedido:

~~~json
{"customerId":1,"items":[{"productId":1,"quantity":2}]}
~~~

Atualização de status:

~~~json
{"status":"CONFIRMED"}
~~~

## Executar com Docker

Requer Docker Desktop com Compose.

~~~bash
docker compose up --build
~~~

A API ficará disponível em http://localhost:8080. O PostgreSQL fica acessível localmente em localhost:5432. As portas são vinculadas ao loopback da máquina.

O Compose usa valores padrão apenas para desenvolvimento local. Para definir outra senha no PowerShell:

~~~powershell
$env:DB_PASSWORD = 'sua-senha-local'
docker compose up --build
~~~

Para encerrar, execute docker compose down. Os dados ficam no volume pedidos_data. Para apagar também os dados persistidos, use docker compose down -v.

## Executar localmente

Requer Java 17, Maven e PostgreSQL.

~~~bash
cd backend
mvn spring-boot:run
~~~

Por padrão, a aplicação conecta em jdbc:postgresql://localhost:5432/pedidos, usuário postgres, senha postgres. Esses valores são convenientes para desenvolvimento local; altere DB_URL, DB_USERNAME e DB_PASSWORD em outros ambientes.

## Testes e integração contínua

~~~bash
cd backend
mvn clean verify
~~~

Os testes de integração usam H2 em memória e MockMvc para validar criação de pedidos, cálculo de valores, reserva e devolução de estoque, rollback quando falta estoque, transições de status e rejeição de preços com mais de duas casas decimais.

O GitHub Actions executa a suíte com Java 17 em dois ambientes: H2 em memória e PostgreSQL 16. Assim, a CI também verifica o comportamento das consultas com bloqueio pessimista no banco utilizado pelo projeto.

## Arquitetura

~~~text
backend/src/main/java/br/com/luisfillipe/pedidos/
  controller/   Endpoints REST
  dto/          Contratos de entrada e saída
  exception/    Erros e tratamento global
  model/        Entidades JPA e status
  repository/   Consultas e persistência
  service/      Regras de negócio e transações
~~~

## Escopo e limitações

Projeto educacional de portfólio, não destinado a produção sem evolução adicional. Ainda não inclui autenticação/autorização, pagamento real, observabilidade avançada, paginação ou migrações versionadas do banco. As credenciais padrão do Compose são apenas para desenvolvimento local.

**Autor:** Luis Fillipe Backer Faria  
**GitHub:** [lfillipebf-ai](https://github.com/lfillipebf-ai)