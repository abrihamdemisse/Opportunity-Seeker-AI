package com.dbu.opportunityseeker.domain.enums;

import java.util.Arrays;
import java.util.Locale;

/** Ordered experience ladder shared by profiles and opportunities. */
public enum ExperienceLevel {
    NONE(0),
    ENTRY(1),
    JUNIOR(2),
    MID(3),
    SENIOR(4);

    private final int rank;

    ExperienceLevel(int rank) {
        this.rank = rank;
    }

    public int rank() {
        return rank;
    }

    public static ExperienceLevel parse(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        String normalized = raw.trim().toUpperCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        return Arrays.stream(values())
                .filter(level -> level.name().equals(normalized))
                .findFirst()
                .orElse(null);
    }
}
