package edu.registration;

import java.awt.Desktop;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

final class SessionReport implements AutoCloseable {
    private static final Logger LOG = Logger.getLogger(SessionReport.class.getName());
    private Path file;

    void show(CourseRegistration.Status status, PrintStream output) throws IOException {
        if (file == null) {
            file = Files.createTempFile("course-waitlist-", ".html");
            file.toFile().deleteOnExit();
        }

        var snapshot = status.snapshot();
        var membership = new HashMap<String, String>();
        snapshot.enrolled().forEach(id -> membership.put(id, "Enrolled"));
        int position = 1;
        for (String id : snapshot.waitlist()) {
            membership.put(id, "Waitlisted #" + position++);
        }
        var html = new StringBuilder("""
                <!doctype html>
                <html lang="en"><meta charset="utf-8"><title>Course waitlist</title>
                <style>body{font:1rem system-ui;margin:2rem}table{border-collapse:collapse}
                th,td{border:1px solid #888;padding:.4rem .7rem;text-align:left}</style>
                <h1>Course waitlist</h1>
                """);
        html.append("<p>Seats available: ").append(snapshot.seatsAvailable()).append(" / ")
                .append(snapshot.capacity()).append("</p>\n")
                .append("<table><thead><tr><th>Learner</th><th>Registration</th>")
                .append("<th>Prerequisite completed</th></tr></thead><tbody>\n");
        status.prerequisites().forEach((id, completed) -> html.append("<tr><td>")
                .append(id.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;"))
                .append("</td><td>").append(membership.getOrDefault(id, "Unregistered"))
                .append("</td><td>").append(completed ? "Yes" : "No").append("</td></tr>\n"));
        Files.writeString(file, html.append("</tbody></table></html>\n"));
        LOG.info("action=report result=WRITTEN");
        output.println("HTML report: " + file);
        try {
            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(file.toUri());
                return;
            }
        } catch (IOException | UnsupportedOperationException | SecurityException e) {
            LOG.log(Level.WARNING, "action=report result=BROWSER_LAUNCH_FAILED", e);
        }
        output.println("Open the file above in a browser while the CLI is running.");
    }

    @Override
    public void close() throws IOException {
        if (file != null) {
            Files.deleteIfExists(file);
        }
    }
}
