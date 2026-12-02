# Design specification

The [flow diagrams](FLOW.md) trace the API decisions and the full CLI demo.

## Boundary and API

Each `CourseRegistration` instance owns one offering with a fixed positive capacity and a fixed roster. An operator can update whether a roster member has completed the single required prerequisite. The CLI seeds a two-seat example and translates commands into service calls.

| Method | Outcome |
| --- | --- |
| `enroll(learnerId)` | Enrolls an eligible learner if a seat remains, or appends them to the waitlist when full. Returns a specific result for existing membership, missing prerequisites, malformed IDs, and unknown learners. |
| `drop(learnerId)` | Removes an enrolled learner and returns the drop status plus the promoted learner, if one was found. Requests for learners without a seat return `NOT_ENROLLED`. |
| `setPrerequisiteCompleted(learnerId, completed)` | Changes the stored eligibility of a known learner for future enrollment and promotion decisions. |
| `snapshot()` | Copies enrollment and waitlist state into read-only lists and derives available seats from the enrollment count. |

IDs are case-sensitive. Null, blank, and surrounding-whitespace IDs are invalid at the service boundary. A learner may hold one seat at a time and may request enrollment again after a successful drop. Duplicate enrollments preserve the learner's position and report existing membership even if eligibility has since changed. `drop` applies to a seat holder, so a waitlisted learner stays in the queue when they issue a drop request.

## Promotion and invariants

On a successful drop, inspect the queue from the head. Remove each inspected entry and promote the first eligible learner. If everyone inspected is ineligible, leave the seat open. This policy removes an ineligible learner when their entry is reached during promotion. After restoring eligibility, the learner must make a new request, which goes to the tail if full. A prerequisite update leaves existing enrollments and queue entries in place until the next applicable operation.

- Enrollment count stays between zero and capacity. Available seats are derived as `capacity - enrolled.size()`.
- Each learner appears at most once across both collections. Duplicate requests and rejected drops leave both unchanged.
- FIFO follows successful queue insertion order. Only a successful enrollment drop can trigger promotion, and it promotes at most one learner. Unexamined entries retain their relative order.
- A nonempty waitlist implies a full offering. Joining the queue requires full enrollment. A successful drop fills its opening from the queue or exhausts the queue.

## Storage and concurrency

Enrollment and waitlist membership are `LinkedHashSet`s. The waitlist uses insertion order and expected constant-time membership checks. The roster map stores current prerequisite status. A normal enrollment takes expected constant time for a given ID. A drop takes time proportional to the number of entries it examines. A snapshot takes time proportional to current enrollment plus queue length.

The service synchronizes all public state operations on the instance. A drop, eligibility recheck, and promotion run under the same lock, so a concurrent enrollment cannot claim the opening before promotion. A prerequisite update ordered before a drop affects promotion immediately. A snapshot cannot see a half-completed transition.

## Limitations

- State lasts for the process lifetime. A second service instance has separate capacity and queue state. Sharing an offering across processes would require persistent state and a single transactional update for the drop and promotion.
- Simultaneous callers are ordered by entry into the synchronized operation. FIFO concerns learners already admitted to the waitlist, and wall-clock request arrival is outside the service contract.
- Corrections to prerequisite status affect future decisions. The service has no waitlist withdrawal operation or historical request IDs. A late repeat of a drop after the learner has enrolled again acts on their current seat.
