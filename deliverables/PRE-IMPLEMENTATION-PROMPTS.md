# Pre-implementation prompts and replies

## 1. Problem statement and design

**Your prompt**

```text
Hi I need to build course wait list cli application. I will share the objective and problem statement.
we start with understanding problem, design, implemenatation plan review, then I approve you will implemnte , then I will review and test , then we work on deliverables&#x20;
Objective\
Complete one bounded course-registration feature with AI used as an engineering assistant. Demonstrate cleartask decomposition, thoughtful review of AI output, and independent verifi cation. This exercise is about areliable service slice, not a complete registration platform.\
Problem Statement\
Implement enrollment, dropping, and FIFO waitlist promotion for one course off ering in the provided starterproject. A learner may enroll only once. When the course is full, eligible learners join the waitlist. If a seatopens, promote the earliest eligible learner. Use the starter's data model; if none is provided, a small service orcommand-line prototype with an in-memory store is suffi cient.\
State the prerequisite and waitlist assumptions. In particular, defi ne whether an ineligible learner is skipped orremains waiting, and apply that policy consistently.
```

**Assistant reply**

The feature has one central rule: **when an enrolled learner drops, the seat goes to the earliest learner on the waitlist who currently meets the prerequisite.** An enrollment request must also preserve two guarantees. The course stays within capacity, and a learner can never hold two places, whether enrolled or waiting.

The local workspace is empty. I couldn’t verify the starter model remotely, so the design below is provisional. I’ll use the starter’s model if you provide it. No files have been changed.

### Proposed behavior

| Situation | Proposed result |
|---|---|
| An eligible learner requests enrollment | Enroll them if a seat is open. If the course is full, add them to the back of the waitlist. |
| An ineligible learner requests enrollment | Report the missing prerequisite. Leave the roster and waitlist unchanged. |
| An enrolled or waitlisted learner requests enrollment again | Report their existing status. A repeated request preserves their original queue position. |
| An enrolled learner drops | Release the seat and process the waitlist immediately, starting at the front. |
| A waitlisted learner drops | Remove them from the queue. Everyone else keeps their relative order. |
| A learner in neither group drops | Report that they have no registration to drop. |

**Prerequisite assumption.** Use the starter’s eligibility rule. For an in-memory prototype, one prerequisite is enough, with a record of which learner IDs have completed it. A learner without a completion record is ineligible. Check eligibility both when the learner requests enrollment and when a seat opens.

**Waitlist assumption for your review.** If a learner has become ineligible by promotion time, remove them from the queue and continue until someone qualifies or the queue is empty. Report anyone removed. They may reapply at the back once eligible. For example, with A enrolled and B then C waiting, if B loses eligibility before A drops, C gets the seat and B leaves the queue. If neither qualifies, the seat stays open.

### Design and implementation plan

1. **Put the rules in one registration service.** It owns the course capacity, the enrolled learner IDs, and the ordered waitlist. Dropping an enrolled learner and promoting their replacement happen in one service operation.
2. **Keep the CLI small.** `enroll <id>`, `drop <id>`, and `status` are enough for the registration workflow. `status` shows available seats, the roster, and the waitlist in promotion order. If there’s no starter, I propose a single interactive session that keeps state in memory between commands.
3. **Verify the rules with observable outcomes.** For a one-seat course, enroll A, queue B and C, repeat B’s request, then drop A. The expected result is **B enrolled, C still first in line, zero seats available**. Separate cases will cover changed eligibility, waitlist cancellation, an empty queue, and a drop by an unknown learner.

The main decision for approval is whether **removing a newly ineligible learner at promotion time** matches your intended policy. Once you approve the plan, I’ll implement it. You’ll then have the CLI and test cases for your own review and testing before we work on deliverables.

## 2. Learner names and prerequisite status

**Your prompt**

```text
instead of A , B using lets use some real names to make it natuaral and real.
also lets print prerequisite when showing status so that user knows why not promoted when seat is available.
```

**Assistant reply**

Let’s use **Maya Patel**, **Arjun Rao**, and **Sara Khan** in the CLI examples and test scenarios.

I’ll update the design so `status` always shows the course prerequisite. If a seat stays open because nobody on the waitlist qualifies, it will also show why. For example, suppose Maya drops *Data Structures* and Arjun, the only learner waiting, no longer meets the prerequisite. The proposed output is:

```text
Course: Data Structures
Prerequisite: Introduction to Programming
Seats available: 1 of 1
Enrolled: None
Waitlist: Empty

Last promotion check: Arjun Rao was removed from the waitlist because
he has not completed Introduction to Programming. The seat remains open.
```

If Sara had been waiting behind Arjun and met the prerequisite, she would get Maya’s seat in the same operation. If nobody was waiting when Maya dropped, the message would simply say `No learners were waiting.`

These changes are part of the proposed plan. I’ll wait for your approval before implementing it.

## 3. Acceptance criteria and scope review

**Your prompt**

```text
lets review below as well
Acceptance Criteria\
1.\
Enrollment succeeds when capacity remains and the learner satisfi es the stated prerequisite rule.\
2.\
When full, an eligible learner joins the waitlist once; duplicate enrollment requests do not create duplicaterecords.\
3.\
Dropping an enrolled learner opens a seat and promotes the earliest eligible waitlisted learner according tothe documented eligibility policy.\
4.\
An ineligible learner is not enrolled or promoted. The documented policy for skipping or retaining thatlearner is applied consistently.\
5.\
Invalid requests and duplicate drops return clear results without corrupting enrollment, capacity, or waitliststate.\
6.\
Tests cover available capacity, full capacity, duplicate requests, FIFO promotion, prerequisite failure, andinvalid or repeated drops. If the starter uses concurrent requests, preserve its transaction or locking patternand add a focused concurrency test where practical.\
7.\
Use AI for at least one engineering activity. Record the prompts used, relevant AI response or summary,whether each suggestion was accepted, edited, or rejected, and how the resulting work was verifi ed.\
Scope Boundaries\
Implement only one off ering's enrollment, drop, and waitlist-promotion slice; do not build the fullregistration product.\
Do not add a frontend, course catalog, payments, identity integrations, multi-term registration,deployment, or a new database unless the starter project requires it.\
Do not implement separate greenfi eld, brownfi eld, and ambiguous scenarios. Work in the supplied starter;otherwise use the minimal service or CLI fallback described above.\
State the prerequisite and waitlist assumptions; do not build a confi gurable policy engine.
```

**Assistant reply**

The design covers the seven acceptance criteria. I’d make two details explicit before implementation: **a repeated drop must never trigger another promotion**, and **`status` should distinguish an empty waitlist from one that was exhausted because nobody met the prerequisite**.

| Criterion | Planned behavior and verification |
|---|---|
| 1. Available capacity | With one open seat, Maya Patel enrolls after completing *Introduction to Programming*. Verify that Maya appears once on the roster and the available seat count falls to zero. |
| 2. Full capacity and duplicates | With Maya enrolled, Arjun Rao and then Sara Khan request enrollment. Verify the queue is `[Arjun Rao, Sara Khan]`. Repeat both Maya’s and Arjun’s requests. The roster, seat count, and queue order must stay the same. |
| 3. FIFO promotion | Drop Maya while Arjun and Sara are both eligible. Verify Arjun gets the seat immediately and Sara stays first on the waitlist. |
| 4. Prerequisite failure | Check eligibility on request and again at promotion. An initially ineligible learner cannot enroll or join the queue. If Arjun becomes ineligible while waiting, remove him and continue to Sara. Also test the case where nobody qualifies and the seat stays open. |
| 5. Invalid requests and repeated drops | A blank learner ID gets a clear input error. Dropping someone who is neither enrolled nor waiting reports that they have no registration. Drop Maya twice and verify the second drop leaves Arjun enrolled and Sara waiting. |
| 6. Test coverage and concurrency | Automate the cases above. If the starter handles concurrent requests, preserve its locking or transaction pattern and, where practical, test two eligible learners requesting the final seat. Exactly one should enroll and the other should be waitlisted. |
| 7. AI use and independent verification | Use this design review as the first AI-assisted activity. Preserve the actual prompts and summarize the suggestions, including your edits to use real names and show the prerequisite in `status`. Record your acceptance, edits, or rejection of each suggestion, then add the automated results and your own CLI observations after testing. |

For `status`, the prerequisite is always visible. When a seat remains open after a drop, the explanation should reflect what happened. `No learners were waiting when Maya Patel dropped.` and `Arjun Rao was removed from the waitlist because he has not completed Introduction to Programming.` explain two different outcomes. Labeling this **Last promotion check** keeps that history distinct from the current seat count.

The implementation stays within one course offering and uses the starter’s model and concurrency pattern if supplied. The fallback is a single-session, in-memory CLI with one fixed prerequisite rule. **The plan is ready for your approval.** No implementation or testing has been performed.

## 4. Sequence diagram

**Your prompt**

```text
go ahead and show me the sequence diagram of the plan we are going to implement.do not write code yet
```

**Assistant reply**

```mermaid
sequenceDiagram
    actor User as CLI user
    participant CLI
    participant Service as Registration service
    participant Course as Course state

    alt User requests enrollment
        User->>CLI: Enroll Arjun Rao
        CLI->>Service: Request enrollment for Arjun
        Service->>Course: Read membership, prerequisite completion, and seats
        alt Arjun is already enrolled or waiting
            Service-->>CLI: Return existing status and preserve queue position
        else Arjun has not completed the prerequisite
            Service-->>CLI: Name the missing prerequisite
        else A seat is available
            Service->>Course: Add Arjun to the roster
            Service-->>CLI: Confirm enrollment
        else The course is full
            Service->>Course: Add Arjun to the back of the waitlist
            Service-->>CLI: Confirm waitlist position
        end
        CLI-->>User: Show enrollment result

    else User requests a drop
        User->>CLI: Drop Maya Patel
        CLI->>Service: Request drop for Maya
        Service->>Course: Look up Maya on the roster and waitlist
        alt Maya is enrolled
            Service->>Course: Remove Maya from the roster
            loop While the seat is open and the queue has learners
                Service->>Course: Read the first learner and recheck the prerequisite
                alt Learner is eligible
                    Service->>Course: Move learner from waitlist to roster
                else Learner is ineligible
                    Service->>Course: Remove learner from waitlist and record why
                end
            end
            Service->>Course: Save the promotion outcome for status
            Service-->>CLI: Confirm drop and report promotion outcome
        else Maya is waitlisted
            Service->>Course: Remove Maya from the waitlist, preserving order
            Service-->>CLI: Confirm waitlist removal
        else Maya has no registration
            Service-->>CLI: Report that Maya has no registration to drop
        end
        CLI-->>User: Show drop result

    else User requests status
        User->>CLI: Show status
        CLI->>Service: Request course status
        Service->>Course: Read prerequisite, seats, roster, queue, and last promotion check
        Service-->>CLI: Return current state and last promotion check
        CLI-->>User: Display prerequisite, available seats, roster, ordered waitlist, and outcome
    end
```

For example, suppose Maya holds the only seat, Arjun is first in line, and Sara Khan is second. When Maya drops, the service checks Arjun first. If he still meets the prerequisite, he gets the seat and Sara stays first in line. If Arjun no longer qualifies, the service removes him, records the reason, and checks Sara **during the same drop**. Repeating Maya’s drop reports that she has no registration and leaves the roster and queue unchanged.

`status` always displays the prerequisite, such as *Introduction to Programming*. If the seat stays open, **Last promotion check** explains whether the queue was empty when Maya dropped or which learners were removed for missing the prerequisite. A blank learner ID returns an input error before any course state changes.

No code or files were changed.
