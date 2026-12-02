# AI assistance and verification

Codex interpreted the assessment, proposed the design, implemented the Java service and CLI, wrote the tests, and drafted the documentation. The candidate requested Gradle in place of Maven and asked for diagrams and a feature summary.

## Engineering decisions

| AI response or suggestion | Disposition and affected files | Verification |
| --- | --- | --- |
| Use the brief's in-memory fallback with an executable CLI for one offering. | Adopted in `CourseRegistration.java`, `CourseRegistrationCli.java`, and `README.md`. | Workspace inspection found the brief as the only supplied file. Codex exercised the packaged JAR as a separate process. |
| Recheck eligibility during promotion, remove each ineligible entry when examined, and preserve the remaining FIFO order. | Adopted in `CourseRegistration.java` and documented in `DESIGN.md`. | The promotion tests covered successive drops, an ineligible head, an entirely ineligible queue, and a learner who rejoined after restoring eligibility. The packaged CLI also exercised both revocation cases. |
| Use one instance lock for all state operations and derive remaining capacity from enrollment count. | Adopted in `CourseRegistration.java`, with focused assertions in `CourseRegistrationTest.java`. | Codex traced the common lock through `enroll`, `drop`, prerequisite updates, and snapshots. A barrier-based test checked competing requests for the final seat, including a duplicate. |
| Use Maven and JUnit for the initial version. | Initially adopted. Replaced the build with Gradle at the candidate's request and kept the JUnit suite. The migration added `build.gradle`, `settings.gradle`, and the Gradle Wrapper. | The original Maven build passed. After the migration, the Gradle Wrapper built the project from a clean state, and all 10 tests passed. |
| Document the service decisions and CLI session with Mermaid. | Adopted in `FLOW.md`. The README lists implemented features and scope exclusions. | Codex traced each flowchart branch against the Java methods. The packaged CLI produced the final state shown in the sequence. |

## Verification evidence

Codex ran a clean build with the Gradle 8.13 Wrapper and JDK 17.0.12. This environment lacked access to Maven Central, so a temporary Gradle init script pointed dependency resolution at the existing local JUnit cache. The project uses Maven Central by default. The clean build reported 10 tests, zero failures, zero errors, and zero skips. Gradle produced `build/libs/course-waitlist-1.0.0.jar` and the test report at `build/reports/tests/test/index.html`.

Codex ran `java -jar build/libs/course-waitlist-1.0.0.jar` with the README's input and verified every output line. Ben and Divya were enrolled at the end, with an empty queue and zero available seats. Codex also supplied commands to `gradlew.bat run` and confirmed that Gradle forwarded input to the CLI. Earlier packaged CLI checks covered an entirely ineligible queue and malformed commands. The service and CLI source carried over unchanged during the Gradle migration.

| Assessment criterion | Evidence |
| --- | --- |
| Eligible enrollment with capacity | `eligibleLearnerTakesAnAvailableSeat` |
| Full offering and duplicate membership | `fullOfferingQueuesOnceAndDuplicateRequestsPreservePosition` |
| FIFO promotion after drop | `successiveDropsPromoteOneLearnerEachInFifoOrder` |
| Ineligible enrollment and promotion | `prerequisiteFailureLeavesEnrollmentAndQueueUntouchedAtAnyCapacity`, `promotionRemovesAnIneligibleHeadAndLeavesUnexaminedLearnersInOrder`, and `dropLeavesASeatWhenOnlyIneligibleLearnersRemain` |
| Invalid requests and repeated drops | `invalidUnknownAndRepeatedDropRequestsDoNotChangeState` and the CLI invalid-input check |
| Focused automated coverage | 10 JUnit tests, including `concurrentRequestsForTheLastSeatPreserveCapacityAndUniqueness` |

## Independent review

The checks above were run by Codex. Candidate review is pending.
