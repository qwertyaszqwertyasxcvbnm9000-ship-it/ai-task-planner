package com.taskplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskplanner.model.Enums;
import com.taskplanner.model.RoutineAnchor;
import com.taskplanner.model.Task;
import com.taskplanner.model.UserAccount;
import com.taskplanner.model.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.*;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

/**
 * SQLite persistence service backed by taskplanner.db.
 * Supports multi-user accounts, persistent auth sessions, and isolated
 * tasks, schedules, productivity summaries, routine anchors, and learned profiles per user_id.
 */
@Service
public class SqliteStorageService {

    private static final Logger log = LoggerFactory.getLogger(SqliteStorageService.class);
    private static final String DEFAULT_USERNAME = "default";

    private final String jdbcUrl;
    private final ObjectMapper objectMapper;
    private final int defaultUserId;

    public SqliteStorageService(
            ObjectMapper objectMapper,
            @Value("${app.db.path:taskplanner.db}") String dbPathStr) {
        this.objectMapper = objectMapper;
        Path dbPath = Paths.get(dbPathStr).toAbsolutePath();
        try {
            if (dbPath.getParent() != null && !Files.exists(dbPath.getParent())) {
                Files.createDirectories(dbPath.getParent());
            }
        } catch (Exception e) {
            log.warn("Could not create database parent directory {}: {}", dbPath.getParent(), e.getMessage());
        }
        this.jdbcUrl = "jdbc:sqlite:" + dbPath;
        this.defaultUserId = initSchemaAndDefaultUser();
        log.info("SQLite persistence initialized at {} (default user_id={})", dbPath, defaultUserId);
    }

    public int getDefaultUserId() {
        return defaultUserId;
    }

    private Connection getConnection() throws SQLException {
        Connection conn = DriverManager.getConnection(jdbcUrl);
        try (Statement st = conn.createStatement()) {
            st.execute("PRAGMA foreign_keys = ON");
            st.execute("PRAGMA busy_timeout = 5000");
        }
        return conn;
    }

    private int initSchemaAndDefaultUser() {
        try (Connection conn = getConnection(); Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS "User" (
                    user_id       INTEGER PRIMARY KEY AUTOINCREMENT,
                    username      TEXT NOT NULL UNIQUE,
                    email         TEXT NOT NULL UNIQUE,
                    password_hash TEXT NOT NULL,
                    full_name     TEXT,
                    created_at    TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS Task (
                    task_id           INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id           INTEGER NOT NULL,
                    title             TEXT NOT NULL,
                    description       TEXT,
                    priority          TEXT NOT NULL DEFAULT 'Medium'
                                      CHECK (priority IN ('Low','Medium','High')),
                    status            TEXT NOT NULL DEFAULT 'Pending'
                                      CHECK (status IN ('Pending','In Progress','Completed')),
                    due_date          TEXT,
                    estimated_minutes INTEGER CHECK (estimated_minutes IS NULL OR estimated_minutes > 0),
                    created_at        TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    completed_at      TEXT,
                    FOREIGN KEY (user_id) REFERENCES "User"(user_id)
                        ON DELETE CASCADE ON UPDATE CASCADE
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS Schedule (
                    schedule_id    INTEGER PRIMARY KEY AUTOINCREMENT,
                    task_id        INTEGER NOT NULL,
                    scheduled_date TEXT NOT NULL,
                    start_time     TEXT NOT NULL,
                    end_time       TEXT NOT NULL,
                    is_completed   INTEGER NOT NULL DEFAULT 0 CHECK (is_completed IN (0,1)),
                    FOREIGN KEY (task_id) REFERENCES Task(task_id)
                        ON DELETE CASCADE ON UPDATE CASCADE,
                    CHECK (end_time > start_time)
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS Productivity (
                    productivity_id    INTEGER PRIMARY KEY AUTOINCREMENT,
                    user_id            INTEGER NOT NULL,
                    record_date        TEXT NOT NULL,
                    tasks_completed    INTEGER NOT NULL DEFAULT 0,
                    tasks_pending      INTEGER NOT NULL DEFAULT 0,
                    focus_minutes      INTEGER NOT NULL DEFAULT 0,
                    pomodoro_minutes   INTEGER NOT NULL DEFAULT 0,
                    pomodoro_sessions  INTEGER NOT NULL DEFAULT 0,
                    productivity_score REAL CHECK (productivity_score BETWEEN 0 AND 100),
                    FOREIGN KEY (user_id) REFERENCES "User"(user_id)
                        ON DELETE CASCADE ON UPDATE CASCADE,
                    UNIQUE (user_id, record_date)
                )
                """);

            st.execute("CREATE INDEX IF NOT EXISTS idx_task_user ON Task(user_id)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_schedule_task ON Schedule(task_id)");
            st.execute("CREATE INDEX IF NOT EXISTS idx_prod_user_date ON Productivity(user_id, record_date)");

            st.execute("""
                CREATE TABLE IF NOT EXISTS TaskMetadata (
                    task_uuid         TEXT PRIMARY KEY,
                    task_id           INTEGER NOT NULL UNIQUE,
                    category          TEXT,
                    energy_demand     TEXT,
                    app_status        TEXT,
                    actual_minutes    INTEGER,
                    actual_start_time TEXT,
                    actual_end_time   TEXT,
                    feedback_rating   TEXT,
                    feedback_notes    TEXT,
                    reasoning         TEXT,
                    subtasks_json     TEXT,
                    FOREIGN KEY (task_id) REFERENCES Task(task_id)
                        ON DELETE CASCADE ON UPDATE CASCADE
                )
                """);

            // Safe additive column migrations for existing taskplanner.db databases
            addColumnIfMissing(st, "ALTER TABLE Productivity ADD COLUMN pomodoro_minutes INTEGER NOT NULL DEFAULT 0");
            addColumnIfMissing(st, "ALTER TABLE Productivity ADD COLUMN pomodoro_sessions INTEGER NOT NULL DEFAULT 0");
            addColumnIfMissing(st, "ALTER TABLE TaskMetadata ADD COLUMN subtasks_json TEXT");

            st.execute("""
                CREATE TABLE IF NOT EXISTS RoutineAnchor (
                    anchor_id    TEXT PRIMARY KEY,
                    user_id      INTEGER NOT NULL,
                    name         TEXT NOT NULL,
                    category     TEXT,
                    start_time   TEXT NOT NULL,
                    end_time     TEXT NOT NULL,
                    flexible     INTEGER NOT NULL DEFAULT 0,
                    days_of_week TEXT,
                    notes        TEXT,
                    FOREIGN KEY (user_id) REFERENCES "User"(user_id)
                        ON DELETE CASCADE ON UPDATE CASCADE
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS BehavioralProfile (
                    user_id      INTEGER PRIMARY KEY,
                    profile_json TEXT NOT NULL,
                    updated_at   TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES "User"(user_id)
                        ON DELETE CASCADE ON UPDATE CASCADE
                )
                """);

            st.execute("""
                CREATE TABLE IF NOT EXISTS AuthSession (
                    token      TEXT PRIMARY KEY,
                    user_id    INTEGER NOT NULL,
                    created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP,
                    FOREIGN KEY (user_id) REFERENCES "User"(user_id)
                        ON DELETE CASCADE ON UPDATE CASCADE
                )
                """);

            st.executeUpdate(
                "INSERT OR IGNORE INTO \"User\" (username, email, password_hash, full_name) " +
                "VALUES ('" + DEFAULT_USERNAME + "', 'default@pulsesched.local', 'local-user', 'Default User')"
            );

            try (PreparedStatement ps = conn.prepareStatement("SELECT user_id FROM \"User\" WHERE username = ?")) {
                ps.setString(1, DEFAULT_USERNAME);
                try (ResultSet rs = ps.executeQuery()) {
                    if (rs.next()) {
                        return rs.getInt(1);
                    }
                }
            }
            throw new IllegalStateException("Failed to resolve default SQLite user_id");
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to initialize SQLite database", e);
        }
    }

    // ---------- USER & SESSION OPERATIONS ----------

    public synchronized Optional<UserAccount> findUserByIdentifier(String identifier) {
        if (identifier == null || identifier.isBlank()) return Optional.empty();
        String trimmed = identifier.trim();
        String sql = """
            SELECT user_id, username, email, password_hash, full_name, created_at
            FROM "User"
            WHERE LOWER(username) = LOWER(?) OR LOWER(email) = LOWER(?)
            LIMIT 1
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, trimmed);
            ps.setString(2, trimmed);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Failed to query user by identifier {}: {}", identifier, e.getMessage());
        }
        return Optional.empty();
    }

    public synchronized Optional<UserAccount> findUserById(int userId) {
        String sql = "SELECT user_id, username, email, password_hash, full_name, created_at FROM \"User\" WHERE user_id = ?";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Failed to query user {}: {}", userId, e.getMessage());
        }
        return Optional.empty();
    }

    public synchronized UserAccount createUser(String username, String email, String fullName, String passwordHash) throws SQLException {
        String sql = "INSERT INTO \"User\" (username, email, password_hash, full_name) VALUES (?, ?, ?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setString(1, username.trim());
            ps.setString(2, email.trim());
            ps.setString(3, passwordHash);
            ps.setString(4, fullName != null && !fullName.isBlank() ? fullName.trim() : username.trim());
            ps.executeUpdate();
            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) {
                    int newId = keys.getInt(1);
                    return findUserById(newId).orElseThrow(() -> new SQLException("Created user missing"));
                }
            }
        }
        throw new SQLException("Creating user failed: no ID returned");
    }

    public synchronized void createSession(String token, int userId) {
        String sql = "INSERT INTO AuthSession (token, user_id) VALUES (?, ?)";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token);
            ps.setInt(2, userId);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to create session: {}", e.getMessage());
        }
    }

    public synchronized Optional<UserAccount> findUserBySessionToken(String token) {
        if (token == null || token.isBlank()) return Optional.empty();
        String sql = """
            SELECT u.user_id, u.username, u.email, u.password_hash, u.full_name, u.created_at
            FROM AuthSession s
            JOIN "User" u ON u.user_id = s.user_id
            WHERE s.token = ?
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, token.trim());
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return Optional.of(mapUser(rs));
                }
            }
        } catch (SQLException e) {
            log.error("Failed to validate session token: {}", e.getMessage());
        }
        return Optional.empty();
    }

    public synchronized void deleteSession(String token) {
        if (token == null || token.isBlank()) return;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM AuthSession WHERE token = ?")) {
            ps.setString(1, token.trim());
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to delete session: {}", e.getMessage());
        }
    }

    private UserAccount mapUser(ResultSet rs) throws SQLException {
        return new UserAccount(
                rs.getInt("user_id"),
                rs.getString("username"),
                rs.getString("email"),
                rs.getString("full_name"),
                rs.getString("password_hash"),
                rs.getString("created_at")
        );
    }

    // ---------- PROFILE & ANCHOR OPERATIONS ----------

    public synchronized boolean isInitialized(int userId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM BehavioralProfile WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check initialization state", e);
        }
    }

    public synchronized boolean isInitialized() {
        return isInitialized(defaultUserId);
    }

    public synchronized boolean hasAnyTasks(int userId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT 1 FROM Task WHERE user_id = ? LIMIT 1")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        } catch (SQLException e) {
            throw new IllegalStateException("Failed to check existing tasks", e);
        }
    }

    public synchronized boolean hasAnyTasks() {
        return hasAnyTasks(defaultUserId);
    }

    public synchronized UserProfile loadProfile(int userId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("SELECT profile_json FROM BehavioralProfile WHERE user_id = ?")) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return objectMapper.readValue(rs.getString("profile_json"), UserProfile.class);
                }
            }
        } catch (Exception e) {
            log.warn("Could not load BehavioralProfile for user {}: {}", userId, e.getMessage());
        }
        return null;
    }

    public synchronized UserProfile loadProfile() {
        return loadProfile(defaultUserId);
    }

    public synchronized void saveProfile(int userId, UserProfile profile) {
        if (profile == null) return;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("""
                 INSERT INTO BehavioralProfile (user_id, profile_json, updated_at)
                 VALUES (?, ?, CURRENT_TIMESTAMP)
                 ON CONFLICT(user_id) DO UPDATE SET
                     profile_json = excluded.profile_json,
                     updated_at = CURRENT_TIMESTAMP
                 """)) {
            ps.setInt(1, userId);
            ps.setString(2, objectMapper.writeValueAsString(profile));
            ps.executeUpdate();
        } catch (Exception e) {
            log.error("Failed to save BehavioralProfile for user {}: {}", userId, e.getMessage());
        }
    }

    public synchronized void saveProfile(UserProfile profile) {
        saveProfile(defaultUserId, profile);
    }

    public synchronized List<RoutineAnchor> loadAnchors(int userId) {
        List<RoutineAnchor> list = new ArrayList<>();
        String sql = "SELECT * FROM RoutineAnchor WHERE user_id = ? ORDER BY start_time";
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    RoutineAnchor anchor = new RoutineAnchor();
                    anchor.setId(rs.getString("anchor_id"));
                    anchor.setName(rs.getString("name"));
                    anchor.setCategory(parseEnum(Enums.TaskCategory.class, rs.getString("category"), Enums.TaskCategory.REST_LEISURE));
                    anchor.setStartTime(LocalTime.parse(rs.getString("start_time")));
                    anchor.setEndTime(LocalTime.parse(rs.getString("end_time")));
                    anchor.setFlexible(rs.getInt("flexible") == 1);
                    anchor.setNotes(rs.getString("notes"));

                    String daysStr = rs.getString("days_of_week");
                    if (daysStr != null && !daysStr.isBlank()) {
                        Set<DayOfWeek> days = new HashSet<>();
                        for (String token : daysStr.split(",")) {
                            if (!token.isBlank()) {
                                days.add(DayOfWeek.valueOf(token.trim()));
                            }
                        }
                        anchor.setDaysOfWeek(days);
                    }
                    list.add(anchor);
                }
            }
        } catch (Exception e) {
            log.error("Failed to load RoutineAnchors for user {}: {}", userId, e.getMessage());
        }
        return list;
    }

    public synchronized List<RoutineAnchor> loadAnchors() {
        return loadAnchors(defaultUserId);
    }

    public synchronized void saveAnchor(int userId, RoutineAnchor anchor) {
        String sql = """
            INSERT INTO RoutineAnchor (anchor_id, user_id, name, category, start_time, end_time, flexible, days_of_week, notes)
            VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(anchor_id) DO UPDATE SET
                name = excluded.name,
                category = excluded.category,
                start_time = excluded.start_time,
                end_time = excluded.end_time,
                flexible = excluded.flexible,
                days_of_week = excluded.days_of_week,
                notes = excluded.notes
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            bindAnchor(ps, userId, anchor);
            ps.executeUpdate();
        } catch (SQLException e) {
            log.error("Failed to save RoutineAnchor {}: {}", anchor.getId(), e.getMessage());
        }
    }

    public synchronized boolean deleteAnchor(int userId, String anchorId) {
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement("DELETE FROM RoutineAnchor WHERE anchor_id = ? AND user_id = ?")) {
            ps.setString(1, anchorId);
            ps.setInt(2, userId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            log.error("Failed to delete RoutineAnchor {}: {}", anchorId, e.getMessage());
            return false;
        }
    }

    public synchronized void replaceAllAnchors(int userId, Collection<RoutineAnchor> anchors) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement del = conn.prepareStatement("DELETE FROM RoutineAnchor WHERE user_id = ?")) {
                    del.setInt(1, userId);
                    del.executeUpdate();
                }
                if (anchors != null && !anchors.isEmpty()) {
                    String sql = """
                        INSERT INTO RoutineAnchor (anchor_id, user_id, name, category, start_time, end_time, flexible, days_of_week, notes)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """;
                    try (PreparedStatement ps = conn.prepareStatement(sql)) {
                        for (RoutineAnchor anchor : anchors) {
                            bindAnchor(ps, userId, anchor);
                            ps.addBatch();
                        }
                        ps.executeBatch();
                    }
                }
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            log.error("Failed to replace RoutineAnchors for user {}: {}", userId, e.getMessage());
        }
    }

    private void bindAnchor(PreparedStatement ps, int userId, RoutineAnchor anchor) throws SQLException {
        ps.setString(1, anchor.getId());
        ps.setInt(2, userId);
        ps.setString(3, anchor.getName());
        ps.setString(4, anchor.getCategory() != null ? anchor.getCategory().name() : Enums.TaskCategory.REST_LEISURE.name());
        ps.setString(5, anchor.getStartTime().toString());
        ps.setString(6, anchor.getEndTime().toString());
        ps.setInt(7, anchor.isFlexible() ? 1 : 0);
        ps.setString(8, serializeDays(anchor.getDaysOfWeek()));
        ps.setString(9, anchor.getNotes());
    }

    // ---------- TASK, SCHEDULE & PRODUCTIVITY OPERATIONS ----------

    public synchronized List<Task> loadAllTasks(int userId) {
        List<Task> tasks = new ArrayList<>();
        String sql = """
            SELECT t.task_id, t.title, t.description, t.priority, t.status, t.due_date, t.estimated_minutes,
                   m.task_uuid, m.category, m.energy_demand, m.app_status, m.actual_minutes,
                   m.actual_start_time, m.actual_end_time, m.feedback_rating, m.feedback_notes, m.reasoning,
                   m.subtasks_json,
                   s.scheduled_date AS sched_date, s.start_time AS sched_start, s.end_time AS sched_end
            FROM Task t
            LEFT JOIN TaskMetadata m ON m.task_id = t.task_id
            LEFT JOIN Schedule s ON s.task_id = t.task_id
            WHERE t.user_id = ?
            ORDER BY COALESCE(s.scheduled_date, t.due_date), s.start_time, t.task_id
            """;

        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Task task = new Task();
                    String uuid = rs.getString("task_uuid");
                    task.setId(uuid != null ? uuid : "db-" + rs.getInt("task_id"));
                    task.setTitle(rs.getString("title"));
                    task.setDescription(rs.getString("description"));
                    task.setPriority(mapPriorityFromDb(rs.getString("priority")));

                    String appStatus = rs.getString("app_status");
                    if (appStatus != null) {
                        task.setStatus(parseEnum(Enums.TaskStatus.class, appStatus, Enums.TaskStatus.PENDING));
                    } else {
                        task.setStatus(mapStatusFromDb(rs.getString("status")));
                    }

                    Enums.TaskCategory category = parseEnum(Enums.TaskCategory.class, rs.getString("category"), Enums.TaskCategory.DEEP_WORK);
                    task.setCategory(category);
                    task.setEnergyDemand(parseEnum(Enums.EnergyDemand.class, rs.getString("energy_demand"), category.getTypicalEnergy()));

                    int est = rs.getInt("estimated_minutes");
                    task.setEstimatedMinutes(rs.wasNull() ? 45 : est);

                    int act = rs.getInt("actual_minutes");
                    task.setActualMinutes(rs.wasNull() ? null : act);

                    String schedDate = rs.getString("sched_date");
                    String dueDate = rs.getString("due_date");
                    if (schedDate != null && !schedDate.isBlank()) {
                        task.setScheduledDate(LocalDate.parse(schedDate));
                    } else if (dueDate != null && !dueDate.isBlank()) {
                        task.setScheduledDate(LocalDate.parse(dueDate));
                    }

                    task.setScheduledStartTime(parseTimeOrNull(rs.getString("sched_start")));
                    task.setScheduledEndTime(parseTimeOrNull(rs.getString("sched_end")));
                    task.setActualStartTime(parseTimeOrNull(rs.getString("actual_start_time")));
                    task.setActualEndTime(parseTimeOrNull(rs.getString("actual_end_time")));

                    String fbRating = rs.getString("feedback_rating");
                    if (fbRating != null && !fbRating.isBlank()) {
                        task.setFeedbackRating(parseEnum(Enums.FeedbackRating.class, fbRating, null));
                    }
                    task.setFeedbackNotes(rs.getString("feedback_notes"));
                    task.setReasoning(rs.getString("reasoning"));
                    String subJson = rs.getString("subtasks_json");
                    if (subJson != null && !subJson.isBlank()) {
                        try {
                            List<Task.SubTask> subs = objectMapper.readValue(
                                    subJson,
                                    objectMapper.getTypeFactory().constructCollectionType(List.class, Task.SubTask.class)
                            );
                            task.setSubtasks(subs);
                        } catch (Exception ignored) {}
                    }
                    tasks.add(task);
                }
            }
        } catch (Exception e) {
            log.error("Failed to load tasks for user {}: {}", userId, e.getMessage());
        }
        return tasks;
    }

    public synchronized List<Task> loadAllTasks() {
        return loadAllTasks(defaultUserId);
    }

    public synchronized void saveTask(int userId, Task task) {
        saveTasks(userId, Collections.singletonList(task));
    }

    public synchronized void saveTasks(int userId, Collection<Task> tasks) {
        if (tasks == null || tasks.isEmpty()) return;
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            Set<LocalDate> touchedDates = new HashSet<>();
            try {
                for (Task task : tasks) {
                    upsertTaskInternal(conn, userId, task);
                    if (task.getScheduledDate() != null) {
                        touchedDates.add(task.getScheduledDate());
                    }
                }
                for (LocalDate date : touchedDates) {
                    refreshProductivityForDate(conn, userId, date);
                }
                conn.commit();
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        } catch (Exception e) {
            log.error("Failed to save tasks for user {}: {}", userId, e.getMessage());
        }
    }

    public synchronized boolean deleteTask(int userId, String taskUuid, LocalDate affectedDate) {
        try (Connection conn = getConnection()) {
            conn.setAutoCommit(false);
            try {
                Integer taskId = findTaskIdByUuid(conn, userId, taskUuid);
                if (taskId == null && taskUuid != null && taskUuid.startsWith("db-")) {
                    try {
                        taskId = Integer.parseInt(taskUuid.substring(3));
                    } catch (NumberFormatException ignored) {}
                }
                if (taskId == null) {
                    conn.rollback();
                    return false;
                }
                int deleted;
                try (PreparedStatement ps = conn.prepareStatement("DELETE FROM Task WHERE task_id = ? AND user_id = ?")) {
                    ps.setInt(1, taskId);
                    ps.setInt(2, userId);
                    deleted = ps.executeUpdate();
                }
                if (deleted > 0 && affectedDate != null) {
                    refreshProductivityForDate(conn, userId, affectedDate);
                }
                conn.commit();
                return deleted > 0;
            } catch (Exception e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            log.error("Failed to delete task {}: {}", taskUuid, e.getMessage());
            return false;
        }
    }

    private void upsertTaskInternal(Connection conn, int userId, Task task) throws SQLException {
        Integer taskId = findTaskIdByUuid(conn, userId, task.getId());
        String dbPriority = mapPriorityToDb(task.getPriority());
        String dbStatus = mapStatusToDb(task.getStatus());
        String completedAt = "Completed".equals(dbStatus)
                ? LocalDateTime.now().withNano(0).toString()
                : null;
        Integer estMinutes = task.getEstimatedMinutes() > 0 ? task.getEstimatedMinutes() : null;
        String dueDate = task.getScheduledDate() != null ? task.getScheduledDate().toString() : null;

        if (taskId == null) {
            String insertSql = """
                INSERT INTO Task (user_id, title, description, priority, status, due_date, estimated_minutes, completed_at)
                VALUES (?, ?, ?, ?, ?, ?, ?, ?)
                """;
            try (PreparedStatement ps = conn.prepareStatement(insertSql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, userId);
                ps.setString(2, task.getTitle());
                ps.setString(3, task.getDescription());
                ps.setString(4, dbPriority);
                ps.setString(5, dbStatus);
                ps.setString(6, dueDate);
                if (estMinutes == null) ps.setNull(7, Types.INTEGER);
                else ps.setInt(7, estMinutes);
                ps.setString(8, completedAt);
                ps.executeUpdate();
                try (ResultSet keys = ps.getGeneratedKeys()) {
                    if (keys.next()) {
                        taskId = keys.getInt(1);
                    }
                }
            }
        } else {
            String updateSql = """
                UPDATE Task
                SET title = ?, description = ?, priority = ?, status = ?, due_date = ?, estimated_minutes = ?, completed_at = ?
                WHERE task_id = ? AND user_id = ?
                """;
            try (PreparedStatement ps = conn.prepareStatement(updateSql)) {
                ps.setString(1, task.getTitle());
                ps.setString(2, task.getDescription());
                ps.setString(3, dbPriority);
                ps.setString(4, dbStatus);
                ps.setString(5, dueDate);
                if (estMinutes == null) ps.setNull(6, Types.INTEGER);
                else ps.setInt(6, estMinutes);
                ps.setString(7, completedAt);
                ps.setInt(8, taskId);
                ps.setInt(9, userId);
                ps.executeUpdate();
            }
        }

        if (taskId == null) {
            throw new SQLException("Failed to resolve task_id for task " + task.getId());
        }

        String metaSql = """
            INSERT INTO TaskMetadata (
                task_uuid, task_id, category, energy_demand, app_status, actual_minutes,
                actual_start_time, actual_end_time, feedback_rating, feedback_notes, reasoning, subtasks_json
            ) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
            ON CONFLICT(task_uuid) DO UPDATE SET
                category = excluded.category,
                energy_demand = excluded.energy_demand,
                app_status = excluded.app_status,
                actual_minutes = excluded.actual_minutes,
                actual_start_time = excluded.actual_start_time,
                actual_end_time = excluded.actual_end_time,
                feedback_rating = excluded.feedback_rating,
                feedback_notes = excluded.feedback_notes,
                reasoning = excluded.reasoning,
                subtasks_json = excluded.subtasks_json
            """;
        try (PreparedStatement ps = conn.prepareStatement(metaSql)) {
            ps.setString(1, task.getId());
            ps.setInt(2, taskId);
            ps.setString(3, task.getCategory() != null ? task.getCategory().name() : Enums.TaskCategory.DEEP_WORK.name());
            ps.setString(4, task.getEnergyDemand() != null ? task.getEnergyDemand().name() : Enums.EnergyDemand.MEDIUM.name());
            ps.setString(5, task.getStatus() != null ? task.getStatus().name() : Enums.TaskStatus.PENDING.name());
            if (task.getActualMinutes() == null) ps.setNull(6, Types.INTEGER);
            else ps.setInt(6, task.getActualMinutes());
            ps.setString(7, task.getActualStartTime() != null ? task.getActualStartTime().toString() : null);
            ps.setString(8, task.getActualEndTime() != null ? task.getActualEndTime().toString() : null);
            ps.setString(9, task.getFeedbackRating() != null ? task.getFeedbackRating().name() : null);
            ps.setString(10, task.getFeedbackNotes());
            ps.setString(11, task.getReasoning());
            String subJson = null;
            if (task.getSubtasks() != null && !task.getSubtasks().isEmpty()) {
                try {
                    subJson = objectMapper.writeValueAsString(task.getSubtasks());
                } catch (Exception ignored) {}
            }
            ps.setString(12, subJson);
            ps.executeUpdate();
        }

        try (PreparedStatement delSched = conn.prepareStatement("DELETE FROM Schedule WHERE task_id = ?")) {
            delSched.setInt(1, taskId);
            delSched.executeUpdate();
        }
        if (task.getScheduledDate() != null
                && task.getScheduledStartTime() != null
                && task.getScheduledEndTime() != null
                && task.getScheduledEndTime().isAfter(task.getScheduledStartTime())) {
            String schedSql = """
                INSERT INTO Schedule (task_id, scheduled_date, start_time, end_time, is_completed)
                VALUES (?, ?, ?, ?, ?)
                """;
            try (PreparedStatement ps = conn.prepareStatement(schedSql)) {
                ps.setInt(1, taskId);
                ps.setString(2, task.getScheduledDate().toString());
                ps.setString(3, task.getScheduledStartTime().toString());
                ps.setString(4, task.getScheduledEndTime().toString());
                ps.setInt(5, task.getStatus() == Enums.TaskStatus.COMPLETED ? 1 : 0);
                ps.executeUpdate();
            }
        }
    }

    private void refreshProductivityForDate(Connection conn, int userId, LocalDate date) throws SQLException {
        String dateStr = date.toString();
        String aggSql = """
            SELECT
                SUM(CASE WHEN t.status = 'Completed' THEN 1 ELSE 0 END) AS done_cnt,
                SUM(CASE WHEN t.status != 'Completed' THEN 1 ELSE 0 END) AS pending_cnt,
                SUM(CASE WHEN t.status = 'Completed'
                    THEN COALESCE(m.actual_minutes, t.estimated_minutes, 0)
                    ELSE 0 END) AS focus_mins
            FROM Task t
            LEFT JOIN TaskMetadata m ON m.task_id = t.task_id
            WHERE t.user_id = ? AND t.due_date = ?
            """;
        int done = 0;
        int pending = 0;
        int focus = 0;
        try (PreparedStatement ps = conn.prepareStatement(aggSql)) {
            ps.setInt(1, userId);
            ps.setString(2, dateStr);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    done = rs.getInt("done_cnt");
                    pending = rs.getInt("pending_cnt");
                    focus = rs.getInt("focus_mins");
                }
            }
        }

        int existingPomodoroMins = 0;
        try (PreparedStatement ps = conn.prepareStatement("SELECT pomodoro_minutes FROM Productivity WHERE user_id = ? AND record_date = ?")) {
            ps.setInt(1, userId);
            ps.setString(2, dateStr);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    existingPomodoroMins = rs.getInt("pomodoro_minutes");
                }
            }
        }

        int total = done + pending;
        int combinedFocus = focus + existingPomodoroMins;
        double score = total > 0 ? Math.round((done * 1000.0) / total) / 10.0 : 0.0;

        String upsertSql = """
            INSERT INTO Productivity (user_id, record_date, tasks_completed, tasks_pending, focus_minutes, pomodoro_minutes, pomodoro_sessions, productivity_score)
            VALUES (?, ?, ?, ?, ?, ?, 0, ?)
            ON CONFLICT(user_id, record_date) DO UPDATE SET
                tasks_completed = excluded.tasks_completed,
                tasks_pending = excluded.tasks_pending,
                focus_minutes = excluded.focus_minutes,
                productivity_score = excluded.productivity_score
            """;
        try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
            ps.setInt(1, userId);
            ps.setString(2, dateStr);
            ps.setInt(3, done);
            ps.setInt(4, pending);
            ps.setInt(5, combinedFocus);
            ps.setInt(6, existingPomodoroMins);
            ps.setDouble(7, score);
            ps.executeUpdate();
        }
    }

    public synchronized Map<String, Object> recordPomodoroSession(int userId, LocalDate date, int minutes) {
        LocalDate target = date != null ? date : LocalDate.now();
        int safeMins = Math.max(1, Math.min(240, minutes));
        String dateStr = target.toString();

        try (Connection conn = getConnection()) {
            String upsertSql = """
                INSERT INTO Productivity (user_id, record_date, tasks_completed, tasks_pending, focus_minutes, pomodoro_minutes, pomodoro_sessions, productivity_score)
                VALUES (?, ?, 0, 0, ?, ?, 1, 0.0)
                ON CONFLICT(user_id, record_date) DO UPDATE SET
                    pomodoro_minutes = Productivity.pomodoro_minutes + excluded.pomodoro_minutes,
                    pomodoro_sessions = Productivity.pomodoro_sessions + 1,
                    focus_minutes = Productivity.focus_minutes + excluded.pomodoro_minutes
                """;
            try (PreparedStatement ps = conn.prepareStatement(upsertSql)) {
                ps.setInt(1, userId);
                ps.setString(2, dateStr);
                ps.setInt(3, safeMins);
                ps.setInt(4, safeMins);
                ps.executeUpdate();
            }

            try (PreparedStatement q = conn.prepareStatement(
                    "SELECT pomodoro_sessions, pomodoro_minutes, focus_minutes FROM Productivity WHERE user_id = ? AND record_date = ?")) {
                q.setInt(1, userId);
                q.setString(2, dateStr);
                try (ResultSet rs = q.executeQuery()) {
                    if (rs.next()) {
                        Map<String, Object> out = new LinkedHashMap<>();
                        out.put("date", dateStr);
                        out.put("sessionsToday", rs.getInt("pomodoro_sessions"));
                        out.put("pomodoroMinutesToday", rs.getInt("pomodoro_minutes"));
                        out.put("focusMinutesToday", rs.getInt("focus_minutes"));
                        return out;
                    }
                }
            }
        } catch (SQLException e) {
            log.error("Failed to record Pomodoro session for user {}: {}", userId, e.getMessage());
        }
        return Map.of("date", dateStr, "sessionsToday", 0, "pomodoroMinutesToday", 0, "focusMinutesToday", 0);
    }

    public synchronized List<Map<String, Object>> loadProductivityHistory(int userId, int days) {
        int safeDays = Math.max(1, Math.min(30, days));
        LocalDate end = LocalDate.now();
        LocalDate start = end.minusDays(safeDays - 1L);

        Map<String, Map<String, Object>> byDate = new LinkedHashMap<>();
        for (int i = 0; i < safeDays; i++) {
            String d = start.plusDays(i).toString();
            Map<String, Object> empty = new LinkedHashMap<>();
            empty.put("date", d);
            empty.put("tasksCompleted", 0);
            empty.put("tasksPending", 0);
            empty.put("focusMinutes", 0);
            empty.put("pomodoroMinutes", 0);
            empty.put("pomodoroSessions", 0);
            empty.put("productivityScore", 0.0);
            byDate.put(d, empty);
        }

        String sql = """
            SELECT record_date, tasks_completed, tasks_pending, focus_minutes, pomodoro_minutes, pomodoro_sessions, productivity_score
            FROM Productivity
            WHERE user_id = ? AND record_date BETWEEN ? AND ?
            ORDER BY record_date ASC
            """;
        try (Connection conn = getConnection();
             PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, userId);
            ps.setString(2, start.toString());
            ps.setString(3, end.toString());
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    String d = rs.getString("record_date");
                    Map<String, Object> row = byDate.get(d);
                    if (row != null) {
                        row.put("tasksCompleted", rs.getInt("tasks_completed"));
                        row.put("tasksPending", rs.getInt("tasks_pending"));
                        row.put("focusMinutes", rs.getInt("focus_minutes"));
                        row.put("pomodoroMinutes", rs.getInt("pomodoro_minutes"));
                        row.put("pomodoroSessions", rs.getInt("pomodoro_sessions"));
                        row.put("productivityScore", rs.getDouble("productivity_score"));
                    }
                }
            }
        } catch (SQLException e) {
            log.error("Failed to load productivity history for user {}: {}", userId, e.getMessage());
        }
        return new ArrayList<>(byDate.values());
    }

    private void addColumnIfMissing(Statement st, String alterSql) {
        try {
            st.executeUpdate(alterSql);
        } catch (SQLException ignored) {
            // Column already exists
        }
    }

    private Integer findTaskIdByUuid(Connection conn, int userId, String uuid) throws SQLException {
        if (uuid == null) return null;
        String sql = """
            SELECT m.task_id
            FROM TaskMetadata m
            JOIN Task t ON t.task_id = m.task_id
            WHERE m.task_uuid = ? AND t.user_id = ?
            """;
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, uuid);
            ps.setInt(2, userId);
            try (ResultSet rs = ps.executeQuery()) {
                if (rs.next()) {
                    return rs.getInt(1);
                }
            }
        }
        return null;
    }

    private String mapPriorityToDb(Enums.Priority priority) {
        if (priority == Enums.Priority.HIGH) return "High";
        if (priority == Enums.Priority.LOW) return "Low";
        return "Medium";
    }

    private Enums.Priority mapPriorityFromDb(String dbPriority) {
        if (dbPriority == null) return Enums.Priority.MEDIUM;
        switch (dbPriority.trim().toUpperCase()) {
            case "HIGH": return Enums.Priority.HIGH;
            case "LOW": return Enums.Priority.LOW;
            default: return Enums.Priority.MEDIUM;
        }
    }

    private String mapStatusToDb(Enums.TaskStatus status) {
        if (status == Enums.TaskStatus.COMPLETED) return "Completed";
        if (status == Enums.TaskStatus.IN_PROGRESS) return "In Progress";
        return "Pending";
    }

    private Enums.TaskStatus mapStatusFromDb(String dbStatus) {
        if (dbStatus == null) return Enums.TaskStatus.PENDING;
        switch (dbStatus.trim().toUpperCase()) {
            case "COMPLETED": return Enums.TaskStatus.COMPLETED;
            case "IN PROGRESS":
            case "IN_PROGRESS": return Enums.TaskStatus.IN_PROGRESS;
            default: return Enums.TaskStatus.PENDING;
        }
    }

    private LocalTime parseTimeOrNull(String value) {
        if (value == null || value.isBlank()) return null;
        return LocalTime.parse(value.trim());
    }

    private String serializeDays(Set<DayOfWeek> days) {
        if (days == null || days.isEmpty()) return "";
        List<String> names = new ArrayList<>();
        for (DayOfWeek day : days) {
            names.add(day.name());
        }
        Collections.sort(names);
        return String.join(",", names);
    }

    private <E extends Enum<E>> E parseEnum(Class<E> enumType, String value, E fallback) {
        if (value == null || value.isBlank()) return fallback;
        try {
            return Enum.valueOf(enumType, value.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            return fallback;
        }
    }
}
