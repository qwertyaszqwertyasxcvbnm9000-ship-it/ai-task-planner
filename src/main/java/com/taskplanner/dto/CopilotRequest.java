package com.taskplanner.dto;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

public class CopilotRequest {
    private String message;
    private LocalDate date;
    private List<Map<String, String>> history;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }

    public List<Map<String, String>> getHistory() { return history; }
    public void setHistory(List<Map<String, String>> history) { this.history = history; }
}
