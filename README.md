# 📚 Smart Study Planner + Health Reminder

A Java desktop application that helps students plan their study sessions and stay healthy by setting reminders for meals, water intake, sleep, and breaks — all in one place.

---

## 🧠 Problem Statement

Students often:
- Skip meals while studying
- Follow no structured study schedule
- Forget to hydrate or take breaks
- Lose track of how productive they've been

This leads to **poor health and low academic performance**. This app solves that by combining a study planner and a health reminder system in a single, easy-to-use desktop application.

---

## ✨ Features

### ✅ Core Features
| Feature | Description |
|---|---|
| Add Study Tasks | Create tasks with subject, deadline, duration, and notes |
| Health Reminders | Set reminders for 💧 Water, 🍽 Meals, 😴 Sleep, ☕ Breaks |
| Today's Schedule | View all tasks and reminders scheduled for today |
| Mark as Complete | Track which tasks you've finished |
| Save Data | All data is saved to a file and persists between app restarts |

### ⭐ Advanced Features
| Feature | Description |
|---|---|
| Productivity Tracker | Tracks total tasks added, completed, missed, and minutes studied |
| Missed Task Detection | Automatically flags overdue, uncompleted tasks |
| Smart Suggestions | Gives personalized feedback like "You studied less today 😅" |
| Live Clock | Real-time clock always visible in the header |
| Auto Reminder Popups | Notification popup when a reminder is due (checks every minute) |

---

## 🏗️ Project Structure

```
SmartStudyPlanner/
│
├── src/main/java/com/studyplanner/
│   ├── Main.java                        # Entry point
│   ├── model/
│   │   ├── Task.java                    # Base class (Study task)
│   │   ├── Reminder.java                # Extends Task (Health reminder)
│   │   └── ProductivityStats.java       # Tracks productivity metrics
│   ├── manager/
│   │   └── TaskManager.java             # CRUD, file I/O, queries
│   └── ui/
│       └── MainFrame.java               # Swing GUI
│
├── data/
│   └── tasks.txt                        # Auto-generated save file
│
└── README.md
```

---

## 🔑 OOP Concepts Used

| Concept | Where |
|---|---|
| **Classes & Objects** | `Task`, `Reminder`, `ProductivityStats`, `TaskManager` |
| **Inheritance** | `Reminder` extends `Task` |
| **Polymorphism** | `getType()` and `toString()` overridden in `Reminder`; `List<Task>` holds both types |
| **Encapsulation** | All fields are `private`/`protected` with getters/setters |
| **Abstraction** | `TaskManager` hides file I/O complexity from the UI layer |

---

## 🛠️ How to Set Up and Run

### Requirements
- Java 11 or higher (JDK)
- Any IDE: IntelliJ IDEA, Eclipse, or VS Code with Java Extension Pack

### Steps

**Option 1 — Using an IDE**
1. Clone or download this repository
2. Open the project in your IDE
3. Navigate to `src/main/java/com/studyplanner/Main.java`
4. Right-click → **Run**

**Option 2 — Command Line**
```bash
# 1. Clone the repo
git clone https://github.com/YOUR_USERNAME/SmartStudyPlanner.git
cd SmartStudyPlanner

# 2. Compile all Java files
find src -name "*.java" > sources.txt
javac -d out @sources.txt

# 3. Run the application
java -cp out com.studyplanner.Main
```

> 💡 On first run, a `data/` folder is created automatically. Your tasks are saved there.

---

## 🖥️ How to Use

### Adding a Study Task
1. Go to the **📋 Study Tasks** tab
2. Click **➕ Add Task**
3. Fill in: Subject, Deadline (`dd-MM-yyyy HH:mm`), Duration (minutes), Notes
4. Click OK — your task is saved instantly

### Adding a Health Reminder
1. Go to the **🔔 Health Reminders** tab
2. Click **➕ Add Reminder**
3. Choose type: Water / Meal / Sleep / Break
4. Set the time and any notes

### Viewing Today's Schedule
- Go to the **📅 Today's Schedule** tab and click **🔄 Refresh**
- All tasks and reminders due today will appear in time order

### Tracking Productivity
- Go to the **📊 Productivity** tab
- See your completion rate and get a personalized suggestion
- Click **⚠️ View Missed Tasks** to see what you skipped

---

## 💾 Data Persistence

All data is saved to `data/tasks.txt` in a pipe-separated format:
```
COUNTER=5
T001|Study|Mathematics|25-06-2025 09:00|60|false|Chapter 3 revision
R001|Reminder|WATER|25-06-2025 10:00|0|false|Drink a full glass
```
The file is automatically loaded when the app starts and saved after every change.

---

## 📸 Screenshots

> *(Add screenshots of your app here after running it)*

---

## 👤 Author

- **Name:** [Your Name]
- **Roll No:** [Your Roll Number]
- **Course:** Programming in Java
- **Institution:** [Your Institution]
