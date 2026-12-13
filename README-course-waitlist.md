# Course Enrollment and FIFO Waitlist (Spring Boot + JPA)

A bounded backend implementation exercise for enrolling learners in one course offering, dropping an enrollment, and promoting the earliest eligible learner from a FIFO waitlist.

> **Current repository status:** The uploaded starter is a partial draft and is not yet build-ready. The source contains inconsistent class names/imports, incomplete repository queries and method declarations, service syntax errors, and no automated tests. See [DESIGN.md](DESIGN.md) for the detailed review and required fixes. Do not treat the endpoints or implementation as verified until the blockers are resolved and the commands below pass locally.

## 1. Technology stack

- Java 17
- Spring Boot 3.5.6
- Spring Web
- Spring Data JPA / Hibernate
- H2 in-memory database
- Maven
- JUnit 5 / Spring Boot Test (test dependency is present; test classes still need to be added)

## 2. Feature scope

The intended service supports:

1. Enrolling a learner if a seat is available.
2. Adding an eligible learner to a waitlist if the offering is full.
3. Preventing duplicate active enrollment and duplicate active waitlist requests.
4. Dropping an existing enrollment.
5. Promoting the earliest eligible waitlisted learner when a seat opens.

The recommended waitlist policy is FIFO by a stable queue position. If a learner at the front of the queue is no longer eligible, skip that learner but retain their `WAITING` entry and original position; continue to the next eligible learner. Promote at most one learner for one newly opened seat. If no eligible learner is found, leave the seat open.

Prerequisite validation is not complete in the supplied starter: `PrerequisiteService` currently checks only that the IDs are non-null. The actual prerequisite rule and its source of truth must be defined before this can be considered real eligibility validation.

## 3. Project structure

```text
src/main/java/com/example/demo/
├── controller/
│   └── EnrollmentController.java
├── entity/
│   ├── CourseOffering.java
│   ├── Enrollment.java
│   └── WaitlistEntry.java
├── repository/
│   ├── CourseOfferingRepository.java
│   ├── EnrollmentRepository.java
│   └── WaitlistRepository.java
└── service/
    ├── EnrollmentResult.java
    ├── EnrollmentService.java
    └── PrerequisiteService.java

src/main/resources/
└── application.properties

DESIGN.md
AI-ASSISTANCE.md
README.md
```

The tree above shows the intended names and responsibilities. The supplied ZIP currently declares some entity names differently from their filenames and has incomplete references; reconcile those before running the application.

## 4. Prerequisites

Install:

- JDK 17 or later
- Apache Maven 3.6 or later

Check your environment:

```bash
java -version
mvn -version
```

## 5. Build and run

From the project root (the directory containing `pom.xml`):

```bash
mvn clean test
```

After the compile errors are fixed and tests pass, start the application:

```bash
mvn spring-boot:run
```

The configured server port is `8080`.

Package the application:

```bash
mvn clean package
```

Run the packaged JAR (after a successful package build):

```bash
java -jar target/springboot-jpa-demo-0.0.1-SNAPSHOT.jar
```

**These are the intended commands, not verified results.** Maven was not installed in the environment used to inspect the uploaded ZIP, and the current source has known compile blockers.

## 6. Database configuration

The supplied `src/main/resources/application.properties` configures an H2 in-memory database:

```properties
spring.datasource.url=jdbc:h2:mem:regdb
spring.datasource.driver-class-name=org.h2.Driver
spring.datasource.username=sa
spring.datasource.password=
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=true
spring.jpa.properties.hibernate.format_sql=true
spring.h2.console.enabled=true
spring.h2.console.path=/h2-console
server.port=8080
```

When the application is running, the H2 console is configured at:

`http://localhost:8080/h2-console`

Connection details:

| Setting | Value |
|---|---|
| JDBC URL | `jdbc:h2:mem:regdb` |
| User | `sa` |
| Password | blank |

H2 is in-memory, so data is not retained after the application stops. `ddl-auto=update` is convenient for a local exercise; use managed schema migrations and an appropriate database configuration for a production system.

## 7. Intended API

The controller in the supplied ZIP is incomplete and its current mappings should be corrected before relying on them. The recommended REST contract is:

| Method | Endpoint | Description |
|---|---|---|
| `POST` | `/api/course-offerings/{offeringId}/enrollments/{learnerId}` | Enroll the learner or place them on the waitlist. |
| `DELETE` | `/api/course-offerings/{offeringId}/enrollments/{learnerId}` | Drop the learner's enrollment and attempt FIFO promotion. |

Suggested service outcomes:

- `ENROLLED`
- `WAITLISTED`
- `ALREADY_ENROLLED`
- `ALREADY_WAITLISTED`
- `PREREQUISITE_FAILED`
- `DROPPED`
- `NOT_ENROLLED`
- `COURSE_NOT_FOUND`

Define a consistent HTTP status and response body for each outcome in the controller. Do not return `201 Created` for duplicate or rejected outcomes.

## 8. Concurrency and correctness

The repository draft indicates an intended pessimistic write lock on the course offering. The recommended approach is to acquire that offering lock before capacity checks or any enrollment/drop/promotion mutation, and to use the same lock in both enrollment and drop flows.

Also add database uniqueness constraints for `(offering_id, learner_id)` on enrollments and for active waitlist membership. Application-level existence checks alone do not guarantee uniqueness. Keep the drop and promotion changes in one transaction.

See [DESIGN.md](DESIGN.md) for invariants, assumptions, locking details, and the testing strategy.

## 9. Tests

The uploaded ZIP does not currently contain test classes. Add focused unit and integration tests for:

- Available capacity and full capacity.
- Duplicate enrollment and duplicate waitlist requests.
- Prerequisite failure.
- Successful drop, invalid drop, and repeated drop.
- FIFO promotion.
- Skipping and retaining an ineligible learner.
- No eligible learner available for promotion.
- Transaction rollback if promotion fails.
- Concurrent enrollment attempts against a capacity-limited offering.

Run tests with:

```bash
mvn clean test
```

A database-backed integration test is needed to verify actual JPA constraints and pessimistic locking; a mocked unit test alone cannot prove database concurrency behavior.

## 10. Known gaps to resolve before submission

1. Correct the controller constructor, imports, result type, and endpoint mappings.
2. Standardize the entity class/file names (`Enrollment` versus `Entrollment`) and fix constructors, imports, and timestamp types.
3. Remove the invalid `com.lombok` imports or add the correct Lombok dependency and imports.
4. Fix repository generic types, JPQL, parameter bindings, and method signatures.
5. Complete `EnrollmentResult` so it represents all service outcomes.
6. Fix service syntax and align all repository/service method names and parameter order.
7. Define and implement the prerequisite rule rather than relying on the current non-null placeholder.
8. Add uniqueness constraints, transactional behavior, and a consistent offering-level locking strategy.
9. Add the automated tests listed above and record actual build/test evidence in `AI-ASSISTANCE.md`.

## 11. Documentation

- [DESIGN.md](DESIGN.md) – service boundary, model, business assumptions, invariants, FIFO policy, concurrency, tests, and source-review findings.
- [AI-ASSISTANCE.md](AI-ASSISTANCE.md) – AI prompts/activities, accepted or rejected suggestions, independent review, and verification record.
