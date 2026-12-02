# AGENTS.md — ddm-file-storage

> Global code style, Javadoc rules, environment config policy, Git conventions,
> and prohibited operations are defined in the [Global CLAUDE.md](../CLAUDE.md).
> This file covers only what is specific to this library.

---

## Build & Test Commands

```shell
# Full build: compile + tests + JaCoCo coverage + SBOM generation
mvn verify

# Build without tests
mvn package -DskipTests

# Run all unit tests
mvn test

# Run a single test class
mvn test -Dtest=FileStorageServiceTest
mvn test -Dtest=FormDataFileStorageServiceTest

# Run a single test method
mvn test -Dtest=FileStorageServiceTest#shouldRetrieveFile

# JaCoCo coverage report only
mvn jacoco:report
```

All tests live in `src/test/java/` and are named `*Test.java`. They use Mockito and AssertJ,
so `mvn test` is sufficient.

---

## Architecture

This library is a **single-module Maven project** for managing file data using Ceph storage.

**Core Components:**

| Component | Purpose |
|---|---|
| `FileStorageService` | Main service for file operations (get, put, delete). |
| `FormDataFileStorageService` | Specialized service for form data file operations. |
| `FileRepository` | Contract for file storage operations. |
| `FileRepositoryImpl` | Implementation using `ddm-ceph-client`. |
| `CephFormDataFileRepository` | Specialized repository for form data in Ceph. |
| `FileDataCephStorageConfiguration` | Configuration for Ceph credentials and endpoint. |
| `FileStorageServiceFactory` | Factory for creating file storage service instances. |
| `FormDataFileKeyProvider` | Contract for generating file storage keys. |
| `FormDataFileKeyProviderImpl` | Implementation of key provider logic. |

**Data Transfer Objects:**

| DTO | Purpose |
|---|---|
| `FileDataDto` | Represents file data with metadata. |
| `BaseFileMetadataDto` | Base metadata (bucket, key, content type, length). |
| `FileMetadataDto` | Extended metadata with user-specific headers. |
| `FileObjectDto` | File object representation. |

**Error Handling:**

- `FileNotFoundException` — thrown when a requested file cannot be found in Ceph storage.

---

## Security Configuration

This module is a **client library** — it has no security layer of its own. Authentication
headers (JWT tokens, X-Access-Token, etc.) are passed through by the caller. No Spring Security 
starter is included.

---

## Testing Conventions

- **Location:** `src/test/java/`
- **Naming:** `*Test.java` (JUnit 5; no `*IT.java` files exist here)
- **Frameworks:** JUnit 5 + AssertJ + Mockito.
- **Test execution:** Use `mvn test` for all unit tests.
- **Sonar coverage exclusion:** The following packages are excluded from coverage checks:
  - `**/dto/**/*`
  - `**/config/**/*`
  - `**/exception/**/*`
  - `**/factory/**/*`

---

## Code Style

### Formatting
- Java 21, 2-space indentation, max line length 120 characters.
- `var` and `final var` are used for local variable type inference throughout.
- Follow Google Java Style Guide.

### Imports
- **Never** use fully-qualified class names inline (e.g., write `List`, not `java.util.List`).
- Static imports at the top.
- No wildcard imports.
- Import order: static → `java.*` → third-party → Spring → internal DDM packages.

### Lombok
Use the standard quartet on DTOs:
```java
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
```
For DTOs that extend another DTO, use:
```java
@Data
@SuperBuilder
@NoArgsConstructor
@AllArgsConstructor
@EqualsAndHashCode(callSuper = true)
```
For DTOs requiring Jackson deserialization with a builder (no public no-arg constructor):
```java
@Data
@Builder
@Jacksonized
```
For immutable value objects, use selective `@Getter` per field + `@Builder` (see `ByteArrayMultipartFile`).
Use `@Builder.Default` to specify default field values.

### Naming
- Classes: `PascalCase`
- Methods / variables: `camelCase`
- Constants: `UPPER_SNAKE_CASE`
- Test methods: `should*` pattern (e.g., `shouldSendDeleteRequest`, `shouldHandleValidationException`)

### Javadoc
- **Always** use `/** */` for class-level and public method documentation.
- Use `//` only for short clarifications *inside* method bodies.
- DTO fields with domain meaning (non-obvious semantics) should have field-level Javadoc.
- Validation annotations must carry human-readable `message` attributes:
  `@NotBlank(message = "System ID is required")`.

### Error Handling
- Throw `IllegalStateException` (with cause) when an unrecoverable internal error occurs
  (e.g., failing to decode an error response body): `throw new IllegalStateException("...", e)`.
- Do **not** swallow exceptions silently.

### Dependency Injection
- **No field injection** (`@Autowired` on fields) in production code.
- Use constructor injection (Lombok `@RequiredArgsConstructor` where applicable).
- `@Autowired` is acceptable in `@SpringBootTest` test classes only.

### Environment Configuration
- **Never** hardcode URLs or environment-specific values in Java or `application.yaml`.
- Use `${PROPERTY_NAME}` with **no default** (e.g., `url = "${digital-document-service.url}"`).
- Hardcoded localhost values are acceptable **only** in `src/test/resources/application.yml`.
