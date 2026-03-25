package com.studyplanner.ui;

import com.studyplanner.model.Task;
import com.studyplanner.model.Reminder;

import javax.swing.*;
import javax.swing.border.*;
import java.awt.*;
import java.awt.event.*;
import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * AI Suggestion Panel — powered by Google Gemini API (gemini-2.0-flash).
 *
 * API endpoint:
 *   POST https://generativelanguage.googleapis.com/v1beta/models/gemini-2.0-flash:generateContent?key=API_KEY
 *
 * The API key is entered once by the user and kept in memory only (never saved to disk).
 * Get a free key at: aistudio.google.com/app/apikey
 */
public class AISuggestionPanel extends JPanel {

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color ACCENT    = new Color(99, 102, 241);
    private static final Color ACCENT2   = new Color(236, 72, 153);
    private static final Color GREEN     = new Color(34, 197, 94);
    private static final Color GEMINI_BL = new Color(66, 133, 244);   // Google blue
    private static final Color CARD_BG   = Color.WHITE;
    private static final Color BODY_BG   = new Color(243, 244, 255);
    private static final Color TEXT_PRI  = new Color(17, 24, 39);
    private static final Color TEXT_MUT  = new Color(107, 114, 128);
    private static final Color BORDER_C  = new Color(229, 231, 255);

    private static final Font F_LABEL = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font F_BODY  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_SMALL = new Font("Segoe UI", Font.PLAIN, 11);

    // ── Gemini endpoint ───────────────────────────────────────────────────────
    private static final String GEMINI_MODEL = "gemini-2.0-flash";
    private static final String GEMINI_URL   =
            "https://generativelanguage.googleapis.com/v1beta/models/"
                    + GEMINI_MODEL + ":generateContent?key=";

    // ── State ─────────────────────────────────────────────────────────────────
    private String apiKey = "";
    private List<Task> currentTasks;
    private List<Task> currentReminders;

    // ── UI refs ───────────────────────────────────────────────────────────────
    private JTextArea outputArea;
    private JButton   saveKeyBtn;

    // ── Quick prompt chips ────────────────────────────────────────────────────
    private static final String[] CHIPS = {
            "Suggest study tasks for today",
            "What health reminders should I add?",
            "Plan a 4-hour study session",
            "Balance my study and rest",
            "How can I improve my schedule?",
            "Motivate me 💪"
    };

    // =========================================================================
    public AISuggestionPanel() {
        setLayout(new BorderLayout(0, 12));
        setBackground(BODY_BG);
        setBorder(new EmptyBorder(22, 22, 22, 22));

        add(buildHeader(),    BorderLayout.NORTH);
        add(buildCenter(),    BorderLayout.CENTER);
        add(buildInputArea(), BorderLayout.SOUTH);
    }

    // =========================================================================
    //  Header — API key entry
    // =========================================================================
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout(0, 0));
        header.setBackground(BODY_BG);

        JPanel keyCard = new JPanel(new BorderLayout(10, 0));
        keyCard.setBackground(CARD_BG);
        keyCard.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(10, BORDER_C),
                new EmptyBorder(12, 16, 12, 16)));

        // Left label with Gemini badge
        JPanel labelArea = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        labelArea.setBackground(CARD_BG);
        JLabel geminiIcon = new JLabel("✦");
        geminiIcon.setFont(new Font("Segoe UI", Font.BOLD, 16));
        geminiIcon.setForeground(GEMINI_BL);
        JLabel keyLbl = new JLabel("Gemini API Key:");
        keyLbl.setFont(F_LABEL); keyLbl.setForeground(TEXT_PRI);
        JLabel helpLbl = new JLabel("  Get free key at aistudio.google.com");
        helpLbl.setFont(F_SMALL); helpLbl.setForeground(TEXT_MUT);
        labelArea.add(geminiIcon); labelArea.add(keyLbl); labelArea.add(helpLbl);

        JPasswordField keyField = new JPasswordField(28);
        keyField.setFont(F_BODY);
        keyField.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(6, BORDER_C),
                new EmptyBorder(6, 10, 6, 10)));
        keyField.setEchoChar('●');
        // Allow pressing Enter to save
        keyField.addActionListener(e -> trySaveKey(new String(keyField.getPassword())));

        saveKeyBtn = pill("Save Key", GEMINI_BL, null);
        saveKeyBtn.addActionListener(e -> trySaveKey(new String(keyField.getPassword())));

        keyCard.add(labelArea,  BorderLayout.WEST);
        keyCard.add(keyField,   BorderLayout.CENTER);
        keyCard.add(saveKeyBtn, BorderLayout.EAST);

        header.add(keyCard, BorderLayout.CENTER);
        return header;
    }

    private void trySaveKey(String raw) {
        apiKey = raw.trim();
        if (apiKey.isEmpty()) {
            outputArea.setText("⚠️  Please paste your Gemini API key first.\n\nGet one free at: aistudio.google.com/app/apikey");
            return;
        }
        // Gemini keys start with "AIza"
        if (!apiKey.startsWith("AIza")) {
            outputArea.setText("⚠️  That doesn't look like a Gemini API key.\n\n" +
                    "Gemini keys start with 'AIza...'\n" +
                    "Get yours free at: aistudio.google.com/app/apikey");
            return;
        }
        saveKeyBtn.setText("✓ Saved");
        saveKeyBtn.setBackground(GREEN);
        outputArea.setText("✅  Gemini API key saved! I'm ready to help.\n\n" +
                "Tap a quick prompt below or type your own question.");
    }

    // =========================================================================
    //  Center — output card
    // =========================================================================
    private JPanel buildCenter() {
        JPanel outputCard = card("✦  Gemini AI Study Coach");
        outputCard.setLayout(new BorderLayout());

        outputArea = new JTextArea();
        outputArea.setFont(F_BODY);
        outputArea.setForeground(TEXT_PRI);
        outputArea.setBackground(CARD_BG);
        outputArea.setEditable(false);
        outputArea.setLineWrap(true);
        outputArea.setWrapStyleWord(true);
        outputArea.setBorder(new EmptyBorder(14, 16, 14, 16));
        outputArea.setText(
                "👋  Hi! I'm your Gemini AI Study Coach.\n\n" +
                        "I can suggest study tasks, health reminders, and schedule improvements " +
                        "based on what you already have planned.\n\n" +
                        "① Paste your Gemini API key above and click Save\n" +
                        "② Tap a quick prompt or type your question below\n\n" +
                        "Get a free API key at: aistudio.google.com/app/apikey");

        outputCard.add(new JScrollPane(outputArea), BorderLayout.CENTER);
        return outputCard;
    }

    // =========================================================================
    //  Bottom — chips + text input
    // =========================================================================
    private JPanel buildInputArea() {
        JPanel wrap = new JPanel(new BorderLayout(0, 8));
        wrap.setBackground(BODY_BG);

        // Chips row
        JPanel chips = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 4));
        chips.setBackground(BODY_BG);
        for (String chip : CHIPS) {
            JButton b = chipButton(chip);
            b.addActionListener(e -> askGemini(chip));
            chips.add(b);
        }

        // Input row
        JPanel inputRow = new JPanel(new BorderLayout(8, 0));
        inputRow.setBackground(CARD_BG);
        inputRow.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(10, BORDER_C),
                new EmptyBorder(8, 12, 8, 12)));

        JTextField custom = new JTextField("Ask anything about your study plan...");
        custom.setFont(F_BODY); custom.setForeground(TEXT_MUT);
        custom.setBorder(BorderFactory.createEmptyBorder(4, 4, 4, 4));
        custom.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                if (custom.getForeground() == TEXT_MUT) {
                    custom.setText(""); custom.setForeground(TEXT_PRI);
                }
            }
        });

        JButton sendBtn = pill("Ask Gemini ✦", GEMINI_BL, null);

        Runnable send = () -> {
            String q = custom.getText().trim();
            if (!q.isEmpty() && !q.equals("Ask anything about your study plan...")) {
                askGemini(q);
                custom.setText(""); custom.setForeground(TEXT_MUT);
            }
        };
        custom.addActionListener(e -> send.run());
        sendBtn.addActionListener(e -> send.run());

        inputRow.add(custom, BorderLayout.CENTER);
        inputRow.add(sendBtn, BorderLayout.EAST);

        wrap.add(chips,    BorderLayout.NORTH);
        wrap.add(inputRow, BorderLayout.CENTER);
        return wrap;
    }

    // =========================================================================
    //  Context setter (called by MainFrame on every refresh)
    // =========================================================================
    public void setContext(List<Task> tasks, List<Task> reminders) {
        this.currentTasks     = tasks;
        this.currentReminders = reminders;
    }

    // =========================================================================
    //  AI Call — Gemini generateContent
    // =========================================================================
    private void askGemini(String userPrompt) {
        if (apiKey.isEmpty()) {
            outputArea.setText("🔑  Please enter and save your Gemini API key first.\n\n" +
                    "Get one free at: aistudio.google.com/app/apikey");
            return;
        }
        if (!apiKey.startsWith("AIza")) {
            outputArea.setText("⚠️  Invalid key format. Gemini keys start with 'AIza...'");
            return;
        }

        outputArea.setText("⏳  Thinking...");

        // Build context
        StringBuilder ctx = new StringBuilder();
        ctx.append("You are a helpful, friendly AI study coach inside a Java desktop app called SmartStudyPlanner. ")
                .append("Help students balance academics and health. ")
                .append("When suggesting tasks: give subject name, duration in minutes, and a deadline. ")
                .append("When suggesting health reminders: specify type (Water/Meal/Sleep/Break) and a time. ")
                .append("Format as clear bullet points. Be concise (under 250 words) and encouraging.\n\n");

        ctx.append("=== Student's Current Study Tasks ===\n");
        if (currentTasks == null || currentTasks.isEmpty()) {
            ctx.append("No study tasks added yet.\n");
        } else {
            for (Task t : currentTasks)
                ctx.append(String.format("- [%s] %s | Due: %s | %d min | %s\n",
                        t.getId(), t.getSubject(),
                        t.getDeadline().format(DateTimeFormatter.ofPattern("dd MMM HH:mm")),
                        t.getDurationMinutes(),
                        t.isCompleted() ? "DONE" : t.isMissed() ? "MISSED" : "PENDING"));
        }
        ctx.append("\n=== Health Reminders ===\n");
        if (currentReminders == null || currentReminders.isEmpty()) {
            ctx.append("No health reminders set.\n");
        } else {
            for (Task r : currentReminders)
                ctx.append(String.format("- [%s] %s at %s\n",
                        r.getId(), r.getSubject(),
                        r.getDeadline().format(DateTimeFormatter.ofPattern("HH:mm"))));
        }
        ctx.append("\nCurrent time: ")
                .append(LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy HH:mm")))
                .append("\n\nStudent question: ").append(userPrompt);

        String fullPrompt = ctx.toString();

        new SwingWorker<String, Void>() {
            protected String doInBackground() {
                return callGemini(fullPrompt);
            }
            protected void done() {
                try {
                    outputArea.setText(get());
                    outputArea.setCaretPosition(0);
                } catch (Exception ex) {
                    outputArea.setText("❌  Error: " + ex.getMessage());
                }
            }
        }.execute();
    }

    /**
     * Calls the Gemini REST API.
     * Endpoint: POST .../models/gemini-2.0-flash:generateContent?key=API_KEY
     * Body:     { "contents": [{ "parts": [{ "text": "..." }] }] }
     * Response: candidates[0].content.parts[0].text
     */
    private String callGemini(String prompt) {
        try {
            URL url = new URL(GEMINI_URL + apiKey);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("POST");
            conn.setRequestProperty("Content-Type", "application/json");
            conn.setDoOutput(true);
            conn.setConnectTimeout(15_000);
            conn.setReadTimeout(30_000);

            String body = "{"
                    + "\"contents\":[{"
                    +   "\"parts\":[{"
                    +     "\"text\":\"" + escapeJson(prompt) + "\""
                    +   "}]"
                    + "}],"
                    + "\"generationConfig\":{"
                    +   "\"maxOutputTokens\":600,"
                    +   "\"temperature\":0.7"
                    + "}"
                    + "}";

            try (OutputStream os = conn.getOutputStream()) {
                os.write(body.getBytes(StandardCharsets.UTF_8));
            }

            int code = conn.getResponseCode();
            InputStream is = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
            StringBuilder sb = new StringBuilder();
            try (BufferedReader br = new BufferedReader(new InputStreamReader(is, StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) sb.append(line);
            }

            String json = sb.toString();

            if (code == 400) return "❌  Bad request — check your API key or try again.";
            if (code == 403) return "❌  Invalid or expired API key.\n\nGet a new key at: aistudio.google.com/app/apikey";
            if (code == 429) return "⚠️  Rate limit reached. Wait a moment and try again.";
            if (code >= 400) return "❌  Gemini API error " + code + ".\nDetails: " + json;

            // Parse: candidates[0].content.parts[0].text
            // Find first "text": after "parts"
            int partsIdx = json.indexOf("\"parts\"");
            if (partsIdx == -1) return "⚠️  Unexpected Gemini response format.";
            int textIdx = json.indexOf("\"text\":", partsIdx);
            if (textIdx == -1) return "⚠️  No text found in Gemini response.";
            int start = json.indexOf('"', textIdx + 7) + 1;
            int end   = findJsonStringEnd(json, start);
            return unescapeJson(json.substring(start, end));

        } catch (java.net.UnknownHostException e) {
            return "❌  No internet connection. Please check your network.";
        } catch (Exception e) {
            return "❌  Error: " + e.getMessage();
        }
    }

    // =========================================================================
    //  JSON helpers
    // =========================================================================
    private static String escapeJson(String s) {
        return s.replace("\\", "\\\\")
                .replace("\"", "\\\"")
                .replace("\n", "\\n")
                .replace("\r", "\\r")
                .replace("\t", "\\t");
    }

    private static int findJsonStringEnd(String json, int from) {
        for (int i = from; i < json.length(); i++) {
            char c = json.charAt(i);
            if (c == '\\') { i++; continue; }
            if (c == '"')  return i;
        }
        return json.length();
    }

    private static String unescapeJson(String s) {
        return s.replace("\\n",  "\n")
                .replace("\\t",  "\t")
                .replace("\\\"", "\"")
                .replace("\\\\", "\\");
    }

    // =========================================================================
    //  UI Helpers
    // =========================================================================
    private JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0, 10));
        p.setBackground(CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(12, BORDER_C), new EmptyBorder(14, 14, 14, 14)));
        JLabel h = new JLabel(title); h.setFont(F_LABEL); h.setForeground(GEMINI_BL);
        h.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0, 0, 1, 0, BORDER_C), new EmptyBorder(0, 0, 8, 0)));
        p.add(h, BorderLayout.NORTH);
        return p;
    }

    private JButton pill(String text, Color bg, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(F_LABEL); b.setBackground(bg); b.setForeground(Color.WHITE);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(8, 16, 8, 16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        if (al != null) b.addActionListener(al);
        return b;
    }

    private JButton chipButton(String text) {
        JButton b = new JButton(text);
        b.setFont(F_SMALL);
        b.setBackground(new Color(232, 240, 254));
        b.setForeground(new Color(26, 90, 200));
        b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(14, new Color(180, 210, 250)),
                new EmptyBorder(5, 12, 5, 12)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(new Color(210, 228, 252)); }
            public void mouseExited(MouseEvent e)  { b.setBackground(new Color(232, 240, 254)); }
        });
        return b;
    }

    static class RoundBorder implements Border {
        private final int r; private final Color c;
        RoundBorder(int r, Color c) { this.r = r; this.c = c; }
        public Insets getBorderInsets(Component x) { return new Insets(r/2, r/2, r/2, r/2); }
        public boolean isBorderOpaque() { return false; }
        public void paintBorder(Component x, Graphics g, int px, int py, int w, int h) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c);
            g2.drawRoundRect(px, py, w-1, h-1, r*2, r*2);
            g2.dispose();
        }
    }
}
