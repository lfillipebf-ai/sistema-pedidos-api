# Sistema de Pedidos API

[![CI](https://github.com/lfillipebf-ai/sistema-pedidos-api/actions/workflows/ci.yml/badge.svg?branch=main)](https://github.com/lfillipebf-ai/sistema-pedidos-api/actions/workflows/ci.yml)
[![Java](https://img.shields.io/badge/Java-17-blue)](https://adoptium.net/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.5.16-6DB33F)](https://spring.io/projects/spring-boot)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-16-4169E1)](https://www.postgresql.org/)

API REST para gerenciamento de clientes, catálogo, estoque e pedidos, desenvolvida como projeto acadêmico de portfólio.

## Visão geral

A aplicação permite cadastrar clientes e produtos, criar pedidos com vários itens, calcular os valores usando os preços persistidos no banco e acompanhar o ciclo de vida de cada pedido. A reserva de estoque é transacional e utiliza bloqueios pessimistas nos produtos; alterações de status também bloqueiam o pedido para impedir devolução duplicada de estoque em cancelamentos concorrentes.

O contrato HTTP está documentado em [OpenAPI 3.1](docs/openapi.yaml). O esquema PostgreSQL é versionado com Flyway e validado pelo Hibernate na inicialização.

## Tecnologias

- Java 17
- Spring Boot 3.5.16
- Spring Web e Bean Validation
- Spring Data JPA / Hibernate
- PostgreSQL 16
- Flyway para migrações versionadas
- Maven
- Docker e Docker Compose
- JUnit 5, MockMvc, H2 e PostgreSQL 16 para testes de integração
- GitHub Actions e Dependabot

## Funcionalidades

- Cadastro e consulta de clientes.
- Cadastro, consulta e atualização de produtos.
- Validação de campos, preços e quantidades.
- Criação de pedidos com múltiplos itens e consolidação de linhas repetidas do mesmo produto.
- Cálculo do total no servidor com BigDecimal; preço e total nunca são aceitos do cliente.
- Reserva de estoque dentro de transação, com bloqueio de linhas e rollback integral em caso de falha.
- Consulta de pedidos por ID, lista e cliente.
- Fluxo de status: PENDING → CONFIRMED → SHIPPED → DELIVERED.
- Cancelamento permitido antes do envio, com devolução do estoque exatamente uma vez.
- DTOs para separar contratos HTTP das entidades JPA.
- Tratamento padronizado de erros de validação, requisições malformadas, recursos inexistentes e conflitos de integridade.
- Migrações SQL imutáveis e verificadas em PostgreSQL na CI.

## Regras de negócio

1. Um pedido precisa pertencer a um cliente existente e conter ao menos um item.
2. Quantidades devem ser positivas; linhas repetidas do mesmo produto são consolidadas.
3. O cliente não informa preço nem total: o preço unitário é copiado do cadastro no momento da compra.
4. Se qualquer item não tiver estoque, a transação inteira é revertida.
5. Transições permitidas: PENDING → CONFIRMED/CANCELLED, CONFIRMED → SHIPPED/CANCELLED e SHIPPED → DELIVERED.
6. Pedidos entregues ou cancelados são estados finais.
7. Cancelar um pedido pendente ou confirmado devolve as quantidades reservadas ao estoque.
8. Bloqueios de linha no banco serializam operações concorrentes sobre estoque e status do pedido.
9. Cada pedido possui no máximo uma linha por produto; a API consolida linhas repetidas antes de persistir.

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

Consulte [docs/openapi.yaml](docs/openapi.yaml) para parâmetros, esquemas de entrada e saída e respostas HTTP.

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

A API ficará disponível em http://localhost:8080. O PostgreSQL fica acessível localmente em localhost:5432. As portas são vinculadas ao loopback da máquina. O banco é criado e atualizado automaticamente pelo Flyway; o processo da API roda como usuário não privilegiado no contêiner.

O Compose usa valores padrão apenas para desenvolvimento local. Para definir outra senha no PowerShell:

~~~powershell
$env:DB_PASSWORD = 'sua-senha-local'
docker compose up --build
~~~

Para encerrar, execute `docker compose down`. Os dados ficam no volume `pedidos_data`. Para apagar também os dados persistidos, use `docker compose down -v`.

## Executar localmente

Requer Java 17, Maven e PostgreSQL 16.

~~~bash
cd backend
mvn spring-boot:run
~~~

Por padrão, a aplicação conecta em `jdbc:postgresql://localhost:5432/pedidos`, usuário `postgres`, senha `postgres`. Esses valores são convenientes apenas para desenvolvimento local; altere `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` em outros ambientes.

## Migrações do banco

As migrações ficam em `backend/src/main/resources/db/migration`.

- A migração inicial cria tabelas, chaves estrangeiras, restrições e índices.
- Novas alterações devem ser adicionadas em novos arquivos versionados, sem editar migrações já aplicadas.
- Fora do perfil de testes, o Hibernate usa `ddl-auto=validate`: valida o esquema, mas não altera a estrutura do banco.
- A suíte H2 cria um esquema descartável; a etapa PostgreSQL da CI habilita Flyway e valida o esquema real.

## Testes e integração contínua

~~~bash
cd backend
mvn clean verify
~~~

A suíte de integração com MockMvc cobre cadastro e consulta de clientes e produtos, atualização de produto, criação e consulta de pedidos, cálculo de valores, consolidação de itens repetidos, reserva e devolução de estoque, rollback quando falta estoque, transições de status, referências inexistentes e validação de payloads.

O GitHub Actions executa a suíte com Java 17 em dois ambientes:
- H2 em memória para feedback rápido.
- PostgreSQL 16 com execução das migrações Flyway e validação do mapeamento Hibernate.
- Build da imagem Docker e validação da configuração do Docker Compose.

O Dependabot verifica semanalmente atualizações das dependências Maven, GitHub Actions e imagens Docker.

## Arquitetura

~~~text
backend/src/main/java/br/com/luisfillipe/pedidos/
  controller/   Endpoints REST
  dto/          Contratos de entrada e saída
  exception/    Erros e tratamento global
  model/        Entidades JPA e status
  repository/   Consultas e persistência
  service/      Regras de negócio e transações

backend/src/main/resources/
  db/migration/ Migrações SQL versionadas

docs/
  openapi.yaml  Contrato OpenAPI 3.1
~~~

## Escopo e limitações

Projeto educacional de portfólio. Não deve ser exposto como serviço de produção sem uma etapa adicional de segurança e operação. Ainda não inclui autenticação/autorização, pagamentos reais, observabilidade avançada ou paginação nas listagens. As credenciais padrão do Compose são exclusivamente para desenvolvimento local.

**Autor:** Luis Fillipe Backer Faria  
**GitHub:** [lfillipebf-ai](https://github.com/lfillipebf-ai)
