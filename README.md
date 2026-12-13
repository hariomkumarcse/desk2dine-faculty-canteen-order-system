# Desk2Dine - Faculty Canteen Order System

Faculty place canteen orders from their desk; canteen staff deliver, bill and close them.
Built with **Java 17, Spring Boot 3.5, Spring Security, Spring Data JPA, Thymeleaf and Bootstrap 5**.

## Order workflow

```
Placed -> Delivered -> Received -> Billed -> Paid -> Completed
```

| Step | Who does it | What happens |
|------|-------------|--------------|
| **Placed** | Faculty | Chooses items + quantity, delivery location (optional "needed by" time and notes) |
| **Delivered** | Canteen staff | Marks the order as delivered to the location |
| **Received** | Faculty | Acknowledges that the order reached them |
| **Billed** | Canteen staff | Records the bill amount (pre-filled from menu prices, adjustable) |
| **Paid** | Faculty | Confirms payment and picks Cash / UPI / Card |
| **Completed** | Canteen staff | Verifies the payment and closes the order |

Extra: a faculty member can **cancel** an order while it is still *Placed*.
Every change is stored in an audit trail (who, what, when) that is shown on the order page.
The server rejects out-of-order actions (for example billing an order that was never received).

## Run it

Requirements: **JDK 17+** and **Maven 3.9+** (or open the folder in IntelliJ / Eclipse / VS Code).

```bash
mvn spring-boot:run
```

Open <http://localhost:8080>. The database is an embedded H2 file stored in `./data`, so no database
installation is needed and your data survives restarts.

### Demo logins (created on first start)

| Role | Username | Password |
|------|----------|----------|
| Canteen staff | `canteen` | `canteen123` |
| Faculty | `faculty` | `faculty123` |

New faculty can register themselves at `/register`. Staff accounts are created from the
`desk2dine.bootstrap.*` properties (see below), so students or visitors cannot sign up as staff.

> The pages load Bootstrap, Bootstrap Icons and the Inter font from a CDN, so the browser needs internet access.

## Try the full flow

1. Sign in as **faculty** -> *New order* -> add Tea and Samosa, enter a room, *Place order*.
2. Sign in as **canteen** (another browser or a private window) -> *Needs action* -> **Delivered**.
3. Back as faculty -> open the order -> **I have received my order**.
4. As canteen -> open the order -> enter/confirm the amount -> **Generate bill**.
5. As faculty -> **Confirm payment made** (choose Cash/UPI/Card).
6. As canteen -> **Payment received - complete**.

## Features

- Role based access (faculty / canteen staff); faculty can only see their own orders
- Menu with categories, search and a live basket (quantity stepper, running total)
- "Order again" to repeat a previous order in two clicks
- Faculty dashboard: open orders, orders waiting for *you*, unpaid bills, amount paid this month
- Staff dashboard: to-deliver / to-bill / to-complete counters, status filters, search, one-click actions, auto refresh
- Progress tracker and activity log on every order
- Printable bill (Print button on the order page)
- Menu management: add items, change prices, mark sold out. Old orders keep the price they were ordered at
- BCrypt password hashing, CSRF protection on every form, server-side validation

## Configuration (`src/main/resources/application.properties`)

| Property | Purpose |
|----------|---------|
| `desk2dine.bootstrap.staff-username / -password / -name` | First canteen staff account (only created if missing). **Change the password before real use.** |
| `desk2dine.seed-demo-data` | `true` adds the demo faculty and four sample orders on a fresh database. Set to `false` for production |
| `server.port` | HTTP port (default 8080) |

### Use MySQL instead of H2

```bash
export DB_HOST=localhost DB_NAME=desk2dine DB_USER=root DB_PASSWORD=yourpassword
mvn clean package
java -jar target/desk2dine-1.0.0.jar --spring.profiles.active=mysql
```

The schema is created automatically (`spring.jpa.hibernate.ddl-auto=update`).

## Project layout

```
src/main/java/com/desk2dine
  config/       SecurityConfig, DataSeeder (first-run data), GlobalModelAdvice
  controller/   AuthController, FacultyController, StaffController
  dto/          OrderForm, OrderLineForm, RegisterForm
  model/        CanteenOrder, OrderItem, OrderStatusHistory, MenuItem, User, enums (OrderStatus, Role, PaymentMethod)
  repository/   Spring Data JPA repositories
  service/      OrderService (workflow rules), MenuService, UserService
src/main/resources
  templates/    Thymeleaf pages (login, register, faculty/, staff/, orders/detail)
  static/css/   app.css
```

## Before going live on a campus

- Serve it over HTTPS (reverse proxy such as Nginx) and use MySQL/PostgreSQL
- Change the bootstrap staff password and turn off `desk2dine.seed-demo-data`
- Dashboard lists load orders into memory (capped at 300 rows), which is fine for one campus canteen;
  add paging if you expect tens of thousands of orders
