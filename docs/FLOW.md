# Course registration flow

The CLI starts with two seats and a fixed roster. It parses one command per line, calls the service, prints the result, and waits for the next command. Blank lines are ignored. An unknown command or wrong argument count produces a message. `quit` or end of input ends the session. The [feature list](../README.md#implemented-features) describes the other CLI commands.

## Enrollment decision flow

```mermaid
flowchart TD
    Entry([enroll ID]) --> Valid{Valid learner ID?}
    Valid -->|No| Invalid[Return INVALID_LEARNER_ID]
    Valid -->|Yes| Known{Learner on roster?}
    Known -->|No| Unknown[Return UNKNOWN_LEARNER]
    Known -->|Yes| Enrolled{Already enrolled?}
    Enrolled -->|Yes| AlreadyEnrolled[Return ALREADY_ENROLLED]
    Enrolled -->|No| Waiting{Already waitlisted?}
    Waiting -->|Yes| AlreadyWaiting[Return ALREADY_WAITLISTED]
    Waiting -->|No| Eligible{Prerequisite complete?}
    Eligible -->|No| Required[Return PREREQUISITE_REQUIRED]
    Eligible -->|Yes| Seat{Seat available?}
    Seat -->|Yes| Assign[Add to enrollment]
    Assign --> EnrolledResult[Return ENROLLED]
    Seat -->|No| Queue[Append to waitlist]
    Queue --> WaitlistedResult[Return WAITLISTED]
```

## Drop and promotion decision flow

The drop and its promotion scan run under the same service lock. A concurrent caller sees the result after both steps finish.

```mermaid
flowchart TD
    Entry([drop ID]) --> Valid{Valid learner ID?}
    Valid -->|No| Invalid[Return INVALID_LEARNER_ID]
    Valid -->|Yes| Known{Learner on roster?}
    Known -->|No| Unknown[Return UNKNOWN_LEARNER]
    Known -->|Yes| Enrolled{Currently enrolled?}
    Enrolled -->|No| Missing[Return NOT_ENROLLED]
    Enrolled -->|Yes| Free[Remove learner and free one seat]
    Free --> Queue{Waitlist has entries?}
    Queue -->|No| Available[Return DROPPED with seat open]
    Queue -->|Yes| Dequeue[Remove the head entry]
    Dequeue --> Eligible{Prerequisite complete now?}
    Eligible -->|No| Queue
    Eligible -->|Yes| Promote[Add head learner to enrollment]
    Promote --> Dropped[Return DROPPED with promoted learner]
```

## Complete example sequence

This follows the README demo. The service returns a snapshot with Ben and Divya enrolled, an empty queue, and zero seats available.

```mermaid
sequenceDiagram
    actor Operator
    participant CLI as Java CLI
    participant Service as CourseRegistration

    Operator->>CLI: Start the CLI
    CLI->>Service: Create offering with two seats and seeded roster
    CLI-->>Operator: Display commands
    Operator->>CLI: enroll eli
    CLI->>Service: enroll(eli)
    Service-->>CLI: PREREQUISITE_REQUIRED
    CLI-->>Operator: Print rejection
    loop Ava, then Ben
        Operator->>CLI: enroll ID
        CLI->>Service: enroll(ID)
        Service-->>CLI: ENROLLED
        CLI-->>Operator: Print ENROLLED
    end
    loop Chen, then Divya
        Operator->>CLI: enroll ID
        CLI->>Service: enroll(ID)
        Service-->>CLI: WAITLISTED
        CLI-->>Operator: Print WAITLISTED
    end
    Operator->>CLI: enroll chen again
    CLI->>Service: enroll(chen)
    Service-->>CLI: ALREADY_WAITLISTED
    CLI-->>Operator: Print duplicate result
    Operator->>CLI: prerequisite chen false
    CLI->>Service: setPrerequisiteCompleted(chen, false)
    Service-->>CLI: UPDATED
    CLI-->>Operator: Print UPDATED
    Operator->>CLI: drop ava
    CLI->>Service: drop(ava)
    Note over Service: One lock covers the drop and promotion
    Service->>Service: Remove Ava from enrollment
    Service->>Service: Remove ineligible Chen from the queue
    Service->>Service: Move eligible Divya from queue to enrollment
    Service-->>CLI: DROPPED with Divya promoted
    CLI-->>Operator: Print DROPPED and Promoted divya
    Operator->>CLI: drop ava again
    CLI->>Service: drop(ava)
    Service-->>CLI: NOT_ENROLLED
    CLI-->>Operator: Print repeated-drop result
    Operator->>CLI: status
    CLI->>Service: snapshot()
    Service-->>CLI: Enrollment, ordered waitlist, and capacity
    CLI-->>Operator: Print final status
    Operator->>CLI: quit
    CLI-->>Operator: Exit
```
