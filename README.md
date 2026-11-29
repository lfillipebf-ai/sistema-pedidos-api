# Sistema de Pedidos API

API REST para gerenciamento de clientes, catálogo, estoque e pedidos, desenvolvida como projeto acadêmico de portfólio.

## Visão geral

A aplicação permite cadastrar clientes e produtos, criar pedidos com vários itens, calcular os valores usando os preços persistidos no banco e acompanhar o ciclo de vida de cada pedido. A reserva de estoque é transacional e utiliza bloqueio pessimista dos produtos para reduzir o risco de venda concorrente do mesmo saldo.

## Tecnologias

- Java 17
- Spring Boot 3.5.6
- Spring Web e Bean Validation
- Spring Data JPA / Hibernate
- PostgreSQL 16
- Maven
- Docker e Docker Compose
- GitHub Actions

## Funcionalidades

- Cadastro e consulta de clientes.
- Cadastro, consulta e atualização de produtos.
- Validação de campos e quantidades.
- Criação de pedidos com múltiplos itens.
- Cálculo do total no servidor com `BigDecimal`.
- Reserva de estoque dentro de transação.
- Consulta de pedidos por ID, lista e cliente.
- Fluxo de status: `PENDING → CONFIRMED → SHIPPED → DELIVERED`.
- Cancelamento permitido antes do envio, com devolução do estoque.
- Respostas de erro HTTP padronizadas.

## Regras de negócio

1. Um pedido precisa pertencer a um cliente existente e conter ao menos um item.
2. Quantidades devem ser positivas; o cliente não informa preço nem total.
3. O preço unitário é copiado do cadastro do produto no momento da compra.
4. Se qualquer item não tiver estoque, a transação inteira é revertida.
5. Pedidos entregues ou cancelados não podem mudar de status.
6. Cancelar um pedido pendente ou confirmado devolve as quantidades reservadas ao estoque.

## Endpoints

| Método | Rota | Descrição |
|---|---|---|
| GET | `/api/customers` | Lista clientes |
| GET | `/api/customers/{id}` | Consulta cliente |
| POST | `/api/customers` | Cadastra cliente |
| GET | `/api/products` | Lista produtos |
| GET | `/api/products/{id}` | Consulta produto |
| POST | `/api/products` | Cadastra produto |
| PUT | `/api/products/{id}` | Atualiza produto |
| GET | `/api/orders` | Lista pedidos |
| GET | `/api/orders/{id}` | Consulta pedido |
| GET | `/api/orders/customer/{customerId}` | Lista pedidos do cliente |
| POST | `/api/orders` | Cria pedido |
| PATCH | `/api/orders/{id}/status` | Atualiza status |

### Exemplos

Criar cliente:
```json
{"name":"Ana Souza","email":"ana@example.com"}
```

Criar produto:
```json
{"name":"Teclado mecânico","price":249.90,"stock":15}
```

Criar pedido:
```json
{"customerId":1,"items":[{"productId":1,"quantity":2}]}
```

Atualizar status:
```json
{"status":"CONFIRMED"}
```

## Executar com Docker

Requer Docker Desktop com Compose.

```bash
docker compose up --build
```

A API ficará disponível em `http://localhost:8080`. Para encerrar:

```bash
docker compose down
```

Os dados do PostgreSQL ficam no volume nomeado `pedidos_data`. Para apagar também os dados persistidos, use `docker compose down -v`.

## Executar localmente

Requer Java 17, Maven e PostgreSQL.

```bash
cd backend
mvn spring-boot:run
```

Por padrão, a aplicação conecta em `jdbc:postgresql://localhost:5432/pedidos`, usuário `postgres`, senha `postgres`. Esses valores são convenientes para desenvolvimento local; altere as variáveis `DB_URL`, `DB_USERNAME` e `DB_PASSWORD` em outros ambientes.

## Verificação

```bash
cd backend
mvn clean verify
```

O GitHub Actions executa a verificação com Java 17 em pushes e pull requests.

## Estrutura

```text
backend/
  src/main/java/br/com/luisfillipe/pedidos/
    controller/   # Endpoints REST e contratos de entrada/saída
    model/        # Entidades e status
    repository/   # Persistência JPA
  src/main/resources/
  pom.xml
docker-compose.yml
```

## Escopo e limitações

Projeto educacional de portfólio, não destinado a produção sem evolução adicional. Ainda não inclui autenticação/autorização, pagamento real, observabilidade avançada, paginação ou migrações versionadas do banco.

**Autor:** Luis Fillipe Backer Faria  
**GitHub:** [lfillipebf-ai](https://github.com/lfillipebf-ai)
