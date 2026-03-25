package com.studyplanner.model;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Represents a study task with subject, deadline, duration, and completion status.
 * Base class in the task hierarchy.
 */
public class Task implements Serializable {

    private static final long serialVersionUID = 1L;
    public static final DateTimeFormatter FORMATTER = DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm");

    protected String id;
    protected String subject;
    protected LocalDateTime deadline;
    protected int durationMinutes;
    protected boolean completed;
    protected String notes;

    public Task(String id, String subject, LocalDateTime deadline, int durationMinutes, String notes) {
        this.id = id;
        this.subject = subject;
        this.deadline = deadline;
        this.durationMinutes = durationMinutes;
        this.completed = false;
        this.notes = notes;
    }

    // --- Getters ---
    public String getId() { return id; }
    public String getSubject() { return subject; }
    public LocalDateTime getDeadline() { return deadline; }
    public int getDurationMinutes() { return durationMinutes; }
    public boolean isCompleted() { return completed; }
    public String getNotes() { return notes; }

    // --- Setters ---
    public void setCompleted(boolean completed) { this.completed = completed; }
    public void setNotes(String notes) { this.notes = notes; }

    public boolean isMissed() {
        return !completed && LocalDateTime.now().isAfter(deadline);
    }

    public String getType() {
        return "Study";
    }

    @Override
    public String toString() {
        String status = completed ? "✓ Done" : (isMissed() ? "✗ Missed" : "⏳ Pending");
        return String.format("[%s] %s | %s | %d min | Due: %s | %s",
                id, getType(), subject, durationMinutes,
                deadline.format(FORMATTER), status);
    }

    // --- File serialization helpers ---
    public String toFileString() {
        return String.join("|",
                id, getType(), subject,
                deadline.format(FORMATTER),
                String.valueOf(durationMinutes),
                String.valueOf(completed),
                notes.replace("|", ";"));
    }
}
