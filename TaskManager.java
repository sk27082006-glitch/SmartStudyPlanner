package com.studyplanner.manager;

import com.studyplanner.model.ProductivityStats;
import com.studyplanner.model.Reminder;
import com.studyplanner.model.Task;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Central manager for tasks and reminders.
 * Handles CRUD operations, file persistence, and productivity tracking.
 */
public class TaskManager {

    private static final String DATA_FILE = "data/tasks.txt";
    private static final DateTimeFormatter FORMATTER = Task.FORMATTER;

    private List<Task> tasks;
    private ProductivityStats stats;
    private int idCounter;

    public TaskManager() {
        tasks = new ArrayList<>();
        stats = new ProductivityStats();
        idCounter = 1;
        loadFromFile();
    }

    // ----------------------------- Task Operations -----------------------------

    public Task addStudyTask(String subject, LocalDateTime deadline, int durationMinutes, String notes) {
        String id = "T" + String.format("%03d", idCounter++);
        Task task = new Task(id, subject, deadline, durationMinutes, notes);
        tasks.add(task);
        stats.recordTaskAdded();
        saveToFile();
        return task;
    }

    public Reminder addReminder(Reminder.ReminderType type, LocalDateTime time, String notes) {
        String id = "R" + String.format("%03d", idCounter++);
        Reminder reminder = new Reminder(id, type, time, notes);
        tasks.add(reminder);
        saveToFile();
        return reminder;
    }

    public boolean markComplete(String id) {
        for (Task t : tasks) {
            if (t.getId().equalsIgnoreCase(id)) {
                if (!t.isCompleted()) {
                    t.setCompleted(true);
                    if (t instanceof Reminder) {
                        // reminders don't count toward study time
                    } else {
                        stats.recordTaskCompleted(t.getDurationMinutes());
                    }
                    saveToFile();
                    return true;
                }
            }
        }
        return false;
    }

    public boolean deleteTask(String id) {
        boolean removed = tasks.removeIf(t -> t.getId().equalsIgnoreCase(id));
        if (removed) saveToFile();
        return removed;
    }

    // ----------------------------- Queries -----------------------------

    public List<Task> getAllTasks() {
        return tasks.stream()
                .filter(t -> !(t instanceof Reminder))
                .sorted(Comparator.comparing(Task::getDeadline))
                .collect(Collectors.toList());
    }

    public List<Task> getAllReminders() {
        return tasks.stream()
                .filter(t -> t instanceof Reminder)
                .sorted(Comparator.comparing(Task::getDeadline))
                .collect(Collectors.toList());
    }

    public List<Task> getTodaySchedule() {
        LocalDateTime startOfDay = LocalDateTime.now().withHour(0).withMinute(0).withSecond(0);
        LocalDateTime endOfDay = startOfDay.plusDays(1);
        return tasks.stream()
                .filter(t -> t.getDeadline().isAfter(startOfDay) && t.getDeadline().isBefore(endOfDay))
                .sorted(Comparator.comparing(Task::getDeadline))
                .collect(Collectors.toList());
    }

    public List<Task> getMissedTasks() {
        return tasks.stream()
                .filter(Task::isMissed)
                .collect(Collectors.toList());
    }

    public ProductivityStats getStats() {
        // Re-count missed tasks dynamically
        tasks.stream().filter(t -> t.isMissed() && !(t instanceof Reminder)).forEach(t -> {});
        return stats;
    }

    // ----------------------------- File I/O -----------------------------

    public void saveToFile() {
        new File("data").mkdirs();
        try (BufferedWriter writer = new BufferedWriter(new FileWriter(DATA_FILE))) {
            writer.write("COUNTER=" + idCounter);
            writer.newLine();
            for (Task t : tasks) {
                writer.write(t.toFileString());
                writer.newLine();
            }
        } catch (IOException e) {
            System.err.println("Error saving data: " + e.getMessage());
        }
    }

    private void loadFromFile() {
        File file = new File(DATA_FILE);
        if (!file.exists()) return;

        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            boolean first = true;
            while ((line = reader.readLine()) != null) {
                line = line.trim();
                if (line.isEmpty()) continue;

                if (first) {
                    if (line.startsWith("COUNTER=")) {
                        idCounter = Integer.parseInt(line.split("=")[1]);
                    }
                    first = false;
                    continue;
                }

                String[] parts = line.split("\\|");
                if (parts.length < 6) continue;

                String id = parts[0];
                String type = parts[1];
                LocalDateTime time = LocalDateTime.parse(parts[3], FORMATTER);
                boolean completed = Boolean.parseBoolean(parts[5]);
                String notes = parts.length > 6 ? parts[6] : "";

                if ("Reminder".equals(type)) {
                    Reminder.ReminderType rType = Reminder.ReminderType.valueOf(parts[2]);
                    Reminder r = new Reminder(id, rType, time, notes);
                    r.setCompleted(completed);
                    tasks.add(r);
                } else {
                    int duration = Integer.parseInt(parts[4]);
                    Task t = new Task(id, parts[2], time, duration, notes);
                    t.setCompleted(completed);
                    tasks.add(t);
                    stats.recordTaskAdded();
                    if (completed) stats.recordTaskCompleted(duration);
                }
            }
        } catch (Exception e) {
            System.err.println("Error loading data: " + e.getMessage());
        }
    }
}
