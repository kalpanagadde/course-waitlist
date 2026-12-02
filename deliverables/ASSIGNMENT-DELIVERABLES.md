# Assignment deliverables review

**Assessment:** Focused AI-Assisted Engineering Assessment: Course Waitlist  
**Reviewed:** 2 December 2026, local working tree based on commit `c0507f6`.

**Verdict:** Four of the five listed deliverables are present. The AI prompt and use record is partial. The core functional criteria have implementation and test evidence. The main submission gap is evidence of the candidate’s own review of AI-assisted engineering work.

## Required deliverables

| What the assignment asks for | Status | Evidence and gaps |
|---|---|---|
| Runnable code and focused automated tests | Available | The [service](../src/main/java/edu/registration/CourseRegistration.java), [CLI](../src/main/java/edu/registration/CourseRegistrationCli.java), [Gradle build](../build.gradle), wrappers, and [JUnit suite](../src/test/java/edu/registration/CourseRegistrationTest.java) are present. The inspected local test result reports 10 tests, 0 failures, 0 errors, and 0 skipped. The earlier fresh-checkout review also ran the packaged CLI demo. |
| Proportionate design specification | Available | The [design specification](../docs/DESIGN.md) defines the single-offering boundary, API outcomes, roster and capacity assumptions, membership invariants, FIFO policy, in-memory state, lock scope, and tradeoffs. [Flow diagrams](../docs/FLOW.md) supplement it. The API table predates the local status/report extension and omits the newer `status()` method. The required service slice is documented. |
| AI prompts, responses or summaries, dispositions, affected files or decisions, and verification evidence | Partial | The [AI-use record](../docs/AI-USE.md) names AI contributions, summarizes suggestions, links decisions to files, describes adoption and the move from Maven to Gradle, and records Codex-run checks. It lacks the actual engineering prompts and expressly marks candidate review as pending. The later local menu, prerequisite display, and HTML-report work and its checks are also absent from that record. |
| Brief setup, run, and test instructions | Available | The [README](../README.md) specifies JDK 17, Gradle wrapper use, initial dependency downloads, Windows and Unix commands, running the JAR, running tests, locating the test report, and a demo sequence. |
| Concise limitations or follow-up risks | Available | The limitations section of the [design](../docs/DESIGN.md) covers process-local state, separate instances, simultaneous request ordering, eligibility corrections, lack of waitlist withdrawal, and a delayed drop retry after re-enrollment. This satisfies the requirement within the design document. |

## Acceptance evidence

| Criterion | Where a reviewer can check it |
|---|---|
| 1. Eligible learner gets a seat | `eligibleLearnerTakesAnAvailableSeat` checks membership, queue, and remaining capacity. |
| 2. Full offering queues once | `fullOfferingQueuesOnceAndDuplicateRequestsPreservePosition` checks duplicate requests from enrolled and waiting learners. |
| 3. Drop promotes the earliest eligible learner | `successiveDropsPromoteOneLearnerEachInFifoOrder` checks two consecutive promotions. |
| 4. Prerequisite rule and skip policy | Tests cover rejection at both available and full capacity, an ineligible queue head, an entirely ineligible queue, and rejoining after eligibility is restored. |
| 5. Invalid requests and repeated drops | `invalidUnknownAndRepeatedDropRequestsDoNotChangeState` compares results and snapshots, including a drop by a waitlisted learner. |
| 6. Focused tests and concurrency where practical | Ten JUnit tests include a barrier-based last-seat race with duplicate requests. |
| 7. Recorded and verified AI use | Engineering work and AI-run verification are recorded. Original prompts and evidence of the candidate’s independent review remain outstanding. |

## Missing evidence before submission

1. **Prompts used.** Include the original prompts behind relevant engineering decisions and associate them with the existing response summary, disposition, affected files, and check. Identify any reconstructed wording. If including the later CLI changes, document that interaction as well.
2. **Candidate verification.** Record one or more checks you actually perform yourself. For a meaningful example, predict the result when a queued learner loses and regains eligibility before promotion. Record the commands, expected state, actual state, and the implementation or test you reviewed to explain the result. The earlier Codex test runs and this audit are AI-generated evidence.
3. **Referenced scorecard.** The PDF directs the candidate to use `Course-Registration-Rubric-Score.md`. That file was not present in the reviewed project, and no completed rating against it was found there. Check the original assessment materials for the supplied scorecard before assigning a score. This is a separate assessment instruction beyond the five listed deliverables.

## Submission boundary

The core implementation, tests, design, README, and existing AI-use record are present at the reviewed commit. The newer numbered menu, extended status, and temporary HTML report were local working-tree changes at review time. A reviewer checking out that commit sees the original CLI. If the newer features are included in the submission, the corresponding source, updated README, and AI-use evidence should travel together.

The interview guide is a preparation aid. The HTML status report and separate one-command launchers are optional conveniences under discussion. The repository already has Gradle’s Windows and Unix wrappers. The assignment asks for runnable code and documented commands and sets a boundary against adding a frontend. The status report is a static file generated by the CLI.
