# AI Assistance and Verification Record

## 1. Purpose

This record documents how AI was used as an engineering assistant for the course enrollment and FIFO waitlist assessment. AI-generated suggestions are treated as proposals; repository source, business rules, and test results remain the basis for accepting implementation decisions.

> Candidate action before submission: update this record with any additional prompts used in an IDE assistant or other AI tool, the exact files changed, and the actual test/build output. Do not claim that a suggestion was implemented or verified unless that work was completed.

## 2. AI activities and prompts

### Activity A – Assessment analysis and implementation planning

**Prompt used (conversation request):**

> can you review this task given to me, suggest me how to implement in better way.

**AI contribution:** Summarized the assessment requirements and proposed a bounded Spring Boot service design covering enrollment, drop, prerequisite checks, FIFO waitlist promotion, transaction boundaries, locking, and focused tests.

**Decision:** Used as a design starting point, not copied as a finished implementation. The proposed code was illustrative and needed to be reconciled with the actual starter project.

**Verification performed:** Inspected the uploaded project ZIP and compared its controller, entities, repositories, services, Maven configuration, and application properties against the proposed design. This review identified naming, import, query, method-signature, and compilation issues recorded in `DESIGN.md`.

### Activity B – Documentation preparation

**Prompt used (conversation request):**

> based on attached zip file, can help to provide below files `DESIGN.md`, `AI-ASSISTANCE.md` and `README.md`.

**AI contribution:** Drafted documentation grounded in the supplied project structure and source files. The design document separates intended behavior from implementation gaps. The README records the current technology stack, setup commands, endpoint intent, and known blockers.

**Decision:** Documentation draft accepted as a starting point, with explicit caveats where the code is incomplete. Candidate should review the assumptions and adjust them to match the final implementation.

**Verification performed:** Read the ZIP contents directly, including `pom.xml`, the controller, all supplied entity/repository/service classes, and `application.properties`. A Maven compile was attempted in the inspection environment but could not run because the `mvn` executable was not installed. Therefore no successful build or test result is claimed.

## 3. Design suggestions – disposition

| AI suggestion | Disposition | Reason / follow-up |
|---|---|---|
| Keep the feature within a controller/service/repository boundary | Accepted as the target structure | Matches the existing package layout and keeps the scope bounded. |
| Keep enrollment and drop/promotion transactional | Accepted as a design requirement | Prevents partially applied state transitions. Must be verified with integration tests. |
| Use an offering-level pessimistic write lock | Provisional / verify against starter conventions | `CourseOfferingRepository` already contains a `PESSIMISTIC_WRITE` query draft. Confirm that all state-changing paths use the same lock and that the target database supports the expected behavior. |
| Enforce uniqueness in the database | Accepted as a required safeguard | Application existence checks alone are insufficient. Add and test constraints in the final schema. |
| Skip an ineligible learner during promotion and retain their waitlist entry | Accepted as the documented policy | Avoids queue blockage while preserving the learner's original position. Confirm this policy with the assessment owner if requirements are interpreted differently. |
| Use the enrollment table as the source of truth for occupied seats | Accepted | Avoids maintaining a separately mutable count that can drift. |
| Treat the current prerequisite check as complete | Rejected | The supplied `PrerequisiteService` only checks for non-null IDs and has no prerequisite data source. It is a placeholder. |
| Treat the supplied project as buildable or tests as passing | Rejected | Source review found multiple compile-time and consistency issues; Maven was unavailable for an actual compile. |

## 4. Independent review checklist

Complete this checklist after fixing the source and before submission:

- [ ] Confirm the entity names, filenames, imports, constructors, and repository generic types compile.
- [ ] Confirm all JPQL queries are valid and all named parameters are bound correctly.
- [ ] Confirm the prerequisite rule and its source of truth are explicitly defined.
- [ ] Confirm duplicate enrollment and active waitlist entries are prevented by database constraints.
- [ ] Confirm enrollment and drop/promotion acquire the same offering-level lock.
- [ ] Confirm drop and promotion commit or roll back atomically.
- [ ] Confirm FIFO order is stable and ineligible learners are skipped consistently.
- [ ] Run the complete Maven test suite and record the actual output below.
- [ ] Run a database-backed concurrency test and record the actual outcome.
- [ ] Review the final diff to ensure no unrelated starter functionality was removed.

## 5. Verification evidence

**At the time this document was generated:**

- Source inspection: completed for the files present in the uploaded ZIP.
- Maven compile: not executed successfully; the environment did not have Maven installed (`mvn: command not found`).
- Automated tests: none were present in the supplied ZIP; no test result is claimed.
- Runtime/API verification: not performed.

**Fill in after local verification:**

```text
Environment:
  Java version:
  Maven version:
  Database/profile:

Commands executed:
  mvn clean test
  mvn spring-boot:run

Build result:
Test result (tests run / passed / failed):
Concurrency test result:
Manual API checks:
  - Enroll with capacity available:
  - Enroll when full:
  - Duplicate enrollment:
  - Drop and FIFO promotion:
  - Ineligible learner skipped:

Files changed after AI suggestions:
Human review notes / rejected suggestions:
```

## 6. Responsible-use note

No credentials, access tokens, personal learner records, or production secrets should be included in AI prompts or this record. Review generated code for correctness, security, maintainability, and compatibility with the starter project before accepting it.
