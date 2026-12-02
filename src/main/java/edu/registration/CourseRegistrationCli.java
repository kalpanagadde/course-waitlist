package edu.registration;

import java.io.IOException;
import java.io.PrintStream;
import java.util.Map;
import java.util.Scanner;
import java.util.logging.Level;
import java.util.logging.Logger;

public final class CourseRegistrationCli {
    private static final Logger LOG = Logger.getLogger(CourseRegistrationCli.class.getName());

    private CourseRegistrationCli() {}

    public static void main(String[] args) {
        var registration = new CourseRegistration(2, Map.of(
                "ava", true, "ben", true, "chen", true, "divya", true, "eli", false));
        try (var input = new Scanner(System.in)) {
            LOG.info("action=session result=STARTED");
            run(input, System.out, registration);
        } finally {
            LOG.info("action=session result=ENDED");
        }
    }

    static void run(Scanner input, PrintStream output, CourseRegistration registration) {
        output.println("Course waitlist demo with 2 seats. Learners are ava, ben, chen, divya, and eli.");
        output.println("""
                Choose a number or type a command:
                1. Enroll learner         enroll ID
                2. Drop learner           drop ID
                3. Update prerequisite    prerequisite ID true|false
                4. Show status            status
                5. View HTML report       report
                6. Quit                   quit""");
        try (var report = new SessionReport()) {
            while (input.hasNextLine()) {
                String line = input.nextLine().strip();
                if (line.isEmpty()) {
                    continue;
                }
                String[] command = line.split("\\s+");
                if (command.length == 1 && line.matches("[1-3]")) {
                    output.println("Learner ID?");
                    if (!input.hasNextLine()) return;
                    String id = input.nextLine().strip();
                    if (line.equals("3")) {
                        output.println("Prerequisite completed (true/false)?");
                        if (!input.hasNextLine()) return;
                        command = new String[]{line, id, input.nextLine().strip()};
                    } else {
                        command = new String[]{line, id};
                    }
                }
                switch (command[0]) {
                    case "1", "enroll" -> {
                        if (command.length != 2) {
                            output.println("Usage: enroll ID");
                            break;
                        }
                        output.println(registration.enroll(command[1]));
                    }
                    case "2", "drop" -> {
                        if (command.length != 2) {
                            output.println("Usage: drop ID");
                            break;
                        }
                        var result = registration.drop(command[1]);
                        output.println(result.status());
                        result.promotedLearner().ifPresent(id -> output.println("Promoted " + id));
                    }
                    case "3", "prerequisite" -> {
                        if (command.length != 3 || !(command[2].equals("true") || command[2].equals("false"))) {
                            output.println("Usage: prerequisite ID true|false");
                            break;
                        }
                        output.println(registration.setPrerequisiteCompleted(command[1], Boolean.parseBoolean(command[2])));
                    }
                    case "4", "status" -> {
                        if (command.length != 1) {
                            output.println("Usage: status");
                            break;
                        }
                        var status = registration.status();
                        var snapshot = status.snapshot();
                        output.println("Seats available: " + snapshot.seatsAvailable() + " / " + snapshot.capacity());
                        output.println("Enrolled: " + snapshot.enrolled());
                        output.println("Waitlist: " + snapshot.waitlist());
                        output.println("Prerequisite completed:");
                        status.prerequisites().forEach((id, completed) ->
                                output.println("  " + id + ": " + (completed ? "Yes" : "No")));
                    }
                    case "5", "report" -> {
                        if (command.length != 1) {
                            output.println("Usage: report");
                            break;
                        }
                        try {
                            report.show(registration.status(), output);
                        } catch (IOException e) {
                            LOG.log(Level.WARNING, "action=report result=WRITE_FAILED", e);
                            output.println("Could not write report: " + e.getMessage());
                        }
                    }
                    case "6", "quit" -> {
                        if (command.length == 1) return;
                        output.println("Usage: quit");
                    }
                    default -> output.println("Unknown command: " + command[0]);
                }
            }
        } catch (IOException e) {
            LOG.log(Level.WARNING, "action=report result=CLEANUP_FAILED", e);
            output.println("Could not remove the session report: " + e.getMessage());
        }
    }
}
