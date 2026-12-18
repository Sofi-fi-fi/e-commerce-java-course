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

Features can be switched on or off without changing the code. A method marked with `@FeatureToggle` runs only while its feature is enabled. Otherwise `FeatureToggleAspect` (Spring AOP, `@Around`) throws `FeatureNotAvailableException` and the method is not called.

Put the annotation on the method of the service interface, so every implementation is checked:

```java
public interface CosmoCatService {

    @FeatureToggle(FeatureToggles.COSMO_CATS)
    List<CosmoCat> getCosmoCats();
}
```

The aspect runs around every method of a `@Service` bean and looks for the annotation on the method and on its interfaces. The result is cached, so the lookup happens once per method. The annotation also works directly on a method of any other bean, but on an interface it is found only for `@Service` beans. The toggle is checked before the transaction is opened, so a disabled feature does not touch the database.

### Configuration

Default values are in `application.properties`:

```properties
feature.cosmoCats.enabled=true
feature.kittyProducts.enabled=false
```

The key can be written as `cosmoCats`, `cosmocats`, `cosmo-cats` or `cosmo_cats`, it is the same flag. A feature without a flag is disabled.

Values can be changed for an environment:

| Way | Example |
|---|---|
| `dev` profile, `application-dev.properties` | `./gradlew bootRun --args='--spring.profiles.active=dev'` enables `kittyProducts`, other toggles keep their default values |
| environment variable | `FEATURE_COSMOCATS_ENABLED=false` disables `cosmoCats`, even if the flag is not in `application.properties` |

In an environment variable the feature name is written without separators: `FEATURE_COSMOCATS_ENABLED`. `FEATURE_COSMO_CATS_ENABLED` is not read, because Spring treats every `_` as a dot in the property name.

### Startup log

At startup the application logs the state of every feature:

```
INFO  Feature cosmoCats is enabled
INFO  Feature kittyProducts is disabled
```

It also warns about a feature without a flag (`Feature kittyProducts has no flag in the configuration, so it is disabled`) and about a flag that matches no feature (`Flag feature.cosmoCat.enabled does not match any feature`). If one flag is set twice with different values, for example `cosmoCats=true` and `cosmo-cats=false`, the application does not start.

To add a feature, add a constant to `FeatureToggles` and a `feature.<name>.enabled` property.

### Limitations

The toggle is checked by a Spring AOP proxy, so it works only when the method is called from another bean. A call from the same class (`this.getCosmoCats()`) or a call to a `private` method is not checked.

## Database

PostgreSQL schema in the third normal form:

| Table | What it stores | Constraints |
|---|---|---|
| `category` | product categories | unique name |
| `product` | name, price, category | name is unique within a category, price > 0 |
| `orders` | status, creation time, version for optimistic locking | only known statuses |
| `order_item` | product, quantity and price at the moment of purchase | a product appears once per order, quantity > 0 |
| `cosmo_cat` | cosmo cats: name and home planet, behind the `cosmoCats` toggle | unique name |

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
| Unit, feature toggles | `FeatureToggleServiceTest`, `FeatureToggleConfigurationTest`, `FeatureToggleAspectTest`, `CosmoCatServiceImplTest` | toggle state, keys in other forms, startup log, reading toggles from properties, the `dev` profile and an environment variable; the aspect with the annotation on a method and on a service interface; `getCosmoCats()` through a real Spring AOP proxy with the toggle enabled, disabled and switched while the application runs |
| Controllers (`@WebMvcTest`) | `ProductControllerTest`, `CategoryControllerTest`, `OrderControllerTest`, `ReportControllerTest` | HTTP contract and request validation: valid, boundary and invalid cases |
| Integration, repositories (`@DataJpaTest`) | `JpaProductRepositoryIT`, `JpaCategoryRepositoryIT`, `JpaOrderRepositoryIT`, `OrderFetchIT`, `OrderOptimisticLockIT`, `DatabaseConstraintsIT`, `JpaCosmoCatRepositoryIT` | CRUD, pagination, database constraints, number of queries and optimistic locking on a real PostgreSQL |
| Integration, API (`@SpringBootTest`) | `ProductApiIT`, `OrderApiIT`, `DeliveryApiIT` | full path controller → service → repository; the delivery service is replaced by a WireMock stub |

Integration tests are isolated: the catalog tables are cleared before each test, and test data uses fixed ids.

### Coverage

- JaCoCo HTML report: `build/reports/coverage/index.html`
- Short test summary: `build/reports/tests/test-summary.md`
- Minimum line coverage is **80% for every file** (`minimumCoveragePerFile` in `build.gradle`); if any file is below the threshold, `./gradlew build` fails. Only the application main class is excluded.
