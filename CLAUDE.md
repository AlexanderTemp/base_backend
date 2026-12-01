# base

Reusable backend base for personal projects: Kotlin 2.4, Spring Boot 4.2, Java 25, Gradle Kotlin DSL.

## Architecture
style: hexagonal-ddd
topology: modular-monolith
layers: domain → application → adapter(in|out); dependencies point inward
enforcement: spring-modulith (modules), archunit (layers)

This style replaces the `spring-boot-template` plugin's layered CRUD layout: do not generate `controller/`, `service/`, `repository/` packages.

### Package layout

```
bo.aynicode.base
├── shared/                    # shared kernel: base types, error handling, config
└── <context>/                 # one package per bounded context (Spring Modulith module)
    ├── domain/                # aggregates, value objects, outbound ports
    │   └── event/             # domain events (public API: named interface)
    ├── application/           # use-case implementations (internal, not exposed)
    │   └── port/              # use-case interfaces and their command/result types (public API: named interface)
    └── adapter/
        ├── in/web/            # controllers, request/response DTOs
        └── out/persistence/   # JPA entities, repository adapters, mappers
```

### Rules
- `domain` is pure Kotlin: no Spring, JPA or `adapter` imports.
- `application` depends only on `domain`; transactions live here.
- Adapters depend inward and never on each other; controllers never expose domain objects.
- Modules talk only through their public API or domain events.
- Every rule above is verified by a test; a violation fails the build.

## spring-boot-template plugin (mandatory)
Before planning or implementing any step, consult the plugin's skills (`conventions` first, then `spring-boot` and its references, `jpa-patterns`, `testing-patterns`, `logging-patterns`, `code-quality`, `design-patterns`, as the step requires) and its agents (`spring-boot-engineer`, `code-reviewer`, `security-engineer`, `docker-expert`, `devops-engineer`, `kubernetes-specialist`). State which ones were used. Only the overrides below take precedence over them.

### Overrides
- Kotlin, not Java: data classes replace records; the No-Lombok rule does not apply.
- Gradle (`./gradlew build`), not Maven (`./mvnw clean verify`).
- Group `bo.aynicode`, not `pl.piomin.services`.
- All other plugin conventions apply: Boot 4 starters, Jackson 3, Problem Details, Flyway with `ddl-auto: validate`, Testcontainers with `@ServiceConnection`, `RestClient`, virtual threads, `@ConfigurationProperties`.

## Decisions
- Database: PostgreSQL. Local: `compose.yaml`, started by `bootRun` (spring-boot-docker-compose). Tests: Testcontainers via `TestcontainersConfiguration`. Production: `SPRING_DATASOURCE_*` env vars.
- Environments: profiles `dev` (default via `spring.profiles.default`, also reads a local `.env`) and `prod` (set `SPRING_PROFILES_ACTIVE=prod`); tests use `test`. Variables (documented in `.env.example`): `SPRING_PROFILES_ACTIVE`, `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD`. The URI is `spring.datasource.url` in `application-dev.yml` (local default) and `application-prod.yml` (no default); `compose.yaml` reads the same variables and its `org.springframework.boot.ignore` label makes the explicit dev datasource win over spring-boot-docker-compose; Testcontainers `@ServiceConnection` wins in tests. `shared.config.DatabaseProperties` (`@Validated`, prefix `spring.datasource`) fails startup on a missing or invalid value, before the DataSource is built.
- Domain models and JPA entities are separate classes: entities and mappers live in `adapter/out/persistence`.
- Architecture rules: `ModularityTests` (Spring Modulith) and `ArchitectureTests` (ArchUnit); register every new adapter package in `ArchitectureTests`.
- Spring Modulith public API: each module exposes `<context>.application.port` (use-case interfaces and their command/result types) and `<context>.domain.event` (domain events) as named interfaces via `package-info.java` files under `src/main/java` with `@NamedInterface`; use-case implementations stay in `<context>.application` and are not exposed. Port signatures and event payloads use only exposed types (own port DTOs, `shared` kernel types, or primitives), never internal domain types. `shared` is an OPEN module (`@ApplicationModule(type = Type.OPEN)`). Applied when the first module is created in Step 3.
- Build and verify with `./gradlew build` (needs Docker).
