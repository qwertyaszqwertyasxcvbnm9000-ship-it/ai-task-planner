package com.taskplanner.service;

import com.taskplanner.dto.RoutineExtractionResult;
import com.taskplanner.model.Enums;
import com.taskplanner.model.RoutineAnchor;
import com.taskplanner.model.UserProfile;
import com.taskplanner.security.CurrentUserContext;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserProfileService {

    private final Map<Integer, UserProfile> profilesByUser = new ConcurrentHashMap<>();
    private final Map<Integer, Map<String, RoutineAnchor>> anchorsByUser = new ConcurrentHashMap<>();
    private final SqliteStorageService storageService;

    public UserProfileService(SqliteStorageService storageService) {
        this.storageService = storageService;
        ensureUserLoaded(storageService.getDefaultUserId());
    }

    private int activeUserId() {
        Integer uid = CurrentUserContext.getUserId();
        return uid != null ? uid : storageService.getDefaultUserId();
    }

    public synchronized void ensureUserLoaded(int userId) {
        if (profilesByUser.containsKey(userId) && anchorsByUser.containsKey(userId)) {
            return;
        }
        boolean alreadyInitialized = storageService.isInitialized(userId);
        UserProfile loadedProfile = storageService.loadProfile(userId);
        List<RoutineAnchor> loadedAnchors = storageService.loadAnchors(userId);

        UserProfile profile = loadedProfile != null ? loadedProfile : new UserProfile();
        profilesByUser.put(userId, profile);

        Map<String, RoutineAnchor> userAnchors = new ConcurrentHashMap<>();
        if (alreadyInitialized) {
            for (RoutineAnchor a : loadedAnchors) {
                if (a.getId() != null) {
                    userAnchors.put(a.getId(), a);
                }
            }
            anchorsByUser.put(userId, userAnchors);
        } else {
            initDefaultAnchors(userAnchors);
            anchorsByUser.put(userId, userAnchors);
            storageService.saveProfile(userId, profile);
            storageService.replaceAllAnchors(userId, getRoutineAnchors(userId));
        }
    }

    private void initDefaultAnchors(Map<String, RoutineAnchor> targetMap) {
        RoutineAnchor wakeMorning = new RoutineAnchor("Morning Routine & Breakfast", LocalTime.of(7, 0), LocalTime.of(8, 0), Enums.TaskCategory.HEALTH_FITNESS, false);
        RoutineAnchor lunch = new RoutineAnchor("Lunch & Walk", LocalTime.of(12, 30), LocalTime.of(13, 30), Enums.TaskCategory.REST_LEISURE, false);
        RoutineAnchor gym = new RoutineAnchor("Evening Workout", LocalTime.of(17, 30), LocalTime.of(18, 30), Enums.TaskCategory.HEALTH_FITNESS, true);
        RoutineAnchor dinner = new RoutineAnchor("Dinner & Family", LocalTime.of(19, 30), LocalTime.of(20, 30), Enums.TaskCategory.REST_LEISURE, false);

        targetMap.put(wakeMorning.getId(), wakeMorning);
        targetMap.put(lunch.getId(), lunch);
        targetMap.put(gym.getId(), gym);
        targetMap.put(dinner.getId(), dinner);
    }

    public UserProfile getProfile() {
        return getProfile(activeUserId());
    }

    public UserProfile getProfile(int userId) {
        ensureUserLoaded(userId);
        return profilesByUser.get(userId);
    }

    public UserProfile updateProfile(UserProfile updated) {
        int userId = activeUserId();
        UserProfile profile = getProfile(userId);
        if (updated.getWakeTime() != null) profile.setWakeTime(updated.getWakeTime());
        if (updated.getSleepTime() != null) profile.setSleepTime(updated.getSleepTime());
        if (updated.getPreferredLunchTime() != null) profile.setPreferredLunchTime(updated.getPreferredLunchTime());
        if (updated.getChronotype() != null) profile.setChronotype(updated.getChronotype());
        if (updated.getDefaultBufferMinutes() >= 0) profile.setDefaultBufferMinutes(updated.getDefaultBufferMinutes());
        if (updated.getPeakCognitiveHours() != null) profile.setPeakCognitiveHours(updated.getPeakCognitiveHours());
        storageService.saveProfile(userId, profile);
        return profile;
    }

    public List<RoutineAnchor> getRoutineAnchors() {
        return getRoutineAnchors(activeUserId());
    }

    public List<RoutineAnchor> getRoutineAnchors(int userId) {
        ensureUserLoaded(userId);
        List<RoutineAnchor> list = new ArrayList<>(anchorsByUser.get(userId).values());
        list.sort(Comparator.comparing(RoutineAnchor::getStartTime));
        return list;
    }

    public RoutineAnchor saveAnchor(RoutineAnchor anchor) {
        int userId = activeUserId();
        ensureUserLoaded(userId);
        if (anchor.getId() == null || anchor.getId().isEmpty()) {
            anchor.setId(UUID.randomUUID().toString());
        }
        anchorsByUser.get(userId).put(anchor.getId(), anchor);
        storageService.saveAnchor(userId, anchor);
        return anchor;
    }

    public boolean deleteAnchor(String id) {
        int userId = activeUserId();
        ensureUserLoaded(userId);
        boolean removed = anchorsByUser.get(userId).remove(id) != null;
        if (removed) {
            storageService.deleteAnchor(userId, id);
        }
        return removed;
    }

    public void replaceAllAnchors(List<RoutineAnchor> newAnchors) {
        int userId = activeUserId();
        ensureUserLoaded(userId);
        Map<String, RoutineAnchor> userAnchors = anchorsByUser.get(userId);
        userAnchors.clear();
        if (newAnchors != null) {
            for (RoutineAnchor a : newAnchors) {
                if (a.getId() == null || a.getId().isEmpty()) {
                    a.setId(UUID.randomUUID().toString());
                }
                userAnchors.put(a.getId(), a);
            }
        }
        storageService.replaceAllAnchors(userId, getRoutineAnchors(userId));
    }

    /**
     * Applies extracted routine boundaries and anchors to the active user's profile and persists to SQLite.
     */
    public void applyRoutineExtraction(RoutineExtractionResult result) {
        if (result == null || result.getExtractedAnchors() == null || result.getExtractedAnchors().isEmpty()) {
            return;
        }
        int userId = activeUserId();
        replaceAllAnchors(result.getExtractedAnchors());
        UserProfile profile = getProfile(userId);
        if (result.getDetectedWakeTime() != null) profile.setWakeTime(result.getDetectedWakeTime());
        if (result.getDetectedSleepTime() != null) profile.setSleepTime(result.getDetectedSleepTime());
        if (result.getSuggestedPeakHours() != null && !result.getSuggestedPeakHours().isEmpty()) {
            profile.setPeakCognitiveHours(result.getSuggestedPeakHours());
        }
        if (result.getExtractedObservations() != null && !result.getExtractedObservations().isEmpty()) {
            profile.getLearnedInsights().addAll(result.getExtractedObservations());
        }
        storageService.saveProfile(userId, profile);
    }

    public void persistProfile() {
        persistProfile(activeUserId());
    }

    public void persistProfile(int userId) {
        UserProfile profile = profilesByUser.get(userId);
        if (profile != null) {
            storageService.saveProfile(userId, profile);
        }
    }
}
