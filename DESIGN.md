# Course Enrollment and Waitlist – Design Specification

## 1. Purpose and scope

This document describes the intended design for the bounded course-offering workflow in this repository:

- Enroll a learner when a seat is available.
- Add an eligible learner to a FIFO waitlist when the offering is full.
- Drop an existing enrollment.
- Promote the earliest eligible learner when a seat becomes available.

This is not a complete registration platform. Catalog management, authentication/identity integration, payments, frontend screens, multi-term registration, notifications, deployment infrastructure, and a configurable policy engine are out of scope.

The supplied project is a Java 17 / Spring Boot 3.5.6 / Spring Data JPA application using H2. The current source is a partially implemented draft and has compile-time and consistency issues. This document therefore describes the target behavior and identifies the gaps that must be resolved before the implementation can be considered complete. It does not claim that the current code builds or passes tests.

## 2. Service boundary and responsibilities

The primary application boundary is `EnrollmentService`.

| Component | Responsibility |
|---|---|
| `EnrollmentController` | Expose HTTP endpoints, validate path/request input, translate service results into HTTP responses. |
| `EnrollmentService` | Orchestrate enrollment, drop, duplicate checks, capacity checks, waitlist insertion, and promotion in transactions. |
| `PrerequisiteService` | Determine whether a learner satisfies the offering's prerequisite rule. |
| `CourseOfferingRepository` | Load and lock the offering row. |
| `EnrollmentRepository` | Query and persist active enrollments. |
| `WaitlistRepository` | Query, order, and update waitlist entries. |

Keep the business workflow in the service layer. Repositories should perform persistence operations rather than contain business policy. For this small feature, a separate promotion service is optional; it should only be introduced if it makes the orchestration materially clearer.

## 3. Domain model and persistence

The intended model uses three entities already represented in the source tree:

### `CourseOffering`

- `id`: primary key.
- `courseName`: display name.
- `capacity`: maximum number of active enrollments; must be greater than or equal to zero.
- `version`: the current source declares this as a `String`. If optimistic locking is selected, replace it with a numeric JPA `@Version` field (`Long` or `Integer`). If pessimistic locking is retained, a version field is not required for that locking strategy.

### `Enrollment`

- `id`: primary key.
- `offeringId`: owning course offering.
- `learnerId`: learner identifier.
- `enrolledAt`: enrollment timestamp.

There must be at most one active enrollment for a `(offeringId, learnerId)` pair. Enforce this with a database unique constraint, not only an application-level existence check.

### `WaitlistEntry`

- `id`: primary key.
- `offeringId`: owning course offering.
- `learnerId`: learner identifier.
- `queuePosition`: monotonically increasing sequence within an offering, or another stable ordering key.
- `createdAt`: time the learner joined the waitlist.
- `status`: at minimum `WAITING`, `PROMOTED`, or `CANCELLED`.

Use a stable queue sequence for FIFO ordering. Timestamp-only ordering can be ambiguous when two requests have the same timestamp precision. Enforce at most one active `WAITING` entry per `(offeringId, learnerId)` pair. The exact database constraint depends on the database's support for partial/filtered unique indexes; for H2 portability, consider a separate active-waitlist representation or enforce uniqueness with a suitable schema design and offering-level lock.

The current repository stores IDs directly rather than declaring JPA relationships. That is acceptable for this bounded slice if the database constraints and offering existence checks are implemented consistently. A learner entity/repository is not present in the supplied project.

## 4. Business assumptions and policy decisions

The following policy is recommended for this implementation and should be stated in the submission:

1. A learner may have only one active enrollment per offering.
2. A learner may have only one active `WAITING` entry per offering.
3. A learner must satisfy the prerequisite rule to enroll or join the waitlist.
4. When an offering is full, only eligible learners are added to the waitlist.
5. On promotion, process waitlist entries in ascending `queuePosition` order.
6. If a waiting learner is no longer eligible at promotion time, skip that learner and leave the entry in `WAITING` status. Continue until the first eligible learner is found.
7. Promote at most one learner for one newly opened seat. If no eligible learner exists, the seat remains available.
8. A drop request for a learner who is not currently enrolled returns a clear `NOT_ENROLLED` result and does not change state.
9. A repeated drop is therefore harmless and returns `NOT_ENROLLED`.
10. The prerequisite implementation in the supplied draft currently returns `true` for any non-null IDs. This is only a placeholder, not a real prerequisite check. The actual rule/data source must be clarified or explicitly documented as a prototype assumption.

The assessment asks the candidate to define the prerequisite rule. The starter project does not provide prerequisite data, a learner entity, or a completion-history repository. Do not imply that real prerequisite validation exists until that source of truth is added.

## 5. Enrollment workflow

The `enroll(offeringId, learnerId)` operation should run in a transaction and follow this order:

1. Reject null/invalid identifiers at the API boundary (and validate again where needed in the service).
2. Load the offering while acquiring the selected concurrency lock.
3. Return `COURSE_NOT_FOUND` (or map to HTTP 404) if the offering does not exist.
4. Check whether the learner is already enrolled; return `ALREADY_ENROLLED` without mutation.
5. Check whether the learner already has a `WAITING` entry; return `ALREADY_WAITLISTED` without mutation.
6. Check prerequisite eligibility. If false, return `PREREQUISITE_FAILED` and do not create an enrollment or waitlist entry.
7. Count active enrollments for the offering.
8. If the count is less than capacity, insert the enrollment and return `ENROLLED`.
9. Otherwise insert one `WAITING` entry with the next queue position and return `WAITLISTED`.

The existence checks improve the user-facing result, while database uniqueness constraints protect against duplicates from other code paths or unexpected concurrency. Handle a unique-constraint violation deliberately if it can still occur.

## 6. Drop and FIFO promotion workflow

The `drop(offeringId, learnerId)` operation should:

1. Start a transaction and acquire the same offering-level lock used by enrollment.
2. Verify that the offering exists.
3. Find the learner's active enrollment. If none exists, return `NOT_ENROLLED` without mutation.
4. Delete or deactivate the enrollment.
5. Query `WAITING` entries ordered by `queuePosition` ascending.
6. Re-evaluate each learner's prerequisite eligibility at promotion time.
7. Skip ineligible entries without changing their queue status or position.
8. For the first eligible learner, create an enrollment and change that waitlist entry to `PROMOTED` in the same transaction.
9. Stop after one successful promotion. If no eligible learner is found, leave the seat open.

The enrollment insert and waitlist status update must commit or roll back together. If promotion fails unexpectedly, the drop should also roll back so the operation does not leave a partially processed state.

## 7. Capacity and data invariants

The implementation must preserve these invariants:

- `0 <= activeEnrollmentCount <= capacity` for every offering.
- A learner has at most one active enrollment per offering.
- A learner has at most one active `WAITING` entry per offering.
- A learner cannot be both actively enrolled and actively waiting for the same offering.
- A `PROMOTED` waitlist entry corresponds to an enrollment created by promotion; the status update and enrollment insert are atomic.
- FIFO order is determined by a stable queue position, not by incidental database return order.
- A failed or duplicate operation does not change capacity, enrollment, or waitlist state.

Treat active enrollment rows as the source of truth for occupied seats:

`availableSeats = capacity - count(active enrollments)`

Do not maintain a second mutable enrollment count unless there is a demonstrated need and the update is transactionally protected.

## 8. Concurrency and transaction strategy

The current `CourseOfferingRepository` draft indicates an intended `PESSIMISTIC_WRITE` lock through `findByIdForUpdate`. For this bounded workflow, an offering-row pessimistic write lock is a straightforward strategy:

- Acquire the offering lock before checking capacity or changing enrollment/waitlist state.
- Use the same lock order in both enrollment and drop/promotion paths.
- Keep the complete state transition inside one `@Transactional` service method.
- Ensure the offering row exists and is lockable before proceeding.

This serializes competing enrollment/drop operations for the same offering while allowing different offerings to proceed independently. It is important that every code path which changes capacity-related state follows the same locking convention.

Add database unique constraints for enrollment identity and active waitlist identity as a second line of defense. A pessimistic lock does not replace constraints against other writers that bypass the service.

If the supplied starter has an established transaction or locking convention beyond the current draft, preserve it and document the reason for any change. A focused concurrency integration test should use the same database/locking mode as the application. An in-memory mock test cannot prove database lock behavior.

## 9. API design

The controller draft uses `/api/course` and path parameters. A clearer REST shape would be:

| Method | Endpoint | Purpose |
|---|---|---|
| `POST` | `/api/course-offerings/{offeringId}/enrollments/{learnerId}` | Enroll or waitlist a learner. |
| `DELETE` | `/api/course-offerings/{offeringId}/enrollments/{learnerId}` | Drop an active enrollment and attempt promotion. |

The service result should distinguish at least:

- `ENROLLED`
- `WAITLISTED`
- `ALREADY_ENROLLED`
- `ALREADY_WAITLISTED`
- `PREREQUISITE_FAILED`
- `NOT_ENROLLED`
- `COURSE_NOT_FOUND`

The current `EnrollmentResult` enum does not yet contain all these values. Decide and document a consistent HTTP mapping. For example, successful state changes can return 200 or 201 depending on the endpoint contract; invalid IDs can return 400; missing offerings can return 404; duplicate/no-op outcomes can return a documented 200 or 409 response. Avoid returning `201 Created` for every possible service result.

## 10. Testing strategy

At minimum, add service tests for:

- Enrollment with an available seat.
- Enrollment when capacity is full (waitlist insertion).
- Duplicate enrollment.
- Duplicate waitlist request.
- Prerequisite failure.
- Drop of an enrolled learner.
- Drop of a learner who is not enrolled.
- Repeated drop.
- FIFO promotion of the earliest eligible learner.
- Skipping an ineligible learner while retaining their waitlist entry.
- No eligible waitlisted learner (seat remains available).
- Failure during promotion rolls back the drop and promotion state.

Add a database-backed concurrency test where practical: for capacity one and multiple simultaneous eligible enrollment attempts, verify exactly one active enrollment and that the remaining unique learners are waiting. Also verify there are no duplicate rows and capacity is never exceeded.

Use unit tests for business branching and integration tests for JPA mappings, constraints, transactions, and locking. The supplied ZIP currently contains no `src/test` source files, so test coverage is a deliverable still to be added.

## 11. Current implementation gaps found during source review

The following issues were visible in the supplied ZIP and should be resolved before claiming the feature is runnable:

- `EnrollmentController` imports `Entrollment` and `EmployeeService`, while its constructor accepts a type that does not match the declared `EnrollmentService` field. Its result type/imports are also incomplete, and the endpoint spelling is `entroll`.
- `CourseOffering` imports `com.lombok.*`; the standard Lombok package is `lombok.*`, and Lombok is not declared as a dependency in `pom.xml`. Alternatively, remove Lombok annotations and write ordinary Java accessors.
- The enrollment source file declares `Entrollment`, while the service/repositories refer to `Enrollment`. It also has an invalid constructor declaration and missing date imports/initialization.
- `WaitlistEntry` has duplicate imports, a misspelled `queuePostition` field, and no explicit enum/status or queue-position policy.
- Repository files contain imports for unrelated/missing `Employee`/`CourseOffering`/`Enrollment` types, malformed or incorrect JPQL, and method signatures that do not match the service calls. The enrollment existence query also has an unbound learner parameter in the draft.
- `EnrollmentService` contains syntax errors, inconsistent field names, missing imports, missing result enum constants, and calls to repository methods that are not declared correctly.
- `PrerequisiteService.isEligible` currently accepts `(offeringId, learnerId)`, while the service draft calls it in the opposite order. Its current implementation only checks for non-null IDs and does not validate an actual prerequisite.
- `application.properties` configures H2 in-memory storage and `ddl-auto=update`; this is suitable for a local demo, not a production persistence strategy.
- There are no automated tests in the supplied ZIP.

These are source-review observations, not a complete compiler/test report. Maven was not available in the inspection environment, so a build could not be executed here.

## 12. Trade-offs and limitations

- H2 keeps local setup simple but does not establish production database behavior. Re-run integration/concurrency tests against the intended production database before deployment.
- The starter has no learner/prerequisite data model. Eligibility is therefore a placeholder until its rule and source of truth are defined.
- IDs are stored directly in the draft entities. This avoids introducing unnecessary entity relationships for the bounded slice, but referential integrity should be considered if the schema is expanded.
- The offering-level lock favors correctness and simplicity over maximum write throughput for one highly contended offering.
- The feature intentionally handles one offering's enrollment/drop/waitlist workflow only.
