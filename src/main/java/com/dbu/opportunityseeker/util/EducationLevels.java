package com.dbu.opportunityseeker.util;

import java.util.List;
import java.util.Locale;

/** Maps free-text education values to an ordered scale so comparisons stay deterministic. */
public final class EducationLevels {

    private static final List<String> CANONICAL = List.of("HIGH_SCHOOL", "BACHELORS", "MASTERS", "PHD");

    private EducationLevels() {
    }

    public static Integer rank(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String value = raw.toLowerCase(Locale.ROOT);
        if (value.contains("phd") || value.contains("doctor") || value.contains("ph.d")) {
            return 4;
        }
        if (value.contains("master") || value.contains("msc") || value.contains("m.sc")
                || value.contains("mba") || value.contains("m.a")) {
            return 3;
        }
        if (value.contains("bachelor") || value.contains("bsc") || value.contains("b.sc")
                || value.contains("ba ") || value.equals("ba") || value.contains("undergraduate")
                || value.contains("degree")) {
            return 2;
        }
        if (value.contains("high school") || value.contains("secondary") || value.contains("diploma")) {
            return 1;
        }
        return null;
    }

    public static String label(String raw) {
        Integer rank = rank(raw);
        if (rank == null) {
            return raw;
        }
        return switch (rank) {
            case 1 -> "High school / diploma";
            case 2 -> "Bachelor's degree";
            case 3 -> "Master's degree";
            default -> "Doctorate";
        };
    }

    public static List<String> canonicalValues() {
        return CANONICAL;
    }
}
