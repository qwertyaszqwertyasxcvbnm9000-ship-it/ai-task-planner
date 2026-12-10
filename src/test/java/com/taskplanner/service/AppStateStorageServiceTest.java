package com.taskplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.taskplanner.dto.TaskFeedbackRequest;
import com.taskplanner.model.Enums;
import com.taskplanner.model.RoutineAnchor;
import com.taskplanner.model.Task;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class AppStateStorageServiceTest {

    @TempDir
    Path tempDir;

    @Test
    void testTasksAnchorsAndLearnedProfileSurviveRestart() {
        Path stateFile = tempDir.resolve("aura-state.json");
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        BehavioralEngine behavioralEngine = new BehavioralEngine();

        // Session 1: Create custom task, custom anchor, and log feedback
        AppStateStorageService storage1 = new AppStateStorageService(mapper, stateFile.toString());
        UserProfileService profile1 = new UserProfileService(storage1);
        OpenSourceAiService ai1 = new OpenSourceAiService(mapper, behavioralEngine);
        TaskService tasks1 = new TaskService(profile1, behavioralEngine, ai1, storage1);

        RoutineAnchor customAnchor = new RoutineAnchor("Piano Practice", LocalTime.of(16, 0), LocalTime.of(16, 45), Enums.TaskCategory.CREATIVE, true);
        profile1.saveAnchor(customAnchor);

        Task customTask = new Task("Write Persistence Tests", 40, Enums.TaskCategory.DEEP_WORK, Enums.Priority.HIGH);
        customTask.setScheduledDate(LocalDate.of(2026, 12, 11));
        Task saved = tasks1.saveTask(customTask);

        TaskFeedbackRequest feedback = new TaskFeedbackRequest();
        feedback.setTaskId(saved.getId());
        feedback.setActualMinutes(60);
        feedback.setFeedbackRating(Enums.FeedbackRating.FELT_RUSHED);
        tasks1.recordFeedback(feedback);

        double learnedMultiplier = profile1.getProfile().getCategoryDurationMultipliers().get(Enums.TaskCategory.DEEP_WORK);
        assertTrue(Files.exists(stateFile), "State file should be written to disk");

        // Session 2: Simulate full backend restart reading from the same file
        AppStateStorageService storage2 = new AppStateStorageService(mapper, stateFile.toString());
        UserProfileService profile2 = new UserProfileService(storage2);
        OpenSourceAiService ai2 = new OpenSourceAiService(mapper, behavioralEngine);
        TaskService tasks2 = new TaskService(profile2, behavioralEngine, ai2, storage2);

        assertTrue(storage2.isLoadedFromDisk());
        assertEquals(learnedMultiplier, profile2.getProfile().getCategoryDurationMultipliers().get(Enums.TaskCategory.DEEP_WORK), 0.001);
        assertTrue(profile2.getRoutineAnchors().stream().anyMatch(a -> "Piano Practice".equals(a.getName())));

        Task reloadedTask = tasks2.getTaskById(saved.getId());
        assertNotNull(reloadedTask, "Custom task should be restored after restart");
        assertEquals(Enums.TaskStatus.COMPLETED, reloadedTask.getStatus());
        assertEquals(60, reloadedTask.getActualMinutes());
    }
}
