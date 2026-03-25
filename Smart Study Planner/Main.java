package com.studyplanner;

import com.studyplanner.ui.MainFrame;

import javax.swing.*;

/**
 * Entry point for Smart Study Planner + Health Reminder.
 */
public class Main {
    public static void main(String[] args) {
        // Use system look and feel for native appearance
        try {
            UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName());
        } catch (Exception ignored) {}

        SwingUtilities.invokeLater(() -> {
            MainFrame frame = new MainFrame();
            frame.setVisible(true);
        });
    }
}
