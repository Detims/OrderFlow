# OrderFlow

OrderFlow is a Spring Boot backend project built around two microservices: `order-service` and `inventory-service`. It uses separate PostgreSQL databases and asynchronous messaging through Amazon SQS.

## What happens when an order is submitted

1. `order-service` validates the request, writes a `PENDING` order, and publishes an `ReservationRequested` message.
2. `inventory-service` handles the message in a database transaction. A conditional SQL update reserves stock only when enough is available; row records are uniquely identified by `reservation_outcomes.order_id`.
3. Inventory publishes an `ReservationResult`. `order-service` consumes it and changes the order to `CONFIRMED` or `REJECTED`, ignoring results for orders that are already finalized.
4. SQS messages are deleted only after the database work and result publication succeed. A crash can cause redelivery, which is why both sides are idempotent.

This is an educational MVP. Order creation and SQS publishing are separate operations. If publishing fails after the order is saved, the order can remain `PENDING`. A transactional outbox is a stretch goal.

## Requirements

- Java 25 (JDK 25)
- Maven 3.6.3+
- Docker Desktop with Docker Compose

## Run locally

To get started immediately, copy `.env.example` to `.env` and set `AWS_ACCESS_KEY_ID` and `AWS_SECRET_ACCESS_KEY` to `test`. From this repository directory:

```
docker compose up -d --build
```

Compose starts two separate PostgreSQL databases, LocalStack with the two SQS queues, and both services. The first build downloads Maven dependencies and container images.

Check health:

### Powershell
```powershell
Invoke-RestMethod http://localhost:8081/api/health
Invoke-RestMethod http://localhost:8082/api/health
```

### Bash
```bash
curl -fsS http://localhost:8081/api/health
curl -fsS http://localhost:8082/api/health
```

## Try an order

Create a SKU with 5 units. On a rerun, replace every `BOOK-1` to a different fixed SKU such as `BOOK-2`:

### Powershell
```powershell
Invoke-RestMethod -Method Post -Uri http://localhost:8081/api/inventory `
  -ContentType 'application/json' -Body '{"sku": "BOOK-1","quantity":5}'
```

### Bash
```bash
curl -fsS http://localhost:8081/api/inventory \
  -H 'Content-Type: application/json' \
  -d "{\"sku\":\"BOOK-1\",\"quantity\":5}"
```

Submit an order:

### Powershell
```powershell
$order = Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/orders `
  -ContentType 'application/json' -Body '{"sku":"BOOK-1","quantity":2}'
```

### Bash
```bash
curl -fsS http://localhost:8082/api/orders \
  -H 'Content-Type: application/json' \
  -d "{\"sku\":\"BOOK-1\",\"quantity\":2}"
```

The create endpoint responds with status `PENDING` and an ID. Poll that order until the status becomes `CONFIRMED` or `REJECTED`:

### Powershell
```powershell
Invoke-RestMethod "http://localhost:8082/api/orders/$($order.id)"
```

### Bash
```bash
read -r -p 'Order ID from the response: ' order_id
curl -fsS "http://localhost:8082/api/orders/$order_id"
```

Wait for `CONFIRMED`, then try requesting more units; repeat polling until it shows `REJECTED`; verify the SKU still has 3 units:

### Powershell
```powershell
$order2 = Invoke-RestMethod -Method Post -Uri http://localhost:8082/api/orders `
  -ContentType 'application/json' -Body '{"sku":"BOOK-1","quantity":99}'
Invoke-RestMethod "http://localhost:8082/api/orders/$($order2.id)"
Invoke-RestMethod http://localhost:8081/api/inventory/BOOK-1
```

### Bash
```bash
curl -fsS http://localhost:8082/api/orders \
  -H 'Content-Type: application/json' \
  -d "{\"sku\":\"BOOK-1\",\"quantity\":99}"

read -r -p 'Second order ID from the response: ' rejected_id
curl -fsS "http://localhost:8082/api/orders/$rejected_id"
curl -fsS "http://localhost:8081/api/inventory/BOOK-1"
```

## Run tests

With Java and Maven installed, run from the repository root:

Regular tests with PostgreSQL and LocalStack running:

```bash
mvn test
```

To include end-to-end testing with the full stack running:

### Powershell
```powershell
$env:RUN_E2E = 'true'
mvn test
```

### Bash
```bash
RUN_E2E=true mvn test
```

The tests include focused checks for reservation outcomes and duplicate-message handling. The end-to-end flow also needs both Java services running and `RUN_E2E=true`.

## Run services from the IDE

Start only infrastructure first with `docker compose up order-db inventory-db localstack`. Set these environment variables in the run configuration for both Spring Boot applications:

```text
AWS_REGION=us-west-2
AWS_ENDPOINT_URL=http://localhost:4566
AWS_ACCESS_KEY_ID=test
AWS_SECRET_ACCESS_KEY=test
ORDERFLOW_SQS_POLLING_ENABLED=true
```

For order-service, also set `DB_URL=jdbc:postgresql://localhost:5433/orders`. For inventory-service, set `DB_URL=jdbc:postgresql://localhost:5434/inventory`. Both use `DB_USER=orderflow` and `DB_PASSWORD=local-dev-only` by default. Use `SERVER_PORT=8081` for inventory and `SERVER_PORT=8082` for orders.

LocalStack's `test` credentials are fake local-only values. Never put real AWS keys in `.env`, `application.yaml`, source code, Dockerfiles, or committed files. For future AWS development, use AWS IAM Identity Center / SSO and the AWS SDK default credential provider chain (for example, an `AWS_PROFILE` set in your local shell). In AWS, prefer an IAM role attached to the runtime. Do not pass personal AWS credentials into these containers. This MVP defaults to LocalStack and makes no AWS calls.

## Endpoints

| Service | Endpoint | Purpose |
|---|---|---|
| order-service | `POST /api/orders` | Create an order |
| order-service | `GET /api/orders/{id}` | Read order status |
| inventory-service | `GET /api/inventory` | List stock levels |
| inventory-service | `GET /api/inventory/{sku}` | Get inventory item by SKU |
| inventory-service | `POST /api/inventory` | Create a SKU with initial stock |
| inventory-service | `POST /api/reserve` | Reserve stock for an existing SKU |
| both | `GET /api/health` | Health status |

## Configuration

Each service supports environment overrides for `DB_URL`, `DB_USER`, `DB_PASSWORD`, `AWS_REGION`, `AWS_ENDPOINT_URL`, `ORDER_REQUEST_QUEUE`, and `ORDER_RESULT_QUEUE`. Running from the IDE requires `ORDERFLOW_SQS_POLLING_ENABLED=true`. Local development should use the Compose LocalStack endpoint.

## Next steps (stretch goals)

- Add a transactional outbox and a publisher retry loop to close the order-write/message-publish gap.
- Add Testcontainers integration tests for PostgreSQL and LocalStack.
- Add SQS dead-letter queues, visibility timeout tuning, structured logs, metrics, and tracing.
- Add authentication and authorization before exposing write endpoints.
- Deploy to AWS and add infrastructure as code only after the local flow and cost controls are understood.
