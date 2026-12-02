package edu.registration;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.Callable;
import java.util.concurrent.CyclicBarrier;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static edu.registration.CourseRegistration.DropStatus.DROPPED;
import static edu.registration.CourseRegistration.DropStatus.NOT_ENROLLED;
import static edu.registration.CourseRegistration.EnrollmentResult.*;
import static edu.registration.CourseRegistration.PrerequisiteResult.UPDATED;
import static org.junit.jupiter.api.Assertions.*;

class CourseRegistrationTest {
    private static final Map<String, Boolean> LEARNERS = Map.of(
            "ava", true, "ben", true, "chen", true, "divya", true, "eli", false);

    @Test
    void eligibleLearnerTakesAnAvailableSeat() {
        var course = new CourseRegistration(2, LEARNERS);

        assertEquals(ENROLLED, course.enroll("ava"));
        assertEquals(List.of("ava"), course.snapshot().enrolled());
        assertEquals(List.of(), course.snapshot().waitlist());
        assertEquals(1, course.snapshot().seatsAvailable());
    }

    @Test
    void fullOfferingQueuesOnceAndDuplicateRequestsPreservePosition() {
        var course = new CourseRegistration(1, LEARNERS);
        assertEquals(ENROLLED, course.enroll("ava"));
        assertEquals(WAITLISTED, course.enroll("ben"));
        assertEquals(WAITLISTED, course.enroll("chen"));

        assertEquals(ALREADY_ENROLLED, course.enroll("ava"));
        assertEquals(ALREADY_WAITLISTED, course.enroll("ben"));
        assertEquals(List.of("ava"), course.snapshot().enrolled());
        assertEquals(List.of("ben", "chen"), course.snapshot().waitlist());
        assertEquals(0, course.snapshot().seatsAvailable());
    }

    @Test
    void successiveDropsPromoteOneLearnerEachInFifoOrder() {
        var course = new CourseRegistration(1, LEARNERS);
        course.enroll("ava");
        course.enroll("chen");
        course.enroll("ben");

        assertEquals(new CourseRegistration.DropResult(DROPPED, Optional.of("chen")), course.drop("ava"));
        assertEquals(List.of("chen"), course.snapshot().enrolled());
        assertEquals(List.of("ben"), course.snapshot().waitlist());
        assertEquals(0, course.snapshot().seatsAvailable());

        assertEquals(new CourseRegistration.DropResult(DROPPED, Optional.of("ben")), course.drop("chen"));
        assertEquals(List.of("ben"), course.snapshot().enrolled());
        assertTrue(course.snapshot().waitlist().isEmpty());
    }

    @Test
    void prerequisiteFailureLeavesEnrollmentAndQueueUntouchedAtAnyCapacity() {
        var course = new CourseRegistration(1, LEARNERS);
        var empty = course.snapshot();
        assertEquals(PREREQUISITE_REQUIRED, course.enroll("eli"));
        assertEquals(empty, course.snapshot());

        course.enroll("ava");
        var full = course.snapshot();
        assertEquals(PREREQUISITE_REQUIRED, course.enroll("eli"));
        assertEquals(full, course.snapshot());
    }

    @Test
    void promotionRemovesAnIneligibleHeadAndLeavesUnexaminedLearnersInOrder() {
        var course = new CourseRegistration(1, LEARNERS);
        course.enroll("ava");
        course.enroll("ben");
        course.enroll("chen");
        course.enroll("divya");
        assertEquals(UPDATED, course.setPrerequisiteCompleted("ben", false));
        assertEquals(ALREADY_WAITLISTED, course.enroll("ben"));

        assertEquals(new CourseRegistration.DropResult(DROPPED, Optional.of("chen")), course.drop("ava"));
        assertEquals(List.of("chen"), course.snapshot().enrolled());
        assertEquals(List.of("divya"), course.snapshot().waitlist());
        assertEquals(PREREQUISITE_REQUIRED, course.enroll("ben"));

        assertEquals(UPDATED, course.setPrerequisiteCompleted("ben", true));
        assertEquals(WAITLISTED, course.enroll("ben"));
        assertEquals(List.of("divya", "ben"), course.snapshot().waitlist());
    }

    @Test
    void dropLeavesASeatWhenOnlyIneligibleLearnersRemain() {
        var course = new CourseRegistration(1, LEARNERS);
        course.enroll("ava");
        course.enroll("ben");
        course.enroll("chen");
        course.setPrerequisiteCompleted("ben", false);
        course.setPrerequisiteCompleted("chen", false);

        assertEquals(new CourseRegistration.DropResult(DROPPED, Optional.empty()), course.drop("ava"));
        assertEquals(List.of(), course.snapshot().enrolled());
        assertEquals(List.of(), course.snapshot().waitlist());
        assertEquals(1, course.snapshot().seatsAvailable());
        assertEquals(ENROLLED, course.enroll("divya"));
    }

    @Test
    void eligibilityChangesApplyToFutureRequestsAndAFormerLearnerCanEnrollAgain() {
        var course = new CourseRegistration(1, LEARNERS);
        course.enroll("ava");
        assertEquals(UPDATED, course.setPrerequisiteCompleted("ava", false));
        assertEquals(List.of("ava"), course.snapshot().enrolled());
        assertEquals(new CourseRegistration.DropResult(DROPPED, Optional.empty()), course.drop("ava"));
        assertEquals(PREREQUISITE_REQUIRED, course.enroll("ava"));
        assertEquals(UPDATED, course.setPrerequisiteCompleted("ava", true));
        assertEquals(ENROLLED, course.enroll("ava"));
    }

    @Test
    void invalidUnknownAndRepeatedDropRequestsDoNotChangeState() {
        var course = new CourseRegistration(1, LEARNERS);
        course.enroll("ava");
        course.enroll("ben");
        course.enroll("chen");
        var before = course.snapshot();

        for (String invalidId : new String[]{null, "", "  ", " ava"}) {
            assertEquals(INVALID_LEARNER_ID, course.enroll(invalidId));
            assertEquals(new CourseRegistration.DropResult(CourseRegistration.DropStatus.INVALID_LEARNER_ID,
                    Optional.empty()), course.drop(invalidId));
        }
        assertEquals(UNKNOWN_LEARNER, course.enroll("unknown"));
        assertEquals(new CourseRegistration.DropResult(CourseRegistration.DropStatus.UNKNOWN_LEARNER,
                Optional.empty()), course.drop("unknown"));
        assertEquals(new CourseRegistration.DropResult(NOT_ENROLLED, Optional.empty()), course.drop("ben"));
        assertEquals(new CourseRegistration.DropResult(NOT_ENROLLED, Optional.empty()), course.drop("divya"));
        assertEquals(before, course.snapshot());

        course.drop("ava");
        var after = course.snapshot();
        assertEquals(new CourseRegistration.DropResult(NOT_ENROLLED, Optional.empty()), course.drop("ava"));
        assertEquals(after, course.snapshot());
        assertEquals(List.of("ben"), after.enrolled());
        assertEquals(List.of("chen"), after.waitlist());
    }

    @Test
    void constructorCopiesTheRosterAndSnapshotsAreImmutableAndDetached() {
        var roster = new HashMap<>(LEARNERS);
        var course = new CourseRegistration(1, roster);
        roster.put("ava", false);
        roster.put("unknown", true);

        assertEquals(ENROLLED, course.enroll("ava"));
        assertEquals(UNKNOWN_LEARNER, course.enroll("unknown"));
        course.enroll("ben");
        var snapshot = course.snapshot();
        assertThrows(UnsupportedOperationException.class, () -> snapshot.enrolled().clear());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.waitlist().clear());

        course.drop("ava");
        assertEquals(List.of("ava"), snapshot.enrolled());
        assertEquals(List.of("ben"), snapshot.waitlist());
    }

    @Test
    void concurrentRequestsForTheLastSeatPreserveCapacityAndUniqueness() throws Exception {
        var course = new CourseRegistration(1, LEARNERS);
        var start = new CyclicBarrier(3);
        var workers = Executors.newFixedThreadPool(3);
        try {
            Callable<CourseRegistration.EnrollmentResult> enrollAva = () -> {
                start.await(5, TimeUnit.SECONDS);
                return course.enroll("ava");
            };
            var firstAva = workers.submit(enrollAva);
            var secondAva = workers.submit(enrollAva);
            var ben = workers.submit(() -> {
                start.await(5, TimeUnit.SECONDS);
                return course.enroll("ben");
            });

            var outcomes = List.of(firstAva.get(5, TimeUnit.SECONDS), secondAva.get(5, TimeUnit.SECONDS),
                    ben.get(5, TimeUnit.SECONDS));
            var snapshot = course.snapshot();
            assertEquals(1, snapshot.enrolled().size());
            assertEquals(1, snapshot.waitlist().size());
            assertEquals(0, snapshot.seatsAvailable());
            assertEquals(Set.of("ava", "ben"), Set.of(snapshot.enrolled().get(0), snapshot.waitlist().get(0)));
            var duplicate = snapshot.enrolled().contains("ava") ? ALREADY_ENROLLED : ALREADY_WAITLISTED;
            assertEquals(Set.of(ENROLLED, WAITLISTED, duplicate), Set.copyOf(outcomes));
        } finally {
            workers.shutdownNow();
        }
    }
}
