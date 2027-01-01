package com.smartcity.urbanincident.service;

import com.smartcity.urbanincident.dto.GuidedQuestion;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * AI Guided Reporting: adaptive questions per category (rule-based v1,
 * ready to swap the phrasing by an LLM later). The frontend renders them
 * inside the 3-step wizard and stores answers in structuredDetails.
 */
@Service
public class GuidedReportService {

    public List<GuidedQuestion> questionsFor(String category) {
        String cat = category == null ? "OTHER" : category.trim().toUpperCase(Locale.ROOT);
        return switch (cat) {
            case "ROAD_DAMAGE" -> List.of(
                    new GuidedQuestion("severity", "How serious is the damage?", "CHOICE",
                            List.of("Small crack", "Large pothole", "Road partially blocked"), true),
                    new GuidedQuestion("danger", "Is it dangerous for pedestrians or vehicles?", "BOOLEAN", List.of(), true),
                    new GuidedQuestion("crossing", "Is it near a pedestrian crossing or school?", "BOOLEAN", List.of(), false),
                    new GuidedQuestion("passable", "Can vehicles still pass safely?", "BOOLEAN", List.of(), false),
                    new GuidedQuestion("gettingWorse", "Is the damage getting worse?", "BOOLEAN", List.of(), false));
            case "STREET_LIGHT" -> List.of(
                    new GuidedQuestion("scope", "How many lights are affected?", "CHOICE",
                            List.of("One lamp", "Whole street dark", "Park area dark"), true),
                    new GuidedQuestion("danger", "Does it make the area feel unsafe at night?", "BOOLEAN", List.of(), true),
                    new GuidedQuestion("flickering", "Is the light flickering or fully off?", "CHOICE",
                            List.of("Fully off", "Flickering", "Dim"), false));
            case "WATER_LEAK" -> List.of(
                    new GuidedQuestion("flow", "Is water flowing continuously?", "BOOLEAN", List.of(), true),
                    new GuidedQuestion("flooded", "Is the road flooded?", "BOOLEAN", List.of(), false),
                    new GuidedQuestion("source", "Where does the water come from?", "CHOICE",
                            List.of("Pipe burst", "Drain overflow", "Unknown"), false));
            case "WASTE_MANAGEMENT" -> List.of(
                    new GuidedQuestion("blocked", "Does it block the passage?", "BOOLEAN", List.of(), true),
                    new GuidedQuestion("healthRisk", "Is there a smell / health risk?", "BOOLEAN", List.of(), false),
                    new GuidedQuestion("since", "Since when has it been there?", "CHOICE",
                            List.of("Today", "A few days", "More than a week"), false));
            case "PUBLIC_SAFETY" -> List.of(
                    new GuidedQuestion("immediateDanger", "Could someone get hurt right now?", "BOOLEAN", List.of(), true),
                    new GuidedQuestion("exposed", "Are wires / sharp parts exposed?", "BOOLEAN", List.of(), false));
            case "TRAFFIC" -> List.of(
                    new GuidedQuestion("signal", "Is a traffic light involved?", "BOOLEAN", List.of(), true),
                    new GuidedQuestion("blocked", "Is traffic blocked?", "BOOLEAN", List.of(), false));
            case "PARK_MAINTENANCE" -> List.of(
                    new GuidedQuestion("element", "What is damaged?", "CHOICE",
                            List.of("Bench", "Tree", "Playground", "Path / lighting"), true),
                    new GuidedQuestion("danger", "Is it dangerous for children?", "BOOLEAN", List.of(), false));
            case "VANDALISM" -> List.of(
                    new GuidedQuestion("target", "What was vandalised?", "TEXT", List.of(), true));
            case "NOISE_POLLUTION" -> List.of(
                    new GuidedQuestion("when", "When does it happen?", "CHOICE",
                            List.of("Day", "Night", "All day"), true),
                    new GuidedQuestion("source", "What makes the noise?", "TEXT", List.of(), false));
            default -> List.of(
                    new GuidedQuestion("severity", "How serious is the problem?", "CHOICE",
                            List.of("Minor", "Moderate", "Serious"), true),
                    new GuidedQuestion("danger", "Could someone get hurt?", "BOOLEAN", List.of(), false),
                    new GuidedQuestion("details", "Anything else we should know?", "TEXT", List.of(), false));
        };
    }

    /** One-line human summary of the answers, appended to the report description by the client if it wants. */
    public String summarize(Map<String, String> answers) {
        if (answers == null || answers.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : answers.entrySet()) {
            if (e.getValue() == null || e.getValue().isBlank()) continue;
            if (sb.length() > 0) sb.append("; ");
            sb.append(e.getKey()).append(": ").append(e.getValue());
        }
        return sb.toString();
    }
}
