# Course Waitlist

A Java service and command-line demo for enrolling, dropping, and promoting learners for one course offering. It uses an in-memory store with a fixed learner roster.

## Build and run

Use JDK 17. The included wrapper selects Gradle 8.13. On a fresh machine it downloads Gradle and the JUnit test dependencies. Run these commands from the project root.

```powershell
.\gradlew.bat clean build
java -jar build/libs/course-waitlist-1.0.0.jar
```

Use `.\gradlew.bat test` to run just the tests or `.\gradlew.bat --console=plain run` to start the CLI through Gradle. On macOS or Linux, use `./gradlew` in place of `.\gradlew.bat`. The HTML test report is `build/reports/tests/test/index.html`.

Choose 1 to enroll, 2 to drop, 3 to change a prerequisite, 4 for status, 5 for the HTML report, or 6 to quit. Actions 1–3 prompt for input. You can also type commands directly. Status includes every learner's current prerequisite. The report opens a local table in your browser and prints the file path. Choose 5 again to update it. The CLI removes its temporary report when you quit or input ends.

Try this sequence in the CLI. The demo has two seats, and Eli starts without the prerequisite.

```text
enroll eli
enroll ava
enroll ben
enroll chen
enroll divya
enroll chen
prerequisite chen false
drop ava
drop ava
status
quit
```

Eli receives `PREREQUISITE_REQUIRED`. Chen's second request returns `ALREADY_WAITLISTED`. When Ava drops, Chen is removed from the queue and Divya is promoted. The second drop returns `NOT_ENROLLED`. The final snapshot shows `[ben, divya]` enrolled, an empty waitlist, and `0 / 2` seats available.

## Logging

The application uses Java's built-in logging. By default, timestamped INFO records appear on standard error in the IntelliJ Run console or terminal. Registration records identify the action and result. Drops also report the promoted learner, available seats, and queue size. An ineligible learner removed during promotion gets a separate record. Report I/O and browser-launch failures use WARNING and include the exception.

To save the logs while keeping the interactive prompts in the terminal, run this PowerShell command from the project root after building:

```powershell
java -jar build/libs/course-waitlist-1.0.0.jar 2> build/session.log
```

## Implemented features

| Feature | What it does |
| --- | --- |
| Enrollment (`enroll ID`) | Checks the learner ID, prior membership, and prerequisite. An eligible learner takes an open seat. |
| FIFO waitlist (`enroll ID` when full) | Adds an eligible learner at the end of the queue. Repeat requests report existing membership and preserve queue position. |
| Drop and automatic promotion (`drop ID`) | Frees the learner's seat and scans the queue in order. It removes ineligible entries as it encounters them and promotes the first eligible learner. The seat stays open when the queue is exhausted. |
| Prerequisite update (`prerequisite ID true\|false`) | Changes the eligibility flag for a roster member. It affects future admission and promotion decisions. |
| Status (`status`) | Shows a consistent snapshot of the seat count, enrolled learners, and ordered waitlist. |
| Invalid-input handling | Reports malformed commands, unknown IDs, and drops without an active enrollment. Rejected requests leave the registration state intact. |
| In-process concurrency | An instance lock protects the capacity check, membership changes, and drop-and-promotion operation across concurrent calls. |

## Outside the current scope

- Web UI, REST API, login, and identity integrations.
- Persistent storage, restart recovery, cross-process coordination, and deployment.
- Course catalog, multiple offerings or terms, roster management, and payments.
- Waitlist withdrawal, notifications, and a configurable prerequisite rules engine.

## Review materials

- [Registration flows and CLI sequence](docs/FLOW.md) shows the enrollment and drop decision paths and a complete example session.
- [Design specification](docs/DESIGN.md) covers the API, invariants, policy, and limitations.
- [AI assistance and verification](docs/AI-USE.md) documents AI contributions, engineering decisions, and checks.
