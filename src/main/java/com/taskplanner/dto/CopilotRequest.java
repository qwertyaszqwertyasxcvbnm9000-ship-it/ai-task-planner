package com.taskplanner.dto;

import java.time.LocalDate;

public class CopilotRequest {
    private String message;
    private LocalDate date;

    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }

    public LocalDate getDate() { return date; }
    public void setDate(LocalDate date) { this.date = date; }
}
