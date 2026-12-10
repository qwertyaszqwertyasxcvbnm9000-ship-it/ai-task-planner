package com.taskplanner.service;

import com.taskplanner.dto.RoutineExtractionResult;
import com.taskplanner.model.Enums;
import com.taskplanner.model.RoutineAnchor;
import com.taskplanner.model.UserProfile;
import org.springframework.stereotype.Service;

import java.time.LocalTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Service
public class UserProfileService {

    private final UserProfile userProfile;
    private final Map<String, RoutineAnchor> anchorsMap = new ConcurrentHashMap<>();
    private final AppStateStorageService storageService;

    public UserProfileService(AppStateStorageService storageService) {
        this.storageService = storageService;
        UserProfile loadedProfile = storageService.getLoadedProfile();
        List<RoutineAnchor> loadedAnchors = storageService.getLoadedAnchors();

        if (loadedProfile != null) {
            this.userProfile = loadedProfile;
        } else {
            this.userProfile = new UserProfile();
        }

        if (loadedAnchors != null) {
            for (RoutineAnchor a : loadedAnchors) {
                if (a.getId() != null) {
                    anchorsMap.put(a.getId(), a);
                }
            }
        } else {
            initDefaultAnchors();
            persist();
        }
    }

    private void initDefaultAnchors() {
        RoutineAnchor wakeMorning = new RoutineAnchor("Morning Routine & Breakfast", LocalTime.of(7, 0), LocalTime.of(8, 0), Enums.TaskCategory.HEALTH_FITNESS, false);
        RoutineAnchor lunch = new RoutineAnchor("Lunch & Walk", LocalTime.of(12, 30), LocalTime.of(13, 30), Enums.TaskCategory.REST_LEISURE, false);
        RoutineAnchor gym = new RoutineAnchor("Evening Workout", LocalTime.of(17, 30), LocalTime.of(18, 30), Enums.TaskCategory.HEALTH_FITNESS, true);
        RoutineAnchor dinner = new RoutineAnchor("Dinner & Family", LocalTime.of(19, 30), LocalTime.of(20, 30), Enums.TaskCategory.REST_LEISURE, false);

        anchorsMap.put(wakeMorning.getId(), wakeMorning);
        anchorsMap.put(lunch.getId(), lunch);
        anchorsMap.put(gym.getId(), gym);
        anchorsMap.put(dinner.getId(), dinner);
    }

    public UserProfile getProfile() {
        return userProfile;
    }

    public UserProfile updateProfile(UserProfile updated) {
        if (updated.getWakeTime() != null) userProfile.setWakeTime(updated.getWakeTime());
        if (updated.getSleepTime() != null) userProfile.setSleepTime(updated.getSleepTime());
        if (updated.getPreferredLunchTime() != null) userProfile.setPreferredLunchTime(updated.getPreferredLunchTime());
        if (updated.getChronotype() != null) userProfile.setChronotype(updated.getChronotype());
        if (updated.getDefaultBufferMinutes() >= 0) userProfile.setDefaultBufferMinutes(updated.getDefaultBufferMinutes());
        if (updated.getPeakCognitiveHours() != null) userProfile.setPeakCognitiveHours(updated.getPeakCognitiveHours());
        persist();
        return userProfile;
    }

    public List<RoutineAnchor> getRoutineAnchors() {
        List<RoutineAnchor> list = new ArrayList<>(anchorsMap.values());
        list.sort(Comparator.comparing(RoutineAnchor::getStartTime));
        return list;
    }

    public RoutineAnchor saveAnchor(RoutineAnchor anchor) {
        if (anchor.getId() == null || anchor.getId().isEmpty()) {
            anchor.setId(UUID.randomUUID().toString());
        }
        anchorsMap.put(anchor.getId(), anchor);
        persist();
        return anchor;
    }

    public boolean deleteAnchor(String id) {
        boolean removed = anchorsMap.remove(id) != null;
        if (removed) {
            persist();
        }
        return removed;
    }

    public void replaceAllAnchors(List<RoutineAnchor> newAnchors) {
        anchorsMap.clear();
        if (newAnchors != null) {
            for (RoutineAnchor a : newAnchors) {
                if (a.getId() == null || a.getId().isEmpty()) {
                    a.setId(UUID.randomUUID().toString());
                }
                anchorsMap.put(a.getId(), a);
            }
        }
        persist();
    }

    /**
     * Applies extracted routine boundaries and anchors to the profile and persists atomically.
     */
    public void applyRoutineExtraction(RoutineExtractionResult result) {
        if (result == null || result.getExtractedAnchors() == null || result.getExtractedAnchors().isEmpty()) {
            return;
        }
        anchorsMap.clear();
        for (RoutineAnchor a : result.getExtractedAnchors()) {
            if (a.getId() == null || a.getId().isEmpty()) {
                a.setId(UUID.randomUUID().toString());
            }
            anchorsMap.put(a.getId(), a);
        }
        if (result.getDetectedWakeTime() != null) userProfile.setWakeTime(result.getDetectedWakeTime());
        if (result.getDetectedSleepTime() != null) userProfile.setSleepTime(result.getDetectedSleepTime());
        if (result.getSuggestedPeakHours() != null && !result.getSuggestedPeakHours().isEmpty()) {
            userProfile.setPeakCognitiveHours(result.getSuggestedPeakHours());
        }
        if (result.getExtractedObservations() != null && !result.getExtractedObservations().isEmpty()) {
            userProfile.getLearnedInsights().addAll(result.getExtractedObservations());
        }
        persist();
    }

    public void persist() {
        storageService.saveProfileAndAnchors(userProfile, getRoutineAnchors());
    }
}
