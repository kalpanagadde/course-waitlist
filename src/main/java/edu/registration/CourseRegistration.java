package edu.registration;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/** In-memory registration state for one course offering. */
public final class CourseRegistration {
    private static final Logger LOG = Logger.getLogger(CourseRegistration.class.getName());

    public enum EnrollmentResult {
        ENROLLED, WAITLISTED, ALREADY_ENROLLED, ALREADY_WAITLISTED,
        PREREQUISITE_REQUIRED, INVALID_LEARNER_ID, UNKNOWN_LEARNER
    }

    public enum DropStatus {
        DROPPED, NOT_ENROLLED, INVALID_LEARNER_ID, UNKNOWN_LEARNER
    }

    public enum PrerequisiteResult {
        UPDATED, INVALID_LEARNER_ID, UNKNOWN_LEARNER
    }

    public record DropResult(DropStatus status, Optional<String> promotedLearner) {}

    public record Snapshot(int capacity, List<String> enrolled, List<String> waitlist) {
        public int seatsAvailable() {
            return capacity - enrolled.size();
        }
    }

    public record Status(Snapshot snapshot, Map<String, Boolean> prerequisites) {}

    public synchronized Status status() {
        return new Status(snapshot(), Collections.unmodifiableMap(new TreeMap<>(prerequisiteCompleted)));
    }

    private final int capacity;
    private final Map<String, Boolean> prerequisiteCompleted;
    private final Set<String> enrolled = new LinkedHashSet<>();
    private final Set<String> waitlist = new LinkedHashSet<>();

    public CourseRegistration(int capacity, Map<String, Boolean> prerequisiteCompleted) {
        if (capacity < 1) {
            throw new IllegalArgumentException("Capacity must be positive");
        }
        this.capacity = capacity;
        this.prerequisiteCompleted = new HashMap<>(Objects.requireNonNull(prerequisiteCompleted));
        this.prerequisiteCompleted.forEach((learnerId, completed) -> {
            if (invalidId(learnerId) || completed == null) {
                throw new IllegalArgumentException("Each known learner needs a valid ID and prerequisite status");
            }
        });
    }

    public synchronized EnrollmentResult enroll(String learnerId) {
        EnrollmentResult result = enrollLearner(learnerId);
        LOG.log(Level.INFO, "action=enroll learner={0} result={1} seatsAvailable={2} waitlistSize={3}",
                new Object[]{logId(learnerId), result, capacity - enrolled.size(), waitlist.size()});
        return result;
    }

    private EnrollmentResult enrollLearner(String learnerId) {
        if (invalidId(learnerId)) {
            return EnrollmentResult.INVALID_LEARNER_ID;
        }
        Boolean completed = prerequisiteCompleted.get(learnerId);
        if (completed == null) {
            return EnrollmentResult.UNKNOWN_LEARNER;
        }
        if (enrolled.contains(learnerId)) {
            return EnrollmentResult.ALREADY_ENROLLED;
        }
        if (waitlist.contains(learnerId)) {
            return EnrollmentResult.ALREADY_WAITLISTED;
        }
        if (!completed) {
            return EnrollmentResult.PREREQUISITE_REQUIRED;
        }
        if (enrolled.size() < capacity) {
            enrolled.add(learnerId);
            return EnrollmentResult.ENROLLED;
        }
        waitlist.add(learnerId);
        return EnrollmentResult.WAITLISTED;
    }

    public synchronized DropResult drop(String learnerId) {
        DropResult result = dropLearner(learnerId);
        LOG.log(Level.INFO, "action=drop learner={0} result={1} promoted={2} seatsAvailable={3} waitlistSize={4}",
                new Object[]{logId(learnerId), result.status(), result.promotedLearner().map(this::logId).orElse("-"),
                        capacity - enrolled.size(), waitlist.size()});
        return result;
    }

    private DropResult dropLearner(String learnerId) {
        if (invalidId(learnerId)) {
            return new DropResult(DropStatus.INVALID_LEARNER_ID, Optional.empty());
        }
        if (!prerequisiteCompleted.containsKey(learnerId)) {
            return new DropResult(DropStatus.UNKNOWN_LEARNER, Optional.empty());
        }
        if (!enrolled.remove(learnerId)) {
            return new DropResult(DropStatus.NOT_ENROLLED, Optional.empty());
        }

        // Walk in insertion order and remove each examined learner exactly once.
        var waiting = waitlist.iterator();
        while (waiting.hasNext()) {
            String nextLearner = waiting.next();
            waiting.remove();
            if (prerequisiteCompleted.get(nextLearner)) {
                enrolled.add(nextLearner);
                return new DropResult(DropStatus.DROPPED, Optional.of(nextLearner));
            }
            LOG.log(Level.INFO, "action=promotion learner={0} result=REMOVED_INELIGIBLE", logId(nextLearner));
        }
        return new DropResult(DropStatus.DROPPED, Optional.empty());
    }

    public synchronized PrerequisiteResult setPrerequisiteCompleted(String learnerId, boolean completed) {
        PrerequisiteResult result = updatePrerequisite(learnerId, completed);
        LOG.log(Level.INFO, "action=prerequisite learner={0} requestedCompleted={1} result={2}",
                new Object[]{logId(learnerId), completed, result});
        return result;
    }

    private PrerequisiteResult updatePrerequisite(String learnerId, boolean completed) {
        if (invalidId(learnerId)) {
            return PrerequisiteResult.INVALID_LEARNER_ID;
        }
        if (!prerequisiteCompleted.containsKey(learnerId)) {
            return PrerequisiteResult.UNKNOWN_LEARNER;
        }
        prerequisiteCompleted.put(learnerId, completed);
        return PrerequisiteResult.UPDATED;
    }

    public synchronized Snapshot snapshot() {
        return new Snapshot(capacity, List.copyOf(enrolled), List.copyOf(waitlist));
    }

    private String logId(String learnerId) {
        if (!prerequisiteCompleted.containsKey(learnerId)) {
            return "<unrecognized>";
        }
        return learnerId.replace('\r', '_').replace('\n', '_');
    }

    private static boolean invalidId(String learnerId) {
        return learnerId == null || learnerId.isBlank() || !learnerId.equals(learnerId.strip());
    }
}
