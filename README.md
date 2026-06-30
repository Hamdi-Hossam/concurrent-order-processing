# Concurrent Order Processing System

A production-style backend system for processing concurrent e-commerce orders safely using **Spring Boot**, **PostgreSQL**, **Kafka**, **Liquibase**, **JWT Security**, and the **Transactional Outbox Pattern**.

The system is designed to handle simultaneous customer orders while preventing overselling, avoiding duplicate payment processing, protecting customer-owned resources, and keeping asynchronous workflows reliable.

---

## Features

### Authentication & Authorization

* Customer registration and login
* First-admin registration using setup key
* JWT-based authentication
* Stateless Spring Security configuration
* Role-based authorization
* Admin-only APIs
* Customer ownership protection
* Protected `/api/v1/auth/me` endpoint
* JSON responses for `401 Unauthorized` and `403 Forbidden`

### Product Management

* Admin can create products with initial stock
* Admin can update products
* Admin can activate and deactivate products
* Admin can list all products, including inactive products
* Customers can only view active products
* Customers cannot order inactive products
* Duplicate product names are blocked case-insensitively

### Inventory Management

* Tracks available and reserved stock
* Prevents overselling during concurrent order creation
* Uses database row locking for safe stock reservation
* Releases reserved stock on order cancellation or payment failure
* Consumes reserved stock when an order is delivered
* Admin can restock products
* Admin can view low-stock products
* Low-stock alerts are generated for admins when stock crosses the configured threshold

### Order Processing

* Customers can create orders
* Customers can view only their own orders
* Admin can view all orders
* Order status tracking
* Admin order lifecycle management:

```text
PAYMENT_PENDING → PAID → PROCESSING → SHIPPED → DELIVERED
```

* Invalid order status transitions are blocked
* Customers can cancel eligible orders
* Admin can cancel eligible orders
* Order cancellation releases reserved inventory safely

### Payment Processing

* Creates a pending payment for every order
* Processes payment asynchronously after order creation
* Prevents duplicate charging using:

  * Event idempotency
  * Payment status guard
  * Database lock on the payment row
  * Payment idempotency key
* Emits payment success or failure events
* Payment success moves the order to `PAID`
* Payment failure triggers compensation and cancels the order

### Event-Driven Architecture

* Kafka-based asynchronous processing
* Transactional outbox pattern for reliable event publishing
* Event dispatcher and event handlers
* Dead-letter topic support
* Retry handling for failed publishing
* Admin APIs for inspecting and retrying failed outbox events
* Correlation ID propagation through HTTP requests, outbox events, and Kafka messages

### Notifications

* Creates customer notifications from domain events
* Payment completed notification
* Order cancelled notification
* Low-stock alert notifications for admins
* Customers can view only their own notifications
* Users can safely mark their own notifications as read
* Admins receive operational alerts

### Admin Dashboard

* Total products
* Active products
* Total orders
* Paid orders
* Cancelled orders
* Payment stats
* Revenue summary
* Low-stock count
* Failed outbox events count

### Audit Logs

* Important write operations are logged automatically using Spring AOP
* Audit logs are created only after successful operations
* Admin can view audit logs
* Tracks:

  * Entity type
  * Entity ID
  * Action
  * Old value
  * New value
  * Created timestamp

Audited operations include:

* Product creation
* Product update
* Product activation
* Product deactivation
* Inventory restock
* Order creation
* Order cancellation
* Admin order status update
* Single outbox event retry
* Failed outbox events retry

### Observability

* Correlation ID per request
* Correlation ID added to response headers
* Correlation ID propagated through outbox and Kafka events
* Structured console logging
* Spring Boot Actuator
* Health, info, and metrics endpoints
* Kafka health indicator

### Documentation

* Swagger/OpenAPI UI
* JWT support in Swagger
* API documentation available after running the app

---

## Tech Stack

* Java 17
* Spring Boot 3
* Spring Security
* JWT
* Spring Data JPA
* PostgreSQL
* Liquibase
* Apache Kafka
* Kafka UI
* Docker Compose
* JUnit
* Mockito
* Testcontainers
* Lombok
* Springdoc OpenAPI
* Spring AOP

---

## Architecture Overview

```text
Client / Swagger
      |
      v
Spring Boot REST API
      |
      |-- Auth / JWT Security
      |-- Product Management
      |-- Inventory Management
      |-- Order Management
      |-- Payment Processing
      |-- Notification Management
      |-- Admin APIs
      |-- Audit Logging
      |
      v
PostgreSQL
      |
      |-- users
      |-- products
      |-- inventory
      |-- orders
      |-- order_items
      |-- payments
      |-- notifications
      |-- audit_logs
      |-- outbox_events
      |-- processed_events
      |
      v
Outbox Scheduler
      |
      v
Kafka topic: order-events
      |
      v
Kafka Consumer
      |
      v
Event Dispatcher
      |
      |-- OrderCreatedEventHandler
      |-- PaymentCompletedEventHandler
      |-- PaymentFailedEventHandler
      |-- OrderCancelledEventHandler
      |
      v
Kafka DLT: order-events.DLT
```

---

## Core Flow

### Successful Order Flow

```text
Customer creates order
        |
        v
Inventory is reserved using row-level locking
        |
        v
If stock crosses the low-stock threshold,
admin LOW_STOCK notifications are created
        |
        v
Order is created as PAYMENT_PENDING
        |
        v
Pending payment is created
        |
        v
ORDER_CREATED event is saved to outbox
        |
        v
Outbox scheduler publishes event to Kafka
        |
        v
Payment consumer processes payment
        |
        v
PAYMENT_COMPLETED event is saved to outbox
        |
        v
Order becomes PAID
        |
        v
Customer notification is created
        |
        v
Admin moves order:
PAID → PROCESSING → SHIPPED → DELIVERED
        |
        v
Reserved inventory is consumed
```

### Failed Payment Flow

```text
Customer creates order
        |
        v
Inventory is reserved
        |
        v
Payment processing fails
        |
        v
PAYMENT_FAILED event is saved to outbox
        |
        v
Compensation runs
        |
        v
Reserved inventory is released
        |
        v
Order becomes CANCELLED
        |
        v
Customer notification is created
```

---

## Reliability Design

### Transactional Outbox Pattern

Business changes and events are saved in the same database transaction.

This prevents the classic problem where:

```text
Database transaction succeeds
Kafka publish fails
Event is lost
```

Instead, events are first stored in the `outbox_events` table and then published asynchronously by the outbox scheduler.

### Outbox Retry

Failed publishing attempts are retried with retry metadata:

* `retry_count`
* `last_error`
* `next_retry_at`
* `status`

When retries are exhausted, the event is marked as `FAILED`.

Admins can inspect failed events and retry them manually.

### Multi-Instance Outbox Safety

The outbox publisher uses database row locking with:

```sql
FOR UPDATE SKIP LOCKED
```

This prevents multiple app instances from publishing the same pending outbox event at the same time.

### Consumer Idempotency

The system stores processed event IDs in the `processed_events` table.

Duplicate Kafka events are ignored using an atomic insert strategy:

```sql
ON CONFLICT DO NOTHING
```

This ensures event handlers do not apply the same event more than once.

### Payment Idempotency

Payment processing is protected by:

* Locking the payment row
* Charging only when payment status is `PENDING`
* Returning early when payment is already `COMPLETED` or `FAILED`
* Using a payment idempotency key

---

## Security Design

The system uses stateless JWT authentication.

Public endpoints:

```text
POST /api/v1/auth/register
POST /api/v1/auth/login
POST /api/v1/auth/register-admin

GET  /actuator/health
GET  /actuator/info

GET  /swagger-ui.html
GET  /swagger-ui/**
GET  /v3/api-docs/**
```

All other endpoints require authentication.

Admin endpoints require the `ADMIN` role:

```text
/api/v1/admin/**
```

Customer ownership is enforced so customers cannot access or mutate another customer's orders or notifications.

---

## Running the Project

### Prerequisites

* Docker
* Docker Compose

Optional for local development:

* Java 17
* Maven

---

## Option 1: Run the Full System with Docker

From the project root:

```bash
docker compose up --build
```

This starts:

* Spring Boot app
* PostgreSQL
* ZooKeeper
* Kafka
* Kafka UI

### Stop the System

```bash
docker compose down
```

### Reset All Data

```bash
docker compose down -v
docker compose up --build
```

---

## Option 2: Run Dependencies with Docker and App Locally

Use this mode when running the Spring Boot application from IntelliJ.

Start only the dependencies:

```bash
docker compose up postgres zookeeper kafka kafka-ui
```

Then run the application from IntelliJ.

The local application should connect to:

```text
jdbc:postgresql://localhost:5432/order_processing
```

Important:

Do not run the app from IntelliJ and Docker Compose at the same time if the Compose app service is also enabled. Use either:

```text
docker compose up --build
```

or:

```text
docker compose up postgres zookeeper kafka kafka-ui
```

---

## Service URLs

| Service      | URL                                     |
| ------------ | --------------------------------------- |
| Application  | `http://localhost:8080`                 |
| Swagger UI   | `http://localhost:8080/swagger-ui.html` |
| OpenAPI JSON | `http://localhost:8080/v3/api-docs`     |
| Kafka UI     | `http://localhost:8081`                 |
| Health       | `http://localhost:8080/actuator/health` |

---

## Environment Variables

The Docker Compose setup provides these values:

```text
SPRING_DATASOURCE_URL=jdbc:postgresql://postgres:5432/order_processing
SPRING_DATASOURCE_USERNAME=postgres
SPRING_DATASOURCE_PASSWORD=postgres
SPRING_KAFKA_BOOTSTRAP_SERVERS=kafka:29092
JWT_SECRET=this-is-a-dev-secret-key-that-is-at-least-32-bytes-long
JWT_EXPIRATION_MS=86400000
ADMIN_SETUP_KEY=dev-admin-setup-key
```

For local IntelliJ runs, the datasource should point to:

```text
jdbc:postgresql://localhost:5432/order_processing
```

The default development values are for local/demo usage only and should be replaced in production.

---

## Main API Endpoints

### Auth

```text
POST /api/v1/auth/register
POST /api/v1/auth/login
POST /api/v1/auth/register-admin
GET  /api/v1/auth/me
```

### Products

```text
GET /api/v1/products
GET /api/v1/products/{productId}
```

### Admin Products

```text
POST  /api/v1/admin/products
GET   /api/v1/admin/products
GET   /api/v1/admin/products/{productId}
PUT   /api/v1/admin/products/{productId}
PATCH /api/v1/admin/products/{productId}/activate
PATCH /api/v1/admin/products/{productId}/deactivate
```

### Inventory

```text
GET   /api/v1/admin/inventory/low-stock
PATCH /api/v1/admin/inventory/{productId}/restock
```

### Orders

```text
POST  /api/v1/orders
GET   /api/v1/orders
GET   /api/v1/orders/{orderId}
GET   /api/v1/orders/{orderId}/status
PATCH /api/v1/orders/{orderId}/cancel
```

### Admin Orders

```text
PATCH /api/v1/admin/orders/{orderId}/status
```

### Notifications

```text
GET   /api/v1/notifications/me
PATCH /api/v1/notifications/{notificationId}/read
```

### Admin Dashboard

```text
GET /api/v1/admin/dashboard
```

### Admin Outbox

```text
GET   /api/v1/admin/outbox-events/failed
GET   /api/v1/admin/outbox-events/{eventId}
PATCH /api/v1/admin/outbox-events/{eventId}/retry
PATCH /api/v1/admin/outbox-events/retry-failed
```

### Admin Audit Logs

```text
GET /api/v1/admin/audit-logs
```

---

## Example Test Flow

### 1. Register First Admin

```http
POST /api/v1/auth/register-admin
X-Admin-Setup-Key: dev-admin-setup-key
Content-Type: application/json
```

```json
{
  "name": "Admin",
  "email": "admin@test.com",
  "password": "123456"
}
```

### 2. Create Product as Admin

```http
POST /api/v1/admin/products
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```

```json
{
  "name": "Laptop",
  "description": "Gaming laptop",
  "price": 50000,
  "initialAvailableQuantity": 10
}
```

### 3. Register Customer

```http
POST /api/v1/auth/register
Content-Type: application/json
```

```json
{
  "name": "Hamdi",
  "email": "hamdi@test.com",
  "password": "123456"
}
```

### 4. Create Order

```http
POST /api/v1/orders
Authorization: Bearer <CUSTOMER_TOKEN>
Content-Type: application/json
```

```json
{
  "items": [
    {
      "productId": "<PRODUCT_ID>",
      "quantity": 2
    }
  ]
}
```

The request does not include `userId`. The authenticated user is taken from the JWT token.

### 5. Check Order Status

```http
GET /api/v1/orders/{orderId}/status
Authorization: Bearer <CUSTOMER_TOKEN>
```

### 6. Check Notifications

```http
GET /api/v1/notifications/me
Authorization: Bearer <CUSTOMER_TOKEN>
```

### 7. Move Order Through Admin Lifecycle

```http
PATCH /api/v1/admin/orders/{orderId}/status
Authorization: Bearer <ADMIN_TOKEN>
Content-Type: application/json
```

```json
{
  "status": "PROCESSING"
}
```

Then:

```json
{
  "status": "SHIPPED"
}
```

Then:

```json
{
  "status": "DELIVERED"
}
```

### 8. Check Admin Dashboard

```http
GET /api/v1/admin/dashboard
Authorization: Bearer <ADMIN_TOKEN>
```

### 9. Check Audit Logs

```http
GET /api/v1/admin/audit-logs
Authorization: Bearer <ADMIN_TOKEN>
```

---

## Running Tests

Run all tests:

```bash
mvn clean test
```

The test suite covers important business and reliability scenarios, including:

* Concurrent inventory reservation
* Overselling prevention
* Outbox retry behavior
* Event dispatcher idempotency
* Processed event atomic insert behavior
* Payment success and failure
* Payment duplicate processing protection
* Compensation flow
* Notification service
* Inventory service
* Order state transitions
* Kafka consumer behavior
* Outbox publishing behavior

---

## Database Migrations

The project uses Liquibase.

Migration file:

```text
src/main/resources/db/changelog/db.changelog-master.yaml
```

Hibernate is configured with:

```yaml
spring:
  jpa:
    hibernate:
      ddl-auto: validate
```

This means Hibernate validates the schema but does not create or update tables automatically.

---

## Important Design Decisions

### Why PostgreSQL Locks?

Inventory reservation must be safe under concurrent orders.

The system uses row-level locks to prevent multiple transactions from overselling the same product.

### Why Reserved Inventory?

When an order is created, stock is moved from available quantity to reserved quantity.

This allows the system to:

* Release stock if payment fails or the order is cancelled
* Consume stock only when the order reaches `DELIVERED`

### Why the Outbox Pattern?

Kafka publishing is not part of the same transaction as database writes.

The outbox pattern ensures events are not lost when business transactions succeed.

### Why Processed Events?

Kafka can deliver duplicate messages.

The `processed_events` table ensures handlers do not apply the same event more than once.

### Why Payment Status Guard?

Even if duplicate order-created events appear, payment charging should only happen once.

The payment row is locked and processed only when status is `PENDING`.

### Why Ownership Checks?

Customers should never pass or access another customer's `userId`.

The system derives the current user from the JWT token and uses ownership-safe repository queries for customer-owned resources.

---

## Future Improvements

* Add refresh tokens
* Add product images
* Add customer address management
* Add real payment provider integration
* Add email/SMS notification delivery
* Add Prometheus and Grafana dashboards
* Add CI/CD pipeline
* Add Kubernetes deployment manifests
* Add richer admin reporting
* Optimize product listing inventory lookup with fetch joins or projections

---

## Project Status

Implemented and smoke-tested:

* Concurrent order processing
* Inventory consistency
* Low-stock alerts
* Payment handling
* Event-driven processing
* Transactional outbox reliability
* Multi-instance outbox safety
* Idempotent consumers
* Notifications
* Audit logs
* Admin APIs
* JWT security
* Customer ownership protection
* Docker Compose setup
* Swagger documentation
* Automated tests for core flows
