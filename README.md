# VideoGamesShop

Full-stack веб-приложение интернет-магазина видеоигр на **Java 21 / Spring Boot 4** и **React 19**.  
Проект включает REST API для каталога игр, справочников (разработчики, издатели, категории), аутентификации и регистрации на JWT с отзывом токенов, корзины, оформления и оплаты заказов с фиксацией цены покупки, библиотеки игр, а также SPA-интерфейс, миграции БД, кэширование и автоматизированный CI/CD.

---

## Стек технологий

### Backend
- **Java 21**, **Spring Boot 4.0.2** (`spring-boot-starter-webmvc`, `data-jpa`, `security`, `validation`, `cache`, `actuator`, `aspectj`, `flyway`)
- **PostgreSQL 16** + **Flyway** (`V1__init_schema.sql`, `V2__shopping_cart_and_order_payment.sql`, `ddl-auto: validate`)
- **JWT (`jjwt 0.12.7`)** + `BCryptPasswordEncoder(12)` + таблица отозванных токенов `revoked_tokens` с периодической очисткой по `@Scheduled`
- **Caffeine** — кэширование пагинированных и фильтрованных запросов каталога игр с TTL и статистикой
- **Springdoc OpenAPI 3** (`/swagger-ui.html`)
- **AOP & Logback** — отслеживание медленных и ошибочных вызовов сервисов и ротация логов

### Frontend
- **React 19**, **Vite 8**, **Mantine 9**, **TanStack Query 5**, **React Router 7**, **React Hook Form + Zod**, **Axios**
- Собранный бандл отдаётся Spring Boot из `src/main/resources/static` с поддержкой SPA-маршрутов

### Качество, тесты и DevOps
- **JUnit 5 + Mockito + MockMvc (`@WebMvcTest`, `@DataJpaTest`, `@SpringBootTest`) + Testcontainers (PostgreSQL 16)**
- **Checkstyle** и **JaCoCo** в Maven (`./mvnw verify`)
- **Docker** (multi-stage build) + **Docker Compose** + **GitHub Actions CI/CD** + **Render Blueprint**

---

## Ключевые архитектурные решения

- **Отсутствие N+1 и корректная пагинация с `JOIN FETCH`:** в `GameRepository` используется двухэтапная выборка (`Page<Long>` по фильтрам/пересечению категорий через `GROUP BY` + `HAVING COUNT(DISTINCT c.id)`, затем `LEFT JOIN FETCH` деталей по списку ID с восстановлением порядка сортировки). Отключён `spring.jpa.open-in-view`.
- **Полноценный цикл покупки (`Корзина -> Заказ -> Оплата -> Библиотека`):**
  - Цены хранятся в `BigDecimal` (`NUMERIC(12, 2)`).
  - Пользователь добавляет игры в серверную корзину (`cart_items`). При оформлении (`POST /api/orders`) создаётся заказ в статусе `PENDING` со снимками названий и цен, а корзина очищается. Игры на этом этапе ещё **не** попадают в библиотеку.
  - При оплате (`POST /api/orders/{id}/pay`) с оптимистичной блокировкой (`@Version`) проверяется статус заказа и отсутствие дублей в библиотеке, после чего заказ переходит в `PAID` и игры открываются в библиотеке пользователя.
  - Неоплаченный заказ можно отменить (`POST /api/orders/{id}/cancel` -> `CANCELLED`).
  - Защита целостности данных: нельзя удалить разработчика, издателя или категорию с привязанными играми, а также игру, которая есть у пользователей в библиотеке или в активных/оплаченных заказах (`409 Conflict`).
- **Безопасность (JWT + RBAC):**
  - Публичные эндпоинты: `POST /api/auth/login`, `POST /api/auth/register` (всегда создаёт роль `USER`), `/actuator/health`, `/swagger-ui.html`.
  - Покупатель (`USER`): каталог, корзина (`/api/cart/**`), заказы и оплата (`/api/orders`, `/api/orders/{id}/pay`, `/api/orders/{id}/cancel`, `/api/orders/my`), профиль и библиотека (`/api/me`).
  - Администратор (`ADMIN`): управление играми, разработчиками, издателями, категориями, пользователями и просмотр всех заказов.
  - Начальный администратор создаётся безопасно при старте через `AdminBootstrapRunner`, только если заданы переменные окружения `APP_BOOTSTRAP_ADMIN_USERNAME` и `APP_BOOTSTRAP_ADMIN_PASSWORD` и в БД ещё нет `ADMIN`.
- **Единый формат ошибок (`GlobalExceptionHandler`):** все исключения (`400`, `401`, `403`, `404`, `409`, `500`) возвращаются в едином формате `ApiErrorResponse` без утечки внутренних деталей SQL/constraint'ов.

---

## Быстрый запуск через Docker Compose

1. Скопируйте файл переменных окружения:
   ```bash
   cp .env.example .env
   ```
2. Запустите PostgreSQL 16 и приложение:
   ```bash
   docker compose up --build
   ```
3. Приложение будет доступно по адресам:
   - Web UI: `http://localhost:8080`
   - Swagger UI: `http://localhost:8080/swagger-ui.html`
   - Healthcheck: `http://localhost:8080/actuator/health`

При `APP_DEMO_SEED_ENABLED=true` (включено в `.env.example`) при первом запуске в пустую БД автоматически добавятся демо-игры, категории, разработчики, издатели и аккаунты:
- **Администратор:** `admin` / `AdminPass123!` (из `.env`)
- **Покупатель:** `player_one` / `PlayerPass123!` (имеет 2 купленные игры и 1 игру в корзине, либо можно зарегистрировать новый аккаунт на странице входа)

---

## Локальная разработка и проверка

### Backend и тесты
```bash
# Юнит-тесты, @WebMvcTest, @DataJpaTest, @SpringBootTest (H2 PostgreSQL mode + Flyway),
# Testcontainers (PostgreSQL 16), Checkstyle и отчёт JaCoCo
./mvnw -B verify
```
Отчёт о покрытии генерируется в `target/site/jacoco/index.html`.

### Frontend (dev-режим с HMR)
```bash
cd frontend
npm ci
npm run dev
```
Vite dev-сервер запускается на `http://localhost:5173` и проксирует `/api/**` на `http://localhost:8080`. Для сборки статики в `src/main/resources/static`:
```bash
npm run lint
npm run build
```

---

## Основные API-эндпоинты

| Модуль | Метод и URL | Доступ | Описание |
|--------|-------------|--------|----------|
| Auth | `POST /api/auth/register` | Public | Регистрация покупателя (`USER`) и выдача JWT |
| Auth | `POST /api/auth/login` | Public | Вход по логину и паролю |
| Auth | `POST /api/auth/logout` | Authenticated | Отзыв текущего JWT (`revoked_tokens`) |
| Profile | `GET /api/me` | Authenticated | Профиль и библиотека текущего пользователя |
| Cart | `GET /api/cart` | Authenticated | Содержимое корзины и итоговая сумма |
| Cart | `POST /api/cart/items/{gameId}` | Authenticated | Добавить игру в корзину |
| Cart | `DELETE /api/cart/items/{gameId}` | Authenticated | Убрать игру из корзины |
| Cart | `DELETE /api/cart` | Authenticated | Очистить корзину |
| Orders | `POST /api/orders` | Authenticated | Оформить заказ (`PENDING`) из корзины |
| Orders | `POST /api/orders/{id}/pay` | Owner | Оплатить заказ (`PAID`) и добавить игры в библиотеку |
| Orders | `POST /api/orders/{id}/cancel` | Owner / `ADMIN` | Отменить неоплаченный заказ (`CANCELLED`) |
| Orders | `GET /api/orders/my` | Authenticated | Заказы текущего пользователя |
| Orders | `GET /api/orders/{id}` | Owner / `ADMIN` | Детали заказа |
| Orders | `GET /api/orders` | `ADMIN` | Список всех заказов |
| Games | `GET /api/games` | Authenticated | Пагинированный каталог с фильтрами (`categoryIds`, `publisherId`, `title`, `excludedGameIds`) |
| Games | `GET /api/games/{id}` | Authenticated | Детали игры |
| Games | `POST/PUT/DELETE /api/games/**` | `ADMIN` | Управление играми |
| Developers | `GET /api/developers` | `ADMIN` | Список разработчиков |
| Developers | `GET /api/developers/{id}` | Authenticated | Карточка разработчика |
| Developers | `POST /api/developers/with-games` | `ADMIN` | Атомарное создание разработчика с набором игр |
| Publishers / Categories | `GET /api/publishers/**`, `/api/categories/**` | Authenticated | Просмотр справочников (`POST/PUT/DELETE` — `ADMIN`) |
| Users | `GET/POST/PUT/DELETE /api/users/**` | `ADMIN` (`GET /{id}` — Owner/`ADMIN`) | Управление пользователями и библиотеками |

Полная спецификация доступна в Swagger UI (`/swagger-ui.html`) и OpenAPI JSON (`/api-docs`).  
Инструкция по деплою на Render и настройке GitHub Actions находится в [DEPLOYMENT.md](DEPLOYMENT.md).
