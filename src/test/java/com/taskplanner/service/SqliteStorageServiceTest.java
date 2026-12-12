package com.taskplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.taskplanner.dto.ScheduleRequest;
import com.taskplanner.dto.TaskFeedbackRequest;
import com.taskplanner.model.Enums;
import com.taskplanner.model.RoutineAnchor;
import com.taskplanner.model.Task;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class SqliteStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void testTasksSchedulesAnchorsAndProfilePersistInSqliteAcrossRestarts() throws Exception {
        Path dbFile = tempDir.resolve("taskplanner.db");

        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        BehavioralEngine behavioralEngine = new BehavioralEngine();

        // Session 1: Create user task, custom anchor, schedule day, and log completion feedback
        SqliteStorageService storage1 = new SqliteStorageService(mapper, dbFile.toString());
        UserProfileService profile1 = new UserProfileService(storage1);
        OpenSourceAiService ai1 = new OpenSourceAiService(mapper, behavioralEngine);
        TaskService tasks1 = new TaskService(profile1, behavioralEngine, ai1, storage1);

        RoutineAnchor customAnchor = new RoutineAnchor("Piano Practice", LocalTime.of(16, 0), LocalTime.of(16, 45), Enums.TaskCategory.CREATIVE, true);
        profile1.saveAnchor(customAnchor);

        LocalDate targetDate = LocalDate.now().plusDays(1);
        Task customTask = new Task("Write SQLite Integration", 40, Enums.TaskCategory.DEEP_WORK, Enums.Priority.HIGH);
        customTask.setScheduledDate(targetDate);
        Task saved = tasks1.saveTask(customTask);

        ScheduleRequest req = new ScheduleRequest();
        req.setDate(targetDate);
        tasks1.scheduleDay(targetDate, req);

        TaskFeedbackRequest feedback = new TaskFeedbackRequest();
        feedback.setTaskId(saved.getId());
        feedback.setActualMinutes(60);
        feedback.setFeedbackRating(Enums.FeedbackRating.FELT_RUSHED);
        tasks1.recordFeedback(feedback);

        double learnedMultiplier = profile1.getProfile().getCategoryDurationMultipliers().get(Enums.TaskCategory.DEEP_WORK);

        // Verify relational SQLite tables directly via JDBC
        String targetDateStr = targetDate.toString();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + dbFile);
             Statement st = c.createStatement()) {
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Task WHERE title = 'Write SQLite Integration'")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1), "Task row should be stored in SQLite Task table");
            }
            try (ResultSet rs = st.executeQuery("SELECT COUNT(*) FROM Schedule WHERE scheduled_date = '" + targetDateStr + "'")) {
                assertTrue(rs.next());
                assertEquals(1, rs.getInt(1), "Schedule row should be stored in SQLite Schedule table");
            }
            try (ResultSet rs = st.executeQuery("SELECT tasks_completed, focus_minutes FROM Productivity WHERE record_date = '" + targetDateStr + "'")) {
                assertTrue(rs.next(), "Productivity row should be populated for target date");
                assertEquals(1, rs.getInt("tasks_completed"));
                assertEquals(60, rs.getInt("focus_minutes"));
            }
        }

        // Session 2: Simulate full backend restart opening the same SQLite database
        SqliteStorageService storage2 = new SqliteStorageService(mapper, dbFile.toString());
        UserProfileService profile2 = new UserProfileService(storage2);
        OpenSourceAiService ai2 = new OpenSourceAiService(mapper, behavioralEngine);
        TaskService tasks2 = new TaskService(profile2, behavioralEngine, ai2, storage2);

        assertEquals(learnedMultiplier, profile2.getProfile().getCategoryDurationMultipliers().get(Enums.TaskCategory.DEEP_WORK), 0.001);
        assertTrue(profile2.getRoutineAnchors().stream().anyMatch(a -> "Piano Practice".equals(a.getName())));

        Task reloadedTask = tasks2.getTaskById(saved.getId());
        assertNotNull(reloadedTask, "User task should persist in SQLite across restart");
        assertEquals(Enums.TaskStatus.COMPLETED, reloadedTask.getStatus());
        assertEquals(60, reloadedTask.getActualMinutes());
        assertNotNull(reloadedTask.getScheduledStartTime(), "Scheduled start time should persist in Schedule table");

        // Verify subtasks & Pomodoro persistence across restarts
        Task subTaskParent = new Task("Subtask Parent", 30, Enums.TaskCategory.CREATIVE, Enums.Priority.HIGH);
        subTaskParent.setScheduledDate(targetDate);
        subTaskParent.getSubtasks().add(new Task.SubTask("Draft outline", true));
        tasks2.saveTask(subTaskParent);

        tasks2.recordPomodoroSession(targetDate, subTaskParent.getId(), 25);

        SqliteStorageService storage3 = new SqliteStorageService(mapper, dbFile.toString());
        Task reloadedParent = storage3.loadAllTasks().stream()
                .filter(t -> subTaskParent.getId().equals(t.getId()))
                .findFirst()
                .orElse(null);
        assertNotNull(reloadedParent);
        assertEquals(1, reloadedParent.getSubtasks().size());
        assertEquals("Draft outline", reloadedParent.getSubtasks().get(0).getTitle());
        assertTrue(reloadedParent.getSubtasks().get(0).isDone());

        // Verify deleting task removes it from SQLite too
        assertTrue(tasks2.deleteTask(saved.getId()));
        assertTrue(tasks2.deleteTask(subTaskParent.getId()));
        assertNull(storage3.loadAllTasks().stream().filter(t -> saved.getId().equals(t.getId())).findFirst().orElse(null));
    }
}
