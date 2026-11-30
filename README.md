# VideoGamesShop

Full-stack digital video game storefront built with **Java 21 / Spring Boot 4** and **React 19**.
The application provides a REST API for browsing the game catalog, managing reference entities (developers, publishers, categories), JWT-based registration and authentication with token revocation, a persistent shopping cart, order checkout and payment with purchase-price snapshots, a user game library, an SPA frontend, database migrations, caching, and automated CI/CD.

---

## Tech Stack

### Backend
- **Java 21**, **Spring Boot 4.0.2** (`spring-boot-starter-webmvc`, `data-jpa`, `security`, `validation`, `cache`, `actuator`, `aspectj`, `flyway`)
- **PostgreSQL 16** + **Flyway** (`V1__init_schema.sql`, `V2__shopping_cart_and_order_payment.sql`, `ddl-auto: validate`)
- **JWT (`jjwt 0.12.7`)** + `BCryptPasswordEncoder(12)` + `revoked_tokens` table with scheduled cleanup (`@Scheduled`)
- **Caffeine** — TTL-based caching with stats for paginated and filtered game catalog queries
- **Springdoc OpenAPI 3** (`/swagger-ui.html`)
- **AOP & Logback** — aspect-based logging for slow/failing service calls and rolling log files

### Frontend
- **React 19**, **Vite 8**, **Mantine 9**, **TanStack Query 5**, **React Router 7**, **React Hook Form + Zod**, **Axios**
- Production bundle is served directly by Spring Boot from `src/main/resources/static` with SPA route forwarding

### Quality, Testing & DevOps
- **JUnit 5 + Mockito + MockMvc (`@WebMvcTest`, `@DataJpaTest`, `@SpringBootTest`) + Testcontainers (PostgreSQL 16)**
- **Checkstyle** and **JaCoCo** integrated into Maven (`./mvnw verify`)
- **Docker** (multi-stage build) + **Docker Compose** + **GitHub Actions CI/CD** + **Render Blueprint**

---

## Key Architectural Highlights

- **N+1-Free Pagination with `JOIN FETCH`:** `GameRepository` uses a two-step query strategy (paginating matching IDs via `GROUP BY` + `HAVING COUNT(DISTINCT c.id)` for category intersections, followed by `LEFT JOIN FETCH` hydration preserving sort order). `spring.jpa.open-in-view` is disabled.
- **Full Storefront Purchase Lifecycle (`Cart -> Order -> Payment -> Library`):**
  - Prices use exact `BigDecimal` (`NUMERIC(12, 2)`).
  - Customers add games to a persistent server-side cart (`cart_items`). Checkout (`POST /api/orders`) creates a `PENDING` order capturing item title and price snapshots and clears the cart without unlocking games yet.
  - Payment (`POST /api/orders/{id}/pay`) uses optimistic locking (`@Version`) to validate order state and duplicate ownership checks before transitioning to `PAID`, recording `paidAt`, and unlocking games in the customer's library.
  - Unpaid `PENDING` orders can be cancelled (`POST /api/orders/{id}/cancel` -> `CANCELLED`).
  - Referential integrity guards return `409 Conflict` when attempting to delete developers, publishers, or categories linked to games, or games present in user libraries or non-cancelled orders.
- **Security (JWT + RBAC):**
  - Public endpoints: `POST /api/auth/login`, `POST /api/auth/register` (always assigns `USER` role), `/actuator/health`, `/swagger-ui.html`.
  - Customer (`USER`): catalog browsing, shopping cart (`/api/cart/**`), order checkout/payment/cancellation (`/api/orders`, `/api/orders/{id}/pay`, `/api/orders/{id}/cancel`, `/api/orders/my`), profile and owned library (`/api/me`).
  - Administrator (`ADMIN`): CRUD management for games, developers, publishers, categories, and users, plus viewing all orders.
  - Initial administrator bootstrap runs safely on startup via `AdminBootstrapRunner` only when `APP_BOOTSTRAP_ADMIN_USERNAME` and `APP_BOOTSTRAP_ADMIN_PASSWORD` are set and no `ADMIN` account exists yet.
- **Unified Error Contract (`GlobalExceptionHandler`):** consistent `ApiErrorResponse` payloads across `400`, `401`, `403`, `404`, `405`, `409`, and `500` responses without leaking raw SQL/constraint details.

---

## Quick Start with Docker Compose

1. Copy the environment template:
   ```bash
   cp .env.example .env
   ```
2. Build and start PostgreSQL 16 and the application:
   ```bash
   docker compose up --build
   ```
3. Open in your browser:
   - Web UI: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - Healthcheck: `http://localhost:8080/actuator/health`

When `APP_DEMO_SEED_ENABLED=true` (enabled by default in `.env.example`), the first startup on an empty database seeds demo games, categories, developers, publishers, and sample accounts:
- **Administrator:** `admin` / `AdminPass123!` (configured via `.env`)
- **Customer:** `player_one` / `PlayerPass123!` (starts with 2 owned games and 1 game in the cart, or register a new customer on the login page)

---

## Local Development & Verification

### Backend & Tests
```bash
# Unit tests, @WebMvcTest, @DataJpaTest, @SpringBootTest (H2 PostgreSQL mode + Flyway),
# Testcontainers (PostgreSQL 16), Checkstyle, and JaCoCo coverage report
./mvnw -B verify
```
On Windows PowerShell:
```powershell
.\mvnw.cmd -B verify
```
The coverage report is generated at `target/site/jacoco/index.html`.

### Frontend (HMR Dev Mode)
```bash
cd frontend
npm ci
npm run dev
```
The Vite dev server runs at `http://localhost:5173` and proxies `/api/**` to `http://localhost:8080`. To lint and sync the production bundle into `src/main/resources/static`:
```bash
npm run lint
npm run build
```

---

## Core API Endpoints

| Module | Method & Path | Access | Description |
|--------|---------------|--------|-------------|
| Auth | `POST /api/auth/register` | Public | Register a customer (`USER`) and issue a JWT |
| Auth | `POST /api/auth/login` | Public | Authenticate with username and password |
| Auth | `POST /api/auth/logout` | Authenticated | Revoke the current JWT (`revoked_tokens`) |
| Profile | `GET /api/me` | Authenticated | Current user profile and game library |
| Cart | `GET /api/cart` | Authenticated | Shopping cart items and total amount |
| Cart | `POST /api/cart/items/{gameId}` | Authenticated | Add a game to the cart |
| Cart | `DELETE /api/cart/items/{gameId}` | Authenticated | Remove a game from the cart |
| Cart | `DELETE /api/cart` | Authenticated | Clear all items from the cart |
| Orders | `POST /api/orders` | Authenticated | Create a `PENDING` order from the cart |
| Orders | `POST /api/orders/{id}/pay` | Owner | Pay an order (`PAID`) and unlock games in the library |
| Orders | `POST /api/orders/{id}/cancel` | Owner / `ADMIN` | Cancel an unpaid order (`CANCELLED`) |
| Orders | `GET /api/orders/my` | Authenticated | List orders for the current user |
| Orders | `GET /api/orders/{id}` | Owner / `ADMIN` | Get order details |
| Orders | `GET /api/orders` | `ADMIN` | List all orders |
| Games | `GET /api/games` | Authenticated | Paginated catalog with filters (`categoryIds`, `publisherId`, `title`, `excludedGameIds`) |
| Games | `GET /api/games/{id}` | Authenticated | Get game details |
| Games | `POST/PUT/DELETE /api/games/**` | `ADMIN` | Manage games |
| Developers | `GET /api/developers` | `ADMIN` | List developers |
| Developers | `GET /api/developers/{id}` | Authenticated | Get developer details |
| Developers | `POST /api/developers/with-games` | `ADMIN` | Atomically create a developer with a batch of games |
| Publishers / Categories | `GET /api/publishers/**`, `/api/categories/**` | Authenticated | Browse publishers and categories (`POST/PUT/DELETE` — `ADMIN`) |
| Users | `GET/POST/PUT/DELETE /api/users/**` | `ADMIN` (`GET /{id}` — Owner/`ADMIN`) | Manage users and libraries |

Full API documentation is available in Swagger UI (`/swagger-ui.html`) and OpenAPI JSON (`/api-docs`).
Deployment instructions for Render and GitHub Actions CI/CD are available in [DEPLOYMENT.md](DEPLOYMENT.md).
