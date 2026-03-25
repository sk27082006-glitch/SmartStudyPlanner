package com.studyplanner.model;

import java.time.LocalDateTime;

/**
 * Represents a health reminder (water, meal, sleep, break).
 * Extends Task to demonstrate inheritance and polymorphism.
 */
public class Reminder extends Task {

    private static final long serialVersionUID = 2L;

    public enum ReminderType {
        WATER("💧 Water"),
        MEAL("🍽 Meal"),
        SLEEP("😴 Sleep"),
        BREAK("☕ Break");

        private final String label;
        ReminderType(String label) { this.label = label; }
        public String getLabel() { return label; }
    }

    private ReminderType reminderType;

    public Reminder(String id, ReminderType reminderType, LocalDateTime time, String notes) {
        super(id, reminderType.getLabel(), time, 0, notes);
        this.reminderType = reminderType;
    }

    public ReminderType getReminderType() { return reminderType; }

    @Override
    public String getType() {
        return "Reminder";
    }

    @Override
    public String toString() {
        String status = completed ? "✓ Done" : (isMissed() ? "✗ Missed" : "⏳ Pending");
        return String.format("[%s] %s | Due: %s | %s | %s",
                id, subject, deadline.format(FORMATTER), notes, status);
    }

    @Override
    public String toFileString() {
        return String.join("|",
                id, getType(), reminderType.name(),
                deadline.format(FORMATTER),
                "0",
                String.valueOf(completed),
                notes.replace("|", ";"));
    }
}
