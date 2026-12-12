package com.taskplanner.service;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskplanner.dto.CopilotResponse;
import com.taskplanner.dto.TaskFeedbackRequest;
import com.taskplanner.model.*;
import com.taskplanner.security.CurrentUserContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Conversational AI productivity copilot supporting natural-language task creation,
 * schedule re-optimization, task time shifting, free-window discovery, and behavioral advice.
 */
@Service
public class CopilotService {

    private static final Logger log = LoggerFactory.getLogger(CopilotService.class);
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    private static final Pattern MOVE_TASK_PATTERN = Pattern.compile(
            "^(?:please\\s+)?(?:move|shift|reschedule|put)\\s+[\"']?(.+?)[\"']?\\s+(?:to|at)\\s+(\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)?)\\s*$",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern TIME_PATTERN = Pattern.compile(
            "\\b(?:at\\s+)?(\\d{1,2})(?::(\\d{2}))?\\s*(am|pm)?\\b",
            Pattern.CASE_INSENSITIVE
    );
    private static final Pattern DURATION_PATTERN = Pattern.compile(
            "\\b(\\d+(?:\\.\\d+)?)\\s*(hours?|hrs?|hr|h|minutes?|mins?|min|m)\\b",
            Pattern.CASE_INSENSITIVE
    );

    private final TaskService taskService;
    private final UserProfileService profileService;
    private final OpenSourceAiService aiService;
    private final BehavioralEngine behavioralEngine;
    private final ObjectMapper objectMapper;

    public CopilotService(TaskService taskService,
                          UserProfileService profileService,
                          OpenSourceAiService aiService,
                          BehavioralEngine behavioralEngine,
                          ObjectMapper objectMapper) {
        this.taskService = taskService;
        this.profileService = profileService;
        this.aiService = aiService;
        this.behavioralEngine = behavioralEngine;
        this.objectMapper = objectMapper;
    }

    public CopilotResponse processMessage(String rawMessage, LocalDate date) {
        LocalDate targetDate = date != null ? date : LocalDate.now();
        String message = rawMessage == null ? "" : rawMessage.trim();
        String engineLabel = aiService.isOllamaAvailable()
                ? "OLLAMA (" + aiService.getOllamaModel().toUpperCase() + ")"
                : "JAVA_BEHAVIORAL_HEURISTICS";

        if (message.isEmpty()) {
            return new CopilotResponse(
                    "Ask me to **add a task**, **reschedule your day**, **move a task to a new time**, **find free time**, or **recommend what to do next**.",
                    "ANSWER", false, engineLabel
            );
        }

        String lower = message.toLowerCase(Locale.ROOT);

        // 1. Fast deterministic dispatch for exact productivity commands
        if (lower.matches(".*\\b(clear|clean|remove|delete)\\b.*\\b(done|completed)\\b.*")) {
            return handleClearDone(targetDate, engineLabel);
        }

        Matcher moveMatcher = MOVE_TASK_PATTERN.matcher(message);
        if (moveMatcher.matches() && !lower.matches(".*\\b(my tasks|my day|everything|all tasks)\\b.*")) {
            return handleMoveTask(targetDate, moveMatcher.group(1), moveMatcher.group(2), engineLabel);
        }

        if (isRescheduleDayCommand(lower)) {
            return handleRescheduleDay(targetDate, engineLabel);
        }

        if (lower.matches(".*\\b(what\\s+should\\s+i\\s+do|next\\s+task|what\\s+now|recommend|what\\s+next)\\b.*")) {
            return handleRecommendNext(targetDate, engineLabel);
        }

        if (lower.matches(".*\\b(how\\s+am\\s+i|progress|status|score|stats|summary)\\b.*")) {
            return handleProgressReport(targetDate, engineLabel);
        }

        if (lower.matches(".*\\b(find|free\\s*time|open\\s*slot|available|how\\s+much\\s+free|gap)\\b.*")) {
            return handleFindFreeTime(targetDate, message, engineLabel);
        }

        if (lower.matches(".*\\b(help|what\\s+can\\s+you|commands)\\b.*")) {
            return new CopilotResponse(
                    "I can manage your day directly in SQLite:\n"
                            + "• **Add tasks**: \"Add Prepare Q4 deck for 45 min high priority\" or \"Schedule Team Sync at 3pm for 30m\"\n"
                            + "• **Reschedule**: \"Reschedule my day\" or \"Move System Design to 16:00\"\n"
                            + "• **Check capacity**: \"Find 60 minutes\" · \"What should I do next?\" · \"How am I doing?\"",
                    "ANSWER", false, engineLabel
            );
        }

        // 2. Try Ollama structured intent classification when running for richer NL phrasing
        if (aiService.isOllamaAvailable()) {
            CopilotResponse aiParsed = tryOllamaIntent(message, targetDate, engineLabel);
            if (aiParsed != null) {
                return aiParsed;
            }
        }

        // 3. Deterministic Java natural-language fallback
        if (looksLikeAddTask(lower)) {
            return handleAddTaskFromText(message, targetDate, engineLabel, lower.contains("schedule") || TIME_PATTERN.matcher(lower).find());
        }

        Matcher completeMatcher = Pattern.compile("^(?:mark|finish|complete)\\s+[\"']?(.+?)[\"']?(?:\\s+(?:as\\s+)?done)?$", Pattern.CASE_INSENSITIVE).matcher(message);
        if (completeMatcher.matches()) {
            return handleCompleteTask(targetDate, completeMatcher.group(1), engineLabel);
        }

        return new CopilotResponse(
                "I didn't recognize that command yet. Try **\"Add Review architecture 45m high priority\"**, **\"Schedule my tasks\"**, **\"Move <task> to 15:00\"**, or **\"Find 60 minutes\"**.",
                "ANSWER", false, "JAVA_BEHAVIORAL_HEURISTICS"
        );
    }

    private CopilotResponse tryOllamaIntent(String message, LocalDate targetDate, String engineLabel) {
        try {
            List<Task> dayTasks = taskService.getTasksForDate(targetDate);
            StringBuilder taskSummary = new StringBuilder();
            for (Task t : dayTasks) {
                taskSummary.append("- ").append(t.getTitle())
                        .append(" (status=").append(t.getStatus())
                        .append(", start=").append(t.getScheduledStartTime())
                        .append(", mins=").append(t.getEstimatedMinutes()).append(")\n");
            }

            String prompt = "You are PulseSched AI Copilot. Interpret the user's request for date " + targetDate + ".\n"
                    + "Existing tasks today:\n" + (taskSummary.length() > 0 ? taskSummary : "(none)\n")
                    + "\nUser message: \"" + message.replace("\"", "'") + "\"\n\n"
                    + "Return ONLY JSON with keys:\n"
                    + "{\n"
                    + "  \"action\": \"ADD_TASK | RESCHEDULE_DAY | MOVE_TASK | RECOMMEND_NEXT | FIND_FREE_TIME | PROGRESS_REPORT | CLEAR_DONE | COMPLETE_TASK | ANSWER\",\n"
                    + "  \"title\": \"cleaned task title if ADD_TASK\",\n"
                    + "  \"durationMinutes\": 45,\n"
                    + "  \"priority\": \"HIGH | MEDIUM | LOW\",\n"
                    + "  \"category\": \"DEEP_WORK | CREATIVE | ADMINISTRATIVE | HEALTH_FITNESS | LEARNING | ERRAND | REST_LEISURE\",\n"
                    + "  \"energyDemand\": \"HIGH | MEDIUM | LOW\",\n"
                    + "  \"autoSchedule\": true,\n"
                    + "  \"startTime\": \"HH:mm or null\",\n"
                    + "  \"targetTaskTitle\": \"matching existing task title if MOVE_TASK or COMPLETE_TASK\",\n"
                    + "  \"requestedFreeMinutes\": 60,\n"
                    + "  \"reply\": \"concise direct answer if action is ANSWER\"\n"
                    + "}";

            String json = aiService.generateJsonCompletion(prompt);
            JsonNode root = objectMapper.readTree(json);
            String action = root.path("action").asText("ANSWER").toUpperCase(Locale.ROOT);

            switch (action) {
                case "ADD_TASK": {
                    String title = root.path("title").asText("").trim();
                    if (title.isEmpty()) {
                        return handleAddTaskFromText(message, targetDate, engineLabel, message.toLowerCase(Locale.ROOT).contains("schedule"));
                    }
                    int mins = clampDuration(root.path("durationMinutes").asInt(45));
                    Enums.Priority priority = parsePriorityEnum(root.path("priority").asText("MEDIUM"));
                    Enums.TaskCategory category = parseCategoryEnum(root.path("category").asText(inferCategory(message).name()));
                    Enums.EnergyDemand energy = parseEnergyEnum(root.path("energyDemand").asText(category.getTypicalEnergy().name()));
                    LocalTime explicitStart = parseLocalTimeSafe(root.path("startTime").asText(null));
                    boolean autoSchedule = root.path("autoSchedule").asBoolean(message.toLowerCase(Locale.ROOT).contains("schedule") || explicitStart != null);
                    return createAndPersistTask(title, mins, priority, category, energy, explicitStart, targetDate, autoSchedule, engineLabel);
                }
                case "RESCHEDULE_DAY":
                    return handleRescheduleDay(targetDate, engineLabel);
                case "MOVE_TASK":
                    return handleMoveTask(targetDate, root.path("targetTaskTitle").asText(""), root.path("startTime").asText(""), engineLabel);
                case "RECOMMEND_NEXT":
                    return handleRecommendNext(targetDate, engineLabel);
                case "PROGRESS_REPORT":
                    return handleProgressReport(targetDate, engineLabel);
                case "FIND_FREE_TIME":
                    return handleFindFreeTimeWithMinutes(targetDate, Math.max(15, root.path("requestedFreeMinutes").asInt(60)), engineLabel);
                case "CLEAR_DONE":
                    return handleClearDone(targetDate, engineLabel);
                case "COMPLETE_TASK":
                    return handleCompleteTask(targetDate, root.path("targetTaskTitle").asText(""), engineLabel);
                default: {
                    String direct = root.path("reply").asText("").trim();
                    if (!direct.isEmpty()) {
                        return new CopilotResponse(direct, "ANSWER", false, engineLabel);
                    }
                }
            }
        } catch (Exception e) {
            log.warn("Ollama copilot classification fallback triggered: {}", e.getMessage());
        }
        return null;
    }

    private boolean isRescheduleDayCommand(String lower) {
        if (lower.matches(".*\\b(reschedule|rebalance|re-?optimize|auto[- ]?schedule)\\b.*")) {
            return true;
        }
        return lower.matches(".*\\bschedule\\s+(my\\s+)?(tasks|day|today|remaining|everything|schedule)\\b.*")
                || lower.equals("schedule");
    }

    private boolean looksLikeAddTask(String lower) {
        return lower.startsWith("add ")
                || lower.startsWith("create ")
                || lower.startsWith("new task")
                || lower.startsWith("remind me to ")
                || lower.startsWith("need to ")
                || lower.startsWith("i need to ")
                || lower.startsWith("schedule ")
                || lower.startsWith("plan ")
                || lower.contains("add task");
    }

    private CopilotResponse handleAddTaskFromText(String message, LocalDate targetDate, String engineLabel, boolean autoSchedule) {
        String lower = message.toLowerCase(Locale.ROOT);
        int mins = extractDurationMinutes(message, 45);
        Enums.Priority priority = extractPriority(lower);
        Enums.TaskCategory category = inferCategory(lower);
        Enums.EnergyDemand energy = extractEnergy(lower, category);
        LocalTime explicitStart = extractExplicitTime(message);

        String cleanedTitle = message
                .replaceAll("(?i)^(?:please\\s+)?(?:add|create|new\\s+task|remind\\s+me\\s+to|i\\s+need\\s+to|need\\s+to|schedule|plan)(?:\\s+(?:a|an|the)\\s+task)?(?:\\s+to)?\\s*:?\\s*", "")
                .replaceAll("(?i)\\b(?:and\\s+)?auto[- ]?schedule(?:\\s+it)?\\b", "")
                .replaceAll("(?i)\\bfor\\s+\\d+(?:\\.\\d+)?\\s*(?:hours?|hrs?|hr|h|minutes?|mins?|min|m)\\b", "")
                .replaceAll("(?i)\\b\\d+(?:\\.\\d+)?\\s*(?:hours?|hrs?|hr|h|minutes?|mins?|min|m)\\b", "")
                .replaceAll("(?i)\\b(?:with\\s+)?(?:high|medium|low)\\s+priority\\b", "")
                .replaceAll("(?i)\\b(?:urgent|asap|p1|high\\s+energy|low\\s+energy|deep\\s+focus|light\\s+task)\\b", "")
                .replaceAll("(?i)\\bat\\s+\\d{1,2}(?::\\d{2})?\\s*(?:am|pm)?\\b", "")
                .replaceAll("\\s{2,}", " ")
                .replaceAll("^[\\s,:-]+|[\\s,:-]+$", "")
                .trim();

        if (cleanedTitle.isEmpty()) {
            cleanedTitle = "Focused Task";
        } else {
            cleanedTitle = Character.toUpperCase(cleanedTitle.charAt(0)) + cleanedTitle.substring(1);
        }

        return createAndPersistTask(cleanedTitle, mins, priority, category, energy, explicitStart, targetDate, autoSchedule, engineLabel);
    }

    private CopilotResponse createAndPersistTask(String title, int mins, Enums.Priority priority,
                                                 Enums.TaskCategory category, Enums.EnergyDemand energy,
                                                 LocalTime explicitStart, LocalDate targetDate,
                                                 boolean autoSchedule, String engineLabel) {
        Task task = new Task(title, mins, category, priority);
        task.setEnergyDemand(energy);
        task.setScheduledDate(targetDate);

        if (explicitStart != null) {
            task.setScheduledStartTime(explicitStart);
            task.setScheduledEndTime(explicitStart.plusMinutes(mins));
            task.setStatus(Enums.TaskStatus.PENDING);
            task.setReasoning("Placed at " + explicitStart.format(TIME_FMT) + " via PulseSched AI Copilot.");
            Task saved = taskService.saveTask(task);
            CopilotResponse res = new CopilotResponse(
                    String.format("Added & scheduled **\"%s\"** for **%s – %s** (%dm · %s priority).",
                            saved.getTitle(), saved.getScheduledStartTime(), saved.getScheduledEndTime(), mins, priority),
                    "ADD_TASK", true, engineLabel
            );
            res.setCreatedTask(saved);
            return res;
        }

        Task saved = taskService.saveTask(task);
        if (autoSchedule) {
            SchedulePlan plan = taskService.scheduleDay(targetDate, null);
            Task scheduledCopy = taskService.getTaskById(saved.getId());
            Task finalTask = scheduledCopy != null ? scheduledCopy : saved;
            String reply = finalTask.getScheduledStartTime() != null
                    ? String.format("Added & scheduled **\"%s\"** into your optimal slot (**%s – %s**, %s · %dm).",
                    finalTask.getTitle(), finalTask.getScheduledStartTime(), finalTask.getScheduledEndTime(), priority, mins)
                    : String.format("Added **\"%s\"** (%dm · %s), but today's free windows are full so it's queued in overflow.",
                    finalTask.getTitle(), mins, priority);
            CopilotResponse res = new CopilotResponse(reply, "ADD_TASK", true, plan.getEngineUsed());
            res.setCreatedTask(finalTask);
            res.setSchedulePlan(plan);
            return res;
        }

        CopilotResponse res = new CopilotResponse(
                String.format("Added **\"%s\"** (%dm · %s · %s) to today's queue. Say **\"schedule my tasks\"** anytime to place it on your timeline.",
                        saved.getTitle(), mins, priority, category),
                "ADD_TASK", true, engineLabel
        );
        res.setCreatedTask(saved);
        return res;
    }

    private CopilotResponse handleRescheduleDay(LocalDate targetDate, String engineLabel) {
        List<Task> before = taskService.getTasksForDate(targetDate);
        long pendingCount = before.stream().filter(t -> t.getStatus() != Enums.TaskStatus.COMPLETED).count();
        if (pendingCount == 0) {
            return new CopilotResponse(
                    "There are no pending tasks to schedule on **" + targetDate + "**. Add a task first and I'll optimize it around your anchors.",
                    "RESCHEDULE_DAY", false, engineLabel
            );
        }

        SchedulePlan plan = taskService.scheduleDay(targetDate, null);
        long scheduledCount = plan.getScheduledTasks().stream()
                .filter(t -> t.getScheduledStartTime() != null && t.getStatus() != Enums.TaskStatus.RESCHEDULED)
                .count();
        long overflowCount = plan.getScheduledTasks().stream()
                .filter(t -> t.getStatus() == Enums.TaskStatus.RESCHEDULED)
                .count();

        StringBuilder reply = new StringBuilder();
        reply.append(String.format("Rescheduled **%d** task(s) on **%s** around your routine anchors (**%.0f%% circadian alignment**).",
                scheduledCount, targetDate, plan.getOverallEnergyAlignmentScore()));
        if (overflowCount > 0) {
            reply.append(String.format(" **%d** task(s) overflowed into the pending queue due to window capacity.", overflowCount));
        }

        CopilotResponse res = new CopilotResponse(reply.toString(), "RESCHEDULE_DAY", true, plan.getEngineUsed());
        res.setSchedulePlan(plan);
        return res;
    }

    private CopilotResponse handleMoveTask(LocalDate targetDate, String taskQuery, String timeRaw, String engineLabel) {
        LocalTime targetTime = parseLocalTimeSafe(timeRaw);
        if (targetTime == null) {
            return new CopilotResponse(
                    "Tell me a valid time to move the task to (for example, **\"Move Design API to 15:30\"** or **\"Move Workout to 6pm\"**).",
                    "ANSWER", false, engineLabel
            );
        }

        Task match = findTaskByQuery(targetDate, taskQuery);
        if (match == null) {
            return new CopilotResponse(
                    "I couldn't find an active task matching **\"" + taskQuery + "\"** on " + targetDate + ".",
                    "ANSWER", false, engineLabel
            );
        }

        int duration = match.getEstimatedMinutes() > 0 ? match.getEstimatedMinutes() : 45;
        LocalTime endTime = targetTime.plusMinutes(duration);
        match.setScheduledStartTime(targetTime);
        match.setScheduledEndTime(endTime);
        match.setStatus(Enums.TaskStatus.PENDING);
        match.setReasoning("Moved to " + targetTime.format(TIME_FMT) + " via PulseSched AI Copilot.");
        taskService.saveTask(match);

        return new CopilotResponse(
                String.format("Moved **\"%s\"** to **%s – %s** (%dm).",
                        match.getTitle(), targetTime.format(TIME_FMT), endTime.format(TIME_FMT), duration),
                "MOVE_TASK", true, engineLabel
        );
    }

    private CopilotResponse handleRecommendNext(LocalDate targetDate, String engineLabel) {
        List<Task> active = taskService.getTasksForDate(targetDate).stream()
                .filter(t -> t.getStatus() != Enums.TaskStatus.COMPLETED)
                .toList();
        if (active.isEmpty()) {
            return new CopilotResponse(
                    "No remaining tasks for **" + targetDate + "**. Add a task or take a well-earned break!",
                    "RECOMMEND_NEXT", false, engineLabel
            );
        }

        UserProfile profile = getActiveProfile();
        LocalTime now = LocalTime.now();

        Task best = null;
        double bestScore = -1.0;
        for (Task t : active) {
            double score = behavioralEngine.calculateEnergyAlignmentScore(profile, t, now);
            if (t.getPriority() == Enums.Priority.HIGH) score += 0.35;
            else if (t.getPriority() == Enums.Priority.MEDIUM) score += 0.15;
            if (score > bestScore) {
                bestScore = score;
                best = t;
            }
        }

        int adjustedMins = behavioralEngine.getAdjustedDuration(profile, best);
        String windowInfo = best.getScheduledStartTime() != null
                ? "Scheduled at **" + best.getScheduledStartTime() + "** · "
                : "";
        return new CopilotResponse(
                String.format("Start with **\"%s\"** — %s%s priority · expected **%d min** (matches your %s circadian curve right now).",
                        best.getTitle(), windowInfo, best.getPriority(), adjustedMins, profile.getChronotype()),
                "RECOMMEND_NEXT", false, engineLabel
        );
    }

    private CopilotResponse handleProgressReport(LocalDate targetDate, String engineLabel) {
        List<Task> tasks = taskService.getTasksForDate(targetDate);
        long done = tasks.stream().filter(t -> t.getStatus() == Enums.TaskStatus.COMPLETED).count();
        long remaining = tasks.size() - done;
        int remainingMins = tasks.stream()
                .filter(t -> t.getStatus() != Enums.TaskStatus.COMPLETED)
                .mapToInt(Task::getEstimatedMinutes)
                .sum();
        HabitDriftReport report = taskService.getHabitDriftReport();

        if (tasks.isEmpty()) {
            return new CopilotResponse(
                    String.format("No tasks scheduled on **%s** yet. Historical estimate accuracy is **%.0f%%**.",
                            targetDate, report.getDurationEstimationAccuracy()),
                    "PROGRESS_REPORT", false, engineLabel
            );
        }

        return new CopilotResponse(
                String.format("Completed **%d of %d** tasks on **%s** (**%d** remaining, ~%d min planned). Estimate accuracy: **%.0f%%**.",
                        done, tasks.size(), targetDate, remaining, remainingMins, report.getDurationEstimationAccuracy()),
                "PROGRESS_REPORT", false, engineLabel
        );
    }

    private CopilotResponse handleFindFreeTime(LocalDate targetDate, String message, String engineLabel) {
        int wanted = extractDurationMinutes(message, 60);
        return handleFindFreeTimeWithMinutes(targetDate, Math.max(15, wanted), engineLabel);
    }

    private CopilotResponse handleFindFreeTimeWithMinutes(LocalDate targetDate, int wantedMins, String engineLabel) {
        UserProfile profile = getActiveProfile();
        List<RoutineAnchor> anchors = getActiveAnchors();
        DayOfWeek dow = targetDate.getDayOfWeek();

        List<RoutineAnchor> busyBlocks = new ArrayList<>();
        for (RoutineAnchor a : anchors) {
            if (a.getDaysOfWeek() == null || a.getDaysOfWeek().contains(dow)) {
                busyBlocks.add(a);
            }
        }
        for (Task t : taskService.getTasksForDate(targetDate)) {
            if (t.getStatus() != Enums.TaskStatus.COMPLETED
                    && t.getScheduledStartTime() != null
                    && t.getScheduledEndTime() != null
                    && t.getScheduledEndTime().isAfter(t.getScheduledStartTime())) {
                busyBlocks.add(new RoutineAnchor(t.getTitle(), t.getScheduledStartTime(), t.getScheduledEndTime(), t.getCategory(), false));
            }
        }
        busyBlocks.sort(Comparator.comparing(RoutineAnchor::getStartTime));

        LocalTime dayStart = profile.getWakeTime() != null ? profile.getWakeTime().plusMinutes(45) : LocalTime.of(8, 0);
        LocalTime dayEnd = profile.getSleepTime() != null ? profile.getSleepTime().minusMinutes(45) : LocalTime.of(22, 0);
        List<TimeSlot> freeSlots = aiService.computeAvailableSlots(dayStart, dayEnd, busyBlocks, profile.getDefaultBufferMinutes());

        List<TimeSlot> matching = new ArrayList<>();
        for (TimeSlot s : freeSlots) {
            if (s.getDurationMinutes() >= wantedMins) {
                matching.add(s);
            }
        }

        if (matching.isEmpty()) {
            int largest = freeSlots.stream().mapToInt(TimeSlot::getDurationMinutes).max().orElse(0);
            return new CopilotResponse(
                    String.format("No open window of **%d+ min** remains on **%s** (largest free gap is **%d min**).",
                            wantedMins, targetDate, largest),
                    "FIND_FREE_TIME", false, engineLabel
            );
        }

        StringBuilder sb = new StringBuilder();
        sb.append(String.format("Found **%d** window(s) of **%d+ min** on **%s**: ", matching.size(), wantedMins, targetDate));
        for (int i = 0; i < Math.min(3, matching.size()); i++) {
            TimeSlot s = matching.get(i);
            if (i > 0) sb.append(", ");
            sb.append(String.format("**%s – %s** (%dm)", s.getStartTime(), s.getEndTime(), s.getDurationMinutes()));
        }
        return new CopilotResponse(sb.toString(), "FIND_FREE_TIME", false, engineLabel);
    }

    private CopilotResponse handleClearDone(LocalDate targetDate, String engineLabel) {
        List<Task> doneTasks = taskService.getTasksForDate(targetDate).stream()
                .filter(t -> t.getStatus() == Enums.TaskStatus.COMPLETED)
                .toList();
        if (doneTasks.isEmpty()) {
            return new CopilotResponse("No completed tasks to clear on **" + targetDate + "**.", "CLEAR_DONE", false, engineLabel);
        }
        int deleted = 0;
        for (Task t : doneTasks) {
            if (taskService.deleteTask(t.getId())) deleted++;
        }
        return new CopilotResponse(
                String.format("Cleared **%d** completed task(s) from **%s**.", deleted, targetDate),
                "CLEAR_DONE", deleted > 0, engineLabel
        );
    }

    private CopilotResponse handleCompleteTask(LocalDate targetDate, String query, String engineLabel) {
        Task match = findTaskByQuery(targetDate, query);
        if (match == null) {
            return new CopilotResponse("No active task matching **\"" + query + "\"** was found.", "ANSWER", false, engineLabel);
        }
        TaskFeedbackRequest req = new TaskFeedbackRequest();
        req.setTaskId(match.getId());
        req.setActualMinutes(match.getEstimatedMinutes() > 0 ? match.getEstimatedMinutes() : 30);
        req.setFeedbackRating(Enums.FeedbackRating.JUST_RIGHT);
        req.setNotes("Completed via PulseSched AI Copilot");
        taskService.recordFeedback(req);

        return new CopilotResponse(
                String.format("Marked **\"%s\"** as completed (%dm logged) and updated your behavioral profile.", match.getTitle(), req.getActualMinutes()),
                "COMPLETE_TASK", true, engineLabel
        );
    }

    private Task findTaskByQuery(LocalDate targetDate, String query) {
        if (query == null || query.isBlank()) return null;
        String needle = query.trim().toLowerCase(Locale.ROOT);
        List<Task> active = taskService.getTasksForDate(targetDate).stream()
                .filter(t -> t.getStatus() != Enums.TaskStatus.COMPLETED)
                .toList();

        for (Task t : active) {
            if (t.getTitle().equalsIgnoreCase(needle)) return t;
        }
        for (Task t : active) {
            if (t.getTitle().toLowerCase(Locale.ROOT).contains(needle)) return t;
        }
        return null;
    }

    private UserProfile getActiveProfile() {
        Integer uid = CurrentUserContext.getUserId();
        return uid != null ? profileService.getProfile(uid) : profileService.getProfile();
    }

    private List<RoutineAnchor> getActiveAnchors() {
        Integer uid = CurrentUserContext.getUserId();
        return uid != null ? profileService.getRoutineAnchors(uid) : profileService.getRoutineAnchors();
    }

    private int extractDurationMinutes(String text, int fallback) {
        Matcher m = DURATION_PATTERN.matcher(text);
        if (m.find()) {
            double val = Double.parseDouble(m.group(1));
            String unit = m.group(2).toLowerCase(Locale.ROOT);
            int mins = unit.startsWith("h") ? (int) Math.round(val * 60) : (int) Math.round(val);
            return clampDuration(mins);
        }
        return fallback;
    }

    private int clampDuration(int mins) {
        return Math.max(10, Math.min(360, mins));
    }

    private Enums.Priority extractPriority(String lower) {
        if (lower.matches(".*\\b(high\\s*priority|urgent|asap|critical|important|p1)\\b.*")) return Enums.Priority.HIGH;
        if (lower.matches(".*\\b(low\\s*priority|minor|whenever|optional|p3)\\b.*")) return Enums.Priority.LOW;
        return Enums.Priority.MEDIUM;
    }

    private Enums.TaskCategory inferCategory(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.matches(".*\\b(study|learn|read|course|lecture|research|tutorial|practice)\\b.*")) return Enums.TaskCategory.LEARNING;
        if (lower.matches(".*\\b(design|draft|write|proposal|deck|presentation|brainstorm|sketch)\\b.*")) return Enums.TaskCategory.CREATIVE;
        if (lower.matches(".*\\b(email|inbox|review|pr|meeting|standup|sync|call|admin|invoice|reply)\\b.*")) return Enums.TaskCategory.ADMINISTRATIVE;
        if (lower.matches(".*\\b(gym|workout|run|walk|yoga|health|meditate|exercise|stretch)\\b.*")) return Enums.TaskCategory.HEALTH_FITNESS;
        if (lower.matches(".*\\b(grocery|errand|shop|buy|clean|chore|laundry|pay)\\b.*")) return Enums.TaskCategory.ERRAND;
        if (lower.matches(".*\\b(break|rest|lunch|dinner|nap|relax|recharge)\\b.*")) return Enums.TaskCategory.REST_LEISURE;
        return Enums.TaskCategory.DEEP_WORK;
    }

    private Enums.EnergyDemand extractEnergy(String lower, Enums.TaskCategory category) {
        if (lower.matches(".*\\b(high\\s*energy|deep\\s*focus|intense|heavy)\\b.*")) return Enums.EnergyDemand.HIGH;
        if (lower.matches(".*\\b(low\\s*energy|shallow|light|easy)\\b.*")) return Enums.EnergyDemand.LOW;
        return category.getTypicalEnergy();
    }

    private LocalTime extractExplicitTime(String text) {
        Matcher m = TIME_PATTERN.matcher(text);
        while (m.find()) {
            String full = m.group(0).toLowerCase(Locale.ROOT);
            if (!full.contains(":") && m.group(3) == null && !full.startsWith("at ")) {
                continue;
            }
            LocalTime parsed = parseLocalTimeSafe(m.group(1)
                    + (m.group(2) != null ? ":" + m.group(2) : "")
                    + (m.group(3) != null ? m.group(3) : ""));
            if (parsed != null) return parsed;
        }
        return null;
    }

    private LocalTime parseLocalTimeSafe(String raw) {
        if (raw == null || raw.isBlank() || "null".equalsIgnoreCase(raw.trim())) return null;
        String clean = raw.trim().toLowerCase(Locale.ROOT).replaceAll("\\s+", "");
        try {
            boolean isPm = clean.endsWith("pm");
            boolean isAm = clean.endsWith("am");
            if (isPm || isAm) {
                clean = clean.substring(0, clean.length() - 2);
            }
            String[] parts = clean.split(":");
            int hour = Integer.parseInt(parts[0]);
            int min = parts.length > 1 ? Integer.parseInt(parts[1]) : 0;
            if (isPm && hour < 12) hour += 12;
            if (isAm && hour == 12) hour = 0;
            if (hour < 0 || hour > 23 || min < 0 || min > 59) return null;
            return LocalTime.of(hour, min);
        } catch (Exception e) {
            return null;
        }
    }

    private Enums.Priority parsePriorityEnum(String raw) {
        try { return Enums.Priority.valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
        catch (Exception e) { return Enums.Priority.MEDIUM; }
    }

    private Enums.TaskCategory parseCategoryEnum(String raw) {
        try { return Enums.TaskCategory.valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
        catch (Exception e) { return Enums.TaskCategory.DEEP_WORK; }
    }

    private Enums.EnergyDemand parseEnergyEnum(String raw) {
        try { return Enums.EnergyDemand.valueOf(raw.trim().toUpperCase(Locale.ROOT)); }
        catch (Exception e) { return Enums.EnergyDemand.MEDIUM; }
    }
}
