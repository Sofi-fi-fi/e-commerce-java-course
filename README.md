# e-commerce-java-course

REST API of the Cosmo Cats intergalactic market: products, categories, pagination, request validation and delivery cost to planets.

**Stack:** Java 25, Spring Boot 4, Gradle 9 (wrapper included), PostgreSQL, Spring Data JPA, Liquibase, Spring AOP, MapStruct, JUnit, Mockito, WireMock, Testcontainers, JaCoCo.

## Running the application

The application needs PostgreSQL, so start it first (Docker is required):

```bash
docker compose up -d
```

The default connection settings match `compose.yaml`. To use another database, set `DB_URL`, `DB_USERNAME` and `DB_PASSWORD`.

```bash
./gradlew bootRun          # Linux / macOS
.\gradlew bootRun          # Windows (PowerShell)
```

The application starts on `http://localhost:8080`. API specification: `src/main/resources/api-specs/product-api-spec.yml`.

### External delivery service

`GET /api/v1/products/{id}/delivery?planet=MARS` takes the tariff from an external delivery service. Its address and timeouts are set in `application.properties`:

```properties
application.delivery-service.base-url=http://localhost:8089
application.delivery-service.connect-timeout=2s
application.delivery-service.read-timeout=2s
```

All other endpoints work without this service.

## Feature toggles

Features can be switched on or off without changing the code. A method annotated with `@FeatureToggle` runs only while its feature is enabled. Otherwise `FeatureToggleAspect` (Spring AOP, `@Around`) throws `FeatureNotAvailableException` and the method is not called.

```java
@FeatureToggle(FeatureToggles.COSMO_CATS)
public List<CosmoCat> getCosmoCats() { ... }
```

Default values are in `application.properties`. A feature that is missing in the configuration is disabled.

```properties
feature.cosmoCats.enabled=true
feature.kittyProducts.enabled=false
```

Values can be changed for an environment:

| Way | Example |
|---|---|
| `dev` profile, `application-dev.properties` | `./gradlew bootRun --args='--spring.profiles.active=dev'` enables `kittyProducts`, other toggles keep their default values |
| environment variable | `FEATURE_COSMOCATS_ENABLED=false` disables `cosmoCats` |

To add a feature, add a constant to `FeatureToggles` and a `feature.<name>.enabled` property.

The toggle is checked by a Spring AOP proxy, so it works only when the method is called from another bean. A call from the same class (`this.getCosmoCats()`) or a call to a `private` method is not checked.

## Database

PostgreSQL schema in the third normal form:

| Table | What it stores | Constraints |
|---|---|---|
| `category` | product categories | unique name |
| `product` | name, price, category | name is unique within a category, price > 0 |
| `orders` | status, creation time, version for optimistic locking | only known statuses |
| `order_item` | product, quantity and price at the moment of purchase | a product appears once per order, quantity > 0 |

```mermaid
erDiagram
    category ||--o{ product : contains
    orders ||--o{ order_item : contains
    product ||--o{ order_item : "is ordered in"
```

- Primary keys are `BIGINT` from sequences and are never exposed. The API uses the `reference` UUID, for orders it is a Hibernate natural id.
- The order total is not stored, it is calculated from the items.
- Categories with products and products that have been ordered cannot be deleted, cascade delete is not used.

### Migrations

The schema is managed by Liquibase, change logs are in `src/main/resources/db/changelog`. They are applied when the application starts. Hibernate only checks that the entities match the schema (`ddl-auto=validate`).

An applied change set must never be edited: Liquibase compares checksums and the application will not start. To change the schema, add a new numbered file and include it in `db.changelog-master.yaml`.

## Tests

Integration tests start their own PostgreSQL with Testcontainers, so Docker must be running. `docker compose up` is not needed for them.

| Command | What it runs |
|---|---|
| `./gradlew test` | unit tests (all classes except `*IT`); integration tests run automatically before them |
| `./gradlew integrationTest` | integration tests only (`*IT`) |
| `./gradlew build` | all tests + coverage report + coverage threshold check |

If Gradle takes test results from the cache (`FROM-CACHE`) and you need to run them again, add `--no-build-cache`.

### Test structure

| Level | Classes | What they check |
|---|---|---|
| Unit, services (Mockito, no Spring) | `ProductServiceImplTest`, `CategoryServiceImplTest`, `OrderServiceImplTest`, `ReportServiceImplTest`, `DeliveryServiceImplTest` | every public service method, happy paths and errors |
| Unit, domain and validation | `CartTest`, `OrderTest`, `OrderStatusTest`, `PageResponseDtoTest`, `CosmicWordValidatorTest` | cart and order logic, pagination, cosmic word validator |
| Unit, feature toggles | `FeatureToggleServiceTest`, `FeatureToggleConfigurationTest`, `FeatureToggleAspectTest`, `CosmoCatServiceImplTest` | toggle state, reading toggles from properties and the `dev` profile; the aspect and `getCosmoCats()` through a real Spring AOP proxy with the toggle enabled, disabled and switched while the application runs |
| Controllers (`@WebMvcTest`) | `ProductControllerTest`, `CategoryControllerTest`, `OrderControllerTest`, `ReportControllerTest` | HTTP contract and request validation: valid, boundary and invalid cases |
| Integration, repositories (`@DataJpaTest`) | `JpaProductRepositoryIT`, `JpaCategoryRepositoryIT`, `JpaOrderRepositoryIT`, `OrderFetchIT`, `OrderOptimisticLockIT`, `DatabaseConstraintsIT` | CRUD, pagination, database constraints, number of queries and optimistic locking on a real PostgreSQL |
| Integration, API (`@SpringBootTest`) | `ProductApiIT`, `OrderApiIT`, `DeliveryApiIT` | full path controller → service → repository; the delivery service is replaced by a WireMock stub |

Integration tests are isolated: the catalog tables are cleared before each test, and test data uses fixed ids.

### Coverage

- JaCoCo HTML report: `build/reports/coverage/index.html`
- Short test summary: `build/reports/tests/test-summary.md`
- Minimum line coverage is **80% for every file** (`minimumCoveragePerFile` in `build.gradle`); if any file is below the threshold, `./gradlew build` fails. Only the application main class is excluded.
