# Order Booking & Portfolio API

A Spring Boot microservice for managing stock orders and trader portfolios on a concurrent trading desk.

---

## How to Run

**Prerequisites:** Java 21+, no other setup required (uses embedded H2).

```bash
./gradlew bootRun
```

The API is available at `http://localhost:8080`.  
The H2 console (dev only) is at `http://localhost:8080/h2-console` — JDBC URL: `jdbc:h2:mem:tradingdb`.

### Run tests

```bash
./gradlew test
```

---

## API Reference

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/v1/api/orders` | Place an order |
| POST | `/v1/api/orders/{id}/fill` | Fill a pending order |
| POST | `/v1/api/orders/{id}/cancel` | Cancel a pending order |
| GET | `/v1/api/portfolio/{traderId}` | Get trader's portfolio |
| POST | `/v1/api/portfolio/{traderId}` | Add holdings to portfolio |
| GET | `/v1/api/overlap/{traderId}` | Sector overlap analysis |

### Example: Place a BUY order

```bash
curl -X POST http://localhost:8080/v1/api/orders \
  -H "Content-Type: application/json" \
  -d '{"traderId":"T001","stock":"AAPL","sector":"TECH","quantity":50,"side":"BUY"}'
```

### Example: Get portfolio

```bash
curl http://localhost:8080/v1/api/portfolio/T001
```

Response:
```json
{
  "traderId": "T001",
  "positions": { "AAPL": 150, "TSLA": 80 },
  "sectorBreakdown": { "TECH": 230 }
}
```

---

## Key Design Decisions

### Concurrency: Pessimistic locking on the pending-order count

The "max 3 pending orders" rule is a classic check-then-act race condition.
Without locking, two concurrent threads can both read `count = 2` and both
insert a third order — resulting in 4 pending orders.

**Fix:** `countByTraderIdAndStatusForUpdate` issues a `SELECT ... FOR UPDATE`
(via `@Lock(PESSIMISTIC_WRITE)`) which serializes concurrent transactions for
the same trader at the DB level. The winning transaction holds the lock; the
loser blocks until commit, then re-evaluates the count correctly.

**Trade-off:** This slightly increases lock contention for high-frequency
traders. An alternative — optimistic locking with a `@Version` column on a
`TraderState` aggregate — would reduce contention at the cost of retry logic
in the application layer.

### Sell validation at both placement and fill time

A SELL is rejected at `placeOrder` if the trader lacks shares. The same check
runs again at `fillOrder` because the trader's holdings could change between
placement and fill (e.g. another SELL order fills first). This double-guard
keeps the portfolio consistent even under concurrent load.

### Overlap calculation: pure Java, no DB

`OverlapCalculator` and `BasketConstants` are plain Java classes with zero
framework dependencies. This satisfies the assignment requirement and makes
the logic trivially unit-testable without any Spring context.

### Schema: `ddl-auto=none` + explicit `schema.sql`

`spring.jpa.hibernate.ddl-auto=none` keeps Hibernate out of schema management.
`schema.sql` is the single source of truth for table definitions, constraints
(`CHECK`, `UNIQUE`), and indexes — easy to review, version-control, and port
to a real DB.

### Error handling: `GlobalExceptionHandler`

`@RestControllerAdvice` catches all domain exceptions and maps them to
structured JSON with consistent fields (`timestamp`, `status`, `error`,
`message`). No stack traces leak to the client.

---

## Intentionally Skipped (with reasons)

| Item | Reason |
|------|--------|
| Authentication / JWT | Out of scope for the assignment; a real desk would add Spring Security |
| Trader entity / trader validation | The spec doesn't define a trader table. `traderId` is treated as an opaque string. |
| Pagination on list endpoints | Not required by the spec; trivial to add with `Pageable` |
| Integration tests | Unit tests cover all business logic. A full integration test suite would use `@SpringBootTest` + Testcontainers for a real PostgreSQL instance |
| Production DB config | H2 is used for simplicity. Swap `application.properties` for a PostgreSQL datasource with connection pooling (HikariCP — already bundled by Spring Boot) |

---

## Trade-offs

- **H2 vs PostgreSQL:** H2's `SELECT ... FOR UPDATE` behaves correctly for the
  pessimistic-lock pattern but doesn't test production-level locking semantics.
  The switch to PostgreSQL is a one-line datasource change.
- **`@Lock` on a `@Query`:** Works cleanly but ties the concurrency strategy to
  the JPA layer. A more explicit alternative is a dedicated "trader lock" table
  row or a Redis distributed lock for multi-node deployments.
