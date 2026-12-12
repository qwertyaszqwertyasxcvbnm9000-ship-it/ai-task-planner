package com.taskplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import com.taskplanner.model.Enums;
import com.taskplanner.model.Task;
import com.taskplanner.security.CurrentUserContext;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    @AfterEach
    void clearContext() {
        CurrentUserContext.clear();
    }

    @Test
    void testLoginUnknownUserThenRegisterAndIsolateProfiles() {
        Path dbFile = tempDir.resolve("taskplanner.db");
        ObjectMapper mapper = new ObjectMapper().registerModule(new JavaTimeModule());
        BehavioralEngine behavioralEngine = new BehavioralEngine();

        SqliteStorageService storage = new SqliteStorageService(mapper, dbFile.toString());
        UserProfileService profileService = new UserProfileService(storage);
        OpenSourceAiService aiService = new OpenSourceAiService(mapper, behavioralEngine);
        TaskService taskService = new TaskService(profileService, behavioralEngine, aiService, storage);
        AuthService authService = new AuthService(storage, profileService);

        // 1. Unknown user triggers USER_NOT_FOUND prompt
        AuthService.AuthResult missing = authService.login("alice", "secret123");
        assertEquals(AuthService.AuthStatus.USER_NOT_FOUND, missing.getStatus());
        assertEquals("alice", missing.getIdentifier());

        // 2. Register Alice and Bob
        AuthService.AuthResult aliceReg = authService.register("alice", "alice@example.com", "Alice", "secret123");
        assertEquals(AuthService.AuthStatus.SUCCESS, aliceReg.getStatus());
        assertNotNull(aliceReg.getToken());

        AuthService.AuthResult bobReg = authService.register("bob", "bob@example.com", "Bob", "pass456");
        assertEquals(AuthService.AuthStatus.SUCCESS, bobReg.getStatus());

        // 3. Wrong password rejected
        AuthService.AuthResult badPw = authService.login("alice", "wrongpw");
        assertEquals(AuthService.AuthStatus.INVALID_PASSWORD, badPw.getStatus());

        // 4. Valid login returns session token
        AuthService.AuthResult aliceLogin = authService.login("alice@example.com", "secret123");
        assertEquals(AuthService.AuthStatus.SUCCESS, aliceLogin.getStatus());
        assertEquals("alice", authService.getUserForToken(aliceLogin.getToken()).orElseThrow().getUsername());

        // 5. Verify strict per-user task isolation in SQLite
        CurrentUserContext.setUserId(aliceReg.getUser().getUserId());
        Task aliceTask = new Task("Alice Private Task", 30, Enums.TaskCategory.DEEP_WORK, Enums.Priority.HIGH);
        aliceTask.setScheduledDate(LocalDate.of(2026, 12, 12));
        taskService.saveTask(aliceTask);
        assertEquals(1, taskService.getAllTasks().size());

        CurrentUserContext.setUserId(bobReg.getUser().getUserId());
        assertEquals(0, taskService.getAllTasks().size(), "Bob should not see Alice's tasks");

        // 6. Logout invalidates token
        authService.logout(aliceLogin.getToken());
        assertTrue(authService.getUserForToken(aliceLogin.getToken()).isEmpty());
    }
}
