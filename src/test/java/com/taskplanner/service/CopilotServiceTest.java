package com.taskplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.taskplanner.dto.CopilotResponse;
import com.taskplanner.model.Enums;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.junit.jupiter.api.Assertions.*;

class CopilotServiceTest {

    @TempDir
    Path tempDir;

    private CopilotService createCopilot(TaskService[] taskSvcOut) {
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        BehavioralEngine behavioralEngine = new BehavioralEngine();
        SqliteStorageService storage = new SqliteStorageService(mapper, tempDir.resolve("copilot-test.db").toString());
        UserProfileService profileService = new UserProfileService(storage);
        OpenSourceAiService aiService = new OpenSourceAiService(mapper, behavioralEngine);
        aiService.setOllamaUrl("http://127.0.0.1:19999"); // force deterministic Java engine in tests
        TaskService taskService = new TaskService(profileService, behavioralEngine, aiService, storage);
        if (taskSvcOut != null && taskSvcOut.length > 0) {
            taskSvcOut[0] = taskService;
        }
        return new CopilotService(taskService, profileService, aiService, behavioralEngine, mapper);
    }

    @Test
    void testAddScheduleMoveFindFreeAndClearViaCopilot() {
        TaskService[] holder = new TaskService[1];
        CopilotService copilot = createCopilot(holder);
        LocalDate targetDate = LocalDate.now().plusDays(2);

        // 1. Add task via natural language
        CopilotResponse addRes = copilot.processMessage("Add prepare architecture deck for 60 min high priority", targetDate);
        assertEquals("ADD_TASK", addRes.getActionTaken());
        assertTrue(addRes.isTasksUpdated());
        assertNotNull(addRes.getCreatedTask());
        assertEquals("Prepare architecture deck", addRes.getCreatedTask().getTitle());
        assertEquals(60, addRes.getCreatedTask().getEstimatedMinutes());
        assertEquals(Enums.Priority.HIGH, addRes.getCreatedTask().getPriority());
        assertEquals(Enums.TaskCategory.CREATIVE, addRes.getCreatedTask().getCategory());

        // 2. Reschedule day
        CopilotResponse schedRes = copilot.processMessage("Schedule my tasks", targetDate);
        assertEquals("RESCHEDULE_DAY", schedRes.getActionTaken());
        assertTrue(schedRes.isTasksUpdated());
        assertNotNull(holder[0].getTaskById(addRes.getCreatedTask().getId()).getScheduledStartTime());

        // 3. Move task to 15:30
        CopilotResponse moveRes = copilot.processMessage("Move Prepare architecture deck to 15:30", targetDate);
        assertEquals("MOVE_TASK", moveRes.getActionTaken());
        assertTrue(moveRes.isTasksUpdated());
        assertEquals(LocalTime.of(15, 30), holder[0].getTaskById(addRes.getCreatedTask().getId()).getScheduledStartTime());
        assertEquals(LocalTime.of(16, 30), holder[0].getTaskById(addRes.getCreatedTask().getId()).getScheduledEndTime());

        // 4. What should I do next & find free time & progress
        CopilotResponse nextRes = copilot.processMessage("What should I do next?", targetDate);
        assertEquals("RECOMMEND_NEXT", nextRes.getActionTaken());
        assertTrue(nextRes.getReply().contains("Prepare architecture deck"));

        CopilotResponse freeRes = copilot.processMessage("Find 60 minutes", targetDate);
        assertEquals("FIND_FREE_TIME", freeRes.getActionTaken());
        assertTrue(freeRes.getReply().contains("Found"));

        CopilotResponse progRes = copilot.processMessage("How am I doing?", targetDate);
        assertEquals("PROGRESS_REPORT", progRes.getActionTaken());
        assertTrue(progRes.getReply().contains("0 of 1"));

        // 5. Complete & Clear done
        CopilotResponse doneRes = copilot.processMessage("Mark Prepare architecture deck done", targetDate);
        assertEquals("COMPLETE_TASK", doneRes.getActionTaken());
        assertEquals(Enums.TaskStatus.COMPLETED, holder[0].getTaskById(addRes.getCreatedTask().getId()).getStatus());

        CopilotResponse clearRes = copilot.processMessage("Clear completed tasks", targetDate);
        assertEquals("CLEAR_DONE", clearRes.getActionTaken());
        assertEquals(0, holder[0].getTasksForDate(targetDate).size());

        // 6. Test follow-up modifier, Undo, and overflow rollover
        CopilotResponse addFollow = copilot.processMessage("Add write tests 30 min medium priority", targetDate);
        assertTrue(addFollow.isUndoAvailable());
        CopilotResponse modFollow = copilot.processMessage("Make it 90 minutes high priority", targetDate);
        assertEquals("UPDATE_LAST_TASK", modFollow.getActionTaken());
        assertEquals(90, holder[0].getTaskById(addFollow.getCreatedTask().getId()).getEstimatedMinutes());
        assertEquals(Enums.Priority.HIGH, holder[0].getTaskById(addFollow.getCreatedTask().getId()).getPriority());

        CopilotResponse undoRes = copilot.processMessage("Undo", targetDate);
        assertEquals("UNDO", undoRes.getActionTaken());
        assertEquals(30, holder[0].getTaskById(addFollow.getCreatedTask().getId()).getEstimatedMinutes());

        CopilotResponse rolloverRes = copilot.processMessage("Move overflow to tomorrow", targetDate);
        assertEquals("ROLLOVER_OVERFLOW", rolloverRes.getActionTaken());
        assertEquals(0, holder[0].getTasksForDate(targetDate).size());
        assertEquals(1, holder[0].getTasksForDate(targetDate.plusDays(1)).size());
    }
}
