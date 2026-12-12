# PulseSched | AI Behavioral Daily Task Scheduler

An intelligent daily routine task scheduling application built with a **pure Java backend** (Spring Boot 3.3.5 / Java 17+) and **SQLite persistence**, featuring a clean light Swiss-editorial Web UI, multi-user profiles, a Pomodoro focus timer, Weekly Analytics, and an expandable Voice-enabled AI Copilot.

---

## ✨ Key Features

- **Multi-User SQLite Vault (`taskplanner.db`)**: Isolated per-user profiles with registration, session cookies, routine anchors, tasks, subtasks, and Pomodoro focus history persisted across restarts.
- **Floating PulseSched AI Copilot + Voice Input**: Bottom-right circular launcher (or shortcut `/`) supporting typed or Web Speech voice commands (`"Add prepare deck 45 min high priority"`, `"Schedule my tasks"`, `"Move X to 15:30"`, `"Move overflow to tomorrow"`, `"Find 60 minutes"`, `"Undo"`).
- **Dual AI Scheduling Engine**:
  - **Local Ollama LLM Integration**: Connects to local open-source models (`llama3.2`, `mistral`, `gemma2`, `qwen2.5`) for natural-language planning and schedule reasoning.
  - **Pure Java Circadian Heuristics (Offline Fallback)**: Constraint-satisfaction scheduler and natural-language parser that runs 100% offline with zero cloud cost.
- **Circadian Energy Matching & Habit Drift**: Matches cognitive load to your peak focus curve, applies Bayesian duration multipliers from completion feedback, and detects routine drift.
- **Pomodoro Focus Sidebar & Desktop Alerts**: Linked task timer (`Focus`, `Short break`, `Long break`) syncing completed intervals to SQLite `Productivity` stats.
- **Direct Task Editing, Subtasks & Weekly Analytics**: Full task editor modal (`✎ Edit`), step checklists, 1-click overflow roll-forward to tomorrow, 7-day analytics tab, and `.ics` calendar export.
- **Keyboard Shortcuts**: `N` (new task), `/` (toggle Copilot), `P` (start/pause Pomodoro).

---

## 📋 Prerequisites

1. **Java Development Kit (JDK) 17 or higher** (`java -version`)
2. **Apache Maven 3.8+** (`mvn -version`) *(optional if running the pre-built `target/task-planner-1.0.0.jar`)*
3. **Optional — Ollama** (for local LLM inference; the app automatically falls back to the pure Java Behavioral Engine if Ollama is not running)

---

## 🚀 How to Run on Different Operating Systems

### 🍎 macOS (Apple Silicon / Intel)

1. **Install Java & Maven** (if not installed):
   ```bash
   brew install openjdk maven
   ```
   *(If Homebrew's OpenJDK is keg-only, add it to your environment or let `./run.sh` pick `/opt/homebrew/opt/openjdk` automatically.)*

2. **Start with the helper script**:
   ```bash
   chmod +x run.sh
   ./run.sh
   ```
   Or build and run directly with Maven / Java:
   ```bash
   export JAVA_HOME=/opt/homebrew/opt/openjdk
   mvn clean package
   java -jar target/task-planner-1.0.0.jar
   ```
   *(Note: If you want to use the repository's local `.m2/repository` cache, append `-Dmaven.repo.local=".m2/repository"` to `mvn` commands.)*

3. **Open in Browser**: Visit **[http://localhost:8080](http://localhost:8080)**.

---

### 🪟 Windows (PowerShell & Command Prompt)

1. **Install Java 17+ & Maven**:
   Using `winget` in PowerShell or Command Prompt:
   ```powershell
   winget install EclipseAdoptium.Temurin.17.JDK
   winget install Apache.Maven
   ```
   Restart your terminal so `java` and `mvn` are added to `PATH`, then verify:
   ```powershell
   java -version
   mvn -version
   ```
   *(If `JAVA_HOME` is not set automatically, set it to your JDK install folder, e.g. `setx JAVA_HOME "C:\Program Files\Eclipse Adoptium\jdk-17..."` and open a new terminal.)*

2. **Clone / Open the project folder**:
   ```powershell
   cd "path\to\task planner"
   ```

3. **Build and Run the Application**:

   - **Option A — PowerShell**:
     ```powershell
     mvn clean package "-Dmaven.repo.local=.m2\repository"
     java -jar target\task-planner-1.0.0.jar
     ```
     Or run directly via Maven without packaging first:
     ```powershell
     mvn spring-boot:run "-Dmaven.repo.local=.m2\repository"
     ```

   - **Option B — Command Prompt (`cmd.exe`)**:
     ```bat
     mvn clean package -Dmaven.repo.local=.m2\repository
     java -jar target\task-planner-1.0.0.jar
     ```
     Or run directly via Maven:
     ```bat
     mvn spring-boot:run -Dmaven.repo.local=.m2\repository
     ```

4. **Open in Browser**: Visit **[http://localhost:8080](http://localhost:8080)**. *(If already packaged into `target\task-planner-1.0.0.jar`, you only need `java -jar target\task-planner-1.0.0.jar` on future launches.)*

---

### 🐧 Linux (Ubuntu / Debian / Fedora)

1. **Install Java 17+ & Maven**:
   - **Ubuntu / Debian**:
     ```bash
     sudo apt update && sudo apt install -y openjdk-17-jdk maven
     ```
   - **Fedora**:
     ```bash
     sudo dnf install -y java-17-openjdk-devel maven
     ```

2. **Build and Run**:
   ```bash
   mvn clean package -Dmaven.repo.local=".m2/repository"
   java -jar target/task-planner-1.0.0.jar
   ```
   Or directly with Maven:
   ```bash
   mvn spring-boot:run -Dmaven.repo.local=".m2/repository"
   ```

3. **Open in Browser**: Visit **[http://localhost:8080](http://localhost:8080)**.

---

## 🤖 Optional: Running Local Open-Source AI Models (Ollama)

PulseSched runs immediately offline using pure Java heuristics. To enable local neural scheduling & conversational NLU via **Ollama**:

1. **Install Ollama**:
   - **macOS**: `brew install ollama`
   - **Windows**: `winget install Ollama.Ollama` (or download from [ollama.com](https://ollama.com))
   - **Linux**: `curl -fsSL https://ollama.com/install.sh | sh`
2. **Start Ollama & pull a model**:
   ```bash
   ollama serve
   ollama run llama3.2
   ```
   *(You can also configure models such as `mistral`, `gemma2`, or `qwen2.5` inside **Settings** at `http://localhost:8080`.)*

The Java backend automatically detects Ollama at `http://localhost:11434`.

---

## 📁 Ingesting Past Routines

Paste notes or upload files from `sample-routines/` in the **Learn your past routine** panel:
1. **CSV** (`sample-routines/weekly_routine.csv`)
2. **JSON** (`sample-routines/developer_routine.json`)
3. **iCalendar** (`sample-routines/calendar_export.ics`)
4. **Natural Text Notes** (`sample-routines/freeform_notes.txt`)

---

## 🔌 REST API Endpoints

| Method | Endpoint | Auth | Description |
|---|---|---|---|
| `POST` | `/api/auth/register` / `login` / `logout` | Public | User profile auth & SQLite session cookies |
| `GET` | `/api/auth/me` | Session | Check current signed-in user |
| `GET` | `/api/tasks/day?date=YYYY-MM-DD` | Required | Get tasks & timeline for a date |
| `POST` / `PUT` / `DELETE` | `/api/tasks`, `/api/tasks/{id}` | Required | Create, edit (with subtasks), or delete tasks |
| `POST` | `/api/tasks/schedule` | Required | Run AI circadian scheduling for a date |
| `POST` | `/api/tasks/rollover?date=YYYY-MM-DD` | Required | Move overflow/unscheduled tasks to tomorrow |
| `POST` | `/api/tasks/pomodoro` | Required | Log completed Pomodoro focus minutes to SQLite |
| `POST` | `/api/tasks/feedback` | Required | Log actual minutes & adapt velocity multipliers |
| `GET` | `/api/routine/anchors` / `POST` / `DELETE` | Required | Manage recurring routine anchors |
| `POST` | `/api/routine/upload` | Required | Extract anchors & circadian cues from CSV/JSON/ICS/Text |
| `GET` | `/api/routine/profile` / `PUT` | Required | Read or update wake/sleep/chronotype profile |
| `GET` | `/api/routine/drift` & `/analytics?days=7` | Required | Habit Drift report & 7-day SQLite analytics |
| `GET` | `/api/calendar/export.ics` | Required | Download RFC 5545 `.ics` calendar feed |
| `GET` | `/api/ai/status` | Public | Check Ollama availability & active model |
| `POST` | `/api/ai/chat` / `/api/ai/undo` / `/api/ai/config` | Required | Execute Copilot commands, undo last action, or update AI config |

---

## 🧪 Running Unit Tests

- **macOS / Linux**:
  ```bash
  mvn test -Dmaven.repo.local=".m2/repository"
  ```
- **Windows (PowerShell)**:
  ```powershell
  mvn test "-Dmaven.repo.local=.m2\repository"
  ```
- **Windows (Command Prompt)**:
  ```bat
  mvn test -Dmaven.repo.local=.m2\repository
  ```

---

## 🛠️ Troubleshooting

- **Port `8080` is already in use**:
  - **macOS / Linux**:
    ```bash
    lsof -ti :8080 | xargs kill -9
    ```
  - **Windows (Command Prompt / PowerShell)**:
    ```bat
    netstat -ano | findstr :8080
    taskkill /PID <PID_NUMBER> /F
    ```
  - Alternatively, run on a different port:
    ```bash
    java -jar target/task-planner-1.0.0.jar --server.port=8081
    ```
- **Voice Input Microphone**: Browser speech-to-text requires microphone permission and works best in Chrome, Edge, or Safari over `http://localhost:8080` or HTTPS.
- **Database Storage**: User data is stored locally in `taskplanner.db` inside the project working directory and persists across server restarts.
