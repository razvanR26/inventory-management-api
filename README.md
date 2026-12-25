# Inventory Management REST API🖥

Inventory Management REST API is a backend application designed to manage a single warehouse and its inventory operations.
The API provides functionality for managing products, categories, suppliers, and product-supplier relationships. It supports inventory tracking and stock movements, including stock entries, withdrawals, and adjustments, as well as inventory reporting. Idempotent request processing is implemented for stock movement operations to help prevent duplicate processing of repeated requests.
The application emphasizes data integrity and consistency through immutable stock movement records, optimistic locking for concurrent inventory updates, pessimistic locking for state-dependent product and supplier operations, transactional data operations, and centralized request validation and error handling.
Security is implemented through Keycloak-based JWT authentication and role-based access control using Spring Security. The API also incorporates per-user rate limiting to help protect its endpoints from excessive requests.
PostgreSQL is used for data persistence, with Flyway managing database schema migrations.

## Features✅

### Category Management
- Create, retrieve, and update categories.
- Search categories with pagination and filters.
- Activate and deactivate categories.

### Supplier Management
- Create, retrieve, and update suppliers.
- Search suppliers with pagination and filters.
- Activate and deactivate suppliers.
- Prevent supplier deactivation while active product associations exist.

### Product Management
- Create products with an initial supplier association and inventory initialization.
- Retrieve products by ID or SKU.
- Search products with pagination and filters.
- Update, activate, and deactivate products.

### Product-Supplier Association Management
- Associate suppliers with products and record purchase prices for each association.
- Retrieve and search product-supplier associations.
- Close supplier associations while ensuring active products retain at least one active supplier.
- Preserve association history instead of deleting records.

### Inventory Management
- Automatically initialize inventory when a product is created.
- Retrieve and search inventory by product and related information.
- Identify products that are in stock, running low, or out of stock.
- Update inventory quantities exclusively through stock movement operations.

### Stock Movement Management
- Record incoming and outgoing stock.
- Adjust inventory quantities when corrections are needed.
- Automatically update inventory quantities when stock movements are recorded.
- View stock movement history for traceability.
- Correct previous stock movements while preserving the original records.

### Idempotency
- Prevent duplicate stock movement operations when requests are repeated.
- Return the original response for repeated requests with the same idempotency key and payload.
- Reject reuse of an idempotency key with a different request.

### Inventory Reporting
- View a summary of warehouse inventory.
- Track active product, category, and supplier totals.
- Monitor the number of products in stock, running low, or out of stock.
- View the total available inventory quantity, including stock belonging to inactive products.

### Security and Access Control
- JWT authentication through Keycloak.
- Role-based access control (ADMIN, INVENTORY_MANAGER, VIEWER).
- Read access for all three roles, with write operations restricted to ADMIN and INVENTORY_MANAGER.
- Per-user API rate limiting.

## Tech Stack🛠️

- **Language:** Java 25
- **Framework:** Spring Boot 4.1.4, Spring MVC
- **Persistence:** Spring Data JPA, Hibernate
- **Database:** PostgreSQL 18.7
- **Database Migrations:** Flyway
- **Security:** Spring Security, OAuth 2.0 Resource Server, Keycloak 26.8.2
- **API Documentation:** Springdoc OpenAPI 3.2.1, Swagger UI
- **Rate Limiting:** Bucket4j 8.23.0
- **Monitoring:** Spring Boot Actuator
- **Testing:** JUnit 5, Mockito, Spring Boot Test, Testcontainers
- **Build Tool:** Maven
- **Containerization:** Docker Compose

## Architecture🧩

- **Modular Monolith:** Organized into modules based on business features.
- **Feature-Based Structure:** Each module handles a specific business area, such as products, suppliers, inventory, stock movements and others.
- **Layered Architecture:** Separates API endpoints, business logic, and data access responsibilities.
- **Module Communication:** Modules interact through interfaces exposed in their respective `api` packages, avoiding direct dependencies on other modules' service implementations.
- **Shared Components:** Common functionality is organized separately from business modules.
- **Single-Warehouse System:** Designed to manage inventory for a single warehouse.

## Key Concepts Demonstrated 🔑

This application demonstrates a modular Spring Boot REST API with a focus on software architecture, data integrity, transaction management, security, and reliable inventory operations.

### REST API & Validation
- RESTful API design
- Request and response DTOs
- Request validation using Jakarta Bean Validation
- Partial resource updates
- Pagination, filtering, and sorting
- Centralized exception handling and consistent API error responses
- API documentation with OpenAPI and Swagger UI

### Architecture & Design
- Modular Monolith architecture
- Feature-based package organization
- Layered Architecture and Separation of Concerns
- Dependency Injection through constructor injection
- Module communication through interfaces exposed in `api` packages
- Encapsulation of module implementation details

### Database & Data Integrity
- PostgreSQL database integration
- Spring Data JPA and Hibernate ORM
- Database schema versioning and migrations with Flyway
- Database constraints and triggers for data integrity
- Immutable stock movement records
- Separate database roles for application runtime and database migrations

### Transaction Management & Concurrency
- Declarative transaction management with `@Transactional`
- Transactional consistency between stock movements and inventory updates
- Optimistic locking with JPA `@Version`
- Pessimistic Locking: Using PESSIMISTIC_WRITE locks to control concurrent modifications of shared records
- Handling concurrent inventory updates

### Idempotency & Auditability
- Idempotent operations using the `Idempotency-Key` HTTP header
- Duplicate request detection and stored response replay
- User-scoped idempotency
- Stock movement corrections through linked adjustment records
- Preservation of original stock movement history

### Security
- OAuth 2.0 Resource Server and JWT authentication
- Keycloak integration
- JWT issuer and audience validation
- Role-Based Access Control (RBAC)
- Per-user API rate limiting
- Externalized configuration and Docker secrets

### Testing Practices
- Unit testing with JUnit 5 and Mockito
- Spring Boot application and security testing
- Integration testing against PostgreSQL using Testcontainers
- Testing transaction behavior, data integrity, and concurrent operations

## Getting Started 🚀

### Prerequisites
- JDK 25
- Docker with Docker Compose support
- Git
- Bash and OpenSSL
- IntelliJ IDEA

### Clone the Repository

```bash
git clone https://github.com/razvanR26/inventory-management-api.git
cd inventory-management-api
```

### Infrastructure Setup

Navigate to the infrastructure directory:

```bash
cd infrastructure/inventory-lab
```

Generate the required local secrets:

```bash
./create-secrets.sh
```

Start PostgreSQL:

```bash
docker compose up -d postgres
```

Wait until PostgreSQL becomes healthy before proceeding.
Service configuration, including connection settings, exposed ports, and network configuration, is defined in `compose.yaml`.

### Keycloak Setup

Before the first Keycloak startup, create a temporary bootstrap administrator in the `master` realm. Make sure all Keycloak instances are stopped.

From the `infrastructure/inventory-lab` directory, execute:

```bash
docker compose run --rm --no-deps \
  --entrypoint /bin/bash keycloak -c '
    export KCRAW_DB_PASSWORD="$(< /run/secrets/keycloak_app_password)"
    exec /opt/keycloak/bin/kc.sh bootstrap-admin user
  '
```

The command uses the existing PostgreSQL Docker secret for database access and prompts for a username and password for the temporary administrator.
These credentials are independent of the database credentials. The default username is `temp-admin` if no username is provided.

Start Keycloak:

```bash
docker compose up -d keycloak
```

Wait until Keycloak becomes healthy before accessing the Admin Console.
Sign in using the temporary administrator, create a permanent administrator account, verify its access, and remove the temporary account.
Follow the [Keycloak Setup Guide](docs/keycloak-setup.md) to configure the application realm, clients, roles, users, and JWT token requirements.
For additional information about administrator bootstrapping and account recovery, refer to the [official Keycloak documentation](https://www.keycloak.org/server/bootstrap-admin-recovery).

### Open the Project

Return to the project root:

```bash
cd ../..
```

Open the project as a Maven project in IntelliJ IDEA and allow Maven to load its dependencies.

### Configure Environment Variables

In IntelliJ IDEA, open **Run → Edit Configurations** and configure the environment variables declared in [`application.properties`](src/main/resources/application.properties).
Use the connection settings defined in `compose.yaml` and the locally generated secrets stored in `infrastructure/inventory-lab/secrets/`.
Since Spring Boot runs locally, use the host-exposed service ports rather than the internal Docker service addresses. The `KEYCLOAK_ISSUER_URI` must match the issuer URL of the configured `inventory` realm.
Keep credentials in local configurations and never commit them to the repository.

### Run the Application

Run the main Spring Boot application class from IntelliJ IDEA.
Once started, the API documentation is available under the application base address:

- Swagger UI: `/swagger-ui/index.html`
- OpenAPI Specification: `/v3/api-docs`

### Run unit and integration tests

Run unit tests:

```bash
./mvnw test
```

Run integration tests:

```bash
./mvnw -P integration-tests verify
```

Integration tests use Testcontainers with PostgreSQL and require Docker to be available.

### Stop the Infrastructure

From the project root:

```bash
cd infrastructure/inventory-lab
docker compose down
```

The PostgreSQL data volume and local secret files are preserved.

> **Note:** Avoid using `docker compose down -v` unless you intend to delete the PostgreSQL data volume. This command removes persisted database data but does not remove local secret files.

## Testing🧪

The project includes unit tests and integration tests covering business logic, application behavior, and database interactions.
Integration tests use **Testcontainers** with PostgreSQL to verify behavior against a real database environment.

The test suite covers:

- **Business logic:** validation, service operations, and domain rules.
- **Database integrity:** persistence, constraints, and transactional behavior.
- **Inventory and stock movements:** quantity updates, optimistic locking, and movement consistency.
- **Idempotency:** duplicate request handling, response replay, and user isolation.
- **Security:** JWT validation, role-based access control, and protected endpoints.
