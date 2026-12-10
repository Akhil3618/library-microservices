# Library microservices

Two small Spring Boot services that work together over REST: a **book-service** that owns the catalog and the number of free copies, and a **loan-service** that lets members borrow and return books. Each service has its own database, and Docker Compose runs both.

Built with Java 21, Spring Boot 4, Spring Data JPA, `RestClient`, H2, Spring Boot Actuator and springdoc OpenAPI. Tested with JUnit, Mockito, MockMvc and `MockRestServiceServer`.

## Architecture

```mermaid
flowchart LR
    client([Client]) -->|"POST /api/loans"| loan["loan-service :8082"]
    client -->|"GET /api/books"| book["book-service :8081"]
    loan -->|"POST /api/books/{id}/checkout<br/>POST /api/books/{id}/return"| book
    loan --- loandb[(loans DB)]
    book --- bookdb[(books DB)]
```

**Borrowing a book**

```mermaid
sequenceDiagram
    participant C as Client
    participant L as loan-service
    participant B as book-service
    C->>L: POST /api/loans {bookId, memberId}
    L->>L: check member limits (max 3 active loans, not the same book twice)
    L->>B: POST /api/books/{id}/checkout
    alt a copy is free
        B-->>L: 200 book with availableCopies - 1
        L->>L: save loan (due in 14 days)
        L-->>C: 201 Created
    else no free copy
        B-->>L: 409 problem detail
        L-->>C: 409 with book-service's message
    else book-service down or timing out
        L-->>C: 503 Service Unavailable
    end
```

## What this project shows

- **Service to service calls with `RestClient`**, wrapped in one `BookClient` class that turns HTTP errors into the caller's own exceptions (404 becomes `BookNotFoundException`, 409 becomes a business rule error, connection errors and 5xx become 503).
- **Timeouts** on the HTTP client so a slow book-service does not hold loan-service threads.
- **Database per service.** A loan stores the book id and title as plain values. There is no foreign key across services.
- **No double booking of the last copy.** book-service takes a copy with one conditional `UPDATE ... WHERE available_copies > 0`, so two concurrent checkouts cannot both succeed.
- **A simple compensating action.** If loan-service has already taken a copy but cannot save the loan, it calls book-service again to put the copy back.
- **Consistent errors.** Both services return RFC 9457 problem details through a `@RestControllerAdvice`.
- **Configuration by environment.** loan-service reads `BOOK_SERVICE_URL`, which is `localhost` when run by hand and the Compose service name inside Docker.
- **Health checks** at `/actuator/health`, and Swagger UI on both services.

## Endpoints

**book-service** (port 8081)

| Method | Path | Description |
|---|---|---|
| POST | `/api/books` | Add a book |
| GET | `/api/books` | List books |
| GET | `/api/books/{id}` | Get one book |
| POST | `/api/books/{id}/checkout` | Take one copy (used by loan-service) |
| POST | `/api/books/{id}/return` | Put one copy back (used by loan-service) |

**loan-service** (port 8082)

| Method | Path | Description |
|---|---|---|
| POST | `/api/loans` | Borrow a book: `{"bookId": 1, "memberId": "M-101"}` |
| POST | `/api/loans/{id}/return` | Return a book |
| GET | `/api/loans?memberId=` | List loans, with an `overdue` flag |
| GET | `/api/loans/{id}` | Get one loan |

Three sample books are loaded into book-service at startup.

## How to run

### With Docker Compose

```bash
docker compose up --build
```

The images are built inside Docker, so no local JDK is needed for this. When both services are up you can run the end to end check (needs `curl` and `jq`):

```bash
bash scripts/smoke-test.sh
```

### Without Docker

You need JDK 21 or newer. Start each service in its own terminal:

```bash
./mvnw -pl book-service spring-boot:run
./mvnw -pl loan-service spring-boot:run
```

On Windows use `mvnw.cmd`. Swagger UI is at http://localhost:8081/swagger-ui.html and http://localhost:8082/swagger-ui.html.

### Try it

```bash
# borrow the only copy of "Clean Code"
curl -X POST localhost:8082/api/loans -H "Content-Type: application/json" -d '{"bookId": 3, "memberId": "M-1"}'

# a second member gets 409: no copies available
curl -X POST localhost:8082/api/loans -H "Content-Type: application/json" -d '{"bookId": 3, "memberId": "M-2"}'

# return it (use the id from the first response)
curl -X POST localhost:8082/api/loans/1/return
```

If book-service is stopped, the borrow call answers 503 instead of hanging or failing with a stack trace.

## Tests

```bash
./mvnw verify
```

| Service | Test class | What it checks |
|---|---|---|
| book-service | `BookServiceTest` | Checkout and return rules with a mocked repository |
| book-service | `BookRepositoryTest` | The conditional UPDATE queries against H2 |
| book-service | `BookControllerTest` | Status codes and validation errors |
| loan-service | `LoanServiceTest` | Member limits, due date, compensation when saving fails, return flow |
| loan-service | `BookClientTest` | How each book-service answer (200, 404, 409, 5xx, connection error) is handled |
| loan-service | `LoanControllerTest` | 201, 400 and 503 responses |
| loan-service | `LoanServiceApplicationTest` | The full context starts and health is UP |

The GitHub Actions workflow runs these tests, then builds the Docker images, starts them with Compose and runs `scripts/smoke-test.sh` against them.

## Limitations

This is a learning sized example, so some production concerns are left out on purpose:

- H2 in memory databases, so data resets on restart.
- No service discovery, API gateway or authentication.
- No retries or circuit breaker. Resilience4j would be the next step.
- The compensating call is best effort. A production system would use an outbox table or a message broker so that a crash between the two calls cannot leave a copy taken without a loan.
