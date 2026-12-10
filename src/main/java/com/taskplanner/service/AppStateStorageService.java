package com.taskplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.SerializationFeature;
import com.taskplanner.model.RoutineAnchor;
import com.taskplanner.model.Task;
import com.taskplanner.model.UserProfile;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/**
 * Persists tasks, routine anchors, and learned behavioral user profile to a local JSON file
 * so user data survives application restarts without requiring an external database.
 */
@Service
public class AppStateStorageService {

    private static final Logger log = LoggerFactory.getLogger(AppStateStorageService.class);

    private final Path storagePath;
    private final ObjectMapper objectMapper;
    private StateSnapshot snapshot;
    private final boolean loadedFromDisk;

    public AppStateStorageService(
            ObjectMapper objectMapper,
            @Value("${app.storage.path:data/aura-state.json}") String storagePathStr) {
        this.objectMapper = objectMapper.copy().enable(SerializationFeature.INDENT_OUTPUT);
        this.storagePath = Paths.get(storagePathStr);
        StateSnapshot loaded = readFromDisk();
        if (loaded != null) {
            this.snapshot = loaded;
            this.loadedFromDisk = true;
        } else {
            this.snapshot = new StateSnapshot();
            this.loadedFromDisk = false;
        }
    }

    public boolean isLoadedFromDisk() {
        return loadedFromDisk;
    }

    public synchronized UserProfile getLoadedProfile() {
        return loadedFromDisk ? snapshot.getUserProfile() : null;
    }

    public synchronized List<RoutineAnchor> getLoadedAnchors() {
        return loadedFromDisk && snapshot.getRoutineAnchors() != null
                ? new ArrayList<>(snapshot.getRoutineAnchors())
                : null;
    }

    public synchronized List<Task> getLoadedTasks() {
        return loadedFromDisk && snapshot.getTasks() != null
                ? new ArrayList<>(snapshot.getTasks())
                : null;
    }

    public synchronized void saveProfileAndAnchors(UserProfile profile, Collection<RoutineAnchor> anchors) {
        snapshot.setUserProfile(profile);
        snapshot.setRoutineAnchors(anchors != null ? new ArrayList<>(anchors) : new ArrayList<>());
        writeToDisk();
    }

    public synchronized void saveTasks(Collection<Task> tasks) {
        snapshot.setTasks(tasks != null ? new ArrayList<>(tasks) : new ArrayList<>());
        writeToDisk();
    }

    public synchronized void saveTasksAndProfile(Collection<Task> tasks, UserProfile profile) {
        snapshot.setTasks(tasks != null ? new ArrayList<>(tasks) : new ArrayList<>());
        snapshot.setUserProfile(profile);
        writeToDisk();
    }

    private StateSnapshot readFromDisk() {
        if (!Files.exists(storagePath)) {
            return null;
        }
        try {
            if (Files.size(storagePath) == 0) {
                return null;
            }
            StateSnapshot data = objectMapper.readValue(storagePath.toFile(), StateSnapshot.class);
            log.info("Loaded persisted AuraRoutine state from {}", storagePath.toAbsolutePath());
            return data;
        } catch (IOException e) {
            log.warn("Could not read state file {}, starting fresh: {}", storagePath, e.getMessage());
            return null;
        }
    }

    private void writeToDisk() {
        try {
            Path parent = storagePath.toAbsolutePath().getParent();
            if (parent != null && !Files.exists(parent)) {
                Files.createDirectories(parent);
            }
            Path tempFile = storagePath.resolveSibling(storagePath.getFileName() + ".tmp");
            objectMapper.writeValue(tempFile.toFile(), snapshot);
            try {
                Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ex) {
                Files.move(tempFile, storagePath, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("Failed to persist state to {}: {}", storagePath, e.getMessage());
        }
    }

    public static class StateSnapshot {
        private UserProfile userProfile;
        private List<RoutineAnchor> routineAnchors;
        private List<Task> tasks;

        public UserProfile getUserProfile() { return userProfile; }
        public void setUserProfile(UserProfile userProfile) { this.userProfile = userProfile; }

        public List<RoutineAnchor> getRoutineAnchors() { return routineAnchors; }
        public void setRoutineAnchors(List<RoutineAnchor> routineAnchors) { this.routineAnchors = routineAnchors; }

        public List<Task> getTasks() { return tasks; }
        public void setTasks(List<Task> tasks) { this.tasks = tasks; }
    }
}
