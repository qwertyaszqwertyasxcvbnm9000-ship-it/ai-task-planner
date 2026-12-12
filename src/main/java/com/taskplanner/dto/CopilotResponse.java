package com.taskplanner.dto;

import com.taskplanner.model.SchedulePlan;
import com.taskplanner.model.Task;

public class CopilotResponse {
    private String reply;
    private String actionTaken;
    private boolean tasksUpdated;
    private Task createdTask;
    private SchedulePlan schedulePlan;
    private String engineUsed;
    private boolean undoAvailable;

    public CopilotResponse() {}

    public CopilotResponse(String reply, String actionTaken, boolean tasksUpdated, String engineUsed) {
        this.reply = reply;
        this.actionTaken = actionTaken;
        this.tasksUpdated = tasksUpdated;
        this.engineUsed = engineUsed;
    }

    public String getReply() { return reply; }
    public void setReply(String reply) { this.reply = reply; }

    public String getActionTaken() { return actionTaken; }
    public void setActionTaken(String actionTaken) { this.actionTaken = actionTaken; }

    public boolean isTasksUpdated() { return tasksUpdated; }
    public void setTasksUpdated(boolean tasksUpdated) { this.tasksUpdated = tasksUpdated; }

    public Task getCreatedTask() { return createdTask; }
    public void setCreatedTask(Task createdTask) { this.createdTask = createdTask; }

    public SchedulePlan getSchedulePlan() { return schedulePlan; }
    public void setSchedulePlan(SchedulePlan schedulePlan) { this.schedulePlan = schedulePlan; }

    public String getEngineUsed() { return engineUsed; }
    public void setEngineUsed(String engineUsed) { this.engineUsed = engineUsed; }

    public boolean isUndoAvailable() { return undoAvailable; }
    public void setUndoAvailable(boolean undoAvailable) { this.undoAvailable = undoAvailable; }
}
