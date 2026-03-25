package com.studyplanner.model;

/**
 * Tracks productivity statistics — total studied, tasks completed, missed.
 */
public class ProductivityStats {

    private int totalTasksAdded;
    private int totalTasksCompleted;
    private int totalTasksMissed;
    private int totalMinutesStudied;

    public ProductivityStats() {}

    public void recordTaskAdded() { totalTasksAdded++; }
    public void recordTaskCompleted(int minutes) {
        totalTasksCompleted++;
        totalMinutesStudied += minutes;
    }
    public void recordTaskMissed() { totalTasksMissed++; }

    public int getTotalTasksAdded() { return totalTasksAdded; }
    public int getTotalTasksCompleted() { return totalTasksCompleted; }
    public int getTotalTasksMissed() { return totalTasksMissed; }
    public int getTotalMinutesStudied() { return totalMinutesStudied; }

    public double getCompletionRate() {
        if (totalTasksAdded == 0) return 0.0;
        return (totalTasksCompleted * 100.0) / totalTasksAdded;
    }

    public String getSuggestion() {
        double rate = getCompletionRate();
        if (totalTasksAdded == 0) return "No tasks added yet. Start planning your day! 📅";
        if (rate >= 80) return "Excellent work! Keep it up! 🌟";
        if (rate >= 50) return "Good progress! Try to complete a few more tasks. 💪";
        return "You studied less today 😅 — try breaking tasks into smaller chunks!";
    }

    @Override
    public String toString() {
        return String.format(
            "Tasks Added: %d | Completed: %d | Missed: %d | Minutes Studied: %d | Rate: %.1f%%",
            totalTasksAdded, totalTasksCompleted, totalTasksMissed, totalMinutesStudied, getCompletionRate()
        );
    }
}
