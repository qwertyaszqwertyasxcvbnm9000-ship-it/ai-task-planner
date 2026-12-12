package com.taskplanner.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.taskplanner.dto.RoutineExtractionResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class RoutineParserServiceTest {

    private RoutineParserService parserService;

    @BeforeEach
    void setUp() {
        ObjectMapper mapper = new ObjectMapper();
        BehavioralEngine engine = new BehavioralEngine();
        OpenSourceAiService aiService = new OpenSourceAiService(mapper, engine);
        aiService.setOllamaUrl("http://127.0.0.1:19999");
        parserService = new RoutineParserService(mapper, aiService);
    }

    @Test
    void testParseCsvRoutine() {
        String csv = "Name,StartTime,EndTime,Category,Flexible\n" +
                "Morning Jog,07:00,07:45,HEALTH_FITNESS,false\n" +
                "Lunch Break,12:30,13:30,REST_LEISURE,false\n" +
                "Evening Reading,20:00,21:00,LEARNING,true\n";

        RoutineExtractionResult result = parserService.parseRoutine("CSV", csv);
        assertNotNull(result);
        assertEquals(3, result.getExtractedAnchors().size());
        assertEquals("Morning Jog", result.getExtractedAnchors().get(0).getName());
        assertEquals(7, result.getExtractedAnchors().get(0).getStartTime().getHour());
    }

    @Test
    void testParseIcsRoutine() {
        String ics = "BEGIN:VCALENDAR\n" +
                "VERSION:2.0\n" +
                "BEGIN:VEVENT\n" +
                "SUMMARY:Engineering Standup\n" +
                "DTSTART:20261114T093000\n" +
                "DTEND:20261114T100000\n" +
                "END:VEVENT\n" +
                "END:VCALENDAR\n";

        RoutineExtractionResult result = parserService.parseRoutine("ICS", ics);
        assertNotNull(result);
        assertEquals(1, result.getExtractedAnchors().size());
        assertEquals("Engineering Standup", result.getExtractedAnchors().get(0).getName());
        assertEquals(9, result.getExtractedAnchors().get(0).getStartTime().getHour());
        assertEquals(30, result.getExtractedAnchors().get(0).getStartTime().getMinute());
    }

    @Test
    void testParseNaturalLanguageRoutineTextOffline() {
        String text = """
                I usually wake up around 6:45 AM.
                Gym run is from 7:15 AM to 8:15 AM.
                Team standup is fixed at 10:00 AM every day.
                Afternoon energy dips between 2pm and 3:30pm.
                Bedtime by 11:15 PM.
                """;
        RoutineExtractionResult result = parserService.parseRoutine("TEXT", text);
        assertEquals(6, result.getDetectedWakeTime().getHour());
        assertEquals(45, result.getDetectedWakeTime().getMinute());
        assertEquals(23, result.getDetectedSleepTime().getHour());
        assertEquals(15, result.getDetectedSleepTime().getMinute());
        assertTrue(result.getExtractedAnchors().size() >= 2);
        assertFalse(result.getSuggestedPeakHours().contains(14));
        assertFalse(result.getSuggestedPeakHours().contains(15));
    }
}
