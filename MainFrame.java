package com.studyplanner.ui;

import com.studyplanner.manager.TaskManager;
import com.studyplanner.model.ProductivityStats;
import com.studyplanner.model.Reminder;
import com.studyplanner.model.Task;
import com.studyplanner.util.SoundPlayer;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.*;
import java.util.List;
import java.util.Timer;

/**
 * Main GUI — dark sidebar, card panels, sound notifications, AI suggestions.
 */
public class MainFrame extends JFrame {

    private final TaskManager manager;
    private static final DateTimeFormatter FMT = Task.FORMATTER;

    // ── Palette ───────────────────────────────────────────────────────────────
    private static final Color SIDEBAR_BG = new Color(15, 17, 35);
    private static final Color SIDEBAR_SEL= new Color(99, 102, 241);
    private static final Color ACCENT     = new Color(99, 102, 241);
    private static final Color ACCENT2    = new Color(236, 72, 153);
    private static final Color GREEN      = new Color(34, 197, 94);
    private static final Color ORANGE     = new Color(251, 146, 60);
    private static final Color RED        = new Color(239, 68, 68);
    private static final Color BODY_BG    = new Color(243, 244, 255);
    private static final Color CARD_BG    = Color.WHITE;
    private static final Color TEXT_PRI   = new Color(17, 24, 39);
    private static final Color TEXT_MUT   = new Color(107, 114, 128);
    private static final Color BORDER_C   = new Color(229, 231, 255);

    // ── Fonts ─────────────────────────────────────────────────────────────────
    private static final Font F_TITLE = new Font("Segoe UI", Font.BOLD, 22);
    private static final Font F_LABEL = new Font("Segoe UI", Font.BOLD, 13);
    private static final Font F_BODY  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font F_SMALL = new Font("Segoe UI", Font.PLAIN, 11);

    // ── Nav ───────────────────────────────────────────────────────────────────
    private static final String[][] NAV_ITEMS = {
            {"🏠","Dashboard"},
            {"📋","Study Tasks"},
            {"🔔","Reminders"},
            {"📅","Schedule"},
            {"📊","Productivity"},
            {"🤖","AI Coach"}          // NEW
    };
    private static final String[] CARD_KEYS =
            {"dash","tasks","reminders","schedule","productivity","ai"};

    // ── State ─────────────────────────────────────────────────────────────────
    private JPanel contentArea;
    private CardLayout cardLayout;
    private JLabel clockLabel;
    private JLabel notifBadge;
    private int activeNav = 0;
    private final List<JPanel> navBtns = new ArrayList<>();
    private final Set<String> firedNotifs = new HashSet<>();
    private boolean soundEnabled = true;

    // ── Table models ──────────────────────────────────────────────────────────
    private DefaultTableModel taskModel, remModel, schedModel;
    private JTable taskTable, remTable;

    // ── AI Panel ──────────────────────────────────────────────────────────────
    private AISuggestionPanel aiPanel;

    // =========================================================================
    public MainFrame() {
        manager = new TaskManager();
        initUI();
        startClock();
        startNotificationDaemon();
    }

    // =========================================================================
    //  Root
    // =========================================================================
    private void initUI() {
        setTitle("Smart Study Planner");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1160, 740);
        setMinimumSize(new Dimension(960, 620));
        setLocationRelativeTo(null);

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(BODY_BG);
        root.add(buildSidebar(), BorderLayout.WEST);
        root.add(buildMainArea(), BorderLayout.CENTER);
        setContentPane(root);

        refreshAll();
    }

    // =========================================================================
    //  Sidebar
    // =========================================================================
    private JPanel buildSidebar() {
        JPanel s = new JPanel();
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setBackground(SIDEBAR_BG);
        s.setPreferredSize(new Dimension(215, 0));

        // Logo
        JPanel logo = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 18));
        logo.setBackground(new Color(10, 12, 28));
        logo.setMaximumSize(new Dimension(215, 72));
        JLabel emoji = new JLabel("📚"); emoji.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
        JPanel txt = new JPanel(); txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS));
        txt.setBackground(new Color(10, 12, 28));
        JLabel t1 = new JLabel("StudyPlanner"); t1.setForeground(Color.WHITE); t1.setFont(F_LABEL);
        JLabel t2 = new JLabel("Health + Focus + AI"); t2.setForeground(new Color(100,116,139)); t2.setFont(F_SMALL);
        txt.add(t1); txt.add(t2);
        logo.add(emoji); logo.add(txt);
        s.add(logo);

        s.add(sectionLbl("MENU"));

        for (int i = 0; i < NAV_ITEMS.length; i++) {
            final int idx = i;
            // AI Coach gets a special gradient indicator
            Color indicator = (i == 5) ? new Color(168, 85, 247) : null;
            JPanel nav = navItem(NAV_ITEMS[i][0], NAV_ITEMS[i][1], i == 0, indicator);
            nav.addMouseListener(new MouseAdapter() {
                public void mouseClicked(MouseEvent e) { switchNav(idx); }
                public void mouseEntered(MouseEvent e) { if (activeNav != idx) nav.setBackground(new Color(30,33,60)); }
                public void mouseExited(MouseEvent e)  { if (activeNav != idx) nav.setBackground(SIDEBAR_BG); }
            });
            navBtns.add(nav);
            s.add(nav);
        }

        s.add(Box.createVerticalGlue());

        // Sound toggle
        JPanel soundRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 8));
        soundRow.setBackground(SIDEBAR_BG);
        soundRow.setMaximumSize(new Dimension(215, 40));
        JToggleButton soundToggle = new JToggleButton("🔊 Sound ON");
        soundToggle.setSelected(true);
        soundToggle.setFont(F_SMALL);
        soundToggle.setForeground(new Color(148,163,184));
        soundToggle.setBackground(new Color(30,33,60));
        soundToggle.setBorderPainted(false);
        soundToggle.setFocusPainted(false);
        soundToggle.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        soundToggle.addActionListener(e -> {
            soundEnabled = soundToggle.isSelected();
            soundToggle.setText(soundEnabled ? "🔊 Sound ON" : "🔇 Sound OFF");
        });
        soundRow.add(soundToggle);
        s.add(soundRow);

        clockLabel = new JLabel("--:--");
        clockLabel.setForeground(new Color(71,85,105));
        clockLabel.setFont(F_SMALL);
        clockLabel.setAlignmentX(CENTER_ALIGNMENT);
        clockLabel.setBorder(new EmptyBorder(0,0,14,0));
        s.add(clockLabel);

        return s;
    }

    private JLabel sectionLbl(String t) {
        JLabel l = new JLabel(t);
        l.setForeground(new Color(71,85,105));
        l.setFont(new Font("Segoe UI", Font.BOLD, 10));
        l.setBorder(new EmptyBorder(18,20,6,0));
        l.setMaximumSize(new Dimension(215,28));
        return l;
    }

    private JPanel navItem(String icon, String label, boolean active, Color badge) {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 14, 13));
        p.setBackground(active ? SIDEBAR_SEL : SIDEBAR_BG);
        p.setMaximumSize(new Dimension(215, 48));
        p.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        JLabel ic = new JLabel(icon); ic.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 15));
        JLabel lb = new JLabel(label); lb.setForeground(active ? Color.WHITE : new Color(148,163,184)); lb.setFont(active ? F_LABEL : F_BODY);
        p.add(ic); p.add(lb);
        if (badge != null) {
            JLabel dot = new JLabel("●"); dot.setForeground(badge); dot.setFont(new Font("Segoe UI", Font.PLAIN, 10));
            p.add(dot);
        }
        return p;
    }

    private void switchNav(int idx) {
        navBtns.get(activeNav).setBackground(SIDEBAR_BG);
        ((JLabel)((JPanel)navBtns.get(activeNav)).getComponent(1)).setForeground(new Color(148,163,184));
        ((JLabel)((JPanel)navBtns.get(activeNav)).getComponent(1)).setFont(F_BODY);
        activeNav = idx;
        navBtns.get(idx).setBackground(SIDEBAR_SEL);
        ((JLabel)((JPanel)navBtns.get(idx)).getComponent(1)).setForeground(Color.WHITE);
        ((JLabel)((JPanel)navBtns.get(idx)).getComponent(1)).setFont(F_LABEL);
        cardLayout.show(contentArea, CARD_KEYS[idx]);
        // Feed context to AI panel when switching to it
        if (idx == 5 && aiPanel != null)
            aiPanel.setContext(manager.getAllTasks(), manager.getAllReminders());
        refreshAll();
    }

    // =========================================================================
    //  Main Area
    // =========================================================================
    private JPanel buildMainArea() {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(BODY_BG);
        wrap.add(buildTopBar(), BorderLayout.NORTH);

        cardLayout  = new CardLayout();
        contentArea = new JPanel(cardLayout);
        contentArea.setBackground(BODY_BG);

        contentArea.add(buildDashboard(),     "dash");
        contentArea.add(buildTasksPage(),     "tasks");
        contentArea.add(buildRemindersPage(), "reminders");
        contentArea.add(buildSchedulePage(),  "schedule");
        contentArea.add(buildStatsPage(),     "productivity");

        aiPanel = new AISuggestionPanel();
        aiPanel.setContext(manager.getAllTasks(), manager.getAllReminders());
        contentArea.add(aiPanel, "ai");

        wrap.add(contentArea, BorderLayout.CENTER);
        return wrap;
    }

    // ── Top Bar ───────────────────────────────────────────────────────────────
    private JPanel buildTopBar() {
        JPanel bar = new JPanel(new BorderLayout());
        bar.setBackground(CARD_BG);
        bar.setBorder(BorderFactory.createCompoundBorder(
                new MatteBorder(0,0,1,0,BORDER_C), new EmptyBorder(11,22,11,22)));

        JLabel title = new JLabel("Smart Study Planner");
        title.setFont(F_TITLE); title.setForeground(TEXT_PRI);

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        right.setBackground(CARD_BG);

        // Bell
        JPanel bell = new JPanel(new BorderLayout());
        bell.setBackground(new Color(238,242,255));
        bell.setPreferredSize(new Dimension(40,36));
        bell.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        bell.setBorder(new RoundBorder(8, new Color(200,205,255)));
        JLabel bellIco = new JLabel("🔔", SwingConstants.CENTER);
        bellIco.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 18));
        notifBadge = new JLabel("0");
        notifBadge.setFont(new Font("Segoe UI", Font.BOLD, 9));
        notifBadge.setForeground(Color.WHITE); notifBadge.setBackground(RED);
        notifBadge.setOpaque(true); notifBadge.setPreferredSize(new Dimension(16,14));
        notifBadge.setHorizontalAlignment(SwingConstants.CENTER); notifBadge.setVisible(false);
        bell.add(bellIco, BorderLayout.CENTER); bell.add(notifBadge, BorderLayout.NORTH);
        bell.addMouseListener(new MouseAdapter() { public void mouseClicked(MouseEvent e) { showNotifCenter(); }});

        right.add(bell);
        right.add(pill("+ Add Task",  ACCENT,  e -> showAddTaskDlg()));
        right.add(pill("+ Reminder",  ACCENT2, e -> showAddReminderDlg()));
        right.add(aiChipButton());

        bar.add(title, BorderLayout.WEST);
        bar.add(right, BorderLayout.EAST);
        return bar;
    }

    /** Small "✨ AI Coach" shortcut button in the top bar. */
    private JButton aiChipButton() {
        JButton b = new JButton("✨ AI Coach");
        b.setFont(F_SMALL);
        b.setBackground(new Color(238, 230, 255));
        b.setForeground(new Color(126, 34, 206));
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
                new RoundBorder(14, new Color(210,190,255)), new EmptyBorder(5,12,5,12)));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        b.setOpaque(true);
        b.addActionListener(e -> switchNav(5));
        b.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { b.setBackground(new Color(221,214,255)); }
            public void mouseExited(MouseEvent e)  { b.setBackground(new Color(238,230,255)); }
        });
        return b;
    }

    // =========================================================================
    //  Dashboard
    // =========================================================================
    private JPanel buildDashboard() {
        JPanel p = new JPanel(new BorderLayout(0,16));
        p.setBackground(BODY_BG);
        p.setBorder(new EmptyBorder(22,22,22,22));

        long done   = manager.getAllTasks().stream().filter(Task::isCompleted).count();
        long missed = manager.getMissedTasks().size();
        long rems   = manager.getAllReminders().size();
        long total  = manager.getAllTasks().size();

        JPanel stats = new JPanel(new GridLayout(1,4,14,0));
        stats.setBackground(BODY_BG);
        stats.add(statCard("📋","Total Tasks",  String.valueOf(total),  ACCENT));
        stats.add(statCard("✅","Completed",     String.valueOf(done),   GREEN));
        stats.add(statCard("⚠️","Missed",        String.valueOf(missed), RED));
        stats.add(statCard("🔔","Reminders",     String.valueOf(rems),   ORANGE));

        JPanel todayCard = card("📅  Today's Schedule");
        todayCard.setLayout(new BorderLayout(0,8));
        String[] cols = {"Time","Subject / Reminder","Type","Status"};
        DefaultTableModel m = new DefaultTableModel(cols,0){ public boolean isCellEditable(int r,int c){return false;} };
        JTable tbl = styledTbl(m);
        List<Task> today = manager.getTodaySchedule();
        for (Task t : today)
            m.addRow(new Object[]{ t.getDeadline().format(DateTimeFormatter.ofPattern("HH:mm")), t.getSubject(), t.getType(), statusMark(t) });
        if (today.isEmpty())
            m.addRow(new Object[]{"","No tasks scheduled for today 🎉","",""});
        todayCard.add(new JScrollPane(tbl), BorderLayout.CENTER);

        ProductivityStats ps = manager.getStats();
        JPanel banner = new JPanel(new FlowLayout(FlowLayout.LEFT,10,10));
        banner.setBackground(new Color(238,242,255));
        banner.setBorder(new RoundBorder(10, BORDER_C));
        JLabel sug = new JLabel("💡  " + ps.getSuggestion());
        sug.setFont(F_BODY); sug.setForeground(new Color(79,70,229));
        JButton aiBtn = new JButton("Ask AI ✨");
        aiBtn.setFont(F_SMALL); aiBtn.setBackground(new Color(238,230,255));
        aiBtn.setForeground(new Color(126,34,206)); aiBtn.setBorderPainted(false);
        aiBtn.setFocusPainted(false); aiBtn.setOpaque(true);
        aiBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        aiBtn.addActionListener(e -> switchNav(5));
        banner.add(sug); banner.add(aiBtn);

        JPanel bot = new JPanel(new BorderLayout(0,12));
        bot.setBackground(BODY_BG);
        bot.add(banner, BorderLayout.NORTH);
        bot.add(todayCard, BorderLayout.CENTER);

        p.add(stats, BorderLayout.NORTH);
        p.add(bot, BorderLayout.CENTER);
        return p;
    }

    private JPanel statCard(String ico, String lbl, String val, Color c) {
        JPanel p = new JPanel(new BorderLayout(10,4));
        p.setBackground(CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(new RoundBorder(12,BORDER_C), new EmptyBorder(16,18,16,18)));
        JLabel iLbl = new JLabel(ico); iLbl.setFont(new Font("Segoe UI Emoji", Font.PLAIN, 26));
        JLabel vLbl = new JLabel(val); vLbl.setFont(new Font("Segoe UI", Font.BOLD, 30)); vLbl.setForeground(c);
        JLabel nLbl = new JLabel(lbl); nLbl.setFont(F_SMALL); nLbl.setForeground(TEXT_MUT);
        JPanel txt = new JPanel(); txt.setLayout(new BoxLayout(txt, BoxLayout.Y_AXIS)); txt.setBackground(CARD_BG);
        txt.add(vLbl); txt.add(nLbl);
        p.add(iLbl, BorderLayout.WEST); p.add(txt, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    //  Tasks Page
    // =========================================================================
    private JPanel buildTasksPage() {
        JPanel p = new JPanel(new BorderLayout(0,14));
        p.setBackground(BODY_BG); p.setBorder(new EmptyBorder(22,22,22,22));
        JPanel tb = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); tb.setBackground(BODY_BG);
        tb.add(pill("➕ Add Task", ACCENT, e -> { showAddTaskDlg(); refreshAll(); }));
        tb.add(pill("✅ Mark Done", GREEN, e -> markDone(taskTable)));
        tb.add(pill("🗑  Delete",   RED,   e -> deleteRow(taskTable)));
        JPanel tc = card("📋  All Study Tasks"); tc.setLayout(new BorderLayout());
        String[] cols = {"ID","Subject","Deadline","Duration","Notes","Status"};
        taskModel = new DefaultTableModel(cols,0){ public boolean isCellEditable(int r,int c){return false;} };
        taskTable = styledTbl(taskModel);
        tc.add(new JScrollPane(taskTable), BorderLayout.CENTER);
        p.add(tb, BorderLayout.NORTH); p.add(tc, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    //  Reminders Page
    // =========================================================================
    private JPanel buildRemindersPage() {
        JPanel p = new JPanel(new BorderLayout(0,14));
        p.setBackground(BODY_BG); p.setBorder(new EmptyBorder(22,22,22,22));
        JPanel tb = new JPanel(new FlowLayout(FlowLayout.LEFT,8,0)); tb.setBackground(BODY_BG);
        tb.add(pill("➕ Add Reminder", ACCENT2, e -> { showAddReminderDlg(); refreshAll(); }));
        tb.add(pill("✅ Mark Done", GREEN, e -> markDone(remTable)));
        tb.add(pill("🗑  Delete",   RED,   e -> deleteRow(remTable)));
        JPanel typeRow = new JPanel(new GridLayout(1,4,12,0)); typeRow.setBackground(BODY_BG);
        for (Reminder.ReminderType rt : Reminder.ReminderType.values()) {
            long cnt = manager.getAllReminders().stream()
                    .filter(t -> t instanceof Reminder && ((Reminder)t).getReminderType() == rt).count();
            JPanel rc = new JPanel(new FlowLayout(FlowLayout.CENTER,6,10));
            rc.setBackground(CARD_BG); rc.setBorder(new RoundBorder(10, BORDER_C));
            JLabel l = new JLabel(rt.getLabel() + "  ×" + cnt); l.setFont(F_BODY); l.setForeground(TEXT_PRI);
            rc.add(l); typeRow.add(rc);
        }
        JPanel rcard = card("🔔  Health Reminders"); rcard.setLayout(new BorderLayout());
        String[] cols = {"ID","Type","Scheduled Time","Notes","Status"};
        remModel = new DefaultTableModel(cols,0){ public boolean isCellEditable(int r,int c){return false;} };
        remTable = styledTbl(remModel);
        rcard.add(new JScrollPane(remTable), BorderLayout.CENTER);
        JPanel center = new JPanel(new BorderLayout(0,12)); center.setBackground(BODY_BG);
        center.add(typeRow, BorderLayout.NORTH); center.add(rcard, BorderLayout.CENTER);
        p.add(tb, BorderLayout.NORTH); p.add(center, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    //  Schedule Page
    // =========================================================================
    private JPanel buildSchedulePage() {
        JPanel p = new JPanel(new BorderLayout(0,14));
        p.setBackground(BODY_BG); p.setBorder(new EmptyBorder(22,22,22,22));
        JPanel scard = card("📅  Today's Full Schedule — " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEEE, dd MMM yyyy")));
        scard.setLayout(new BorderLayout(0,8));
        String[] cols = {"Time","ID","Type","Subject / Reminder","Duration","Notes","Status"};
        schedModel = new DefaultTableModel(cols,0){ public boolean isCellEditable(int r,int c){return false;} };
        JTable tbl = styledTbl(schedModel);
        JPanel top = new JPanel(new FlowLayout(FlowLayout.LEFT)); top.setBackground(CARD_BG);
        top.add(pill("🔄 Refresh", ACCENT, e -> refreshScheduleTable()));
        scard.add(top, BorderLayout.NORTH);
        scard.add(new JScrollPane(tbl), BorderLayout.CENTER);
        p.add(scard, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    //  Productivity Page
    // =========================================================================
    private JPanel buildStatsPage() {
        JPanel p = new JPanel(new BorderLayout(0,16));
        p.setBackground(BODY_BG); p.setBorder(new EmptyBorder(22,22,22,22));
        ProductivityStats s = manager.getStats();
        JPanel metrics = new JPanel(new GridLayout(2,3,14,14)); metrics.setBackground(BODY_BG);
        metrics.add(bigNum("Tasks Added",   String.valueOf(s.getTotalTasksAdded()),     ACCENT));
        metrics.add(bigNum("Completed",      String.valueOf(s.getTotalTasksCompleted()), GREEN));
        metrics.add(bigNum("Missed",         String.valueOf(s.getTotalTasksMissed()),    RED));
        metrics.add(bigNum("Mins Studied",   String.valueOf(s.getTotalMinutesStudied()), new Color(59,130,246)));
        metrics.add(bigNum("Hours Studied",  String.format("%.1f", s.getTotalMinutesStudied()/60.0), ORANGE));
        metrics.add(bigNum("Completion %",   String.format("%.0f%%", s.getCompletionRate()), new Color(168,85,247)));
        JPanel pcard = new JPanel(new BorderLayout(0,10));
        pcard.setBackground(CARD_BG);
        pcard.setBorder(BorderFactory.createCompoundBorder(new RoundBorder(12,BORDER_C), new EmptyBorder(18,20,18,20)));
        JLabel pl = new JLabel("Completion Progress  " + String.format("%.1f%%", s.getCompletionRate())); pl.setFont(F_LABEL);
        JProgressBar bar = new JProgressBar(0,100);
        bar.setValue((int)s.getCompletionRate());
        bar.setForeground(s.getCompletionRate()>=80?GREEN:s.getCompletionRate()>=50?ORANGE:RED);
        bar.setBackground(new Color(229,231,235)); bar.setPreferredSize(new Dimension(0,18)); bar.setBorderPainted(false);
        JLabel sg = new JLabel("<html><i>"+s.getSuggestion()+"</i></html>"); sg.setFont(F_BODY); sg.setForeground(ACCENT);
        pcard.add(pl, BorderLayout.NORTH); pcard.add(bar, BorderLayout.CENTER); pcard.add(sg, BorderLayout.SOUTH);
        JPanel mcard = card("⚠️  Missed Tasks"); mcard.setLayout(new BorderLayout());
        JTextArea ta = new JTextArea(); ta.setFont(F_BODY); ta.setEditable(false); ta.setBackground(CARD_BG);
        List<Task> missed = manager.getMissedTasks();
        if (missed.isEmpty()) ta.setText("  🎉 No missed tasks!");
        else { StringBuilder sb = new StringBuilder(); missed.forEach(t -> sb.append("  • ").append(t.getId()).append("  ").append(t.getSubject()).append("  [Due: ").append(t.getDeadline().format(FMT)).append("]\n")); ta.setText(sb.toString()); }
        mcard.add(new JScrollPane(ta), BorderLayout.CENTER);
        JPanel bot = new JPanel(new GridLayout(1,2,14,0)); bot.setBackground(BODY_BG);
        bot.add(pcard); bot.add(mcard);
        p.add(metrics, BorderLayout.NORTH); p.add(bot, BorderLayout.CENTER);
        return p;
    }

    private JPanel bigNum(String lbl, String val, Color c) {
        JPanel p = new JPanel(new BorderLayout(0,4)); p.setBackground(CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(new RoundBorder(12,BORDER_C), new EmptyBorder(14,18,14,18)));
        JLabel v = new JLabel(val); v.setFont(new Font("Segoe UI", Font.BOLD, 28)); v.setForeground(c);
        JLabel l = new JLabel(lbl); l.setFont(F_SMALL); l.setForeground(TEXT_MUT);
        p.add(v, BorderLayout.CENTER); p.add(l, BorderLayout.SOUTH);
        return p;
    }

    // =========================================================================
    //  Dialogs
    // =========================================================================
    private void showAddTaskDlg() {
        JDialog dlg = new JDialog(this, "Add Study Task", true);
        dlg.setSize(420,360); dlg.setLocationRelativeTo(this);
        dlg.getContentPane().setBackground(CARD_BG);
        dlg.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD_BG); form.setBorder(new EmptyBorder(20,26,12,26));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(6,4,6,4); gc.fill = GridBagConstraints.HORIZONTAL;
        JTextField sub = fld("e.g. Mathematics");
        JTextField dl  = fld(LocalDateTime.now().plusHours(2).format(FMT));
        JTextField dur = fld("60");
        JTextField nt  = fld("Optional notes");
        addRow(form,gc,0,"Subject *",sub);
        addRow(form,gc,1,"Deadline (dd-MM-yyyy HH:mm) *",dl);
        addRow(form,gc,2,"Duration (minutes) *",dur);
        addRow(form,gc,3,"Notes",nt);
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,12));
        btn.setBackground(CARD_BG); btn.setBorder(new MatteBorder(1,0,0,0,BORDER_C));
        btn.add(pill("Cancel", TEXT_MUT, e -> dlg.dispose()));
        btn.add(pill("Add Task", ACCENT, e -> {
            try {
                String s = sub.getText().trim();
                if (s.isEmpty()) throw new IllegalArgumentException("Subject required.");
                LocalDateTime d = LocalDateTime.parse(dl.getText().trim(), FMT);
                int mins = Integer.parseInt(dur.getText().trim());
                manager.addStudyTask(s, d, mins, nt.getText().trim());
                refreshAll(); dlg.dispose(); toast("Task added ✅");
                if (soundEnabled) SoundPlayer.play(SoundPlayer.SoundType.SUCCESS);
            } catch (DateTimeParseException x) { err("Invalid date. Use: dd-MM-yyyy HH:mm"); }
            catch (NumberFormatException x)   { err("Duration must be a number."); }
            catch (IllegalArgumentException x){ err(x.getMessage()); }
        }));
        dlg.add(dlgHeader("📋  New Study Task"), BorderLayout.NORTH);
        dlg.add(form, BorderLayout.CENTER); dlg.add(btn, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    private void showAddReminderDlg() {
        JDialog dlg = new JDialog(this, "Add Health Reminder", true);
        dlg.setSize(420,300); dlg.setLocationRelativeTo(this);
        dlg.getContentPane().setBackground(CARD_BG); dlg.setLayout(new BorderLayout());
        JPanel form = new JPanel(new GridBagLayout()); form.setBackground(CARD_BG); form.setBorder(new EmptyBorder(20,26,12,26));
        GridBagConstraints gc = new GridBagConstraints(); gc.insets = new Insets(6,4,6,4); gc.fill = GridBagConstraints.HORIZONTAL;
        JComboBox<Reminder.ReminderType> typeBox = new JComboBox<>(Reminder.ReminderType.values()); typeBox.setFont(F_BODY);
        JTextField tm = fld(LocalDateTime.now().plusMinutes(30).format(FMT));
        JTextField nt = fld("Optional message");
        gc.gridx=0; gc.gridy=0; gc.weightx=0.35; form.add(lbl("Reminder Type"),gc);
        gc.gridx=1; gc.weightx=0.65; form.add(typeBox,gc);
        addRow(form,gc,1,"Time (dd-MM-yyyy HH:mm) *",tm);
        addRow(form,gc,2,"Notes / Message",nt);
        JPanel btn = new JPanel(new FlowLayout(FlowLayout.RIGHT,10,12));
        btn.setBackground(CARD_BG); btn.setBorder(new MatteBorder(1,0,0,0,BORDER_C));
        btn.add(pill("Cancel", TEXT_MUT, e -> dlg.dispose()));
        btn.add(pill("Add Reminder", ACCENT2, e -> {
            try {
                Reminder.ReminderType rt = (Reminder.ReminderType) typeBox.getSelectedItem();
                LocalDateTime t = LocalDateTime.parse(tm.getText().trim(), FMT);
                manager.addReminder(rt, t, nt.getText().trim());
                refreshAll(); dlg.dispose(); toast("Reminder set 🔔");
                if (soundEnabled) SoundPlayer.play(SoundPlayer.SoundType.SUCCESS);
            } catch (DateTimeParseException x) { err("Invalid date. Use: dd-MM-yyyy HH:mm"); }
        }));
        dlg.add(dlgHeader("🔔  New Health Reminder"), BorderLayout.NORTH);
        dlg.add(form, BorderLayout.CENTER); dlg.add(btn, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    // =========================================================================
    //  Notification Center
    // =========================================================================
    private void showNotifCenter() {
        JDialog dlg = new JDialog(this, "Notifications", false);
        dlg.setSize(460,420); dlg.setLocationRelativeTo(this);
        dlg.getContentPane().setBackground(CARD_BG); dlg.setLayout(new BorderLayout());
        dlg.add(dlgHeader("🔔  Upcoming & Due"), BorderLayout.NORTH);
        JPanel list = new JPanel(); list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
        list.setBackground(CARD_BG); list.setBorder(new EmptyBorder(10,10,10,10));
        LocalDateTime now = LocalDateTime.now();
        List<Task> soon = new ArrayList<>();
        for (Task t : manager.getTodaySchedule()) {
            long m = java.time.Duration.between(now, t.getDeadline()).toMinutes();
            if (!t.isCompleted() && m >= -120 && m <= 180) soon.add(t);
        }
        if (soon.isEmpty()) {
            JLabel empty = new JLabel("  ✅ Nothing due in the next 3 hours — you're good!");
            empty.setFont(F_BODY); empty.setForeground(TEXT_MUT); empty.setBorder(new EmptyBorder(20,12,20,12));
            list.add(empty);
        } else {
            for (Task t : soon) {
                long mins = java.time.Duration.between(now, t.getDeadline()).toMinutes();
                String when = mins < 0 ? "Overdue by " + Math.abs(mins) + " min" : mins == 0 ? "⚡ Due NOW" : "In " + mins + " min";
                Color dot = mins < 0 ? RED : mins <= 15 ? ORANGE : GREEN;
                JPanel row = new JPanel(new BorderLayout(10,0));
                row.setBackground(new Color(248,250,255));
                row.setBorder(BorderFactory.createCompoundBorder(new RoundBorder(8,BORDER_C), new EmptyBorder(10,14,10,14)));
                row.setMaximumSize(new Dimension(Integer.MAX_VALUE, 64));
                JPanel dotWrap = new JPanel(); dotWrap.setPreferredSize(new Dimension(8,8)); dotWrap.setBackground(dot);
                JPanel txtP = new JPanel(new GridLayout(2,1,0,2)); txtP.setBackground(new Color(248,250,255));
                JLabel name = new JLabel(t.getSubject()); name.setFont(F_LABEL);
                JLabel time = new JLabel(t.getDeadline().format(FMT) + "  •  " + when); time.setFont(F_SMALL); time.setForeground(dot);
                txtP.add(name); txtP.add(time);
                row.add(dotWrap, BorderLayout.WEST); row.add(txtP, BorderLayout.CENTER);
                list.add(row); list.add(Box.createVerticalStrut(6));
            }
        }
        JScrollPane sc = new JScrollPane(list); sc.setBorder(null);
        dlg.add(sc, BorderLayout.CENTER);
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT)); btnRow.setBackground(CARD_BG);
        btnRow.add(pill("Close", TEXT_MUT, e -> dlg.dispose()));
        dlg.add(btnRow, BorderLayout.SOUTH);
        dlg.setVisible(true);
    }

    // =========================================================================
    //  Notification Daemon — sound + popup at 30/15/5/0 min
    // =========================================================================
    private void startNotificationDaemon() {
        new Timer(true).scheduleAtFixedRate(new TimerTask() {
            public void run() {
                LocalDateTime now = LocalDateTime.now();
                for (Task t : manager.getTodaySchedule()) {
                    if (t.isCompleted()) continue;
                    long diff = java.time.Duration.between(now, t.getDeadline()).toMinutes();
                    int[] thresholds = {30, 15, 5, 0};
                    for (int thresh : thresholds) {
                        if (diff >= thresh - 1 && diff <= thresh + 1) {
                            String key = t.getId() + "@" + thresh;
                            if (!firedNotifs.contains(key)) {
                                firedNotifs.add(key);
                                String headline = thresh == 0
                                        ? "⏰ " + t.getSubject() + " — DUE NOW!"
                                        : "🔔 " + t.getSubject() + " in " + thresh + " minutes";
                                String sub = t.getNotes().isEmpty() ? t.getType() : t.getNotes();
                                Color accent = diff <= 0 ? RED : diff <= 5 ? ORANGE : ACCENT;

                                // Choose sound based on urgency
                                SoundPlayer.SoundType snd = diff <= 0
                                        ? SoundPlayer.SoundType.WARNING
                                        : diff <= 5
                                        ? SoundPlayer.SoundType.ALERT
                                        : SoundPlayer.SoundType.REMINDER;

                                SwingUtilities.invokeLater(() -> {
                                    if (soundEnabled) SoundPlayer.play(snd);
                                    popupNotif(headline, sub, accent);
                                });
                            }
                        }
                    }
                }
            }
        }, 10_000, 30_000);
    }

    private void popupNotif(String headline, String sub, Color accent) {
        JWindow popup = new JWindow(this);
        JPanel content = new JPanel(new BorderLayout(12,0));
        content.setBackground(SIDEBAR_BG);
        content.setBorder(BorderFactory.createCompoundBorder(
                new LineBorder(accent, 2), new EmptyBorder(14,16,14,16)));
        JPanel bar = new JPanel(); bar.setBackground(accent); bar.setPreferredSize(new Dimension(4,0));
        JPanel txt = new JPanel(new GridLayout(2,1,0,4)); txt.setBackground(SIDEBAR_BG);
        JLabel h = new JLabel(headline); h.setForeground(Color.WHITE); h.setFont(F_LABEL);
        JLabel s = new JLabel(sub);      s.setForeground(new Color(148,163,184)); s.setFont(F_SMALL);
        txt.add(h); txt.add(s);
        JButton x = new JButton("✕"); x.setForeground(new Color(148,163,184)); x.setBackground(SIDEBAR_BG);
        x.setBorderPainted(false); x.setFocusPainted(false); x.setFont(F_SMALL);
        x.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        content.add(bar, BorderLayout.WEST); content.add(txt, BorderLayout.CENTER); content.add(x, BorderLayout.EAST);
        popup.add(content); popup.setSize(370, 72);
        Dimension screen = Toolkit.getDefaultToolkit().getScreenSize();
        popup.setLocation(screen.width - 390, screen.height - 130);
        popup.setAlwaysOnTop(true); popup.setVisible(true);
        x.addActionListener(e -> popup.dispose());
        new Timer(true).schedule(new TimerTask(){ public void run(){ SwingUtilities.invokeLater(popup::dispose); }}, 7000);
    }

    // =========================================================================
    //  Toast
    // =========================================================================
    private void toast(String message) {
        JWindow t = new JWindow(this);
        JLabel l = new JLabel("  " + message + "  ");
        l.setFont(F_BODY); l.setForeground(Color.WHITE);
        l.setBackground(GREEN); l.setOpaque(true);
        l.setBorder(new EmptyBorder(9,16,9,16));
        t.add(l); t.pack();
        t.setLocation(getX()+getWidth()/2-t.getWidth()/2, getY()+getHeight()-70);
        t.setAlwaysOnTop(true); t.setVisible(true);
        new Timer(true).schedule(new TimerTask(){ public void run(){ SwingUtilities.invokeLater(t::dispose); }}, 2200);
    }

    // =========================================================================
    //  Table Actions
    // =========================================================================
    private void markDone(JTable tbl) {
        if (tbl == null) return;
        int row = tbl.getSelectedRow();
        if (row < 0) { err("Please select a row first."); return; }
        String id = (String) tbl.getModel().getValueAt(row, 0);
        if (manager.markComplete(id)) {
            refreshAll(); toast("Marked complete: " + id + " ✅");
            if (soundEnabled) SoundPlayer.play(SoundPlayer.SoundType.SUCCESS);
        } else err("Already marked as done.");
    }

    private void deleteRow(JTable tbl) {
        if (tbl == null) return;
        int row = tbl.getSelectedRow();
        if (row < 0) { err("Please select a row first."); return; }
        String id = (String) tbl.getModel().getValueAt(row, 0);
        if (JOptionPane.showConfirmDialog(this,"Delete "+id+"?","Confirm",JOptionPane.YES_NO_OPTION)==JOptionPane.YES_OPTION)
            if (manager.deleteTask(id)) { refreshAll(); toast("Deleted: "+id); }
    }

    // =========================================================================
    //  Refresh
    // =========================================================================
    private void refreshAll() {
        if (taskModel != null) {
            taskModel.setRowCount(0);
            for (Task t : manager.getAllTasks())
                taskModel.addRow(new Object[]{ t.getId(), t.getSubject(), t.getDeadline().format(FMT), t.getDurationMinutes()+" min", t.getNotes(), statusMark(t) });
        }
        if (remModel != null) {
            remModel.setRowCount(0);
            for (Task t : manager.getAllReminders())
                remModel.addRow(new Object[]{ t.getId(), t.getSubject(), t.getDeadline().format(FMT), t.getNotes(), statusMark(t) });
        }
        refreshScheduleTable();
        refreshBadge();
        if (aiPanel != null) aiPanel.setContext(manager.getAllTasks(), manager.getAllReminders());
    }

    private void refreshScheduleTable() {
        if (schedModel == null) return;
        schedModel.setRowCount(0);
        for (Task t : manager.getTodaySchedule())
            schedModel.addRow(new Object[]{ t.getDeadline().format(DateTimeFormatter.ofPattern("HH:mm")), t.getId(), t.getType(), t.getSubject(), t instanceof Reminder ? "—" : t.getDurationMinutes()+" min", t.getNotes(), statusMark(t) });
    }

    private void refreshBadge() {
        long due = manager.getTodaySchedule().stream()
                .filter(t -> !t.isCompleted())
                .filter(t -> {
                    long m = java.time.Duration.between(LocalDateTime.now(), t.getDeadline()).toMinutes();
                    return m >= 0 && m <= 30;
                }).count();
        notifBadge.setText(String.valueOf(due)); notifBadge.setVisible(due > 0);
    }

    private void startClock() {
        new Timer(true).scheduleAtFixedRate(new TimerTask() {
            public void run() {
                SwingUtilities.invokeLater(() -> {
                    clockLabel.setText(LocalDateTime.now().format(DateTimeFormatter.ofPattern("EEE HH:mm:ss")));
                    refreshBadge();
                });
            }
        }, 0, 1000);
    }

    // =========================================================================
    //  UI Helpers
    // =========================================================================
    private JPanel card(String title) {
        JPanel p = new JPanel(new BorderLayout(0,10)); p.setBackground(CARD_BG);
        p.setBorder(BorderFactory.createCompoundBorder(new RoundBorder(12,BORDER_C), new EmptyBorder(14,14,14,14)));
        JLabel h = new JLabel(title); h.setFont(F_LABEL); h.setForeground(TEXT_PRI);
        h.setBorder(BorderFactory.createCompoundBorder(new MatteBorder(0,0,1,0,BORDER_C), new EmptyBorder(0,0,8,0)));
        p.add(h, BorderLayout.NORTH); return p;
    }

    private JPanel dlgHeader(String title) {
        JPanel h = new JPanel(new FlowLayout(FlowLayout.LEFT,14,12));
        h.setBackground(new Color(248,249,255)); h.setBorder(new MatteBorder(0,0,1,0,BORDER_C));
        JLabel l = new JLabel(title); l.setFont(F_LABEL); l.setForeground(TEXT_PRI); h.add(l); return h;
    }

    private JTextField fld(String ph) {
        JTextField f = new JTextField(ph, 20); f.setFont(F_BODY); f.setForeground(TEXT_MUT);
        f.setBorder(BorderFactory.createCompoundBorder(new RoundBorder(6,BORDER_C), new EmptyBorder(6,10,6,10)));
        f.addFocusListener(new FocusAdapter() { public void focusGained(FocusEvent e) { if(f.getForeground()==TEXT_MUT){f.setText("");f.setForeground(TEXT_PRI);} }});
        return f;
    }

    private JLabel lbl(String t) { JLabel l = new JLabel(t); l.setFont(F_LABEL); l.setForeground(TEXT_MUT); return l; }

    private void addRow(JPanel p, GridBagConstraints gc, int row, String label, JComponent field) {
        gc.gridx=0; gc.gridy=row; gc.weightx=0.38; p.add(lbl(label),gc);
        gc.gridx=1; gc.weightx=0.62; p.add(field,gc);
    }

    private JButton pill(String text, Color bg, ActionListener al) {
        JButton b = new JButton(text);
        b.setFont(F_LABEL);
        b.setBackground(bg==TEXT_MUT ? new Color(243,244,246) : bg);
        b.setForeground(bg==TEXT_MUT ? TEXT_MUT : Color.WHITE);
        b.setFocusPainted(false); b.setBorderPainted(false);
        b.setBorder(new EmptyBorder(8,16,8,16));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); b.setOpaque(true);
        if (al!=null) b.addActionListener(al); return b;
    }

    private JTable styledTbl(DefaultTableModel m) {
        JTable t = new JTable(m); t.setRowHeight(34); t.setFont(F_BODY); t.setForeground(TEXT_PRI);
        t.setBackground(CARD_BG); t.setGridColor(BORDER_C);
        t.setShowHorizontalLines(true); t.setShowVerticalLines(false);
        t.setSelectionBackground(new Color(238,242,255)); t.setSelectionForeground(TEXT_PRI);
        t.setIntercellSpacing(new Dimension(0,1));
        JTableHeader h = t.getTableHeader(); h.setFont(F_LABEL); h.setBackground(new Color(248,249,255));
        h.setForeground(TEXT_MUT); h.setReorderingAllowed(false); h.setBorder(new MatteBorder(0,0,1,0,BORDER_C));
        return t;
    }

    private String statusMark(Task t) {
        if (t.isCompleted()) return "✅ Done";
        if (t.isMissed())    return "❌ Missed";
        return "⏳ Pending";
    }

    private void err(String m) { JOptionPane.showMessageDialog(this, m, "Error", JOptionPane.ERROR_MESSAGE); }

    // =========================================================================
    //  Rounded Border
    // =========================================================================
    static class RoundBorder implements Border {
        private final int r; private final Color c;
        RoundBorder(int r, Color c){this.r=r;this.c=c;}
        public Insets getBorderInsets(Component x){return new Insets(r/2,r/2,r/2,r/2);}
        public boolean isBorderOpaque(){return false;}
        public void paintBorder(Component x, Graphics g, int px, int py, int w, int h){
            Graphics2D g2=(Graphics2D)g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(c); g2.drawRoundRect(px,py,w-1,h-1,r*2,r*2); g2.dispose();
        }
    }
}
