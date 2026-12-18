# Store API

A small inventory REST API for a computer shop: **categories**, **suppliers** and **products**.
Each product belongs to exactly one category and one supplier and has a price and a stock quantity.

Java 21 · Spring Boot 4.1.2 · PostgreSQL · Maven

## Requirements

- Java 21 (`java -version`)
- PostgreSQL running on `localhost:5432`

## Database setup

```bash
psql -U postgres -c "CREATE USER store WITH PASSWORD 'store';" \
     -c "CREATE DATABASE store OWNER store;"
```

Then run the schema once against the `store` database (as the `store` user, so it owns the tables):

```bash
psql -U store -d store -f database/schema.sql
```

The application starts with `spring.jpa.hibernate.ddl-auto=validate`, so Hibernate only
checks that the entities match those tables. If they do not, the application refuses to start.

## Run

```bash
./mvnw spring-boot:run
```

The API listens on `http://localhost:8080`.

## Endpoints

All paths start with `/api`.

| Method + path | Success | Notes |
|---|---|---|
| `GET /api/categories` | 200 list | |
| `GET /api/categories/{id}` | 200 | 404 if missing |
| `POST /api/categories` | 201 + `Location` | |
| `PUT /api/categories/{id}` | 200 | 404 if missing |
| `DELETE /api/categories/{id}` | 204 | 404 if missing, 409 if it still has products |
| `GET /api/categories/{id}/products` | 200 list | 404 if the category does not exist |
| `GET /api/suppliers` | 200 list | |
| `GET /api/suppliers/{id}` | 200 | 404 if missing |
| `POST /api/suppliers` | 201 + `Location` | |
| `PUT /api/suppliers/{id}` | 200 | 404 if missing |
| `DELETE /api/suppliers/{id}` | 204 | 404 if missing, 409 if it still has products |
| `GET /api/suppliers/{id}/products` | 200 list | 404 if the supplier does not exist |
| `GET /api/products` | 200 list | |
| `GET /api/products/{id}` | 200 | 404 if missing |
| `POST /api/products` | 201 + `Location` | 404 if `categoryId` or `supplierId` does not exist |
| `PUT /api/products/{id}` | 200 | full replace, 404 for the product or the missing category/supplier |
| `DELETE /api/products/{id}` | 204 | 404 if missing |
| `POST /api/products/{id}/sell` | 200 | `{"quantity": n}`, stock goes down |
| `POST /api/products/{id}/restock` | 200 | `{"quantity": n}`, stock goes up |

## Business rules

Violations return **409 Conflict** unless stated otherwise.

1. No two products with the same name (case-insensitive).
2. Selling more than the current stock is refused; selling exactly the stock is allowed.
3. A product price may not change by more than 50% of the current price in one `PUT`
   (neither up nor down).
4. No two categories with the same name (case-insensitive).
5. No two suppliers with the same name (case-insensitive).
6. A category or supplier that still has products cannot be deleted.

A request that mentions an id of another table which does not exist returns **404**
(for example `no category with id 9`).

## Error format

Every error has the same shape:

```json
{
  "status": 400,
  "error": "Bad Request",
  "message": "some fields are invalid",
  "fields": { "price": "price must be greater than 0" },
  "timestamp": "2026-12-19T12:00:00"
}
```

`fields` is only present for validation errors.

## Swagger UI

<http://localhost:8080/swagger-ui.html> (the OpenAPI spec is at `/v3/api-docs`).

## Trying it out

`requests.http` holds every endpoint with a success case plus an error case for
each kind of failure (validation, broken JSON, non-numeric id, 404, every 409,
405 on `PATCH`). Open it in IntelliJ IDEA or VS Code with the REST Client
extension and run it top to bottom: later requests reuse the ids created by
earlier ones through `{{createCategory.response.body.id}}`.

`scripts/smoke-test.sh` does the same thing from the terminal:

```bash
./scripts/smoke-test.sh
```

It creates its own rows (names carry a timestamp suffix), prints `PASS`/`FAIL`
per check and exits non-zero if anything failed, so it can be run repeatedly
against the same database.
