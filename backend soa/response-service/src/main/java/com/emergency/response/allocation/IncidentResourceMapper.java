package com.emergency.response.allocation;

import com.emergency.response.client.dto.IncidentDto;
import org.springframework.stereotype.Component;

import java.util.Locale;

@Component
public class IncidentResourceMapper {

    /**
     * Deterministically maps incident characteristics (description keywords, severity, priority)
     * to a required ResourceType:
     * - Fire-related keywords -> FIRE_TRUCK
     * - Rescue/entrapment/natural disaster keywords -> RESCUE_TEAM
     * - Crime/security/law enforcement keywords -> POLICE
     * - Medical supplies/medicine/blood/oxygen keywords -> MEDICAL_SUPPLIES
     * - Medical/injury/cardiac/casualty keywords -> AMBULANCE
     * - High/Critical severity or priority -> AMBULANCE
     * - Default -> AMBULANCE
     */
    public String determineResourceType(IncidentDto incident) {
        if (incident == null) {
            return "AMBULANCE";
        }

        String description = incident.getDescription() != null ? incident.getDescription().toLowerCase(Locale.ROOT) : "";
        String severity = incident.getSeverity() != null ? incident.getSeverity().toUpperCase(Locale.ROOT) : "";
        String priority = incident.getPriority() != null ? incident.getPriority().toUpperCase(Locale.ROOT) : "";

        // 1. Fire-related incident -> FIRE_TRUCK
        if (containsAny(description, "fire", "smoke", "burn", "blaze", "flame", "explosion", "wildfire", "gas leak")) {
            return "FIRE_TRUCK";
        }

        // 2. Rescue-related incident -> RESCUE_TEAM
        if (containsAny(description, "rescue", "trap", "trapped", "collapse", "collapsed", "drown", "flood", "earthquake", "building collapse")) {
            return "RESCUE_TEAM";
        }

        // 3. Police / Security-related incident -> POLICE
        if (containsAny(description, "police", "theft", "robbery", "crime", "hostage", "shooting", "assault", "riot", "security", "intruder", "violence", "attack", "gun")) {
            return "POLICE";
        }

        // 4. Medical supplies requirement -> MEDICAL_SUPPLIES
        if (containsAny(description, "supply", "supplies", "medicine", "medication", "blood", "oxygen", "equipment", "vaccine", "bandage")) {
            return "MEDICAL_SUPPLIES";
        }

        // 5. Medical / Emergency / Ambulance keywords -> AMBULANCE
        if (containsAny(description, "medical", "injury", "injured", "ambulance", "cardiac", "patient", "casualty", "hospital", "heart", "bleed", "bleeding", "stroke", "accident", "unconscious", "head injury")) {
            return "AMBULANCE";
        }

        // 6. High / Critical severity fallback -> AMBULANCE
        if ("CRITICAL".equals(severity) || "CRITICAL".equals(priority) || "HIGH".equals(severity) || "HIGH".equals(priority)) {
            return "AMBULANCE";
        }

        // Default emergency response
        return "AMBULANCE";
    }

    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
}
